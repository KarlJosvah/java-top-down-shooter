package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

// Sent by the host to the others
class PlayerLeft extends Message {
	private final int id;
	private final boolean isRemoved;

	// isRemoved: true if the host did it, because this player did nothing
	PlayerLeft(int id, boolean isRemoved) {
		this.id = id;
		this.isRemoved = isRemoved;
	}

	@Override
	MessageType getType() {
		return MessageType.PLAYER_LEFT;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeInt(this.id);
		output.writeBoolean(this.isRemoved);
	}

	static PlayerLeft read(DataInputStream input) throws IOException {
		return new PlayerLeft(input.readInt(), input.readBoolean());
	}

	int getId() {
		return this.id;
	}

	boolean isRemoved() {
		return this.isRemoved;
	}
}
