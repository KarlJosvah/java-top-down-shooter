package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertEquals;

import java.awt.geom.Point2D;

import java.util.List;
import java.util.Random;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Collections;

import org.junit.Test;

import config.GunType;
import config.MatchConfig;

public class DestructiblesTest {
	private final MatchConfig config = new MatchConfig();
	// 40 x 30 tiles of 40 pixels, empty inside
	private final GridMap map = new GridMap(40, 30, 40);

	private Bullet shoot(double x, double y, double angle) {
		return new Bullet(new Shot(1, 1, 0, GunType.PISTOL, x, y, angle, 0), 0, this.config, this.map);
	}

	// Without any at the start
	private Match createMatch() {
		this.config.save(this.config.pistol.spread, 0.0);
		this.config.save(this.config.pistol.recoil, 0.0);
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		this.config.save(this.config.destructiblesIntervalMax, 3600.0);
		this.config.save(this.config.destructiblesIntervalMin, 3600.0);
		return new Match(this.config, MapSize.SMALL, 3);
	}

	private static void place(Player player, double x, double y) {
		PlayerState old = player.getState();
		player.setState(new PlayerState(x, y, 0, 0, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0));
		player.setOldPosition(x, y);
	}

	// First tile of a horizontal line without any wall beside it
	private static int[] findFreeLine(GridMap map, int length) {
		for(int y = 2; y < map.getHeight() - 2; y++) {
			for(int x = 1; x < map.getWidth() - length; x++) {
				boolean isFree = true;
				for(int i = 0; i < length * 3; i++) {
					isFree &= !map.isBlocked(x + i / 3, y - 1 + i % 3);
				}
				if(isFree) {
					return new int[] {x, y};
				}
			}
		}
		throw new AssertionError("No free line");
	}

	// Every place where a player fits can be reached from the others
	private static void checkConnected(GridMap map) {
		boolean[][] isReached = new boolean[map.getWidth()][map.getHeight()];
		ArrayDeque<int[]> toDo = new ArrayDeque<int[]>();
		int nbPlaces = 0;
		for(int x = 0; x < map.getWidth(); x++) {
			for(int y = 0; y < map.getHeight(); y++) {
				if(map.isFreePlace(x, y)) {
					nbPlaces++;
					if(toDo.isEmpty()) {
						toDo.add(new int[] {x, y});
					}
				}
			}
		}
		int nbReached = 0;
		isReached[toDo.peek()[0]][toDo.peek()[1]] = true;
		while(!toDo.isEmpty()) {
			int[] place = toDo.poll();
			nbReached++;
			for(int[] move: new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				int x = place[0] + move[0];
				int y = place[1] + move[1];
				if(map.isFreePlace(x, y) && !isReached[x][y]) {
					isReached[x][y] = true;
					toDo.add(new int[] {x, y});
				}
			}
		}
		assertEquals(nbPlaces, nbReached);
	}

// ======================================================================================================================================================

	@Test
	public void startingOnesCoverTheWantedPart() {
		for(MapSize size: MapSize.values()) {
			for(int seed = 0; seed < 20; seed++) {
				GridMap random = new Match(this.config, size, seed).getMap();
				int wanted = (int) Math.round((random.getWidth() - 2) * (random.getHeight() - 2) * 0.03);
				assertEquals(wanted, random.getDestructibles().size());
				DestructiblesTest.checkConnected(random);
			}
		}
	}

	// As many as possible, in every kind of map
	@Test
	public void noPassageIsEverClosed() {
		this.config.save(this.config.destructiblesMaximumDensity, 20.0);
		this.config.save(this.config.destructiblesStartingDensity, 20.0);
		for(double wallDensity: new double[] {0, 8, 15}) {
			this.config.save(this.config.wallDensity, wallDensity);
			for(int seed = 0; seed < 30; seed++) {
				DestructiblesTest.checkConnected(new Match(this.config, MapSize.SMALL, seed).getMap());
			}
		}
	}

