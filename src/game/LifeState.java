package game;

// Everything that changes in the life of a player. Only the host decides it.
public class LifeState {
	public final int hp;
	public final int shield;
	public final double respawnLeft;
	public final double immunityLeft;
	// Seconds left for the unbreakable shield. The normal one does not change during this time.
	public final double unbreakableLeft;
	// Another number means that the player is somewhere else, without having moved there
	public final int spawnNumber;
	// Another number means a new hit. The angle goes from the player to the shooter, in radians.
	public final int hitNumber;
	public final double hitAngle;

	public LifeState(int hp, int shield, double respawnLeft, double immunityLeft, double unbreakableLeft, int spawnNumber, int hitNumber, double hitAngle) {
		this.hp = hp;
		this.shield = shield;
		this.respawnLeft = respawnLeft;
		this.immunityLeft = immunityLeft;
		this.unbreakableLeft = unbreakableLeft;
		this.spawnNumber = spawnNumber;
		this.hitNumber = hitNumber;
		this.hitAngle = hitAngle;
	}

	// Everything that can still be taken
	int getTotal() {
		return this.hp + this.shield;
	}

	public boolean isDead() {
		return this.hp <= 0;
	}

	public boolean isImmune() {
		return this.immunityLeft > 0;
	}

	public boolean isUnbreakable() {
		return this.unbreakableLeft > 0;
	}
}
