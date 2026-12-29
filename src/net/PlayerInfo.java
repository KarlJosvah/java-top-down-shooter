package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import config.PlayerConfig;

// Sent by the host to everyone: a player is here. Also used for the player who receives it.
public class PlayerInfo extends Message {
	private final int id;
	private final String name;
	private final int color;

	PlayerInfo(int id, String name, int color) {
		this.id = id;
		this.name = name;
		this.color = color;
	}

// ======================================================================================================================================================

	@Override
	MessageType getType() {
		return MessageType.PLAYER_INFO;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeInt(this.id);
		output.writeUTF(this.name);
		output.writeInt(this.color);
	}

	static PlayerInfo read(DataInputStream input) throws IOException {
		PlayerInfo result = new PlayerInfo(input.readInt(), input.readUTF(), input.readInt());
		if(!PlayerConfig.isValidName(result.name)) {
			throw new IOException("player name that is not valid");
		}
		return result;
	}

// ======================================================================================================================================================

	public int getId() {
		return this.id;
	}

	public String getName() {
		return this.name;
	}

	// 0xRRGGBB
	public int getColor() {
		return this.color;
	}
}
