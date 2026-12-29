package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import java.util.Random;

import org.junit.Test;

import config.MatchConfig;

public class PlayerTest {
	private static final double TICK = 0.01;
	private static final double SIZE = 44;
	private static final double RADIUS = PlayerTest.SIZE / 2;
	private static final double SPEED = 300;
	private static final double DELTA = 1E-6;

	// 20 x 20 tiles of 40 pixels, empty inside
	private final GridMap map = new GridMap(20, 20, 40);
	private final Player player = new Player(400, 400, PlayerTest.SIZE, PlayerTest.SPEED);

	private static final double ANGLE = 1.5;

	private static void move(Player player, GridMap map, int directionX, int directionY, int nbTicks) {
		for(int i = 0; i < nbTicks; i++) {
			player.tick(PlayerTest.TICK, directionX, directionY, PlayerTest.ANGLE, map);
		}
	}

	// Looks at every tile of the map, unlike the player
	private static void checkOutOfWalls(Player player, GridMap map) {
		int size = map.getTileSize();
		for(int x = 0; x < map.getWidth(); x++) {
			for(int y = 0; y < map.getHeight(); y++) {
				if(!map.isWall(x, y)) {
					continue;
				}
				double distanceX = Math.max(0, Math.max(x * size - player.getX(), player.getX() - (x + 1) * size));
				double distanceY = Math.max(0, Math.max(y * size - player.getY(), player.getY() - (y + 1) * size));
				double distance = Math.hypot(distanceX, distanceY);
				if(distance < player.getRadius() - PlayerTest.DELTA) {
					throw new AssertionError("In the wall " + x + ", " + y + ": " + player.getX() + ", " + player.getY());
				}
			}
		}
	}

// ======================================================================================================================================================

	@Test
	public void allDirectionsHaveTheSameSpeed() {
		for(int directionX = -1; directionX <= 1; directionX++) {
			for(int directionY = -1; directionY <= 1; directionY++) {
				Player player = new Player(400, 400, PlayerTest.SIZE, PlayerTest.SPEED);
				PlayerTest.move(player, this.map, directionX, directionY, 50);
				double expected = directionX == 0 && directionY == 0 ? 0 : PlayerTest.SPEED / 2;
				assertEquals(expected, Math.hypot(player.getX() - 400, player.getY() - 400), PlayerTest.DELTA);
				// Looking somewhere does not depend on moving
				assertEquals(PlayerTest.ANGLE, player.getAngle(), 0);
			}
		}
	}

	@Test
	public void playerIsDrawnBetweenTwoTicks() {
		PlayerTest.move(this.player, this.map, 1, 0, 1);
		assertEquals(400, this.player.getX(0), PlayerTest.DELTA);
		assertEquals(401.5, this.player.getX(0.5), PlayerTest.DELTA);
		assertEquals(403, this.player.getX(1), PlayerTest.DELTA);

		PlayerTest.move(this.player, this.map, 0, 0, 1);
		assertEquals(403, this.player.getX(0), PlayerTest.DELTA);
	}

	@Test
	public void wallsStopThePlayer() {
		PlayerTest.move(this.player, this.map, -1, 0, 500);
		assertEquals(40 + PlayerTest.RADIUS, this.player.getX(), PlayerTest.DELTA);
		assertEquals(400, this.player.getY(), PlayerTest.DELTA);

		PlayerTest.move(this.player, this.map, -1, -1, 500);
		assertEquals(40 + PlayerTest.RADIUS, this.player.getX(), PlayerTest.DELTA);
		assertEquals(40 + PlayerTest.RADIUS, this.player.getY(), PlayerTest.DELTA);
	}

	@Test
	public void playerSlidesAlongAWallWithoutCatchingOnItsTiles() {
		PlayerTest.move(this.player, this.map, 0, -1, 500);
		double step = PlayerTest.SPEED * PlayerTest.TICK / Math.sqrt(2);
		for(int i = 0; i < 100; i++) {
			double oldX = this.player.getX();
			PlayerTest.move(this.player, this.map, 1, -1, 1);
			assertEquals(step, this.player.getX() - oldX, PlayerTest.DELTA);
			assertEquals(40 + PlayerTest.RADIUS, this.player.getY(), PlayerTest.DELTA);
		}
	}

	@Test
	public void playerFitsBetweenTwoWalls() {
		// Two free tiles between the walls, from y = 360 to y = 440
		for(int x = 12; x < 16; x++) {
			this.map.addWall(x, 8);
			this.map.addWall(x, 11);
		}
		PlayerTest.move(this.player, this.map, 1, 0, 500);
		assertEquals(19 * 40 - PlayerTest.RADIUS, this.player.getX(), PlayerTest.DELTA);
	}

	@Test
	public void playerNeverEntersAWall() {
		// The last speed moves by 20 pixels each tick
		for(double speed: new double[] {50, 300, 2000}) {
			for(long seed = 0; seed < 10; seed++) {
				GridMap map = MapGenerator.generate(new MatchConfig(), MapSize.SMALL, seed);
				Player player = new Player(80, 80, PlayerTest.SIZE, speed);
				Random random = new Random(seed);
				for(int i = 0; i < 200; i++) {
					int directionX = random.nextInt(3) - 1;
					int directionY = random.nextInt(3) - 1;
					for(int j = 0; j < 20; j++) {
						PlayerTest.move(player, map, directionX, directionY, 1);
						PlayerTest.checkOutOfWalls(player, map);
					}
				}
			}
		}
	}

	@Test
	public void aVeryLongTickDoesNotGoThroughAWall() {
		this.map.addWall(15, 10);
		this.map.addWall(15, 9);
		this.player.tick(10, 1, 0, PlayerTest.ANGLE, this.map);
		assertTrue(this.player.getX() <= 15 * 40 - PlayerTest.RADIUS + PlayerTest.DELTA);
	}

	@Test
	public void playerSpawnsOutOfTheWalls() {
		for(MapSize size: MapSize.values()) {
			for(long seed = 0; seed < 100; seed++) {
				Match match = new Match(new MatchConfig(), size, seed);
				PlayerTest.checkOutOfWalls(match.getPlayer(), match.getMap());
			}
		}
	}
}
