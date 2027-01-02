package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;

import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.Random;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.junit.Before;
import org.junit.Test;

import config.GunType;
import config.MatchConfig;
import config.EffectType;
import config.AccessoryType;
import config.ThrowableType;

public class DropsTest {
	private final MatchConfig config = new MatchConfig();
	private Match match;
	private int inputNumber = 0;

	@Before
	public void createMatch() {
		this.config.save(this.config.wallDensity, 0.0);
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		this.config.save(this.config.destructiblesMaximumDensity, 0.0);
		// The deaths have their own tests
		this.config.save(this.config.deathDropGuns, false);
		this.config.save(this.config.deathAmmoPercentage, 0.0);
		this.config.save(this.config.pistol.spread, 0.0);
		this.match = new Match(this.config, MapSize.SMALL, 3);
		this.match.addPlayer(1);
		this.place(1, 600, 600);
	}

	private Player place(int id, double x, double y) {
		Player player = this.match.getPlayer(id);
		PlayerState old = player.getState();
		player.setState(new PlayerState(x, y, 0, 0, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0));
		player.setOldPosition(x, y);
		return player;
	}

	private int getAmmo(int id, int slot) {
		return this.match.getPlayer(id).getGunSlots().getGun(slot).ammo;
	}

	// Like "[SMG, SHOTGUN]"
	private String getGround() {
		return this.match.getGroundItems().getAll().stream().map(item -> ((GroundAmmo) item).types.toString()).collect(Collectors.joining(" "));
	}

	private GroundItems drop(int nbBoxes) {
		GroundItems result = new GroundItems(this.config, new Random(1), false);
		for(int i = 0; i < nbBoxes; i++) {
			result.addDrops(100, 100, null);
		}
		return result;
	}

// ======================================================================================================================================================

	@Test
	public void dropsFollowTheirWeights() {
		this.config.save(this.config.sniper.dropWeight, 0.0);
		List<GroundItem> items = this.drop(20000).getAll();
		// 1 or 2 for each box
		assertEquals(30000, items.size(), 400);
		Map<GunType, Integer> guns = new EnumMap<GunType, Integer>(GunType.class);
		items.stream().filter(item -> item instanceof GroundGun).forEach(item -> guns.merge(((GroundGun) item).type, 1, Integer::sum));
		// The guns have 82 together, the ammo 110, the heals 50, the shields 35, the unbreakable ones 10 the accessories 66, the bonuses 52 and the maluses 30
		assertEquals(items.size() * 82 / 526.0, guns.values().stream().mapToInt(number -> number).sum(), 400);
		assertEquals(items.size() * 20 / 526.0, guns.get(GunType.SMG), 250);
		assertEquals(items.size() * 8 / 526.0, guns.get(GunType.MACHINE_GUN), 200);
		assertEquals(null, guns.get(GunType.SNIPER));
		Map<PickupType, Integer> pickups = new EnumMap<PickupType, Integer>(PickupType.class);
		items.stream().filter(item -> item instanceof GroundPickup).forEach(item -> pickups.merge(((GroundPickup) item).type, 1, Integer::sum));
		assertEquals(items.size() * 50 / 526.0, pickups.get(PickupType.HEAL), 300);
		assertEquals(items.size() * 35 / 526.0, pickups.get(PickupType.SHIELD), 250);
		for(AccessoryType type: AccessoryType.values()) {
			assertEquals(items.size() * this.config.getAccessory(type).dropWeight.get() / 526.0, items.stream().filter(item -> item instanceof GroundAccessory && ((GroundAccessory) item).type == type).count(), 170);
		}
		for(EffectType type: EffectType.values()) {
			assertEquals(items.size() * this.config.getEffect(type).instantDropWeight.get() / 526.0, items.stream().filter(item -> item instanceof GroundEffect && !((GroundEffect) item).isStored && ((GroundEffect) item).type == type).count(), 170);
			assertEquals(items.size() * this.config.getEffect(type).storedDropWeight.get() / 526.0, items.stream().filter(item -> item instanceof GroundEffect && ((GroundEffect) item).isStored && ((GroundEffect) item).type == type).count(), 170);
		}
		for(ThrowableType type: ThrowableType.values()) {
			assertEquals(items.size() * this.config.getThrowable(type).dropWeight.get() / 526.0, items.stream().filter(item -> item instanceof GroundThrowable && ((GroundThrowable) item).type == type).count(), 170);
		}
		assertEquals(items.size() * 10 / 526.0, pickups.get(PickupType.UNBREAKABLE_SHIELD), 150);
	}

