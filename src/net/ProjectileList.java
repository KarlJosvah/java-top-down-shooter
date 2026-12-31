package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import java.util.List;
import java.util.ArrayList;

import config.EffectType;
import config.ThrowableType;

import game.ProjectileState;

// Sent by the host with each snapshot, on UDP: what was thrown and that the player can see. It would not always fit in the snapshot.
class ProjectileList extends Message {
	// More would not fit in a packet. The oldest ones are left out.
	static final int MAX_PROJECTILES = 70;
	// Added to the number of a bonus or malus: the throwables are before
	private static final int FIRST_EFFECT = 32;
	// With the number of the type
	private static final int LANDED_BIT = 128;

	private final int tick;
	private final List<ProjectileState> projectiles;

	ProjectileList(int tick, List<ProjectileState> projectiles) {
		this.tick = tick;
		this.projectiles = projectiles.subList(Math.max(0, projectiles.size() - ProjectileList.MAX_PROJECTILES), projectiles.size());
	}

	@Override
	MessageType getType() {
		return MessageType.PROJECTILE_LIST;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeInt(this.tick);
		output.writeByte(this.projectiles.size());
		for(ProjectileState projectile: this.projectiles) {
			output.writeShort(projectile.throwerId);
			output.writeInt(projectile.inputNumber);
			int number = projectile.effect == null ? projectile.type.ordinal() : ProjectileList.FIRST_EFFECT + projectile.effect.ordinal();
			output.writeByte(number | (projectile.isLanded ? ProjectileList.LANDED_BIT : 0));
			output.writeFloat((float) projectile.x);
			output.writeFloat((float) projectile.y);
		}
	}

	static ProjectileList read(DataInputStream input) throws IOException {
		int tick = input.readInt();
		int nbProjectiles = input.readUnsignedByte();
		List<ProjectileState> projectiles = new ArrayList<ProjectileState>();
		for(int i = 0; i < nbProjectiles; i++) {
			int throwerId = input.readUnsignedShort();
			int inputNumber = input.readInt();
			int bits = input.readUnsignedByte();
			int number = bits & ~ProjectileList.LANDED_BIT;
			boolean isEffect = number >= ProjectileList.FIRST_EFFECT;
			ThrowableType type = isEffect ? null : Protocol.getThrowableType(number);
			EffectType effect = isEffect ? Protocol.getEffectType(number - ProjectileList.FIRST_EFFECT) : null;
			projectiles.add(new ProjectileState(throwerId, inputNumber, type, effect, Protocol.checkFinite(input.readFloat()), Protocol.checkFinite(input.readFloat()), (bits & ProjectileList.LANDED_BIT) != 0));
		}
		return new ProjectileList(tick, projectiles);
	}

// ======================================================================================================================================================

	int getTick() {
		return this.tick;
	}

	List<ProjectileState> getProjectiles() {
		return this.projectiles;
	}
}
