package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import game.Explosion;

// Sent by the host to the thrower, and to those who can see it
class ExplosionMessage extends Message {
	private final Explosion explosion;

	ExplosionMessage(Explosion explosion) {
		this.explosion = explosion;
	}

	@Override
	MessageType getType() {
		return MessageType.EXPLOSION;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeInt(this.explosion.throwerId);
		output.writeInt(this.explosion.inputNumber);
		output.writeByte(this.explosion.type.ordinal());
		output.writeInt(this.explosion.tick);
		output.writeFloat((float) this.explosion.x);
		output.writeFloat((float) this.explosion.y);
	}

	static ExplosionMessage read(DataInputStream input) throws IOException {
		return new ExplosionMessage(new Explosion(input.readInt(), input.readInt(), Protocol.getThrowableType(input.readUnsignedByte()), input.readInt(), Protocol.checkFinite(input.readFloat()), Protocol.checkFinite(input.readFloat())));
	}

	Explosion getExplosion() {
		return this.explosion;
	}
}
