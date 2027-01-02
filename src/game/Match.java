package game;

import java.awt.geom.Point2D;

import java.util.Map;
import java.util.List;
import java.util.Random;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;

import config.GunSettings;
import config.EffectType;
import config.MatchConfig;
import config.ThrowableType;
import config.ThrowableSettings;

// Everything that happens in a match, without drawing it. Only the host has one: the players see it through a MatchView.
public class Match {
	// Fixed: the host and the players must calculate the same movements
	public static final int TICK_SPEED = 100;
	public static final double TICK_SECOND = 1.0 / Match.TICK_SPEED;

	// How long the flights and hits are sent, again and again: a flight as long as it is in view, and this long after.
	// More hits would not fit in a packet.
	public static final int REPEAT_TICKS = 25;
	public static final int MAX_HITS = 22;

	private static final double PICKUP_MARGIN = 1.5;

	// By another player
	private static class Attack {
		private final int attackerId;
		private final int tick;
		private final Weapon weapon;

		private Attack(int attackerId, int tick, Weapon weapon) {
			this.attackerId = attackerId;
			this.tick = tick;
			this.weapon = weapon;
		}
	}

	private final MatchConfig config;
	private final Random random;
	private final GridMap map;
	private final SpawnFinder spawnFinder;
	private final Destructibles destructibles;
	private final GroundItems groundItems;
	private final Targets targets;
	// By player id
	private final Map<Integer, Player> players = new LinkedHashMap<Integer, Player>();
	private final List<Bullet> bullets = new ArrayList<Bullet>();
	private final Projectiles projectiles = new Projectiles();
	private int tick = 0;
	private int nextBullet = 0;

	private final Map<Integer, Score> scores = new LinkedHashMap<Integer, Score>();
	private boolean hasScoreChanged = false;
	// The last one that hurt each player during its life
	private final Map<Integer, Attack> lastAttacks = new HashMap<Integer, Attack>();
	private final ArrayDeque<MatchEvent> events = new ArrayDeque<MatchEvent>();
	private final ArrayDeque<Explosion> explosions = new ArrayDeque<Explosion>();
	private final DamageNumbers damageNumbers;
	private final Noises noises;

	// To send, from the oldest to the newest
	private final ArrayDeque<Bullet> lastBullets = new ArrayDeque<Bullet>();
	private final ArrayDeque<Hit> lastHits = new ArrayDeque<Hit>();

	public Match(MatchConfig config, MapSize size, long seed) {
		this(config, MapGenerator.generate(config, size, seed), null, seed);
	}

	// Always the same map, with targets and without destructibles
	public static Match createTraining(MatchConfig config, MapFile file, long seed) {
		return new Match(config, file.createMap(config.tileSize.get()), file, seed);
	}

	// file: null for a generated map
	private Match(MatchConfig config, GridMap map, MapFile file, long seed) {
		this.config = config;
		this.random = new Random(seed);
		this.map = map;
		this.spawnFinder = file == null ? new SpawnFinder(map, this.random) : new SpawnFinder(map, this.random, file.getTiles(MapFile.SPAWN));
		this.destructibles = new Destructibles(config, map, new Random(seed + 1), file == null);
		this.groundItems = new GroundItems(config, new Random(seed + 2), file != null);
		this.targets = file == null ? new Targets() : new Targets(config, map, file, new Random(seed + 3));
		this.damageNumbers = new DamageNumbers(config, this.map, this.players);
		this.noises = new Noises(config, this.map, this.players, new Random(seed + 4));
	}

	static Player createPlayer(MatchConfig config, double x, double y) {
		return new Player(x, y, config.collisionSize.get(), config.movementSpeed.get(), new Dodge(config), new GunSlots(config), new Life(config), new Push(config), new Effects(config), new ThrowableSlots(config), new Flash(config));
	}

// ======================================================================================================================================================

	public void addPlayer(int id) {
		Point2D place = this.findSpawn(null);
		this.players.put(id, Match.createPlayer(this.config, place.getX(), place.getY()));
		this.scores.put(id, Score.ZERO);
		this.hasScoreChanged = true;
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
		this.damageNumbers.removePlayer(id);
		this.noises.removePlayer(id);
		this.lastAttacks.remove(id);
		this.scores.remove(id);
		this.hasScoreChanged = true;
	}

