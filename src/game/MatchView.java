package game;

import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;

import config.MatchConfig;

// The match as one player sees it. The host decides everything, but its answers take time:
// - the own player moves at once, then is corrected if the host does not agree
// - the others are shown a bit in the past, between two known positions
public class MatchView {
	// Inputs without an answer. Above this the connection is stuck, and the player stops moving.
	public static final int MAX_PENDING_INPUTS = 100;
	private static final int MAX_SNAPSHOTS = 200;
	// Only the last ones are kept if nobody reads them
	private static final int MAX_NOISES = 200;
	// If the clock of the host is further than this, it is not corrected little by little
	private static final int MAX_CLOCK_ERROR = 50;
	private static final double CLOCK_CORRECTION = 0.1;

	// A stopped bullet is remembered for this long: the next snapshots still have it, and it must not leave again
	private static final int MEMORY_TICKS = Match.REPEAT_TICKS * 4;
	public static final int IMPACT_TICKS = 15;

	public static class BulletView {
		private final Bullet bullet;
		private int stoppedTicks = 0;
		private boolean isStarted = false;

		private BulletView(Bullet bullet) {
			this.bullet = bullet;
		}

		private void tick() {
			this.stoppedTicks = this.isStarted && this.bullet.isStopped() ? this.stoppedTicks + 1 : 0;
		}

		public Bullet getBullet() {
			return this.bullet;
		}

		public boolean isFlying() {
			return this.isStarted && !this.bullet.isStopped();
		}

		// From 0 to 1 after it touched something, else -1
		public double getImpactProgress() {
			boolean isVisible = this.bullet.isStopped() && this.bullet.isStoppedByObject() && this.stoppedTicks <= MatchView.IMPACT_TICKS;
			return isVisible ? (double) this.stoppedTicks / MatchView.IMPACT_TICKS : -1;
		}
	}

	private final int playerId;
	private final MatchConfig config;
	private final GridMap map;
	private final double delayTicks;

	private Player player = null;
	private PlayerState correction = null;
	private final ArrayDeque<PlayerInput> pendingInputs = new ArrayDeque<PlayerInput>();
	private int firstPendingInput = 1;

	private final ArrayDeque<Snapshot> snapshots = new ArrayDeque<Snapshot>();
	private final Map<Integer, Player> others = new LinkedHashMap<Integer, Player>();
	// The own bullets are not in the snapshots yet when they leave: they are calculated here, like the own player.
	// By shot: see Shot.getKey.
	private final Map<Long, List<BulletView>> ownBullets = new LinkedHashMap<Long, List<BulletView>>();
	// The others follow the clock of the host. By number of the bullet: one for each part of its flight that is in view
	private final Map<Integer, List<BulletView>> otherBullets = new LinkedHashMap<Integer, List<BulletView>>();
	private final ProjectileViews projectiles = new ProjectileViews();
	// From the oldest to the newest
	private final ArrayDeque<DamageNumber> damages = new ArrayDeque<DamageNumber>();
	private final ArrayDeque<Noise> noises = new ArrayDeque<Noise>();
	// Those of the player itself: the host does not tell them
	private final ArrayDeque<Noise> ownNoises = new ArrayDeque<Noise>();
	// Pixels walked since the last step
	private double walked = 0;
	private List<GroundItem> groundItems = Collections.emptyList();
	private List<TargetState> targets = Collections.emptyList();
	// Id of the near gun that the player chose, or 0 for the closest one
	private int chosenGun = 0;
	private int lastTick = -1;
	private int lastFlightTick = -1;
	private double hostTick = 0;
	private double shownTick = 0;

	// playerId: the own one, config: the one of the host
	public MatchView(int playerId, MatchConfig config, GridMap map) {
		this.playerId = playerId;
		this.config = config;
		this.map = map;
		this.delayTicks = config.smoothingDelay.get() * Match.TICK_SPEED;
	}

// ======================================================================================================================================================

