package net;

import java.net.SocketAddress;

import java.util.List;
import java.util.Collections;

import game.GroundItem;
import game.InputQueue;

// A player who joined, seen by the host
public class RemotePlayer {
	private static final double PING_SMOOTHING = 0.3;

	private final int id;
	private final String name;
	private final int color;
	private final Connection connection;
	private final long key;

	// During a match
	private final InputQueue inputs = new InputQueue();
	private SocketAddress packetAddress = null;
	private double silentSecond = 0;
	// Since it did something
	private double idleSecond = 0;
	private boolean isWarned = false;
	// The last ones that were sent
	private List<GroundItem> groundItems = Collections.emptyList();
	private long pingSentNano = 0;
	private boolean isPingWaiting = false;
	private double pingMillis = -1;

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
		if(message.isActive()) {
			this.idleSecond = 0;
		}
	}

	// Seconds without doing anything. A player who is still here sends its inputs, even empty ones
	double addIdle(double elapsedSecond) {
		this.idleSecond += elapsedSecond;
		return this.idleSecond;
	}

	// Tells the player that it is removed soon, or not anymore. Only when it changes
	void warn(boolean isWarned, double secondsLeft) {
		if(isWarned != this.isWarned) {
			this.isWarned = isWarned;
			this.connection.send(new AfkWarning(isWarned ? secondsLeft : -1));
		}
	}

	// Only sends what changes
	void sendGroundItems(List<GroundItem> newItems) {
		if(!newItems.equals(this.groundItems)) {
			this.groundItems = newItems;
			this.connection.send(new GroundItemList(newItems));
		}
	}

	Ping createPing() {
		this.pingSentNano = System.nanoTime();
		this.isPingWaiting = true;
		return new Ping(this.pingSentNano);
	}

	// Only the answer to the last ping counts, once
	void receive(Pong pong, long receivedNano) {
		if(!this.isPingWaiting || pong.getSentNano() != this.pingSentNano) {
			return;
		}
		this.isPingWaiting = false;
		double millis = (receivedNano - this.pingSentNano) / 1E6;
		// Smoothed: one slow packet must not change everything
		this.pingMillis = this.pingMillis < 0 ? millis : this.pingMillis + (millis - this.pingMillis) * RemotePlayer.PING_SMOOTHING;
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

	// In milliseconds, there and back. -1 if it is not known yet
	public int getPing() {
		return (int) Math.min(PingList.MAX_PING, Math.round(this.pingMillis));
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
