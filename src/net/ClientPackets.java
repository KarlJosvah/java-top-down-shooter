package net;

import java.io.IOException;

import java.net.InetAddress;
import java.net.DatagramPacket;
import java.net.DatagramSocket;

import java.util.Arrays;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.logging.Logger;

import tools.Log;

import game.Snapshot;

// Player side of UDP, during a match. Its thread keeps the snapshots for the game loop.
class ClientPackets {
	private static final Logger LOGGER = Log.get(ClientPackets.class);
	private static final int MAX_WAITING_SNAPSHOTS = 200;

	private final DatagramSocket socket;
	private final BlockingQueue<Snapshot> snapshots = new LinkedBlockingQueue<Snapshot>(ClientPackets.MAX_WAITING_SNAPSHOTS);

	private final BlockingQueue<ProjectileList> projectiles = new LinkedBlockingQueue<ProjectileList>(ClientPackets.MAX_WAITING_SNAPSHOTS);
	private final BlockingQueue<FlightList> flights = new LinkedBlockingQueue<FlightList>(ClientPackets.MAX_WAITING_SNAPSHOTS);
	private final long key;

	// key: the secret given by the host
	ClientPackets(InetAddress host, int port, long key) throws IOException {
		this.key = key;
		this.socket = host.isLoopbackAddress() ? new DatagramSocket(0, InetAddress.getLoopbackAddress()) : new DatagramSocket();
		// What does not come from the host is ignored
		this.socket.connect(host, port);
		Thread thread = new Thread(this::run, "net-client-packets");
		thread.setDaemon(true);
		thread.start();
	}

// ======================================================================================================================================================

	// Next received snapshot, or null
	Snapshot poll() {
		return this.snapshots.poll();
	}

	// Same
	ProjectileList pollProjectiles() {
		return this.projectiles.poll();
	}

	// Same
	FlightList pollFlights() {
		return this.flights.poll();
	}

	void send(Message message) {
		byte[] bytes = Protocol.encode(message);
		try {
			this.socket.send(new DatagramPacket(bytes, bytes.length));
		} catch(IOException e) {
			// Like a packet lost on the way
			if(!this.socket.isClosed()) {
				LOGGER.fine("Could not send: " + e.getMessage());
			}
		}
	}

	void close() {
		this.socket.close();
	}

	private void run() {
		DatagramPacket packet = new DatagramPacket(new byte[Protocol.MAX_PACKET_BYTES], Protocol.MAX_PACKET_BYTES);
		while(!this.socket.isClosed()) {
			try {
				packet.setLength(Protocol.MAX_PACKET_BYTES);
				this.socket.receive(packet);
				Message message = Protocol.decode(Arrays.copyOf(packet.getData(), packet.getLength()));
				if(message instanceof Ping) {
					// Here and not in the game loop, which would add the time until its next tick
					this.send(new Pong(this.key, ((Ping) message).getSentNano()));
				} else if(message instanceof SnapshotMessage) {
					this.snapshots.offer(((SnapshotMessage) message).getSnapshot());
				} else if(message instanceof ProjectileList) {
					this.projectiles.offer((ProjectileList) message);
				} else if(message instanceof FlightList) {
					this.flights.offer((FlightList) message);
				}
			} catch(IOException e) {
				if(!this.socket.isClosed()) {
					LOGGER.fine("Packet ignored: " + e.getMessage());
				}
			}
		}
	}
}
