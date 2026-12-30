package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashMap;

import config.GunType;

import game.Hit;
import game.Shot;
import game.GunState;
import game.GunSlotsState;
import game.Snapshot;
import game.LifeState;
import game.PlayerState;

// Sent by the host many times per second, on UDP. A lost one does not matter: the next one replaces it.
class SnapshotMessage extends Message {
	private final Snapshot snapshot;

	SnapshotMessage(Snapshot snapshot) {
		this.snapshot = snapshot;
	}

// ======================================================================================================================================================

	@Override
	MessageType getType() {
		return MessageType.SNAPSHOT;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeInt(this.snapshot.getTick());
		output.writeInt(this.snapshot.getLastInput());

		// Exact numbers: the player continues the calculation from here
		PlayerState own = this.snapshot.getOwnState();
		output.writeDouble(own.x);
		output.writeDouble(own.y);
		output.writeDouble(own.dodgeTimeLeft);
		output.writeDouble(own.dodgeDirectionX);
		output.writeDouble(own.dodgeDirectionY);
		double[] cooldowns = own.getDodgeCooldowns();
		output.writeByte(cooldowns.length);
		for(double cooldown: cooldowns) {
			output.writeDouble(cooldown);
		}
		SnapshotMessage.writeGuns(output, own.guns);
		output.writeInt(own.life.hp);
		output.writeInt(own.life.shield);
		// Only shown, so less exact
		output.writeFloat((float) own.life.respawnLeft);
		output.writeFloat((float) own.life.immunityLeft);
		output.writeFloat((float) own.life.unbreakableLeft);
		output.writeInt(own.life.spawnNumber);
		output.writeInt(own.life.hitNumber);
		output.writeFloat((float) own.life.hitAngle);
		output.writeDouble(own.pushX);
		output.writeDouble(own.pushY);

		output.writeByte(this.snapshot.getOthers().size());
		for(Map.Entry<Integer, Snapshot.Position> entry: this.snapshot.getOthers().entrySet()) {
			output.writeShort(entry.getKey());
			output.writeFloat((float) entry.getValue().x);
			output.writeFloat((float) entry.getValue().y);
			output.writeFloat((float) entry.getValue().angle);
			// The end of the spawn number is enough to see that it changes
			output.writeByte((entry.getValue().spawnNumber & 63) << 2 | (entry.getValue().isUnbreakable ? 2 : 0) | (entry.getValue().isImmune ? 1 : 0));
		}

		output.writeByte(this.snapshot.getShots().size());
		for(Shot shot: this.snapshot.getShots()) {
			output.writeShort(shot.shooterId);
			output.writeInt(shot.inputNumber);
			// Its age, smaller to send
			output.writeShort(Math.min(65535, this.snapshot.getTick() - shot.tick));
			output.writeByte(shot.gun.ordinal());
			output.writeFloat((float) shot.x);
			output.writeFloat((float) shot.y);
			output.writeFloat((float) shot.angle);
			output.writeFloat((float) shot.spread);
		}
		output.writeByte(this.snapshot.getHits().size());
		for(Hit hit: this.snapshot.getHits()) {
			output.writeShort(hit.shooterId);
			output.writeInt(hit.inputNumber);
			output.writeByte(hit.pellet);
			output.writeByte(this.snapshot.getTick() - hit.tick);
			output.writeFloat((float) hit.distance);
		}
	}

	private static void writeGuns(DataOutputStream output, GunSlotsState guns) throws IOException {
		output.writeByte(guns.selected);
		output.writeDouble(guns.switchLeft);
		output.writeByte(guns.getNbSlots());
		for(int i = 0; i < guns.getNbSlots(); i++) {
			GunState gun = guns.getGun(i);
			output.writeBoolean(gun != null);
			if(gun != null) {
				output.writeByte(gun.type.ordinal());
				output.writeInt(gun.magazine);
				output.writeInt(gun.ammo);
				output.writeDouble(gun.cooldown);
				output.writeDouble(gun.reloadLeft);
				output.writeDouble(gun.recoil);
				output.writeBoolean(gun.wasTriggerHeld);
				Protocol.writeAccessories(output, gun.accessories);
			}
		}
	}

