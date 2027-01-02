package game;

import java.util.Map;
import java.util.List;
import java.util.Random;
import java.util.EnumMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;

import config.GunType;
import config.EffectType;
import config.MatchConfig;
import config.AccessoryType;
import config.ThrowableType;

// Host side: everything that lies on the map
class GroundItems {
	// Around their center, in pixels
	static final double RADIUS = 25;

	private static class Entry {
		private GroundItem item;
		// Only for a gun
		private GunState gun = null;
		// Only for a batch: number of bullets of each category
		private Map<GunType, Integer> ammo = null;
		// The player who dropped it, until it goes away: it must not take it again at once. Else null.
		private Player dropper = null;
		private double secondsLeft;

		private Entry(GroundItem item, double secondsLeft) {
			this.item = item;
			this.secondsLeft = secondsLeft;
		}
	}

	// Something that can be found, and how often
	private static class Drop {
		private final double weight;
		private final Runnable adding;

		private Drop(double weight, Runnable adding) {
			this.weight = weight;
			this.adding = adding;
		}
	}

	private final MatchConfig config;
	private final Random random;
	private final boolean isTraining;
	private final Map<Integer, Entry> entries = new LinkedHashMap<Integer, Entry>();
	private int lastId = 0;

	// isTraining: what is dropped there can be taken again in the equipment area, so it has its own lifetimes
	GroundItems(MatchConfig config, Random random, boolean isTraining) {
		this.config = config;
		this.random = random;
		this.isTraining = isTraining;
	}

// ======================================================================================================================================================

	void tick(double elapsedSecond, Collection<Player> players) {
		this.entries.values().forEach(entry -> entry.secondsLeft -= elapsedSecond);
		this.entries.values().removeIf(entry -> entry.secondsLeft <= 0);
		this.entries.values().removeIf(entry -> this.collect(entry, players));
	}

	// Returns true if nothing is left. The closest player first: what it cannot use stays for the others.
	private boolean collect(Entry entry, Collection<Player> players) {
		if(entry.gun != null) {
			return false;
		}
		double distance = (entry.ammo != null ? this.config.ammoCollectDistance : this.config.dropsCollectDistance).get();
		List<Player> near = new ArrayList<Player>(players);
		near.removeIf(player -> player.getLife().isDead() || GroundItems.getDistance(entry.item, player) > distance);
		if(entry.dropper != null && !near.remove(entry.dropper)) {
			entry.dropper = null;
		}
		near.sort(Comparator.comparingDouble(player -> GroundItems.getDistance(entry.item, player)));
		if(entry.item instanceof GroundAccessory) {
			return this.collectAccessory(entry, near);
		}
		if(entry.item instanceof GroundEffect) {
			GroundEffect effect = (GroundEffect) entry.item;
			return near.stream().anyMatch(player -> effect.isStored ? player.store(effect.type) : player.start(effect.type, 0));
		}
		if(entry.item instanceof GroundThrowable) {
			return near.stream().anyMatch(player -> player.addThrowable(((GroundThrowable) entry.item).type));
		}
		if(entry.ammo == null) {
			return near.stream().anyMatch(player -> player.use(((GroundPickup) entry.item).type));
		}
		int oldSize = entry.ammo.size();
		for(Player player: near) {
			entry.ammo.entrySet().removeIf(ammo -> player.addAmmo(ammo.getKey(), ammo.getValue()));
		}
		if(!entry.ammo.isEmpty() && entry.ammo.size() < oldSize) {
			entry.item = new GroundAmmo(entry.item.id, new ArrayList<GunType>(entry.ammo.keySet()), entry.item.x, entry.item.y);
		}
		return entry.ammo.isEmpty();
	}

	// Returns true if nothing is left. A scope can be replaced by a weaker one.
	private boolean collectAccessory(Entry entry, List<Player> players) {
		AccessoryType type = ((GroundAccessory) entry.item).type;
		for(Player player: players) {
			AccessoryType left = player.addAccessory(type);
			if(left == null) {
				return true;
			}
			if(left != type) {
				entry.item = new GroundAccessory(entry.item.id, left, entry.item.x, entry.item.y);
				return false;
			}
		}
		return false;
	}

