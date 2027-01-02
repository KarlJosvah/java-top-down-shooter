package game;

import config.GunType;

// The part of the flight of a bullet that a player can see. The host never sends more, like where it was shot from, when, or by whom:
// it would tell where a hidden shooter is.
public class Flight {
	// While it was still flying and in view
	public static final double NO_END = -1;

	// Of the bullet: the same one for all the parts of its flight, and in all the snapshots. It starts again from 0 after the last one.
	public static final int MAX_NUMBER = 65535;

	public final int number;
	// When it was at the start of this part, on the clock of the host: between two ticks
	public final double tick;
	public final GunType gun;
	// With this bonus of the shooter
	public final boolean isFast;
	// Start of this part
	public final double x;
	public final double y;
	public final double angle;
	// Length of this part in pixels if it is over: the bullet has stopped, or is not in view anymore. Else NO_END
	public final double end;
	// By something that the player sees. If not, it has reached its range, or nobody knows
	public final boolean isStoppedByObject;

	public Flight(int number, double tick, GunType gun, boolean isFast, double x, double y, double angle, double end, boolean isStoppedByObject) {
		this.number = number;
		this.tick = tick;
		this.gun = gun;
		this.isFast = isFast;
		this.x = x;
		this.y = y;
		this.angle = angle;
		this.end = end;
		this.isStoppedByObject = isStoppedByObject;
	}

	public boolean isOver() {
		return this.end != Flight.NO_END;
	}
}
