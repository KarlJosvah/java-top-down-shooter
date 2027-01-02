package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import java.awt.geom.Point2D;

import java.util.List;

import org.junit.Before;
import org.junit.Test;

import config.EffectType;
import config.MatchConfig;
import config.ThrowableType;

public class ThrowablesTest {
	private static final double DELTA = 1E-6;

	private final MatchConfig config = new MatchConfig();
	private Match match;
	private int inputNumber = 0;

	@Before
	public void createMatch() {
		this.config.save(this.config.wallDensity, 0.0);
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		this.config.save(this.config.destructiblesMaximumDensity, 0.0);
		this.config.save(this.config.spawnImmunity, 0.0);
		this.match = new Match(this.config, MapSize.SMALL, 3);
		this.match.addPlayer(1);
		this.match.addPlayer(2);
		this.place(1, 400, 600);
		this.place(2, 1400, 600);
	}

	private Player get(int id) {
		return this.match.getPlayer(id);
	}

	private void place(int id, double x, double y) {
		PlayerState old = this.get(id).getState();
		this.get(id).setState(new PlayerState(x, y, 0, 0, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0, old.effects, old.throwables, old.flashTicks));
	}

	private void give(ThrowableType... types) {
		for(ThrowableType type: types) {
			this.match.getGroundItems().addThrowable(type, this.get(1).getX(), this.get(1).getY(), null);
			this.match.tick();
		}
	}

	private void play(boolean isFiring, boolean isSwitching, boolean isDropping, int slot, double aimDistance) {
		this.match.tickPlayer(1, ++this.inputNumber, new PlayerInput(0, 0, 0, false, isFiring, false, isSwitching, isDropping, 0, slot, aimDistance));
		this.match.tick();
	}

	private void wait(int nbTicks) {
		for(int i = 0; i < nbTicks; i++) {
			this.play(false, false, false, 0, 0);
		}
	}

	private void select(int slot) {
		this.play(false, false, false, slot, 0);
		this.wait(35);
	}

	private void throwAt(double distance) {
		this.play(true, false, false, 0, distance);
	}

	private int getNbItems() {
		return this.match.getGroundItems().getAll().size();
	}

	private String describe() {
		ThrowableSlotsState slots = this.get(1).getThrowables();
		return slots.getType(0) + " " + slots.getCount(0) + ", " + slots.getType(1) + " " + slots.getCount(1) + ", " + slots.getSelectedType();
	}

// ======================================================================================================================================================

	@Test
	public void twoKindsAndFiveInTotal() {
		this.give(ThrowableType.GRENADE, ThrowableType.MINE, ThrowableType.FLASHBANG);
		assertEquals("GRENADE 1, MINE 1, null", this.describe());
		// No slot for a third kind: it stays there
		assertEquals(1, this.getNbItems());
		this.give(ThrowableType.GRENADE, ThrowableType.GRENADE, ThrowableType.MINE, ThrowableType.MINE);
		assertEquals("GRENADE 3, MINE 2, null", this.describe());
		assertEquals(2, this.getNbItems());
	}

	@Test
	public void onlyOneThingIsSelected() {
		this.give(ThrowableType.GRENADE, ThrowableType.MINE);
		this.select(1);
		assertEquals(ThrowableType.GRENADE, this.get(1).getSelectedThrowable());
		this.select(2);
		assertEquals(ThrowableType.MINE, this.get(1).getSelectedThrowable());
		// The same key, or the mouse wheel, goes back to the gun
		this.select(2);
		assertEquals(null, this.get(1).getSelectedThrowable());
		this.select(1);
		this.play(false, true, false, 0, 0);
		assertEquals(null, this.get(1).getSelectedThrowable());
		// During the cooldown
		this.play(false, false, false, 1, 0);
		assertEquals(null, this.get(1).getSelectedThrowable());
	}

