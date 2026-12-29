package net;

import java.io.IOException;

import java.net.InetAddress;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InterfaceAddress;
import java.net.NetworkInterface;

import java.util.Set;
import java.util.List;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.logging.Logger;

import tools.Log;

// Player side: asks the whole LAN for servers, again and again. Two threads use the network,
// the list only changes in tick, called by the game loop.
public class ServerFinder {
	private static final Logger LOGGER = Log.get(ServerFinder.class);

	private static final int MILLIS_BETWEEN_QUERIES = 1000;
	// Some packets can be lost: a server is only removed after missing a few queries
	private static final double MAX_SILENT_SECOND = 3.5;
	private static final int MAX_SERVERS = 100;

	private final DatagramSocket socket;
	private final int port;
	private final boolean isOnlyThisComputer;
	private final Thread queryThread;

	private final ConcurrentLinkedQueue<FoundServer> answers = new ConcurrentLinkedQueue<FoundServer>();
	private final LinkedHashMap<Long, FoundServer> servers = new LinkedHashMap<Long, FoundServer>();

	// port: the first one that servers use
	public ServerFinder(int port, boolean isOnlyThisComputer) throws IOException {
		this.port = port;
		this.isOnlyThisComputer = isOnlyThisComputer;
		this.socket = isOnlyThisComputer ? new DatagramSocket(0, InetAddress.getLoopbackAddress()) : new DatagramSocket();
		this.socket.setBroadcast(true);
		this.queryThread = new Thread(this::sendQueries, "net-finder-query");
		this.queryThread.setDaemon(true);
		this.queryThread.start();
		Thread answerThread = new Thread(this::receiveAnswers, "net-finder-answer");
		answerThread.setDaemon(true);
		answerThread.start();
	}

// ======================================================================================================================================================

	private void sendQueries() {
		byte[] bytes = Protocol.encode(new ServerQuery());
		try {
			while(!this.socket.isClosed()) {
				for(InetAddress address: ServerFinder.getTargets(this.isOnlyThisComputer)) {
					for(int i = 0; i < Server.NB_PORTS; i++) {
						this.sendQuery(new DatagramPacket(bytes, bytes.length, address, this.port + i));
					}
				}
				Thread.sleep(ServerFinder.MILLIS_BETWEEN_QUERIES);
			}
		} catch(InterruptedException e) {
			// Closed from here
		}
	}

	private void sendQuery(DatagramPacket packet) {
		try {
			this.socket.send(packet);
		} catch(IOException e) {
			// A network can be off while the others work
			if(!this.socket.isClosed()) {
				LOGGER.fine("Could not ask " + packet.getAddress() + ": " + e.getMessage());
			}
		}
	}

	// This computer, and everyone on each network it is connected to. Read each time: the Wi-Fi can change.
	static Set<InetAddress> getTargets(boolean isOnlyThisComputer) {
		Set<InetAddress> result = new LinkedHashSet<InetAddress>();
		result.add(InetAddress.getLoopbackAddress());
		if(isOnlyThisComputer) {
			return result;
		}
		try {
			for(NetworkInterface network: Collections.list(NetworkInterface.getNetworkInterfaces())) {
				if(!network.isUp() || network.isLoopback()) {
					continue;
				}
				for(InterfaceAddress address: network.getInterfaceAddresses()) {
					if(address.getBroadcast() != null) {
						result.add(address.getBroadcast());
					}
				}
			}
			result.add(InetAddress.getByName("255.255.255.255"));
		} catch(IOException e) {
			LOGGER.warning("Could not list the networks: " + e);
		}
		return result;
	}

	private void receiveAnswers() {
		DatagramPacket packet = new DatagramPacket(new byte[Protocol.MAX_PACKET_BYTES], Protocol.MAX_PACKET_BYTES);
		while(!this.socket.isClosed()) {
			try {
				packet.setLength(Protocol.MAX_PACKET_BYTES);
				this.socket.receive(packet);
				Message message = Protocol.decode(Arrays.copyOf(packet.getData(), packet.getLength()));
				if(message instanceof ServerInfo) {
					this.answers.add(new FoundServer(packet.getAddress().getHostAddress(), (ServerInfo) message));
				}
			} catch(IOException e) {
				if(!this.socket.isClosed()) {
					LOGGER.fine("Answer ignored: " + e.getMessage());
				}
			}
		}
	}

// ======================================================================================================================================================

	public void tick(double elapsedSecond) {
		this.servers.values().removeIf(server -> server.addSilence(elapsedSecond) > ServerFinder.MAX_SILENT_SECOND);
		FoundServer answer = null;
		while((answer = this.answers.poll()) != null) {
			// The same server can answer on several networks: the first address is kept
			FoundServer known = this.servers.get(answer.getInfo().getServerId());
			if(known != null) {
				known.update(answer.getInfo());
			} else if(this.servers.size() < ServerFinder.MAX_SERVERS) {
				this.servers.put(answer.getInfo().getServerId(), answer);
			}
		}
	}

	// In the order they were found
	public List<FoundServer> getServers() {
		return new ArrayList<FoundServer>(this.servers.values());
	}

	public void close() {
		this.socket.close();
		this.queryThread.interrupt();
	}
}
