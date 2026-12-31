package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import game.DamageNumber;

// Sent by the host, only to the player who made this damage
class DamageMessage extends Message {
	private final DamageNumber number;

	DamageMessage(DamageNumber number) {
		this.number = number;
	}

	@Override
	MessageType getType() {
		return MessageType.DAMAGE;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeInt(this.number.attackerId);
		output.writeInt(this.number.inputNumber);
		output.writeInt(this.number.targetId);
		output.writeInt(this.number.tick);
		output.writeFloat((float) this.number.x);
		output.writeFloat((float) this.number.y);
		output.writeInt(this.number.damage);
		output.writeBoolean(this.number.isHighlighted);
	}

	static DamageMessage read(DataInputStream input) throws IOException {
		return new DamageMessage(new DamageNumber(input.readInt(), input.readInt(), input.readInt(), input.readInt(), Protocol.checkFinite(input.readFloat()), Protocol.checkFinite(input.readFloat()), input.readInt(), input.readBoolean()));
	}

	DamageNumber getNumber() {
		return this.number;
	}
}
