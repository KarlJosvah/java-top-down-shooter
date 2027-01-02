package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import org.junit.Before;
import org.junit.Test;

import config.MatchConfig;

public class PickupsTest {
	private final MatchConfig config = new MatchConfig();
	private Match match;

	@Before
	public void createMatch() {
		this.config.save(this.config.wallDensity, 0.0);
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		this.config.save(this.config.destructiblesMaximumDensity, 0.0);
		// The deaths have their own tests
		this.config.save(this.config.deathDropGuns, false);
		this.config.save(this.config.deathAmmoPercentage, 0.0);
		this.config.save(this.config.spawnImmunity, 0.0);
		this.match = new Match(this.config, MapSize.SMALL, 3);
		this.match.addPlayer(1);
		this.match.addPlayer(2);
		this.place(1, 600);
		this.place(2, 900);
	}

	private void place(int id, double x) {
		PlayerState old = this.match.getPlayer(id).getState();
		this.match.getPlayer(id).setState(new PlayerState(x, 600, 0, 0, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0));
	}

	private void add(PickupType type, double x) {
		this.match.getGroundItems().addPickup(type, x, 600);
	}

	private int countItems() {
		return this.match.getGroundItems().getAll().size();
	}

	private void check(int id, int hp, int shield) {
		assertEquals(hp, this.match.getPlayer(id).getLife().hp);
		assertEquals(shield, this.match.getPlayer(id).getLife().shield);
	}

	private void tick(int nbTicks) {
		for(int i = 0; i < nbTicks; i++) {
			this.match.tick();
		}
	}

// ======================================================================================================================================================

	@Test
	public void healGivesHpUpToTheMaximum() {
		this.match.hit(1, 2, 1, 80, 0, 0, null);
		this.check(1, 140, 0);
		this.add(PickupType.HEAL, 640);
		this.tick(1);
		this.check(1, 180, 0);
		assertEquals(0, this.countItems());
		this.add(PickupType.HEAL, 640);
		this.tick(1);
		this.check(1, 200, 0);
		// Nothing to heal: it stays for the others
		this.add(PickupType.HEAL, 640);
		this.tick(1);
		assertEquals(1, this.countItems());
	}

	@Test
	public void shieldIsFilled() {
		this.add(PickupType.SHIELD, 600);
		this.tick(1);
		this.check(1, 200, 50);
		this.add(PickupType.SHIELD, 600);
		this.tick(1);
		assertEquals(1, this.countItems());
	}

	@Test
	public void unbreakableShieldTakesEverythingThenTheOldOneIsBack() {
		this.match.hit(1, 2, 1, 8, 0, 0, null);
		this.add(PickupType.UNBREAKABLE_SHIELD, 600);
		this.tick(1);
		assertTrue(this.match.getPlayer(1).getLife().isUnbreakable());
		int hitNumber = this.match.getPlayer(1).getLife().hitNumber;
		this.match.hit(1, 2, 1, 100000, 30, 0, null);
		this.check(1, 200, 12);
		// The hit is still felt, but it does not count as damage
		assertEquals(hitNumber + 1, this.match.getPlayer(1).getLife().hitNumber);
		assertTrue(this.match.getPlayer(1).getState().pushX > 0);
		assertEquals(8, this.match.getScores().get(2).damage);
		assertEquals(0, this.match.getScores().get(2).kills);

		// 5 seconds, the first tick included
		this.tick(498);
		assertTrue(this.match.getPlayer(1).getLife().isUnbreakable());
		this.tick(1);
		assertFalse(this.match.getPlayer(1).getLife().isUnbreakable());
		this.match.hit(1, 2, 1, 20, 0, 0, null);
		this.check(1, 192, 0);
	}

	@Test
	public void anotherUnbreakableShieldStartsTheTimeAgain() {
		this.add(PickupType.UNBREAKABLE_SHIELD, 600);
		this.tick(301);
		this.add(PickupType.UNBREAKABLE_SHIELD, 600);
		this.tick(1);
		assertEquals(5, this.match.getPlayer(1).getLife().unbreakableLeft, 0.011);
		assertEquals(0, this.countItems());
	}

	@Test
	public void shieldCanBeFilledUnderTheUnbreakableOne() {
		this.add(PickupType.UNBREAKABLE_SHIELD, 600);
		this.add(PickupType.SHIELD, 600);
		this.tick(1);
		this.check(1, 200, 50);
		assertTrue(this.match.getPlayer(1).getLife().isUnbreakable());
	}

	@Test
	public void closestPlayerWhoNeedsItGetsIt() {
		this.place(2, 660);
		this.match.hit(2, 1, 1, 100, 0, 0, null);
		// The player 1 is closer, but has all its HP
		this.add(PickupType.HEAL, 625);
		this.tick(1);
		this.check(1, 200, 20);
		this.check(2, 160, 0);
		this.match.hit(1, 2, 1, 100, 0, 0, null);
		this.add(PickupType.HEAL, 625);
		this.tick(1);
		this.check(1, 160, 0);
		this.check(2, 160, 0);
	}

	@Test
	public void deadOrFarPlayersGetNothing() {
		this.match.hit(1, 2, 1, 100000, 0, 0, null);
		for(PickupType type: PickupType.values()) {
			this.add(type, 600);
			this.add(type, 859);
		}
		this.tick(1);
		assertEquals(6, this.countItems());
		assertTrue(this.match.getPlayer(1).getLife().isDead());
	}

	@Test
	public void othersKnowWhoIsUnbreakable() {
		this.add(PickupType.UNBREAKABLE_SHIELD, 900);
		assertFalse(this.match.createSnapshot(1, 0, null).getOthers().get(2).isUnbreakable);
		this.tick(1);
		assertTrue(this.match.createSnapshot(1, 0, null).getOthers().get(2).isUnbreakable);
	}

	@Test
	public void respawnRemovesTheUnbreakableShield() {
		this.add(PickupType.UNBREAKABLE_SHIELD, 600);
		this.tick(1);
		this.match.getPlayer(1).respawn(600, 600);
		assertFalse(this.match.getPlayer(1).getLife().isUnbreakable());
	}
}
