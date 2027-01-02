package game;

import java.util.Map;
import java.util.List;
import java.util.Collections;
import java.util.LinkedHashMap;

import config.EffectType;

// The match at one tick of the host, for one player
public class Snapshot {
	public static class Position {
		public final double x;
		public final double y;
		public final double angle;
		public final boolean isImmune;
		public final boolean isUnbreakable;
		public final int spawnNumber;
		// The effect to draw around the player, or null
		public final EffectType shownEffect;
		// True to show it even outside of the field of view
		public final boolean isHighlighted;

		// Without a respawn
		public Position(double x, double y, double angle) {
			this(x, y, angle, false, false, 0, null, false);
		}

		// spawnNumber: see LifeState
		public Position(double x, double y, double angle, boolean isImmune, boolean isUnbreakable, int spawnNumber, EffectType shownEffect, boolean isHighlighted) {
			this.x = x;
			this.y = y;
			this.angle = angle;
			this.isImmune = isImmune;
			this.isUnbreakable = isUnbreakable;
			this.spawnNumber = spawnNumber;
			this.shownEffect = shownEffect;
			this.isHighlighted = isHighlighted;
		}

		// progress: 0 for this position, 1 for the other one
		Position moveTo(Position other, double progress) {
			// It did not walk to where it respawned
			if(other.spawnNumber != this.spawnNumber) {
				return progress < 1 ? this : other;
			}
			// By the shortest way around
			double turn = Math.IEEEremainder(other.angle - this.angle, Math.PI * 2);
			return new Position(this.x + (other.x - this.x) * progress, this.y + (other.y - this.y) * progress, this.angle + turn * progress, this.isImmune, this.isUnbreakable, this.spawnNumber, this.shownEffect, this.isHighlighted);
		}
	}

	private final int tick;
	private final int lastInput;
	private final PlayerState ownState;
	private final Map<Integer, Position> others;
	private final List<Flight> flights;
	private final List<Hit> hits;
	private final List<GroundItem> groundItems;
	private final List<ProjectileState> projectiles;

	// lastInput: number of the last input of the player that is included, others: by player id, without the player and the dead ones,
	// hits: of the own bullets, the last ones. Each is in several snapshots in case one is lost
	public Snapshot(int tick, int lastInput, PlayerState ownState, Map<Integer, Position> others, List<Hit> hits) {
		this(tick, lastInput, ownState, others, Collections.emptyList(), hits, Collections.emptyList(), Collections.emptyList());
	}

	// flights, groundItems and projectiles: they are sent apart
	Snapshot(int tick, int lastInput, PlayerState ownState, Map<Integer, Position> others, List<Flight> flights, List<Hit> hits, List<GroundItem> groundItems, List<ProjectileState> projectiles) {
		this.tick = tick;
		this.lastInput = lastInput;
		this.ownState = ownState;
		this.others = Collections.unmodifiableMap(new LinkedHashMap<Integer, Position>(others));
		this.flights = flights;
		this.hits = hits;
		this.groundItems = groundItems;
		this.projectiles = projectiles;
	}

// ======================================================================================================================================================

	// Only known by the host: a snapshot that comes from the network has none
	public List<GroundItem> getGroundItems() {
		return this.groundItems;
	}

	// Same
	public List<ProjectileState> getProjectiles() {
		return this.projectiles;
	}

	// Same. Of the bullets of the others, as long as the player sees them and a bit after
	public List<Flight> getFlights() {
		return this.flights;
	}

	public int getTick() {
		return this.tick;
	}

	public int getLastInput() {
		return this.lastInput;
	}

	public PlayerState getOwnState() {
		return this.ownState;
	}

	public Map<Integer, Position> getOthers() {
		return this.others;
	}

	public List<Hit> getHits() {
		return this.hits;
	}
}
