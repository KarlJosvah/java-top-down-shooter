package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

import config.MatchConfig;

public class PushTest {
	private static final PlayerInput STILL = new PlayerInput(0, 0, 0, false);

	private final MatchConfig config = new MatchConfig();
	private final GridMap map = new GridMap(40, 30, 40);

	private Player createPlayer(double x, double y) {
		this.config.save(this.config.spawnImmunity, 0.0);
		return Match.createPlayer(this.config, x, y);
	}

	private void tick(Player player, PlayerInput input, int nbTicks) {
		for(int i = 0; i < nbTicks; i++) {
			player.tick(Match.TICK_SECOND, input, this.map);
		}
	}

// ======================================================================================================================================================

	@Test
	public void pushFollowsTheBullet() {
		for(double angle: new double[] {0, 1, 2.5, -2}) {
			Player player = this.createPlayer(800, 600);
			player.takeHit(10, 30, angle);
			this.tick(player, PushTest.STILL, 100);
			assertEquals(800 + Math.cos(angle) * 30, player.getX(), 1E-6);
			assertEquals(600 + Math.sin(angle) * 30, player.getY(), 1E-6);
			// Towards the shooter
			assertEquals(-1, Math.cos(player.getLife().hitAngle - angle), 1E-9);
			assertEquals(1, player.getLife().hitNumber);
		}
	}

	@Test
	public void pushIsFastThenSlow() {
		Player player = this.createPlayer(800, 600);
		player.takeHit(10, 30, 0);
		double lastMove = Double.POSITIVE_INFINITY;
		for(int i = 0; i < 15; i++) {
			double x = player.getX();
			this.tick(player, PushTest.STILL, 1);
			assertTrue(player.getX() - x < lastMove);
			lastMove = player.getX() - x;
		}
		// The configured duration
		assertEquals(800 + 30 * 0.98, player.getX(), 0.01);
	}

	@Test
	public void pushAddsToTheMovement() {
		Player player = this.createPlayer(800, 600);
		player.takeHit(10, 30, Math.PI);
		player.takeHit(10, 30, Math.PI);
		this.tick(player, new PlayerInput(1, 0, 0, false), 100);
		assertEquals(800 + 300 - 60, player.getX(), 1E-6);
	}

	@Test
	public void pushStopsAtTheWalls() {
		Player player = this.createPlayer(80, 600);
		player.takeHit(10, 1000, Math.PI);
		this.tick(player, PushTest.STILL, 100);
		assertEquals(40 + player.getRadius(), player.getX(), 0.001);
		assertEquals(600, player.getY(), 0.001);
	}

	@Test
	public void protectedPlayerIsNotPushed() {
		Player player = this.createPlayer(800, 600);
		PlayerState old = player.getState();
		player.setState(new PlayerState(800, 600, 0, 0, 0, old.getDodgeCooldowns(), old.guns, new LifeState(200, 20, 0, 1, 0, 0, 0, 0), 0, 0));
		player.takeHit(10, 30, 0);
		this.tick(player, PushTest.STILL, 50);
		assertEquals(800, player.getX(), 0);
		assertEquals(0, player.getLife().hitNumber);
	}

	@Test
	public void respawnForgetsThePush() {
		Player player = this.createPlayer(800, 600);
		player.takeHit(1000, 30, 0);
		assertTrue(player.getLife().isDead());
		player.respawn(400, 400);
		this.tick(player, PushTest.STILL, 50);
		assertEquals(400, player.getX(), 0);
	}

	@Test
	public void closeShotsPushMore() {
		assertEquals(30, Match.getKnockback(this.config.pistol, 0), 0);
		assertEquals(22.5, Match.getKnockback(this.config.pistol, 250), 1E-9);
		assertEquals(15, Match.getKnockback(this.config.pistol, 500), 1E-9);
	}
}
