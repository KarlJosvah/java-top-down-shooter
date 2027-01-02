package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertArrayEquals;

import java.awt.geom.Path2D;

import java.util.Map;
import java.util.Random;
import java.util.ArrayDeque;
import java.util.Collections;

import org.junit.Test;

import config.GunType;
import config.MatchConfig;

public class SightTest {
	private final MatchConfig config = new MatchConfig();

	// They have their own test
	{
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		this.config.save(this.config.destructiblesMaximumDensity, 0.0);
		this.config.save(this.config.pistol.spread, 0.0);
		this.config.save(this.config.pistol.recoil, 0.0);
	}

	// 40 x 30 tiles of 40 pixels, empty inside
	private final GridMap map = new GridMap(40, 30, 40);

	private Player createPlayer(double x, double y) {
		return Match.createPlayer(this.config, x, y);
	}

	// Looks to the right, without moving
	private boolean sees(double x, double y) {
		return new Sight(this.config, this.map, this.createPlayer(400, 600), 0).sees(this.createPlayer(x, y));
	}

	private static void place(Match match, int id, double x, double y) {
		PlayerState old = match.getPlayer(id).getState();
		match.getPlayer(id).setState(new PlayerState(x, y, 0, 0, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0));
		match.getPlayer(id).setOldPosition(x, y);
	}

// ======================================================================================================================================================

	@Test
	public void onlyWhatIsInFrontIsSent() {
		assertTrue(this.sees(700, 600));
		assertFalse(this.sees(200, 600));
		assertFalse(this.sees(1400, 600));
		// Beside the view of 50 degrees, but in the margin of 30 more
		assertTrue(this.sees(400 + 300 * Math.cos(Math.toRadians(75)), 600 + 300 * Math.sin(Math.toRadians(75))));
		assertFalse(this.sees(400 + 300 * Math.cos(Math.toRadians(95)), 600 + 300 * Math.sin(Math.toRadians(95))));
		this.config.save(this.config.hideOutsideFov, false);
		assertTrue(this.sees(200, 600));
	}

	@Test
	public void circleAroundThePlayerIsSent() {
		// Behind: 90 pixels, a margin of 30, and half of the other player
		assertTrue(this.sees(270, 600));
		assertFalse(this.sees(255, 600));
		assertTrue(this.sees(400, 730));
		this.config.save(this.config.circleMargin, 0.0);
		assertTrue(this.sees(300, 600));
		assertFalse(this.sees(285, 600));
		// Without the circle, there is no margin either
		this.config.save(this.config.circleMargin, 30.0);
		this.config.save(this.config.circleRadius, 0.0);
		assertFalse(this.sees(350, 600));
		// Not through a wall
		this.config.save(this.config.circleRadius, 90.0);
		for(int y = 1; y < 29; y++) {
			this.map.addWall(8, y);
		}
		assertFalse(this.sees(300, 600));
	}

	@Test
	public void nobodyIsSentThroughAWall() {
		for(int y = 1; y < 29; y++) {
			this.map.addWall(15, y);
		}
		assertTrue(this.sees(570, 600));
		// Right against the other side
		assertFalse(this.sees(663, 600));
		// Also when running into the wall
		Player runner = this.createPlayer(560, 600);
		for(int i = 0; i < 20; i++) {
			runner.tick(Match.TICK_SECOND, new PlayerInput(1, 0, 0, false), this.map);
			assertFalse(new Sight(this.config, this.map, runner, 0).sees(this.createPlayer(663, 600)));
		}
	}

	@Test
	public void movingPlayerSeesBehindTheCornerInAdvance() {
		this.map.addWall(15, 15);
		Player hidden = this.createPlayer(800, 620);
		Player runner = this.createPlayer(540, 620);
		assertFalse(new Sight(this.config, this.map, runner, 0).sees(hidden));
		int firstSent = -1;
		int firstSeen = -1;
		for(int i = 0; i < 60; i++) {
			runner.tick(Match.TICK_SECOND, new PlayerInput(0, -1, 0, false), this.map);
			boolean isSeen = new FieldOfView(this.map, runner.getX(), runner.getY(), 0, 100, 900).getShape().intersects(781, 601, 38, 38);
			firstSeen = firstSeen == -1 && isSeen ? i : firstSeen;
			firstSent = firstSent == -1 && new Sight(this.config, this.map, runner, 0).sees(hidden) ? i : firstSent;
		}
		assertTrue(firstSent + " and " + firstSeen, firstSent >= 0 && firstSent < firstSeen);
	}

