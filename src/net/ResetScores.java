package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

// Sent by a player to ask for it, then by the host to everyone: kills, deaths and damage go back to 0
class ResetScores extends Message {
	// To everyone
	static final int ALL = 0;

	private final int playerId;

	// playerId: whose scores, or ALL. The host only reads if it is ALL: it knows who asks.
	ResetScores(int playerId) {
		this.playerId = playerId;
	}

	@Override
	MessageType getType() {
		return MessageType.RESET_SCORES;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeInt(this.playerId);
	}

	static ResetScores read(DataInputStream input) throws IOException {
		return new ResetScores(input.readInt());
	}

	int getPlayerId() {
		return this.playerId;
	}
}