	private double getGunRatio(Player breaker) {
		GroundItems items = new GroundItems(this.config, new Random(1), false);
		for(int i = 0; i < 20000; i++) {
			items.addDrops(100, 100, breaker);
		}
		return (double) items.getAll().stream().filter(item -> item instanceof GroundGun).count() / items.getAll().size();
	}

	@Test
	public void thoseWhoOnlyHavePistolsFindMoreGuns() {
		Player player = Match.createPlayer(this.config, 100, 100);
		assertEquals(88 / 532.0, this.getGunRatio(null), 0.01);
		assertEquals(88 * 2.5 / (88 * 2.5 + 444), this.getGunRatio(player), 0.01);
		player.pickUp(new GunState(GunType.SMG, 1, 1, 0, 0, 0, true));
		assertEquals(88 / 532.0, this.getGunRatio(player), 0.01);
	}

	@Test
	public void batchesHaveTwoOrThreeCategoriesThatCanBeFound() {
		this.config.save(this.config.sniper.dropWeight, 0.0);
		// Everyone starts with it
		this.config.save(this.config.pistol.dropWeight, 0.0);
		this.config.save(this.config.shotgun.ammoPerBatch, 0);
		Map<Integer, Integer> sizes = new TreeMap<Integer, Integer>();
		Set<GunType> found = new HashSet<GunType>();
		for(GroundItem item: this.drop(5000).getAll()) {
			if(item instanceof GroundAmmo) {
				List<GunType> types = ((GroundAmmo) item).types;
				sizes.merge(types.size(), 1, Integer::sum);
				found.addAll(types);
				assertEquals(types.size(), new HashSet<GunType>(types).size());
			}
		}
		assertEquals(Set.of(2, 3), sizes.keySet());
		assertEquals(sizes.get(2), sizes.get(3), 250);
		assertEquals(Set.of(GunType.PISTOL, GunType.ASSAULT_RIFLE, GunType.SMG, GunType.MARKSMAN_RIFLE, GunType.MACHINE_GUN), found);
	}

	@Test
	public void extremeSettingsWork() {
		for(EffectType type: EffectType.values()) {
			this.config.save(this.config.getEffect(type).instantDropWeight, 0.0);
			this.config.save(this.config.getEffect(type).storedDropWeight, 0.0);
		}
		for(AccessoryType type: AccessoryType.values()) {
			this.config.save(this.config.getAccessory(type).dropWeight, 0.0);
		}
		for(ThrowableType type: ThrowableType.values()) {
			this.config.save(this.config.getThrowable(type).dropWeight, 0.0);
		}
		this.config.save(this.config.dropsHealWeight, 0.0);
		this.config.save(this.config.dropsShieldWeight, 0.0);
		this.config.save(this.config.dropsUnbreakableShieldWeight, 0.0);
		this.config.save(this.config.ammoCategoriesMax, 20);
		this.config.save(this.config.ammoCategoriesMin, 20);
		for(GunType type: GunType.values()) {
			this.config.save(this.config.getGun(type).dropWeight, type == GunType.SMG ? 0.001 : 0.0);
		}
		assertTrue(this.drop(100).getAll().stream().allMatch(item -> ((GroundAmmo) item).types.equals(List.of(GunType.PISTOL, GunType.SMG))));
		this.config.save(this.config.dropsAmmoWeight, 0.0);
		assertTrue(this.drop(100).getAll().stream().allMatch(item -> item instanceof GroundGun));
		this.config.save(this.config.smg.dropWeight, 0.0);
		assertEquals(0, this.drop(100).getAll().size());
		this.config.save(this.config.smg.dropWeight, 1.0);
		this.config.save(this.config.dropsMin, 0);
		this.config.save(this.config.dropsMax, 0);
		assertEquals(0, this.drop(100).getAll().size());
	}

	@Test
	public void dropsOfABoxAreApartInsideItsTile() {
		this.config.save(this.config.dropsMax, 5);
		this.config.save(this.config.dropsMin, 5);
		List<GroundItem> items = this.drop(1).getAll();
		assertEquals(5, items.size());
		for(GroundItem item: items) {
			assertEquals(10, Math.hypot(item.x - 100, item.y - 100), 1E-9);
			assertEquals(1, items.stream().filter(other -> Math.hypot(item.x - other.x, item.y - other.y) < 5).count());
		}
	}

