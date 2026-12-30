package game;

// A bullet that touched a player or a destructible. The host decides it.
public class Hit {
	// To find the bullet: see Shot
	public final int shooterId;
	public final int inputNumber;
	// Of the host
	public final int tick;
	// From the start of the bullet, in pixels
	public final double distance;

	public Hit(int shooterId, int inputNumber, int tick, double distance) {
		this.shooterId = shooterId;
		this.inputNumber = inputNumber;
		this.tick = tick;
		this.distance = distance;
	}
}
