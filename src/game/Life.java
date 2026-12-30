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
		return new LifeState(this.config.playerHp.get(), this.config.startingShield.get(), 0, this.config.spawnImmunity.get(), 0, spawnNumber, hitNumber, 0);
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
		double unbreakableLeft = Timer.countDown(old.unbreakableLeft, elapsedSecond);
		this.state = new LifeState(old.hp, old.shield, respawnLeft, immunityLeft, unbreakableLeft, old.spawnNumber, old.hitNumber, old.hitAngle);
		return old.isDead() && respawnLeft == 0;
	}

	boolean canBeHurt() {
		return !this.state.isDead() && !this.state.isImmune();
	}

	// The shield absorbs first, and the rest goes to the HP. An unbreakable one absorbs everything. Returns true if the player dies from it.
	// hitAngle: from the player to the shooter
	boolean takeDamage(int damage, double hitAngle) {
		LifeState old = this.state;
		if(!this.canBeHurt()) {
			return false;
		}
		int taken = old.isUnbreakable() ? 0 : damage;
		int absorbed = Math.min(old.shield, taken);
		int hp = Math.max(0, old.hp - (taken - absorbed));
		double respawnLeft = hp == 0 ? this.config.respawnDelay.get() : 0;
		this.state = new LifeState(hp, old.shield - absorbed, respawnLeft, 0, old.unbreakableLeft, old.spawnNumber, old.hitNumber + 1, hitAngle);
		return hp == 0;
	}

	// Returns false if the player does not need it
	boolean use(PickupType type) {
		LifeState old = this.state;
		int hp = old.hp;
		int shield = old.shield;
		double unbreakableLeft = old.unbreakableLeft;
		switch(type) {
			case HEAL:
				hp = Math.min(this.config.playerHp.get(), old.hp + this.config.healAmount.get());
				break;
			case SHIELD:
				shield = this.config.maximumShield.get();
				break;
			default:
				// Another one starts the time again, without adding it
				unbreakableLeft = this.config.unbreakableShieldDuration.get();
		}
		if(old.isDead() || hp <= old.hp && shield <= old.shield && unbreakableLeft <= old.unbreakableLeft) {
			return false;
		}
		this.state = new LifeState(hp, shield, old.respawnLeft, old.immunityLeft, unbreakableLeft, old.spawnNumber, old.hitNumber, old.hitAngle);
		return true;
	}

// ======================================================================================================================================================

	LifeState getState() {
		return this.state;
	}

	void setState(LifeState state) {
		this.state = state;
	}
}
