package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import org.junit.Before;
import org.junit.Test;

import config.GunType;
import config.MatchConfig;
import config.ThrowableType;

public class ScoreTest {
	private final MatchConfig config = new MatchConfig();
	private Match match = null;

	@Before
	public void createMatch() {
		this.config.save(this.config.spawnImmunity, 0.0);
		this.match = new Match(this.config, MapSize.SMALL, 3);
		this.match.addPlayer(1);
		this.match.addPlayer(2);
		this.match.takeScoreChange();
	}

	private void check(int id, int kills, int deaths, int damage) {
		Score score = this.match.getScores().get(id);
		assertEquals(kills + " " + deaths + " " + damage, score.kills + " " + score.deaths + " " + score.damage);
	}

	private void checkEvent(MatchEvent.Type type, int playerId, int killerId) {
		MatchEvent event = this.match.pollEvent();
		assertEquals(type + " " + playerId + " " + killerId, event.type + " " + event.playerId + " " + event.killerId);
	}

// ======================================================================================================================================================

	private String pollKill() {
		MatchEvent event = this.match.pollEvent();
		return event.playerId + " " + event.killerId + " " + (event.weapon == null ? "-" : event.weapon.getArticle() + " " + event.weapon.getTitle());
	}

	@Test
	public void killTellsWhatWasUsed() {
		this.match.addPlayer(3);
		this.match.hit(2, 1, 1, 500, 0, 0, Weapon.get(GunType.SMG));
		assertEquals("2 1 an SMG", this.pollKill());
		// Credited to the last one who hit it, with what it used
		this.match.hit(3, 1, 1, 10, 0, 0, Weapon.get(ThrowableType.GRENADE));
		this.match.tickPlayer(3, 1, PlayerInput.respawn(0));
		assertEquals("3 1 a Grenade", this.pollKill());
		this.config.save(this.config.tellWeapons, false);
		this.match.hit(1, 1, 1, 500, 0, 0, Weapon.get(ThrowableType.MINE));
		assertEquals("1 1 -", this.pollKill());
	}

	@Test
	public void scoresGoBackToZero() {
		this.match.hit(2, 1, 1, 500, 0, 0, null);
		assertTrue(this.match.resetScore(2));
		assertFalse(this.match.resetScore(2));
		assertEquals(0, this.match.getScores().get(2).deaths);
		assertEquals(1, this.match.getScores().get(1).kills);
		assertTrue(this.match.resetScores());
		assertEquals(0, this.match.getScores().get(1).kills);
		assertFalse(this.match.resetScores());
	}

	@Test
	public void onlyRealDamageCounts() {
		this.match.hit(2, 1, 1, 50, 0, 0, null);
		this.check(1, 0, 0, 50);
		this.check(2, 0, 0, 0);
		// 170 were left
		this.match.hit(2, 1, 1, 500, 0, 0, null);
		this.check(1, 1, 0, 220);
		this.check(2, 0, 1, 0);
		// Already dead
		this.match.hit(2, 1, 1, 500, 0, 0, null);
		this.check(1, 1, 0, 220);
		this.check(2, 0, 1, 0);
	}

	@Test
	public void killsAndRespawnsAreTold() {
		assertEquals(null, this.match.pollEvent());
		this.match.hit(2, 1, 1, 500, 0, 0, null);
		this.checkEvent(MatchEvent.Type.KILLED, 2, 1);
		assertEquals(null, this.match.pollEvent());
		for(int i = 0; i < 500; i++) {
			this.match.tick();
		}
		this.checkEvent(MatchEvent.Type.RESPAWNED, 2, 0);
		assertEquals(null, this.match.pollEvent());
	}

	@Test
	public void killingYourselfIsOnlyADeath() {
		this.match.hit(1, 1, 1, 500, 0, 0, null);
		this.check(1, 0, 1, 0);
		this.checkEvent(MatchEvent.Type.KILLED, 1, 1);
	}

	@Test
	public void bulletOfAPlayerWhoLeftStillKills() {
		this.match.removePlayer(1);
		this.match.hit(2, 1, 1, 500, 0, 0, null);
		this.check(2, 0, 1, 0);
		assertFalse(this.match.getScores().containsKey(1));
		this.checkEvent(MatchEvent.Type.KILLED, 2, 1);
	}

	@Test
	public void protectedPlayerGivesNothing() {
		this.config.save(this.config.spawnImmunity, 5.0);
		this.match.addPlayer(3);
		this.match.takeScoreChange();
		this.match.hit(3, 1, 1, 500, 0, 0, null);
		this.check(1, 0, 0, 0);
		this.check(3, 0, 0, 0);
		assertFalse(this.match.takeScoreChange());
	}

	@Test
	public void changesAreToldOnce() {
		assertFalse(this.match.takeScoreChange());
		this.match.hit(2, 1, 1, 10, 0, 0, null);
		assertTrue(this.match.takeScoreChange());
		assertFalse(this.match.takeScoreChange());
		// Also someone who comes or leaves
		this.match.addPlayer(3);
		assertTrue(this.match.takeScoreChange());
		this.match.removePlayer(3);
		assertTrue(this.match.takeScoreChange());
	}
}
