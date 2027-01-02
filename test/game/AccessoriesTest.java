package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.Before;
import org.junit.Test;

import config.GunType;
import config.MatchConfig;
import config.AccessoryType;

public class AccessoriesTest {
	private final MatchConfig config = new MatchConfig();
	private Match match;
	private Player player;
	private int inputNumber = 0;

	@Before
	public void createMatch() {
		this.config.save(this.config.wallDensity, 0.0);
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		this.config.save(this.config.destructiblesMaximumDensity, 0.0);
		this.config.save(this.config.spawnImmunity, 0.0);
		this.match = new Match(this.config, MapSize.SMALL, 3);
		this.match.addPlayer(1);
		this.player = this.match.getPlayer(1);
		PlayerState old = this.player.getState();
		this.player.setState(new PlayerState(600, 600, 0, 0, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0));
	}

	private Gun createGun(GunType type, AccessoryType... accessories) {
		Gun result = new Gun(this.config, type);
		for(AccessoryType accessory: accessories) {
			assertEquals(null, result.addAccessory(accessory));
		}
		return result;
	}

	private void play(boolean isSwitching, boolean isDropping, int pickedGun) {
		this.match.tickPlayer(1, ++this.inputNumber, new PlayerInput(0, 0, 0, false, false, false, isSwitching, isDropping, pickedGun));
		this.match.tick();
	}

	private void rest() {
		for(int i = 0; i < 40; i++) {
			this.play(false, false, 0);
		}
	}

	// Returns its id
	private int addGun(GunType type, int magazine, int ammo, AccessoryType... accessories) {
		this.match.getGroundItems().addGun(new GunState(type, magazine, ammo, 0, 0, 0, true, List.of(accessories)), 640, 600);
		List<GroundItem> items = this.match.getGroundItems().getAll();
		return items.get(items.size() - 1).id;
	}

	private void find(AccessoryType type) {
		this.match.getGroundItems().addAccessory(type, 600, 600);
		this.match.tick();
	}

	// Like "*PISTOL 12/60 [] SMG 20/30 [STABILITY]"
	private String getSlots() {
		GunSlotsState guns = this.player.getGunSlots();
		String result = "";
		for(int i = 0; i < guns.getNbSlots(); i++) {
			GunState gun = guns.getGun(i);
			result += (i == 0 ? "" : " ") + (gun == null ? "-" : (i == guns.selected ? "*" : "") + gun.type + " " + gun.magazine + "/" + gun.ammo + " " + gun.accessories);
		}
		return result;
	}

	private String getGround() {
		return this.match.getGroundItems().getAll().stream().map(item -> item instanceof GroundGun ? ((GroundGun) item).type + " " + ((GroundGun) item).accessories : ((GroundAccessory) item).type.toString()).collect(Collectors.joining(", "));
	}

// ======================================================================================================================================================

	@Test
	public void fastReloadSavesTime() {
		Gun gun = this.createGun(GunType.PISTOL, AccessoryType.FAST_RELOAD);
		gun.tick(Match.TICK_SECOND, true, false);
		gun.tick(Match.TICK_SECOND, false, true);
		// 35 % of 1.2 second
		assertEquals(0.78, gun.getState().reloadLeft, 1E-9);
	}

	@Test
	public void bigMagazineHasMoreRoom() {
		Gun gun = this.createGun(GunType.PISTOL, AccessoryType.BIG_MAGAZINE);
		assertEquals(12, gun.getState().magazine);
		for(int i = 0; i < 121; i++) {
			gun.tick(Match.TICK_SECOND, false, i == 0);
		}
		assertEquals(18, gun.getState().magazine);
		assertEquals(54, gun.getState().ammo);
		// Without it, the bullets are not lost
		gun.removeAccessories();
		assertEquals(12, gun.getState().magazine);
		assertEquals(60, gun.getState().ammo);
	}

	@Test
	public void stabilityRemovesAPartOfTheRecoil() {
		Gun normal = this.createGun(GunType.SMG);
		Gun stable = this.createGun(GunType.SMG, AccessoryType.STABILITY);
		normal.tick(Match.TICK_SECOND, true, false);
		stable.tick(Match.TICK_SECOND, true, false);
		assertEquals(0.6, normal.getState().recoil, 1E-9);
		assertEquals(0.36, stable.getState().recoil, 1E-9);
		this.config.save(this.config.smg.recoil, 90.0);
		for(int i = 0; i < 20; i++) {
			stable.tick(Match.TICK_SECOND, true, false);
		}
		assertTrue(stable.getState().recoil <= 8 * 0.6);
	}