	public void addSnapshot(Snapshot snapshot) {
		// They can arrive in another order
		if(snapshot.getTick() <= this.lastTick) {
			return;
		}
		double clockError = snapshot.getTick() - this.hostTick;
		if(this.lastTick == -1 || Math.abs(clockError) > MatchView.MAX_CLOCK_ERROR) {
			this.hostTick = snapshot.getTick();
		} else {
			this.hostTick += clockError * MatchView.CLOCK_CORRECTION;
		}
		this.lastTick = snapshot.getTick();

		this.snapshots.add(snapshot);
		if(this.snapshots.size() > MatchView.MAX_SNAPSHOTS) {
			this.snapshots.poll();
		}

		while(!this.pendingInputs.isEmpty() && this.firstPendingInput <= snapshot.getLastInput()) {
			this.pendingInputs.poll();
			this.firstPendingInput++;
		}
		this.stopOwnBullets(snapshot);
		this.correction = snapshot.getOwnState();
		if(this.player == null) {
			this.player = Match.createPlayer(this.config, this.correction.x, this.correction.y);
		}
	}

	private void stopOwnBullets(Snapshot snapshot) {
		for(Hit hit: snapshot.getHits()) {
			List<BulletView> views = this.ownBullets.get(Shot.getKey(hit.shooterId, hit.inputNumber));
			if(views != null && hit.pellet < views.size()) {
				views.get(hit.pellet).bullet.stopAt(hit.distance);
			}
		}
	}

	// tick: of the host. Of the bullets of the others
	public void addFlights(int tick, List<Flight> flights) {
		// They can arrive in another order
		if(tick <= this.lastFlightTick) {
			return;
		}
		this.lastFlightTick = tick;
		for(Flight flight: flights) {
			List<BulletView> views = this.otherBullets.computeIfAbsent(flight.number, number -> new ArrayList<BulletView>());
			BulletView last = views.isEmpty() ? null : views.get(views.size() - 1);
			if(last != null && last.bullet.continuesWith(flight)) {
				last.bullet.update(flight);
			} else {
				views.add(new BulletView(new Bullet(flight, this.config, this.map)));
			}
		}
	}

	private List<BulletView> createBullets(Shot shot) {
		List<BulletView> result = new ArrayList<BulletView>();
		for(Bullet bullet: Bullet.create(shot, this.config, this.map)) {
			result.add(new BulletView(bullet));
		}
		return result;
	}

	private static List<BulletView> getAll(Map<?, List<BulletView>> bullets) {
		List<BulletView> result = new ArrayList<BulletView>();
		bullets.values().forEach(result::addAll);
		return result;
	}

	// Once all its bullets have stopped for a while
	private static void removeOld(Map<?, List<BulletView>> bullets) {
		bullets.values().removeIf(views -> views.stream().allMatch(view -> view.stoppedTicks > MatchView.MEMORY_TICKS));
	}

	// tick: of the host. All those that the player can see
	public void addProjectiles(int tick, List<ProjectileState> states) {
		this.projectiles.add(tick, states);
	}

	public void addExplosion(Explosion explosion) {
		this.projectiles.addExplosion(explosion);
	}

	public void addDamage(DamageNumber number) {
		this.damages.add(number);
	}

	// Next one that was not read yet, or null. Not before its target is shown at this place.
	public DamageNumber pollDamage() {
		return !this.damages.isEmpty() && this.damages.peek().tick <= this.shownTick ? this.damages.poll() : null;
	}

	public void addNoise(Noise noise) {
		this.noises.add(noise);
		if(this.noises.size() > MatchView.MAX_NOISES) {
			this.noises.poll();
		}
	}

	// Next one that was not read yet, or null. Not before the others are shown at the same moment.
	public Noise pollNoise() {
		if(!this.ownNoises.isEmpty()) {
			return this.ownNoises.poll();
		}
		return !this.noises.isEmpty() && this.noises.peek().tick <= this.shownTick ? this.noises.poll() : null;
	}

	private void addOwnNoise(Noise.Kind kind, Weapon weapon) {
		this.ownNoises.add(Noise.createOwn(kind, weapon, this.player));
		if(this.ownNoises.size() > MatchView.MAX_NOISES) {
			this.ownNoises.poll();
		}
	}

	// Returns false if it cannot be there
	public boolean setDestructible(DestructibleState state) {
		return this.map.setDestructible(state.x, state.y, state.hp);
	}

	// Called once per tick
	public void tick(PlayerInput input) {
		if(this.player == null) {
			return;
		}
		this.tickPlayer(input);
		this.tickOthers();
		this.tickOtherBullets();
		this.projectiles.tick(this.shownTick);
		if(this.getGunsToPickUp().stream().noneMatch(gun -> gun.id == this.chosenGun)) {
			this.chosenGun = 0;
		}
	}