	// Moves a player by one tick. inputNumber: number of this input for the player
	public void tickPlayer(int id, int inputNumber, PlayerInput input) {
		Player player = this.players.get(id);
		Noises.Before before = new Noises.Before(player);
		boolean isShooting = player.tick(Match.TICK_SECOND, input, this.map);
		if(isShooting) {
			List<Bullet> newBullets = Bullet.create(player.createShot(id, inputNumber, this.tick), this.config, this.map);
			for(Bullet bullet: newBullets) {
				bullet.setNumber(this.nextBullet);
				this.nextBullet = this.nextBullet == Flight.MAX_NUMBER ? 0 : this.nextBullet + 1;
			}
			this.bullets.addAll(newBullets);
			this.lastBullets.addAll(newBullets);
		}
		if(player.getLife().isDead()) {
			return;
		}
		this.noises.addPlayer(id, player, before, isShooting);
		if(input.isRespawning()) {
			this.giveUp(id, player);
			return;
		}
		if(player.getDroppedGun() != null) {
			this.groundItems.addGun(player.getDroppedGun(), player.getX(), player.getY());
		}
		if(player.getDroppedAccessory() != null) {
			this.groundItems.addAccessory(player.getDroppedAccessory(), player.getX(), player.getY(), player);
		}
		Projectile projectile = player.createProjectile(this.config, this.map, id, inputNumber, input);
		if(projectile != null) {
			this.projectiles.add(projectile);
		}
		if(player.getDroppedThrowable() != null) {
			this.groundItems.addThrowable(player.getDroppedThrowable(), player.getX(), player.getY(), player);
		}
		if(player.getDroppedEffect() != null) {
			this.groundItems.addStoredEffect(player.getDroppedEffect(), player.getX(), player.getY(), player);
		}
		if(input.getPickedGun() != 0) {
			this.groundItems.pickUp(input.getPickedGun(), player);
		}
	}

	// Asked in the pause menu. It is only a death, with a kill, if another player has just hurt it: else it would be a way to escape.
	private void giveUp(int id, Player player) {
		Attack attack = this.lastAttacks.remove(id);
		player.giveUp();
		if(attack != null && (this.tick - attack.tick) * Match.TICK_SECOND < this.config.deathRecentHitWindow.get()) {
			this.addScore(attack.attackerId, 1, 0, 0);
			this.addDeath(id, attack.attackerId, attack.weapon);
		} else {
			this.groundItems.addLoot(player);
		}
	}

	// Only in the equipment area, so never in a match on a server. Returns false if nothing happens. slot: see EquipmentItem
	public boolean take(int id, EquipmentItem item, int slot) {
		Player player = this.players.get(id);
		return !player.getLife().isDead() && this.map.isInEquipment(player.getX(), player.getY()) && player.take(this.config, item, slot);
	}

	// Everything else than the players, called once per tick
	public void tick() {
		this.tick++;
		this.targets.getAll().forEach(target -> target.tick(Match.TICK_SECOND));
		for(Bullet bullet: this.bullets) {
			bullet.tick(Match.TICK_SECOND);
			this.checkHit(bullet);
		}
		this.bullets.removeIf(Bullet::isStopped);
		this.projectiles.tick(Match.TICK_SECOND, this.getBodies()).forEach(this::explode);
		this.projectiles.getAreas().forEach(this::spread);
		this.groundItems.tick(Match.TICK_SECOND, this.players.values());
		this.destructibles.tick(Match.TICK_SECOND, this.players.values(), this.groundItems, this.projectiles);
		for(Map.Entry<Integer, Player> entry: this.players.entrySet()) {
			Player player = entry.getValue();
			this.tickPoison(entry.getKey(), player);
			if(player.tickLife(Match.TICK_SECOND)) {
				Point2D place = this.findSpawn(new Point2D.Double(player.getX(), player.getY()));
				player.respawn(place.getX(), place.getY());
				this.events.add(new MatchEvent(MatchEvent.Type.RESPAWNED, entry.getKey(), 0, null));
			}
		}
		this.targets.getAll().forEach(this::tickTargetEffects);
		this.noises.tick(this.tick);
		this.lastBullets.removeIf(this::isOld);
		this.lastHits.removeIf(hit -> this.tick - hit.tick > Match.REPEAT_TICKS);
	}

