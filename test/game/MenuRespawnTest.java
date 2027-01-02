package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import org.junit.Before;
import org.junit.Test;

import config.EffectType;
import config.MatchConfig;

public class MenuRespawnTest {
	private final MatchConfig config = new MatchConfig();
	private Match match;
	private int inputNumber = 0;

	@Before
	public void createMatch() {
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		this.config.save(this.config.destructiblesMaximumDensity, 0.0);
		this.config.save(this.config.spawnImmunity, 0.0);
		this.match = new Match(this.config, MapSize.SMALL, 3);
		this.match.addPlayer(1);
		this.match.addPlayer(2);
	}

	private void giveUp(int id) {
		this.match.tickPlayer(id, ++this.inputNumber, PlayerInput.respawn(0));
	}

	private void wait(int nbTicks) {
		for(int i = 0; i < nbTicks; i++) {
			this.match.tick();
		}
	}

	// Kills, deaths and damage
	private void check(int id, String expected) {
		Score score = this.match.getScores().get(id);
		assertEquals(expected, score.kills + " " + score.deaths + " " + score.damage);
	}

	private String pollEvent() {
		MatchEvent event = this.match.pollEvent();
		return event == null ? "none" : event.type + " " + event.playerId + " " + event.killerId;
	}

// ======================================================================================================================================================

	@Test
	public void itIsNotADeathWithoutAHit() {
		this.giveUp(1);
		Player player = this.match.getPlayer(1);
		assertTrue(player.getLife().isDead());
		// The gun and its ammo
		assertEquals(2, this.match.getGroundItems().getAll().size());
		assertEquals("none", this.pollEvent());
		// Not twice
		this.giveUp(1);
		assertEquals(2, this.match.getGroundItems().getAll().size());
		this.wait(499);
		assertTrue(player.getLife().isDead());
		this.wait(1);
		assertFalse(player.getLife().isDead());
		assertEquals(200, player.getLife().hp);
		assertEquals("RESPAWNED 1 0", this.pollEvent());
		this.check(1, "0 0 0");
		this.check(2, "0 0 0");
	}

	@Test
	public void recentHitGivesTheKill() {
		this.match.hit(1, 2, 1, 30, 0, 0, null);
		this.wait(499);
		this.giveUp(1);
		this.check(1, "0 1 0");
		this.check(2, "1 0 30");
		assertEquals("KILLED 1 2", this.pollEvent());
		assertEquals(2, this.match.getGroundItems().getAll().size());
	}

	@Test
	public void oldHitDoesNotCount() {
		this.match.hit(1, 2, 1, 30, 0, 0, null);
		this.wait(500);
		this.giveUp(1);
		this.check(1, "0 0 0");
		this.check(2, "0 0 30");
		assertEquals("none", this.pollEvent());
	}

	@Test
	public void lastAttackerGetsTheKill() {
		this.match.addPlayer(3);
		this.match.hit(1, 2, 1, 30, 0, 0, null);
		this.match.hit(1, 3, 1, 10, 0, 0, null);
		// Hurting itself changes nothing
		this.match.hit(1, 1, 1, 10, 0, 0, null);
		this.giveUp(1);
		this.check(2, "0 0 30");
		this.check(3, "1 0 10");
		assertEquals("KILLED 1 3", this.pollEvent());
	}

	@Test
	public void hitOfTheLastLifeDoesNotCount() {
		this.config.save(this.config.respawnDelay, 1.0);
		this.match.hit(1, 2, 1, 1000, 0, 0, null);
		this.wait(101);
		assertFalse(this.match.getPlayer(1).getLife().isDead());
		this.giveUp(1);
		this.check(1, "0 1 0");
		this.check(2, "1 0 220");
	}

	@Test
	public void poisonIsAHit() {
		this.match.getPlayer(1).start(EffectType.POISON, 2);
		this.wait(100);
		this.giveUp(1);
		assertEquals("KILLED 1 2", this.pollEvent());
		assertFalse(this.match.getPlayer(1).getEffects().isActive(EffectType.POISON));
	}

	@Test
	public void attackerWhoLeftStillMakesItADeath() {
		this.match.hit(1, 2, 1, 30, 0, 0, null);
		this.match.removePlayer(2);
		this.giveUp(1);
		this.check(1, "0 1 0");
		assertEquals("KILLED 1 2", this.pollEvent());
	}

	@Test
	public void windowOfZeroNeverCounts() {
		this.config.save(this.config.deathRecentHitWindow, 0.0);
		this.match.hit(1, 2, 1, 30, 0, 0, null);
		this.giveUp(1);
		this.check(1, "0 0 0");
	}
}
