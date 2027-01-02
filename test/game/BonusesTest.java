package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import org.junit.Before;
import org.junit.Test;

import config.EffectType;
import config.MatchConfig;

public class BonusesTest {
	private static final double DELTA = 1E-6;

	private final MatchConfig config = new MatchConfig();
	private Match match;
	private int inputNumber = 0;

	@Before
	public void createMatch() {
		this.config.save(this.config.wallDensity, 0.0);
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		this.config.save(this.config.destructiblesMaximumDensity, 0.0);
		this.config.save(this.config.deathDropGuns, false);
		this.config.save(this.config.deathAmmoPercentage, 0.0);
		this.config.save(this.config.spawnImmunity, 0.0);
		this.config.save(this.config.startingShield, 0);
		this.config.save(this.config.respawnDelay, 1.0);
		this.config.save(this.config.pistol.spread, 0.0);
		this.match = new Match(this.config, MapSize.SMALL, 3);
		this.match.addPlayer(1);
		this.match.addPlayer(2);
		this.place(1, 600);
		this.place(2, 900);
	}

	private Player get(int id) {
		return this.match.getPlayer(id);
	}

	private void place(int id, double x) {
		PlayerState old = this.get(id).getState();
		this.get(id).setState(new PlayerState(x, 600, 0, 0, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0, old.effects));
	}

	// The first player walks on it
	private void give(EffectType type) {
		this.match.getGroundItems().addEffect(type, this.get(1).getX(), this.get(1).getY());
		this.match.tick();
		assertTrue(this.match.getGroundItems().getAll().isEmpty());
		assertTrue(this.get(1).getEffects().isActive(type));
	}

	private void tick(int nbTicks) {
		for(int i = 0; i < nbTicks; i++) {
			this.match.tick();
		}
	}

	private void play(int directionX, boolean isFiring) {
		this.match.tickPlayer(1, ++this.inputNumber, new PlayerInput(directionX, 0, 0, false, isFiring, false, false, false, 0));
		this.match.tick();
	}

	private int getHp(int id) {
		return this.get(id).getLife().hp;
	}

	// Ticks until the second player is hit by one bullet of the first one
	private int shoot() {
		int oldHp = this.getHp(2);
		int nbTicks = 0;
		while(this.getHp(2) == oldHp && nbTicks < 100) {
			this.play(0, nbTicks == 0);
			nbTicks++;
		}
		return nbTicks;
	}

// ======================================================================================================================================================

	@Test
	public void bonusEndsAfterItsDuration() {
		for(EffectType type: EffectType.values()) {
			this.give(type);
			// It was given at the end of the items, and one tick has already passed
			int nbTicks = (int) Math.round(this.config.getEffect(type).duration.get() * Match.TICK_SPEED);
			this.tick(nbTicks - 2);
			assertTrue(this.get(1).getEffects().isActive(type));
			this.tick(1);
			assertFalse(this.get(1).getEffects().isActive(type));
		}
	}

	@Test
	public void sameBonusStartsTheTimeAgain() {
		this.give(EffectType.SPEED);
		this.tick(500);
		assertEquals(4.99, this.get(1).getEffects().getSecondsLeft(EffectType.SPEED), BonusesTest.DELTA);
		this.give(EffectType.SPEED);
		assertEquals(9.99, this.get(1).getEffects().getSecondsLeft(EffectType.SPEED), BonusesTest.DELTA);
		// Not stronger
		this.play(1, false);
		assertEquals(603.9, this.get(1).getX(), BonusesTest.DELTA);
	}

	@Test
	public void speedOnlyChangesTheWalk() {
		this.play(1, false);
		assertEquals(603, this.get(1).getX(), BonusesTest.DELTA);
		this.give(EffectType.SPEED);
		this.play(1, false);
		assertEquals(606.9, this.get(1).getX(), BonusesTest.DELTA);
		this.match.tickPlayer(1, ++this.inputNumber, new PlayerInput(1, 0, 0, true));
		assertEquals(606.9 + 160 / 15.0, this.get(1).getX(), BonusesTest.DELTA);
	}

	@Test
	public void healthBoostGivesHpAndTakesThemBack() {
		this.give(EffectType.HEALTH_BOOST);
		assertEquals(250, this.getHp(1));
		assertEquals(250, this.get(1).getMaximumHp());
		this.match.hit(1, 2, 1, 30, 0, 0, null);
		// Another one only starts the time again
		this.give(EffectType.HEALTH_BOOST);
		assertEquals(220, this.getHp(1));
		this.match.getGroundItems().addPickup(PickupType.HEAL, 600, 600);
		this.tick(1);
		assertEquals(250, this.getHp(1));
		this.tick(1500);
		assertEquals(200, this.getHp(1));
		assertEquals(200, this.get(1).getMaximumHp());

		// Below the normal maximum, nothing is lost
		this.give(EffectType.HEALTH_BOOST);
		this.match.hit(1, 2, 1, 100, 0, 0, null);
		this.tick(1500);
		assertEquals(150, this.getHp(1));
	}

