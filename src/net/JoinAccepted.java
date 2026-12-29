package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

public class JoinAccepted extends Message {
	private final int playerId;
	private final long key;

	// key: a secret between the host and this player, for its UDP packets
	JoinAccepted(int playerId, long key) {
		this.playerId = playerId;
		this.key = key;
	}

// ======================================================================================================================================================

	@Override
	MessageType getType() {
		return MessageType.JOIN_ACCEPTED;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeInt(this.playerId);
		output.writeLong(this.key);
	}

	static JoinAccepted read(DataInputStream input) throws IOException {
		return new JoinAccepted(input.readInt(), input.readLong());
	}

// ======================================================================================================================================================

	public int getPlayerId() {
		return this.playerId;
	}

	long getKey() {
		return this.key;
	}
}
