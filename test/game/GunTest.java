package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

import config.GunType;
import config.MatchConfig;

public class GunTest {
	private final MatchConfig config = new MatchConfig();
	private final Gun gun = new Gun(this.config, GunType.PISTOL);

	// Returns the number of shots. click: presses again at each tick, else the button stays held
	private int shoot(int nbTicks, boolean click) {
		int result = 0;
		for(int i = 0; i < nbTicks; i++) {
			result += this.gun.tick(Match.TICK_SECOND, !click || i % 2 == 0, false) ? 1 : 0;
		}
		return result;
	}

	private void check(int magazine, int ammo) {
		assertEquals(magazine, this.gun.getState().magazine);
		assertEquals(ammo, this.gun.getState().ammo);
	}

// ======================================================================================================================================================

	@Test
	public void oneClickIsOneShot() {
		assertEquals(1, this.shoot(100, false));
		this.check(11, 60);
	}

	@Test
	public void holdingShootsIfTheGunAllowsIt() {
		this.config.save(this.config.pistol.holdToFire, true);
		// At 0, 0.2, 0.4, 0.6 and 0.8 second
		assertEquals(5, this.shoot(100, false));
	}

	@Test
	public void clickingFasterDoesNotShootFaster() {
		assertEquals(5, this.shoot(100, true));
	}

	@Test
	public void emptyMagazineReloadsAlone() {
		assertEquals(12, this.shoot(222, true));
		this.check(0, 60);
		assertTrue(this.gun.getState().reloadLeft > 0);
		// Nothing leaves during the reload
		assertEquals(0, this.shoot(100, true));
		assertEquals(1, this.shoot(22, true));
		this.check(11, 48);
	}

	@Test
	public void reloadIsPossibleBeforeTheEnd() {
		this.shoot(1, false);
		this.gun.tick(Match.TICK_SECOND, false, true);
		this.check(11, 60);
		for(int i = 0; i < 119; i++) {
			// Asking again does not start it again, and shooting does not stop it
			assertEquals(false, this.gun.tick(Match.TICK_SECOND, i % 2 == 0, true));
			this.check(11, 60);
		}
		this.gun.tick(Match.TICK_SECOND, false, false);
		this.check(12, 59);
	}

	@Test
	public void fullMagazineDoesNotReload() {
		this.gun.tick(Match.TICK_SECOND, false, true);
		assertEquals(0, this.gun.getState().reloadLeft, 0);
	}

	@Test
	public void ammoRunsOut() {
		// 12 in the magazine and 60 more
		assertEquals(72, this.shoot(5000, true));
		this.check(0, 0);
		assertEquals(0, this.gun.getState().reloadLeft, 0);
	}

	@Test
	public void lastReloadCanBePartial() {
		this.config.save(this.config.pistol.startingAmmo, 5);
		Gun small = new Gun(this.config, GunType.PISTOL);
		int nbShots = 0;
		for(int i = 0; i < 1000; i++) {
			nbShots += small.tick(Match.TICK_SECOND, i % 2 == 0, false) ? 1 : 0;
		}
		assertEquals(17, nbShots);
	}

	@Test
	public void copiedGunContinuesTheSame() {
		this.shoot(231, true);
		Gun copy = new Gun(this.config, GunType.PISTOL);
		copy.setState(this.gun.getState());
		for(int i = 0; i < 500; i++) {
			assertEquals(this.gun.tick(Match.TICK_SECOND, i % 3 == 0, i % 100 == 0), copy.tick(Match.TICK_SECOND, i % 3 == 0, i % 100 == 0));
		}
	}
}
