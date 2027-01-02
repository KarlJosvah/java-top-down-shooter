package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.Random;

import org.junit.Before;
import org.junit.Test;

import config.GunType;
import config.MatchConfig;

public class GunSlotsTest {
	private final MatchConfig config = new MatchConfig();
	private Match match;
	private Player player;
	private int inputNumber = 0;

	@Before
	public void createMatch() {
		this.config.save(this.config.wallDensity, 0.0);
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		this.config.save(this.config.destructiblesMaximumDensity, 0.0);
		this.match = new Match(this.config, MapSize.SMALL, 3);
		this.match.addPlayer(1);
		this.player = this.match.getPlayer(1);
		this.place(this.player, 600, 600);
	}

	private void place(Player moved, double x, double y) {
		PlayerState old = moved.getState();
		moved.setState(new PlayerState(x, y, 0, 0, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0));
		moved.setOldPosition(x, y);
	}

	private void play(boolean isFiring, boolean isReloading, boolean isSwitching, boolean isDropping, int pickedGun) {
		this.match.tickPlayer(1, ++this.inputNumber, new PlayerInput(0, 0, 0, false, isFiring, isReloading, isSwitching, isDropping, pickedGun));
		this.match.tick();
	}

	private void rest(int nbTicks) {
		for(int i = 0; i < nbTicks; i++) {
			this.play(false, false, false, false, 0);
		}
	}

	// Returns its id
	private int addGun(GunType type, int magazine, int ammo, double x) {
		this.match.getGroundItems().addGun(new GunState(type, magazine, ammo, 0, 0, 0, true), x, 600);
		List<GroundItem> items = this.match.getGroundItems().getAll();
		return items.get(items.size() - 1).id;
	}

	// Like "*PISTOL 12/60 -", with a star for the selected one
	private String getSlots() {
		GunSlotsState guns = this.player.getGunSlots();
		String result = "";
		for(int i = 0; i < guns.getNbSlots(); i++) {
			GunState gun = guns.getGun(i);
			result += (i == 0 ? "" : " ") + (gun == null ? "-" : (i == guns.selected ? "*" : "") + gun.type + " " + gun.magazine + "/" + gun.ammo);
		}
		return result;
	}

	private String getGround() {
		String result = "";
		for(GroundItem item: this.match.getGroundItems().getAll()) {
			result += ((GroundGun) item).type + " ";
		}
		return result.trim();
	}

// ======================================================================================================================================================

	@Test
	public void emptySlotIsFilledWithoutChangingTheSelection() {
		assertEquals("*PISTOL 12/60 -", this.getSlots());
		this.play(false, false, false, false, this.addGun(GunType.SMG, 20, 30, 640));
		assertEquals("*PISTOL 12/60 SMG 20/30", this.getSlots());
		assertEquals("", this.getGround());
	}

	@Test
	public void selectedGunIsReplacedWhenBothSlotsAreFull() {
		this.play(false, false, false, false, this.addGun(GunType.SMG, 20, 30, 640));
		this.rest(40);
		this.play(false, false, true, false, 0);
		assertEquals("PISTOL 12/60 *SMG 20/30", this.getSlots());
		this.play(false, false, false, false, this.addGun(GunType.SNIPER, 5, 15, 640));
		assertEquals("PISTOL 12/60 *SNIPER 5/15", this.getSlots());
		// With all its ammo, for the others
		assertEquals("SMG", this.getGround());
		this.rest(40);
		this.play(false, false, false, false, this.match.getGroundItems().getAll().get(0).id);
		assertEquals("PISTOL 12/60 *SMG 20/30", this.getSlots());
		assertEquals("SNIPER", this.getGround());
	}

	@Test
	public void sameCategoryOnlyGivesItsAmmo() {
		int id = this.addGun(GunType.PISTOL, 5, 20, 640);
		this.play(false, false, false, false, id);
		assertEquals("*PISTOL 12/85 -", this.getSlots());
		assertEquals("PISTOL", this.getGround());
		// Only once
		this.play(false, false, false, false, id);
		assertEquals("*PISTOL 12/85 -", this.getSlots());
		assertEquals("PISTOL", this.getGround());
	}