	// The players and the targets, by number
	private Map<Integer, Body> getBodies() {
		Map<Integer, Body> result = new LinkedHashMap<Integer, Body>(this.players);
		this.targets.getAll().forEach(target -> result.put(target.getId(), target));
		return result;
	}

	private void tickTargetEffects(Target target) {
		boolean isPoisoned = target.isPoisoned();
		int takenDamage = target.tickEffects(Match.TICK_SECOND);
		this.damageNumbers.addPoison(target.getId(), target, isPoisoned ? target.getPoisonerId() : 0, this.tick, takenDamage, false);
	}

	// Who threw it gets the damage and the kill. Nobody for the one that was on the ground.
	private void tickPoison(int id, Player player) {
		boolean isPoisoned = player.getEffects().isActive(EffectType.POISON);
		boolean wasHighlighted = player.isHighlighted();
		int oldTotal = player.getLife().getTotal();
		boolean isKilled = player.tickPoison(Match.TICK_SECOND);
		int poisonerId = player.getPoisonerId() == 0 ? id : player.getPoisonerId();
		int takenDamage = oldTotal - player.getLife().getTotal();
		if(poisonerId != id) {
			this.addScore(poisonerId, isKilled ? 1 : 0, 0, takenDamage);
			this.rememberAttack(id, poisonerId, takenDamage, Weapon.POISON);
		}
		this.damageNumbers.addPoison(id, player, isPoisoned && poisonerId != id ? poisonerId : 0, this.tick, takenDamage, wasHighlighted);
		if(isKilled) {
			this.addDeath(id, poisonerId, Weapon.POISON);
		}
	}

	// The effect of an area, for everyone inside it
	private void spread(Projectile area) {
		EffectType type = area.getEffect();
		for(Map.Entry<Integer, Player> entry: this.players.entrySet()) {
			boolean isAllowed = entry.getKey() != area.getThrowerId() || this.config.areasOnThrower.get() && (type != EffectType.POISON || this.config.selfDamage.get());
			if(isAllowed && area.affects(entry.getKey(), entry.getValue(), this.config.getEffect(type).areaRadius.get())) {
				entry.getValue().start(type, area.getThrowerId());
			}
		}
		for(Target target: this.targets.getAll()) {
			if(area.affects(target.getId(), target, this.config.getEffect(type).areaRadius.get())) {
				target.start(type, area.getThrowerId());
			}
		}
	}

	// True if it has stopped for a while
	private boolean isOld(Bullet bullet) {
		int age = this.tick - bullet.getShot().tick;
		return age > Match.REPEAT_TICKS && bullet.isStopped() && bullet.getDistanceAt(age - Match.REPEAT_TICKS) >= bullet.getDistanceAt(age);
	}

	// Only the first player, target or destructible on the way. The dead ones are not there anymore.
	private void checkHit(Bullet bullet) {
		Shot shot = bullet.getShot();
		int targetId = 0;
		double hitDistance = Double.POSITIVE_INFINITY;
		for(Map.Entry<Integer, Body> entry: this.getBodies().entrySet()) {
			Body target = entry.getValue();
			if(!target.isTouchable()) {
				continue;
			}
			double distance = bullet.getHitDistance(target.getX(), target.getY(), target.getRadius());
			if(entry.getKey() != shot.shooterId && distance >= 0 && distance < hitDistance) {
				targetId = entry.getKey();
				hitDistance = distance;
			}
		}
		GridMap.Ray obstacle = this.config.destructiblesBlockBullets.get() ? bullet.findDestructible(this.map) : null;
		if(obstacle != null && bullet.getDistance(0) + obstacle.distance < hitDistance) {
			this.stop(bullet, bullet.getDistance(0) + obstacle.distance);
			this.damageDestructible(obstacle.tileX, obstacle.tileY, bullet.getDamage(), shot.shooterId);
		} else if(hitDistance < Double.POSITIVE_INFINITY) {
			this.stop(bullet, hitDistance);
			this.hit(targetId, shot.shooterId, shot.inputNumber, bullet.getDamage(), Match.getKnockback(bullet.getGun(), hitDistance), bullet.getAngle(), Weapon.get(shot.gun));
		}
	}

	// The attacker may have left the match
	private void damageDestructible(int tileX, int tileY, int damage, int attackerId) {
		if(this.destructibles.damage(tileX, tileY, damage)) {
			this.noises.addBreak(tileX, tileY, attackerId);
			this.groundItems.addDrops((tileX + 0.5) * this.map.getTileSize(), (tileY + 0.5) * this.map.getTileSize(), this.players.get(attackerId));
		}
	}

