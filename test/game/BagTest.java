package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.Before;
import org.junit.Test;

import config.GunType;
import config.EffectType;
import config.MatchConfig;
import config.AccessoryType;
import config.ThrowableType;

public class BagTest {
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
		for(AccessoryType type: AccessoryType.values()) {
			this.config.save(this.config.getAccessory(type).guns, "PISTOL, SMG, SNIPER");
		}
		this.match = new Match(this.config, MapSize.SMALL, 3);
		this.match.addPlayer(1);
		this.player = this.match.getPlayer(1);
	}

	private void setGuns(GunState first, GunState second) {
		PlayerState old = this.player.getState();
		this.player.setState(new PlayerState(600, 600, 0, 0, 0, old.getDodgeCooldowns(), new GunSlotsState(new GunState[] {first, second}, 0, 0), old.life, 0, 0, old.effects, old.throwables, 0));
	}

	private static GunState gun(GunType type, int magazine, int ammo, AccessoryType... accessories) {
		return new GunState(type, magazine, ammo, 0, 0, 0, false, List.of(accessories));
	}

	private void play(BagAction action) {
		this.play(0, false, action);
	}

	private void play(int directionX, boolean isReloading, BagAction action) {
		this.match.tickPlayer(1, ++this.inputNumber, new PlayerInput(directionX, 0, 0, false, false, isReloading, false, false, 0, 0, 0, action));
		this.match.tick();
	}

	// Like "*PISTOL 12/60 [] SMG 20/30 [STABILITY]"
	private String getGuns() {
		GunSlotsState guns = this.player.getGunSlots();
		String result = "";
		for(int i = 0; i < guns.getNbSlots(); i++) {
			GunState gun = guns.getGun(i);
			result += (i == 0 ? "" : " ") + (gun == null ? "-" : (i == guns.selected ? "*" : "") + gun.type + " " + gun.magazine + "/" + gun.ammo + " " + gun.accessories);
		}
		return result;
	}

	private String getThrown() {
		ThrowableSlotsState slots = this.player.getThrowables();
		String result = slots.selected + ":";
		for(int i = 0; i < slots.getNbSlots(); i++) {
			result += " " + slots.getType(i) + " " + slots.getCount(i);
		}
		for(int i = 0; i < 2; i++) {
			result += " " + slots.getEffect(i);
		}
		return result;
	}

	private String getGround() {
		return this.match.getGroundItems().getAll().stream().map(item -> item.getClass().getSimpleName()).collect(Collectors.joining(" "));
	}

