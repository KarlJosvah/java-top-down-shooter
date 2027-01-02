package game;

import java.awt.geom.Point2D;

import java.util.Map;
import java.util.List;
import java.util.Random;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.Collections;

import config.MatchConfig;
import config.ThrowableSettings;

// Host side: what each player hears from the others. The place of a hidden noise is already wrong here, so that a modified game cannot know more.
class Noises {
	// A noise of this tick, before knowing who hears it
	private static class Source {
		private final Noise.Kind kind;
		private final Weapon weapon;
		private final int playerId;
		private final double x;
		private final double y;
		// Side of the square to see, to know where it is
		private final double size;
		private final double loudness;

		private Source(Noise.Kind kind, Weapon weapon, int playerId, double x, double y, double size, double loudness) {
			this.kind = kind;
			this.weapon = weapon;
			this.playerId = playerId;
			this.x = x;
			this.y = y;
			this.size = size;
			this.loudness = loudness;
		}
	}

	// What a player knows about the noises of another one
	private static class Area {
		private int number = 0;
		private int lastTick = 0;
		// How far the center is from the real place. It is kept while the other one stays around:
		// with a new one for each noise, their average would be the real place.
		private double errorX = 0;
		private double errorY = 0;
		// Same for the time: how late they are heard. The shots of a gun keep their rhythm.
		private int delayTicks = 0;
		// Where the other one was when it was chosen
		private double startX = 0;
		private double startY = 0;
		// True if the real place was told since then
		private boolean isErrorKnown = true;
	}

	private static class Listener {
		// By player id
		private final Map<Integer, Area> areas = new HashMap<Integer, Area>();
		private int lastNumber = 0;
		// Those that are late wait here
		private final List<Noise> noises = new ArrayList<Noise>();
	}

	private final MatchConfig config;
	private final GridMap map;
	private final Random random;
	// By player id
	private final Map<Integer, Player> players;
	private final Map<Integer, Listener> listeners = new HashMap<Integer, Listener>();
	private int tick = 0;
	private final List<Source> sources = new ArrayList<Source>();
	// Pixels that each player has walked since its last step
	private final Map<Integer, Double> walked = new HashMap<Integer, Double>();

	// players: the ones of the match, always up to date
	Noises(MatchConfig config, GridMap map, Map<Integer, Player> players, Random random) {
		this.config = config;
		this.map = map;
		this.players = players;
		this.random = random;
	}

// ======================================================================================================================================================

	// Created before each input of a player, to compare with what it does then
	static class Before {
		private final boolean isReloading;
		private final int selectedGun;

		Before(Player player) {
			this.isReloading = player.getReloadProgress() >= 0;
			this.selectedGun = player.getSelectedGunSlot();
		}

		// What the player has just done, without its steps
		List<Noise.Kind> findNoises(Player player, boolean isShooting) {
			List<Noise.Kind> result = new ArrayList<Noise.Kind>();
			if(isShooting) {
				result.add(Noise.Kind.SHOT);
			}
			if(player.hasStartedDodge()) {
				result.add(Noise.Kind.DODGE);
			}
			if(player.getSelectedGunSlot() != this.selectedGun) {
				result.add(Noise.Kind.SWITCH);
			}
			if(player.getReloadProgress() >= 0 && !this.isReloading) {
				result.add(Noise.Kind.RELOAD);
			}
			return result;
		}
	}

	static Weapon getWeapon(Noise.Kind kind, Player player) {
		return kind == Noise.Kind.SHOT ? Weapon.get(player.getGunSettings().type) : null;
	}

	// What this input did, for a player who is not dead
	void addPlayer(int id, Player player, Before before, boolean isShooting) {
		for(Noise.Kind kind: before.findNoises(player, isShooting)) {
			Weapon weapon = Noises.getWeapon(kind, player);
			this.addPlayer(kind, weapon, id, player, this.config.getLoudness(kind.name(), weapon == null ? null : weapon.gun));
		}
		double distance = this.walked.getOrDefault(id, 0.0) + player.getWalkedDistance();
		if(distance >= this.config.stepLength.get()) {
			distance = 0;
			this.addPlayer(Noise.Kind.STEP, null, id, player, this.config.stepLoudness.get());
		}
		this.walked.put(id, distance);
	}

	private void addPlayer(Noise.Kind kind, Weapon weapon, int id, Player player, double loudness) {
		this.add(new Source(kind, weapon, id, player.getX(), player.getY(), player.getRadius() * 2, loudness));
	}