	// In seconds
	private double getLifetime(GroundItem item) {
		if(!this.isTraining) {
			return this.config.dropsLifetime.get();
		}
		if(item instanceof GroundGun) {
			return this.config.trainingGunLifetime.get();
		}
		if(item instanceof GroundAmmo) {
			return this.config.trainingAmmoLifetime.get();
		}
		if(item instanceof GroundAccessory) {
			return this.config.trainingAccessoryLifetime.get();
		}
		return (item instanceof GroundThrowable ? this.config.trainingThrowableLifetime : this.config.trainingEffectLifetime).get();
	}

	private Entry add(GroundItem item) {
		Entry result = new Entry(item, this.getLifetime(item));
		this.entries.put(item.id, result);
		return result;
	}

	void addGun(GunState gun, double x, double y) {
		this.add(new GroundGun(++this.lastId, gun.type, gun.accessories, x, y)).gun = gun;
	}

	// ammo: number of bullets of each category
	void addAmmo(Map<GunType, Integer> ammo, double x, double y) {
		// Always in the same order, also after a part is collected
		Map<GunType, Integer> sorted = new EnumMap<GunType, Integer>(ammo);
		this.add(new GroundAmmo(++this.lastId, new ArrayList<GunType>(sorted.keySet()), x, y)).ammo = sorted;
	}

	void addPickup(PickupType type, double x, double y) {
		this.add(new GroundPickup(++this.lastId, type, x, y));
	}

	void addAccessory(AccessoryType type, double x, double y) {
		this.addAccessory(type, x, y, null);
	}

	// dropper: null if it does not come from a player
	void addAccessory(AccessoryType type, double x, double y, Player dropper) {
		this.add(new GroundAccessory(++this.lastId, type, x, y)).dropper = dropper;
	}

	void addEffect(EffectType type, double x, double y) {
		this.add(new GroundEffect(++this.lastId, type, false, x, y));
	}

	// The one to throw. dropper: null if it does not come from a player
	void addStoredEffect(EffectType type, double x, double y, Player dropper) {
		this.add(new GroundEffect(++this.lastId, type, true, x, y)).dropper = dropper;
	}

	// dropper: null if it does not come from a player
	void addThrowable(ThrowableType type, double x, double y, Player dropper) {
		this.add(new GroundThrowable(++this.lastId, type, x, y)).dropper = dropper;
	}

	// What a dead player leaves: its guns, empty, a part of all its ammo together, and some of its stored bonuses and maluses
	void addLoot(Player player) {
		List<GunState> guns = new ArrayList<GunState>();
		Map<GunType, Integer> ammo = new EnumMap<GunType, Integer>(GunType.class);
		GunSlotsState slots = player.getGunSlots();
		for(int i = 0; i < slots.getNbSlots(); i++) {
			GunState gun = slots.getGun(i);
			if(gun == null) {
				continue;
			}
			if(this.config.deathDropGuns.get()) {
				guns.add(this.config.deathDropAccessories.get() ? gun.withoutAmmo() : gun.withoutAmmo().withAccessories(Collections.emptySet()));
			}
			// Two guns of the same category have the same reserve
			ammo.merge(gun.type, gun.magazine + (ammo.containsKey(gun.type) ? 0 : gun.ammo), Integer::sum);
		}
		ammo.replaceAll((type, nbBullets) -> (int) Math.round(nbBullets * this.config.deathAmmoPercentage.get() / 100));
		ammo.values().removeIf(nbBullets -> nbBullets == 0);
		// One above the other, where the player was: never in a wall
		int number = guns.size() + (ammo.isEmpty() ? 0 : 1);
		double space = player.getRadius() * 0.9;
		double y = player.getY() - space * (number - 1) / 2;
		for(GunState gun: guns) {
			this.addGun(gun, player.getX(), y);
			y += space;
		}
		if(!ammo.isEmpty()) {
			this.addAmmo(ammo, player.getX(), y);
		}
		this.addThrown(player);
	}