	// Everyone and everything around it, but not behind a wall. The thrower too.
	private void explode(Projectile projectile) {
		this.explosions.add(projectile.createExplosion(this.tick));
		this.noises.addBlast(projectile);
		ThrowableSettings settings = projectile.getSettings();
		for(Map.Entry<Integer, Player> entry: this.players.entrySet()) {
			Player target = entry.getValue();
			double strength = Match.getBlastStrength(settings, projectile.getDistance(target));
			if(target.getLife().isDead() || strength == 0 || !projectile.blasts(target.getX(), target.getY())) {
				continue;
			}
			if(settings.type == ThrowableType.FLASHBANG && this.isLookingAt(target, projectile)) {
				target.startFlash(this.config.flashDuration.get() * strength);
			}
			int damage = (int) Math.round(settings.damage.get() * strength);
			double knockback = settings.knockback.get() * strength;
			boolean isAllowed = entry.getKey() != projectile.getThrowerId() || this.config.selfDamage.get();
			if(isAllowed && (damage > 0 || knockback > 0)) {
				this.hit(entry.getKey(), projectile.getThrowerId(), projectile.getState().inputNumber, damage, knockback, Math.atan2(target.getY() - projectile.getY(), target.getX() - projectile.getX()), Weapon.get(settings.type));
			}
		}
		for(Target target: this.targets.getAll()) {
			int damage = (int) Math.round(settings.damage.get() * Match.getBlastStrength(settings, projectile.getDistance(target)));
			if(damage > 0 && target.isTouchable() && projectile.blasts(target.getX(), target.getY())) {
				this.hitTarget(target, projectile.getThrowerId(), projectile.getState().inputNumber, damage);
			}
		}
		int size = this.map.getTileSize();
		// All of them first: the one that this blast destroys still protects those behind it
		Map<DestructibleState, Integer> damages = new LinkedHashMap<DestructibleState, Integer>();
		for(DestructibleState destructible: this.map.getDestructibles()) {
			// The closest point of its tile
			double x = Math.max(destructible.x * size, Math.min(projectile.getX(), (destructible.x + 1) * size));
			double y = Math.max(destructible.y * size, Math.min(projectile.getY(), (destructible.y + 1) * size));
			int damage = (int) Math.round(settings.damage.get() * this.config.blastDestructibleDamage.get() / 100 * Match.getBlastStrength(settings, Math.hypot(x - projectile.getX(), y - projectile.getY())));
			if(damage > 0 && projectile.blasts(x, y)) {
				damages.put(destructible, damage);
			}
		}
		damages.forEach((destructible, damage) -> this.damageDestructible(destructible.x, destructible.y, damage, projectile.getThrowerId()));
	}

	// From 1 at the center, 0 outside of the blast
	private static double getBlastStrength(ThrowableSettings settings, double distance) {
		double radius = settings.blastRadius.get();
		return distance > radius ? 0 : 1 - settings.falloff.get() / 100 * distance / radius;
	}

	// Turning away or hiding protects from a flashbang, but not when it is under the player
	private boolean isLookingAt(Player player, Projectile projectile) {
		double toX = projectile.getX() - player.getX();
		double toY = projectile.getY() - player.getY();
		double distance = Math.hypot(toX, toY);
		if(distance <= player.getRadius()) {
			return true;
		}
		double turn = Math.abs(Math.IEEEremainder(Math.atan2(toY, toX) - player.getAngle(), Math.PI * 2));
		boolean isHidden = this.config.destructiblesBlockVision.get() && this.map.getFreeDistance(player.getX(), player.getY(), toX / distance, toY / distance, distance) < distance;
		return Math.toDegrees(turn) <= player.getFovAngle() / 2 && !isHidden;
	}

	private void stop(Bullet bullet, double distance) {
		bullet.stopAt(distance);
		this.lastHits.add(new Hit(bullet.getShot().shooterId, bullet.getShot().inputNumber, bullet.getPellet(), this.tick, distance));
	}

