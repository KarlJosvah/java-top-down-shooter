package ui;

import static org.junit.Assert.assertEquals;

import java.util.List;

import org.junit.Test;

import game.GunState;
import game.GroundGun;
import game.GunSlotsState;

import config.GunType;
import config.AccessoryType;

public class NewAccessoriesTest {
	private static GunState gun(GunType type, AccessoryType... accessories) {
		return new GunState(type, 1, 1, 0, 0, 0, true, List.of(accessories));
	}

	private static void check(String expected, GunState oldGun, GunState newGun, GroundGun asked) {
		GunState other = NewAccessoriesTest.gun(GunType.SNIPER, AccessoryType.AIMING_LINE);
		assertEquals(expected, MatchState.getNewAccessories(new GunSlotsState(new GunState[] {oldGun, other}, 0, 0), new GunSlotsState(new GunState[] {newGun, other}, 0, 0), asked, "Ctrl + scroll").toString());
	}

// ======================================================================================================================================================

	@Test
	public void foundAccessoryIsTold() {
		NewAccessoriesTest.check("[Pistol: Fast Reload]", NewAccessoriesTest.gun(GunType.PISTOL, AccessoryType.AIMING_LINE), NewAccessoriesTest.gun(GunType.PISTOL, AccessoryType.AIMING_LINE, AccessoryType.FAST_RELOAD), null);
		NewAccessoriesTest.check("[]", NewAccessoriesTest.gun(GunType.PISTOL, AccessoryType.AIMING_LINE), NewAccessoriesTest.gun(GunType.PISTOL, AccessoryType.AIMING_LINE), null);
	}

	@Test
	public void onlyTheAccessoriesThatMoveToAnotherGunAreTold() {
		GunState oldGun = NewAccessoriesTest.gun(GunType.PISTOL, AccessoryType.FAST_RELOAD, AccessoryType.BIG_MAGAZINE);
		// The big magazine was already on the SMG, and so was the stabilizer
		GroundGun asked = new GroundGun(1, GunType.SMG, List.of(AccessoryType.BIG_MAGAZINE, AccessoryType.STABILITY), 0, 0);
		NewAccessoriesTest.check("[SMG: Fast Reload]", oldGun, NewAccessoriesTest.gun(GunType.SMG, AccessoryType.FAST_RELOAD, AccessoryType.BIG_MAGAZINE, AccessoryType.STABILITY), asked);
		NewAccessoriesTest.check("[SMG: Fast Reload, SMG: Big Magazine]", oldGun, NewAccessoriesTest.gun(GunType.SMG, AccessoryType.FAST_RELOAD, AccessoryType.BIG_MAGAZINE), new GroundGun(1, GunType.SMG, 0, 0));
	}

	@Test
	public void scopesTellTheirKeys() {
		NewAccessoriesTest.check("[Pistol: Small Scope (Ctrl + scroll)]", NewAccessoriesTest.gun(GunType.PISTOL), NewAccessoriesTest.gun(GunType.PISTOL, AccessoryType.SMALL_SCOPE), null);
	}

	@Test
	public void emptySlotsTellNothing() {
		NewAccessoriesTest.check("[]", null, NewAccessoriesTest.gun(GunType.SMG, AccessoryType.FAST_RELOAD), null);
		NewAccessoriesTest.check("[]", NewAccessoriesTest.gun(GunType.SMG, AccessoryType.FAST_RELOAD), null, null);
	}
}
