package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

// Sent by the host to everyone
class PlayerRespawned extends Message {
	private final int id;

	PlayerRespawned(int id) {
		this.id = id;
	}

	@Override
	MessageType getType() {
		return MessageType.PLAYER_RESPAWNED;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeInt(this.id);
	}

	static PlayerRespawned read(DataInputStream input) throws IOException {
		return new PlayerRespawned(input.readInt());
	}

	int getId() {
		return this.id;
	}
}
