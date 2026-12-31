package game;

import config.MatchConfig;

// White screen of a player after a flashbang. Counted like the effects, in ticks of the host.
class Flash {
	// The host sends the match again a bit before the player starts to see it
	private static final int LEAD_TICKS = 30;

	private final int fadeTicks;
	private int ticksLeft = 0;

	Flash(MatchConfig config) {
		this.fadeTicks = Math.max(1, (int) Math.round(config.flashFade.get() * Match.TICK_SPEED));
	}

// ======================================================================================================================================================

	// seconds: completely white. A weaker one does not shorten it.
	void start(double seconds) {
		this.ticksLeft = Math.max(this.ticksLeft, (int) Math.round(seconds * Match.TICK_SPEED) + this.fadeTicks);
	}

	void tick() {
		this.ticksLeft = Math.max(0, this.ticksLeft - 1);
	}

	int getTicksLeft() {
		return this.ticksLeft;
	}

	void setTicksLeft(int ticksLeft) {
		this.ticksLeft = ticksLeft;
	}

	// From 0 to 1 for a completely white screen
	double getOpacity() {
		return Math.min(1, (double) this.ticksLeft / this.fadeTicks);
	}

	// True if the player cannot see anything
	boolean isBlinding() {
		return this.ticksLeft > this.fadeTicks + Flash.LEAD_TICKS;
	}
}
