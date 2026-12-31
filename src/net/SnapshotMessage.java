package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.LinkedHashMap;

import config.GunType;
import config.EffectType;
import config.ThrowableType;

import game.Hit;
import game.Shot;
import game.GunState;
import game.GunSlotsState;
import game.Snapshot;
import game.LifeState;
import game.PlayerState;
import game.EffectsState;
import game.ThrowableSlotsState;

// Sent by the host many times per second, on UDP. A lost one does not matter: the next one replaces it.
class SnapshotMessage extends Message {
	// With the number of the gun of a shot
	private static final int POWERFUL_BIT = 64;
	private static final int FAST_BIT = 128;
	// With the number of the effect of a player
	private static final int HIGHLIGHT_BIT = 128;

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
		SnapshotMessage.writeEffects(output, own.effects);
		SnapshotMessage.writeThrowables(output, own.throwables);
		output.writeShort(own.flashTicks);

		output.writeByte(this.snapshot.getOthers().size());
		for(Map.Entry<Integer, Snapshot.Position> entry: this.snapshot.getOthers().entrySet()) {
			output.writeShort(entry.getKey());
			output.writeFloat((float) entry.getValue().x);
			output.writeFloat((float) entry.getValue().y);
			output.writeFloat((float) entry.getValue().angle);
			// The end of the spawn number is enough to see that it changes
			output.writeByte((entry.getValue().spawnNumber & 63) << 2 | (entry.getValue().isUnbreakable ? 2 : 0) | (entry.getValue().isImmune ? 1 : 0));
			// 0 for none
			output.writeByte((entry.getValue().shownEffect == null ? 0 : entry.getValue().shownEffect.ordinal() + 1) | (entry.getValue().isHighlighted ? SnapshotMessage.HIGHLIGHT_BIT : 0));
		}