	// The shooter may have left the match, or be the target itself. inputNumber: of the shot or the throw, weapon: or null
	void hit(int targetId, int shooterId, int inputNumber, int damage, double knockback, double angle, Weapon weapon) {
		if(this.targets.get(targetId) != null) {
			this.hitTarget(this.targets.get(targetId), shooterId, inputNumber, damage);
			return;
		}
		Player target = this.players.get(targetId);
		int oldTotal = target.getLife().getTotal();
		boolean wasHighlighted = target.isHighlighted();
		boolean isKilled = target.takeHit(damage, knockback, angle);
		int takenDamage = oldTotal - target.getLife().getTotal();
		if(shooterId != targetId) {
			this.addScore(shooterId, isKilled ? 1 : 0, 0, takenDamage);
			this.rememberAttack(targetId, shooterId, takenDamage, weapon);
		}
		// Not for a flashbang
		if(damage > 0) {
			this.damageNumbers.add(shooterId, inputNumber, targetId, target, this.tick, takenDamage, wasHighlighted);
		}
		if(isKilled) {
			this.addDeath(targetId, shooterId, weapon);
		}
	}

	private void rememberAttack(int id, int attackerId, int takenDamage, Weapon weapon) {
		if(takenDamage > 0) {
			this.lastAttacks.put(id, new Attack(attackerId, this.tick, weapon));
		}
	}

	// It is not pushed, and it does not count in the scores
	private void hitTarget(Target target, int shooterId, int inputNumber, int damage) {
		int takenDamage = target.takeDamage(damage);
		this.damageNumbers.add(shooterId, inputNumber, target.getId(), target, this.tick, takenDamage, false);
	}

	// killerId: the same one if nobody else killed it, weapon: of the damage, even if the killer holds something else now
	private void addDeath(int id, int killerId, Weapon weapon) {
		this.lastAttacks.remove(id);
		this.addScore(id, 0, 1, 0);
		this.events.add(new MatchEvent(MatchEvent.Type.KILLED, id, killerId, this.config.tellWeapons.get() ? weapon : null));
		this.groundItems.addLoot(this.players.get(id));
	}

	private void addScore(int id, int kills, int deaths, int damage) {
		Score score = this.scores.get(id);
		if(score != null && (kills > 0 || deaths > 0 || damage > 0)) {
			this.scores.put(id, score.add(kills, deaths, damage));
			this.hasScoreChanged = true;
		}
	}

	// Returns false if they were already at 0
	public boolean resetScore(int id) {
		Score score = this.scores.get(id);
		if(score == null || score.kills == 0 && score.deaths == 0 && score.damage == 0) {
			return false;
		}
		this.scores.put(id, Score.ZERO);
		return true;
	}

	// Same, for everyone
	public boolean resetScores() {
		boolean hasChanged = false;
		for(int id: this.players.keySet()) {
			hasChanged |= this.resetScore(id);
		}
		return hasChanged;
	}

	// Weaker from far away. distance: flown by the bullet
	static double getKnockback(GunSettings gun, double distance) {
		return gun.knockback.get() * (1 - gun.falloff.get() / 100 * Math.min(1, distance / gun.range.get()));
	}

	private static <T> List<T> getLast(List<T> list, int maximum) {
		return new ArrayList<T>(list.subList(Math.max(0, list.size() - maximum), list.size()));
	}

	// What the host sends to a player: only what it can see. lastInput: number of the last input of this player that was used,
	// newestInput: the last one that arrived, or null. If it still waits, the player already looks there on its screen.
	public Snapshot createSnapshot(int id, int lastInput, PlayerInput newestInput) {
		Player viewer = this.players.get(id);
		Sight sight = new Sight(this.config, this.map, viewer, newestInput == null ? viewer.getAngle() : newestInput.getAimAngle());
		Map<Integer, Snapshot.Position> others = new LinkedHashMap<Integer, Snapshot.Position>();
		for(Map.Entry<Integer, Player> entry: this.players.entrySet()) {
			Player other = entry.getValue();
			LifeState life = other.getLife();
			if(entry.getKey() != id && !life.isDead() && (sight.sees(other) || other.isHighlighted() && !viewer.isBlind())) {
				others.put(entry.getKey(), new Snapshot.Position(other.getX(), other.getY(), other.getAngle(), other.isShownInvulnerable(), life.isUnbreakable(), life.spawnNumber, other.getShownEffect(), other.isHighlighted()));
			}
		}
		List<Flight> flights = new ArrayList<Flight>();
		for(Bullet bullet: this.lastBullets) {
			// The player already knows its own ones
			Flight flight = bullet.getShot().shooterId == id ? null : this.createFlight(bullet, sight);
			if(flight != null) {
				flights.add(flight);
			}
		}
		List<Hit> hits = new ArrayList<Hit>();
		for(Hit hit: this.lastHits) {
			if(hit.shooterId == id) {
				hits.add(hit);
			}
		}
		List<GroundItem> items = this.groundItems.getAll();
		items.removeIf(item -> viewer.getLife().isDead() || !this.canPickUp(viewer, item) && !sight.sees(item.x, item.y, GroundItems.RADIUS * 2));
		List<ProjectileState> projectiles = this.projectiles.getAll();
		projectiles.removeIf(projectile -> projectile.throwerId != id && !sight.sees(projectile.x, projectile.y, this.getShownSize(projectile)));
		return new Snapshot(this.tick, lastInput, viewer.getState(), others, flights, Match.getLast(hits, Match.MAX_HITS), items, projectiles);
	}

