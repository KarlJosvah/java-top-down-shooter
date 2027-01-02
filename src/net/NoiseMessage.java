package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import java.awt.geom.Point2D;

import game.Noise;
import game.Weapon;

// Sent by the host, only to a player who hears it
class NoiseMessage extends Message {
	private final Noise noise;

	NoiseMessage(Noise noise) {
		this.noise = noise;
	}

	@Override
	MessageType getType() {
		return MessageType.NOISE;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeInt(this.noise.areaNumber);
		output.writeByte(this.noise.kind.ordinal());
		Protocol.writeWeapon(output, this.noise.weapon);
		output.writeInt(this.noise.tick);
		output.writeFloat((float) this.noise.x);
		output.writeFloat((float) this.noise.y);
		output.writeBoolean(this.noise.isHighlighted);
		output.writeBoolean(this.noise.isOwn);
		output.writeBoolean(this.noise.realPlace != null);
		if(this.noise.realPlace != null) {
			output.writeFloat((float) this.noise.realPlace.getX());
			output.writeFloat((float) this.noise.realPlace.getY());
		}
	}

	static NoiseMessage read(DataInputStream input) throws IOException {
		int areaNumber = input.readInt();
		int kind = input.readUnsignedByte();
		if(kind >= Noise.Kind.values().length) {
			throw new IOException("unknown noise " + kind);
		}
		Weapon weapon = Protocol.readWeapon(input);
		if(kind == Noise.Kind.SHOT.ordinal() && (weapon == null || weapon.gun == null) || kind == Noise.Kind.BLAST.ordinal() && (weapon == null || weapon.throwable == null)) {
			throw new IOException("noise without its weapon");
		}
		int tick = input.readInt();
		double x = Protocol.checkFinite(input.readFloat());
		double y = Protocol.checkFinite(input.readFloat());
		boolean isHighlighted = input.readBoolean();
		boolean isOwn = input.readBoolean();
		Point2D realPlace = input.readBoolean() ? new Point2D.Double(Protocol.checkFinite(input.readFloat()), Protocol.checkFinite(input.readFloat())) : null;
		return new NoiseMessage(new Noise(areaNumber, Noise.Kind.values()[kind], weapon, tick, x, y, realPlace, isHighlighted, isOwn));
	}

	Noise getNoise() {
		return this.noise;
	}
}
