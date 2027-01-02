package game;

import java.util.Arrays;

import config.MatchConfig;

// Quick dash of a player. Each used charge comes back after its own cooldown.
class Dodge {
	private final double speed;
	private final double duration;
	private final double cooldown;
	private final boolean isInvulnerable;
	// Seconds before each charge is back, 0 when it is ready
	private final double[] cooldowns;

	private double timeLeft = 0;
	private double directionX = 0;
	private double directionY = 0;

	Dodge(MatchConfig config) {
		this.duration = config.dodgeDuration.get();
		this.speed = config.dodgeDistance.get() / this.duration;
		this.cooldown = config.dodgeCooldown.get();
		this.isInvulnerable = config.dodgeInvulnerability.get();
		this.cooldowns = new double[config.dodgeCharges.get()];
	}

// ======================================================================================================================================================

	void tickCooldowns(double elapsedSecond) {
		for(int i = 0; i < this.cooldowns.length; i++) {
			this.cooldowns[i] = Timer.countDown(this.cooldowns[i], elapsedSecond);
		}
	}

	// The direction has a length of 1. Returns false during another dodge, or without a charge: nothing happens then.
	boolean start(double directionX, double directionY) {
		if(this.timeLeft > 0) {
			return false;
		}
		for(int i = 0; i < this.cooldowns.length; i++) {
			if(this.cooldowns[i] == 0) {
				this.cooldowns[i] = this.cooldown;
				this.timeLeft = this.duration;
				this.directionX = directionX;
				this.directionY = directionY;
				return true;
			}
		}
		return false;
	}

	// Returns the seconds spent dodging, up to elapsedSecond
	double use(double elapsedSecond) {
		double result = Math.min(elapsedSecond, this.timeLeft);
		this.timeLeft = Timer.countDown(this.timeLeft, result);
		return result;
	}

// ======================================================================================================================================================

	PlayerState createState(double x, double y, GunSlotsState guns, LifeState life, Push push, EffectsState effects, ThrowableSlotsState throwables, int flashTicks) {
		return new PlayerState(x, y, this.timeLeft, this.directionX, this.directionY, this.cooldowns, guns, life, push.getLeftX(), push.getLeftY(), effects, throwables, flashTicks);
	}

	void setState(PlayerState state) {
		this.timeLeft = state.dodgeTimeLeft;
		this.directionX = state.dodgeDirectionX;
		this.directionY = state.dodgeDirectionY;
		double[] newCooldowns = state.getDodgeCooldowns();
		System.arraycopy(newCooldowns, 0, this.cooldowns, 0, Math.min(newCooldowns.length, this.cooldowns.length));
	}

	// True if nothing can hurt the player now
	boolean isProtecting() {
		return this.isInvulnerable && this.timeLeft > 0;
	}

	int countCharges() {
		int result = 0;
		for(double cooldown: this.cooldowns) {
			result += cooldown == 0 ? 1 : 0;
		}
		return result;
	}

	// See Player
	double[] getProgress() {
		double[] sorted = this.cooldowns.clone();
		Arrays.sort(sorted);
		for(int i = 0; i < sorted.length; i++) {
			sorted[i] = sorted[i] == 0 ? 1 : 1 - sorted[i] / this.cooldown;
		}
		return sorted;
	}

	double getSpeed() {
		return this.speed;
	}

	double getDirectionX() {
		return this.directionX;
	}

	double getDirectionY() {
		return this.directionY;
	}
}
