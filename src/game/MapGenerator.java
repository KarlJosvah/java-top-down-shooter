package game;

import java.util.Random;

import config.MatchConfig;

// Places straight and L-shaped walls at random, always far enough from each other:
// a player can go around each of them, so all the open areas are connected
public class MapGenerator {
	// Free tiles around each wall. A player also fits in one tile, but just.
	static final int GAP = 2;

	private static final int MIN_WALL_LENGTH = 3;
	private static final int MAX_WALL_LENGTH = 5;
	private static final double L_SHAPE_CHANCE = 0.25;
	// The generator stops there when no more walls fit
	private static final int MAX_TRIES_PER_TILE = 20;

// ======================================================================================================================================================

	// The same config, size and seed always give the same map
	public static GridMap generate(MatchConfig config, MapSize size, long seed) {
		Random random = new Random(seed);
		GridMap map = MapGenerator.createEmpty(config, size, random);

		int nbTiles = (map.getWidth() - 2) * (map.getHeight() - 2);
		int nbWallsWanted = (int) Math.round(nbTiles * config.wallDensity.get() / 100);
		int nbWalls = 0;
		for(int i = 0; i < nbTiles * MapGenerator.MAX_TRIES_PER_TILE && nbWalls < nbWallsWanted; i++) {
			int[][] wall = MapGenerator.randomWall(map, random);
			if(MapGenerator.canPlace(map, wall)) {
				for(int[] tile: wall) {
					map.addWall(tile[0], tile[1]);
				}
				nbWalls += wall.length;
			}
		}
		return map;
	}

	private static GridMap createEmpty(MatchConfig config, MapSize size, Random random) {
		int tileSize = config.tileSize.get();
		switch(size) {
			case SMALL:
				return new GridMap(config.smallMapWidth.get(), config.smallMapHeight.get(), tileSize);
			case MEDIUM:
				return new GridMap(config.mediumMapWidth.get(), config.mediumMapHeight.get(), tileSize);
			case LARGE:
				return new GridMap(config.largeMapWidth.get(), config.largeMapHeight.get(), tileSize);
			default:
				int width = MapGenerator.randomBetween(random, config.randomMapWidthMin.get(), config.randomMapWidthMax.get());
				int height = MapGenerator.randomBetween(random, config.randomMapHeightMin.get(), config.randomMapHeightMax.get());
				return new GridMap(width, height, tileSize);
		}
	}

// ======================================================================================================================================================

	// Tiles {x, y} of a wall. It may not fit in the map.
	private static int[][] randomWall(GridMap map, Random random) {
		int x = random.nextInt(map.getWidth());
		int y = random.nextInt(map.getHeight());
		boolean isHorizontal = random.nextBoolean();
		int length = MapGenerator.randomBetween(random, MapGenerator.MIN_WALL_LENGTH, MapGenerator.MAX_WALL_LENGTH);
		// The second part of an L starts from the first tile, on one side or the other
		int secondLength = 0;
		if(random.nextDouble() < MapGenerator.L_SHAPE_CHANCE) {
			secondLength = MapGenerator.randomBetween(random, MapGenerator.MIN_WALL_LENGTH, MapGenerator.MAX_WALL_LENGTH) - 1;
		}
		int direction = random.nextBoolean() ? 1 : -1;
		int secondDirection = random.nextBoolean() ? 1 : -1;

		int[][] result = new int[length + secondLength][];
		for(int i = 0; i < result.length; i++) {
			boolean isFirstPart = i < length;
			int distance = isFirstPart ? i * direction : (i - length + 1) * secondDirection;
			result[i] = isFirstPart == isHorizontal ? new int[] {x + distance, y} : new int[] {x, y + distance};
		}
		return result;
	}

	private static boolean canPlace(GridMap map, int[][] wall) {
		for(int[] tile: wall) {
			for(int x = tile[0] - MapGenerator.GAP; x <= tile[0] + MapGenerator.GAP; x++) {
				for(int y = tile[1] - MapGenerator.GAP; y <= tile[1] + MapGenerator.GAP; y++) {
					if(map.isWall(x, y)) {
						return false;
					}
				}
			}
		}
		return true;
	}

	private static int randomBetween(Random random, int min, int max) {
		return min + random.nextInt(max - min + 1);
	}
}