	@Test
	public void deadPlayerIsToldNothing() {
		this.config.save(this.config.spawnImmunity, 0.0);
		Player viewer = this.createPlayer(400, 600);
		viewer.takeHit(100000, 0, 0);
		assertFalse(new Sight(this.config, this.map, viewer, 0).sees(this.createPlayer(700, 600)));
	}

	@Test
	public void onlyTheVisiblePartOfABulletCounts() {
		Sight sight = new Sight(this.config, this.map, this.createPlayer(400, 600), 0);
		// From behind the player to its front
		Bullet bullet = new Bullet(new Shot(2, 1, 0, GunType.PISTOL, 200, 560, 0, 0), 0, this.config, this.map);
		assertArrayEquals(null, sight.findSeenPart(bullet, 0, 60), 0);
		// In the small circle
		double[] part = sight.findSeenPart(bullet, 0, 150);
		assertTrue(part[0] >= 64 && part[0] <= 96);
		assertEquals(150, part[1], 0);
		assertArrayEquals(new double[] {100, 400}, sight.findSeenPart(bullet, 100, 400), 0);
		// Only seen in the middle of its way
		part = sight.findSeenPart(new Bullet(new Shot(2, 1, 0, GunType.PISTOL, 300, 200, Math.PI / 2, 0), 0, this.config, this.map), 0, 800);
		assertTrue(part[0] > 300 && part[0] < 400 && part[1] > 400 && part[1] < 500);
	}

	@Test
	public void newestInputTellsWhereThePlayerLooks() {
		Match match = new Match(this.config, MapSize.SMALL, 3);
		match.addPlayer(1);
		match.addPlayer(2);
		int[] tile = SightTest.findFreeLine(match.getMap(), 8);
		SightTest.place(match, 1, tile[0] * 40 + 280, tile[1] * 40 + 20);
		SightTest.place(match, 2, tile[0] * 40 + 40, tile[1] * 40 + 20);
		match.tickPlayer(1, 1, new PlayerInput(0, 0, 0, false));
		InputQueue queue = new InputQueue();
		assertEquals(0, match.createSnapshot(1, 1, queue.getNewest()).getOthers().size());
		// Received, but not used yet
		queue.add(1, Collections.nCopies(5, new PlayerInput(0, 0, Math.PI, false)));
		assertEquals(1, match.createSnapshot(1, 1, queue.getNewest()).getOthers().size());
	}

	// A slow bullet flies for much longer than a shot was sent before
	@Test
	public void bulletIsSentWhenItComesIntoView() {
		this.config.save(this.config.pistol.bulletSpeed, 200.0);
		Match match = new Match(this.config, MapSize.SMALL, 3);
		match.addPlayer(1);
		match.addPlayer(2);
		// A free line of 14 tiles, 3 tiles high
		GridMap place = match.getMap();
		int[] tile = SightTest.findFreeLine(place, 14);
		double y = tile[1] * 40 + 20;
		SightTest.place(match, 1, tile[0] * 40 + 280, y);
		SightTest.place(match, 2, tile[0] * 40 + 30, y - 35);
		match.tickPlayer(1, 1, new PlayerInput(0, 0, 0, false));
		match.tickPlayer(2, 1, new PlayerInput(0, 0, 0, false, true, false));
		int firstTick = -1;
		int nbSent = 0;
		for(int i = 1; i <= 400; i++) {
			match.tick();
			Snapshot snapshot = match.createSnapshot(1, 1, null);
			assertEquals(0, snapshot.getOthers().size());
			if(snapshot.getFlights().size() == 1) {
				Flight flight = snapshot.getFlights().get(0);
				// Nothing tells where it was shot from: 250 pixels behind, out of the circle of 120
				assertTrue("" + flight.x, flight.x > tile[0] * 40 + 280 - 120 - 16);
				assertEquals(y - 35, flight.y, 1E-6);
				// It is at the place where it really was at this moment
				assertEquals(tile[0] * 40 + 30 + flight.tick * 2, flight.x, 1E-6);
				firstTick = firstTick == -1 ? i : firstTick;
				nbSent++;
			}
			// The shooter already knows it
			assertEquals(0, match.createSnapshot(2, 1, null).getFlights().size());
		}
		assertTrue("" + firstTick, firstTick > Match.REPEAT_TICKS && firstTick < 200);
		assertTrue("" + nbSent, nbSent > Match.REPEAT_TICKS && nbSent < 300);
	}

