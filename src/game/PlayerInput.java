package game;

// What a player does during one tick
public class PlayerInput {
	private static final int MAX_AIM_DISTANCE = 65535;

	private final int directionX;
	private final int directionY;
	private final double aimAngle;
	private final boolean isDodging;
	private final boolean isFiring;
	private final boolean isReloading;
	private final boolean isSwitching;
	private final boolean isDropping;
	private final int pickedGun;
	private final int throwableSlot;
	private final int aimDistance;
	private final BagAction bagAction;
	private final boolean isRespawning;

	// Without the gun
	public PlayerInput(int directionX, int directionY, double aimAngle, boolean isDodging) {
		this(directionX, directionY, aimAngle, isDodging, false, false);
	}

	// Keeps the same guns
	public PlayerInput(int directionX, int directionY, double aimAngle, boolean isDodging, boolean isFiring, boolean isReloading) {
		this(directionX, directionY, aimAngle, isDodging, isFiring, isReloading, false, false, 0);
	}

	// Without the throwables
	public PlayerInput(int directionX, int directionY, double aimAngle, boolean isDodging, boolean isFiring, boolean isReloading, boolean isSwitching, boolean isDropping, int pickedGun) {
		this(directionX, directionY, aimAngle, isDodging, isFiring, isReloading, isSwitching, isDropping, pickedGun, 0, 0);
	}

	// Without the bag
	public PlayerInput(int directionX, int directionY, double aimAngle, boolean isDodging, boolean isFiring, boolean isReloading, boolean isSwitching, boolean isDropping, int pickedGun, int throwableSlot, double aimDistance) {
		this(directionX, directionY, aimAngle, isDodging, isFiring, isReloading, isSwitching, isDropping, pickedGun, throwableSlot, aimDistance, null);
	}

	// directionX and directionY: -1, 0 or 1, aimAngle: in radians, isDodging: true to start a dodge,
	// isFiring: true while the button is held, isReloading: true to start a reload,
	// isSwitching: true to select the other gun, isDropping: true to drop what is selected, pickedGun: id of the one to pick up, or 0,
	// throwableSlot: to select what to throw, or 0. 1 or 2 for a throwable, 3 to 8 for a stored bonus / malus, aimDistance: only for a throw, pixels between the player and the cursor,
	// bagAction: or null. Not used in the same tick as a gun to pick up or to drop
	public PlayerInput(int directionX, int directionY, double aimAngle, boolean isDodging, boolean isFiring, boolean isReloading, boolean isSwitching, boolean isDropping, int pickedGun, int throwableSlot, double aimDistance, BagAction bagAction) {
		this(directionX, directionY, aimAngle, isDodging, isFiring, isReloading, isSwitching, isDropping, pickedGun, throwableSlot, aimDistance, bagAction, false);
	}

	private PlayerInput(int directionX, int directionY, double aimAngle, boolean isDodging, boolean isFiring, boolean isReloading, boolean isSwitching, boolean isDropping, int pickedGun, int throwableSlot, double aimDistance, BagAction bagAction, boolean isRespawning) {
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
		this.throwableSlot = throwableSlot;
		this.aimDistance = (int) Math.max(0, Math.min(PlayerInput.MAX_AIM_DISTANCE, Math.round(aimDistance)));
		this.bagAction = pickedGun != 0 || isDropping ? null : bagAction;
		this.isRespawning = isRespawning;
	}

	// The player gives up its life, and does nothing else during this tick
	public static PlayerInput respawn(double aimAngle) {
		return new PlayerInput(0, 0, aimAngle, false, false, false, false, false, 0, 0, 0, null, true);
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

	// 0 for none, else from 1
	public int getThrowableSlot() {
		return this.throwableSlot;
	}

	// Null for none
	public BagAction getBagAction() {
		return this.bagAction;
	}

	// True if no key is used. Turning is not known here.
	public boolean isIdle() {
		boolean isMoving = this.directionX != 0 || this.directionY != 0 || this.isDodging;
		boolean isUsingGun = this.isFiring || this.isReloading || this.isSwitching || this.isDropping || this.pickedGun != 0;
		return !isMoving && !isUsingGun && this.throwableSlot == 0 && this.bagAction == null && !this.isRespawning;
	}

	// Asked in the pause menu
	public boolean isRespawning() {
		return this.isRespawning;
	}

	public int getAimDistance() {
		return this.aimDistance;
	}
}
