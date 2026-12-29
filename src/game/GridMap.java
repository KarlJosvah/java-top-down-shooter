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