	private void tickPlayer(PlayerInput input) {
		double oldX = this.player.getX();
		double oldY = this.player.getY();
		int oldSpawnNumber = this.player.getLife().spawnNumber;
		if(this.correction != null) {
			// The inputs that the host did not know yet are done again from its position.
			// Most of the time, this ends exactly where the player already was.
			this.player.setState(this.correction);
			this.correction = null;
			for(PlayerInput pending: this.pendingInputs) {
				this.player.tick(Match.TICK_SECOND, pending, this.map);
				this.player.guessEffects();
			}
		}
		this.tickOwnBullets();
		if(this.pendingInputs.size() < MatchView.MAX_PENDING_INPUTS) {
			this.pendingInputs.add(input);
			// Only here: the inputs that are done again have already shot
			int inputNumber = this.firstPendingInput + this.pendingInputs.size() - 1;
			Noises.Before before = new Noises.Before(this.player);
			boolean isShooting = this.player.tick(Match.TICK_SECOND, input, this.map);
			if(!this.player.getLife().isDead()) {
				before.findNoises(this.player, isShooting).forEach(kind -> this.addOwnNoise(kind, Noises.getWeapon(kind, this.player)));
				this.walked += this.player.getWalkedDistance();
				if(this.walked >= this.config.stepLength.get()) {
					this.walked = 0;
					this.addOwnNoise(Noise.Kind.STEP, null);
				}
			}
			if(isShooting) {
				List<BulletView> views = this.createBullets(this.player.createShot(this.playerId, inputNumber, 0));
				views.forEach(view -> view.isStarted = true);
				this.ownBullets.put(Shot.getKey(this.playerId, inputNumber), views);
			}
			Projectile projectile = this.player.createProjectile(this.config, this.map, this.playerId, inputNumber, input);
			if(projectile != null) {
				this.projectiles.addOwn(projectile);
				this.addOwnNoise(Noise.Kind.THROW, null);
			}
			this.player.guessEffects();
		}
		// After a respawn, it is not drawn on the way between the two places
		if(this.player.getLife().spawnNumber == oldSpawnNumber) {
			this.player.setOldPosition(oldX, oldY);
		}
	}

	private void tickOwnBullets() {
		for(BulletView view: MatchView.getAll(this.ownBullets)) {
			view.tick();
			boolean wasStopped = view.bullet.isStopped();
			view.bullet.tick(Match.TICK_SECOND);
			// The host will tell the same thing, but later. For the bullets of the others, only the host tells it.
			GridMap.Ray obstacle = !wasStopped && this.config.destructiblesBlockBullets.get() ? view.bullet.findDestructible(this.map) : null;
			if(obstacle != null) {
				view.bullet.stopAt(view.bullet.getDistance(0) + obstacle.distance);
			}
		}
		MatchView.removeOld(this.ownBullets);
	}

	// At the same moment of the match as the other players
	private void tickOtherBullets() {
		for(BulletView view: MatchView.getAll(this.otherBullets)) {
			double age = this.shownTick - view.bullet.getStartTick();
			boolean wasStarted = view.isStarted;
			view.isStarted = age >= 0;
			view.tick();
			double distance = Math.max(0, age) * Match.TICK_SECOND * view.bullet.getSpeed();
			if(view.isStarted && !wasStarted) {
				// It may have been hidden until now: not drawn on the way from its start
				view.bullet.moveTo(Math.max(0, distance - view.bullet.getSpeed() * Match.TICK_SECOND));
			}
			view.bullet.moveTo(distance);
		}
		MatchView.removeOld(this.otherBullets);
	}