	// The range of the gun and the end of the flight would also tell where it was shot from
	@Test
	public void endOfAFlightIsToldOnlyWhenItIsSeen() {
		this.config.save(this.config.wallDensity, 0.0);
		this.config.save(this.config.pistol.range, 600.0);
		Match match = new Match(this.config, MapSize.SMALL, 3);
		match.addPlayer(1);
		match.addPlayer(2);
		// Crosses the circle of the first player, from behind it, and stops in the dark
		SightTest.place(match, 1, 800, 600);
		SightTest.place(match, 2, 740, 300);
		match.tickPlayer(1, 1, new PlayerInput(0, 0, 0, false));
		match.tickPlayer(2, 1, new PlayerInput(0, 0, Math.PI / 2, false, true, false));
		int nbFlying = 0;
		int nbOver = 0;
		for(int i = 1; i <= 100; i++) {
			match.tick();
			for(Flight flight: match.createSnapshot(1, 1, null).getFlights()) {
				nbFlying += flight.isOver() ? 0 : 1;
				nbOver += flight.isOver() ? 1 : 0;
				assertFalse(flight.isStoppedByObject);
				assertTrue("" + flight.y, flight.y > 600 - 120 - 16);
				assertTrue("" + flight.end, flight.y + flight.end < 600 + 120 + 16);
			}
		}
		assertTrue(nbFlying + " " + nbOver, nbFlying > 5 && nbOver > 15);
	}

	// First tile of a horizontal line without any wall beside it
	private static int[] findFreeLine(GridMap map, int length) {
		for(int y = 2; y < map.getHeight() - 2; y++) {
			for(int x = 1; x < map.getWidth() - length; x++) {
				boolean isFree = true;
				for(int i = 0; i < length * 3; i++) {
					isFree &= !map.isWall(x + i / 3, y - 1 + i % 3);
				}
				if(isFree) {
					return new int[] {x, y};
				}
			}
		}
		throw new AssertionError("No free line");
	}

// ======================================================================================================================================================

