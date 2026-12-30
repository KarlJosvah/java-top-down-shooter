package config;

// Things that improve a gun. Each one can only be once on a gun, and only one scope.
public enum AccessoryType {
	AIMING_LINE("Aiming Line"),
	FAST_RELOAD("Fast Reload"),
	BIG_MAGAZINE("Big Magazine"),
	STABILITY("Stabilizer"),
	// From the weakest to the strongest
	SMALL_SCOPE("Small Scope"),
	MEDIUM_SCOPE("Medium Scope"),
	LARGE_SCOPE("Large Scope");

	private final String title;

	private AccessoryType(String title) {
		this.title = title;
	}

	// For the players
	public String getTitle() {
		return this.title;
	}

	public boolean isScope() {
		return this.compareTo(AccessoryType.SMALL_SCOPE) >= 0;
	}
}
