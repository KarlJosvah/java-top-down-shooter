package game;

// Walls of a match, on a grid. Positions are in tiles.
public class GridMap {
	private final int width;
	private final int height;
	private final int tileSize;
	private final boolean[][] walls;

	// The outer boundary is made of walls, and is included in the size
	GridMap(int width, int height, int tileSize) {
		this.width = width;
		this.height = height;
		this.tileSize = tileSize;
		this.walls = new boolean[width][height];
		for(int x = 0; x < width; x++) {
			for(int y = 0; y < height; y++) {
				this.walls[x][y] = x == 0 || y == 0 || x == width - 1 || y == height - 1;
			}
		}
	}

// ======================================================================================================================================================

	// One bit per tile, line by line
	public byte[] toBytes() {
		byte[] result = new byte[(this.width * this.height + 7) / 8];
		for(int i = 0; i < this.width * this.height; i++) {
			if(this.walls[i % this.width][i / this.width]) {
				result[i / 8] |= 1 << i % 8;
			}
		}
		return result;
	}

	// The opposite of toBytes
	public static GridMap fromBytes(int width, int height, int tileSize, byte[] bytes) {
		GridMap result = new GridMap(width, height, tileSize);
		for(int i = 0; i < width * height; i++) {
			if((bytes[i / 8] >> i % 8 & 1) == 1) {
				result.addWall(i % width, i / width);
			}
		}
		return result;
	}

	void addWall(int x, int y) {
		this.walls[x][y] = true;
	}

	// Everything outside of the map is a wall
	public boolean isWall(int x, int y) {
		return x < 0 || y < 0 || x >= this.width || y >= this.height || this.walls[x][y];
	}

	// From a point to the first wall in a direction of length 1, or maxDistance if there is none before.
	// Goes from tile to tile, so nothing can be missed.
	public double getWallDistance(double x, double y, double directionX, double directionY, double maxDistance) {
		int tileX = (int) Math.floor(x / this.tileSize);
		int tileY = (int) Math.floor(y / this.tileSize);
		// Distance to the next vertical and horizontal line of the grid, then between two of them
		double nextX = GridMap.getLineDistance(x, tileX, directionX, this.tileSize);
		double nextY = GridMap.getLineDistance(y, tileY, directionY, this.tileSize);
		double distance = 0;
		while(!this.isWall(tileX, tileY)) {
			if(nextX < nextY) {
				distance = nextX;
				nextX += this.tileSize / Math.abs(directionX);
				tileX += directionX > 0 ? 1 : -1;
			} else {
				distance = nextY;
				nextY += this.tileSize / Math.abs(directionY);
				tileY += directionY > 0 ? 1 : -1;
			}
			if(distance >= maxDistance) {
				return maxDistance;
			}
		}
		return distance;
	}

	private static double getLineDistance(double position, int tile, double direction, int tileSize) {
		if(direction == 0) {
			return Double.POSITIVE_INFINITY;
		}
		double line = (direction > 0 ? tile + 1 : tile) * tileSize;
		return (line - position) / direction;
	}

// ======================================================================================================================================================

	public int getWidth() {
		return this.width;
	}

	public int getHeight() {
		return this.height;
	}

	// Side of a tile, in world pixels
	public int getTileSize() {
		return this.tileSize;
	}
}
