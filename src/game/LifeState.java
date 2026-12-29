package game;

// Everything that changes in the life of a player. Only the host decides it.
public class LifeState {
	public final int hp;
	public final int shield;
	public final double respawnLeft;
	public final double immunityLeft;
	// Another number means that the player is somewhere else, without having moved there
	public final int spawnNumber;

	public LifeState(int hp, int shield, double respawnLeft, double immunityLeft, int spawnNumber) {
		this.hp = hp;
		this.shield = shield;
		this.respawnLeft = respawnLeft;
		this.immunityLeft = immunityLeft;
		this.spawnNumber = spawnNumber;
	}

	public boolean isDead() {
		return this.hp <= 0;
	}

	public boolean isImmune() {
		return this.immunityLeft > 0;
	}
}
