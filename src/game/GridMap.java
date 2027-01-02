package game;

import java.awt.geom.Point2D;

import java.util.List;
import java.util.ArrayList;

// Walls and destructibles of a match, on a grid. Positions are in tiles.
public class GridMap {
	// Straight way from a point
	static class Ray {
		// Free, in pixels
		final double distance;
		// False if nothing is on the way
		final boolean isStopped;
		// What stops it, in tiles
		final int tileX;
		final int tileY;

		private Ray(double distance, boolean isStopped, int tileX, int tileY) {
			this.distance = distance;
			this.isStopped = isStopped;
			this.tileX = tileX;
			this.tileY = tileY;
		}
	}

	private final int width;
	private final int height;
	private final int tileSize;
	private final boolean[][] walls;
	// 0 where there is no destructible
	private final int[][] destructibleHps;
	// Only on the training ground
	private final boolean[][] equipments;

	// The outer boundary is made of walls, and is included in the size
	GridMap(int width, int height, int tileSize) {
		this.width = width;
		this.height = height;
		this.tileSize = tileSize;
		this.walls = new boolean[width][height];
		this.destructibleHps = new int[width][height];
		this.equipments = new boolean[width][height];
		for(int x = 0; x < width; x++) {
			for(int y = 0; y < height; y++) {
				this.walls[x][y] = x == 0 || y == 0 || x == width - 1 || y == height - 1;
			}
		}
	}

// ======================================================================================================================================================

	// Only the walls: one bit per tile, line by line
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

	void addEquipment(int x, int y) {
		this.equipments[x][y] = true;
	}

	// Center of the equipment area, or null on a map without it
	public Point2D getEquipmentCenter() {
		double sumX = 0;
		double sumY = 0;
		int nbTiles = 0;
		for(int x = 0; x < this.width; x++) {
			for(int y = 0; y < this.height; y++) {
				if(this.equipments[x][y]) {
					sumX += (x + 0.5) * this.tileSize;
					sumY += (y + 0.5) * this.tileSize;
					nbTiles++;
				}
			}
		}
		return nbTiles == 0 ? null : new Point2D.Double(sumX / nbTiles, sumY / nbTiles);
	}

	// True for the tiles of the equipment area
	public boolean isEquipment(int x, int y) {
		return x >= 0 && y >= 0 && x < this.width && y < this.height && this.equipments[x][y];
	}

	// Same, for a point in pixels
	public boolean isInEquipment(double x, double y) {
		return this.isEquipment((int) Math.floor(x / this.tileSize), (int) Math.floor(y / this.tileSize));
	}

	// Everything outside of the map is a wall
	public boolean isWall(int x, int y) {
		return x < 0 || y < 0 || x >= this.width || y >= this.height || this.walls[x][y];
	}

	// A wall or a destructible: the players cannot go there
	public boolean isBlocked(int x, int y) {
		return this.isWall(x, y) || this.destructibleHps[x][y] > 0;
	}

	// 2 x 2 free tiles: room for a player. x and y: the first one
	boolean isFreePlace(int x, int y) {
		return !this.isBlocked(x, y) && !this.isBlocked(x + 1, y) && !this.isBlocked(x, y + 1) && !this.isBlocked(x + 1, y + 1);
	}

	// 0 if there is none
	public int getDestructibleHp(int x, int y) {
		return this.isWall(x, y) ? 0 : this.destructibleHps[x][y];
	}

	// hp: 0 to remove it. Returns false if it cannot be there.
	public boolean setDestructible(int x, int y, int hp) {
		if(this.isWall(x, y) || hp < 0) {
			return false;
		}
		this.destructibleHps[x][y] = hp;
		return true;
	}

	public List<DestructibleState> getDestructibles() {
		List<DestructibleState> result = new ArrayList<DestructibleState>();
		for(int x = 0; x < this.width; x++) {
			for(int y = 0; y < this.height; y++) {
				if(this.destructibleHps[x][y] > 0) {
					result.add(new DestructibleState(x, y, this.destructibleHps[x][y]));
				}
			}
		}
		return result;
	}

// ======================================================================================================================================================

	// From a point to the first wall in a direction of length 1, or maxDistance if there is none before
	public double getWallDistance(double x, double y, double directionX, double directionY, double maxDistance) {
		return this.cast(x, y, directionX, directionY, maxDistance, false).distance;
	}

	// Same as getWallDistance, but also up to the first destructible
	public double getFreeDistance(double x, double y, double directionX, double directionY, double maxDistance) {
		return this.cast(x, y, directionX, directionY, maxDistance, true).distance;
	}

	// Goes from tile to tile, so nothing can be missed. isStoppedByAll: also by the destructibles
	Ray cast(double x, double y, double directionX, double directionY, double maxDistance, boolean isStoppedByAll) {
		int tileX = (int) Math.floor(x / this.tileSize);
		int tileY = (int) Math.floor(y / this.tileSize);
		// Distance to the next vertical and horizontal line of the grid, then between two of them
		double nextX = GridMap.getLineDistance(x, tileX, directionX, this.tileSize);
		double nextY = GridMap.getLineDistance(y, tileY, directionY, this.tileSize);
		double distance = 0;
		while(!(isStoppedByAll ? this.isBlocked(tileX, tileY) : this.isWall(tileX, tileY))) {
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
				return new Ray(maxDistance, false, tileX, tileY);
			}
		}
		return new Ray(distance, true, tileX, tileY);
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
