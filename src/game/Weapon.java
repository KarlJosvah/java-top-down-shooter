package game;

import java.util.List;
import java.util.ArrayList;

import config.GunType;
import config.EffectType;
import config.ThrowableType;

// What did some damage, for the kill messages: a gun, a throwable or a malus
public class Weapon {
	private static final List<Weapon> ALL = new ArrayList<Weapon>();

	static {
		for(GunType type: GunType.values()) {
			Weapon.ALL.add(new Weapon(type, null, null));
		}
		for(ThrowableType type: ThrowableType.values()) {
			Weapon.ALL.add(new Weapon(null, type, null));
		}
		Weapon.ALL.add(new Weapon(null, null, EffectType.POISON));
	}

	public static final Weapon POISON = Weapon.ALL.get(Weapon.ALL.size() - 1);

	// Only one of them is not null
	public final GunType gun;
	public final ThrowableType throwable;
	public final EffectType effect;

	private Weapon(GunType gun, ThrowableType throwable, EffectType effect) {
		this.gun = gun;
		this.throwable = throwable;
		this.effect = effect;
	}

// ======================================================================================================================================================

	// Always the same ones: they can be compared with ==
	public static Weapon get(GunType type) {
		return Weapon.ALL.get(type.ordinal());
	}

	public static Weapon get(ThrowableType type) {
		return Weapon.ALL.get(GunType.values().length + type.ordinal());
	}

	// Null for an unknown number. See getNumber
	public static Weapon get(int number) {
		return number >= 0 && number < Weapon.ALL.size() ? Weapon.ALL.get(number) : null;
	}

	// To send it
	public int getNumber() {
		return Weapon.ALL.indexOf(this);
	}

	// For the players
	public String getTitle() {
		return this.gun != null ? this.gun.getTitle() : this.throwable != null ? this.throwable.getTitle() : this.effect.getTitle();
	}

	// Before the title: "a Pistol", "an SMG", but only "Poison"
	public String getArticle() {
		if(this.effect != null) {
			return "";
		}
		return this.gun == GunType.ASSAULT_RIFLE || this.gun == GunType.SMG ? "an" : "a";
	}
}