	@Test
	public void twoGunsOfTheSameCategoryShareTheirReserve() {
		this.config.save(this.config.sameGunTwice, true);
		this.play(false, false, false, false, this.addGun(GunType.PISTOL, 5, 20, 640));
		assertEquals("*PISTOL 12/80 PISTOL 5/80", this.getSlots());
		assertEquals("", this.getGround());
		this.rest(40);
		this.play(false, false, true, false, 0);
		this.rest(40);
		// The reload of one takes the bullets of both
		this.play(false, true, false, false, 0);
		this.rest(130);
		assertEquals("PISTOL 12/73 *PISTOL 12/73", this.getSlots());
		// The other category does not change it
		this.play(false, false, false, false, this.addGun(GunType.SMG, 20, 30, 640));
		assertEquals("PISTOL 12/73 *SMG 20/30", this.getSlots());
		assertEquals("PISTOL", this.getGround());
		int dropped = this.match.getGroundItems().getAll().get(0).id;
		this.rest(40);
		this.play(false, false, false, false, dropped);
		assertEquals("PISTOL 12/73 *PISTOL 12/73", this.getSlots());
		// Dropped one after the other: the reserve leaves with the last one
		this.rest(40);
		this.play(false, false, false, true, 0);
		assertEquals("*PISTOL 12/73 -", this.getSlots());
		this.rest(40);
		this.play(false, false, false, true, 0);
		assertEquals("- -", this.getSlots());
		int last = this.match.getGroundItems().getAll().get(this.match.getGroundItems().getAll().size() - 1).id;
		this.rest(40);
		this.play(false, false, false, false, last);
		assertEquals("*PISTOL 12/73 -", this.getSlots());
	}

	@Test
	public void sameGunReplacesTheSelectedOneWithoutLosingItsReserve() {
		this.config.save(this.config.sameGunTwice, true);
		this.play(false, false, false, false, this.addGun(GunType.SMG, 20, 30, 640));
		this.rest(40);
		this.play(false, false, false, false, this.addGun(GunType.PISTOL, 3, 10, 640));
		assertEquals("*PISTOL 3/70 SMG 20/30", this.getSlots());
		this.rest(40);
		this.play(false, false, false, false, this.match.getGroundItems().getAll().get(0).id);
		// What was replaced had only its magazine
		assertEquals("*PISTOL 12/70 SMG 20/30", this.getSlots());
	}

	@Test
	public void lastGunCanBeDropped() {
		this.play(false, false, false, true, 0);
		assertEquals("- -", this.getSlots());
		assertEquals("PISTOL", this.getGround());
		assertEquals(null, this.player.getGunState());
		assertEquals(null, this.player.getGunSettings());
		// Nothing works without a gun, and nothing breaks
		for(int i = 0; i < 200; i++) {
			this.play(i % 2 == 0, true, true, true, 0);
		}
		assertEquals("- -", this.getSlots());
		assertEquals(0, this.match.createSnapshot(1, 0, null).getFlights().size());
		// The next one is selected at once
		this.play(false, false, false, false, this.addGun(GunType.SHOTGUN, 6, 24, 640));
		assertEquals("*SHOTGUN 6/24 -", this.getSlots());
	}

	@Test
	public void otherGunIsSelectedAfterADrop() {
		this.play(false, false, false, false, this.addGun(GunType.SMG, 20, 30, 640));
		this.play(false, false, false, true, 0);
		assertEquals("- *SMG 20/30", this.getSlots());
	}

	@Test
	public void farOrMissingGunIsNotPickedUp() {
		int id = this.addGun(GunType.SMG, 20, 30, 600 + 60 + this.player.getRadius() + 1);
		this.play(false, false, false, false, id);
		this.play(false, false, false, false, 999);
		assertEquals("*PISTOL 12/60 -", this.getSlots());
		assertEquals("SMG", this.getGround());
	}

	@Test
	public void onlyTheFirstPlayerGetsAGun() {
		this.match.addPlayer(2);
		this.place(this.match.getPlayer(2), 660, 600);
		int id = this.addGun(GunType.SMG, 20, 30, 630);
		this.play(false, false, false, false, id);
		this.match.tickPlayer(2, 1, new PlayerInput(0, 0, 0, false, false, false, false, false, id));
		assertEquals("*PISTOL 12/60 SMG 20/30", this.getSlots());
		assertEquals(null, this.match.getPlayer(2).getGunSlots().getGun(1));
	}

