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
import config.MatchConfig;

// Host side: the guns and the ammo that lie on the map
class GroundItems {
	// Around their center, in pixels
	static final double RADIUS = 25;

	private static class Entry {
		private GroundItem item;
		// Only for a gun
		private GunState gun = null;
		// Only for a batch: number of bullets of each category
		private Map<GunType, Integer> ammo = null;
		private double secondsLeft;

		private Entry(GroundItem item, double secondsLeft) {
			this.item = item;
			this.secondsLeft = secondsLeft;
		}
	}

	private final MatchConfig config;
	private final Random random;
	private final Map<Integer, Entry> entries = new LinkedHashMap<Integer, Entry>();
	private int lastId = 0;

	GroundItems(MatchConfig config, Random random) {
		this.config = config;
		this.random = random;
	}

// ======================================================================================================================================================

	void tick(double elapsedSecond, Collection<Player> players) {
		this.entries.values().forEach(entry -> entry.secondsLeft -= elapsedSecond);
		this.entries.values().removeIf(entry -> entry.secondsLeft <= 0);
		for(Entry entry: this.entries.values()) {
			if(entry.ammo != null) {
				this.collect(entry, players);
			}
		}
		this.entries.values().removeIf(entry -> entry.ammo != null && entry.ammo.isEmpty());
	}

	// The closest player first. What it cannot use stays for the others.
	private void collect(Entry entry, Collection<Player> players) {
		List<Player> near = new ArrayList<Player>(players);
		near.removeIf(player -> player.getLife().isDead() || GroundItems.getDistance(entry.item, player) > this.config.ammoCollectDistance.get());
		near.sort(Comparator.comparingDouble(player -> GroundItems.getDistance(entry.item, player)));
		int oldSize = entry.ammo.size();
		for(Player player: near) {
			entry.ammo.entrySet().removeIf(ammo -> player.addAmmo(ammo.getKey(), ammo.getValue()));
		}
		if(!entry.ammo.isEmpty() && entry.ammo.size() < oldSize) {
			entry.item = new GroundAmmo(entry.item.id, new ArrayList<GunType>(entry.ammo.keySet()), entry.item.x, entry.item.y);
		}
	}

	private Entry add(GroundItem item) {
		Entry result = new Entry(item, this.config.dropsLifetime.get());
		this.entries.put(item.id, result);
		return result;
	}

	void addGun(GunState gun, double x, double y) {
		this.add(new GroundGun(++this.lastId, gun.type, x, y)).gun = gun;
	}

	// ammo: number of bullets of each category
	void addAmmo(Map<GunType, Integer> ammo, double x, double y) {
		// Always in the same order, also after a part is collected
		Map<GunType, Integer> sorted = new EnumMap<GunType, Integer>(ammo);
		this.add(new GroundAmmo(++this.lastId, new ArrayList<GunType>(sorted.keySet()), x, y)).ammo = sorted;
	}

	// What a destroyed destructible leaves. x and y: its center
	void addDrops(double x, double y) {
		int minimum = this.config.dropsMin.get();
		int number = minimum + this.random.nextInt(this.config.dropsMax.get() - minimum + 1);
		// Around the center, but still in its tile: the tiles beside it can be walls
		double distance = number == 1 ? 0 : this.config.tileSize.get() / 4.0;
		for(int i = 0; i < number; i++) {
			// The first one at the top: the guns are wide
			double angle = Math.PI * 2 * i / number - Math.PI / 2;
			this.addDrop(x + Math.cos(angle) * distance, y + Math.sin(angle) * distance);
		}
	}

	// The chance of each item is its weight, compared to the total of all of them
	// TODO Phase 5: also the heals, shields and accessories
	private void addDrop(double x, double y) {
		List<GunType> ammoTypes = this.getAmmoTypes();
		double ammoWeight = ammoTypes.isEmpty() ? 0 : this.config.dropsAmmoWeight.get();
		double total = ammoWeight;
		for(GunType type: GunType.values()) {
			total += this.config.getGun(type).dropWeight.get();
		}
		double left = this.random.nextDouble() * total;
		for(GunType type: GunType.values()) {
			left -= this.config.getGun(type).dropWeight.get();
			if(left < 0) {
				this.addGun(new Gun(this.config.getGun(type)).createNewState(), x, y);
				return;
			}
		}
		// Without any weight, nothing is dropped
		if(ammoWeight > 0) {
			this.addAmmo(this.createBatch(ammoTypes), x, y);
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
		if(left != null && left.type == entry.gun.type) {
			entry.gun = left;
			return;
		}
		this.entries.remove(id);
		if(left != null) {
			this.addGun(left, player.getX(), player.getY());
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