	@Test
	public void gunsOnlyTakeWhatTheConfigAllowsOnce() {
		Gun sniper = this.createGun(GunType.SNIPER);
		assertEquals(AccessoryType.BIG_MAGAZINE, sniper.addAccessory(AccessoryType.BIG_MAGAZINE));
		assertEquals(null, sniper.addAccessory(AccessoryType.FAST_RELOAD));
		assertEquals(AccessoryType.FAST_RELOAD, sniper.addAccessory(AccessoryType.FAST_RELOAD));
		this.config.save(this.config.bigMagazine.guns, "smg ,Sniper");
		assertEquals(null, sniper.addAccessory(AccessoryType.BIG_MAGAZINE));
		assertEquals(AccessoryType.BIG_MAGAZINE, this.createGun(GunType.PISTOL).addAccessory(AccessoryType.BIG_MAGAZINE));
		this.config.save(this.config.bigMagazine.guns, "");
		assertEquals(AccessoryType.BIG_MAGAZINE, this.createGun(GunType.SMG).addAccessory(AccessoryType.BIG_MAGAZINE));
		for(String wrong: new String[] {"BAZOOKA", "SMG,", "SMG SNIPER", ","}) {
			try {
				this.config.save(this.config.bigMagazine.guns, wrong);
			} catch(IllegalArgumentException e) {
				continue;
			}
			throw new AssertionError(wrong);
		}
	}

	@Test
	public void accessoryGoesOnTheSelectedGunFirst() {
		this.play(false, false, this.addGun(GunType.SMG, 20, 30));
		this.find(AccessoryType.FAST_RELOAD);
		assertEquals("*PISTOL 12/60 [FAST_RELOAD] SMG 20/30 []", this.getSlots());
		this.find(AccessoryType.FAST_RELOAD);
		assertEquals("*PISTOL 12/60 [FAST_RELOAD] SMG 20/30 [FAST_RELOAD]", this.getSlots());
		// The pistol cannot have it
		this.find(AccessoryType.STABILITY);
		assertEquals("*PISTOL 12/60 [FAST_RELOAD] SMG 20/30 [FAST_RELOAD, STABILITY]", this.getSlots());
		assertEquals("", this.getGround());
		// Nothing can have another one
		this.find(AccessoryType.FAST_RELOAD);
		assertEquals("FAST_RELOAD", this.getGround());
	}

	@Test
	public void droppedGunKeepsItsAccessories() {
		this.find(AccessoryType.AIMING_LINE);
		this.play(false, true, 0);
		assertEquals("- -", this.getSlots());
		assertEquals("PISTOL [AIMING_LINE]", this.getGround());
		// Nothing to put it on
		this.find(AccessoryType.FAST_RELOAD);
		assertEquals("PISTOL [AIMING_LINE], FAST_RELOAD", this.getGround());
		this.play(false, false, this.match.getGroundItems().getAll().get(0).id);
		assertEquals("*PISTOL 12/60 [AIMING_LINE, FAST_RELOAD] -", this.getSlots());
	}

	@Test
	public void replacedGunGivesItsAccessoriesToTheNewOne() {
		this.play(false, false, this.addGun(GunType.SMG, 53, 30, AccessoryType.BIG_MAGAZINE, AccessoryType.STABILITY, AccessoryType.FAST_RELOAD));
		this.rest();
		this.play(true, false, 0);
		assertEquals("PISTOL 12/60 [] *SMG 53/30 [FAST_RELOAD, BIG_MAGAZINE, STABILITY]", this.getSlots());
		// The sniper takes one. The pistol, that is still there, takes another one from the ground.
		this.play(false, false, this.addGun(GunType.SNIPER, 5, 15));
		assertEquals("PISTOL 12/60 [BIG_MAGAZINE] *SNIPER 5/15 [FAST_RELOAD]", this.getSlots());
		assertEquals("SMG [], STABILITY", this.getGround());
		// The bullets that did not fit fell with the gun
		this.rest();
		this.play(false, false, this.match.getGroundItems().getAll().get(0).id);
		assertEquals("PISTOL 12/60 [BIG_MAGAZINE] *SMG 35/48 [FAST_RELOAD, STABILITY]", this.getSlots());
		assertEquals("SNIPER []", this.getGround());
	}

