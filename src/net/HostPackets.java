package net;

import java.io.IOException;

import java.net.SocketAddress;
import java.net.DatagramPacket;
import java.net.DatagramSocket;

import java.util.Arrays;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.logging.Logger;

import tools.Log;

// Host side of UDP. Its thread answers to the players who look for servers, and keeps the messages of the players for the game loop.
class HostPackets {
	private static final Logger LOGGER = Log.get(HostPackets.class);

	// Far more than what 10 players send during one tick. When it is full, the new ones are lost, like on the network.
	private static final int MAX_WAITING = 2000;

	static class Received {
		final Message message;
		final SocketAddress from;
		// Read here and not in the game loop, which would add the time until its next tick
		final long nanoTime = System.nanoTime();

		private Received(Message message, SocketAddress from) {
			this.message = message;
			this.from = from;
		}
	}

	private final DatagramSocket socket;
	private final BlockingQueue<Received> received = new LinkedBlockingQueue<Received>(HostPackets.MAX_WAITING);
	// Never modified, only replaced
	private volatile byte[] serverInfo;

	HostPackets(DatagramSocket socket, ServerInfo info) {
		this.socket = socket;
		this.setInfo(info);
		Thread thread = new Thread(this::run, "net-host-packets");
		thread.setDaemon(true);
		thread.start();
	}

// ======================================================================================================================================================

	void setInfo(ServerInfo info) {
		this.serverInfo = Protocol.encode(info);
	}

	// Next message of a player, or null
	Received poll() {
		return this.received.poll();
	}

	void send(Message message, SocketAddress to) {
		this.send(Protocol.encode(message), to);
	}

	private void send(byte[] bytes, SocketAddress to) {
		try {
			this.socket.send(new DatagramPacket(bytes, bytes.length, to));
		} catch(IOException e) {
			// Like a packet lost on the way
			if(!this.socket.isClosed()) {
				LOGGER.fine("Could not send to " + to + ": " + e.getMessage());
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
				if(message instanceof ServerQuery) {
					this.send(this.serverInfo, packet.getSocketAddress());
				} else if(message instanceof InputMessage || message instanceof Pong) {
					this.received.offer(new Received(message, packet.getSocketAddress()));
				}
			} catch(IOException e) {
				// Not from this game, or a player already gone: the next ones must still be read
				if(!this.socket.isClosed()) {
					LOGGER.fine("Packet ignored: " + e.getMessage());
				}
			}
		}
	}
}
