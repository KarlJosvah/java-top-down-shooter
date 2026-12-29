package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

public class JoinAccepted extends Message {
	private final int playerId;

	JoinAccepted(int playerId) {
		this.playerId = playerId;
	}

// ======================================================================================================================================================

	@Override
	MessageType getType() {
		return MessageType.JOIN_ACCEPTED;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeInt(this.playerId);
	}

	static JoinAccepted read(DataInputStream input) throws IOException {
		return new JoinAccepted(input.readInt());
	}

// ======================================================================================================================================================

	public int getPlayerId() {
		return this.playerId;
	}
}
