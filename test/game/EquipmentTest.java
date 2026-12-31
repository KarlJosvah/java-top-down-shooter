package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.io.IOException;

import java.util.List;
import java.util.HashSet;

import org.junit.Test;

import config.GunType;
import config.EffectType;
import config.MatchConfig;
import config.AccessoryType;
import config.ThrowableType;

public class EquipmentTest {
	private static final int ID = 1;

	private final MatchConfig config = new MatchConfig();

	// The player spawns at the left, and the area is everywhere else
	private Match createMatch(boolean isInArea) throws IOException {
		Match match = Match.createTraining(this.config, new MapFile("test", List.of("########", "#S.EEEE#", "#..EEEE#", "#..EEEE#", "########")), 1);
		match.addPlayer(EquipmentTest.ID);
		for(int i = 0; i < 1000 && isInArea && !match.getMap().isInEquipment(EquipmentTest.player(match).getX(), EquipmentTest.player(match).getY()); i++) {
			match.tickPlayer(EquipmentTest.ID, i + 1, new PlayerInput(1, 0, 0, false));
			match.tick();
		}
		return match;
	}

	private static Player player(Match match) {
		return match.getPlayer(EquipmentTest.ID);
	}

	private static GunState gun(Match match, int slot) {
		return EquipmentTest.player(match).getGunSlots().getGun(slot);
	}

	private static boolean take(Match match, EquipmentItem item, int slot) {
		return match.take(EquipmentTest.ID, item, slot);
	}

	private int find(Match match, EquipmentItem item) {
		return item.findSlot(this.config, EquipmentTest.player(match).getGunSlots(), EquipmentTest.player(match).getThrowables());
	}

// ======================================================================================================================================================

	@Test
	public void everyItemIsThereOnce() {
		List<EquipmentItem> items = EquipmentItem.getAll();
		assertEquals(items.size(), new HashSet<EquipmentItem>(items).size());
		assertEquals(GunType.values().length + AccessoryType.values().length + ThrowableType.values().length + EffectType.values().length + PickupType.values().length + 1, items.size());
	}

	@Test
	public void nothingIsTakenOutsideOfTheArea() throws IOException {
		Match match = this.createMatch(false);
		for(EquipmentItem item: EquipmentItem.getAll()) {
			assertFalse("" + item, EquipmentTest.take(match, item, 1));
		}
		assertEquals(null, EquipmentTest.gun(match, 1));
	}

	@Test
	public void wrongSlotIsRefused() throws IOException {
		Match match = this.createMatch(true);
		for(EquipmentItem item: EquipmentItem.getAll()) {
			if(!item.isUsedAtOnce()) {
				assertFalse("" + item, EquipmentTest.take(match, item, -1));
				assertFalse("" + item, EquipmentTest.take(match, item, 6));
			}
		}
	}

	@Test
	public void gunIsNewAndReplacesTheOldOne() throws IOException {
		this.config.save(this.config.fastReload.guns, "PISTOL, SMG");
		this.config.save(this.config.aimingLine.guns, "PISTOL");
		Match match = this.createMatch(true);
		assertTrue(EquipmentTest.take(match, new EquipmentItem(AccessoryType.FAST_RELOAD), 0));
		assertTrue(EquipmentTest.take(match, new EquipmentItem(AccessoryType.AIMING_LINE), 0));
		// Only one of each category
		assertFalse(EquipmentTest.take(match, new EquipmentItem(GunType.PISTOL), 1));
		assertTrue(EquipmentTest.take(match, new EquipmentItem(GunType.SMG), 0));
		GunState gun = EquipmentTest.gun(match, 0);
		assertEquals(GunType.SMG, gun.type);
		assertEquals(this.config.getGun(GunType.SMG).magazine.get().intValue(), gun.magazine);
		assertEquals(this.config.getGun(GunType.SMG).startingAmmo.get().intValue(), gun.ammo);
		// Only the accessories that it can have
		assertEquals("[FAST_RELOAD]", gun.accessories.toString());
		// The old one is not on the ground
		assertEquals(0, match.createSnapshot(EquipmentTest.ID, 0, null).getGroundItems().size());
	}