	@Test
	public void twoTilesWidePassageIsNotNarrowed() {
		// Two walls with a passage of 2 tiles between them
		for(int y = 1; y < 29; y++) {
			if(y != 14 && y != 15) {
				this.map.addWall(20, y);
			}
		}
		this.config.save(this.config.destructiblesMaximumDensity, 20.0);
		this.config.save(this.config.destructiblesStartingDensity, 20.0);
		for(int seed = 0; seed < 50; seed++) {
			this.map.getDestructibles().forEach(old -> this.map.setDestructible(old.x, old.y, 0));
			new Destructibles(this.config, this.map, new Random(seed));
			assertFalse(this.map.isBlocked(20, 14) || this.map.isBlocked(20, 15));
			DestructiblesTest.checkConnected(this.map);
		}
	}

	@Test
	public void newOnesAppearUpToTheMaximum() {
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		Destructibles destructibles = new Destructibles(this.config, this.map, new Random(1));
		int number = 0;
		int longest = 0;
		int ticks = 0;
		// 5 to 15 seconds between two times, 1 to 4 each time, at most 4 % of 38 x 28
		for(int i = 0; i < 100 * 600; i++) {
			destructibles.tick(Match.TICK_SECOND, Collections.emptyList(), new GroundItems(this.config, new Random(1), false), new Projectiles());
			ticks++;
			int newNumber = this.map.getDestructibles().size();
			if(newNumber > number) {
				assertTrue("" + ticks, ticks >= 499);
				assertTrue(newNumber - number <= 4);
				longest = Math.max(longest, ticks);
				ticks = 0;
			}
			number = newNumber;
		}
		assertEquals(43, number);
		assertTrue("" + longest, longest <= 1501);
		// A destroyed one leaves its place to another
		DestructibleState destroyed = this.map.getDestructibles().get(0);
		destructibles.damage(destroyed.x, destroyed.y, 1000);
		assertEquals(42, this.map.getDestructibles().size());
		for(int i = 0; i < 1501; i++) {
			destructibles.tick(Match.TICK_SECOND, Collections.emptyList(), new GroundItems(this.config, new Random(1), false), new Projectiles());
		}
		assertEquals(43, this.map.getDestructibles().size());
	}

	@Test
	public void newOnesStayAwayFromThePlayers() {
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		this.config.save(this.config.destructiblesMaximumDensity, 20.0);
		this.config.save(this.config.destructiblesPlayerDistance, 300.0);
		this.config.save(this.config.destructiblesIntervalMin, 0.1);
		this.config.save(this.config.destructiblesIntervalMax, 0.1);
		Player player = Match.createPlayer(this.config, 800, 600);
		Destructibles destructibles = new Destructibles(this.config, this.map, new Random(1));
		for(int i = 0; i < 3000; i++) {
			destructibles.tick(Match.TICK_SECOND, List.of(player), new GroundItems(this.config, new Random(1), false), new Projectiles());
		}
		assertTrue(this.map.getDestructibles().size() > 100);
		for(DestructibleState state: this.map.getDestructibles()) {
			assertTrue(Math.hypot(state.x * 40 + 20 - 800, state.y * 40 + 20 - 600) > 319);
		}
	}

	@Test
	public void theyCanBeOnlyAgainstTheWalls() {
		this.config.save(this.config.destructiblesOnlyNextToWalls, true);
		this.config.save(this.config.destructiblesIntervalMin, 0.1);
		this.config.save(this.config.destructiblesIntervalMax, 0.1);
		for(MapSize size: MapSize.values()) {
			for(int seed = 0; seed < 10; seed++) {
				Match match = new Match(this.config, size, seed);
				GridMap random = match.getMap();
				int nbTiles = (random.getWidth() - 2) * (random.getHeight() - 2);
				assertEquals((int) Math.round(nbTiles * 0.03), random.getDestructibles().size());
				// Also those that appear later
				for(int i = 0; i < 1000; i++) {
					match.tick();
				}
				assertEquals((int) Math.round(nbTiles * 0.04), random.getDestructibles().size());
				for(DestructibleState state: random.getDestructibles()) {
					assertTrue(random.isWall(state.x - 1, state.y) || random.isWall(state.x + 1, state.y) || random.isWall(state.x, state.y - 1) || random.isWall(state.x, state.y + 1));
				}
				DestructiblesTest.checkConnected(random);
			}
		}
	}

