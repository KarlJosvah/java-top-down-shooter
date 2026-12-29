package game;

import config.MatchConfig;

// Quick dash of a player. Each used charge comes back after its own cooldown.
class Dodge {
	// Differences smaller than this are only rounding errors
	private static final double EPSILON = 1E-9;

	private final double speed;
	private final double duration;
	private final double cooldown;
	// Seconds before each charge is back, 0 when it is ready
	private final double[] cooldowns;

	private double timeLeft = 0;
	private double directionX = 0;
	private double directionY = 0;

	Dodge(MatchConfig config) {
		this.duration = config.dodgeDuration.get();
		this.speed = config.dodgeDistance.get() / this.duration;
		this.cooldown = config.dodgeCooldown.get();
		this.cooldowns = new double[config.dodgeCharges.get()];
	}

// ======================================================================================================================================================

	void tickCooldowns(double elapsedSecond) {
		for(int i = 0; i < this.cooldowns.length; i++) {
			this.cooldowns[i] -= elapsedSecond;
			if(this.cooldowns[i] < Dodge.EPSILON) {
				this.cooldowns[i] = 0;
			}
		}
	}

	// The direction has a length of 1. Does nothing during another dodge, or without a charge.
	void start(double directionX, double directionY) {
		if(this.timeLeft > 0) {
			return;
		}
		for(int i = 0; i < this.cooldowns.length; i++) {
			if(this.cooldowns[i] == 0) {
				this.cooldowns[i] = this.cooldown;
				this.timeLeft = this.duration;
				this.directionX = directionX;
				this.directionY = directionY;
				return;
			}
		}
	}

	// Returns the seconds spent dodging, up to elapsedSecond
	double use(double elapsedSecond) {
		double result = Math.min(elapsedSecond, this.timeLeft);
		this.timeLeft -= result;
		if(this.timeLeft < Dodge.EPSILON) {
			this.timeLeft = 0;
		}
		return result;
	}

// ======================================================================================================================================================

	PlayerState createState(double x, double y, GunState gun) {
		return new PlayerState(x, y, this.timeLeft, this.directionX, this.directionY, this.cooldowns, gun);
	}

	void setState(PlayerState state) {
		this.timeLeft = state.dodgeTimeLeft;
		this.directionX = state.dodgeDirectionX;
		this.directionY = state.dodgeDirectionY;
		double[] newCooldowns = state.getDodgeCooldowns();
		System.arraycopy(newCooldowns, 0, this.cooldowns, 0, Math.min(newCooldowns.length, this.cooldowns.length));
	}

	int countCharges() {
		int result = 0;
		for(double cooldown: this.cooldowns) {
			result += cooldown == 0 ? 1 : 0;
		}
		return result;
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
