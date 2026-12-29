package game;

// What a player does during one tick
public class PlayerInput {
	private final int directionX;
	private final int directionY;
	private final double aimAngle;
	private final boolean isDodging;

	// directionX and directionY: -1, 0 or 1, aimAngle: in radians, isDodging: true to start a dodge
	public PlayerInput(int directionX, int directionY, double aimAngle, boolean isDodging) {
		this.directionX = directionX;
		this.directionY = directionY;
		this.aimAngle = aimAngle;
		this.isDodging = isDodging;
	}

// ======================================================================================================================================================

	public int getDirectionX() {
		return this.directionX;
	}

	public int getDirectionY() {
		return this.directionY;
	}

	public double getAimAngle() {
		return this.aimAngle;
	}

	public boolean isDodging() {
		return this.isDodging;
	}
}
