package config;

// What changes a player for a while
// TODO Phase 6: add the maluses
public enum EffectType {
	SPEED("Speed"),
	HEALTH_BOOST("Health Boost"),
	REGENERATION("Regeneration"),
	POWER_UP("Power Up"),
	BULLET_SPEED("Bullet Speed"),
	FULL_VIEW("360\u00B0 View"),
	INVULNERABILITY("Invulnerability");

	private final String title;

	private EffectType(String title) {
		this.title = title;
	}

	// For the players
	public String getTitle() {
		return this.title;
	}
}
