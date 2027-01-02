package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import game.Weapon;

// Sent by the host to everyone
class PlayerKilled extends Message {
	private final int id;
	private final int killerId;
	private final Weapon weapon;

	// killerId: the same as id if the player killed itself, weapon: null if it is not told
	PlayerKilled(int id, int killerId, Weapon weapon) {
		this.id = id;
		this.killerId = killerId;
		this.weapon = weapon;
	}

	@Override
	MessageType getType() {
		return MessageType.PLAYER_KILLED;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeInt(this.id);
		output.writeInt(this.killerId);
		Protocol.writeWeapon(output, this.weapon);
	}

	static PlayerKilled read(DataInputStream input) throws IOException {
		return new PlayerKilled(input.readInt(), input.readInt(), Protocol.readWeapon(input));
	}

	// Null if it is not told
	Weapon getWeapon() {
		return this.weapon;
	}

	int getId() {
		return this.id;
	}

	int getKillerId() {
		return this.killerId;
	}
}
