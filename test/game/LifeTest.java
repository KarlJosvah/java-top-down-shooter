package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

import config.MatchConfig;

public class LifeTest {
	private static final double DELTA = 1E-9;

	private final MatchConfig config = new MatchConfig();

	// The players can stand anywhere, and still know each other. Nothing is in the way.
	{
		this.config.save(this.config.hideOutsideFov, false);
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		this.config.save(this.config.destructiblesMaximumDensity, 0.0);
		this.config.save(this.config.pistol.spread, 0.0);
		this.config.save(this.config.pistol.recoil, 0.0);
	}

	private void check(LifeState life, int hp, int shield) {
		assertEquals(hp, life.hp);
		assertEquals(shield, life.shield);
	}

	private static void tick(Match match, double seconds) {
		for(int i = 0; i < Math.round(seconds * Match.TICK_SPEED); i++) {
			match.tick();
		}
	}

	// Player 1 shoots player 2, who is put next to it
	private void shoot(Match match) {
		Player shooter = match.getPlayer(1);
		Player target = match.getPlayer(2);
		double angle = match.getMap().getWallDistance(shooter.getX(), shooter.getY(), 1, 0, 500) > 200 ? 0 : Math.PI;
		PlayerState old = target.getState();
		target.setState(new PlayerState(shooter.getX() + Math.cos(angle) * 60, shooter.getY(), 0, 0, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0));
		match.tickPlayer(1, 1, new PlayerInput(0, 0, angle, false, true, false));
		for(int i = 0; i < 25; i++) {
			// The time to shoot again
			match.tickPlayer(1, 1, new PlayerInput(0, 0, angle, false));
			match.tick();
		}
	}

	private Match createMatch() {
		Match result = new Match(this.config, MapSize.SMALL, 3);
		result.addPlayer(1);
		result.addPlayer(2);
		return result;
	}

// ======================================================================================================================================================

	@Test
	public void shieldAbsorbsFirst() {
		this.config.save(this.config.spawnImmunity, 0.0);
		Life life = new Life(this.config);
		this.check(life.getState(), 200, 20);
		assertFalse(life.takeDamage(15, 0));
		this.check(life.getState(), 200, 5);
		assertFalse(life.takeDamage(25, 0));
		this.check(life.getState(), 180, 0);
		assertTrue(life.takeDamage(500, 0));
		this.check(life.getState(), 0, 0);
		assertTrue(life.getState().isDead());
		// Only dies once
		assertFalse(life.takeDamage(10, 0));
	}

	@Test
	public void immunityProtectsForAWhile() {
		Life life = new Life(this.config);
		for(int i = 0; i < 199; i++) {
			life.tick(0.01);
		}
		assertFalse(life.takeDamage(500, 0));
		this.check(life.getState(), 200, 20);
		life.tick(0.01);
		assertTrue(life.takeDamage(500, 0));
	}

	@Test
	public void bulletsHurtAfterTheImmunity() {
		Match match = this.createMatch();
		this.shoot(match);
		this.check(match.getPlayer(2).getLife(), 200, 20);
		LifeTest.tick(match, 2);
		this.shoot(match);
		this.check(match.getPlayer(2).getLife(), 195, 0);
		this.shoot(match);
		this.check(match.getPlayer(2).getLife(), 170, 0);
		this.check(match.getPlayer(1).getLife(), 200, 20);
	}

