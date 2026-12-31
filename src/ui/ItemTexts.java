package ui;

import java.util.Locale;

import game.GunState;
import game.GunDetails;

import config.EffectType;
import config.GunSettings;
import config.MatchConfig;
import config.AccessoryType;
import config.EffectSettings;
import config.ThrowableType;
import config.ThrowableSettings;

// Details of the items for the players, with the values of the match
class ItemTexts {
	private final MatchConfig config;

	ItemTexts(MatchConfig config) {
		this.config = config;
	}

// ======================================================================================================================================================

	// Like 2.5, or 3 instead of 3.0
	private static String format(double value) {
		String text = String.format(Locale.ROOT, "%.1f", value);
		return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
	}

	// Two lines, with the accessories counted
	String[] getGun(GunState gun) {
		GunSettings settings = this.config.getGun(gun.type);
		GunDetails details = new GunDetails(this.config, gun);
		String damage = settings.pellets.get() == 1 ? String.valueOf(settings.damage.get()) : settings.pellets.get() + " x " + settings.damage.get();
		return new String[] {
			"Damage " + damage + "   Fire rate " + ItemTexts.format(settings.fireRate.get()) + "/s   Range " + ItemTexts.format(settings.range.get()),
			"Magazine " + details.magazineSize + "   Reload " + ItemTexts.format(details.reloadTime) + " s   Spread " + ItemTexts.format(settings.spread.get()) + "\u00B0   Recoil " + ItemTexts.format(details.recoil) + "\u00B0"
		};
	}

	// Short: it is beside its name
	String getAccessory(AccessoryType type) {
		String strength = ItemTexts.format(this.config.getAccessory(type).strength.get()) + "%";
		switch(type) {
			case AIMING_LINE:
				return "red line";
			case FAST_RELOAD:
				return "-" + strength + " time";
			case BIG_MAGAZINE:
				return "+" + strength + " bullets";
			case STABILITY:
				return "-" + strength + " recoil";
			default:
				return "+" + strength + " view";
		}
	}

	String getThrowable(ThrowableType type) {
		ThrowableSettings settings = this.config.getThrowable(type);
		String effect = type == ThrowableType.FLASHBANG ? "Blinds " + ItemTexts.format(this.config.flashDuration.get()) + " s" : "Damage " + settings.damage.get();
		String range = settings.range == null ? this.config.ricochetBounces.get() + " bounces" : "Range " + ItemTexts.format(settings.range.get());
		return effect + "   Radius " + ItemTexts.format(settings.blastRadius.get()) + "   " + range;
	}

	String getStoredEffect(EffectType type) {
		EffectSettings settings = this.config.getEffect(type);
		return this.getEffect(type) + ", " + ItemTexts.format(settings.duration.get()) + " s   Area " + ItemTexts.format(settings.areaRadius.get()) + ", " + ItemTexts.format(settings.areaDuration.get()) + " s";
	}

	private String getEffect(EffectType type) {
		EffectSettings settings = this.config.getEffect(type);
		String strength = settings.strength == null ? "" : ItemTexts.format(settings.strength.get());
		switch(type) {
			case SPEED:
				return "Walk " + strength + "% faster";
			case HEALTH_BOOST:
				return "+" + strength + " HP";
			case REGENERATION:
				return "+" + strength + " HP per second";
			case POWER_UP:
				return "+" + strength + "% bullet damage";
			case BULLET_SPEED:
				return "+" + strength + "% bullet speed";
			case FULL_VIEW:
				return "See all around";
			case INVULNERABILITY:
				return "No damage taken";
			case SLOW_MOTION:
				return "Walk " + strength + "% slower";
			case FREEZE:
				return "Cannot move";
			case POISON:
				return "-" + strength + " HP per second";
			case BLINDNESS:
				return "See " + strength + "% less far";
			default:
				return "Seen by everyone";
		}
	}
}
