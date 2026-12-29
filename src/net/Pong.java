package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

// Answer of a player to a Ping
class Pong extends Message {
	private final long key;
	private final long sentNano;

	// key: the secret given by the host, to know who sends this. sentNano: the number of the Ping
	Pong(long key, long sentNano) {
		this.key = key;
		this.sentNano = sentNano;
	}

	@Override
	MessageType getType() {
		return MessageType.PONG;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeLong(this.key);
		output.writeLong(this.sentNano);
	}

	static Pong read(DataInputStream input) throws IOException {
		return new Pong(input.readLong(), input.readLong());
	}

	long getKey() {
		return this.key;
	}

	long getSentNano() {
		return this.sentNano;
	}
}