	void addBlast(Projectile projectile) {
		ThrowableSettings settings = projectile.getSettings();
		this.add(new Source(Noise.Kind.BLAST, Weapon.get(settings.type), projectile.getThrowerId(), projectile.getX(), projectile.getY(), settings.blastRadius.get() * 2, this.config.blastLoudness.get()));
	}

	// A destructible. playerId: who broke it
	void addBreak(int tileX, int tileY, int playerId) {
		int size = this.map.getTileSize();
		this.add(new Source(Noise.Kind.BREAK, null, playerId, (tileX + 0.5) * size, (tileY + 0.5) * size, size, this.config.breakLoudness.get()));
	}

	private void add(Source source) {
		if(this.config.noises.get() && source.loudness > 0) {
			this.sources.add(source);
		}
	}

// ======================================================================================================================================================

	// Once per tick, after everything else: the players hear them from where they are now
	void tick(int tick) {
		this.tick = tick;
		if(this.sources.isEmpty()) {
			return;
		}
		for(Map.Entry<Integer, Player> entry: this.players.entrySet()) {
			Player player = entry.getValue();
			if(player.getLife().isDead()) {
				continue;
			}
			// Slow to make, and the same one for all the noises
			Sight sight = null;
			for(Source source: this.sources) {
				double distance = Math.hypot(source.x - player.getX(), source.y - player.getY());
				// The own screen of a player already knows what it does, but not when its grenade explodes
				boolean isKnown = source.playerId == entry.getKey() && source.kind.isFromPlayer();
				if(!isKnown && distance <= source.loudness) {
					sight = sight == null ? new Sight(this.config, this.map, player, player.getAngle()) : sight;
					this.tell(this.listeners.computeIfAbsent(entry.getKey(), id -> new Listener()), source, distance, tick, sight, player.isBlind(), source.playerId == entry.getKey());
				}
			}
		}
		this.sources.clear();
	}

	private void tell(Listener listener, Source source, double distance, int tick, Sight sight, boolean isBlind, boolean isOwn) {
		Player maker = source.kind.isFromPlayer() ? this.players.get(source.playerId) : null;
		boolean isHighlighted = maker != null && maker.isHighlighted() && !isBlind;
		boolean isPlaceKnown = isHighlighted || sight.sees(source.x, source.y, source.size);
		// What does not move has its own area, for only one noise
		Area area = source.kind.isFromPlayer() ? listener.areas.computeIfAbsent(source.playerId, id -> new Area()) : new Area();
		if(area.number == 0 || (tick - area.lastTick) * Match.TICK_SECOND > this.config.noiseAreaDuration.get()) {
			area.number = ++listener.lastNumber;
		}
		area.lastTick = tick;
		boolean hasMoved = Math.hypot(source.x - area.startX, source.y - area.startY) > this.config.noiseAreaRadius.get();
		if(hasMoved || area.isErrorKnown && !isPlaceKnown) {
			this.chooseError(area, source, distance);
		}
		area.isErrorKnown = isPlaceKnown;
		listener.noises.add(new Noise(area.number, source.kind, source.weapon, isPlaceKnown ? tick : tick + area.delayTicks, source.x + area.errorX, source.y + area.errorY, isPlaceKnown ? new Point2D.Double(source.x, source.y) : null, isHighlighted, isOwn));
	}

	// More from far away, and anywhere in a circle with the same chance
	private void chooseError(Area area, Source source, double distance) {
		double error = this.config.noiseError.get() * distance / source.loudness * Math.sqrt(this.random.nextDouble());
		double angle = this.random.nextDouble() * Math.PI * 2;
		area.errorX = Math.cos(angle) * error;
		area.errorY = Math.sin(angle) * error;
		area.delayTicks = (int) Math.round(this.random.nextDouble() * this.config.noiseDelay.get() * Match.TICK_SPEED);
		area.startX = source.x;
		area.startY = source.y;
	}

	void removePlayer(int id) {
		this.walked.remove(id);
		this.listeners.remove(id);
		this.listeners.values().forEach(listener -> listener.areas.remove(id));
	}

	// Those that were not told to this player yet, once it is time to hear them
	List<Noise> take(int id) {
		Listener listener = this.listeners.get(id);
		if(listener == null || listener.noises.isEmpty()) {
			return Collections.emptyList();
		}
		List<Noise> result = new ArrayList<Noise>();
		for(Noise noise: listener.noises) {
			if(noise.tick <= this.tick) {
				result.add(noise);
			}
		}
		listener.noises.removeAll(result);
		return result;
	}
}