	@Test
	public void playersSpawnBesideThem() {
		this.config.save(this.config.destructiblesMaximumDensity, 20.0);
		this.config.save(this.config.destructiblesStartingDensity, 20.0);
		for(int seed = 0; seed < 100; seed++) {
			Match match = new Match(this.config, MapSize.SMALL, seed);
			for(int id = 1; id <= 5; id++) {
				match.addPlayer(id);
				Player player = match.getPlayer(id);
				for(DestructibleState state: match.getMap().getDestructibles()) {
					double toX = Math.max(0, Math.abs(player.getX() - state.x * 40 - 20) - 20);
					double toY = Math.max(0, Math.abs(player.getY() - state.y * 40 - 20) - 20);
					assertTrue(Math.hypot(toX, toY) >= player.getRadius());
				}
			}
		}
	}

// ======================================================================================================================================================

	@Test
	public void theyBlockThePlayersUntilDestroyed() {
		Player player = Match.createPlayer(this.config, 400, 620);
		this.map.setDestructible(15, 15, 10);
		for(int i = 0; i < 200; i++) {
			player.tick(Match.TICK_SECOND, new PlayerInput(1, 0, 0, i == 50), this.map);
		}
		assertEquals(600 - player.getRadius(), player.getX(), 1E-6);
		this.map.setDestructible(15, 15, 0);
		for(int i = 0; i < 100; i++) {
			player.tick(Match.TICK_SECOND, new PlayerInput(1, 0, 0, false), this.map);
		}
		assertTrue(player.getX() > 700);
	}

	// Between a wall and a destructible, even when not exactly in front of the gap
	@Test
	public void playerGoesThroughAGapOfOneTile() {
		this.map.addWall(15, 16);
		this.map.addWall(16, 16);
		this.map.setDestructible(15, 14, 10);
		for(boolean isDodging: new boolean[] {false, true}) {
			for(int side = -15; side <= 15; side++) {
				Player player = Match.createPlayer(this.config, 500, 620 + side);
				for(int i = 0; i < 150; i++) {
					player.tick(Match.TICK_SECOND, new PlayerInput(1, 0, 0, isDodging), this.map);
				}
				assertTrue(side + ": " + player.getX(), player.getX() > 760);
			}
		}
		// And the other way, up and down
		this.map.setDestructible(24, 10, 10);
		this.map.setDestructible(26, 10, 10);
		Player player = Match.createPlayer(this.config, 1010, 300);
		for(int i = 0; i < 150; i++) {
			player.tick(Match.TICK_SECOND, new PlayerInput(0, 1, 0, false), this.map);
		}
		assertTrue("" + player.getY(), player.getY() > 600);
	}

	@Test
	public void theyBlockTheViewUntilDestroyed() {
		this.map.setDestructible(15, 15, 10);
		assertFalse(new FieldOfView(this.map, 400, 620, 0, 100, 900).getShape().contains(700, 620));
		assertTrue(new FieldOfView(this.map, false, 400, 620, 0, 100, 900, 0).getShape().contains(700, 620));
		// The host does not tell who is behind either
		Player player = Match.createPlayer(this.config, 400, 620);
		Player hidden = Match.createPlayer(this.config, 663, 620);
		assertFalse(new Sight(this.config, this.map, player, 0).sees(hidden));
		this.config.save(this.config.destructiblesBlockVision, false);
		assertTrue(new Sight(this.config, this.map, player, 0).sees(hidden));
		this.config.save(this.config.destructiblesBlockVision, true);
		this.map.setDestructible(15, 15, 0);
		assertTrue(new FieldOfView(this.map, 400, 620, 0, 100, 900).getShape().contains(700, 620));
		assertTrue(new Sight(this.config, this.map, player, 0).sees(hidden));
	}

