package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import java.util.Random;

import org.junit.Test;

import config.MatchConfig;

public class PlayerTest {
	private static final double TICK = 0.01;
	private static final double SIZE = 38;
	private static final double RADIUS = PlayerTest.SIZE / 2;
	private static final double SPEED = 300;
	private static final double DELTA = 1E-6;

	// 20 x 20 tiles of 40 pixels, empty inside
	private final GridMap map = new GridMap(20, 20, 40);
	private final Player player = PlayerTest.createPlayer(400, 400, PlayerTest.SPEED);

	private static final double ANGLE = 1.5;

	private static Player createPlayer(double x, double y, double speed) {
		MatchConfig config = new MatchConfig();
		return new Player(x, y, PlayerTest.SIZE, speed, new Dodge(config), new GunSlots(config), new Life(config), new Push(config), new Effects(config), new ThrowableSlots(config), new Flash(config));
	}

	private static void move(Player player, GridMap map, int directionX, int directionY, int nbTicks) {
		for(int i = 0; i < nbTicks; i++) {
			player.tick(PlayerTest.TICK, directionX, directionY, PlayerTest.ANGLE, false, map);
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
				Player player = PlayerTest.createPlayer(400, 400, PlayerTest.SPEED);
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
				Player player = PlayerTest.createPlayer(80, 80, speed);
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
		this.player.tick(10, 1, 0, PlayerTest.ANGLE, false, this.map);
		assertTrue(this.player.getX() <= 15 * 40 - PlayerTest.RADIUS + PlayerTest.DELTA);
	}

	private void dodge(int directionX, int directionY) {
		this.player.tick(PlayerTest.TICK, directionX, directionY, PlayerTest.ANGLE, true, this.map);
	}

	@Test
	public void dodgeIsAFastMoveOfTheRightLength() {
		// 15 ticks of dodge, without holding the direction after the first one
		this.dodge(1, 0);
		PlayerTest.move(this.player, this.map, 0, 0, 13);
		assertTrue(this.player.getX() < 560 - 1);
		PlayerTest.move(this.player, this.map, 0, 0, 1);
		assertEquals(560, this.player.getX(), PlayerTest.DELTA);
		PlayerTest.move(this.player, this.map, 0, 0, 10);
		assertEquals(560, this.player.getX(), PlayerTest.DELTA);
		assertEquals(400, this.player.getY(), PlayerTest.DELTA);
	}

	@Test
	public void diagonalDodgeIsNotLonger() {
		this.dodge(-1, 1);
		PlayerTest.move(this.player, this.map, 0, 0, 20);
		assertEquals(160, Math.hypot(this.player.getX() - 400, this.player.getY() - 400), PlayerTest.DELTA);
	}

	@Test
	public void directionCannotChangeDuringADodge() {
		this.dodge(1, 0);
		PlayerTest.move(this.player, this.map, 0, 1, 14);
		assertEquals(560, this.player.getX(), PlayerTest.DELTA);
		assertEquals(400, this.player.getY(), PlayerTest.DELTA);
		PlayerTest.move(this.player, this.map, 0, 1, 1);
		assertEquals(403, this.player.getY(), PlayerTest.DELTA);
	}

	@Test
	public void dodgeWithoutMovingUsesNothing() {
		this.dodge(0, 0);
		assertEquals(400, this.player.getX(), 0);
		assertEquals(3, this.player.getDodgeCharges());
	}

	@Test
	public void eachChargeComesBackAfterItsOwnCooldown() {
		// Asking during a dodge uses nothing: one dodge starts every 15 ticks, until there are no charges left
		for(int i = 0; i < 100; i++) {
			this.dodge(i % 2 == 0 ? 1 : -1, 0);
			assertEquals(i < 15 ? 2 : i < 30 ? 1 : 0, this.player.getDodgeCharges());
		}
		// Used at the ticks 0, 15 and 30, and back 300 ticks later
		for(int i = 100; i < 400; i++) {
			PlayerTest.move(this.player, this.map, 0, 0, 1);
			assertEquals("tick " + i, i < 300 ? 0 : i < 315 ? 1 : i < 330 ? 2 : 3, this.player.getDodgeCharges());
		}
	}

	@Test
	public void dodgeNeverEntersAWall() {
		for(long seed = 0; seed < 10; seed++) {
			GridMap map = MapGenerator.generate(new MatchConfig(), MapSize.SMALL, seed);
			Random random = new Random(seed);
			Player player = PlayerTest.createPlayer(80, 80, PlayerTest.SPEED);
			for(int i = 0; i < 4000; i++) {
				// Always moving to the same side for a while, to meet walls
				int directionX = (i / 100 + (int) seed) % 3 - 1;
				player.tick(PlayerTest.TICK, directionX, random.nextInt(3) - 1, PlayerTest.ANGLE, true, map);
				PlayerTest.checkOutOfWalls(player, map);
			}
		}
	}

	@Test
	public void playerSpawnsOutOfTheWalls() {
		for(MapSize size: MapSize.values()) {
			for(long seed = 0; seed < 100; seed++) {
				Match match = new Match(new MatchConfig(), size, seed);
				match.addPlayer(1);
				PlayerTest.checkOutOfWalls(match.getPlayer(1), match.getMap());
			}
		}
	}
}
