package game;

import java.util.Map;
import java.util.List;
import java.util.Random;
import java.util.ArrayList;
import java.util.LinkedHashMap;

import config.GunType;
import config.MatchConfig;

// Host side: the guns that lie on the map
class GroundGuns {
	// Around their center, in pixels
	static final double RADIUS = 25;

	private static class Entry {
		private final GroundGun gun;
		private GunState state;
		private double secondsLeft;

		private Entry(GroundGun gun, GunState state, double secondsLeft) {
			this.gun = gun;
			this.state = state;
			this.secondsLeft = secondsLeft;
		}
	}

	private final MatchConfig config;
	private final Random random;
	private final Map<Integer, Entry> entries = new LinkedHashMap<Integer, Entry>();
	private int lastId = 0;

	GroundGuns(MatchConfig config, Random random) {
		this.config = config;
		this.random = random;
	}

// ======================================================================================================================================================

	void tick(double elapsedSecond) {
		this.entries.values().forEach(entry -> entry.secondsLeft -= elapsedSecond);
		this.entries.values().removeIf(entry -> entry.secondsLeft <= 0);
	}

	void add(GunState state, double x, double y) {
		this.lastId++;
		this.entries.put(this.lastId, new Entry(new GroundGun(this.lastId, state.type, x, y), state, this.config.dropsLifetime.get()));
	}

	// Sometimes, when a destructible is destroyed there
	// TODO Phase 5: use the weights of all the kinds of items instead of this chance
	void addRandom(double x, double y) {
		if(this.random.nextDouble() * 100 >= this.config.dropsGunChance.get()) {
			return;
		}
		double total = 0;
		for(GunType type: GunType.values()) {
			total += this.config.getGun(type).dropWeight.get();
		}
		double left = this.random.nextDouble() * total;
		for(GunType type: GunType.values()) {
			left -= this.config.getGun(type).dropWeight.get();
			if(left < 0) {
				this.add(new Gun(this.config.getGun(type)).createNewState(), x, y);
				return;
			}
		}
	}

	// Does nothing if another player was faster, or if it is too far
	void pickUp(int id, Player player) {
		Entry entry = this.entries.get(id);
		// The player has moved a bit since its choice
		if(entry == null || GroundGuns.getDistance(entry.gun, player) > this.config.pickupDistance.get() + player.getRadius()) {
			return;
		}
		GunState left = player.pickUp(entry.state);
		if(left != null && left.type == entry.gun.type) {
			entry.state = left;
			return;
		}
		this.entries.remove(id);
		if(left != null) {
			this.add(left, player.getX(), player.getY());
		}
	}

// ======================================================================================================================================================

	static double getDistance(GroundGun gun, Player player) {
		return Math.hypot(gun.x - player.getX(), gun.y - player.getY());
	}

	List<GroundGun> getAll() {
		List<GroundGun> result = new ArrayList<GroundGun>();
		this.entries.values().forEach(entry -> result.add(entry.gun));
		return result;
	}

	// True if a gun touches this tile
	boolean isOn(int tileX, int tileY, int tileSize) {
		for(Entry entry: this.entries.values()) {
			double toX = entry.gun.x - Math.max(tileX * tileSize, Math.min(entry.gun.x, (tileX + 1) * tileSize));
			double toY = entry.gun.y - Math.max(tileY * tileSize, Math.min(entry.gun.y, (tileY + 1) * tileSize));
			if(Math.hypot(toX, toY) < GroundGuns.RADIUS) {
				return true;
			}
		}
		return false;
	}
}
