package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

// Sent by the host to everyone
class PlayerKilled extends Message {
	private final int id;
	private final int killerId;

	// killerId: the same as id if the player killed itself
	PlayerKilled(int id, int killerId) {
		this.id = id;
		this.killerId = killerId;
	}

	@Override
	MessageType getType() {
		return MessageType.PLAYER_KILLED;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeInt(this.id);
		output.writeInt(this.killerId);
	}

	static PlayerKilled read(DataInputStream input) throws IOException {
		return new PlayerKilled(input.readInt(), input.readInt());
	}

	int getId() {
		return this.id;
	}

	int getKillerId() {
		return this.killerId;
	}
}
