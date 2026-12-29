package game;

// Position in world pixels. For the walls, a player is a circle: turning never gets it stuck.
public class Player {
	// Differences smaller than this are only rounding errors
	private static final double EPSILON = 1E-9;
	private static final int MAX_PUSHES = 8;

	private final double radius;
	private final double speed;
	private final Dodge dodge;
	private final Gun gun;

	private double x;
	private double y;
	private double oldX;
	private double oldY;
	private double angle = 0;

	// collisionSize: diameter in pixels, speed: pixels per second
	Player(double x, double y, double collisionSize, double speed, Dodge dodge, Gun gun) {
		this.x = x;
		this.y = y;
		this.oldX = x;
		this.oldY = y;
		this.radius = collisionSize / 2;
		this.speed = speed;
		this.dodge = dodge;
		this.gun = gun;
	}

// ======================================================================================================================================================

	// Returns true if the player shoots, from its new position
	boolean tick(double elapsedSecond, PlayerInput input, GridMap map) {
		this.tick(elapsedSecond, input.getDirectionX(), input.getDirectionY(), input.getAimAngle(), input.isDodging(), map);
		return this.gun.tick(elapsedSecond, input.isFiring(), input.isReloading());
	}

	// directionX and directionY: -1, 0 or 1. Diagonals are not faster.
	// aimAngle: where to look, in radians, isDodging: starts a dodge in the direction of the movement
	void tick(double elapsedSecond, int directionX, int directionY, double aimAngle, boolean isDodging, GridMap map) {
		this.angle = aimAngle;
		this.oldX = this.x;
		this.oldY = this.y;

		boolean isMoving = directionX != 0 || directionY != 0;
		double length = Math.hypot(directionX, directionY);
		this.dodge.tickCooldowns(elapsedSecond);
		if(isDodging && isMoving) {
			this.dodge.start(directionX / length, directionY / length);
		}

		// The direction cannot change during a dodge. When it ends, the rest of the tick is a normal move.
		double dodgeSecond = this.dodge.use(elapsedSecond);
		double dodgeDistance = this.dodge.getSpeed() * dodgeSecond;
		this.move(this.dodge.getDirectionX() * dodgeDistance, this.dodge.getDirectionY() * dodgeDistance, map);
		if(isMoving) {
			double distance = this.speed * (elapsedSecond - dodgeSecond);
			this.move(directionX / length * distance, directionY / length * distance, map);
		}
	}

	// Slides along the walls. Small steps, so that a fast move cannot go through a wall.
	private void move(double moveX, double moveY, GridMap map) {
		int nbSteps = (int) Math.ceil(Math.hypot(moveX, moveY) / (this.radius / 2));
		for(int i = 0; i < nbSteps; i++) {
			double lastX = this.x;
			double lastY = this.y;
			this.x += moveX / nbSteps;
			this.y += moveY / nbSteps;
			if(!this.leaveWalls(map)) {
				this.x = lastX;
				this.y = lastY;
				return;
			}
		}
	}

	// Pushes the player out of the walls, the deepest one first: this way, it does not
	// catch on the line between two tiles of the same wall. False if there is no room.
	private boolean leaveWalls(GridMap map) {
		int size = map.getTileSize();
		for(int i = 0; i < Player.MAX_PUSHES; i++) {
			double deepest = Player.EPSILON;
			double pushX = 0;
			double pushY = 0;
			for(int tileX = (int) Math.floor((this.x - this.radius) / size); tileX <= Math.floor((this.x + this.radius) / size); tileX++) {
				for(int tileY = (int) Math.floor((this.y - this.radius) / size); tileY <= Math.floor((this.y + this.radius) / size); tileY++) {
					if(!map.isWall(tileX, tileY)) {
						continue;
					}
					// From the closest point of the tile to the center of the player
					double fromX = this.x - Math.max(tileX * size, Math.min(this.x, (tileX + 1) * size));
					double fromY = this.y - Math.max(tileY * size, Math.min(this.y, (tileY + 1) * size));
					double distance = Math.hypot(fromX, fromY);
					if(distance == 0) {
						return false;
					}
					double depth = this.radius - distance;
					if(depth > deepest) {
						deepest = depth;
						pushX = fromX / distance * depth;
						pushY = fromY / distance * depth;
					}
				}
			}
			if(deepest == Player.EPSILON) {
				return true;
			}
			this.x += pushX;
			this.y += pushY;
		}
		return false;
	}

// ======================================================================================================================================================

	PlayerState getState() {
		return this.dodge.createState(this.x, this.y, this.gun.getState());
	}

	void setState(PlayerState state) {
		this.x = state.x;
		this.y = state.y;
		this.dodge.setState(state);
		this.gun.setState(state.gun);
	}

	// For a player that the host moves
	void moveTo(Snapshot.Position position) {
		this.oldX = this.x;
		this.oldY = this.y;
		this.x = position.x;
		this.y = position.y;
		this.angle = position.angle;
	}

	// Where the drawing starts from
	void setOldPosition(double oldX, double oldY) {
		this.oldX = oldX;
		this.oldY = oldY;
	}

// ======================================================================================================================================================

	public double getX() {
		return this.x;
	}

	public double getY() {
		return this.y;
	}

	// Position to draw. tickProgress: from 0 (previous tick) to 1 (last tick)
	public double getX(double tickProgress) {
		return this.oldX + (this.x - this.oldX) * tickProgress;
	}

	public double getY(double tickProgress) {
		return this.oldY + (this.y - this.oldY) * tickProgress;
	}

	public double getRadius() {
		return this.radius;
	}

	// Dodges that can be used now
	public int getDodgeCharges() {
		return this.dodge.countCharges();
	}

	public GunState getGunState() {
		return this.gun.getState();
	}

	// In radians: 0 is to the right, and it turns clockwise
	public double getAngle() {
		return this.angle;
	}
}