	// What could be thrown, side by side
	private void addThrown(Player player) {
		ThrowableSlotsState slots = player.getThrowables();
		List<ThrowableType> types = new ArrayList<ThrowableType>();
		for(int i = 0; this.config.deathDropThrowables.get() && i < slots.getNbSlots(); i++) {
			types.addAll(Collections.nCopies(slots.getCount(i), slots.getType(i)));
		}
		List<EffectType> effects = new ArrayList<EffectType>();
		for(int i = 0; i < slots.getNbEffectSlots(); i++) {
			if(slots.getEffect(i) != null) {
				effects.add(slots.getEffect(i));
			}
		}
		Collections.shuffle(effects, this.random);
		effects = effects.subList(0, Math.min(effects.size(), this.config.deathEffectCount.get()));
		int number = types.size() + effects.size();
		double space = player.getRadius() * 1.6 / Math.max(2, number);
		double x = player.getX() - space * (number - 1) / 2;
		for(ThrowableType type: types) {
			this.addThrowable(type, x, player.getY(), null);
			x += space;
		}
		for(EffectType type: effects) {
			this.addStoredEffect(type, x, player.getY(), null);
			x += space;
		}
	}

	// What a destroyed destructible leaves. x and y: its center, breaker: who did it, or null
	void addDrops(double x, double y, Player breaker) {
		double gunFactor = breaker != null && GroundItems.hasOnlyPistols(breaker) ? this.config.dropsGunFactor.get() : 1;
		int minimum = this.config.dropsMin.get();
		int number = minimum + this.random.nextInt(this.config.dropsMax.get() - minimum + 1);
		// Around the center, but still in its tile: the tiles beside it can be walls
		double distance = number == 1 ? 0 : this.config.tileSize.get() / 4.0;
		for(int i = 0; i < number; i++) {
			// The first one at the top: the guns are wide
			double angle = Math.PI * 2 * i / number - Math.PI / 2;
			this.addDrop(x + Math.cos(angle) * distance, y + Math.sin(angle) * distance, gunFactor);
		}
	}

	// Also true without any gun
	private static boolean hasOnlyPistols(Player player) {
		GunSlotsState slots = player.getGunSlots();
		for(int i = 0; i < slots.getNbSlots(); i++) {
			if(slots.getGun(i) != null && slots.getGun(i).type != GunType.PISTOL) {
				return false;
			}
		}
		return true;
	}

	// The chance of each item is its weight, compared to the total of all of them. Without any weight, nothing is dropped.
	// gunFactor: how many times more often it is a gun
	private void addDrop(double x, double y, double gunFactor) {
		List<Drop> drops = new ArrayList<Drop>();
		for(GunType type: GunType.values()) {
			drops.add(new Drop(this.config.getGun(type).dropWeight.get() * gunFactor, () -> this.addGun(new Gun(this.config, type).createNewState(), x, y)));
		}
		List<GunType> ammoTypes = this.getAmmoTypes();
		if(!ammoTypes.isEmpty()) {
			drops.add(new Drop(this.config.dropsAmmoWeight.get(), () -> this.addAmmo(this.createBatch(ammoTypes), x, y)));
		}
		for(AccessoryType type: AccessoryType.values()) {
			drops.add(new Drop(this.config.getAccessory(type).dropWeight.get(), () -> this.addAccessory(type, x, y)));
		}
		for(EffectType type: EffectType.values()) {
			drops.add(new Drop(this.config.getEffect(type).instantDropWeight.get(), () -> this.addEffect(type, x, y)));
			drops.add(new Drop(this.config.getEffect(type).storedDropWeight.get(), () -> this.addStoredEffect(type, x, y, null)));
		}
		for(ThrowableType type: ThrowableType.values()) {
			drops.add(new Drop(this.config.getThrowable(type).dropWeight.get(), () -> this.addThrowable(type, x, y, null)));
		}
		drops.add(new Drop(this.config.dropsHealWeight.get(), () -> this.addPickup(PickupType.HEAL, x, y)));
		drops.add(new Drop(this.config.dropsShieldWeight.get(), () -> this.addPickup(PickupType.SHIELD, x, y)));
		drops.add(new Drop(this.config.dropsUnbreakableShieldWeight.get(), () -> this.addPickup(PickupType.UNBREAKABLE_SHIELD, x, y)));

		double left = this.random.nextDouble() * drops.stream().mapToDouble(drop -> drop.weight).sum();
		for(Drop drop: drops) {
			left -= drop.weight;
			if(left < 0) {
				drop.adding.run();
				return;
			}
		}
	}

