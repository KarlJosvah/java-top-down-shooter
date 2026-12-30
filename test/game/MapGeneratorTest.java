package game;

import static org.junit.Assert.fail;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import java.nio.file.Path;
import java.nio.file.Files;

import java.util.ArrayDeque;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import config.MatchConfig;

public class MapGeneratorTest {
	private static final int NB_SEEDS = 100;

	@Rule
	public TemporaryFolder folder = new TemporaryFolder();

	private MatchConfig load(String text) throws Exception {
		Path file = this.folder.getRoot().toPath().resolve("match.properties");
		Files.writeString(file, text);
		MatchConfig result = new MatchConfig();
		result.load(file);
		return result;
	}

	private static String toText(GridMap map) {
		StringBuilder result = new StringBuilder();
		for(int y = 0; y < map.getHeight(); y++) {
			for(int x = 0; x < map.getWidth(); x++) {
				result.append(map.isWall(x, y) ? '#' : '.');
			}
			result.append('\n');
		}
		return result.toString();
	}

	private static int countInnerWalls(GridMap map) {
		int result = 0;
		for(int x = 1; x < map.getWidth() - 1; x++) {
			for(int y = 1; y < map.getHeight() - 1; y++) {
				result += map.isWall(x, y) ? 1 : 0;
			}
		}
		return result;
	}

	private static boolean isFreeSquare(GridMap map, int x, int y) {
		return !map.isWall(x, y) && !map.isWall(x + 1, y) && !map.isWall(x, y + 1) && !map.isWall(x + 1, y + 1);
	}

	// Moves a square of 2 x 2 tiles, wider than a player, everywhere it can go: it must cover all the floor
	private static void checkConnected(GridMap map) {
		boolean[][] visited = new boolean[map.getWidth()][map.getHeight()];
		boolean[][] covered = new boolean[map.getWidth()][map.getHeight()];
		ArrayDeque<int[]> toVisit = new ArrayDeque<int[]>();
		assertTrue(MapGeneratorTest.isFreeSquare(map, 1, 1));
		visited[1][1] = true;
		toVisit.add(new int[] {1, 1});
		while(!toVisit.isEmpty()) {
			int[] tile = toVisit.remove();
			int x = tile[0];
			int y = tile[1];
			covered[x][y] = covered[x + 1][y] = covered[x][y + 1] = covered[x + 1][y + 1] = true;
			for(int[] next: new int[][] {{x + 1, y}, {x - 1, y}, {x, y + 1}, {x, y - 1}}) {
				if(MapGeneratorTest.isFreeSquare(map, next[0], next[1]) && !visited[next[0]][next[1]]) {
					visited[next[0]][next[1]] = true;
					toVisit.add(next);
				}
			}
		}
		for(int x = 0; x < map.getWidth(); x++) {
			for(int y = 0; y < map.getHeight(); y++) {
				if(!map.isWall(x, y) && !covered[x][y]) {
					fail(x + ", " + y + " cannot be reached\n" + MapGeneratorTest.toText(map));
				}
			}
		}
	}

// ======================================================================================================================================================

	@Test
	public void allOpenAreasAreConnected() {
		for(MapSize size: MapSize.values()) {
			for(long seed = 0; seed < MapGeneratorTest.NB_SEEDS; seed++) {
				MapGeneratorTest.checkConnected(MapGenerator.generate(new MatchConfig(), size, seed));
			}
		}
	}

	@Test
	public void openAreasStayConnectedWithTheMostWalls() throws Exception {
		MatchConfig config = this.load("map.wall-density = 15\n");
		for(long seed = 0; seed < MapGeneratorTest.NB_SEEDS; seed++) {
			MapGeneratorTest.checkConnected(MapGenerator.generate(config, MapSize.SMALL, seed));
		}
	}

	@Test
	public void boundaryIsSolid() {
		GridMap map = MapGenerator.generate(new MatchConfig(), MapSize.SMALL, 1);
		for(int x = 0; x < map.getWidth(); x++) {
			assertTrue(map.isWall(x, 0) && map.isWall(x, map.getHeight() - 1));
		}
		for(int y = 0; y < map.getHeight(); y++) {
			assertTrue(map.isWall(0, y) && map.isWall(map.getWidth() - 1, y));
		}
		assertTrue(map.isWall(-1, 5) && map.isWall(5, map.getHeight()));
	}

	@Test
	public void sameSeedGivesTheSameMap() {
		String map = MapGeneratorTest.toText(MapGenerator.generate(new MatchConfig(), MapSize.RANDOM, 42));

		assertEquals(map, MapGeneratorTest.toText(MapGenerator.generate(new MatchConfig(), MapSize.RANDOM, 42)));
		assertFalse(map.equals(MapGeneratorTest.toText(MapGenerator.generate(new MatchConfig(), MapSize.RANDOM, 43))));
	}

	@Test
	public void presetsUseTheConfig() throws Exception {
		GridMap map = MapGenerator.generate(this.load("map.large-width = 90\nmap.large-height = 70\nmap.tile-size = 32\nplayer.collision-size = 30\n"), MapSize.LARGE, 1);

		assertEquals(90, map.getWidth());
		assertEquals(70, map.getHeight());
		assertEquals(32, map.getTileSize());
	}

	@Test
	public void randomSizeStaysInItsRange() throws Exception {
		MatchConfig config = this.load("map.random-width-min = 30\nmap.random-width-max = 32\nmap.random-height-min = 25\nmap.random-height-max = 25\n");
		boolean[] found = new boolean[33];
		for(long seed = 0; seed < MapGeneratorTest.NB_SEEDS; seed++) {
			GridMap map = MapGenerator.generate(config, MapSize.RANDOM, seed);
			assertTrue(map.getWidth() >= 30 && map.getWidth() <= 32);
			assertEquals(25, map.getHeight());
			found[map.getWidth()] = true;
		}
		assertTrue(found[30] && found[31] && found[32]);
	}

	@Test
	public void wallDensityIsRespected() throws Exception {
		for(MapSize size: MapSize.values()) {
			for(long seed = 0; seed < MapGeneratorTest.NB_SEEDS; seed++) {
				GridMap map = MapGenerator.generate(new MatchConfig(), size, seed);
				double wanted = (map.getWidth() - 2) * (map.getHeight() - 2) * new MatchConfig().wallDensity.get() / 100;
				// The last wall can go a bit over
				assertEquals(size + ", seed " + seed, wanted, MapGeneratorTest.countInnerWalls(map), 9);
			}
		}
		assertEquals(0, MapGeneratorTest.countInnerWalls(MapGenerator.generate(this.load("map.wall-density = 0\n"), MapSize.SMALL, 1)));
	}
}