	@Test
	public void deadPlayerWaitsThenStartsAgain() {
		this.config.save(this.config.pistol.damage, 1000);
		Match match = this.createMatch();
		LifeTest.tick(match, 2);
		match.tickPlayer(2, 1, new PlayerInput(0, 0, 0, false, true, false));
		assertEquals(11, match.getPlayer(2).getGunState().magazine);
		this.shoot(match);
		Player dead = match.getPlayer(2);
		assertTrue(dead.getLife().isDead());
		double x = dead.getX();
		double y = dead.getY();

		// It cannot do anything, and the others do not see it
		match.tickPlayer(2, 2, new PlayerInput(1, 1, 0, true, true, true));
		assertEquals(x, dead.getX(), 0);
		assertEquals(11, dead.getGunState().magazine);
		assertEquals(0, match.createSnapshot(1, 1, null).getOthers().size());
		assertEquals(1, match.createSnapshot(2, 1, null).getOthers().size());

		int spawnNumber = dead.getLife().spawnNumber;
		LifeTest.tick(match, 4.7);
		assertTrue(dead.getLife().isDead());
		LifeTest.tick(match, 0.3);
		this.check(dead.getLife(), 200, 20);
		assertTrue(dead.getLife().isImmune());
		assertNotEquals(spawnNumber, dead.getLife().spawnNumber);
		assertEquals(12, dead.getGunState().magazine);
		assertEquals(3, dead.getDodgeCharges());
		assertTrue(Math.hypot(dead.getX() - x, dead.getY() - y) > 400);
		assertEquals(1, match.createSnapshot(1, 1, null).getOthers().size());
	}

	@Test
	public void bulletsFlyOverTheDead() {
		this.config.save(this.config.pistol.damage, 1000);
		Match match = this.createMatch();
		LifeTest.tick(match, 2);
		this.shoot(match);
		LifeTest.tick(match, 0.5);
		assertEquals(0, match.createSnapshot(1, 1, null).getHits().size());
		this.shoot(match);
		assertEquals(0, match.createSnapshot(1, 1, null).getHits().size());
	}

	@Test
	public void dodgeProtectsOnlyIfAsked() {
		for(boolean isProtecting: new boolean[] {false, true}) {
			this.config.save(this.config.dodgeInvulnerability, isProtecting);
			this.config.save(this.config.dodgeDistance, 0.0);
			this.config.save(this.config.dodgeDuration, 2.0);
			Match match = this.createMatch();
			LifeTest.tick(match, 2);
			PlayerState old = match.getPlayer(2).getState();
			match.getPlayer(2).setState(new PlayerState(old.x, old.y, 2, 1, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0));
			assertEquals(isProtecting, !match.getPlayer(2).takeHit(1000, 0, 0));
		}
	}

	@Test
	public void playersSpawnFarFromEachOther() {
		for(int seed = 0; seed < 30; seed++) {
			Match match = new Match(this.config, MapSize.SMALL, seed);
			for(int id = 1; id <= 4; id++) {
				match.addPlayer(id);
				for(int other = 1; other < id; other++) {
					double distance = Math.hypot(match.getPlayer(id).getX() - match.getPlayer(other).getX(), match.getPlayer(id).getY() - match.getPlayer(other).getY());
					// The map is 1600 x 1200
					assertTrue(seed + ": " + distance, distance > 500);
				}
			}
		}
	}

	@Test
	public void placeOfTheDeathCountsAsConfigured() {
		GridMap map = new GridMap(40, 30, 40);
		SpawnFinder finder = new SpawnFinder(map, new java.util.Random(1));
		java.awt.geom.Point2D left = new java.awt.geom.Point2D.Double(80, 600);
		for(int i = 0; i < 50; i++) {
			assertTrue(finder.find(java.util.List.of(), left, 1).getX() > 1300);
			assertTrue(finder.find(java.util.List.of(left), null, 1).getX() > 1300);
		}
		boolean isIgnored = false;
		for(int i = 0; i < 50; i++) {
			isIgnored |= finder.find(java.util.List.of(), left, 0).getX() < 800;
		}
		assertTrue(isIgnored);
	}

	@Test
	public void timerEndsExactly() {
		double left = 0.3;
		for(int i = 0; i < 30; i++) {
			assertTrue(left > 0);
			left = Timer.countDown(left, 0.01);
		}
		assertEquals(0, left, 0);
		assertEquals(0.5, Timer.countDown(1, 0.5), LifeTest.DELTA);
	}
}
