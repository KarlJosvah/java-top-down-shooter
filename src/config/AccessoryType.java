package config;

// Things that improve a gun. Each one can only be once on a gun.
// TODO Phase 5: add the scopes
public enum AccessoryType {
	AIMING_LINE("Aiming Line"),
	FAST_RELOAD("Fast Reload"),
	BIG_MAGAZINE("Big Magazine"),
	STABILITY("Stabilizer");

	private final String title;

	private AccessoryType(String title) {
		this.title = title;
	}

	// For the players
	public String getTitle() {
		return this.title;
	}
}