	@Test
	public void emptySlotCannotBeSelected() {
		this.select(1);
		this.select(2);
		assertEquals(null, this.get(1).getSelectedThrowable());
		this.throwAt(100);
		assertEquals(11, this.get(1).getGunState().magazine);
	}

	@Test
	public void oneThrowForEachClick() {
		this.config.save(this.config.pistol.holdToFire, true);
		this.give(ThrowableType.GRENADE, ThrowableType.GRENADE);
		this.select(1);
		for(int i = 0; i < 60; i++) {
			this.throwAt(700);
		}
		assertEquals("GRENADE 1, null 0, GRENADE", this.describe());
		this.wait(1);
		for(int i = 0; i < 60; i++) {
			this.throwAt(700);
		}
		// Back to the gun, which waits for the next click
		assertEquals("null 0, null 0, null", this.describe());
		assertEquals(12, this.get(1).getGunState().magazine);
		this.wait(1);
		this.throwAt(0);
		assertEquals(11, this.get(1).getGunState().magazine);
	}

	@Test
	public void droppedOneIsNotTakenAgainAtOnce() {
		this.give(ThrowableType.GRENADE, ThrowableType.GRENADE);
		this.select(1);
		this.play(false, false, true, 0, 0);
		this.wait(50);
		assertEquals("GRENADE 1, null 0, GRENADE", this.describe());
		assertEquals(1, this.getNbItems());
		// The gun is not dropped
		assertEquals(12, this.get(1).getGunState().magazine);
		this.place(1, 500, 600);
		this.wait(1);
		this.place(1, 400, 600);
		this.wait(1);
		assertEquals("GRENADE 2, null 0, GRENADE", this.describe());
		// Someone else can take it
		this.play(false, false, true, 0, 0);
		this.place(2, 400, 610);
		this.wait(1);
		assertEquals(1, this.get(2).getThrowables().count(ThrowableType.GRENADE));
	}

	@Test
	public void landsAtTheCursorButNotFartherThanItsRange() {
		GridMap map = new GridMap(40, 30, 40);
		assertEquals(300, Projectile.getLandingDistance(this.config, map, ThrowableType.GRENADE, 400, 600, 0, 300), ThrowablesTest.DELTA);
		assertEquals(700, Projectile.getLandingDistance(this.config, map, ThrowableType.GRENADE, 400, 600, 0, 3000), ThrowablesTest.DELTA);
		assertEquals(350, Projectile.getLandingDistance(this.config, map, ThrowableType.MINE, 400, 600, 0, 3000), ThrowablesTest.DELTA);
		// In front of a wall or a destructible
		map.addWall(15, 15);
		assertEquals(200 - 7, Projectile.getLandingDistance(this.config, map, ThrowableType.GRENADE, 400, 600, 0, 3000), ThrowablesTest.DELTA);
		map.setDestructible(12, 15, 10);
		assertEquals(80 - 7, Projectile.getLandingDistance(this.config, map, ThrowableType.GRENADE, 400, 600, 0, 3000), ThrowablesTest.DELTA);
	}

	@Test
	public void grenadeHurtsLessFromFarAway() {
		this.give(ThrowableType.GRENADE);
		this.select(1);
		this.match.addPlayer(3);
		// 0 and 75 pixels from their border: half of the radius
		this.place(2, 800, 600);
		this.place(3, 800, 600 + 75 + 19);
		this.throwAt(400);
		this.wait(100);
		assertEquals(200, this.get(2).getLife().hp);
		this.wait(60);
		assertEquals(220 - 130, this.get(2).getLife().getTotal());
		assertEquals(220 - 91, this.get(3).getLife().getTotal());
		assertEquals(220, this.get(1).getLife().getTotal());
		// Pushed away
		assertEquals(80 * 0.7, this.get(3).getState().pushY, ThrowablesTest.DELTA);
		assertEquals(221, this.match.getScores().get(1).damage);
		Explosion explosion = this.match.pollExplosion();
		assertEquals("1 GRENADE 800.0 600.0", explosion.throwerId + " " + explosion.type + " " + explosion.x + " " + explosion.y);
		assertEquals(null, this.match.pollExplosion());
	}

