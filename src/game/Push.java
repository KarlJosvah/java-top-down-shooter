package game;

import config.MatchConfig;

// Knockback of a player: fast at first, then slower and slower
class Push {
	// Part of the way that is done after the duration of the knockback. The rest is too small to be seen.
	private static final double DONE = 0.98;
	// In pixels: the end is done at once
	private static final double SMALLEST = 0.05;

	private final double duration;
	// What is left to do, in pixels
	private double leftX = 0;
	private double leftY = 0;

	Push(MatchConfig config) {
		this.duration = config.knockbackDuration.get();
	}

// ======================================================================================================================================================

	// Added to the push that is not finished yet. angle: in radians
	void add(double angle, double distance) {
		this.leftX += Math.cos(angle) * distance;
		this.leftY += Math.sin(angle) * distance;
	}

	// Part of what is left that must be done now, from 0 to 1
	double getProgress(double elapsedSecond) {
		if(Math.hypot(this.leftX, this.leftY) < Push.SMALLEST) {
			return 1;
		}
		return 1 - Math.pow(1 - Push.DONE, elapsedSecond / this.duration);
	}

	void use(double progress) {
		this.leftX -= this.leftX * progress;
		this.leftY -= this.leftY * progress;
	}

// ======================================================================================================================================================

	void set(double newLeftX, double newLeftY) {
		this.leftX = newLeftX;
		this.leftY = newLeftY;
	}

	double getLeftX() {
		return this.leftX;
	}

	double getLeftY() {
		return this.leftY;
	}
}
