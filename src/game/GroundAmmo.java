package game;

import java.util.List;

import config.GunType;

// A batch of ammo for one or several categories of guns. Collected by walking on it with one of these guns.
public class GroundAmmo extends GroundItem {
	// What is left in it, never empty
	public final List<GunType> types;

	public GroundAmmo(int id, List<GunType> types, double x, double y) {
		super(id, x, y);
		this.types = List.copyOf(types);
	}
}
