package game;

import config.MatchConfig;

// HP and shield of a player, from its spawn to its death
class Life {
	private final MatchConfig config;
	private LifeState state;

	Life(MatchConfig config) {
		this.config = config;
		this.state = this.createNew(0, 0);
	}

	private LifeState createNew(int spawnNumber, int hitNumber) {
		return new LifeState(this.config.playerHp.get(), this.config.startingShield.get(), 0, this.config.spawnImmunity.get(), spawnNumber, hitNumber, 0);
	}

// ======================================================================================================================================================

	void spawn() {
		this.state = this.createNew(this.state.spawnNumber + 1, this.state.hitNumber);
	}

	// Returns true when a dead player must respawn
	boolean tick(double elapsedSecond) {
		LifeState old = this.state;
		double respawnLeft = Timer.countDown(old.respawnLeft, elapsedSecond);
		double immunityLeft = Timer.countDown(old.immunityLeft, elapsedSecond);
		this.state = new LifeState(old.hp, old.shield, respawnLeft, immunityLeft, old.spawnNumber, old.hitNumber, old.hitAngle);
		return old.isDead() && respawnLeft == 0;
	}

	boolean canBeHurt() {
		return !this.state.isDead() && !this.state.isImmune();
	}

	// The shield absorbs first, and the rest goes to the HP. Returns true if the player dies from it.
	// hitAngle: from the player to the shooter
	boolean takeDamage(int damage, double hitAngle) {
		LifeState old = this.state;
		if(!this.canBeHurt()) {
			return false;
		}
		int absorbed = Math.min(old.shield, damage);
		int hp = Math.max(0, old.hp - (damage - absorbed));
		double respawnLeft = hp == 0 ? this.config.respawnDelay.get() : 0;
		this.state = new LifeState(hp, old.shield - absorbed, respawnLeft, 0, old.spawnNumber, old.hitNumber + 1, hitAngle);
		return hp == 0;
	}

// ======================================================================================================================================================

	LifeState getState() {
		return this.state;
	}

	void setState(LifeState state) {
		this.state = state;
	}
}
