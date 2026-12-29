package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

// First message of a client. The mark and the version must stay at the start in every version of the game.
public class JoinRequest extends Message {
	private final int version;
	private final String name;
	private final int color;

	public JoinRequest(String name, int color) {
		this(Protocol.VERSION, name, color);
	}

	JoinRequest(int version, String name, int color) {
		this.version = version;
		this.name = name;
		this.color = color;
	}

// ======================================================================================================================================================

	@Override
	MessageType getType() {
		return MessageType.JOIN_REQUEST;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeInt(Protocol.MARK);
		output.writeInt(this.version);
		output.writeUTF(this.name);
		output.writeInt(this.color);
	}

	static JoinRequest read(DataInputStream input) throws IOException {
		Protocol.checkMark(input);
		int version = input.readInt();
		if(version != Protocol.VERSION) {
			// The rest can be different: only the version is needed to refuse it
			input.skipBytes(input.available());
			return new JoinRequest(version, "", 0);
		}
		return new JoinRequest(version, input.readUTF(), input.readInt());
	}

// ======================================================================================================================================================

	public int getVersion() {
		return this.version;
	}

	public String getName() {
		return this.name;
	}

	// 0xRRGGBB
	public int getColor() {
		return this.color;
	}
}