	@Test
	public void wallsProtectAndDestructiblesAreDamaged() {
		this.give(ThrowableType.GRENADE);
		this.select(1);
		this.match.getMap().addWall(21, 15);
		this.match.getMap().addWall(21, 14);
		this.match.getMap().addWall(21, 16);
		this.match.getMap().setDestructible(18, 15, 75);
		this.match.getMap().setDestructible(22, 15, 75);
		// Behind the wall, then behind a destructible
		this.place(2, 910, 660);
		this.match.addPlayer(3);
		this.place(3, 700, 600);
		this.place(1, 800, 600);
		this.throwAt(0);
		this.place(1, 400, 600);
		this.wait(155);
		assertEquals(220, this.get(2).getLife().getTotal());
		assertTrue(this.get(3).getLife().getTotal() < 220);
		assertEquals(0, this.match.getMap().getDestructibleHp(18, 15));
		assertEquals(75, this.match.getMap().getDestructibleHp(22, 15));
	}

	@Test
	public void throwerCanHurtItself() {
		this.config.save(this.config.playerHp, 50);
		this.match.addPlayer(3);
		PlayerState old = this.get(3).getState();
		this.get(1).setState(new PlayerState(400, 600, 0, 0, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0));
		this.place(3, 1400, 300);
		this.give(ThrowableType.GRENADE);
		this.select(1);
		this.throwAt(0);
		this.wait(155);
		assertTrue(this.get(1).getLife().isDead());
		assertEquals("0 1 0", this.match.getScores().get(1).kills + " " + this.match.getScores().get(1).deaths + " " + this.match.getScores().get(1).damage);
		MatchEvent event = this.match.pollEvent();
		assertEquals("KILLED 1 1", event.type + " " + event.playerId + " " + event.killerId);
	}

	@Test
	public void selfDamageCanBeOff() {
		this.config.save(this.config.selfDamage, false);
		this.give(ThrowableType.GRENADE);
		this.select(1);
		this.throwAt(0);
		this.wait(155);
		assertEquals(220, this.get(1).getLife().getTotal());
		assertEquals(400, this.get(1).getX(), 0);
	}

	@Test
	public void nothingIsThrownDuringTheInvulnerability() {
		this.give(ThrowableType.GRENADE);
		this.select(1);
		this.match.getGroundItems().addEffect(EffectType.INVULNERABILITY, 400, 600);
		this.wait(1);
		this.throwAt(300);
		assertEquals("GRENADE 1, null 0, GRENADE", this.describe());
		assertTrue(this.match.getProjectiles().getAll().isEmpty());
		this.wait(400);
		this.throwAt(300);
		assertEquals(1, this.match.getProjectiles().getAll().size());
	}

	private int flash(double x, double y, double angle) {
		this.createMatch();
		this.inputNumber = 0;
		this.give(ThrowableType.FLASHBANG);
		this.select(1);
		this.place(2, x, y);
		this.match.tickPlayer(2, 1, new PlayerInput(0, 0, angle, false));
		this.throwAt(300);
		this.wait(119);
		return this.get(2).getFlashTicks();
	}

	@Test
	public void flashbangBlindsThoseWhoLookAtIt() {
		// It explodes at 700, 600
		int near = this.flash(800, 600, Math.PI);
		assertTrue("" + near, near > 250 && near <= 350);
		assertEquals(1, this.get(2).getFlashOpacity(), 0);
		assertEquals(220, this.get(2).getLife().getTotal());
		assertEquals(0, this.get(2).getLife().hitNumber);
		int far = this.flash(1000, 600, Math.PI);
		assertTrue(near + " " + far, far > 100 && far < near);
		assertEquals(0, this.flash(1200, 600, Math.PI));
		// Turned away
		assertEquals(0, this.flash(800, 600, 0));
		// The thrower looked at it too
		assertTrue(this.get(1).getFlashTicks() > 0);
	}

