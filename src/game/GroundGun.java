package game;

import java.util.Set;
import java.util.EnumSet;
import java.util.Collection;
import java.util.Collections;

import config.GunType;
import config.AccessoryType;

// Picked up with a key
public class GroundGun extends GroundItem {
	public final GunType type;
	public final Set<AccessoryType> accessories;

	// Without accessories
	public GroundGun(int id, GunType type, double x, double y) {
		this(id, type, Collections.emptySet(), x, y);
	}

	public GroundGun(int id, GunType type, Collection<AccessoryType> accessories, double x, double y) {
		super(id, x, y);
		this.type = type;
		Set<AccessoryType> copy = EnumSet.noneOf(AccessoryType.class);
		copy.addAll(accessories);
		this.accessories = Collections.unmodifiableSet(copy);
	}
}
