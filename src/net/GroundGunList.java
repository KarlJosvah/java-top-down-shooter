package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import java.util.List;
import java.util.ArrayList;

import game.GroundGun;

// Sent by the host to one player when the guns on the ground that it can see or pick up change: all of them
class GroundGunList extends Message {
	private final List<GroundGun> guns;

	GroundGunList(List<GroundGun> guns) {
		this.guns = guns;
	}

	@Override
	MessageType getType() {
		return MessageType.GROUND_GUN_LIST;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeShort(this.guns.size());
		for(GroundGun gun: this.guns) {
			output.writeInt(gun.id);
			output.writeByte(gun.type.ordinal());
			output.writeFloat((float) gun.x);
			output.writeFloat((float) gun.y);
		}
	}

	static GroundGunList read(DataInputStream input) throws IOException {
		List<GroundGun> guns = new ArrayList<GroundGun>();
		int nbGuns = input.readUnsignedShort();
		for(int i = 0; i < nbGuns; i++) {
			guns.add(new GroundGun(input.readInt(), Protocol.readGunType(input), Protocol.checkFinite(input.readFloat()), Protocol.checkFinite(input.readFloat())));
		}
		return new GroundGunList(guns);
	}

	List<GroundGun> getGuns() {
		return this.guns;
	}
}
