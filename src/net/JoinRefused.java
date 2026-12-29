package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

// Answer of the host, just before it closes the connection. Its content must stay the same in every version of the game.
public class JoinRefused extends Message {
	// Only add new ones at the end
	public enum Reason {
		OTHER_VERSION,
		INVALID_REQUEST,
		SERVER_FULL
	}

	private final Reason reason;
	private final int hostVersion;

	JoinRefused(Reason reason) {
		this(reason, Protocol.VERSION);
	}

	private JoinRefused(Reason reason, int hostVersion) {
		this.reason = reason;
		this.hostVersion = hostVersion;
	}

// ======================================================================================================================================================

	@Override
	MessageType getType() {
		return MessageType.JOIN_REFUSED;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeInt(this.hostVersion);
		output.writeByte(this.reason.ordinal());
	}

	static JoinRefused read(DataInputStream input) throws IOException {
		int hostVersion = input.readInt();
		int reason = input.readUnsignedByte();
		Reason[] reasons = Reason.values();
		// Only a newer host can have a reason that is not known here
		return new JoinRefused(reason < reasons.length ? reasons[reason] : Reason.OTHER_VERSION, hostVersion);
	}

// ======================================================================================================================================================

	public Reason getReason() {
		return this.reason;
	}

	public int getHostVersion() {
		return this.hostVersion;
	}
}