	private static GunSlotsState readGuns(DataInputStream input) throws IOException {
		int selected = input.readUnsignedByte();
		double switchLeft = Protocol.checkFinite(input.readDouble());
		GunState[] guns = new GunState[input.readUnsignedByte()];
		if(selected >= guns.length) {
			throw new IOException("gun slot " + selected + " of " + guns.length);
		}
		for(int i = 0; i < guns.length; i++) {
			if(input.readBoolean()) {
				guns[i] = new GunState(Protocol.readGunType(input), input.readInt(), input.readInt(), Protocol.checkFinite(input.readDouble()), Protocol.checkFinite(input.readDouble()), Protocol.checkFinite(input.readDouble()), input.readBoolean(), Protocol.readAccessories(input));
			}
		}
		return new GunSlotsState(guns, selected, switchLeft);
	}

	static SnapshotMessage read(DataInputStream input) throws IOException {
		int tick = input.readInt();
		int lastInput = input.readInt();

		double[] own = new double[5];
		for(int i = 0; i < own.length; i++) {
			own[i] = Protocol.checkFinite(input.readDouble());
		}
		double[] cooldowns = new double[input.readUnsignedByte()];
		for(int i = 0; i < cooldowns.length; i++) {
			cooldowns[i] = Protocol.checkFinite(input.readDouble());
		}
		GunSlotsState guns = SnapshotMessage.readGuns(input);
		LifeState life = new LifeState(input.readInt(), input.readInt(), Protocol.checkFinite(input.readFloat()), Protocol.checkFinite(input.readFloat()), Protocol.checkFinite(input.readFloat()), input.readInt(), input.readInt(), Protocol.checkFinite(input.readFloat()));
		double pushX = Protocol.checkFinite(input.readDouble());
		double pushY = Protocol.checkFinite(input.readDouble());

		int nbOthers = input.readUnsignedByte();
		Map<Integer, Snapshot.Position> others = new LinkedHashMap<Integer, Snapshot.Position>();
		for(int i = 0; i < nbOthers; i++) {
			int id = input.readUnsignedShort();
			double x = Protocol.checkFinite(input.readFloat());
			double y = Protocol.checkFinite(input.readFloat());
			double angle = Protocol.checkFinite(input.readFloat());
			int spawn = input.readUnsignedByte();
			others.put(id, new Snapshot.Position(x, y, angle, (spawn & 1) != 0, (spawn & 2) != 0, spawn >> 2));
		}
		return new SnapshotMessage(new Snapshot(tick, lastInput, new PlayerState(own[0], own[1], own[2], own[3], own[4], cooldowns, guns, life, pushX, pushY), others, SnapshotMessage.readShots(input, tick), SnapshotMessage.readHits(input, tick)));
	}

	private static List<Shot> readShots(DataInputStream input, int tick) throws IOException {
		List<Shot> result = new ArrayList<Shot>();
		int nbShots = input.readUnsignedByte();
		for(int i = 0; i < nbShots; i++) {
			int shooterId = input.readUnsignedShort();
			int inputNumber = input.readInt();
			int age = input.readUnsignedShort();
			GunType gun = Protocol.readGunType(input);
			double x = Protocol.checkFinite(input.readFloat());
			double y = Protocol.checkFinite(input.readFloat());
			double angle = Protocol.checkFinite(input.readFloat());
			result.add(new Shot(shooterId, inputNumber, tick - age, gun, x, y, angle, Protocol.checkFinite(input.readFloat())));
		}
		return result;
	}

	private static List<Hit> readHits(DataInputStream input, int tick) throws IOException {
		List<Hit> result = new ArrayList<Hit>();
		int nbHits = input.readUnsignedByte();
		for(int i = 0; i < nbHits; i++) {
			int shooterId = input.readUnsignedShort();
			int inputNumber = input.readInt();
			int pellet = input.readUnsignedByte();
			int age = input.readUnsignedByte();
			result.add(new Hit(shooterId, inputNumber, pellet, tick - age, Protocol.checkFinite(input.readFloat())));
		}
		return result;
	}

// ======================================================================================================================================================

	Snapshot getSnapshot() {
		return this.snapshot;
	}
}