	@Test
	public void accessoryNeedsAGunThatCanHaveIt() throws IOException {
		this.config.save(this.config.fastReload.guns, "SMG");
		Match match = this.createMatch(true);
		EquipmentItem item = new EquipmentItem(AccessoryType.FAST_RELOAD);
		assertEquals(-1, this.find(match, item));
		assertFalse(EquipmentTest.take(match, item, 0));
		assertFalse(EquipmentTest.take(match, item, 1));
		assertTrue(EquipmentTest.take(match, new EquipmentItem(GunType.SMG), 1));
		assertEquals(1, this.find(match, item));
		assertTrue(EquipmentTest.take(match, item, 1));
		// Not twice
		assertFalse(EquipmentTest.take(match, item, 1));
	}

	@Test
	public void weakerScopeReplacesAStrongerOne() throws IOException {
		this.config.save(this.config.getAccessory(AccessoryType.SMALL_SCOPE).guns, "PISTOL");
		this.config.save(this.config.getAccessory(AccessoryType.LARGE_SCOPE).guns, "PISTOL");
		Match match = this.createMatch(true);
		assertTrue(EquipmentTest.take(match, new EquipmentItem(AccessoryType.LARGE_SCOPE), 0));
		// Not by a click
		assertEquals(-1, this.find(match, new EquipmentItem(AccessoryType.SMALL_SCOPE)));
		assertTrue(EquipmentTest.take(match, new EquipmentItem(AccessoryType.SMALL_SCOPE), 0));
		assertEquals("[SMALL_SCOPE]", EquipmentTest.gun(match, 0).accessories.toString());
	}

	@Test
	public void throwablesKeepTheirMaximum() throws IOException {
		this.config.save(this.config.throwableTotal, 3);
		Match match = this.createMatch(true);
		EquipmentItem grenade = new EquipmentItem(ThrowableType.GRENADE);
		EquipmentItem mine = new EquipmentItem(ThrowableType.MINE);
		assertTrue(EquipmentTest.take(match, grenade, 0));
		assertTrue(EquipmentTest.take(match, grenade, 0));
		// All those of the same type are together
		assertFalse(EquipmentTest.take(match, grenade, 1));
		assertEquals(1, this.find(match, mine));
		assertTrue(EquipmentTest.take(match, mine, 1));
		assertFalse(EquipmentTest.take(match, mine, 1));
		assertEquals(-1, this.find(match, grenade));
		// One flashbang instead of the two grenades
		assertTrue(EquipmentTest.take(match, new EquipmentItem(ThrowableType.FLASHBANG), 0));
		ThrowableSlotsState slots = EquipmentTest.player(match).getThrowables();
		assertEquals("FLASHBANG 1 MINE 1", slots.getType(0) + " " + slots.getCount(0) + " " + slots.getType(1) + " " + slots.getCount(1));
	}

	@Test
	public void storedEffectReplacesTheOldOne() throws IOException {
		Match match = this.createMatch(true);
		for(int i = 0; i < 6; i++) {
			assertEquals(i, this.find(match, new EquipmentItem(EffectType.POISON)));
			assertTrue(EquipmentTest.take(match, new EquipmentItem(EffectType.POISON), i));
		}
		assertEquals(-1, this.find(match, new EquipmentItem(EffectType.SPEED)));
		assertTrue(EquipmentTest.take(match, new EquipmentItem(EffectType.SPEED), 3));
		assertEquals(EffectType.SPEED, EquipmentTest.player(match).getThrowables().getEffect(3));
	}

	@Test
	public void ammoAndPickupsWorkAtOnce() throws IOException {
		Match match = this.createMatch(true);
		EquipmentTest.take(match, new EquipmentItem(GunType.SMG), 1);
		int[] old = {EquipmentTest.gun(match, 0).ammo, EquipmentTest.gun(match, 1).ammo};
		assertTrue(EquipmentTest.take(match, EquipmentItem.AMMO, 0));
		assertEquals(old[0] + this.config.getGun(GunType.PISTOL).ammoPerBatch.get(), EquipmentTest.gun(match, 0).ammo);
		assertEquals(old[1] + this.config.getGun(GunType.SMG).ammoPerBatch.get(), EquipmentTest.gun(match, 1).ammo);
		assertTrue(EquipmentTest.take(match, new EquipmentItem(PickupType.SHIELD), 0));
		assertEquals(this.config.maximumShield.get().intValue(), EquipmentTest.player(match).getLife().shield);
		assertTrue(EquipmentTest.take(match, new EquipmentItem(PickupType.UNBREAKABLE_SHIELD), 0));
		assertTrue(EquipmentTest.player(match).getLife().isUnbreakable());
	}
}