	// What has just been seen of it, or null
	private Flight createFlight(Bullet bullet, Sight sight) {
		int age = this.tick - bullet.getShot().tick;
		double distance = bullet.getDistanceAt(age);
		double[] part = sight.findSeenPart(bullet, bullet.getDistanceAt(age - Match.REPEAT_TICKS), distance);
		return part == null ? null : bullet.createFlight(part[0], part[1], part[1] == distance);
	}

	// Same, for the targets of the training ground
	public List<TargetState> createTargetStates(int id) {
		Player viewer = this.players.get(id);
		Sight sight = new Sight(this.config, this.map, viewer, viewer.getAngle());
		List<TargetState> result = new ArrayList<TargetState>();
		for(Target target: this.targets.getAll()) {
			if(target.isTouchable() && sight.sees(target)) {
				result.add(target.getState());
			}
		}
		return result;
	}

	private double getShownSize(ProjectileState projectile) {
		return projectile.effect != null && projectile.isLanded ? this.config.getEffect(projectile.effect).areaRadius.get() * 2 : this.config.getThrowableRadius() * 4;
	}

	// The near guns are in the list even without looking at them. A bit farther, because the player moves before this arrives.
	private boolean canPickUp(Player viewer, GroundItem item) {
		return item instanceof GroundGun && GroundItems.getDistance(item, viewer) <= this.config.pickupDistance.get() * Match.PICKUP_MARGIN;
	}

// ======================================================================================================================================================

	// Since the start
	public double getElapsedSecond() {
		return this.tick * Match.TICK_SECOND;
	}

	public MatchConfig getConfig() {
		return this.config;
	}

	public GridMap getMap() {
		return this.map;
	}

	// By player id, only those who are here
	public Map<Integer, Score> getScores() {
		return new LinkedHashMap<Integer, Score>(this.scores);
	}

	// True if a score has changed since the last call
	public boolean takeScoreChange() {
		boolean result = this.hasScoreChanged;
		this.hasScoreChanged = false;
		return result;
	}

	// Next event that was not read yet, or null
	public MatchEvent pollEvent() {
		return this.events.poll();
	}

	// Next explosion that was not told yet, or null
	public Explosion pollExplosion() {
		return this.explosions.poll();
	}

	// Next damage that was not told yet, or null. Only for its attacker
	public DamageNumber pollDamage() {
		return this.damageNumbers.poll();
	}

	// What this player has heard from the others since the last call
	public List<Noise> takeNoises(int id) {
		return this.noises.take(id);
	}

	// True if this player must be told. The thrower always is: it already calculates what it threw.
	public boolean isTold(int id, Explosion explosion) {
		Player viewer = this.players.get(id);
		return id == explosion.throwerId || new Sight(this.config, this.map, viewer, viewer.getAngle()).sees(explosion.x, explosion.y, this.config.getThrowable(explosion.type).blastRadius.get() * 2);
	}

	// Next destructible that has changed, or null
	public DestructibleState pollDestructibleChange() {
		return this.destructibles.pollChange();
	}

	// Everywhere on the map
	GroundItems getGroundItems() {
		return this.groundItems;
	}

	Targets getTargets() {
		return this.targets;
	}

	Projectiles getProjectiles() {
		return this.projectiles;
	}

	public Player getPlayer(int id) {
		return this.players.get(id);
	}
}
