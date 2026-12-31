package game;

import config.MatchConfig;

// HP and shield of a player, from its spawn to its death
class Life {
	private static final double EPSILON = 1E-9;

	private final MatchConfig config;
	private LifeState state;
	// Seconds since the shield came back, or since it was full. Only used by the host
	private double regenerationTime = 0;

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

	// Only the host calls it
	void regenerateShield(double elapsedSecond) {
		LifeState old = this.state;
		int maximum = this.config.maximumShield.get();
		if(!this.config.shieldRegeneration.get() || old.isDead() || old.shield >= maximum) {
			this.regenerationTime = 0;
			return;
		}
		this.regenerationTime += elapsedSecond;
		if(this.regenerationTime >= this.config.shieldRegenerationInterval.get() - Life.EPSILON) {
			this.regenerationTime = 0;
			int shield = Math.min(maximum, old.shield + this.config.shieldRegenerationAmount.get());
			this.state = new LifeState(old.hp, shield, old.respawnLeft, old.immunityLeft, old.unbreakableLeft, old.spawnNumber, old.hitNumber, old.hitAngle);
		}
	}

	// The own player does it after each input, to guess when it can attack. The host does it in tick.
	void tickImmunity(double elapsedSecond) {
		LifeState old = this.state;
		this.state = new LifeState(old.hp, old.shield, old.respawnLeft, Timer.countDown(old.immunityLeft, elapsedSecond), old.unbreakableLeft, old.spawnNumber, old.hitNumber, old.hitAngle);
	}

	boolean canAttack() {
		return !this.state.isImmune() || this.config.attackDuringImmunity.get();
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

	// Asked by the player: nothing protects from it
	void giveUp() {
		LifeState old = this.state;
		this.state = new LifeState(0, 0, this.config.respawnDelay.get(), 0, 0, old.spawnNumber, old.hitNumber, old.hitAngle);
	}

	// Does nothing for a dead player. maximum: with the bonuses
	void heal(int nbHp, int maximum) {
		if(!this.state.isDead()) {
			this.setHp(Math.max(this.state.hp, Math.min(maximum, this.state.hp + nbHp)));
		}
	}

	// When the maximum becomes smaller
	void limitHp(int maximum) {
		this.setHp(Math.min(maximum, this.state.hp));
	}

	private void setHp(int hp) {
		LifeState old = this.state;
		this.state = new LifeState(hp, old.shield, old.respawnLeft, old.immunityLeft, old.unbreakableLeft, old.spawnNumber, old.hitNumber, old.hitAngle);
	}

	// It ignores the normal shield, unless the config says otherwise. Returns true if the player dies from it.
	boolean takePoison(int nbHp) {
		if(!this.canBeHurt() || this.state.isUnbreakable()) {
			return false;
		}
		LifeState old = this.state;
		int absorbed = this.config.poisonThroughShield.get() ? 0 : Math.min(old.shield, nbHp);
		int hp = Math.max(this.config.poisonCanKill.get() ? 0 : 1, old.hp - (nbHp - absorbed));
		this.state = new LifeState(hp, old.shield - absorbed, hp == 0 ? this.config.respawnDelay.get() : 0, 0, 0, old.spawnNumber, old.hitNumber, old.hitAngle);
		return hp == 0;
	}

	// Returns false if the player does not need it. maximumHp: with the bonuses
	boolean use(PickupType type, int maximumHp) {
		LifeState old = this.state;
		int hp = old.hp;
		int shield = old.shield;
		double unbreakableLeft = old.unbreakableLeft;
		switch(type) {
			case HEAL:
				hp = Math.min(maximumHp, old.hp + this.config.healAmount.get());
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
