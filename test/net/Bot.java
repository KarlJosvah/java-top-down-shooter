package net;

import java.util.Arrays;
import java.util.Random;
import java.util.ArrayDeque;

import game.GridMap;
import game.GroundGun;
import game.GunState;
import game.MatchView;
import game.Player;
import game.BagAction;
import game.PlayerInput;
import game.GunSlotsState;
import game.ThrowableSlotsState;

import config.AccessoryType;

// Plays alone, with only what a real player would know: walks across the map, fights and uses everything that it finds
class Bot {
	private static final double WALK_ANGLE_SPEED = 0.15;
	private static final double MIN_ENEMY_DISTANCE = 150;
	// Average number of ticks between two uses of each thing
	private static final int DODGE_TICKS = 300;
	private static final int THROW_TICKS = 200;
	private static final int BAG_TICKS = 500;
	private static final int SWITCH_TICKS = 400;
	private static final int DROP_TICKS = 3000;
	private static final int RESPAWN_TICKS = 12000;
	private static final int STUCK_TICKS = 50;

	private final Client client;
	private final Random random;
	private boolean isStill = false;

	// Steps to the place where it goes, for each tile. Null without a place
	private int[] steps = null;
	private int stuckTicks = 0;
	private double lastX = 0;
	private double lastY = 0;
	private double angle = 0;
	private int throwTicks = 0;

	Bot(Client client, long seed) {
		this.client = client;
		this.random = new Random(seed);
	}

// ======================================================================================================================================================

	Client getClient() {
		return this.client;
	}

	// Stops doing anything, but stays in the match
	void setStill(boolean isStill) {
		this.isStill = isStill;
	}

	void tick(double elapsedSecond) {
		this.client.tick(elapsedSecond);
		MatchView match = this.client.getMatch();
		if(match != null) {
			boolean isPlaying = !this.isStill && match.getPlayer() != null && !match.getPlayer().getLife().isDead();
			this.client.play(isPlaying ? this.createInput(match) : new PlayerInput(0, 0, this.angle, false));
		}
	}

	private boolean isTime(int averageTicks) {
		return this.random.nextInt(averageTicks) == 0;
	}

	private PlayerInput createInput(MatchView match) {
		Player player = match.getPlayer();
		if(this.isTime(Bot.RESPAWN_TICKS)) {
			return PlayerInput.respawn(this.angle);
		}
		int[] direction = this.walk(match.getMap(), player);
		Player enemy = this.findEnemy(match);
		double distance = 0;
		if(enemy != null) {
			this.angle = Math.atan2(enemy.getY() - player.getY(), enemy.getX() - player.getX());
			distance = Math.hypot(enemy.getX() - player.getX(), enemy.getY() - player.getY());
			if(distance < Bot.MIN_ENEMY_DISTANCE) {
				direction = new int[] {this.random.nextInt(3) - 1, this.random.nextInt(3) - 1};
			}
		} else if(direction[0] != 0 || direction[1] != 0) {
			double turn = Math.IEEEremainder(Math.atan2(direction[1], direction[0]) - this.angle, Math.PI * 2);
			this.angle += turn * Bot.WALK_ANGLE_SPEED;
		}

		int slot = 0;
		if(player.isGunUsed()) {
			this.throwTicks = 0;
			slot = enemy != null && this.isTime(Bot.THROW_TICKS) ? this.chooseThrowable(player.getThrowables()) : 0;
		} else {
			this.throwTicks++;
		}
		// The button must be released between two throws, and also with a gun that is not automatic
		boolean isFiring = enemy != null && (player.isGunUsed() ? this.random.nextInt(4) != 0 : this.throwTicks % 20 == 10);
		boolean isSwitching = this.isTime(Bot.SWITCH_TICKS) || this.throwTicks > 100;
		GroundGun gun = match.getGunToPickUp();
		GunState used = player.getGunState();
		boolean isReloading = enemy == null && used != null && used.magazine == 0;
		return new PlayerInput(direction[0], direction[1], this.angle, this.isTime(Bot.DODGE_TICKS), isFiring, isReloading, isSwitching, this.isTime(Bot.DROP_TICKS), gun != null && this.isTime(50) ? gun.id : 0, slot, player.isGunUsed() ? 0 : distance, this.isTime(Bot.BAG_TICKS) ? this.createBagAction(player.getGunSlots()) : null);
	}