	@Test
	public void bulletFindsTheRightTileInEveryDirection() {
		Random random = new Random(1);
		this.map.setDestructible(20, 15, 10);
		int nbHits = 0;
		for(double speed: new double[] {100, 1200, 20000}) {
			this.config.save(this.config.pistol.bulletSpeed, speed);
			for(int i = 0; i < 500; i++) {
				double from = random.nextDouble() * 7;
				double x = 820 + Math.cos(from) * 200;
				double y = 620 + Math.sin(from) * 200;
				// At most 0.12 radian beside its middle: always in the tile
				double angle = from + Math.PI + random.nextDouble() * 0.16 - 0.08;
				Bullet bullet = this.shoot(x, y, angle);
				GridMap.Ray obstacle = null;
				while(obstacle == null && !bullet.isStopped()) {
					bullet.tick(Match.TICK_SECOND);
					obstacle = bullet.findDestructible(this.map);
				}
				assertEquals("20 15", obstacle.tileX + " " + obstacle.tileY);
				double distance = bullet.getDistance(0) + obstacle.distance;
				double hitX = Math.abs(x + Math.cos(angle) * distance - 820);
				double hitY = Math.abs(y + Math.sin(angle) * distance - 620);
				// Exactly on its side
				assertEquals(20, Math.max(hitX, hitY), 1E-6);
				nbHits++;
			}
		}
		assertEquals(1500, nbHits);
	}

	@Test
	public void bulletOnlyMeetsWhatIsInFrontOfIt() {
		Bullet bullet = this.shoot(400, 620, 0);
		for(int i = 0; i < 20; i++) {
			bullet.tick(Match.TICK_SECOND);
		}
		// It appears behind the bullet, that is already at 640
		this.map.setDestructible(13, 15, 10);
		bullet.tick(Match.TICK_SECOND);
		assertNull(bullet.findDestructible(this.map));
		// Behind a wall
		this.map.addWall(17, 15);
		this.map.setDestructible(18, 15, 10);
		Bullet other = this.shoot(600, 620, 0);
		while(!other.isStopped()) {
			other.tick(Match.TICK_SECOND);
			assertNull(other.findDestructible(this.map));
		}
	}

	@Test
	public void bulletsDestroyThemBeforeThePlayerBehind() {
		this.config.save(this.config.spawnImmunity, 0.0);
		this.config.save(this.config.hideOutsideFov, false);
		Match match = this.createMatch();
		match.addPlayer(1);
		match.addPlayer(2);
		int[] tile = DestructiblesTest.findFreeLine(match.getMap(), 9);
		double y = tile[1] * 40 + 20;
		DestructiblesTest.place(match.getPlayer(1), tile[0] * 40 + 40, y);
		DestructiblesTest.place(match.getPlayer(2), tile[0] * 40 + 300, y);
		assertTrue(match.getMap().setDestructible(tile[0] + 4, tile[1], 75));
		for(int shot = 1; shot <= 4; shot++) {
			match.tickPlayer(1, shot * 2 - 1, new PlayerInput(0, 0, 0, false, true, false));
			for(int i = 0; i < 25; i++) {
				match.tick();
			}
			List<Hit> hits = match.createSnapshot(2, 0, null).getHits();
			Hit hit = hits.get(hits.size() - 1);
			assertEquals(shot * 2 - 1, hit.inputNumber);
			// Three bullets of 25 for the destructible, then the player
			assertEquals(Math.max(0, 75 - 25 * shot), match.getMap().getDestructibleHp(tile[0] + 4, tile[1]));
			assertEquals(shot <= 3 ? 120 : 260 - 19 - 4, hit.distance, 1E-6);
			assertEquals(shot <= 3 ? 0 : 25, match.getScores().get(1).damage);
			match.tickPlayer(1, shot * 2, new PlayerInput(0, 0, 0, false));
			// Time to shoot again
			for(int i = 0; i < 25; i++) {
				match.tickPlayer(1, 1000, new PlayerInput(0, 0, 0, false));
			}
		}
		for(int hp: new int[] {50, 25, 0}) {
			assertEquals(hp, match.pollDestructibleChange().hp);
		}
		assertNull(match.pollDestructibleChange());
	}

