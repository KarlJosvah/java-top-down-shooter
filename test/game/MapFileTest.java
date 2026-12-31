package game;

import static org.junit.Assert.fail;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import java.awt.Point;

import java.io.IOException;

import java.util.List;
import java.util.Random;

import java.awt.geom.Point2D;

import org.junit.Test;

import config.MatchConfig;
import config.TargetType;

public class MapFileTest {
	private static MapFile read(String... lines) throws IOException {
		return new MapFile("test", List.of(lines));
	}

	private static void checkRefused(String problem, String... lines) {
		try {
			MapFileTest.read(lines);
		} catch(IOException e) {
			assertEquals("Map test: " + problem, e.getMessage());
			return;
		}
		fail("Accepted, instead of: " + problem);
	}

// ======================================================================================================================================================

	@Test
	public void tilesAreRead() throws IOException {
		MapFile file = MapFileTest.read(
			"########",
			"#S.T...#",
			"#......#",
			"#..##..#",
			"#EE....#",
			"#EE...S#",
			"########",
			""
		);
		GridMap map = file.createMap(40);
		assertEquals("8 7 40", map.getWidth() + " " + map.getHeight() + " " + map.getTileSize());
		assertTrue(map.isWall(3, 3) && map.isWall(4, 3) && map.isWall(0, 3));
		// Everything else is floor
		assertTrue(!map.isBlocked(1, 1) && !map.isBlocked(3, 1) && !map.isBlocked(1, 4));
		assertEquals(List.of(new Point(1, 1), new Point(6, 5)), file.getTiles(MapFile.SPAWN));
		assertEquals(4, file.getTiles(MapFile.EQUIPMENT).size());
	}

	@Test
	public void wrongSizeIsRefused() {
		MapFileTest.checkRefused("0 lines, but it must be from 5 to 200");
		MapFileTest.checkRefused("4 lines, but it must be from 5 to 200", "#####", "#S..#", "#...#", "#####");
		MapFileTest.checkRefused("line 1: 3 characters, but it must be from 5 to 200", "###", "###", "###", "###", "###");
		MapFileTest.checkRefused("line 3: 4 characters, but the first line has 5", "#####", "#S..#", "#..#", "#...#", "#####");
	}

	@Test
	public void wrongTileIsRefused() {
		MapFileTest.checkRefused("line 3, character 4: unknown character 'x'", "#####", "#S..#", "#..x#", "#...#", "#####");
		MapFileTest.checkRefused("line 4, character 5: the border must be a wall", "#####", "#S..#", "#...#", "#....", "#####");
		MapFileTest.checkRefused("no place to spawn: at least one S is needed", "#####", "#...#", "#...#", "#...#", "#####");
	}

	@Test
	public void closedAreaIsRefused() {
		MapFileTest.checkRefused("line 2, character 5: this tile cannot be reached", "#######", "#S.#..#", "#..#..#", "#..#..#", "#######");
	}

	@Test
	public void narrowWayIsRefused() {
		// The other side can be reached, but only through one tile
		MapFileTest.checkRefused("line 2, character 5: the way to this tile is less than 2 tiles wide", "########", "#S.#...#", "#..#...#", "#......#", "#..#...#", "#..#...#", "########");
	}

	@Test
	public void missingFileIsRefused() {
		try {
			MapFile.load("nothing");
		} catch(IOException e) {
			assertEquals("Map nothing: the file assets/maps/nothing.txt does not exist", e.getMessage());
			return;
		}
		fail();
	}

	@Test
	public void trainingGroundIsLargeWithFewWalls() throws IOException {
		MatchConfig config = new MatchConfig();
		MapFile file = MapFile.load(config.trainingMap.get());
		GridMap map = file.createMap(40);
		assertEquals(config.largeMapWidth.get() + " " + config.largeMapHeight.get(), map.getWidth() + " " + map.getHeight());
		int border = 2 * (map.getWidth() + map.getHeight()) - 4;
		double density = 100.0 * (file.getTiles(MapFile.WALL).size() - border) / ((map.getWidth() - 2) * (map.getHeight() - 2));
		assertTrue("" + density, density > 1 && density < config.wallDensity.get());
		assertTrue(!file.getTiles(MapFile.EQUIPMENT).isEmpty());
		// Every behavior is there
		for(TargetType type: TargetType.values()) {
			assertTrue("" + type, !file.getTiles(type.getCharacter()).isEmpty());
		}
	}

// ======================================================================================================================================================

	@Test
	public void playersOnlySpawnOnTheSpawnTiles() throws IOException {
		MapFile file = MapFile.load("training-ground");
		SpawnFinder finder = new SpawnFinder(file.createMap(40), new Random(1), file.getTiles(MapFile.SPAWN));
		for(int i = 0; i < 100; i++) {
			Point2D place = finder.find(List.of(), i % 2 == 0 ? null : new Point2D.Double(400, 400), 1);
			assertTrue("" + place, file.getTiles(MapFile.SPAWN).contains(new Point((int) (place.getX() / 40), (int) (place.getY() / 40))));
			assertEquals(20, place.getX() % 40, 0);
		}
	}

	@Test
	public void trainingNeverHasDestructibles() throws IOException {
		MatchConfig config = new MatchConfig();
		config.save(config.destructiblesIntervalMin, 0.1);
		config.save(config.destructiblesIntervalMax, 0.1);
		Match match = Match.createTraining(config, MapFile.load("training-ground"), 1);
		for(int i = 0; i < 2000; i++) {
			match.tick();
		}
		assertEquals(0, match.getMap().getDestructibles().size());
		assertEquals(null, match.pollDestructibleChange());
	}
}
