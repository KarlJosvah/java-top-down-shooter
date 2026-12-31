package game;

import java.util.Random;
import java.util.ArrayDeque;
import java.util.Collection;

import config.MatchConfig;

// Host side: places the destructibles on the map, damages them, and makes new ones appear.
class Destructibles {
	// For each one to place. If no good tile is found, it is for the next time.
	private static final int MAX_TRIES = 200;

	private final MatchConfig config;
	private final GridMap map;
	private final Random random;
	private final int maximum;
	private int number = 0;
	private double secondsLeft;
	// Not told to the players yet
	private final ArrayDeque<DestructibleState> changes = new ArrayDeque<DestructibleState>();

	Destructibles(MatchConfig config, GridMap map, Random random) {
		this(config, map, random, true);
	}

	// isAllowed: false to never have any
	Destructibles(MatchConfig config, GridMap map, Random random, boolean isAllowed) {
		this.config = config;
		this.map = map;
		this.random = random;
		this.maximum = isAllowed ? this.count(config.destructiblesMaximumDensity.get()) : 0;
		this.add(this.count(config.destructiblesStartingDensity.get()), null, null, null);
		// They are sent with the map
		this.changes.clear();
		this.secondsLeft = this.randomInterval();
	}

	private int count(double density) {
		return (int) Math.round((this.map.getWidth() - 2) * (this.map.getHeight() - 2) * density / 100);
	}

	private double randomInterval() {
		double min = this.config.destructiblesIntervalMin.get();
		return min + this.random.nextDouble() * (this.config.destructiblesIntervalMax.get() - min);
	}

// ======================================================================================================================================================

	void tick(double elapsedSecond, Collection<Player> players, GroundItems groundItems, Projectiles projectiles) {
		this.secondsLeft -= elapsedSecond;
		if(this.secondsLeft > 0) {
			return;
		}
		this.secondsLeft = this.randomInterval();
		int min = this.config.destructiblesAmountMin.get();
		this.add(min + this.random.nextInt(this.config.destructiblesAmountMax.get() - min + 1), players, groundItems, projectiles);
	}

	// players, groundItems and projectiles: null before the match
	private void add(int amount, Collection<Player> players, GroundItems groundItems, Projectiles projectiles) {
		for(int i = 0; i < amount && this.number < this.maximum; i++) {
			for(int j = 0; j < Destructibles.MAX_TRIES; j++) {
				int x = 1 + this.random.nextInt(this.map.getWidth() - 2);
				int y = 1 + this.random.nextInt(this.map.getHeight() - 2);
				if(!this.map.isBlocked(x, y) && this.isWantedPlace(x, y) && this.leavesPaths(x, y) && (players == null || this.isFarFrom(players, x, y) && !groundItems.isOn(x, y, this.map.getTileSize()) && !projectiles.isOn(x, y, this.map.getTileSize()))) {
					this.number++;
					this.set(x, y, this.config.destructiblesHp.get());
					break;
				}
			}
		}
	}

	private boolean isWantedPlace(int x, int y) {
		boolean isNextToWall = this.map.isWall(x - 1, y) || this.map.isWall(x + 1, y) || this.map.isWall(x, y - 1) || this.map.isWall(x, y + 1);
		return isNextToWall || !this.config.destructiblesOnlyNextToWalls.get();
	}

	private void set(int x, int y, int hp) {
		this.map.setDestructible(x, y, hp);
		this.changes.add(new DestructibleState(x, y, hp));
	}

	private boolean isFarFrom(Collection<Player> players, int tileX, int tileY) {
		int size = this.map.getTileSize();
		for(Player player: players) {
			double toX = player.getX() - Math.max(tileX * size, Math.min(player.getX(), (tileX + 1) * size));
			double toY = player.getY() - Math.max(tileY * size, Math.min(player.getY(), (tileY + 1) * size));
			if(!player.getLife().isDead() && Math.hypot(toX, toY) < player.getRadius() + this.config.destructiblesPlayerDistance.get()) {
				return false;
			}
		}
		return true;
	}

// ======================================================================================================================================================

	// Everywhere on the map, there must be a way of 2 tiles wide: from one place of 2 x 2 free tiles to the next one.
	// Here, those all around the tile must still be connected without it. Then no passage is closed, even one that has another way around.
	private boolean leavesPaths(int x, int y) {
		boolean[][] free = new boolean[4][4];
		int nbFree = 0;
		int first = -1;
		for(int i = 0; i < 16; i++) {
			int column = i % 4;
			int row = i / 4;
			// The 4 places in the middle contain the tile
			boolean isMiddle = (column == 1 || column == 2) && (row == 1 || row == 2);
			free[column][row] = !isMiddle && this.map.isFreePlace(x - 2 + column, y - 2 + row);
			if(free[column][row]) {
				nbFree++;
				first = i;
			}
		}
		return nbFree > 0 && Destructibles.countConnected(free, first % 4, first / 4) == nbFree;
	}

	// Also forgets those that are counted
	private static int countConnected(boolean[][] free, int column, int row) {
		if(column < 0 || row < 0 || column >= free.length || row >= free.length || !free[column][row]) {
			return 0;
		}
		free[column][row] = false;
		return 1 + Destructibles.countConnected(free, column - 1, row) + Destructibles.countConnected(free, column + 1, row)
			+ Destructibles.countConnected(free, column, row - 1) + Destructibles.countConnected(free, column, row + 1);
	}

// ======================================================================================================================================================

	// Returns true if this destroys it
	boolean damage(int x, int y, int damage) {
		int hp = Math.max(0, this.map.getDestructibleHp(x, y) - damage);
		this.set(x, y, hp);
		if(hp == 0) {
			this.number--;
		}
		return hp == 0;
	}

	// Next change that was not told yet, or null
	DestructibleState pollChange() {
		return this.changes.poll();
	}
}
