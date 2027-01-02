package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import org.junit.Before;
import org.junit.Test;

import config.EffectType;
import config.MatchConfig;

public class MalusesTest {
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
		this.config.save(this.config.respawnDelay, 1.0);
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

	private void give(int id, EffectType type) {
		this.match.getGroundItems().addEffect(type, this.get(id).getX(), this.get(id).getY());
		this.match.tick();
		assertTrue(this.get(id).getEffects().isActive(type));
	}

	private void tick(int nbTicks) {
		for(int i = 0; i < nbTicks; i++) {
			this.match.tick();
		}
	}

	private void play(boolean isDodging, boolean isFiring) {
		this.match.tickPlayer(1, ++this.inputNumber, new PlayerInput(1, 0, 0, isDodging, isFiring, false, false, false, 0));
		this.match.tick();
	}

	private boolean isSent(int viewer, int other) {
		return this.match.createSnapshot(viewer, 0, null).getOthers().containsKey(other);
	}

// ======================================================================================================================================================

	@Test
	public void slowMotionSlowsTheWalk() {
		this.give(1, EffectType.SLOW_MOTION);
		this.play(false, false);
		assertEquals(601.8, this.get(1).getX(), MalusesTest.DELTA);
		// Together with the bonus
		this.give(1, EffectType.SPEED);
		this.play(false, false);
		assertEquals(601.8 + 3 * 1.3 * 0.6, this.get(1).getX(), MalusesTest.DELTA);
	}

	@Test
	public void frozenPlayerCanOnlyShoot() {
		// Also in the middle of a dodge
		this.play(true, false);
		double x = this.get(1).getX();
		assertTrue(x > 603);
		this.give(1, EffectType.FREEZE);
		int charges = this.get(1).getDodgeCharges();
		for(int i = 0; i < 50; i++) {
			this.play(i == 30, i == 0);
		}
		assertEquals(x, this.get(1).getX(), 0);
		assertEquals(charges, this.get(1).getDodgeCharges());
		assertEquals(11, this.get(1).getGunState().magazine);
		// A hit still pushes it
		this.match.hit(1, 2, 1, 1, 30, 0, null);
		this.play(false, false);
		assertTrue(this.get(1).getX() > x);
		this.tick(200);
		x = this.get(1).getX();
		this.play(false, false);
		assertTrue(this.get(1).getX() > x);
	}

	@Test
	public void poisonIgnoresTheShield() {
		this.give(1, EffectType.POISON);
		this.tick(800);
		assertEquals(160, this.get(1).getLife().hp);
		assertEquals(20, this.get(1).getLife().shield);
		// It is not a hit: no arrow
		assertEquals(0, this.get(1).getLife().hitNumber);
	}

	@Test
	public void poisonDoesNothingToAProtectedPlayer() {
		this.give(1, EffectType.INVULNERABILITY);
		this.give(1, EffectType.POISON);
		this.tick(300);
		assertEquals(200, this.get(1).getLife().hp);
		this.match.getGroundItems().addPickup(PickupType.UNBREAKABLE_SHIELD, 600, 600);
		this.tick(490);
		assertEquals(200, this.get(1).getLife().hp);
	}

	@Test
	public void poisonKillsWithoutAKiller() {
		this.match.hit(1, 2, 1, 210, 0, 0, null);
		while(this.match.pollEvent() != null) {
			// Nothing to check yet
		}
		assertEquals(10, this.get(1).getLife().hp);
		this.give(1, EffectType.POISON);
		this.tick(200);
		assertTrue(this.get(1).getLife().isDead());
		assertFalse(this.get(1).getEffects().isActive(EffectType.POISON));
		MatchEvent event = this.match.pollEvent();
		assertEquals("KILLED 1 1", event.type + " " + event.playerId + " " + event.killerId);
		assertEquals(1, this.match.getScores().get(1).deaths);
		assertEquals(0, this.match.getScores().get(1).kills);
		assertEquals(0, this.match.getScores().get(2).kills);
		// Its gun and its ammo
		assertEquals(2, this.match.getGroundItems().getAll().size());
		this.tick(110);
		assertEquals(200, this.get(1).getLife().hp);
	}

	@Test
	public void blindPlayerIsSentLess() {
		assertTrue(this.isSent(1, 2));
		this.give(1, EffectType.BLINDNESS);
		assertEquals(225, this.get(1).getFovDistance(), MalusesTest.DELTA);
		assertEquals(22.5, this.get(1).getCircleRadius(), MalusesTest.DELTA);
		assertFalse(this.isSent(1, 2));
		this.place(2, 750);
		assertTrue(this.isSent(1, 2));
		this.place(2, 900);
		this.tick(600);
		assertTrue(this.isSent(1, 2));
	}

	@Test
	public void highlightedPlayerIsSentToEveryone() {
		// Behind the other one
		this.place(1, 900);
		this.place(2, 300);
		assertFalse(this.isSent(1, 2));
		this.give(2, EffectType.HIGHLIGHT);
		assertTrue(this.isSent(1, 2));
		assertTrue(this.match.createSnapshot(1, 0, null).getOthers().get(2).isHighlighted);
		// Also for a blind one, but not for a dead one
		this.give(1, EffectType.BLINDNESS);
		assertTrue(this.isSent(1, 2));
		this.match.hit(1, 2, 1, 1000, 0, 0, null);
		assertFalse(this.isSent(1, 2));
		this.tick(1100);
		this.place(1, 900);
		this.place(2, 300);
		assertFalse(this.isSent(1, 2));
	}
}