	@Test
	public void switchTakesTimeAndStopsTheReload() {
		this.play(false, false, false, false, this.addGun(GunType.ASSAULT_RIFLE, 30, 90, 640));
		this.rest(40);
		this.play(true, true, false, false, 0);
		assertEquals("*PISTOL 11/60 ASSAULT_RIFLE 30/90", this.getSlots());
		assertTrue(this.player.getGunState().reloadLeft > 0);
		this.play(true, false, true, false, 0);
		assertEquals(0, this.player.getGunSlots().getGun(0).reloadLeft, 0);
		// 0.3 second without shooting, nor switching again
		for(int i = 0; i < 28; i++) {
			this.play(true, false, true, false, 0);
			assertEquals("PISTOL 11/60 *ASSAULT_RIFLE 30/90", this.getSlots());
		}
		// Then the button that is still held shoots with a gun that allows it
		for(int i = 0; i < 4; i++) {
			this.play(true, false, false, false, 0);
		}
		assertEquals("PISTOL 11/60 *ASSAULT_RIFLE 29/90", this.getSlots());
		// But not with the pistol
		this.play(true, false, true, false, 0);
		for(int i = 0; i < 100; i++) {
			this.play(true, false, false, false, 0);
		}
		assertEquals("*PISTOL 11/60 ASSAULT_RIFLE", this.getSlots().replaceAll("RIFLE .*", "RIFLE"));
	}

	@Test
	public void respawnGivesOnlyTheStartingGun() {
		this.play(false, false, false, false, this.addGun(GunType.SMG, 20, 30, 640));
		this.play(false, false, false, true, 0);
		this.player.respawn(700, 600);
		assertEquals("*PISTOL 12/60 -", this.getSlots());
	}

	@Test
	public void oneSlotIsPossible() {
		this.config.save(this.config.gunSlots, 1);
		this.createMatch();
		this.play(false, false, false, false, this.addGun(GunType.SMG, 20, 30, 640));
		assertEquals("*SMG 20/30", this.getSlots());
		assertEquals("PISTOL", this.getGround());
	}

	@Test
	public void groundItemsDisappearAfterTheirLifetime() {
		this.config.save(this.config.dropsLifetime, 2.0);
		this.addGun(GunType.SMG, 20, 30, 640);
		this.rest(198);
		assertEquals("SMG", this.getGround());
		this.rest(3);
		assertEquals("", this.getGround());
	}

	@Test
	public void playersOnlyKnowTheGunsInViewOrNear() {
		// The player looks to the right
		int seen = this.addGun(GunType.SMG, 1, 1, 900);
		int near = this.addGun(GunType.SNIPER, 1, 1, 550);
		int behind = this.addGun(GunType.SHOTGUN, 1, 1, 300);
		List<GroundItem> known = this.match.createSnapshot(1, 0, null).getGroundItems();
		assertEquals(2, known.size());
		assertEquals(seen, known.get(0).id);
		assertEquals(near, known.get(1).id);
		assertTrue(behind > near);
	}

	@Test
	public void boxesNeverAppearOnAGun() {
		this.config.save(this.config.destructiblesMaximumDensity, 20.0);
		this.config.save(this.config.destructiblesIntervalMin, 0.1);
		this.config.save(this.config.destructiblesIntervalMax, 0.1);
		GridMap map = new GridMap(40, 30, 40);
		GroundItems guns = new GroundItems(this.config, new Random(1), false);
		for(int i = 0; i < 40; i++) {
			guns.addGun(new GunState(GunType.SMG, 1, 1, 0, 0, 0, true), 100 + i % 8 * 190, 100 + i / 8 * 220);
		}
		Destructibles destructibles = new Destructibles(this.config, map, new Random(1));
		for(int i = 0; i < 20000; i++) {
			destructibles.tick(Match.TICK_SECOND, List.of(), guns, new Projectiles());
		}
		assertTrue(map.getDestructibles().size() > 100);
		for(DestructibleState box: map.getDestructibles()) {
			assertTrue(!guns.isOn(box.x, box.y, 40));
		}
	}
}
