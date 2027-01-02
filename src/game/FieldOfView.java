package game;

import java.awt.geom.Path2D;

import java.util.Arrays;

// What can be seen from one point: a part of a disc in front of it, and a small circle all around, cut by the walls and the destructibles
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

	// Directions to look at, from the middle of the part that is being made
	private double[] directions = new double[256];
	private int nbDirections = 0;

	private final Path2D shape;

	// Without the circle. The destructibles block the view
	public FieldOfView(GridMap map, double x, double y, double angle, double width, double distance) {
		this(map, true, x, y, angle, width, distance, 0);
	}

	// isStoppedByAll: false to see through the destructibles, angle: where the player looks, in radians. width: in degrees, 360 to see all around. distance: in pixels, circleRadius: same, 0 for no circle
	public FieldOfView(GridMap map, boolean isStoppedByAll, double x, double y, double angle, double width, double distance, double circleRadius) {
		this.map = map;
		this.isStoppedByAll = isStoppedByAll;
		this.x = x;
		this.y = y;
		this.shape = this.createShape(angle, Math.toRadians(Math.min(360, width)) / 2, distance, circleRadius);
	}

// ======================================================================================================================================================

	// Only one outline: the front, then the part of the circle that is not in front
	private Path2D createShape(double angle, double halfWidth, double distance, double circleRadius) {
		Path2D result = new Path2D.Double();
		boolean isAllAround = halfWidth >= Math.PI;
		if(!isAllAround && circleRadius <= 0) {
			result.moveTo(this.x, this.y);
		}
		this.addPart(result, angle, halfWidth, Math.max(distance, circleRadius));
		if(!isAllAround && circleRadius > 0) {
			this.addPart(result, angle + Math.PI, Math.PI - halfWidth, circleRadius);
		}
		result.closePath();
		return result;
	}

	// Between two corners of the walls, the limit of the view is a straight line: looking at all the corners is enough.
	// The end of the view is a corner too, where it crosses the side of a wall.
	// angle: of the middle of this part, halfWidth: on each side of it
	private void addPart(Path2D path, double angle, double halfWidth, double distance) {
		this.nbDirections = 0;
		int nbSteps = (int) Math.ceil(halfWidth * 2 / FieldOfView.ARC_STEP);
		for(int i = 0; i <= nbSteps; i++) {
			this.addDirection(-halfWidth + halfWidth * 2 * i / nbSteps);
		}
		this.addCorners(angle, halfWidth, distance);
		this.addCrossings(angle, halfWidth, distance);
		Arrays.sort(this.directions, 0, this.nbDirections);
		for(int i = 0; i < this.nbDirections; i++) {
			double directionX = Math.cos(angle + this.directions[i]);
			double directionY = Math.sin(angle + this.directions[i]);
			double length = this.map.cast(this.x, this.y, directionX, directionY, distance, this.isStoppedByAll).distance;
			double pointX = this.x + directionX * length;
			double pointY = this.y + directionY * length;
			if(path.getCurrentPoint() == null) {
				path.moveTo(pointX, pointY);
			} else {
				path.lineTo(pointX, pointY);
			}
		}
	}

	private void addDirection(double direction) {
		if(this.nbDirections == this.directions.length) {
			this.directions = Arrays.copyOf(this.directions, this.nbDirections * 2);
		}
		this.directions[this.nbDirections++] = direction;
	}

	private void addCorners(double angle, double halfWidth, double distance) {
		int size = this.map.getTileSize();
		int lastX = Math.min(this.map.getWidth(), (int) Math.floor((this.x + distance) / size));
		int lastY = Math.min(this.map.getHeight(), (int) Math.floor((this.y + distance) / size));
		for(int cornerX = Math.max(0, (int) Math.ceil((this.x - distance) / size)); cornerX <= lastX; cornerX++) {
			for(int cornerY = Math.max(0, (int) Math.ceil((this.y - distance) / size)); cornerY <= lastY; cornerY++) {
				double toX = cornerX * size - this.x;
				double toY = cornerY * size - this.y;
				if(this.isCorner(cornerX, cornerY) && Math.hypot(toX, toY) <= distance) {
					this.addCorner(toX, toY, angle, halfWidth);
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
	private void addCrossings(double angle, double halfWidth, double distance) {
		int size = this.map.getTileSize();
		for(int lineX = Math.max(0, (int) Math.ceil((this.x - distance) / size)); lineX <= this.map.getWidth() && lineX * size <= this.x + distance; lineX++) {
			double toX = lineX * size - this.x;
			double toY = Math.sqrt(Math.max(0, distance * distance - toX * toX));
			for(int sign = -1; sign <= 1; sign += 2) {
				if(this.isSideOfWall(lineX, this.y + sign * toY, true)) {
					this.addCorner(toX, sign * toY, angle, halfWidth);
				}
			}
		}
		for(int lineY = Math.max(0, (int) Math.ceil((this.y - distance) / size)); lineY <= this.map.getHeight() && lineY * size <= this.y + distance; lineY++) {
			double toY = lineY * size - this.y;
			double toX = Math.sqrt(Math.max(0, distance * distance - toY * toY));
			for(int sign = -1; sign <= 1; sign += 2) {
				if(this.isSideOfWall(lineY, this.x + sign * toX, false)) {
					this.addCorner(sign * toX, toY, angle, halfWidth);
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

	private void addCorner(double toX, double toY, double angle, double halfWidth) {
		double direction = Math.IEEEremainder(Math.atan2(toY, toX) - angle, Math.PI * 2);
		if(Math.abs(direction) < halfWidth - FieldOfView.CORNER_ANGLE) {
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
