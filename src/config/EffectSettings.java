package config;

import java.util.Locale;

// Settings of one bonus or malus, all with the same names
public class EffectSettings {
	public final EffectType type;

	// See its description. Null for an effect that is only on or off
	public final Setting<Double> strength;
	public final Setting<Double> duration;
	public final Setting<Boolean> isShown;
	public final Setting<Boolean> isClearedOnDeath;
	public final Setting<Double> instantDropWeight;
	// Only for the one that is stored, then thrown
	public final Setting<Double> storedDropWeight;
	public final Setting<Double> areaRadius;
	public final Setting<Double> areaDuration;

	// The values are the defaults. description: of the strength, or null without one
	EffectSettings(Config config, EffectType type, double strength, double maximum, String description, double duration, boolean isShown, double instantDropWeight, double storedDropWeight, double areaRadius, double areaDuration) {
		this.type = type;
		// Like effects.power-up-strength
		String name = type.name().toLowerCase(Locale.ROOT).replace('_', '-');
		String key = "effects." + name + "-";
		String title = name + ": ";
		this.strength = description == null ? null : config.addDouble(key + "strength", strength, 0, maximum, title + description);
		this.duration = config.addDouble(key + "duration", duration, 0.1, 600, title + "seconds that it lasts");
		this.isShown = config.addBoolean(key + "visual", isShown, title + "everyone sees it on the player");
		this.isClearedOnDeath = config.addBoolean(key + "cleared-on-death", true, title + "it stops when the player dies");
		this.instantDropWeight = config.addDouble(key + "instant-drop-weight", instantDropWeight, 0, 10000, title + "how often the one that works at once is found, compared to the other items");
		this.storedDropWeight = config.addDouble(key + "stored-drop-weight", storedDropWeight, 0, 10000, title + "how often the one to store and throw is found, compared to the other items");
		this.areaRadius = config.addDouble(key + "area-radius", areaRadius, 1, 2000, title + "radius of the area that it makes once thrown, in pixels");
		this.areaDuration = config.addDouble(key + "area-duration", areaDuration, 0.1, 600, title + "seconds that this area lasts");
	}
}
