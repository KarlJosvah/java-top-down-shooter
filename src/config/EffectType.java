package config;

// What changes a player for a while
public enum EffectType {
	SPEED("Speed"),
	HEALTH_BOOST("Health Boost"),
	REGENERATION("Regeneration"),
	POWER_UP("Power Up"),
	BULLET_SPEED("Bullet Speed"),
	FULL_VIEW("360\u00B0 View"),
	INVULNERABILITY("Invulnerability"),
	// The maluses are after the bonuses
	SLOW_MOTION("Slow Motion"),
	FREEZE("Freeze"),
	POISON("Poison"),
	BLINDNESS("Blindness"),
	HIGHLIGHT("Highlight");

	private final String title;

	private EffectType(String title) {
		this.title = title;
	}

	// For the players
	public String getTitle() {
		return this.title;
	}

	public boolean isMalus() {
		return this.compareTo(EffectType.SLOW_MOTION) >= 0;
	}
}
