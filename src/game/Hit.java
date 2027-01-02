package game;

// A bullet that touched a player or a destructible. The host decides it, and tells it to the shooter.
public class Hit {
	// To find the bullet: see Shot
	public final int shooterId;
	public final int inputNumber;
	// Of the shot, from 0
	public final int pellet;
	// Of the host
	public final int tick;
	// From the start of the bullet, in pixels
	public final double distance;

	public Hit(int shooterId, int inputNumber, int pellet, int tick, double distance) {
		this.shooterId = shooterId;
		this.inputNumber = inputNumber;
		this.pellet = pellet;
		this.tick = tick;
		this.distance = distance;
	}
}
