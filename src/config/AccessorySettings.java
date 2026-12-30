package config;

import java.util.Arrays;
import java.util.Locale;

// Settings of one accessory, all with the same names
public class AccessorySettings {
	public final AccessoryType type;

	// In percent, see its description
	public final Setting<Double> strength;
	// Like "SMG, SNIPER": see isFor
	public final Setting<String> guns;
	public final Setting<Double> dropWeight;

	// The values are the defaults. maximum and description: of the strength
	AccessorySettings(Config config, AccessoryType type, double strength, double maximum, String description, String guns, double dropWeight) {
		this.type = type;
		// Like accessories.fast-reload-strength
		String key = "accessories." + type.name().toLowerCase(Locale.ROOT).replace('_', '-') + "-";
		String title = type.getTitle() + ": ";
		this.strength = config.addDouble(key + "strength", strength, 0, maximum, title + description);
		this.guns = config.addText(key + "guns", guns, AccessorySettings::areGuns, title + "the guns that can have it, from " + Arrays.toString(GunType.values()) + ", or nothing");
		this.dropWeight = config.addDouble(key + "drop-weight", dropWeight, 0, 10000, title + "how often it is found, compared to the other items");
	}

	private static String[] split(String text) {
		return text.isEmpty() ? new String[0] : text.split("\\s*,\\s*", -1);
	}

	private static boolean areGuns(String text) {
		return Arrays.stream(AccessorySettings.split(text)).allMatch(name -> Arrays.stream(GunType.values()).anyMatch(gun -> gun.name().equalsIgnoreCase(name)));
	}

	public boolean isFor(GunType gun) {
		return Arrays.stream(AccessorySettings.split(this.guns.get())).anyMatch(name -> gun.name().equalsIgnoreCase(name));
	}
}
