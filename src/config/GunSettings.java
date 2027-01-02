package config;

import java.util.Locale;

// Settings of one gun, all with the same names
public class GunSettings {
	public final GunType type;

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
	public final Setting<Integer> pellets;
	public final Setting<Double> spread;
	public final Setting<Double> recoil;
	public final Setting<Double> maximumRecoil;
	public final Setting<Double> recoilRecovery;
	public final Setting<String> color;
	public final Setting<Double> dropWeight;
	public final Setting<Integer> ammoPerBatch;
	public final Setting<Double> loudness;

	// The values are the defaults
	GunSettings(Config config, GunType type, double range, double bulletSpeed, int damage, double knockback, double falloff, double fireRate, boolean holdToFire, int magazine, double reloadTime, int startingAmmo, int pellets, double spread, double recoil, double maximumRecoil, double recoilRecovery, String color, double dropWeight, int ammoPerBatch, double loudness) {
		this.type = type;
		// Like guns.assault-rifle-range
		String key = "guns." + type.name().toLowerCase(Locale.ROOT).replace('_', '-') + "-";
		String title = type.getTitle() + ": ";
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
		this.pellets = config.addInt(key + "pellets", pellets, 1, 20, title + "bullets that leave together with one shot, each with the full damage");
		this.spread = config.addDouble(key + "spread", spread, 0, 90, title + "most degrees between where the player aims and where a bullet goes");
		this.recoil = config.addDouble(key + "recoil", recoil, 0, 90, title + "degrees that each shot adds to the spread for a while");
		this.maximumRecoil = config.addDouble(key + "maximum-recoil", maximumRecoil, 0, 90, title + "most degrees that the recoil can add");
		this.recoilRecovery = config.addDouble(key + "recoil-recovery", recoilRecovery, 0.1, 1000, title + "degrees of recoil that go away per second");
		this.color = config.addColor(key + "color", color, title + "its color");
		this.dropWeight = config.addDouble(key + "drop-weight", dropWeight, 0, 1000, title + "how often it is found, compared to the other items");
		this.ammoPerBatch = config.addInt(key + "ammo-per-batch", ammoPerBatch, 0, 10000, title + "its bullets in an ammo batch, 0 to never find them");
		this.loudness = config.addDouble(key + "loudness", loudness, 0, 20000, title + "how far its shots are heard, in pixels, 0 for silent");
	}
}