	@Test
	public void regenerationGivesHpLittleByLittle() {
		this.match.hit(1, 2, 1, 100, 0, 0, null);
		this.give(EffectType.REGENERATION);
		this.tick(200);
		assertEquals(110, this.getHp(1));
		this.tick(2000);
		assertEquals(150, this.getHp(1), 1);
		int hp = this.getHp(1);
		this.tick(500);
		assertEquals(hp, this.getHp(1));
		// Not above the maximum
		this.give(EffectType.REGENERATION);
		this.match.hit(1, 2, 1, 1, 0, 0, null);
		this.tick(600);
		this.give(EffectType.REGENERATION);
		this.tick(1000);
		assertEquals(200, this.getHp(1));
	}

	@Test
	public void powerUpDoesMoreDamage() {
		this.shoot();
		assertEquals(175, this.getHp(2));
		this.tick(100);
		this.place(2, 900);
		this.give(EffectType.POWER_UP);
		this.shoot();
		// 25 and 30 %, rounded
		assertEquals(175 - 33, this.getHp(2));
	}

	@Test
	public void powerUpCountsWhenTheBulletLeaves() {
		this.give(EffectType.POWER_UP);
		this.tick(995);
		this.shoot();
		assertFalse(this.get(1).getEffects().isActive(EffectType.POWER_UP));
		assertEquals(200 - 33, this.getHp(2));
	}

	@Test
	public void bulletSpeedMakesTheBulletsFaster() {
		int normal = this.shoot();
		this.tick(100);
		this.place(2, 900);
		this.give(EffectType.BULLET_SPEED);
		int fast = this.shoot();
		// 277 pixels at 1200, then 1800 pixels per second
		assertEquals(24, normal, 1);
		assertEquals(16, fast, 1);
		assertEquals(150, this.getHp(2));
	}

	@Test
	public void fullViewSeesBehind() {
		this.place(2, 300);
		assertEquals(0, this.match.createSnapshot(1, 0, null).getOthers().size());
		this.give(EffectType.FULL_VIEW);
		assertEquals(360, this.get(1).getFovAngle(), 0);
		assertEquals(1, this.match.createSnapshot(1, 0, null).getOthers().size());
		this.tick(1000);
		assertEquals(0, this.match.createSnapshot(1, 0, null).getOthers().size());
	}

	@Test
	public void invulnerablePlayerIsNotHurtAndCannotShoot() {
		this.give(EffectType.INVULNERABILITY);
		this.match.hit(1, 2, 1, 100, 50, 0, null);
		assertEquals(200, this.getHp(1));
		assertEquals(0, this.get(1).getState().pushX, 0);
		for(int i = 0; i < 50; i++) {
			this.play(0, true);
		}
		assertEquals(12, this.get(1).getGunState().magazine);
		assertEquals(200, this.getHp(2));
		// The held button does not shoot at the end
		for(int i = 0; i < 400; i++) {
			this.play(0, true);
		}
		assertEquals(12, this.get(1).getGunState().magazine);
		this.play(0, false);
		this.play(0, true);
		assertEquals(11, this.get(1).getGunState().magazine);
		this.match.hit(1, 2, 1, 100, 0, 0, null);
		assertEquals(100, this.getHp(1));
	}

	@Test
	public void deathStopsTheBonusesUnlessAsked() {
		this.config.save(this.config.fullView.isClearedOnDeath, false);
		this.give(EffectType.SPEED);
		this.give(EffectType.HEALTH_BOOST);
		this.give(EffectType.FULL_VIEW);
		this.match.hit(1, 2, 1, 1000, 0, 0, null);
		// A dead player finds nothing
		this.match.getGroundItems().addEffect(EffectType.POWER_UP, 600, 600);
		this.tick(1);
		assertEquals(1, this.match.getGroundItems().getAll().size());
		this.tick(150);
		assertFalse(this.get(1).getLife().isDead());
		assertEquals(200, this.getHp(1));
		assertFalse(this.get(1).getEffects().isActive(EffectType.SPEED));
		assertFalse(this.get(1).getEffects().isActive(EffectType.HEALTH_BOOST));
		assertTrue(this.get(1).getEffects().isActive(EffectType.FULL_VIEW));
	}

	@Test
	public void othersSeeTheMostRecentOne() {
		// Everyone sees everything
		this.config.save(this.config.hideOutsideFov, false);
		this.checkShown(null, false);
		this.give(EffectType.SPEED);
		this.checkShown(EffectType.SPEED, false);
		this.give(EffectType.POWER_UP);
		this.checkShown(EffectType.POWER_UP, false);
		// Not shown by default
		this.give(EffectType.FULL_VIEW);
		this.checkShown(EffectType.POWER_UP, false);
		this.give(EffectType.INVULNERABILITY);
		this.checkShown(EffectType.INVULNERABILITY, true);
		// The blue outline of the shield
		this.match.getGroundItems().addPickup(PickupType.UNBREAKABLE_SHIELD, 600, 600);
		this.tick(1);
		this.checkShown(null, true);
		this.give(EffectType.SPEED);
		this.checkShown(EffectType.SPEED, true);
		this.config.save(this.config.invulnerability.isShown, false);
		this.config.save(this.config.speed.isShown, false);
		this.checkShown(null, false);
	}

	private void checkShown(EffectType expected, boolean isTranslucent) {
		Snapshot.Position position = this.match.createSnapshot(2, 0, null).getOthers().get(1);
		assertEquals(expected, position.shownEffect);
		assertEquals(isTranslucent, position.isImmune);
	}
}