	@Test
	public void sameCategoryGivesItsMissingAccessories() {
		this.find(AccessoryType.FAST_RELOAD);
		int id = this.addGun(GunType.PISTOL, 5, 20, AccessoryType.FAST_RELOAD, AccessoryType.AIMING_LINE);
		GroundItem before = this.match.getGroundItems().getAll().get(0);
		this.play(false, false, id);
		assertEquals("*PISTOL 12/85 [AIMING_LINE, FAST_RELOAD] -", this.getSlots());
		assertEquals("PISTOL [FAST_RELOAD]", this.getGround());
		// The players are told
		assertFalse(before.equals(this.match.getGroundItems().getAll().get(0)));
		assertEquals(id, this.match.getGroundItems().getAll().get(0).id);
	}

	@Test
	public void onlyTheStrongestScopeStaysOnAGun() {
		this.play(false, false, this.addGun(GunType.SNIPER, 5, 15));
		this.rest();
		this.play(true, false, 0);
		assertEquals(1, this.player.getMaximumZoom(), 0);
		this.find(AccessoryType.MEDIUM_SCOPE);
		assertEquals("PISTOL 12/60 [] *SNIPER 5/15 [MEDIUM_SCOPE]", this.getSlots());
		assertEquals(1.5, this.player.getMaximumZoom(), 0);
		// The old one stays there, and the pistol cannot have it
		this.find(AccessoryType.LARGE_SCOPE);
		assertEquals("PISTOL 12/60 [] *SNIPER 5/15 [LARGE_SCOPE]", this.getSlots());
		assertEquals("MEDIUM_SCOPE", this.getGround());
		assertEquals(1.8, this.player.getMaximumZoom(), 0);
		// A weaker one goes on the other gun
		this.find(AccessoryType.SMALL_SCOPE);
		assertEquals("PISTOL 12/60 [SMALL_SCOPE] *SNIPER 5/15 [LARGE_SCOPE]", this.getSlots());
		assertEquals("MEDIUM_SCOPE", this.getGround());
	}

	@Test
	public void strongestScopeIsKeptWhenAGunIsReplaced() {
		this.find(AccessoryType.SMALL_SCOPE);
		this.play(false, false, this.addGun(GunType.SHOTGUN, 6, 24));
		this.rest();
		this.play(false, false, this.addGun(GunType.SNIPER, 5, 15, AccessoryType.LARGE_SCOPE));
		assertEquals("*SNIPER 5/15 [LARGE_SCOPE] SHOTGUN 6/24 []", this.getSlots());
		assertEquals("PISTOL [], SMALL_SCOPE", this.getGround());
		// Same category: the better scope is taken, the other one is left on the gun
		this.rest();
		int id = this.addGun(GunType.SHOTGUN, 1, 1, AccessoryType.FAST_RELOAD);
		this.play(false, false, id);
		assertEquals("*SNIPER 5/15 [LARGE_SCOPE] SHOTGUN 6/26 [FAST_RELOAD]", this.getSlots());
	}

	@Test
	public void scopeMakesThePlayerSeeFarther() {
		this.match.addPlayer(2);
		PlayerState old = this.match.getPlayer(2).getState();
		// On the map of 1600 pixels, at 1050 pixels of the player
		this.match.getPlayer(2).setState(new PlayerState(1500, 600, 0, 0, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0));
		PlayerState own = this.player.getState();
		this.player.setState(new PlayerState(450, 600, 0, 0, 0, own.getDodgeCooldowns(), own.guns, own.life, 0, 0));
		assertEquals(0, this.match.createSnapshot(1, 0, null).getOthers().size());
		this.match.getGroundItems().addAccessory(AccessoryType.SMALL_SCOPE, 450, 600);
		this.match.tick();
		assertEquals(1, this.match.createSnapshot(1, 0, null).getOthers().size());
		assertEquals(0, this.match.createSnapshot(2, 0, null).getOthers().size());
	}

	@Test
	public void deathRemovesTheAccessoriesUnlessAsked() {
		this.config.save(this.config.deathAmmoPercentage, 0.0);
		this.find(AccessoryType.FAST_RELOAD);
		this.match.hit(1, 1, 1, 100000, 0, 0, null);
		assertEquals("PISTOL []", this.getGround());
		this.createMatch();
		this.config.save(this.config.deathDropAccessories, true);
		this.find(AccessoryType.FAST_RELOAD);
		this.match.hit(1, 1, 1, 100000, 0, 0, null);
		assertEquals("PISTOL [FAST_RELOAD]", this.getGround());
		this.player.respawn(900, 600);
		assertEquals("*PISTOL 12/60 [] -", this.getSlots());
	}
}
