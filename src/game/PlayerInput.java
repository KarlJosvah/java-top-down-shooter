package game;

// What a player does during one tick
public class PlayerInput {
	private final int directionX;
	private final int directionY;
	private final double aimAngle;
	private final boolean isDodging;
	private final boolean isFiring;
	private final boolean isReloading;

	// Without the gun
	public PlayerInput(int directionX, int directionY, double aimAngle, boolean isDodging) {
		this(directionX, directionY, aimAngle, isDodging, false, false);
	}

	// directionX and directionY: -1, 0 or 1, aimAngle: in radians, isDodging: true to start a dodge,
	// isFiring: true while the button is held, isReloading: true to start a reload
	public PlayerInput(int directionX, int directionY, double aimAngle, boolean isDodging, boolean isFiring, boolean isReloading) {
		this.directionX = directionX;
		this.directionY = directionY;
		// As it is sent: the player and the host must shoot in the same direction
		this.aimAngle = (float) aimAngle;
		this.isDodging = isDodging;
		this.isFiring = isFiring;
		this.isReloading = isReloading;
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

	public boolean isFiring() {
		return this.isFiring;
	}

	public boolean isReloading() {
		return this.isReloading;
	}
}
