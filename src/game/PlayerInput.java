package game;

// What a player does during one tick
public class PlayerInput {
	private final int directionX;
	private final int directionY;
	private final double aimAngle;
	private final boolean isDodging;
	private final boolean isFiring;
	private final boolean isReloading;
	private final boolean isSwitching;
	private final boolean isDropping;
	private final int pickedGun;

	// Without the gun
	public PlayerInput(int directionX, int directionY, double aimAngle, boolean isDodging) {
		this(directionX, directionY, aimAngle, isDodging, false, false);
	}

	// Keeps the same guns
	public PlayerInput(int directionX, int directionY, double aimAngle, boolean isDodging, boolean isFiring, boolean isReloading) {
		this(directionX, directionY, aimAngle, isDodging, isFiring, isReloading, false, false, 0);
	}

	// directionX and directionY: -1, 0 or 1, aimAngle: in radians, isDodging: true to start a dodge,
	// isFiring: true while the button is held, isReloading: true to start a reload,
	// isSwitching: true to select the other gun, isDropping: true to drop the selected one, pickedGun: id of the one to pick up, or 0
	public PlayerInput(int directionX, int directionY, double aimAngle, boolean isDodging, boolean isFiring, boolean isReloading, boolean isSwitching, boolean isDropping, int pickedGun) {
		this.directionX = directionX;
		this.directionY = directionY;
		// As it is sent: the player and the host must shoot in the same direction
		this.aimAngle = (float) aimAngle;
		this.isDodging = isDodging;
		this.isFiring = isFiring;
		this.isReloading = isReloading;
		this.isSwitching = isSwitching;
		this.isDropping = isDropping;
		this.pickedGun = pickedGun;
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

	public boolean isSwitching() {
		return this.isSwitching;
	}

	public boolean isDropping() {
		return this.isDropping;
	}

	// 0 for none
	public int getPickedGun() {
		return this.pickedGun;
	}
}
