package game;

// A bullet that has just left a gun. With it, everyone can calculate where the bullet is.
public class Shot {
	public final int shooterId;
	// Input of the shooter that fired it: with the shooter, it tells the bullets apart
	public final int inputNumber;
	// Of the host
	public final int tick;
	public final double x;
	public final double y;
	public final double angle;

	public Shot(int shooterId, int inputNumber, int tick, double x, double y, double angle) {
		this.shooterId = shooterId;
		this.inputNumber = inputNumber;
		this.tick = tick;
		this.x = x;
		this.y = y;
		this.angle = angle;
	}
}