	private void tickOthers() {
		this.hostTick++;
		// Never goes back
		this.shownTick = Math.max(this.shownTick, this.hostTick - this.delayTicks);
		Snapshot from = this.snapshots.poll();
		while(!this.snapshots.isEmpty() && this.snapshots.peek().getTick() <= this.shownTick) {
			from = this.snapshots.poll();
		}
		Snapshot to = this.snapshots.isEmpty() ? from : this.snapshots.peek();
		this.snapshots.addFirst(from);

		double progress = 0;
		if(to != from) {
			progress = Math.max(0, (this.shownTick - from.getTick()) / (to.getTick() - from.getTick()));
		}
		Map<Integer, Snapshot.Position> positions = new LinkedHashMap<Integer, Snapshot.Position>(to.getOthers());
		// Someone who comes into view is shown at once, where it was first seen: the delay would hide it for a moment
		for(Snapshot snapshot: this.snapshots) {
			for(Map.Entry<Integer, Snapshot.Position> entry: snapshot.getOthers().entrySet()) {
				if(!from.getOthers().containsKey(entry.getKey())) {
					positions.putIfAbsent(entry.getKey(), entry.getValue());
				}
			}
		}
		this.others.keySet().retainAll(positions.keySet());
		for(Map.Entry<Integer, Snapshot.Position> entry: positions.entrySet()) {
			Snapshot.Position position = entry.getValue();
			Snapshot.Position oldPosition = from.getOthers().get(entry.getKey());
			if(oldPosition != null) {
				position = oldPosition.moveTo(position, progress);
			}
			Player other = this.others.get(entry.getKey());
			if(other == null || other.getLife().spawnNumber != position.spawnNumber) {
				other = Match.createPlayer(this.config, position.x, position.y);
				this.others.put(entry.getKey(), other);
			}
			other.moveTo(position);
		}
	}

// ======================================================================================================================================================

	// Since the start, on the clock of the host. 0 until its first answer
	public double getElapsedSecond() {
		return this.hostTick * Match.TICK_SECOND;
	}

	public MatchConfig getConfig() {
		return this.config;
	}

	public GridMap getMap() {
		return this.map;
	}

	// Null until the host tells where it is
	public Player getPlayer() {
		return this.player;
	}

	// By player id
	public Map<Integer, Player> getOthers() {
		return Collections.unmodifiableMap(this.others);
	}

	// Replaces all of them
	public void setGroundItems(List<GroundItem> items) {
		this.groundItems = items;
	}

	// Only on the training ground, at each tick
	public void setTargets(List<TargetState> targets) {
		this.targets = targets;
	}

	// Those in view
	public List<TargetState> getTargets() {
		return Collections.unmodifiableList(this.targets);
	}

	// Those in view, and the near guns
	public List<GroundItem> getGroundItems() {
		return Collections.unmodifiableList(this.groundItems);
	}

	// All the guns that the player can pick up. Always in the same order: they do not move in the list while the player walks.
	public List<GroundGun> getGunsToPickUp() {
		List<GroundGun> result = new ArrayList<GroundGun>();
		if(this.player != null) {
			for(GroundItem item: this.groundItems) {
				if(item instanceof GroundGun && GroundItems.getDistance(item, this.player) <= this.config.pickupDistance.get()) {
					result.add((GroundGun) item);
				}
			}
			result.sort(Comparator.comparingInt(gun -> gun.id));
		}
		return result;
	}

	// The chosen one of these guns, else the closest one. Null if there is none.
	public GroundGun getGunToPickUp() {
		List<GroundGun> guns = this.getGunsToPickUp();
		for(GroundGun gun: guns) {
			if(gun.id == this.chosenGun) {
				return gun;
			}
		}
		return guns.stream().min(Comparator.comparingDouble(gun -> GroundItems.getDistance(gun, this.player))).orElse(null);
	}

	// Chooses the next one of the list, and goes back to the first one after the last one.
	// The choice is kept while this gun stays near.
	public void chooseNextGun() {
		List<GroundGun> guns = this.getGunsToPickUp();
		if(!guns.isEmpty()) {
			this.chosenGun = guns.get((guns.indexOf(this.getGunToPickUp()) + 1) % guns.size()).id;
		}
	}

	// Flying, or stopped a short time ago
	public List<BulletView> getBullets() {
		List<BulletView> result = MatchView.getAll(this.ownBullets);
		result.addAll(MatchView.getAll(this.otherBullets));
		return result;
	}

	public List<ProjectileView> getProjectiles() {
		return this.projectiles.getAll();
	}

	// Only the last ones
	public List<ExplosionView> getExplosions() {
		return this.projectiles.getExplosions();
	}

	// All the inputs that the host may not have: they are sent again until it answers
	public List<PlayerInput> getPendingInputs() {
		return new ArrayList<PlayerInput>((Collection<PlayerInput>) this.pendingInputs);
	}

	public int getFirstPendingInput() {
		return this.firstPendingInput;
	}
}
