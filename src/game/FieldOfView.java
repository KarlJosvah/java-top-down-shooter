package game;

import java.awt.geom.Path2D;

import java.util.Arrays;

// What can be seen from one point: a part of a disc in front of it, cut by the walls and the destructibles
public class FieldOfView {
	// Between two points of the round side
	private static final double ARC_STEP = Math.toRadians(2);
	// To look just beside a corner of a wall, on both sides
	private static final double CORNER_ANGLE = 1E-5;
	// Against the rounding errors, in pixels
	private static final double SIDE_MARGIN = 0.1;

	private final GridMap map;
	private final boolean isStoppedByAll;
	private final double x;
	private final double y;
	private final double angle;
	private final double halfWidth;
	private final double distance;

	// Directions to look at, from the middle of the view
	private double[] directions = new double[256];
	private int nbDirections = 0;

	private final Path2D shape;

	// The destructibles block the view
	public FieldOfView(GridMap map, double x, double y, double angle, double width, double distance) {
		this(map, true, x, y, angle, width, distance);
	}

	// isStoppedByAll: false to see through the destructibles, angle: where the player looks, in radians. width: in degrees, 360 to see all around. distance: in pixels
	public FieldOfView(GridMap map, boolean isStoppedByAll, double x, double y, double angle, double width, double distance) {
		this.map = map;
		this.isStoppedByAll = isStoppedByAll;
		this.x = x;
		this.y = y;
		this.angle = angle;
		this.halfWidth = Math.toRadians(Math.min(360, width)) / 2;
		this.distance = distance;
		this.shape = this.createShape(width >= 360);
	}

// ======================================================================================================================================================

	// Between two corners of the walls, the limit of the view is a straight line: looking at all the corners is enough.
	// The end of the view is a corner too, where it crosses the side of a wall.
	private Path2D createShape(boolean isAllAround) {
		int nbSteps = (int) Math.ceil(this.halfWidth * 2 / FieldOfView.ARC_STEP);
		for(int i = 0; i <= nbSteps; i++) {
			this.addDirection(-this.halfWidth + this.halfWidth * 2 * i / nbSteps);
		}
		this.addCorners();
		this.addCrossings();
		Arrays.sort(this.directions, 0, this.nbDirections);

		Path2D result = new Path2D.Double();
		result.moveTo(this.x, this.y);
		for(int i = 0; i < this.nbDirections; i++) {
			double directionX = Math.cos(this.angle + this.directions[i]);
			double directionY = Math.sin(this.angle + this.directions[i]);
			double length = this.map.cast(this.x, this.y, directionX, directionY, this.distance, this.isStoppedByAll).distance;
			double pointX = this.x + directionX * length;
			double pointY = this.y + directionY * length;
			if(i == 0 && isAllAround) {
				result.reset();
				result.moveTo(pointX, pointY);
			} else {
				result.lineTo(pointX, pointY);
			}
		}
		result.closePath();
		return result;
	}

	private void addDirection(double direction) {
		if(this.nbDirections == this.directions.length) {
			this.directions = Arrays.copyOf(this.directions, this.nbDirections * 2);
		}
		this.directions[this.nbDirections++] = direction;
	}

	private void addCorners() {
		int size = this.map.getTileSize();
		int lastX = Math.min(this.map.getWidth(), (int) Math.floor((this.x + this.distance) / size));
		int lastY = Math.min(this.map.getHeight(), (int) Math.floor((this.y + this.distance) / size));
		for(int cornerX = Math.max(0, (int) Math.ceil((this.x - this.distance) / size)); cornerX <= lastX; cornerX++) {
			for(int cornerY = Math.max(0, (int) Math.ceil((this.y - this.distance) / size)); cornerY <= lastY; cornerY++) {
				double toX = cornerX * size - this.x;
				double toY = cornerY * size - this.y;
				if(this.isCorner(cornerX, cornerY) && Math.hypot(toX, toY) <= this.distance) {
					this.addCorner(toX, toY);
				}
			}
		}
	}

	private boolean isBlocked(int tileX, int tileY) {
		return this.isStoppedByAll ? this.map.isBlocked(tileX, tileY) : this.map.isWall(tileX, tileY);
	}

	// x and y: where 4 tiles meet. In the middle of a wall or of its side, there is nothing to look at.
	private boolean isCorner(int cornerX, int cornerY) {
		boolean topLeft = this.isBlocked(cornerX - 1, cornerY - 1);
		boolean topRight = this.isBlocked(cornerX, cornerY - 1);
		boolean bottomLeft = this.isBlocked(cornerX - 1, cornerY);
		boolean bottomRight = this.isBlocked(cornerX, cornerY);
		boolean isSide = topLeft == topRight && bottomLeft == bottomRight || topLeft == bottomLeft && topRight == bottomRight;
		return !isSide;
	}

	// Where the sides of the walls cross the round side
	private void addCrossings() {
		int size = this.map.getTileSize();
		for(int lineX = Math.max(0, (int) Math.ceil((this.x - this.distance) / size)); lineX <= this.map.getWidth() && lineX * size <= this.x + this.distance; lineX++) {
			double toX = lineX * size - this.x;
			double toY = Math.sqrt(Math.max(0, this.distance * this.distance - toX * toX));
			for(int sign = -1; sign <= 1; sign += 2) {
				if(this.isSideOfWall(lineX, this.y + sign * toY, true)) {
					this.addCorner(toX, sign * toY);
				}
			}
		}
		for(int lineY = Math.max(0, (int) Math.ceil((this.y - this.distance) / size)); lineY <= this.map.getHeight() && lineY * size <= this.y + this.distance; lineY++) {
			double toY = lineY * size - this.y;
			double toX = Math.sqrt(Math.max(0, this.distance * this.distance - toY * toY));
			for(int sign = -1; sign <= 1; sign += 2) {
				if(this.isSideOfWall(lineY, this.x + sign * toX, false)) {
					this.addCorner(sign * toX, toY);
				}
			}
		}
	}

	// line: of the grid, position: on this line, in pixels. Both tiles of the line are looked at when the position is where they meet.
	private boolean isSideOfWall(int line, double position, boolean isVertical) {
		int size = this.map.getTileSize();
		int last = (int) Math.floor((position + FieldOfView.SIDE_MARGIN) / size);
		for(int tile = (int) Math.floor((position - FieldOfView.SIDE_MARGIN) / size); tile <= last; tile++) {
			boolean isBefore = isVertical ? this.isBlocked(line - 1, tile) : this.isBlocked(tile, line - 1);
			boolean isAfter = isVertical ? this.isBlocked(line, tile) : this.isBlocked(tile, line);
			if(isBefore != isAfter) {
				return true;
			}
		}
		return false;
	}

	private void addCorner(double toX, double toY) {
		double direction = Math.IEEEremainder(Math.atan2(toY, toX) - this.angle, Math.PI * 2);
		if(Math.abs(direction) < this.halfWidth - FieldOfView.CORNER_ANGLE) {
			this.addDirection(direction - FieldOfView.CORNER_ANGLE);
			this.addDirection(direction + FieldOfView.CORNER_ANGLE);
		}
	}

// ======================================================================================================================================================

	// In world pixels
	public Path2D getShape() {
		return this.shape;
	}
}