	@Test
	public void flashedPlayerIsToldNothing() {
		this.place(2, 800, 600);
		assertTrue(this.match.createSnapshot(1, 0, null).getOthers().containsKey(2));
		this.get(1).startFlash(1);
		assertFalse(this.match.createSnapshot(1, 0, null).getOthers().containsKey(2));
		// A bit before the end of the white screen
		this.wait(75);
		assertEquals(1, this.get(1).getFlashOpacity(), 0);
		assertTrue(this.match.createSnapshot(1, 0, null).getOthers().containsKey(2));
		this.wait(125);
		assertEquals(0, this.get(1).getFlashOpacity(), 0);
	}

	@Test
	public void ricochetBouncesLikeOnAMirror() {
		GridMap map = new GridMap(40, 30, 40);
		// To the wall on the right, 45 degrees down
		List<Point2D> points = Projectile.getAimPoints(this.config, map, 1360, 600, Math.PI / 4);
		assertEquals(3, points.size());
		assertEquals(1560 - 7, points.get(1).getX(), 4);
		assertEquals(600 + 193, points.get(1).getY(), 4);
		// Down and to the left
		assertEquals(points.get(1).getX() - 200 * Math.sqrt(0.5), points.get(2).getX(), 4);
		assertEquals(points.get(1).getY() + 200 * Math.sqrt(0.5), points.get(2).getY(), 4);
	}

	@Test
	public void ricochetExplodesAfterItsLastBounce() {
		this.config.save(this.config.ricochetBounces, 1);
		this.give(ThrowableType.RICOCHET);
		this.select(1);
		this.place(1, 200, 600);
		this.place(2, 1400, 200);
		this.throwAt(0);
		// To the right wall and back to the left one: 1353 + 1506 pixels
		this.place(1, 200, 200);
		this.wait(395);
		assertEquals(1, this.match.getProjectiles().getAll().size());
		this.config.save(this.config.ricochet.duration, 60.0);
		this.wait(20);
		Explosion explosion = this.match.pollExplosion();
		assertEquals(40 + 7, explosion.x, 8);
		assertEquals(600, explosion.y, ThrowablesTest.DELTA);
	}

	@Test
	public void ricochetNeverLeavesTheMap() {
		for(int seed = 0; seed < 30; seed++) {
			MatchConfig fullConfig = new MatchConfig();
			fullConfig.save(fullConfig.ricochetBounces, 100);
			GridMap map = MapGenerator.generate(fullConfig, MapSize.SMALL, seed);
			new Destructibles(fullConfig, map, new java.util.Random(seed));
			Point2D start = new SpawnFinder(map, new java.util.Random(seed)).find(List.of(), null, 0);
			Projectile projectile = new Projectile(fullConfig, map, 1, 1, ThrowableType.RICOCHET, start.getX(), start.getY(), seed * 0.7 + 0.1, 0);
			for(int i = 0; i < 2000; i++) {
				projectile.tick(Match.TICK_SECOND);
				assertFalse(seed + " " + i, map.isBlocked((int) (projectile.getX() / 40), (int) (projectile.getY() / 40)));
			}
		}
	}

	@Test
	public void ricochetExplodesNearAPlayerButNotNearTheThrower() {
		this.give(ThrowableType.RICOCHET);
		this.select(1);
		this.place(2, 900, 600);
		this.throwAt(0);
		this.wait(25);
		assertEquals(1, this.match.getProjectiles().getAll().size());
		this.wait(60);
		Explosion explosion = this.match.pollExplosion();
		assertEquals(900 - 19 - 20, explosion.x, 8);
		assertTrue(this.get(2).getLife().getTotal() < 220);
		assertEquals(220, this.get(1).getLife().getTotal());
	}