// ======================================================================================================================================================

	@Test
	public void gunIsDroppedWithItsAccessories() {
		this.setGuns(BagTest.gun(GunType.PISTOL, 5, 10), BagTest.gun(GunType.SMG, 20, 30, AccessoryType.STABILITY));
		// Not the selected one: the other stays in the hands
		this.play(BagAction.drop(1, GunType.SMG));
		assertEquals("*PISTOL 5/10 [] -", this.getGuns());
		GroundGun gun = (GroundGun) this.match.getGroundItems().getAll().get(0);
		assertEquals("SMG [STABILITY]", gun.type + " " + gun.accessories);
		assertEquals(this.config.switchCooldown.get(), this.player.getGunSlots().switchLeft, 0);
		this.play(BagAction.drop(0, GunType.PISTOL));
		assertEquals("- -", this.getGuns());
		assertEquals("GroundGun GroundGun", this.getGround());
	}

	@Test
	public void selectedGunIsReplacedByTheOther() {
		this.setGuns(BagTest.gun(GunType.PISTOL, 5, 10), BagTest.gun(GunType.SMG, 20, 30));
		this.play(BagAction.drop(0, GunType.PISTOL));
		assertEquals("- *SMG 20/30 []", this.getGuns());
	}

	// Like when it was dropped or replaced just before
	@Test
	public void nothingHappensWhenTheItemIsNotThere() {
		this.setGuns(BagTest.gun(GunType.PISTOL, 5, 10), null);
		String guns = this.getGuns();
		String thrown = this.getThrown();
		this.play(BagAction.drop(0, GunType.SMG));
		this.play(BagAction.drop(1, GunType.SMG));
		this.play(BagAction.drop(0, AccessoryType.STABILITY));
		this.play(BagAction.move(0, AccessoryType.STABILITY));
		this.play(BagAction.move(1, AccessoryType.STABILITY));
		this.play(BagAction.drop(0, ThrowableType.MINE));
		this.play(BagAction.drop(0, EffectType.SPEED));
		for(BagAction.Kind kind: BagAction.Kind.values()) {
			this.play(new BagAction(kind, 31, 0));
		}
		assertEquals(guns, this.getGuns());
		assertEquals(thrown, this.getThrown());
		assertEquals("", this.getGround());
		assertEquals(0, this.player.getGunSlots().switchLeft, 0);
	}

	@Test
	public void droppedAccessoryIsNotTakenAgainAtOnce() {
		int bigSize = new GunDetails(this.config, BagTest.gun(GunType.PISTOL, 0, 0, AccessoryType.BIG_MAGAZINE)).magazineSize;
		int size = this.config.pistol.magazine.get();
		assertTrue(bigSize > size);
		this.setGuns(BagTest.gun(GunType.PISTOL, bigSize, 10, AccessoryType.BIG_MAGAZINE), null);
		this.play(BagAction.drop(0, AccessoryType.BIG_MAGAZINE));
		// No bullet is lost
		String without = "*PISTOL " + size + "/" + (10 + bigSize - size) + " [] -";
		for(int i = 0; i < 100; i++) {
			assertEquals(without, this.getGuns());
			this.play(null);
		}
		assertEquals("GroundAccessory", this.getGround());
		for(int i = 0; i < 100; i++) {
			this.play(1, false, null);
		}
		assertEquals(without, this.getGuns());
		for(int i = 0; i < 100; i++) {
			this.play(-1, false, null);
		}
		assertTrue(this.getGuns(), this.getGuns().contains("[BIG_MAGAZINE]"));
		assertEquals("", this.getGround());
	}

	@Test
	public void accessoryMovesToTheOtherGun() {
		int bigSize = new GunDetails(this.config, BagTest.gun(GunType.PISTOL, 0, 0, AccessoryType.BIG_MAGAZINE)).magazineSize;
		int size = this.config.pistol.magazine.get();
		this.setGuns(BagTest.gun(GunType.PISTOL, bigSize, 0, AccessoryType.BIG_MAGAZINE, AccessoryType.STABILITY), BagTest.gun(GunType.SMG, 7, 8));
		this.play(BagAction.move(0, AccessoryType.BIG_MAGAZINE));
		assertEquals("*PISTOL " + size + "/" + (bigSize - size) + " [STABILITY] SMG 7/8 [BIG_MAGAZINE]", this.getGuns());
		assertEquals("", this.getGround());
	}

	@Test
	public void scopesAreExchanged() {
		this.setGuns(BagTest.gun(GunType.PISTOL, 5, 0, AccessoryType.SMALL_SCOPE), BagTest.gun(GunType.SNIPER, 2, 0, AccessoryType.LARGE_SCOPE));
		this.play(BagAction.move(1, AccessoryType.LARGE_SCOPE));
		assertEquals("*PISTOL 5/0 [LARGE_SCOPE] SNIPER 2/0 [SMALL_SCOPE]", this.getGuns());
		// Only if both guns can have what they receive
		this.config.save(this.config.largeScope.guns, "PISTOL");
		String guns = this.getGuns();
		this.play(BagAction.move(0, AccessoryType.LARGE_SCOPE));
		this.play(BagAction.move(1, AccessoryType.SMALL_SCOPE));
		assertEquals(guns, this.getGuns());
	}

	@Test
	public void sameAccessoryDoesNotMove() {
		this.setGuns(BagTest.gun(GunType.PISTOL, 5, 0, AccessoryType.STABILITY), BagTest.gun(GunType.SMG, 2, 0, AccessoryType.STABILITY));
		assertFalse(this.player.getGunSlots().canMove(this.config, 0, AccessoryType.STABILITY));
		String guns = this.getGuns();
		this.play(BagAction.move(0, AccessoryType.STABILITY));
		assertEquals(guns, this.getGuns());
	}

	@Test
	public void movingAnAccessoryStopsTheReload() {
		this.setGuns(BagTest.gun(GunType.PISTOL, 1, 50, AccessoryType.FAST_RELOAD), BagTest.gun(GunType.SMG, 2, 0));
		this.play(0, true, null);
		assertTrue(this.player.getGunState().reloadLeft > 0);
		this.play(BagAction.move(0, AccessoryType.FAST_RELOAD));
		assertEquals(0, this.player.getGunState().reloadLeft, 0);
	}

	@Test
	public void throwablesAndEffectsAreDroppedOneByOne() {
		this.setGuns(BagTest.gun(GunType.PISTOL, 5, 0), null);
		assertTrue(this.player.addThrowable(ThrowableType.MINE));
		assertTrue(this.player.addThrowable(ThrowableType.MINE));
		assertTrue(this.player.store(EffectType.SPEED));
		assertTrue(this.player.store(EffectType.FREEZE));
		this.match.tickPlayer(1, ++this.inputNumber, new PlayerInput(0, 0, 0, false, false, false, false, false, 0, 1, 0));
		assertEquals("0: MINE 2 null 0 SPEED FREEZE", this.getThrown());
		this.play(BagAction.drop(0, ThrowableType.MINE));
		assertEquals("0: MINE 1 null 0 SPEED FREEZE", this.getThrown());
		// Something else is selected: it stays selected
		this.play(BagAction.drop(0, EffectType.SPEED));
		assertEquals("0: MINE 1 null 0 null FREEZE", this.getThrown());
		this.play(BagAction.drop(0, ThrowableType.MINE));
		assertEquals("-1: null 0 null 0 null FREEZE", this.getThrown());
		assertEquals("GroundThrowable GroundEffect GroundThrowable", this.getGround());
	}

	@Test
	public void bagCanBeDisabled() {
		this.setGuns(BagTest.gun(GunType.PISTOL, 5, 0, AccessoryType.STABILITY), BagTest.gun(GunType.SMG, 2, 0));
		String guns = this.getGuns();
		this.config.save(this.config.bagMovesAccessories, false);
		this.play(BagAction.move(0, AccessoryType.STABILITY));
		assertEquals(guns, this.getGuns());
		this.config.save(this.config.bag, false);
		this.play(BagAction.drop(0, GunType.PISTOL));
		assertEquals(guns, this.getGuns());
	}

	@Test
	public void deadPlayerDropsNothing() {
		this.setGuns(BagTest.gun(GunType.PISTOL, 5, 0), null);
		this.config.save(this.config.deathDropGuns, false);
		this.config.save(this.config.deathAmmoPercentage, 0.0);
		this.match.hit(1, 1, 1, 100000, 0, 0, null);
		this.play(BagAction.drop(0, GunType.PISTOL));
		assertEquals("", this.getGround());
	}
}
