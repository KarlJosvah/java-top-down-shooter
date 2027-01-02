package game;

import java.awt.geom.Point2D;

// Something that a player hears from someone else. The host decides it, for each player who hears it.
public class Noise {
	// To send them by number: see NoiseMessage
	public enum Kind {
		SHOT, BLAST, BREAK, DODGE, RELOAD, SWITCH, STEP, THROW;

		// At the place of the player who makes it. If not, it is at the place of something else.
		public boolean isFromPlayer() {
			return this != Kind.BLAST && this != Kind.BREAK;
		}
	}

	// The same one for the noises that a player makes in a short time: they only make one red area.
	// It does not tell who makes them, and it is not the same one for the others who hear them.
	public final int areaNumber;
	public final Kind kind;
	// Of a shot or a blast, else null
	public final Weapon weapon;
	// Of the host. A bit late for a hidden one
	public final int tick;
	// Center of the red area: a wrong place. The real one is somewhere in the area.
	public final double x;
	public final double y;
	// Null for a hidden one. Only for what is in view, or nearly: the player is already told where it is.
	public final Point2D realPlace;
	// Made by a player who is seen even outside of the field of view
	public final boolean isHighlighted;
	// Made by the player who hears it: by itself, like a shot, or by what it threw
	public final boolean isOwn;

	public Noise(int areaNumber, Kind kind, Weapon weapon, int tick, double x, double y, Point2D realPlace, boolean isHighlighted, boolean isOwn) {
		this.areaNumber = areaNumber;
		this.kind = kind;
		this.weapon = weapon;
		this.tick = tick;
		this.x = x;
		this.y = y;
		this.realPlace = realPlace;
		this.isHighlighted = isHighlighted;
		this.isOwn = isOwn;
	}

	// What the player does is heard at once, without waiting for the host
	static Noise createOwn(Kind kind, Weapon weapon, Player player) {
		return new Noise(0, kind, weapon, 0, player.getX(), player.getY(), new Point2D.Double(player.getX(), player.getY()), false, true);
	}
}
