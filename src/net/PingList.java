package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import java.util.Map;
import java.util.LinkedHashMap;

// Sent by the host to everyone: the pings that it measured, in milliseconds, by player id
class PingList extends Message {
	static final int MAX_PING = 9999;

	private final Map<Integer, Integer> pings;

	PingList(Map<Integer, Integer> pings) {
		this.pings = pings;
	}

	@Override
	MessageType getType() {
		return MessageType.PING_LIST;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeByte(this.pings.size());
		for(Map.Entry<Integer, Integer> entry: this.pings.entrySet()) {
			output.writeInt(entry.getKey());
			output.writeShort(entry.getValue());
		}
	}

	static PingList read(DataInputStream input) throws IOException {
		Map<Integer, Integer> pings = new LinkedHashMap<Integer, Integer>();
		int nbPings = input.readUnsignedByte();
		for(int i = 0; i < nbPings; i++) {
			pings.put(input.readInt(), input.readUnsignedShort());
		}
		return new PingList(pings);
	}

	Map<Integer, Integer> getPings() {
		return this.pings;
	}
}