		output.writeByte(this.snapshot.getShots().size());
		for(Shot shot: this.snapshot.getShots()) {
			output.writeShort(shot.shooterId);
			output.writeInt(shot.inputNumber);
			// Its age, smaller to send
			output.writeShort(Math.min(65535, this.snapshot.getTick() - shot.tick));
			output.writeByte(shot.gun.ordinal() | (shot.isPowerful ? SnapshotMessage.POWERFUL_BIT : 0) | (shot.isFast ? SnapshotMessage.FAST_BIT : 0));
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

	// Only the active ones, after one bit for each type
	private static void writeEffects(DataOutputStream output, EffectsState effects) throws IOException {
		int bits = 0;
		for(EffectType type: EffectType.values()) {
			bits |= effects.isActive(type) ? 1 << type.ordinal() : 0;
		}
		output.writeShort(bits);
		for(EffectType type: EffectType.values()) {
			if(effects.isActive(type)) {
				output.writeShort(effects.getTicksLeft(type));
			}
		}
	}

	private static EffectsState readEffects(DataInputStream input) throws IOException {
		int bits = input.readUnsignedShort();
		int[] ticksLeft = new int[EffectType.values().length];
		if(bits >> ticksLeft.length != 0) {
			throw new IOException("unknown effects " + bits);
		}
		for(int i = 0; i < ticksLeft.length; i++) {
			ticksLeft[i] = (bits & 1 << i) != 0 ? input.readUnsignedShort() : 0;
		}
		return new EffectsState(ticksLeft);
	}

	private static void writeThrowables(DataOutputStream output, ThrowableSlotsState throwables) throws IOException {
		output.writeByte(throwables.getNbSlots());
		// Without a selection: 0
		output.writeByte(throwables.selected + 1);
		output.writeBoolean(throwables.isButtonUsed);
		for(int i = 0; i < throwables.getNbSlots(); i++) {
			output.writeByte(throwables.getCount(i));
			output.writeByte(throwables.getType(i) == null ? 0 : throwables.getType(i).ordinal());
		}
		output.writeByte(throwables.getNbEffectSlots());
		for(int i = 0; i < throwables.getNbEffectSlots(); i++) {
			// 0 for an empty slot
			output.writeByte(throwables.getEffect(i) == null ? 0 : throwables.getEffect(i).ordinal() + 1);
		}
	}

	private static ThrowableSlotsState readThrowables(DataInputStream input) throws IOException {
		ThrowableType[] types = new ThrowableType[input.readUnsignedByte()];
		int[] counts = new int[types.length];
		int selected = input.readUnsignedByte() - 1;
		boolean isButtonUsed = input.readBoolean();
		for(int i = 0; i < types.length; i++) {
			counts[i] = input.readUnsignedByte();
			ThrowableType type = Protocol.getThrowableType(input.readUnsignedByte());
			types[i] = counts[i] == 0 ? null : type;
		}
		EffectType[] effects = new EffectType[input.readUnsignedByte()];
		for(int i = 0; i < effects.length; i++) {
			int number = input.readUnsignedByte();
			effects[i] = number == 0 ? null : Protocol.getEffectType(number - 1);
		}
		// A selected slot that is empty or unknown does nothing: see ThrowableSlots
		return new ThrowableSlotsState(types, counts, effects, selected, isButtonUsed);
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
		EffectsState effects = SnapshotMessage.readEffects(input);
		ThrowableSlotsState throwables = SnapshotMessage.readThrowables(input);
		int flashTicks = input.readUnsignedShort();

		int nbOthers = input.readUnsignedByte();
		Map<Integer, Snapshot.Position> others = new LinkedHashMap<Integer, Snapshot.Position>();
		for(int i = 0; i < nbOthers; i++) {
			int id = input.readUnsignedShort();
			double x = Protocol.checkFinite(input.readFloat());
			double y = Protocol.checkFinite(input.readFloat());
			double angle = Protocol.checkFinite(input.readFloat());
			int spawn = input.readUnsignedByte();
			int bits = input.readUnsignedByte();
			int effect = bits & ~SnapshotMessage.HIGHLIGHT_BIT;
			if(effect > EffectType.values().length) {
				throw new IOException("unknown effect " + effect);
			}
			others.put(id, new Snapshot.Position(x, y, angle, (spawn & 1) != 0, (spawn & 2) != 0, spawn >> 2, effect == 0 ? null : EffectType.values()[effect - 1], (bits & SnapshotMessage.HIGHLIGHT_BIT) != 0));
		}
		return new SnapshotMessage(new Snapshot(tick, lastInput, new PlayerState(own[0], own[1], own[2], own[3], own[4], cooldowns, guns, life, pushX, pushY, effects, throwables, flashTicks), others, SnapshotMessage.readShots(input, tick), SnapshotMessage.readHits(input, tick)));
	}

	private static List<Shot> readShots(DataInputStream input, int tick) throws IOException {
		List<Shot> result = new ArrayList<Shot>();
		int nbShots = input.readUnsignedByte();
		for(int i = 0; i < nbShots; i++) {
			int shooterId = input.readUnsignedShort();
			int inputNumber = input.readInt();
			int age = input.readUnsignedShort();
			int bits = input.readUnsignedByte();
			int gun = bits & ~(SnapshotMessage.POWERFUL_BIT | SnapshotMessage.FAST_BIT);
			if(gun >= GunType.values().length) {
				throw new IOException("unknown gun " + gun);
			}
			double x = Protocol.checkFinite(input.readFloat());
			double y = Protocol.checkFinite(input.readFloat());
			double angle = Protocol.checkFinite(input.readFloat());
			result.add(new Shot(shooterId, inputNumber, tick - age, GunType.values()[gun], x, y, angle, Protocol.checkFinite(input.readFloat()), (bits & SnapshotMessage.POWERFUL_BIT) != 0, (bits & SnapshotMessage.FAST_BIT) != 0));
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