	@Test
	public void bulletsCanFlyOverThem() {
		this.config.save(this.config.destructiblesBlockBullets, false);
		Match match = this.createMatch();
		match.addPlayer(1);
		int[] tile = DestructiblesTest.findFreeLine(match.getMap(), 9);
		DestructiblesTest.place(match.getPlayer(1), tile[0] * 40 + 40, tile[1] * 40 + 20);
		match.getMap().setDestructible(tile[0] + 4, tile[1], 75);
		match.tickPlayer(1, 1, new PlayerInput(0, 0, 0, false, true, false));
		for(int i = 0; i < 60; i++) {
			match.tick();
		}
		assertEquals(75, match.getMap().getDestructibleHp(tile[0] + 4, tile[1]));
	}

	// The map of the player changes later than the one of the host
	@Test
	public void ownPlayerAgreesWithTheHostAfterTheChanges() {
		this.config.save(this.config.destructiblesIntervalMin, 0.1);
		this.config.save(this.config.destructiblesIntervalMax, 0.5);
		Match match = new Match(this.config, MapSize.SMALL, 5);
		match.addPlayer(1);
		GridMap copy = GridMap.fromBytes(40, 30, 40, match.getMap().toBytes());
		match.getMap().getDestructibles().forEach(state -> copy.setDestructible(state.x, state.y, state.hp));
		MatchView view = new MatchView(1, this.config, copy);
		InputQueue queue = new InputQueue();
		ArrayDeque<Runnable> toHost = new ArrayDeque<Runnable>();
		ArrayDeque<Runnable> toPlayer = new ArrayDeque<Runnable>();
		Random random = new Random(1);
		int nbDestroyed = 0;
		PlayerInput input = new PlayerInput(0, 0, 0, false);
		for(int i = 0; i < 20000; i++) {
			if(i % 20 == 0) {
				input = new PlayerInput(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextDouble() * 6 - 3, false, i % 40 == 0, i % 1200 == 0);
			}
			view.tick(i > 19900 ? new PlayerInput(0, 0, 0, false) : input);
			int first = view.getFirstPendingInput();
			List<PlayerInput> inputs = view.getPendingInputs();
			toHost.add(() -> queue.add(first, inputs));
			if(toHost.size() > 4) {
				toHost.poll().run();
			}
			int number = queue.getLastInput() + 1;
			for(PlayerInput received: queue.take()) {
				match.tickPlayer(1, number++, received);
			}
			match.tick();
			List<DestructibleState> changes = new ArrayList<DestructibleState>();
			DestructibleState change = null;
			while((change = match.pollDestructibleChange()) != null) {
				changes.add(change);
				nbDestroyed += change.hp == 0 ? 1 : 0;
			}
			Snapshot snapshot = match.createSnapshot(1, queue.getLastInput(), queue.getNewest());
			toPlayer.add(() -> {
				changes.forEach(state -> assertTrue(view.setDestructible(state)));
				view.addSnapshot(snapshot);
			});
			if(toPlayer.size() > 4) {
				toPlayer.poll().run();
			}
		}
		assertTrue("" + nbDestroyed, nbDestroyed > 0);
		Point2D host = new Point2D.Double(match.getPlayer(1).getX(), match.getPlayer(1).getY());
		assertEquals(0, host.distance(view.getPlayer().getX(), view.getPlayer().getY()), 0);
	}
}
