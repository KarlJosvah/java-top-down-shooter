package game;

import config.EffectType;
import config.MatchConfig;

// Everything that changes a player for a while. Only the host starts them.
class Effects {
	private final MatchConfig config;
	private EffectsState state = EffectsState.NONE;

	Effects(MatchConfig config) {
		this.config = config;
	}

// ======================================================================================================================================================

	// Another one starts the time again, without adding strength
	void start(EffectType type) {
		this.state = this.state.with(type, (int) Math.round(this.config.getEffect(type).duration.get() * Match.TICK_SPEED));
	}

	void tick() {
		for(EffectType type: EffectType.values()) {
			if(this.state.isActive(type)) {
				this.state = this.state.with(type, this.state.getTicksLeft(type) - 1);
			}
		}
	}

	void clearForDeath() {
		for(EffectType type: EffectType.values()) {
			if(this.config.getEffect(type).isClearedOnDeath.get()) {
				this.state = this.state.with(type, 0);
			}
		}
	}

// ======================================================================================================================================================

	EffectsState getState() {
		return this.state;
	}

	void setState(EffectsState state) {
		this.state = state;
	}

	boolean isActive(EffectType type) {
		return this.state.isActive(type);
	}

	boolean canAttack() {
		return (!this.isActive(EffectType.INVULNERABILITY) || this.config.attackWhileInvulnerable.get()) && (!this.isActive(EffectType.FREEZE) || this.config.attackWhileFrozen.get());
	}

	// 0 if it is not active
	double getStrength(EffectType type) {
		return this.isActive(type) ? this.config.getEffect(type).strength.get() : 0;
	}

	// 1 if it is not active, 1.3 for a strength of 30 %
	double getFactor(EffectType type) {
		return 1 + this.getStrength(type) / 100;
	}

	// Compared to the normal walk
	double getSpeedFactor() {
		return this.isActive(EffectType.FREEZE) ? 0 : this.getFactor(EffectType.SPEED) * (1 - this.getStrength(EffectType.SLOW_MOTION) / 100);
	}

	int getMaximumHp() {
		return this.config.playerHp.get() + (int) Math.round(this.getStrength(EffectType.HEALTH_BOOST));
	}

	// In degrees
	double getFovAngle() {
		return this.isActive(EffectType.FULL_VIEW) ? 360 : this.config.fovAngle.get();
	}

	// In pixels, without the scope
	double getFovDistance() {
		return this.config.fovDistance.get() * (1 - this.getStrength(EffectType.BLINDNESS) / 100);
	}

	// In pixels, never changed by the scope
	double getCircleRadius() {
		return this.config.circleRadius.get() * (1 - this.getStrength(EffectType.BLINDNESS) / 100);
	}

	boolean isShown(EffectType type) {
		return this.isActive(type) && this.config.getEffect(type).isShown.get();
	}

	// The most recent one that is shown on the player. Null if there is none, or if the unbreakable shield is more recent.
	EffectType getLastShown(LifeState life) {
		EffectType result = null;
		double smallestAge = life.isUnbreakable() ? this.config.unbreakableShieldDuration.get() - life.unbreakableLeft : Double.POSITIVE_INFINITY;
		for(EffectType type: EffectType.values()) {
			double age = this.config.getEffect(type).duration.get() - this.state.getSecondsLeft(type);
			if(this.isShown(type) && age < smallestAge) {
				result = type;
				smallestAge = age;
			}
		}
		return result;
	}
}
