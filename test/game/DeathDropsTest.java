package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.Before;
import org.junit.Test;

import config.GunType;
import config.MatchConfig;

public class DeathDropsTest {
	private final MatchConfig config = new MatchConfig();
	private Match match;

	@Before
	public void createMatch() {
		this.config.save(this.config.wallDensity, 0.0);
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		this.config.save(this.config.destructiblesMaximumDensity, 0.0);
		this.config.save(this.config.spawnImmunity, 0.0);
		this.match = new Match(this.config, MapSize.SMALL, 3);
		this.match.addPlayer(1);
		this.match.addPlayer(2);
		this.place(1, 600, 600);
		this.place(2, 900, 600);
	}

	private void place(int id, double x, double y) {
		PlayerState old = this.match.getPlayer(id).getState();
		this.match.getPlayer(id).setState(new PlayerState(x, y, 0, 0, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0));
	}

	private void give(int id, GunType type, int magazine, int ammo) {
		this.match.getPlayer(id).pickUp(new GunState(type, magazine, ammo, 0, 0, 0, true));
	}

	private void kill(int id) {
		this.match.hit(id, 3 - id, 1, 100000, 0, 0, null);
	}

	private List<GroundItem> getItems() {
		return this.match.getGroundItems().getAll();
	}

	private String getGround() {
		return this.getItems().stream().map(item -> item instanceof GroundGun ? ((GroundGun) item).type.toString() : ((GroundAmmo) item).types.toString()).collect(Collectors.joining(" "));
	}

	// Like "PISTOL 12/60"
	private String getGun(int id, int slot) {
		GunState gun = this.match.getPlayer(id).getGunSlots().getGun(slot);
		return gun == null ? "-" : gun.type + " " + gun.magazine + "/" + gun.ammo;
	}

// ======================================================================================================================================================

	@Test
	public void sharedReserveOnlyFallsOnce() {
		this.config.save(this.config.sameGunTwice, true);
		this.config.save(this.config.deathAmmoPercentage, 100.0);
		this.give(1, GunType.PISTOL, 8, 0);
		assertEquals("PISTOL 12/60", this.getGun(1, 0));
		this.kill(1);
		assertEquals("PISTOL PISTOL [PISTOL]", this.getGround());
		// 12 + 8 + 60 more for the other one
		this.place(2, 600, 600);
		this.match.tick();
		assertEquals("PISTOL 12/140", this.getGun(2, 0));
	}

	@Test
	public void gunsAndHalfOfTheAmmoFallWhereThePlayerWas() {
		this.give(1, GunType.SNIPER, 5, 10);
		this.kill(1);
		assertEquals("PISTOL SNIPER [PISTOL, SNIPER]", this.getGround());
		for(GroundItem item: this.getItems()) {
			assertEquals(600, item.x, 0);
			assertTrue(Math.abs(item.y - 600) < this.match.getPlayer(1).getRadius());
		}
		// Not twice
		this.kill(1);
		this.match.tick();
		assertEquals(3, this.getItems().size());
		// 36 of the 72 bullets of the pistol, but no gun: there is no F
		this.place(2, 600, 600);
		this.match.tick();
		assertEquals("PISTOL 12/96", this.getGun(2, 0));
		assertEquals("PISTOL SNIPER [SNIPER]", this.getGround());
		// The gun is empty, then takes its own ammo: 8 of the 15, rounded
		this.match.tickPlayer(2, 1, new PlayerInput(0, 0, 0, false, false, false, false, false, this.getItems().get(1).id));
		assertEquals("SNIPER 0/0", this.getGun(2, 1));
		this.match.tick();
		assertEquals("SNIPER 0/8", this.getGun(2, 1));
		assertEquals("PISTOL", this.getGround());
	}

	@Test
	public void killerFarAwayTakesNothing() {
		this.kill(1);
		this.match.tick();
		assertEquals("PISTOL 12/60", this.getGun(2, 0));
		assertEquals("PISTOL [PISTOL]", this.getGround());
	}

	@Test
	public void settingsAreFollowed() {
		this.config.save(this.config.deathDropGuns, false);
		this.config.save(this.config.deathAmmoPercentage, 100.0);
		this.kill(1);
		assertEquals("[PISTOL]", this.getGround());
		this.place(2, 600, 600);
		this.match.tick();
		assertEquals("PISTOL 12/132", this.getGun(2, 0));

		this.createMatch();
		this.config.save(this.config.deathAmmoPercentage, 0.0);
		this.kill(1);
		assertEquals("", this.getGround());

		this.createMatch();
		this.config.save(this.config.deathDropGuns, true);
		this.kill(1);
		assertEquals("PISTOL", this.getGround());
		assertEquals(600, this.getItems().get(0).y, 0);
	}

	@Test
	public void unarmedPlayerLeavesNothing() {
		this.match.tickPlayer(1, 1, new PlayerInput(0, 0, 0, false, false, false, false, true, 0));
		assertEquals("PISTOL", this.getGround());
		this.kill(1);
		assertEquals("PISTOL", this.getGround());
	}

	@Test
	public void ownDeathDropsToo() {
		this.match.hit(1, 1, 1, 100000, 0, 0, null);
		assertEquals("PISTOL [PISTOL]", this.getGround());
	}

	@Test
	public void respawnGivesAFreshPistolAndLeavesTheLoot() {
		this.give(1, GunType.SMG, 20, 30);
		this.kill(1);
		for(int i = 0; i < 501; i++) {
			this.match.tick();
		}
		assertTrue(!this.match.getPlayer(1).getLife().isDead());
		assertEquals("PISTOL 12/60", this.getGun(1, 0));
		assertEquals("-", this.getGun(1, 1));
		assertEquals("PISTOL SMG [PISTOL, SMG]", this.getGround());
	}
}
