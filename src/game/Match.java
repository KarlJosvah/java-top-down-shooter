package game;

import java.awt.geom.Point2D;

import java.util.Map;
import java.util.List;
import java.util.Random;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;

import config.GunSettings;
import config.MatchConfig;

// Everything that happens in a match, without drawing it. Only the host has one: the players see it through a MatchView.
public class Match {
	// Fixed: the host and the players must calculate the same movements
	public static final int TICK_SPEED = 100;
	public static final double TICK_SECOND = 1.0 / Match.TICK_SPEED;

	// How long the shots and hits are sent, again and again. More of them would not fit in a packet.
	public static final int REPEAT_TICKS = 25;
	public static final int MAX_REPEATED = 20;

	private final MatchConfig config;
	private final Random random;
	private final GridMap map;
	private final SpawnFinder spawnFinder;
	// By player id
	private final Map<Integer, Player> players = new LinkedHashMap<Integer, Player>();
	private final List<Bullet> bullets = new ArrayList<Bullet>();
	private int tick = 0;

	// To send, from the oldest to the newest
	private final ArrayDeque<Shot> lastShots = new ArrayDeque<Shot>();
	private final ArrayDeque<Hit> lastHits = new ArrayDeque<Hit>();

	public Match(MatchConfig config, MapSize size, long seed) {
		this.config = config;
		this.random = new Random(seed);
		this.map = MapGenerator.generate(config, size, seed);
		this.spawnFinder = new SpawnFinder(this.map, this.random);
	}

	static Player createPlayer(MatchConfig config, double x, double y) {
		return new Player(x, y, config.collisionSize.get(), config.movementSpeed.get(), new Dodge(config), new Gun(config.pistol), new Life(config), new Push(config));
	}

// ======================================================================================================================================================

	public void addPlayer(int id) {
		Point2D place = this.findSpawn(null);
		this.players.put(id, Match.createPlayer(this.config, place.getX(), place.getY()));
	}

	// death: where the player died, or null for a new one
	private Point2D findSpawn(Point2D death) {
		List<Point2D> others = new ArrayList<Point2D>();
		for(Player player: this.players.values()) {
			if(!player.getLife().isDead()) {
				others.add(new Point2D.Double(player.getX(), player.getY()));
			}
		}
		return this.spawnFinder.find(others, death, this.config.spawnDeathWeight.get());
	}

	public void removePlayer(int id) {
		this.players.remove(id);
	}

	// Moves a player by one tick. inputNumber: number of this input for the player
	public void tickPlayer(int id, int inputNumber, PlayerInput input) {
		Player player = this.players.get(id);
		if(player.tick(Match.TICK_SECOND, input, this.map)) {
			Shot shot = new Shot(id, inputNumber, this.tick, player.getX(), player.getY(), input.getAimAngle());
			this.bullets.add(new Bullet(shot, this.config.pistol, this.map));
			Match.addLast(this.lastShots, shot);
		}
	}

	// Everything else than the players, called once per tick
	public void tick() {
		this.tick++;
		for(Bullet bullet: this.bullets) {
			bullet.tick(Match.TICK_SECOND);
			this.checkHit(bullet);
		}
		this.bullets.removeIf(Bullet::isStopped);
		for(Player player: this.players.values()) {
			if(player.tickLife(Match.TICK_SECOND)) {
				Point2D place = this.findSpawn(new Point2D.Double(player.getX(), player.getY()));
				player.respawn(place.getX(), place.getY());
			}
		}
		this.lastShots.removeIf(shot -> this.tick - shot.tick > Match.REPEAT_TICKS);
		this.lastHits.removeIf(hit -> this.tick - hit.tick > Match.REPEAT_TICKS);
	}

	// Only the first player on the way. The dead ones are not there anymore.
	private void checkHit(Bullet bullet) {
		Shot shot = bullet.getShot();
		int targetId = 0;
		double hitDistance = Double.POSITIVE_INFINITY;
		for(Map.Entry<Integer, Player> entry: this.players.entrySet()) {
			Player target = entry.getValue();
			if(target.getLife().isDead()) {
				continue;
			}
			double distance = bullet.getHitDistance(target.getX(), target.getY(), target.getRadius());
			if(entry.getKey() != shot.shooterId && distance >= 0 && distance < hitDistance) {
				targetId = entry.getKey();
				hitDistance = distance;
			}
		}
		if(hitDistance < Double.POSITIVE_INFINITY) {
			bullet.stopAt(hitDistance);
			Match.addLast(this.lastHits, new Hit(shot.shooterId, shot.inputNumber, this.tick, targetId, hitDistance));
			// TODO Phase 3: count the damage, the kills and the deaths
			this.players.get(targetId).takeHit(this.config.pistol.damage.get(), Match.getKnockback(this.config.pistol, hitDistance), shot.angle);
		}
	}

	// Weaker from far away. distance: flown by the bullet
	static double getKnockback(GunSettings gun, double distance) {
		return gun.knockback.get() * (1 - gun.falloff.get() / 100 * Math.min(1, distance / gun.range.get()));
	}

	private static <T> void addLast(ArrayDeque<T> list, T element) {
		list.add(element);
		if(list.size() > Match.MAX_REPEATED) {
			list.poll();
		}
	}

	// What the host sends to a player. lastInput: number of the last input of this player that was used
	public Snapshot createSnapshot(int id, int lastInput) {
		Map<Integer, Snapshot.Position> others = new LinkedHashMap<Integer, Snapshot.Position>();
		for(Map.Entry<Integer, Player> entry: this.players.entrySet()) {
			Player other = entry.getValue();
			LifeState life = other.getLife();
			if(entry.getKey() != id && !life.isDead()) {
				others.put(entry.getKey(), new Snapshot.Position(other.getX(), other.getY(), other.getAngle(), life.isImmune(), life.spawnNumber));
			}
		}
		return new Snapshot(this.tick, lastInput, this.players.get(id).getState(), others, new ArrayList<Shot>(this.lastShots), new ArrayList<Hit>(this.lastHits));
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
