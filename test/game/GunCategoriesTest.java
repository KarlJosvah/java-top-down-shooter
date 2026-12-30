package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import java.util.Set;
import java.util.List;
import java.util.Arrays;
import java.util.HashSet;

import org.junit.Test;

import config.GunType;
import config.GunSettings;
import config.MatchConfig;

public class GunCategoriesTest {
	private final MatchConfig config = new MatchConfig();
	// 40 x 30 tiles of 40 pixels, empty inside
	private final GridMap map = new GridMap(40, 30, 40);

	private List<Bullet> shoot(GunType gun, int inputNumber, double spread) {
		return Bullet.create(new Shot(1, inputNumber, 0, gun, 800, 600, 1, spread), this.config, this.map);
	}

	private Player createPlayer(GunType gun) {
		this.config.save(this.config.startingGun, gun);
		return Match.createPlayer(this.config, 800, 600);
	}

	// Holds the button, or clicks if the gun needs it. Returns the spread of each shot.
	private double[] shootFor(Player player, int nbTicks) {
		double[] result = new double[nbTicks];
		int nbShots = 0;
		boolean isHeld = player.getGunSettings().holdToFire.get();
		for(int i = 0; i < nbTicks; i++) {
			if(player.tick(Match.TICK_SECOND, new PlayerInput(0, 0, 0, false, isHeld || i % 2 == 0, false), this.map)) {
				result[nbShots++] = player.createShot(1, i, i).spread;
			}
		}
		return Arrays.copyOf(result, nbShots);
	}

// ======================================================================================================================================================

	@Test
	public void everyCategoryHasItsOwnSettings() {
		Set<String> colors = new HashSet<String>();
		for(GunType type: GunType.values()) {
			GunSettings gun = this.config.getGun(type);
			assertEquals(type, gun.type);
			colors.add(gun.color.get());
			assertEquals(type, this.createPlayer(type).getGunSettings().type);
			assertEquals((int) gun.magazine.get(), this.createPlayer(type).getGunState().magazine);
		}
		assertEquals(GunType.values().length, colors.size());
		assertTrue(this.config.getValues().containsKey("guns.assault-rifle-fire-rate"));
		// The files of the first versions stay valid
		assertTrue(this.config.getValues().containsKey("guns.pistol-range"));
	}

	@Test
	public void bulletsStayInTheSpread() {
		double total = 0;
		double widest = 0;
		Set<Double> angles = new HashSet<Double>();
		for(int i = 0; i < 20000; i++) {
			List<Bullet> bullets = this.shoot(GunType.SMG, i, 5);
			assertEquals(1, bullets.size());
			double degrees = Math.toDegrees(bullets.get(0).getAngle() - 1);
			assertTrue("" + degrees, Math.abs(degrees) <= 5);
			total += degrees;
			widest = Math.max(widest, Math.abs(degrees));
			angles.add(degrees);
		}
		// Not more on one side, and different each time
		assertEquals(0, total / 20000, 0.05);
		assertTrue("" + widest, widest > 4.7);
		assertTrue(angles.size() > 19990);
		assertEquals(1, this.shoot(GunType.SMG, 1, 0).get(0).getAngle(), 0);
		// Two players do not have the same luck
		assertNotEquals(this.shoot(GunType.SMG, 7, 5).get(0).getAngle(), new Bullet(new Shot(2, 7, 0, GunType.SMG, 800, 600, 1, 5), 0, this.config, this.map).getAngle(), 0);
	}

	@Test
	public void pelletsCoverTheWholeSpread() {
		for(int i = 0; i < 1000; i++) {
			List<Bullet> pellets = this.shoot(GunType.SHOTGUN, i, 12);
			assertEquals(8, pellets.size());
			for(int j = 0; j < 8; j++) {
				double degrees = Math.toDegrees(pellets.get(j).getAngle() - 1);
				// Each one in its own 3 degrees
				assertTrue(degrees >= -12 + j * 3 - 1E-9 && degrees <= -9 + j * 3 + 1E-9);
				assertEquals(j, pellets.get(j).getPellet());
			}
		}
	}

	@Test
	public void recoilGrowsThenGoesAway() {
		Player player = this.createPlayer(GunType.ASSAULT_RIFLE);
		double[] spreads = this.shootFor(player, 300);
		assertEquals(2, spreads[0], 0);
		assertTrue(spreads[1] > 2 && spreads[5] > spreads[1]);
		for(double spread: spreads) {
			assertTrue("" + spread, spread <= 2 + 7);
		}
		assertTrue(spreads[spreads.length - 1] > 5);
		for(int i = 0; i < 200; i++) {
			player.tick(Match.TICK_SECOND, new PlayerInput(0, 0, 0, false), this.map);
		}
		assertEquals(2, player.getSpread(), 0);
	}

	// Seconds to kill someone with 200 HP and 20 of shield, if every bullet hits
	@Test
	public void noCategoryIsUselessOrKillsAtOnce() {
		for(GunType type: GunType.values()) {
			GunSettings gun = this.config.getGun(type);
			Player player = this.createPlayer(type);
			int damage = 0;
			double seconds = 0;
			while(damage < 220) {
				if(player.tick(Match.TICK_SECOND, new PlayerInput(0, 0, 0, false, gun.holdToFire.get() || (int) (seconds * 100) % 2 == 0, false), this.map)) {
					damage += gun.damage.get() * gun.pellets.get();
				}
				seconds += Match.TICK_SECOND;
			}
			assertTrue(type + " " + seconds, seconds > 0.5 && seconds < 2.5);
		}
	}

	@Test
	public void shotgunIsStrongOnlyFromCloseUp() {
		this.config.save(this.config.startingGun, GunType.SHOTGUN);
		this.config.save(this.config.wallDensity, 0.0);
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		this.config.save(this.config.spawnImmunity, 0.0);
		int[] damages = new int[2];
		for(int i = 0; i < 2; i++) {
			Match match = new Match(this.config, MapSize.SMALL, 3);
			for(int id = 1; id <= 2; id++) {
				match.addPlayer(id);
				PlayerState old = match.getPlayer(id).getState();
				match.getPlayer(id).setState(new PlayerState(id == 1 ? 400 : i == 0 ? 470 : 700, 600, 0, 0, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0));
			}
			match.tickPlayer(1, 1, new PlayerInput(0, 0, 0, false, true, false));
			for(int j = 0; j < 50; j++) {
				match.tick();
			}
			assertEquals(5, match.getPlayer(1).getGunState().magazine);
			damages[i] = match.getScores().get(1).damage;
			// One hit for each pellet that touched
			assertEquals(0, damages[i] % 14);
		}
		assertEquals(8 * 14, damages[0]);
		assertTrue("" + damages[1], damages[1] > 0 && damages[1] <= 4 * 14);
	}
}
