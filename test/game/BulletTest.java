package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import java.util.Random;

import org.junit.Test;

import config.GunType;
import config.MatchConfig;

public class BulletTest {
	private static final double DELTA = 1E-6;

	private final MatchConfig config = new MatchConfig();
	private final GridMap map = new GridMap(40, 30, 40);

	private Bullet shoot(double x, double y, double angle) {
		return new Bullet(new Shot(1, 1, 0, GunType.PISTOL, x, y, angle, 0), 0, this.config, this.map);
	}

	private static double fly(Bullet bullet) {
		for(int i = 0; i < 100000 && !bullet.isStopped(); i++) {
			bullet.tick(Match.TICK_SECOND);
		}
		return bullet.getDistance(1);
	}

// ======================================================================================================================================================

	@Test
	public void bulletStopsAtItsRange() {
		Bullet bullet = this.shoot(800, 600, 0);
		bullet.tick(Match.TICK_SECOND);
		assertEquals(812, bullet.getX(1), BulletTest.DELTA);
		assertEquals(806, bullet.getX(0.5), BulletTest.DELTA);
		assertEquals(500, BulletTest.fly(bullet), BulletTest.DELTA);
		assertFalse(bullet.isStoppedByObject());
	}

	@Test
	public void bulletStopsExactlyAtTheWall() {
		this.map.addWall(25, 15);
		for(double speed: new double[] {100, 1200, 20000}) {
			this.config.save(this.config.pistol.bulletSpeed, speed);
			Bullet bullet = this.shoot(800, 620, 0);
			// The left side of the tile 25
			assertEquals(200, BulletTest.fly(bullet), BulletTest.DELTA);
			assertTrue(bullet.isStoppedByObject());
			assertEquals(160, BulletTest.fly(this.shoot(1200, 620, Math.PI)), BulletTest.DELTA);
		}
	}

	@Test
	public void wallDistanceIsRightInEveryDirection() {
		GridMap random = new Match(this.config, MapSize.MEDIUM, 4).getMap();
		Random source = new Random(1);
		int nbChecked = 0;
		while(nbChecked < 3000) {
			double x = source.nextDouble() * random.getWidth() * 40;
			double y = source.nextDouble() * random.getHeight() * 40;
			if(random.isWall((int) (x / 40), (int) (y / 40))) {
				continue;
			}
			nbChecked++;
			double angle = nbChecked % 10 == 0 ? source.nextInt(8) * Math.PI / 4 : source.nextDouble() * 7;
			double cos = Math.cos(angle);
			double sin = Math.sin(angle);
			double distance = random.getWallDistance(x, y, cos, sin, 700);
			// Compared with very small steps
			double expected = 0;
			while(expected < 700 && !random.isWall((int) Math.floor((x + cos * expected) / 40), (int) Math.floor((y + sin * expected) / 40))) {
				expected += 0.05;
			}
			// A corner can be between two steps
			boolean isCorner = distance < expected && random.isWall((int) Math.floor((x + cos * (distance + 0.001)) / 40), (int) Math.floor((y + sin * (distance + 0.001)) / 40));
			assertTrue(distance + " and " + expected, isCorner || Math.abs(Math.min(700, expected) - distance) < 0.06);
		}
	}

	@Test
	public void fastBulletCannotJumpOverAPlayer() {
		for(double speed: new double[] {100, 1200, 20000}) {
			this.config.save(this.config.pistol.bulletSpeed, speed);
			Bullet bullet = this.shoot(400, 600, 0);
			double hit = -1;
			while(!bullet.isStopped() && hit < 0) {
				bullet.tick(Match.TICK_SECOND);
				hit = bullet.getHitDistance(650, 600, 22);
			}
			assertEquals(250 - 22 - 4, hit, BulletTest.DELTA);
		}
	}

	@Test
	public void playersBesideOrBehindAreNotHit() {
		this.config.save(this.config.pistol.bulletSpeed, 20000.0);
		Bullet bullet = this.shoot(400, 600, 0);
		bullet.tick(Match.TICK_SECOND);
		assertEquals(-1, bullet.getHitDistance(550, 627, 22), 0);
		assertTrue(bullet.getHitDistance(550, 625, 22) > 0);
		assertEquals(-1, bullet.getHitDistance(350, 600, 22), 0);
		assertEquals(-1, bullet.getHitDistance(700, 600, 22), 0);
		// Right against the shooter
		assertEquals(0, bullet.getHitDistance(410, 600, 22), 0);
	}

	@Test
	public void hostDecidesTheHits() {
		this.config.save(this.config.hideOutsideFov, false);
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		this.config.save(this.config.destructiblesMaximumDensity, 0.0);
		this.config.save(this.config.pistol.spread, 0.0);
		this.config.save(this.config.pistol.recoil, 0.0);
		Match match = new Match(this.config, MapSize.SMALL, 3);
		match.addPlayer(1);
		match.addPlayer(2);
		Player shooter = match.getPlayer(1);
		Player target = match.getPlayer(2);
		double wall = match.getMap().getWallDistance(shooter.getX(), shooter.getY(), 1, 0, 500);
		double angle = wall > 200 ? 0 : Math.PI;
		PlayerState old = target.getState();
		target.setState(new PlayerState(shooter.getX() + Math.cos(angle) * 100, shooter.getY(), 0, 0, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0));
		match.tickPlayer(1, 1, new PlayerInput(0, 0, angle, false, true, false));
		for(int i = 0; i < 20; i++) {
			match.tick();
		}
		Snapshot snapshot = match.createSnapshot(1, 1, null);
		// The shooter already knows its shot
		assertEquals(0, snapshot.getFlights().size());
		assertEquals(0, match.createSnapshot(2, 1, null).getHits().size());
		assertEquals(1, match.createSnapshot(2, 1, null).getFlights().size());
		Flight flight = match.createSnapshot(2, 1, null).getFlights().get(0);
		assertEquals(100 - 19 - 4, flight.end, 0.001);
		assertTrue(flight.isStoppedByObject);
		assertEquals(1, snapshot.getHits().size());
		Hit hit = snapshot.getHits().get(0);
		assertEquals(1, hit.shooterId);
		assertEquals(100 - 19 - 4, hit.distance, 0.001);
		assertEquals(11, snapshot.getOwnState().guns.getSelectedGun().magazine);
		// Forgotten once everyone had the time to receive them
		for(int i = 0; i < 100; i++) {
			match.tick();
		}
		assertEquals(0, match.createSnapshot(2, 1, null).getFlights().size() + match.createSnapshot(1, 1, null).getHits().size());
	}
}
