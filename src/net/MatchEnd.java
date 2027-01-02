package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

// Sent by the host just before it closes, to everyone or to the player that it removes. The last scores come before it.
public class MatchEnd extends Message {
	public enum Reason {
		TIME_UP,
		HOST_QUIT,
		// A player has enough kills
		GOAL_REACHED,
		// Only for one player, who did nothing: the others go on
		AFK
	}

	private final Reason reason;

	MatchEnd(Reason reason) {
		this.reason = reason;
	}

	@Override
	MessageType getType() {
		return MessageType.MATCH_END;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeByte(this.reason.ordinal());
	}

	static MatchEnd read(DataInputStream input) throws IOException {
		int reason = input.readUnsignedByte();
		if(reason >= Reason.values().length) {
			throw new IOException("end of match for the reason " + reason);
		}
		return new MatchEnd(Reason.values()[reason]);
	}

	Reason getReason() {
		return this.reason;
	}
}
