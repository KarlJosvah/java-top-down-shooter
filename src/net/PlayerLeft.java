package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

// Sent by the host to the others
class PlayerLeft extends Message {
	private final int id;

	PlayerLeft(int id) {
		this.id = id;
	}

	@Override
	MessageType getType() {
		return MessageType.PLAYER_LEFT;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeInt(this.id);
	}

	static PlayerLeft read(DataInputStream input) throws IOException {
		return new PlayerLeft(input.readInt());
	}

	int getId() {
		return this.id;
	}
}
