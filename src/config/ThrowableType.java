package config;

// What a player can carry and throw
public enum ThrowableType {
	GRENADE("Grenade"),
	FLASHBANG("Flashbang"),
	RICOCHET("Ricochet"),
	MINE("Mine");

	private final String title;

	private ThrowableType(String title) {
		this.title = title;
	}

	// For the players
	public String getTitle() {
		return this.title;
	}
}
