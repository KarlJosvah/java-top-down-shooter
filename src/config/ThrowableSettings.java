package config;

import java.util.Locale;

// Settings of one throwable, all with the same names
public class ThrowableSettings {
	public final ThrowableType type;

	public final Setting<Integer> damage;
	public final Setting<Double> blastRadius;
	public final Setting<Double> falloff;
	public final Setting<Double> knockback;
	public final Setting<Double> flightSpeed;
	public final Setting<Double> duration;
	public final Setting<Double> dropWeight;
	// Null for the one that does not land
	public final Setting<Double> range;
	// Null for those that do not react to the players
	public final Setting<Double> triggerDistance;
	public final Setting<Double> armingDelay;

	// The values are the defaults. durationDescription: what happens at the end of it. range and triggerDistance: 0 without one
	ThrowableSettings(Config config, ThrowableType type, int damage, double blastRadius, double falloff, double knockback, double flightSpeed, double duration, String durationDescription, double range, double triggerDistance, double armingDelay, double dropWeight) {
		this.type = type;
		// Like throwables.grenade-damage
		String key = "throwables." + type.name().toLowerCase(Locale.ROOT) + "-";
		String title = type.getTitle() + ": ";
		this.damage = config.addInt(key + "damage", damage, 0, 10000, title + "HP and shield taken at the center of the blast");
		this.blastRadius = config.addDouble(key + "blast-radius", blastRadius, 1, 2000, title + "how far the blast goes, in pixels");
		this.falloff = config.addDouble(key + "proximity-falloff", falloff, 0, 100, title + "percentage of its effect that is lost at the border of the blast");
		this.knockback = config.addDouble(key + "knockback", knockback, 0, 1000, title + "how far the blast pushes a player, in pixels");
		this.flightSpeed = config.addDouble(key + "flight-speed", flightSpeed, 10, 5000, title + "pixels per second");
		this.duration = config.addDouble(key + "duration", duration, 0.1, 600, title + "seconds after the throw before " + durationDescription);
		this.range = range == 0 ? null : config.addDouble(key + "range", range, 10, 5000, title + "farthest it can be thrown, in pixels");
		this.triggerDistance = triggerDistance == 0 ? null : config.addDouble(key + "trigger-distance", triggerDistance, 0, 1000, title + "it explodes when a player is this close, in pixels");
		this.armingDelay = triggerDistance == 0 ? null : config.addDouble(key + "arming-delay", armingDelay, 0, 60, title + "seconds after the throw before it reacts to the players");
		this.dropWeight = config.addDouble(key + "drop-weight", dropWeight, 0, 10000, title + "how often it is found, compared to the other items");
	}
}