	private Player findEnemy(MatchView match) {
		Player player = match.getPlayer();
		Player result = null;
		double best = Double.POSITIVE_INFINITY;
		for(Player other: match.getOthers().values()) {
			double distance = Math.hypot(other.getX() - player.getX(), other.getY() - player.getY());
			if(distance < best) {
				best = distance;
				result = other;
			}
		}
		return result;
	}

	// Number for the input, or 0 if there is nothing to throw
	private int chooseThrowable(ThrowableSlotsState throwables) {
		int number = this.random.nextInt(ThrowableSlotsState.FIRST_EFFECT + throwables.getNbEffectSlots());
		for(int i = 0; i < number; i++) {
			if(i < throwables.getNbEffectSlots() && throwables.getEffect(i) != null) {
				return ThrowableSlotsState.FIRST_EFFECT + 1 + i;
			}
		}
		for(int i = 0; i < throwables.getNbSlots(); i++) {
			if(throwables.getCount(i) > 0) {
				return i + 1;
			}
		}
		return 0;
	}

	private BagAction createBagAction(GunSlotsState guns) {
		GunState gun = guns.getSelectedGun();
		if(gun == null || gun.accessories.isEmpty()) {
			return null;
		}
		AccessoryType accessory = gun.accessories.iterator().next();
		return this.random.nextBoolean() ? BagAction.move(guns.selected, accessory) : BagAction.drop(guns.selected, accessory);
	}

// ======================================================================================================================================================

	// Direction to go, on both axes
	private int[] walk(GridMap map, Player player) {
		this.stuckTicks = Math.hypot(player.getX() - this.lastX, player.getY() - this.lastY) < 0.1 ? this.stuckTicks + 1 : 0;
		this.lastX = player.getX();
		this.lastY = player.getY();
		int x = (int) (player.getX() / map.getTileSize());
		int y = (int) (player.getY() / map.getTileSize());
		if(this.steps == null || this.steps[y * map.getWidth() + x] <= 0 || this.stuckTicks > Bot.STUCK_TICKS) {
			this.steps = this.createSteps(map);
			this.stuckTicks = 0;
		}
		int next = this.steps[y * map.getWidth() + x] - 1;
		int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
		for(int[] side: sides) {
			if(next >= 0 && this.steps[(y + side[1]) * map.getWidth() + x + side[0]] == next) {
				// Towards the center of the next tile
				double toX = (x + side[0] + 0.5) * map.getTileSize() - player.getX();
				double toY = (y + side[1] + 0.5) * map.getTileSize() - player.getY();
				return new int[] {Math.abs(toX) < 4 ? 0 : (int) Math.signum(toX), Math.abs(toY) < 4 ? 0 : (int) Math.signum(toY)};
			}
		}
		return new int[] {0, 0};
	}

	// To a new place, chosen at random
	private int[] createSteps(GridMap map) {
		int[] result = new int[map.getWidth() * map.getHeight()];
		Arrays.fill(result, -1);
		int x = 0;
		int y = 0;
		while(map.isBlocked(x, y)) {
			x = this.random.nextInt(map.getWidth());
			y = this.random.nextInt(map.getHeight());
		}
		ArrayDeque<int[]> tiles = new ArrayDeque<int[]>();
		tiles.add(new int[] {x, y});
		result[y * map.getWidth() + x] = 0;
		while(!tiles.isEmpty()) {
			int[] tile = tiles.poll();
			for(int[] side: new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				int sideX = tile[0] + side[0];
				int sideY = tile[1] + side[1];
				if(!map.isBlocked(sideX, sideY) && result[sideY * map.getWidth() + sideX] == -1) {
					result[sideY * map.getWidth() + sideX] = result[tile[1] * map.getWidth() + tile[0]] + 1;
					tiles.add(new int[] {sideX, sideY});
				}
			}
		}
		return result;
	}
}