	@Test
	public void destroyedBoxLeavesItsDrops() {
		this.config.save(this.config.dropsMin, 2);
		this.config.save(this.config.pistol.damage, 1000);
		int size = this.match.getMap().getTileSize();
		this.place(1, 10.5 * size, 10.5 * size);
		assertTrue(this.match.getMap().setDestructible(13, 10, 75));
		for(int i = 0; i < 30; i++) {
			this.match.tickPlayer(1, ++this.inputNumber, new PlayerInput(0, 0, 0, false, i == 0, false));
			this.match.tick();
		}
		List<GroundItem> items = this.match.getGroundItems().getAll();
		assertEquals(2, items.size());
		assertEquals(13.5 * size, items.get(0).x, 1E-9);
		assertEquals(10.5 * size - 10, items.get(0).y, 1E-9);
		assertEquals(10.5 * size + 10, items.get(1).y, 1E-9);
	}

	@Test
	public void onlyTheAmmoOfHeldGunsIsCollected() {
		this.match.getPlayer(1).pickUp(new GunState(GunType.SMG, 5, 10, 0, 0, 0, true));
		this.match.getGroundItems().addAmmo(Map.of(GunType.PISTOL, 24, GunType.SMG, 30, GunType.SNIPER, 5), 639, 600);
		GroundItem before = this.match.getGroundItems().getAll().get(0);
		assertEquals("[PISTOL, SMG, SNIPER]", this.getGround());
		this.match.tick();
		assertEquals(84, this.getAmmo(1, 0));
		assertEquals(40, this.getAmmo(1, 1));
		assertEquals("[SNIPER]", this.getGround());
		// The players are told that it has changed
		assertTrue(!before.equals(this.match.getGroundItems().getAll().get(0)));
		assertEquals(before.id, this.match.getGroundItems().getAll().get(0).id);
		// Only once
		this.match.tick();
		assertEquals(84, this.getAmmo(1, 0));
	}

	@Test
	public void emptyBatchDisappears() {
		this.match.getGroundItems().addAmmo(Map.of(GunType.PISTOL, 24), 600, 600);
		this.match.tick();
		assertEquals("", this.getGround());
	}

	@Test
	public void farDeadOrUnarmedPlayersCollectNothing() {
		this.match.getGroundItems().addAmmo(Map.of(GunType.PISTOL, 24), 641, 600);
		this.match.tick();
		assertEquals("[PISTOL]", this.getGround());
		this.place(1, 641, 600);
		// Unarmed. Its own pistol falls there too.
		this.match.tickPlayer(1, ++this.inputNumber, new PlayerInput(0, 0, 0, false, false, false, false, true, 0));
		this.match.tick();
		assertEquals(2, this.match.getGroundItems().getAll().size());

		this.createMatch();
		this.config.save(this.config.spawnImmunity, 0.0);
		this.match = new Match(this.config, MapSize.SMALL, 3);
		this.match.addPlayer(1);
		this.place(1, 600, 600);
		this.match.hit(1, 1, 1, 10000, 0, 0, null);
		assertTrue(this.match.getPlayer(1).getLife().isDead());
		this.match.getGroundItems().addAmmo(Map.of(GunType.PISTOL, 24), 600, 600);
		this.match.tick();
		assertEquals("[PISTOL]", this.getGround());
	}

	@Test
	public void closestPlayerIsServedFirstAndTheOthersGetTheRest() {
		this.match.addPlayer(2);
		this.place(1, 570, 600);
		this.place(2, 620, 600);
		this.match.getPlayer(1).pickUp(new GunState(GunType.SMG, 5, 10, 0, 0, 0, true));
		this.match.getGroundItems().addAmmo(Map.of(GunType.PISTOL, 24, GunType.SMG, 30), 600, 600);
		this.match.tick();
		assertEquals(60, this.getAmmo(1, 0));
		assertEquals(84, this.getAmmo(2, 0));
		assertEquals(40, this.getAmmo(1, 1));
		assertEquals("", this.getGround());
	}

	@Test
	public void ammoCannotBePickedUpLikeAGun() {
		this.match.getGroundItems().addAmmo(Map.of(GunType.SMG, 30), 600, 600);
		int id = this.match.getGroundItems().getAll().get(0).id;
		this.match.tickPlayer(1, ++this.inputNumber, new PlayerInput(0, 0, 0, false, false, false, false, false, id));
		assertEquals(null, this.match.getPlayer(1).getGunSlots().getGun(1));
		assertEquals("[SMG]", this.getGround());
	}

	@Test
	public void ammoIsOnlyKnownInView() {
		// The player looks to the right. Both are out of the small circle
		this.match.getGroundItems().addAmmo(Map.of(GunType.SMG, 30), 900, 600);
		this.match.getGroundItems().addAmmo(Map.of(GunType.SHOTGUN, 8), 400, 600);
		List<GroundItem> known = this.match.createSnapshot(1, 0, null).getGroundItems();
		assertEquals(1, known.size());
		assertEquals(900, known.get(0).x, 0);
	}
}
