package game;

// A bullet that touched a player. The host decides it.
public class Hit {
	// To find the bullet: see Shot
	public final int shooterId;
	public final int inputNumber;
	// Of the host
	public final int tick;
	public final int targetId;
	// From the start of the bullet, in pixels
	public final double distance;

	public Hit(int shooterId, int inputNumber, int tick, int targetId, double distance) {
		this.shooterId = shooterId;
		this.inputNumber = inputNumber;
		this.tick = tick;
		this.targetId = targetId;
		this.distance = distance;
	}
}