	@Test
	public void mineWaitsForAPlayer() {
		this.give(ThrowableType.MINE);
		this.select(1);
		this.throwAt(100);
		// Also for its thrower, but not before it is armed
		this.place(1, 500, 600);
		this.wait(145);
		this.place(1, 400, 600);
		this.wait(1000);
		assertEquals(1, this.match.getProjectiles().getAll().size());
		this.place(2, 500, 600 + 19 + 46);
		this.wait(5);
		assertEquals(null, this.match.pollExplosion());
		this.place(2, 500, 600 + 19 + 44);
		this.wait(1);
		assertEquals(ThrowableType.MINE, this.match.pollExplosion().type);
		assertTrue(this.get(2).getLife().getTotal() < 220);
	}

	@Test
	public void oldMineDisappears() {
		this.config.save(this.config.mine.duration, 5.0);
		this.give(ThrowableType.MINE);
		this.select(1);
		this.throwAt(200);
		this.wait(498);
		assertEquals(1, this.match.getProjectiles().getAll().size());
		assertTrue(this.match.getProjectiles().isOn(15, 15, 40));
		assertFalse(this.match.getProjectiles().isOn(20, 15, 40));
		this.wait(2);
		assertTrue(this.match.getProjectiles().getAll().isEmpty());
		assertEquals(null, this.match.pollExplosion());
	}

	@Test
	public void onlyThoseWhoSeeItAreTold() {
		// It would be in the small circle
		this.config.save(this.config.circleRadius, 0.0);
		this.give(ThrowableType.MINE);
		this.select(1);
		this.throwAt(300);
		this.wait(100);
		// The player 2 looks to the right
		assertTrue(this.match.createSnapshot(2, 0, null).getProjectiles().isEmpty());
		assertEquals(1, this.match.createSnapshot(1, 0, null).getProjectiles().size());
		this.match.tickPlayer(2, 1, new PlayerInput(0, 0, Math.PI, false));
		assertEquals(1, this.match.createSnapshot(2, 0, null).getProjectiles().size());
		assertTrue(this.match.isTold(2, new Explosion(1, 1, ThrowableType.MINE, 1, 700, 600)));
		assertFalse(this.match.isTold(2, new Explosion(1, 1, ThrowableType.MINE, 1, 1560, 600)));
		assertTrue(this.match.isTold(1, new Explosion(1, 1, ThrowableType.MINE, 1, 60, 600)));
	}

	@Test
	public void deadPlayerLosesThem() {
		this.config.save(this.config.respawnDelay, 1.0);
		this.give(ThrowableType.GRENADE, ThrowableType.MINE);
		this.match.hit(1, 2, 1, 1000, 0, 0, null);
		// Only the gun and its ammo
		assertEquals(2, this.getNbItems());
		this.wait(110);
		assertEquals("null 0, null 0, null", this.describe());
	}

	@Test
	public void deadPlayerCanDropThem() {
		this.config.save(this.config.deathDropThrowables, true);
		this.give(ThrowableType.GRENADE, ThrowableType.MINE, ThrowableType.MINE);
		this.match.hit(1, 2, 1, 1000, 0, 0, null);
		assertEquals(5, this.getNbItems());
	}

	// Its mine and its grenade stay, and hurt the others without giving anything to someone who is not there
	@Test
	public void throwerCanLeaveBeforeTheExplosion() {
		this.give(ThrowableType.GRENADE, ThrowableType.MINE);
		this.select(2);
		this.throwAt(200);
		this.wait(200);
		this.select(1);
		this.throwAt(500);
		this.match.removePlayer(1);
		this.place(2, 900, 640);
		for(int i = 0; i < 300; i++) {
			this.match.tick();
		}
		int hp = this.get(2).getLife().getTotal();
		assertTrue("" + hp, hp < 250);
		this.place(2, 600, 610);
		for(int i = 0; i < 300; i++) {
			this.match.tick();
		}
		assertTrue("" + this.get(2).getLife().getTotal(), this.get(2).getLife().getTotal() < hp);
		assertEquals(1, this.match.getScores().size());
		assertEquals(0, this.match.getProjectiles().getAll().size());
	}
}