	// Only for the guns that a player can have
	private List<GunType> getAmmoTypes() {
		List<GunType> result = new ArrayList<GunType>();
		for(GunType type: GunType.values()) {
			boolean isFound = this.config.getGun(type).dropWeight.get() > 0 || type == this.config.startingGun.get();
			if(isFound && this.config.getGun(type).ammoPerBatch.get() > 0) {
				result.add(type);
			}
		}
		return result;
	}

	private Map<GunType, Integer> createBatch(List<GunType> types) {
		int minimum = this.config.ammoCategoriesMin.get();
		int number = minimum + this.random.nextInt(this.config.ammoCategoriesMax.get() - minimum + 1);
		Collections.shuffle(types, this.random);
		Map<GunType, Integer> result = new EnumMap<GunType, Integer>(GunType.class);
		for(GunType type: types.subList(0, Math.min(number, types.size()))) {
			result.put(type, this.config.getGun(type).ammoPerBatch.get());
		}
		return result;
	}

	// Does nothing if it is not a gun, if another player was faster, or if it is too far
	void pickUp(int id, Player player) {
		Entry entry = this.entries.get(id);
		// The player has moved a bit since its choice
		if(entry == null || entry.gun == null || GroundItems.getDistance(entry.item, player) > this.config.pickupDistance.get() + player.getRadius()) {
			return;
		}
		GunState left = player.pickUp(entry.gun);
		if(left != null && left.type == entry.gun.type && !this.config.sameGunTwice.get()) {
			entry.gun = left;
			if(!left.accessories.equals(((GroundGun) entry.item).accessories)) {
				entry.item = new GroundGun(id, left.type, left.accessories, entry.item.x, entry.item.y);
			}
			return;
		}
		this.entries.remove(id);
		if(left != null) {
			this.addReplaced(left, player);
		}
	}

	// The gun, then under it the accessories that did not go on the new one. All where the player is: never in a wall.
	private void addReplaced(GunState gun, Player player) {
		double distance = gun.accessories.isEmpty() ? 0 : player.getRadius() / 2;
		this.addGun(gun.withAccessories(Collections.emptySet()), player.getX(), player.getY() - distance);
		double space = player.getRadius() * 1.6 / Math.max(2, gun.accessories.size());
		double x = player.getX() - space * (gun.accessories.size() - 1) / 2;
		for(AccessoryType type: gun.accessories) {
			this.addAccessory(type, x, player.getY() + distance);
			x += space;
		}
	}

// ======================================================================================================================================================

	static double getDistance(GroundItem item, Player player) {
		return Math.hypot(item.x - player.getX(), item.y - player.getY());
	}

	List<GroundItem> getAll() {
		List<GroundItem> result = new ArrayList<GroundItem>();
		this.entries.values().forEach(entry -> result.add(entry.item));
		return result;
	}

	// True if an item touches this tile
	boolean isOn(int tileX, int tileY, int tileSize) {
		for(Entry entry: this.entries.values()) {
			double toX = entry.item.x - Math.max(tileX * tileSize, Math.min(entry.item.x, (tileX + 1) * tileSize));
			double toY = entry.item.y - Math.max(tileY * tileSize, Math.min(entry.item.y, (tileY + 1) * tileSize));
			if(Math.hypot(toX, toY) < GroundItems.RADIUS) {
				return true;
			}
		}
		return false;
	}
}
