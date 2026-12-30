package config;

// Categories of guns
public enum GunType {
	PISTOL("Pistol"),
	ASSAULT_RIFLE("Assault Rifle"),
	SMG("SMG"),
	MARKSMAN_RIFLE("Marksman Rifle"),
	SNIPER("Sniper"),
	SHOTGUN("Shotgun"),
	MACHINE_GUN("Machine Gun");

	private final String title;

	private GunType(String title) {
		this.title = title;
	}

	// For the players
	public String getTitle() {
		return this.title;
	}
}