	// Two views of the same player: one knows everyone, the other only what the host sends normally
	@Test
	public void everythingOnTheScreenWasSent() {
		int nbSeen = 0;
		int nbMissing = 0;
		int nbSent = 0;
		int nbTicks = 0;
		for(int seed = 0; seed < 8; seed++) {
			Random random = new Random(seed);
			Match match = new Match(this.config, MapSize.SMALL, seed);
			for(int id = 1; id <= 5; id++) {
				match.addPlayer(id);
			}
			MatchView all = new MatchView(1, this.config, match.getMap());
			MatchView normal = new MatchView(1, this.config, match.getMap());
			// 20 ms to go to the host, and as much to come back
			ArrayDeque<PlayerInput> toHost = new ArrayDeque<PlayerInput>();
			int lastInput = 0;
			ArrayDeque<Snapshot[]> toPlayer = new ArrayDeque<Snapshot[]>();
			double angle = 0;
			double turn = 0;
			PlayerInput[] inputs = new PlayerInput[6];
			for(int i = 0; i < 1500; i++) {
				for(int id = 1; id <= 5; id++) {
					if(i % 30 == 0) {
						inputs[id] = new PlayerInput(random.nextInt(3) - 1, random.nextInt(3) - 1, 0, false);
					}
				}
				// Up to 290 degrees per second
				turn = i % 40 == 0 ? random.nextDouble() * 0.1 - 0.05 : turn;
				angle = Math.IEEEremainder(angle + turn, Math.PI * 2);
				PlayerInput own = new PlayerInput(inputs[1].getDirectionX(), inputs[1].getDirectionY(), angle, false);
				all.tick(own);
				normal.tick(own);
				if(all.getPlayer() != null) {
					toHost.add(own);
				}
				if(toHost.size() > 2) {
					match.tickPlayer(1, ++lastInput, toHost.poll());
				}
				for(int id = 2; id <= 5; id++) {
					match.tickPlayer(id, i + 1, inputs[id]);
				}
				match.tick();
				this.config.save(this.config.hideOutsideFov, false);
				Snapshot full = match.createSnapshot(1, lastInput, null);
				this.config.save(this.config.hideOutsideFov, true);
				Snapshot filtered = match.createSnapshot(1, lastInput, null);
				toPlayer.add(new Snapshot[] {full, filtered});
				if(toPlayer.size() > 2) {
					Snapshot[] received = toPlayer.poll();
					if(i % 2 == 0) {
						all.addSnapshot(received[0]);
						normal.addSnapshot(received[1]);
					}
				}
				if(i < 100) {
					continue;
				}
				nbTicks += 4;
				nbSent += filtered.getOthers().size();
				Player viewer = all.getPlayer();
				Path2D view = new FieldOfView(match.getMap(), true, viewer.getX(), viewer.getY(), angle, 100, 900, 90).getShape();
				for(Map.Entry<Integer, Player> other: all.getOthers().entrySet()) {
					Player shown = other.getValue();
					if(view.intersects(shown.getX() - 15, shown.getY() - 15, 30, 30)) {
						nbSeen++;
						nbMissing += normal.getOthers().containsKey(other.getKey()) ? 0 : 1;
					}
				}
			}
		}
		String text = nbSeen + " seen, " + nbMissing + " missing, " + nbSent + " sent of " + nbTicks;
		assertTrue(text, nbSeen > 1000);
		// Someone can still turn back suddenly
		assertTrue(text, nbMissing <= nbSeen / 200);
		assertTrue(text, nbSent < nbTicks * 0.6);
	}

	// The quick answers must never hide something that the exact view shows
	@Test
	public void sameAnswerAsTheExactView() {
		Random random = new Random(5);
		MatchConfig fullConfig = new MatchConfig();
		int nbSeen = 0;
		for(int i = 0; i < 60; i++) {
			fullConfig.save(fullConfig.viewMargin, new double[] {0, 30, 130}[i % 3]);
			fullConfig.save(fullConfig.circleRadius, i % 2 * 300.0);
			GridMap randomMap = new Match(fullConfig, MapSize.SMALL, i).getMap();
			double x = 60 + random.nextDouble() * (randomMap.getWidth() * 40 - 120);
			double y = 60 + random.nextDouble() * (randomMap.getHeight() * 40 - 120);
			double angle = random.nextDouble() * 20 - 10;
			Player viewer = Match.createPlayer(fullConfig, x, y);
			Sight sight = new Sight(fullConfig, randomMap, viewer, angle);
			FieldOfView view = new FieldOfView(randomMap, true, x, y, angle, viewer.getFovAngle() + fullConfig.viewMargin.get() * 2, viewer.getFovDistance(), i % 2 * 330);
			for(int j = 0; j < 500; j++) {
				double size = 1 + random.nextDouble() * 200;
				double otherX = random.nextDouble() * randomMap.getWidth() * 40;
				double otherY = random.nextDouble() * randomMap.getHeight() * 40;
				boolean isSeen = view.getShape().intersects(otherX - size / 2, otherY - size / 2, size, size);
				assertEquals(isSeen, sight.sees(otherX, otherY, size));
				nbSeen += isSeen ? 1 : 0;
			}
		}
		assertTrue("" + nbSeen, nbSeen > 1000 && nbSeen < 29000);
	}
}
