package game;

import java.util.Map;
import java.util.Random;
import java.util.LinkedHashMap;

import config.MatchConfig;

// Everything that happens in a match, without drawing it. Only the host has one: the players see it through a MatchView.
public class Match {
	// Fixed: the host and the players must calculate the same movements
	public static final int TICK_SPEED = 100;
	public static final double TICK_SECOND = 1.0 / Match.TICK_SPEED;

	private final MatchConfig config;
	private final Random random;
	private final GridMap map;
	// By player id
	private final Map<Integer, Player> players = new LinkedHashMap<Integer, Player>();

	public Match(MatchConfig config, MapSize size, long seed) {
		this.config = config;
		this.random = new Random(seed);
		this.map = MapGenerator.generate(config, size, seed);
	}

	static Player createPlayer(MatchConfig config, double x, double y) {
		return new Player(x, y, config.collisionSize.get(), config.movementSpeed.get(), new Dodge(config));
	}

// ======================================================================================================================================================

	// In the middle of 2 x 2 free tiles, where a player always fits
	// TODO Phase 3: far from the other players
	public void addPlayer(int id) {
		int x = 0;
		int y = 0;
		do {
			x = 1 + this.random.nextInt(this.map.getWidth() - 2);
			y = 1 + this.random.nextInt(this.map.getHeight() - 2);
		} while(this.map.isWall(x, y) || this.map.isWall(x + 1, y) || this.map.isWall(x, y + 1) || this.map.isWall(x + 1, y + 1));
		int size = this.map.getTileSize();
		this.players.put(id, Match.createPlayer(this.config, (x + 1) * size, (y + 1) * size));
	}

	public void removePlayer(int id) {
		this.players.remove(id);
	}

	// Moves a player by one tick
	public void tickPlayer(int id, PlayerInput input) {
		this.players.get(id).tick(Match.TICK_SECOND, input, this.map);
	}

	// What the host sends to a player. lastInput: number of the last input of this player that was used
	public Snapshot createSnapshot(int tick, int id, int lastInput) {
		Map<Integer, Snapshot.Position> others = new LinkedHashMap<Integer, Snapshot.Position>();
		for(Map.Entry<Integer, Player> entry: this.players.entrySet()) {
			if(entry.getKey() != id) {
				Player other = entry.getValue();
				others.put(entry.getKey(), new Snapshot.Position(other.getX(), other.getY(), other.getAngle()));
			}
		}
		return new Snapshot(tick, lastInput, this.players.get(id).getState(), others);
	}

// ======================================================================================================================================================

	public MatchConfig getConfig() {
		return this.config;
	}

	public GridMap getMap() {
		return this.map;
	}

	public Player getPlayer(int id) {
		return this.players.get(id);
	}
}
