package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import game.DestructibleState;

// Sent by the host to everyone when a destructible appears, is damaged or destroyed
class DestructibleChange extends Message {
	private final DestructibleState state;

	DestructibleChange(DestructibleState state) {
		this.state = state;
	}

	@Override
	MessageType getType() {
		return MessageType.DESTRUCTIBLE_CHANGE;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		DestructibleChange.writeState(output, this.state);
	}

	static DestructibleChange read(DataInputStream input) throws IOException {
		return new DestructibleChange(DestructibleChange.readState(input));
	}

	// Also used for those that are sent with the map
	static void writeState(DataOutputStream output, DestructibleState state) throws IOException {
		output.writeShort(state.x);
		output.writeShort(state.y);
		output.writeInt(state.hp);
	}

	static DestructibleState readState(DataInputStream input) throws IOException {
		return new DestructibleState(input.readUnsignedShort(), input.readUnsignedShort(), input.readInt());
	}

	DestructibleState getState() {
		return this.state;
	}
}
