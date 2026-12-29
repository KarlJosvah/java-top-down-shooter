package net;

import java.io.IOException;

import java.net.DatagramPacket;
import java.net.DatagramSocket;

import java.util.Arrays;
import java.util.logging.Logger;

import tools.Log;

// Host side: answers to the players who look for servers, on its own thread
class Announcer {
	private static final Logger LOGGER = Log.get(Announcer.class);

	private final DatagramSocket socket;
	// Never modified, only replaced
	private volatile byte[] answer;

	Announcer(DatagramSocket socket, ServerInfo info) {
		this.socket = socket;
		this.setInfo(info);
		Thread thread = new Thread(this::run, "net-announcer");
		thread.setDaemon(true);
		thread.start();
	}

	void setInfo(ServerInfo info) {
		this.answer = Protocol.encode(info);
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
				if(Protocol.decode(Arrays.copyOf(packet.getData(), packet.getLength())) instanceof ServerQuery) {
					byte[] bytes = this.answer;
					this.socket.send(new DatagramPacket(bytes, bytes.length, packet.getSocketAddress()));
				}
			} catch(IOException e) {
				// Something else than a query, or a player already gone: the next ones must still get an answer
				if(!this.socket.isClosed()) {
					LOGGER.fine("Query ignored: " + e.getMessage());
				}
			}
		}
	}
}
