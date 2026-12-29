package game;

import java.util.Random;

import config.MatchConfig;

// Everything that happens in a match, without drawing it
public class Match {
	private final GridMap map;
	private final Player player;

	public Match(MatchConfig config, MapSize size, long seed) {
		this.map = MapGenerator.generate(config, size, seed);
		this.player = Match.spawnPlayer(config, this.map, new Random(seed));
	}

	// In the middle of 2 x 2 free tiles, where a player always fits
	// TODO Phase 3: far from the other players
	private static Player spawnPlayer(MatchConfig config, GridMap map, Random random) {
		int x = 0;
		int y = 0;
		do {
			x = 1 + random.nextInt(map.getWidth() - 2);
			y = 1 + random.nextInt(map.getHeight() - 2);
		} while(map.isWall(x, y) || map.isWall(x + 1, y) || map.isWall(x, y + 1) || map.isWall(x + 1, y + 1));
		int size = map.getTileSize();
		return new Player((x + 1) * size, (y + 1) * size, config.collisionSize.get(), config.movementSpeed.get(), new Dodge(config));
	}

// ======================================================================================================================================================

	// directionX and directionY: -1, 0 or 1, aimAngle: in radians, isDodging: true to start a dodge
	public void tick(double elapsedSecond, int directionX, int directionY, double aimAngle, boolean isDodging) {
		this.player.tick(elapsedSecond, directionX, directionY, aimAngle, isDodging, this.map);
	}

// ======================================================================================================================================================

	public GridMap getMap() {
		return this.map;
	}

	public Player getPlayer() {
		return this.player;
	}
}
