package game;

import config.EffectType;

// The bonuses and maluses of a player, with the time that is left
public class EffectsState {
	public static final EffectsState NONE = new EffectsState(new int[EffectType.values().length]);

	// By number of the type, 0 for one that is not active. In ticks: exact, and small to send.
	private final int[] ticksLeft;

	public EffectsState(int[] ticksLeft) {
		this.ticksLeft = ticksLeft.clone();
	}

	public int getTicksLeft(EffectType type) {
		return this.ticksLeft[type.ordinal()];
	}

	public double getSecondsLeft(EffectType type) {
		return this.getTicksLeft(type) * Match.TICK_SECOND;
	}

	public boolean isActive(EffectType type) {
		return this.getTicksLeft(type) > 0;
	}

	EffectsState with(EffectType type, int newTicksLeft) {
		int[] result = this.ticksLeft.clone();
		result[type.ordinal()] = newTicksLeft;
		return new EffectsState(result);
	}
}
