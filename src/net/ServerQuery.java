package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

// Sent to the whole LAN: every server answers with a ServerInfo.
// Its content must stay the same in every version of the game.
class ServerQuery extends Message {
	@Override
	MessageType getType() {
		return MessageType.SERVER_QUERY;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeInt(Protocol.MARK);
	}

	static ServerQuery read(DataInputStream input) throws IOException {
		Protocol.checkMark(input);
		return new ServerQuery();
	}
}
