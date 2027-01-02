package game;

import config.GunType;
import config.MatchConfig;

// The red line of a gun with the accessory: up to the first thing that stops its bullets
public class AimLine {
	// From the center of the player, in pixels. A bullet without spread can go up to there
	public final double fullLength;
	// Same as fullLength, or longer: the rest is out of the range of the gun
	public final double length;

	private AimLine(double fullLength, double length) {
		this.fullLength = fullLength;
		this.length = length;
	}

	// x, y: center of the player, angle: in radians
	public static AimLine create(MatchConfig config, GridMap map, GunType gun, double x, double y, double angle) {
		double range = config.getGun(gun).range.get() * config.aimingLine.strength.get() / 100;
		// The map has walls all around: nothing is farther than this
		double farthest = (double) (map.getWidth() + map.getHeight()) * map.getTileSize();
		double maximum = config.aimingLineBeyondRange.get() ? Math.max(range, farthest) : range;
		double length = map.cast(x, y, Math.cos(angle), Math.sin(angle), maximum, config.destructiblesBlockBullets.get()).distance;
		return new AimLine(Math.min(range, length), length);
	}
}
