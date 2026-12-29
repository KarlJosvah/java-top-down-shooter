package net;

import java.net.SocketAddress;

import game.InputQueue;

// A player who joined, seen by the host
public class RemotePlayer {
	private final int id;
	private final String name;
	private final int color;
	private final Connection connection;
	private final long key;

	// During a match
	private final InputQueue inputs = new InputQueue();
	private SocketAddress packetAddress = null;
	private double silentSecond = 0;

	RemotePlayer(int id, String name, int color, Connection connection, long key) {
		this.id = id;
		this.name = name;
		this.color = color;
		this.connection = connection;
		this.key = key;
	}

// ======================================================================================================================================================

	void receive(InputMessage message, SocketAddress from) {
		this.inputs.add(message.getFirstNumber(), message.getInputs());
		this.packetAddress = from;
		this.silentSecond = 0;
	}

	double addSilence(double elapsedSecond) {
		this.silentSecond += elapsedSecond;
		return this.silentSecond;
	}

// ======================================================================================================================================================

	public int getId() {
		return this.id;
	}

	public String getName() {
		return this.name;
	}

	// 0xRRGGBB
	public int getColor() {
		return this.color;
	}

	PlayerInfo createInfo() {
		return new PlayerInfo(this.id, this.name, this.color);
	}

	long getKey() {
		return this.key;
	}

	InputQueue getInputs() {
		return this.inputs;
	}

	// Null until its first packet
	SocketAddress getPacketAddress() {
		return this.packetAddress;
	}

	Connection getConnection() {
		return this.connection;
	}
}
