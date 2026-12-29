package config;

// Settings of one gun, all with the same names
// TODO Phase 5: spread, recoil and pellets
public class GunSettings {
	public final Setting<Double> range;
	public final Setting<Double> bulletSpeed;
	public final Setting<Integer> damage;
	public final Setting<Double> knockback;
	public final Setting<Double> falloff;
	public final Setting<Double> fireRate;
	public final Setting<Boolean> holdToFire;
	public final Setting<Integer> magazine;
	public final Setting<Double> reloadTime;
	public final Setting<Integer> startingAmmo;

	// name: like pistol, the other values are the defaults
	GunSettings(Config config, String name, double range, double bulletSpeed, int damage, double knockback, double falloff, double fireRate, boolean holdToFire, int magazine, double reloadTime, int startingAmmo) {
		String key = "guns." + name + "-";
		String title = Character.toUpperCase(name.charAt(0)) + name.substring(1) + ": ";
		this.range = config.addDouble(key + "range", range, 50, 10000, title + "farthest a bullet goes, in pixels");
		this.bulletSpeed = config.addDouble(key + "bullet-speed", bulletSpeed, 100, 20000, title + "pixels per second");
		this.damage = config.addInt(key + "damage", damage, 0, 10000, title + "HP and shield taken by a bullet");
		this.knockback = config.addDouble(key + "knockback", knockback, 0, 1000, title + "how far a hit pushes a player, in pixels");
		this.falloff = config.addDouble(key + "proximity-falloff", falloff, 0, 100, title + "percentage of the knockback lost at the end of the range");
		this.fireRate = config.addDouble(key + "fire-rate", fireRate, 0.1, 50, title + "most shots per second");
		this.holdToFire = config.addBoolean(key + "hold-to-fire", holdToFire, title + "keeps shooting while the button is held");
		this.magazine = config.addInt(key + "magazine", magazine, 1, 1000, title + "bullets in a full magazine");
		this.reloadTime = config.addDouble(key + "reload-time", reloadTime, 0, 60, title + "seconds to reload");
		this.startingAmmo = config.addInt(key + "starting-ammo", startingAmmo, 0, 10000, title + "bullets after a spawn, without the ones in the magazine");
	}
}
