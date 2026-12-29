package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

// Sent by the host on UDP. The player answers at once with a Pong.
class Ping extends Message {
	private final long sentNano;

	// sentNano: clock of the host, only it understands this number
	Ping(long sentNano) {
		this.sentNano = sentNano;
	}

	@Override
	MessageType getType() {
		return MessageType.PING;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeLong(this.sentNano);
	}

	static Ping read(DataInputStream input) throws IOException {
		return new Ping(input.readLong());
	}

	long getSentNano() {
		return this.sentNano;
	}
}
