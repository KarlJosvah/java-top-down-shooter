package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import java.util.Map;
import java.util.Set;
import java.util.List;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Random;
import java.util.TreeMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.stream.Collectors;

import org.junit.Test;

import config.GunType;
import config.MatchConfig;
import config.EffectType;
import config.AccessoryType;
import config.ThrowableType;

// A host and its players, with a simulated network between them
public class MatchViewTest {
	private static final double DELTA = 1E-9;
	private static final int SNAPSHOT_TICKS = 2;

	private final MatchConfig config = new MatchConfig();

	// The players can stand anywhere, and still know each other. Nothing is in the way.
	{
		this.config.save(this.config.hideOutsideFov, false);
		this.config.save(this.config.destructiblesStartingDensity, 0.0);
		this.config.save(this.config.destructiblesMaximumDensity, 0.0);
		this.config.save(this.config.pistol.spread, 0.0);
		this.config.save(this.config.pistol.recoil, 0.0);
	}

	private final Match match = new Match(this.config, MapSize.SMALL, 3);
	private final List<Link> links = new ArrayList<Link>();
	private int hostTick = 0;
	private int nbExplosions = 0;
	private int toldDamage = 0;
	// Every shot and hit that the host decided
	private final Set<String> shots = new HashSet<String>();
	private final Set<String> hits = new HashSet<String>();

	// One player and its connection. Delays are in ticks.
	private class Link {
		private final int id;
		private final Random random;
		// Apart: the other messages keep the same delays with or without the throwables
		private final Random projectileRandom;
		private final MatchView view;
		private final InputQueue queue = new InputQueue();
		private final TreeMap<Integer, List<Runnable>> network = new TreeMap<Integer, List<Runnable>>();
		private final TreeMap<Integer, List<Runnable>> projectileNetwork = new TreeMap<Integer, List<Runnable>>();
		private final Random flightRandom;
		private final TreeMap<Integer, List<Runnable>> flightNetwork = new TreeMap<Integer, List<Runnable>>();
		private int minDelay = 0;
		private int maxDelay = 0;
		private double loss = 0;
		private boolean isCut = false;
		private int now = 0;

		private Link(int id) {
			this.id = id;
			this.view = new MatchView(id, MatchViewTest.this.config, MatchViewTest.this.match.getMap());
			this.random = new Random(id);
			this.projectileRandom = new Random(id + 1000);
			this.flightRandom = new Random(id + 2000);
			MatchViewTest.this.match.addPlayer(id);
			MatchViewTest.this.links.add(this);
		}

		private void send(Runnable arrival) {
			this.send(arrival, this.random, this.network);
		}

		private void send(Runnable arrival, Random luck, TreeMap<Integer, List<Runnable>> arrivals) {
			if(!this.isCut && luck.nextDouble() >= this.loss) {
				int time = this.now + this.minDelay + luck.nextInt(this.maxDelay - this.minDelay + 1);
				arrivals.computeIfAbsent(time, key -> new ArrayList<Runnable>()).add(arrival);
			}
		}

		private void receive() {
			while(!this.network.isEmpty() && this.network.firstKey() <= this.now) {
				List<Runnable> arrivals = this.network.pollFirstEntry().getValue();
				Collections.shuffle(arrivals, this.random);
				arrivals.forEach(Runnable::run);
			}
			while(!this.projectileNetwork.isEmpty() && this.projectileNetwork.firstKey() <= this.now) {
				this.projectileNetwork.pollFirstEntry().getValue().forEach(Runnable::run);
			}
			while(!this.flightNetwork.isEmpty() && this.flightNetwork.firstKey() <= this.now) {
				this.flightNetwork.pollFirstEntry().getValue().forEach(Runnable::run);
			}
			this.now++;
		}

		private void play(PlayerInput input) {
			this.view.tick(input);
			int first = this.view.getFirstPendingInput();
			List<PlayerInput> inputs = this.view.getPendingInputs();
			this.send(() -> this.queue.add(first, inputs));
		}

		private PlayerInput randomInput() {
			// Keeps the same direction for a while, like a real player
			Random held = new Random(this.id * 1000 + this.now / 20);
			return new PlayerInput(held.nextInt(3) - 1, held.nextInt(3) - 1, held.nextDouble() * 6 - 3, this.random.nextInt(50) == 0);
		}

		private Player getHostPlayer() {
			return MatchViewTest.this.match.getPlayer(this.id);
		}

		private double getError() {
			return Math.hypot(this.view.getPlayer().getX() - this.getHostPlayer().getX(), this.view.getPlayer().getY() - this.getHostPlayer().getY());
		}
	}

	private void tickHost() {
		for(Link link: this.links) {
			link.receive();
			int number = link.queue.getLastInput() + 1;
			for(PlayerInput input: link.queue.take()) {
				this.match.tickPlayer(link.id, number++, input);
			}
		}
		this.match.tick();
		this.hostTick++;
		Explosion explosion = null;
		while((explosion = this.match.pollExplosion()) != null) {
			// Always arrives, like on TCP
			for(Link link: this.links) {
				Explosion told = explosion;
				link.projectileNetwork.computeIfAbsent(link.now + link.maxDelay, key -> new ArrayList<Runnable>()).add(() -> link.view.addExplosion(told));
			}
			this.nbExplosions++;
		}
		DamageNumber damage = null;
		while((damage = this.match.pollDamage()) != null) {
			DamageNumber told = damage;
			this.toldDamage += told.damage;
			for(Link link: this.links) {
				if(link.id == told.attackerId) {
					link.projectileNetwork.computeIfAbsent(link.now + link.maxDelay, key -> new ArrayList<Runnable>()).add(() -> link.view.addDamage(told));
				}
			}
		}
		for(Link link: this.links) {
			Snapshot snapshot = this.match.createSnapshot(link.id, 0, null);
			snapshot.getFlights().forEach(flight -> this.shots.add(flight.number + ""));
			snapshot.getHits().forEach(hit -> this.hits.add(hit.shooterId + " " + hit.inputNumber));
		}
		if(this.hostTick % MatchViewTest.SNAPSHOT_TICKS == 0) {
			for(Link link: this.links) {
				Snapshot snapshot = this.match.createSnapshot(link.id, link.queue.getLastInput(), link.queue.getNewest());
				link.send(() -> link.view.addSnapshot(snapshot));
				link.send(() -> link.view.addFlights(snapshot.getTick(), snapshot.getFlights()), link.flightRandom, link.flightNetwork);
				link.send(() -> link.view.addProjectiles(snapshot.getTick(), snapshot.getProjectiles()), link.projectileRandom, link.projectileNetwork);
			}
		}
	}

	private static PlayerInput still() {
		return new PlayerInput(0, 0, 0, false);
	}

	private void playStill(int nbTicks) {
		for(int i = 0; i < nbTicks; i++) {
			this.tickHost();
			this.links.forEach(link -> link.play(MatchViewTest.still()));
		}
	}

// ======================================================================================================================================================

	@Test
	public void ownPlayerNeverWaitsAndIsNeverCorrected() {
		Link link = new Link(1);
		link.minDelay = 2;
		link.maxDelay = 8;
		link.loss = 0.2;
		this.playStill(50);
		// The same player, without any network
		Player alone = Match.createPlayer(this.config, link.view.getPlayer().getX(), link.view.getPlayer().getY());
		for(int i = 0; i < 5000; i++) {
			this.tickHost();
			PlayerInput input = link.randomInput();
			link.play(input);
			alone.tick(Match.TICK_SECOND, input, this.match.getMap());
			assertEquals("tick " + i, alone.getX(), link.view.getPlayer().getX(), MatchViewTest.DELTA);
			assertEquals("tick " + i, alone.getY(), link.view.getPlayer().getY(), MatchViewTest.DELTA);
			assertEquals(alone.getDodgeCharges(), link.view.getPlayer().getDodgeCharges());
		}
		this.playStill(50);
		assertEquals(0, link.getError(), MatchViewTest.DELTA);
	}

	@Test
	public void othersMoveSmoothlyOnABadNetwork() {
		Link walker = new Link(1);
		Link watcher = new Link(2);
		for(Link link: this.links) {
			link.minDelay = 1;
			link.maxDelay = 4;
			link.loss = 0.1;
		}
		this.playStill(100);
		double speed = this.config.movementSpeed.get() * Match.TICK_SECOND;
		int nbJumps = 0;
		for(int i = 0; i < 5000; i++) {
			this.tickHost();
			PlayerInput input = walker.randomInput();
			walker.play(new PlayerInput(input.getDirectionX(), input.getDirectionY(), input.getAimAngle(), false));
			watcher.play(MatchViewTest.still());
			Player shown = watcher.view.getOthers().get(1);
			double moved = Math.hypot(shown.getX() - shown.getX(0), shown.getY() - shown.getY(0));
			assertTrue("tick " + i + ": " + moved, moved <= speed * 4);
			nbJumps += moved > speed * 2 ? 1 : 0;
			// Never far behind
			double late = Math.hypot(shown.getX() - walker.getHostPlayer().getX(), shown.getY() - walker.getHostPlayer().getY());
			assertTrue("tick " + i + ": " + late, late < speed * 30);
		}
		assertTrue(nbJumps + " jumps", nbJumps < 5000 / 20);
		this.playStill(100);
		assertEquals(walker.getHostPlayer().getX(), watcher.view.getOthers().get(1).getX(), MatchViewTest.DELTA);
		assertEquals(walker.getHostPlayer().getY(), watcher.view.getOthers().get(1).getY(), MatchViewTest.DELTA);
	}

	// Its inputs arrive in bursts, but the host must not make it jump
	@Test
	public void playerWithABadNetworkMovesSmoothlyForTheOthers() {
		Link walker = new Link(1);
		walker.minDelay = 4;
		walker.maxDelay = 12;
		walker.loss = 0.1;
		Link watcher = new Link(2);
		this.playStill(100);
		double speed = this.config.movementSpeed.get() * Match.TICK_SECOND;
		int nbJumps = 0;
		for(int i = 0; i < 5000; i++) {
			this.tickHost();
			PlayerInput input = walker.randomInput();
			walker.play(new PlayerInput(input.getDirectionX(), input.getDirectionY(), input.getAimAngle(), false));
			watcher.play(MatchViewTest.still());
			Player shown = watcher.view.getOthers().get(1);
			nbJumps += Math.hypot(shown.getX() - shown.getX(0), shown.getY() - shown.getY(0)) > speed * 1.6 ? 1 : 0;
		}
		assertTrue(nbJumps + " jumps", nbJumps < 5000 / 100);
	}

	@Test
	public void aGoodNetworkHasNoReserve() {
		Link link = new Link(1);
		link.minDelay = 1;
		link.maxDelay = 1;
		this.playStill(500);
		// The time of the network, without anything waiting at the host
		assertTrue("" + link.view.getPendingInputs().size(), link.view.getPendingInputs().size() <= 6);
		assertEquals(0, link.queue.take().size());
	}

	@Test
	public void playersAgreeAgainAfterACut() {
		Link link = new Link(1);
		link.minDelay = 1;
		link.maxDelay = 3;
		this.playStill(50);
		for(int i = 0; i < 300; i++) {
			link.isCut = i < 200;
			this.tickHost();
			link.play(link.randomInput());
			assertTrue(link.view.getPendingInputs().size() <= MatchView.MAX_PENDING_INPUTS);
		}
		// Late for a moment, but not forever
		this.playStill(600);
		assertEquals(0, link.getError(), MatchViewTest.DELTA);
		assertTrue("Still late: " + link.view.getPendingInputs().size(), link.view.getPendingInputs().size() < 15);
	}

	@Test
	public void sendingMoreInputsIsNotFaster() {
		InputQueue queue = new InputQueue();
		int nbUsed = 0;
		int number = 1;
		for(int i = 0; i < 1000; i++) {
			// Three times too many
			queue.add(number, Collections.nCopies(3, MatchViewTest.still()));
			number += 3;
			nbUsed += queue.take().size();
		}
		assertTrue(nbUsed + " inputs", nbUsed <= 1000 * 1.02 + 30);
	}

	@Test
	public void eachInputIsUsedOnceAndInOrder() {
		InputQueue queue = new InputQueue();
		List<PlayerInput> inputs = new ArrayList<PlayerInput>();
		for(int i = 0; i < 6; i++) {
			inputs.add(new PlayerInput(0, 0, i, false));
			queue.take();
		}
		queue.add(1, inputs.subList(0, 3));
		queue.add(2, inputs.subList(1, 5));
		queue.add(1, inputs.subList(0, 2));
		queue.add(6, inputs.subList(5, 6));
		for(int i = 0; i < 6; i++) {
			assertEquals(inputs.subList(i, i + 1), queue.take());
			assertEquals(i + 1, queue.getLastInput());
		}
		assertEquals(0, queue.take().size());
		queue.add(Integer.MAX_VALUE, inputs);
		assertEquals(1, queue.take().size());
		queue.add(Integer.MIN_VALUE, inputs);
		assertEquals(0, queue.take().size());
	}

	@Test
	public void everyoneSeesTheSameBulletsOnABadNetwork() {
		Link shooter = new Link(1);
		Link watcher = new Link(2);
		for(Link link: this.links) {
			link.minDelay = 2;
			link.maxDelay = 8;
			link.loss = 0.2;
		}
		this.playStill(50);
		Set<MatchView.BulletView> own = new HashSet<MatchView.BulletView>();
		Set<MatchView.BulletView> seen = new HashSet<MatchView.BulletView>();
		int nbShotsAtOnce = 0;
		for(int i = 0; i < 3000; i++) {
			this.tickHost();
			PlayerInput move = shooter.randomInput();
			int magazine = shooter.view.getPlayer().getGunState().magazine;
			int nbBullets = shooter.view.getBullets().size();
			shooter.play(new PlayerInput(move.getDirectionX(), move.getDirectionY(), move.getAimAngle(), move.isDodging(), i % 25 < 3, i % 400 == 399));
			if(shooter.view.getPlayer().getGunState().magazine < magazine) {
				nbShotsAtOnce++;
				assertTrue(shooter.view.getBullets().size() >= nbBullets);
			}
			watcher.play(MatchViewTest.still());
			own.addAll(shooter.view.getBullets());
			watcher.view.getBullets().stream().filter(MatchView.BulletView::isFlying).forEach(seen::add);
		}
		this.playStill(300);
		assertTrue("" + this.shots.size(), this.shots.size() > 60);
		assertEquals(this.shots.size(), nbShotsAtOnce);
		assertEquals(this.shots.size(), own.size());
		// A shot right against a wall can start and stop between two ticks
		assertTrue(seen.size() + " of " + this.shots.size(), seen.size() <= this.shots.size() && seen.size() >= this.shots.size() * 0.9);
		assertEquals(shooter.getHostPlayer().getGunState().ammo, shooter.view.getPlayer().getGunState().ammo);
		assertEquals(shooter.getHostPlayer().getGunState().magazine, shooter.view.getPlayer().getGunState().magazine);
		// Nothing is kept forever
		assertEquals(0, shooter.view.getBullets().size() + watcher.view.getBullets().size());
	}

	@Test
	public void hitBulletStopsForEveryone() {
		Link shooter = new Link(1);
		Link target = new Link(2);
		shooter.minDelay = 1;
		shooter.maxDelay = 1;
		Player hostShooter = shooter.getHostPlayer();
		double angle = this.match.getMap().getWallDistance(hostShooter.getX(), hostShooter.getY(), 1, 0, 500) > 300 ? 0 : Math.PI;
		PlayerState old = target.getHostPlayer().getState();
		target.getHostPlayer().setState(new PlayerState(hostShooter.getX() + Math.cos(angle) * 200, hostShooter.getY(), 0, 0, 0, old.getDodgeCooldowns(), old.guns, old.life, 0, 0));
		this.playStill(50);
		shooter.play(new PlayerInput(0, 0, angle, false, true, false));
		this.playStill(45);
		assertEquals(1, this.hits.size());
		for(Link link: this.links) {
			assertEquals(1, link.view.getBullets().size());
			Bullet bullet = link.view.getBullets().get(0).getBullet();
			assertTrue(bullet.isStopped() && bullet.isStoppedByObject());
			assertEquals(200 - 19 - 4, bullet.getDistance(1), 0.001);
		}
	}

	@Test
	public void deathAndRespawnLookTheSameOnABadNetwork() {
		this.config.save(this.config.pistol.damage, 1000);
		this.config.save(this.config.spawnImmunity, 0.0);
		this.config.save(this.config.respawnDelay, 1.0);
		Link shooter = new Link(1);
		Link target = new Link(2);
		for(Link link: this.links) {
			link.minDelay = 2;
			link.maxDelay = 8;
			link.loss = 0.2;
		}
		this.playStill(50);
		for(int round = 0; round < 10; round++) {
			Player hostTarget = target.getHostPlayer();
			int spawnNumber = hostTarget.getLife().spawnNumber;
			hostTarget.takeHit(1000, 0, 0);
			double deathX = hostTarget.getX();
			double deathY = hostTarget.getY();
			boolean wasDead = false;
			boolean wasGone = false;
			for(int i = 0; i < 200; i++) {
				this.tickHost();
				shooter.play(MatchViewTest.still());
				// It keeps trying to move
				target.play(target.randomInput());
				Player own = target.view.getPlayer();
				wasDead |= own.getLife().isDead();
				wasGone |= shooter.view.getOthers().isEmpty();
				// Never drawn between the death and the new place
				assertTrue(Math.hypot(own.getX() - own.getX(0), own.getY() - own.getY(0)) < 60);
				for(Player other: shooter.view.getOthers().values()) {
					assertTrue(Math.hypot(other.getX() - other.getX(0), other.getY() - other.getY(0)) < 60);
				}
			}
			assertTrue(wasDead && wasGone);
			assertEquals(spawnNumber + 1, hostTarget.getLife().spawnNumber);
			assertTrue(Math.hypot(hostTarget.getX() - deathX, hostTarget.getY() - deathY) > 100);
			this.playStill(100);
			assertEquals(hostTarget.getX(), target.view.getPlayer().getX(), 0);
			assertEquals(hostTarget.getY(), target.view.getPlayer().getY(), 0);
			assertEquals(hostTarget.getX(), shooter.view.getOthers().get(2).getX(), 0.001);
		}
	}

	@Test
	public void pushIsTheSameOnABadNetwork() {
		this.config.save(this.config.spawnImmunity, 0.0);
		this.config.save(this.config.playerHp, 10000);
		Link target = new Link(1);
		target.minDelay = 2;
		target.maxDelay = 8;
		target.loss = 0.2;
		this.playStill(50);
		double longestMove = 0;
		for(int i = 0; i < 2000; i++) {
			if(i % 20 == 0) {
				target.getHostPlayer().takeHit(1, 30, i);
			}
			this.tickHost();
			target.play(target.randomInput());
			Player own = target.view.getPlayer();
			longestMove = Math.max(longestMove, Math.hypot(own.getX() - own.getX(0), own.getY() - own.getY(0)));
		}
		// The push is only known after a while: then a part of it is done at once
		assertTrue("" + longestMove, longestMove < 60);
		this.playStill(200);
		assertEquals(100, target.view.getPlayer().getLife().hitNumber);
		assertEquals(target.getHostPlayer().getX(), target.view.getPlayer().getX(), 0);
		assertEquals(target.getHostPlayer().getY(), target.view.getPlayer().getY(), 0);
	}

	// A lost input can be a shot
	@Test
	public void shortCutLosesNoInput() {
		InputQueue queue = new InputQueue();
		int number = 1;
		int nbUsed = 0;
		for(int i = 0; i < 20; i++) {
			// Nothing during 0.4 second, then everything together
			for(int j = 0; j < 40; j++) {
				nbUsed += queue.take().size();
			}
			queue.add(number, Collections.nCopies(40, MatchViewTest.still()));
			number += 40;
		}
		for(int i = 0; i < 100; i++) {
			int nbInputs = queue.take().size();
			assertTrue(nbInputs <= 3);
			nbUsed += nbInputs;
		}
		assertEquals(800, nbUsed);
	}

	@Test
	public void playersComeAndGo() {
		Link first = new Link(1);
		this.playStill(50);
		assertEquals(0, first.view.getOthers().size());
		Link second = new Link(2);
		this.playStill(50);
		assertNotNull(first.view.getOthers().get(2));
		assertNotNull(second.view.getOthers().get(1));
		this.links.remove(second);
		this.match.removePlayer(2);
		this.playStill(50);
		assertEquals(0, first.view.getOthers().size());
	}

	@Test
	public void anglesTurnTheShortWay() {
		Snapshot.Position middle = new Snapshot.Position(0, 0, 3).moveTo(new Snapshot.Position(10, 20, -3), 0.5);
		assertEquals(5, middle.x, MatchViewTest.DELTA);
		assertEquals(10, middle.y, MatchViewTest.DELTA);
		assertEquals(-1, Math.cos(middle.angle), 0.001);
	}

	@Test
	public void mapIsTheSameAfterTheNetwork() {
		for(MapSize size: MapSize.values()) {
			GridMap map = new Match(this.config, size, 5).getMap();
			GridMap copy = GridMap.fromBytes(map.getWidth(), map.getHeight(), map.getTileSize(), map.toBytes());
			for(int x = -1; x <= map.getWidth(); x++) {
				for(int y = -1; y <= map.getHeight(); y++) {
					assertEquals(map.isWall(x, y), copy.isWall(x, y));
				}
			}
		}
	}

	// By input and pellet, or by number for the ones of the others
	private static void addAngles(Map<String, Double> angles, List<Bullet> bullets) {
		for(Bullet bullet: bullets) {
			String key = bullet.getShot() == null ? "" + bullet.getNumber() : bullet.getShot().inputNumber + " " + bullet.getPellet();
			Double old = angles.put(key, bullet.getAngle());
			assertTrue(old == null || old == bullet.getAngle());
		}
	}

	private static void addFlights(Map<String, Double> angles, List<Flight> flights) {
		for(Flight flight: flights) {
			Double old = angles.put("" + flight.number, flight.angle);
			assertTrue(old == null || old == flight.angle);
		}
	}

	private static List<Double> sort(Map<String, Double> angles) {
		return angles.values().stream().sorted().collect(Collectors.toList());
	}

	@Test
	public void everyGunGivesTheSameBulletsToEveryone() {
		for(GunType type: GunType.values()) {
			// Another match each time
			new MatchViewTest().checkGun(type);
		}
	}

	private void checkGun(GunType type) {
		this.config.save(this.config.startingGun, type);
		this.config.save(this.config.pistol.spread, 1.5);
		this.config.save(this.config.pistol.recoil, 1.5);
		this.config.save(this.config.playerHp, 10000);
		Link shooter = new Link(1);
		Link watcher = new Link(2);
		for(Link link: this.links) {
			link.minDelay = 2;
			link.maxDelay = 8;
			link.loss = 0.2;
		}
		this.playStill(50);
		Map<String, Double> host = new HashMap<String, Double>();
		Map<String, Double> own = new HashMap<String, Double>();
		Map<String, Double> seen = new HashMap<String, Double>();
		for(int i = 0; i < 1500; i++) {
			this.tickHost();
			MatchViewTest.addFlights(host, this.match.createSnapshot(2, 0, null).getFlights());
			PlayerInput move = shooter.randomInput();
			// The last ones have the time to arrive
			shooter.play(new PlayerInput(move.getDirectionX(), move.getDirectionY(), move.getAimAngle(), move.isDodging(), i < 1400 && i % 100 < 60 && (type == GunType.ASSAULT_RIFLE || i % 4 < 2), false));
			watcher.play(MatchViewTest.still());
			MatchViewTest.addAngles(own, shooter.view.getBullets().stream().map(MatchView.BulletView::getBullet).collect(Collectors.toList()));
			MatchViewTest.addAngles(seen, watcher.view.getBullets().stream().map(MatchView.BulletView::getBullet).collect(Collectors.toList()));
		}
		assertTrue(type + " " + host.size(), host.size() >= 10);
		assertEquals(type.toString(), MatchViewTest.sort(host), MatchViewTest.sort(own));
		assertEquals(type.toString(), host, seen);
	}

	private static String describe(Player player) {
		GunSlotsState guns = player.getGunSlots();
		String result = guns.selected + " " + guns.switchLeft;
		for(int i = 0; i < guns.getNbSlots(); i++) {
			GunState gun = guns.getGun(i);
			result += gun == null ? ", -" : ", " + gun.type + " " + gun.magazine + " " + gun.ammo + " " + gun.cooldown + " " + gun.reloadLeft + " " + gun.recoil + " " + gun.accessories;
		}
		return result;
	}

	@Test
	public void gunsStayTheSameForTheHostOnABadNetwork() {
		this.config.save(this.config.playerHp, 10000);
		Link link = new Link(1);
		link.minDelay = 2;
		link.maxDelay = 8;
		link.loss = 0.2;
		this.playStill(50);
		Map<String, Double> host = new HashMap<String, Double>();
		Map<String, Double> own = new HashMap<String, Double>();
		// Sees all the shots of the first player
		this.config.save(this.config.hideOutsideFov, false);
		new Link(2);
		Set<String> held = new HashSet<String>();
		for(int i = 0; i < 6000; i++) {
			if(i % 150 == 0) {
				GunType type = GunType.values()[i / 150 % GunType.values().length];
				this.match.getGroundItems().addGun(new GunState(type, 5, 40, 0, 0, 0, true), link.getHostPlayer().getX(), link.getHostPlayer().getY());
			}
			// Collected while it walks and shoots
			if(i % 200 == 90) {
				this.match.getGroundItems().addAmmo(Map.of(GunType.values()[i / 200 % GunType.values().length], 7), link.getHostPlayer().getX(), link.getHostPlayer().getY());
			}
			this.tickHost();
			// On TCP: a bit late, but never lost
			if(i % 5 == 0) {
				link.view.setGroundItems(this.match.createSnapshot(1, 0, null).getGroundItems());
			}
			MatchViewTest.addFlights(host, this.match.createSnapshot(2, 0, null).getFlights());
			PlayerInput move = link.randomInput();
			GroundGun near = i % 60 == 20 ? link.view.getGunToPickUp() : null;
			// The last ones have the time to arrive
			boolean isPlaying = i < 5850;
			link.play(new PlayerInput(move.getDirectionX(), move.getDirectionY(), move.getAimAngle(), false, isPlaying && i % 100 < 70, false, isPlaying && i % 77 == 0, isPlaying && i % 500 == 499, isPlaying && near != null ? near.id : 0));
			this.links.get(1).play(MatchViewTest.still());
			MatchViewTest.addAngles(own, link.view.getBullets().stream().filter(view -> view.getBullet().getShot() != null).map(MatchView.BulletView::getBullet).collect(Collectors.toList()));
			if(link.getHostPlayer().getGunState() != null) {
				held.add(link.getHostPlayer().getGunState().type.toString());
			}
		}
		assertTrue(held.toString(), held.size() >= 5);
		assertTrue("" + host.size(), host.size() > 50);
		assertEquals(MatchViewTest.sort(host), MatchViewTest.sort(own));
		assertEquals(MatchViewTest.describe(link.getHostPlayer()), MatchViewTest.describe(link.view.getPlayer()));
	}

	private void setGuns(Link link, int... idsAndDistances) {
		List<GroundItem> guns = new ArrayList<GroundItem>();
		// It is not in the list
		guns.add(new GroundAmmo(1, List.of(GunType.SMG), link.view.getPlayer().getX(), link.view.getPlayer().getY()));
		for(int i = 0; i < idsAndDistances.length; i += 2) {
			guns.add(new GroundGun(idsAndDistances[i], GunType.SMG, link.view.getPlayer().getX() + idsAndDistances[i + 1], link.view.getPlayer().getY()));
		}
		link.view.setGroundItems(guns);
	}

	private static String describeList(Link link) {
		GroundGun chosen = link.view.getGunToPickUp();
		return link.view.getGunsToPickUp().stream().map(gun -> gun.id + (gun == chosen ? "*" : "")).collect(Collectors.joining(" "));
	}

	@Test
	public void rightClickGoesThroughTheNearGuns() {
		Link link = new Link(1);
		link.view.chooseNextGun();
		assertEquals("", MatchViewTest.describeList(link));
		this.playStill(10);
		link.view.chooseNextGun();
		// The 4 is too far. The closest one is chosen first.
		this.setGuns(link, 9, 30, 2, -50, 4, 61, 5, 10);
		assertEquals("2 5* 9", MatchViewTest.describeList(link));
		link.view.chooseNextGun();
		assertEquals("2 5 9*", MatchViewTest.describeList(link));
		link.view.chooseNextGun();
		assertEquals("2* 5 9", MatchViewTest.describeList(link));
		link.view.chooseNextGun();
		assertEquals("2 5* 9", MatchViewTest.describeList(link));
	}

	@Test
	public void chosenGunIsKeptWhileItIsNear() {
		Link link = new Link(1);
		this.playStill(10);
		this.setGuns(link, 2, 10, 5, 40);
		link.view.chooseNextGun();
		assertEquals("2 5*", MatchViewTest.describeList(link));
		// Another one falls closer
		this.setGuns(link, 2, 10, 5, 50, 7, 1);
		this.playStill(10);
		assertEquals("2 5* 7", MatchViewTest.describeList(link));
		// Someone else took it, or it is too far now. The choice is forgotten, even if it comes back.
		this.setGuns(link, 2, 10, 5, 70, 7, 1);
		this.playStill(1);
		assertEquals("2 7*", MatchViewTest.describeList(link));
		this.setGuns(link, 2, 10, 5, 50, 7, 1);
		assertEquals("2 5 7*", MatchViewTest.describeList(link));
	}

	// Found while playing: the player only knows it later, but then calculates the same as the host again
	@Test
	public void accessoriesStayTheSameForTheHostOnABadNetwork() {
		Link link = new Link(1);
		link.minDelay = 2;
		link.maxDelay = 8;
		link.loss = 0.2;
		this.config.save(this.config.pistol.recoil, 1.5);
		this.playStill(50);
		for(AccessoryType type: AccessoryType.values()) {
			this.match.getGroundItems().addGun(new GunState(GunType.SMG, 30, 1000, 0, 0, 0, true), link.getHostPlayer().getX(), link.getHostPlayer().getY());
			for(int i = 0; i < 600; i++) {
				if(i == 100) {
					this.match.getGroundItems().addAccessory(type, link.getHostPlayer().getX(), link.getHostPlayer().getY());
				}
				this.tickHost();
				link.view.setGroundItems(this.match.createSnapshot(1, 0, null).getGroundItems());
				GroundGun near = i == 20 ? link.view.getGunToPickUp() : null;
				link.play(new PlayerInput(0, 0, 0, false, i < 500, i == 300, i == 60, false, near != null ? near.id : 0));
			}
			assertEquals(MatchViewTest.describe(link.getHostPlayer()), MatchViewTest.describe(link.view.getPlayer()));
			// The strongest scopes do not go on these guns
			boolean isTaken = this.config.getAccessory(type).isFor(GunType.PISTOL) || this.config.getAccessory(type).isFor(GunType.SMG);
			assertEquals(MatchViewTest.describe(link.view.getPlayer()), isTaken, MatchViewTest.describe(link.view.getPlayer()).contains(type.toString()));
		}
	}

	@Test
	public void damageIsShownWhereTheTargetIsDrawnOnABadNetwork() {
		this.config.save(this.config.playerHp, 10000);
		this.config.save(this.config.damageNumbersOnlyInView, false);
		this.config.save(this.config.hideOutsideFov, false);
		this.config.save(this.config.getGun(GunType.SHOTGUN).range, 3000.0);
		// A push moves the target just after the hit
		this.config.save(this.config.getGun(GunType.SHOTGUN).knockback, 0.0);
		Link shooter = new Link(1);
		Link target = new Link(2);
		for(Link link: this.links) {
			link.minDelay = 2;
			link.maxDelay = 5;
			link.loss = 0.2;
		}
		this.playStill(250);
		int shownDamage = 0;
		Set<Integer> shots = new HashSet<Integer>();
		for(int i = 0; i < 4000; i++) {
			if(i % 500 == 0) {
				// Side by side, with a full gun
				PlayerState old = shooter.getHostPlayer().getState();
				GunSlotsState guns = new GunSlotsState(new GunState[] {new GunState(GunType.SHOTGUN, 6, 100, 0, 0, 0, false), null}, 0, 0);
				PlayerState other = target.getHostPlayer().getState();
				shooter.getHostPlayer().setState(new PlayerState(other.x, other.y, 0, 0, 0, old.getDodgeCooldowns(), guns, old.life, 0, 0));
			}
			this.tickHost();
			Player seen = shooter.view.getOthers().get(2);
			double angle = Math.atan2(seen.getY() - shooter.view.getPlayer().getY(), seen.getX() - shooter.view.getPlayer().getX());
			shooter.play(new PlayerInput(0, 0, angle, false, i < 3900 && i % 2 == 0, false));
			PlayerInput move = target.randomInput();
			target.play(new PlayerInput(move.getDirectionX(), move.getDirectionY(), 0, false));
			DamageNumber number = null;
			while((number = shooter.view.pollDamage()) != null) {
				shownDamage += number.damage;
				shots.add(number.inputNumber);
				seen = shooter.view.getOthers().get(2);
				double distance = Math.hypot(number.x - seen.getX(), number.y - seen.getY());
				assertTrue("" + distance, distance < seen.getRadius());
			}
		}
		assertEquals(this.toldDamage, shownDamage);
		assertEquals(this.toldDamage, this.match.getScores().get(1).damage);
		assertTrue("" + shots.size(), shots.size() > 15);
		assertEquals(null, target.view.pollDamage());
	}

	@Test
	public void bagActionsHappenOnceOnABadNetwork() {
		Link link = new Link(1);
		link.minDelay = 2;
		link.maxDelay = 8;
		link.loss = 0.2;
		this.playStill(50);
		for(int round = 0; round < 10; round++) {
			PlayerState old = link.getHostPlayer().getState();
			GunState[] guns = {new GunState(GunType.PISTOL, 5, 50, 0, 0, 0, true, List.of(AccessoryType.FAST_RELOAD, AccessoryType.BIG_MAGAZINE)), new GunState(GunType.SMG, 5, 50, 0, 0, 0, true)};
			ThrowableSlotsState throwables = new ThrowableSlotsState(new ThrowableType[] {ThrowableType.MINE, null}, new int[] {2, 0}, new EffectType[] {EffectType.SPEED, null, null, null, null, null}, ThrowableSlotsState.NONE, false);
			link.getHostPlayer().setState(new PlayerState(old.x, old.y, 0, 0, 0, old.getDodgeCooldowns(), new GunSlotsState(guns, 0, 0), old.life, 0, 0, old.effects, throwables, 0));
			this.playStill(100);
			int nbItems = this.match.getGroundItems().getAll().size();
			BagAction[] actions = {BagAction.move(0, AccessoryType.FAST_RELOAD), BagAction.drop(0, AccessoryType.BIG_MAGAZINE), BagAction.drop(0, ThrowableType.MINE), BagAction.drop(0, EffectType.SPEED), BagAction.drop(0, GunType.PISTOL)};
			for(BagAction action: actions) {
				this.tickHost();
				link.play(new PlayerInput(0, 0, 0, false, false, false, false, false, 0, 0, 0, action));
			}
			// At once for the player, without waiting for the host
			assertEquals(null, link.view.getPlayer().getGunSlots().getGun(0));
			assertEquals(1, link.view.getPlayer().getThrowables().getCount(0));
			assertEquals(null, link.view.getPlayer().getThrowables().getEffect(0));
			this.playStill(100);
			assertEquals(MatchViewTest.describe(link.getHostPlayer()), MatchViewTest.describe(link.view.getPlayer()));
			GunSlotsState slots = link.getHostPlayer().getGunSlots();
			assertEquals(null, slots.getGun(0));
			assertEquals("[FAST_RELOAD]", slots.getGun(1).accessories.toString());
			assertEquals(1, link.getHostPlayer().getThrowables().getCount(0));
			assertEquals(nbItems + 4, this.match.getGroundItems().getAll().size());
		}
	}

	// The host and the player count the time apart: a small error is possible when a bonus starts or ends, but it is corrected
	@Test
	public void bonusesStayTheSameForTheHostOnABadNetwork() {
		Link link = new Link(1);
		link.minDelay = 2;
		link.maxDelay = 8;
		link.loss = 0.2;
		this.playStill(50);
		for(int i = 0; i < 3000; i++) {
			if(i % 700 == 100) {
				// In turn
				EffectType type = List.of(EffectType.SPEED, EffectType.SLOW_MOTION, EffectType.FREEZE).get(i / 700 % 3);
				this.match.getGroundItems().addEffect(type, link.getHostPlayer().getX(), link.getHostPlayer().getY());
			}
			this.tickHost();
			double oldX = link.view.getPlayer().getX();
			double oldY = link.view.getPlayer().getY();
			boolean isDodging = link.view.getPlayer().getState().dodgeTimeLeft > 0;
			PlayerInput random = link.randomInput();
			link.play(new PlayerInput(random.getDirectionX(), random.getDirectionY(), random.getAimAngle(), false));
			// 3.9 pixels is a normal move with the bonus. When something starts, the player is corrected by what it walked
			// before it knew: with a freeze, 3 pixels for each tick of the longest way to the host and back.
			double moved = Math.hypot(link.view.getPlayer().getX() - oldX, link.view.getPlayer().getY() - oldY);
			assertTrue(i + ": " + moved, isDodging || moved < 3.9 + 3 * link.maxDelay * 2);
		}
		this.playStill(1200);
		assertEquals(0, link.getError(), MatchViewTest.DELTA);
		for(EffectType type: EffectType.values()) {
			assertEquals(link.getHostPlayer().getEffects().getSecondsLeft(type), link.view.getPlayer().getEffects().getSecondsLeft(type), 0);
		}
	}

	// Else a bonus would be kept forever by a modified game
	@Test
	public void playerWhoSendsNothingDoesNotKeepItsBonus() {
		Link link = new Link(1);
		this.playStill(50);
		this.match.getGroundItems().addEffect(EffectType.INVULNERABILITY, link.getHostPlayer().getX(), link.getHostPlayer().getY());
		this.playStill(1);
		assertTrue(link.getHostPlayer().getEffects().isActive(EffectType.INVULNERABILITY));
		for(int i = 0; i < 400; i++) {
			this.tickHost();
		}
		assertTrue(!link.getHostPlayer().getEffects().isActive(EffectType.INVULNERABILITY));
	}

	@Test
	public void fastBulletsStopAtTheSamePlaceForEveryone() {
		Shot shot = new Shot(1, 5, 10, GunType.SMG, 800, 600, 1, 5, true, true);
		Bullet fast = new Bullet(shot, 0, this.config, this.match.getMap());
		Bullet normal = new Bullet(new Shot(1, 5, 10, GunType.SMG, 800, 600, 1, 5), 0, this.config, this.match.getMap());
		assertEquals(normal.getSpeed() * 1.5, fast.getSpeed(), MatchViewTest.DELTA);
		assertEquals(normal.getAngle(), fast.getAngle(), 0);
		assertEquals(normal.getDistanceAt(10000), fast.getDistanceAt(10000), 0);
	}

	@Test
	public void throwablesStayTheSameForTheHostOnABadNetwork() {
		this.config.save(this.config.playerHp, 10000);
		this.config.save(this.config.throwableTotal, 100);
		Link link = new Link(1);
		Link watcher = new Link(2);
		for(Link any: this.links) {
			any.minDelay = 2;
			any.maxDelay = 8;
			any.loss = 0.15;
		}
		this.playStill(60);
		Set<Explosion> ownExplosions = new HashSet<Explosion>();
		Set<Explosion> otherExplosions = new HashSet<Explosion>();
		int nbThrown = 0;
		int nbSeen = 0;
		for(int i = 0; i < 4000; i++) {
			boolean isPlaying = i < 3000;
			if(isPlaying && i % 100 == 0) {
				ThrowableType type = i % 200 == 0 ? ThrowableType.GRENADE : ThrowableType.RICOCHET;
				this.match.getGroundItems().addThrowable(type, link.getHostPlayer().getX(), link.getHostPlayer().getY(), null);
			}
			this.tickHost();
			watcher.play(MatchViewTest.still());
			PlayerInput move = isPlaying ? link.randomInput() : MatchViewTest.still();
			ThrowableSlotsState before = link.view.getPlayer().getThrowables();
			int nbViews = link.view.getProjectiles().size();
			link.play(new PlayerInput(move.getDirectionX(), move.getDirectionY(), move.getAimAngle(), false, isPlaying && i % 60 < 3, false, false, i % 700 == 650, 0, isPlaying && i % 60 == 20 ? 1 + i / 60 % 2 : 0, 300));
			if(before.isButtonUsed != link.view.getPlayer().getThrowables().isButtonUsed && link.view.getProjectiles().size() > nbViews) {
				nbThrown++;
			}
			nbSeen += watcher.view.getProjectiles().isEmpty() ? 0 : 1;
			link.view.getExplosions().forEach(view -> ownExplosions.add(view.getExplosion()));
			watcher.view.getExplosions().forEach(view -> otherExplosions.add(view.getExplosion()));
		}
		assertTrue("" + this.nbExplosions, this.nbExplosions > 12);
		assertTrue(nbThrown + " " + this.nbExplosions, nbThrown > this.nbExplosions * 0.8 && nbThrown <= this.nbExplosions);
		assertTrue("" + nbSeen, nbSeen > 1000);
		assertEquals(this.nbExplosions, ownExplosions.size());
		assertEquals(this.nbExplosions, otherExplosions.size());
		assertTrue(link.view.getProjectiles().isEmpty());
		assertTrue(watcher.view.getProjectiles().isEmpty());
		ThrowableSlotsState own = link.view.getPlayer().getThrowables();
		ThrowableSlotsState host = link.getHostPlayer().getThrowables();
		for(int i = 0; i < 2; i++) {
			assertEquals(host.getType(i) + " " + host.getCount(i), own.getType(i) + " " + own.getCount(i));
		}
		assertEquals(host.selected, own.selected);
		assertEquals(0, link.getError(), MatchViewTest.DELTA);
	}

	@Test
	public void ownThrowLeavesAtOnceAndNeverJumps() {
		Link link = new Link(1);
		link.minDelay = 3;
		link.maxDelay = 6;
		link.loss = 0.1;
		this.playStill(60);
		this.match.getGroundItems().addThrowable(ThrowableType.MINE, link.getHostPlayer().getX(), link.getHostPlayer().getY(), null);
		this.playStill(30);
		link.play(new PlayerInput(0, 0, 0, false, false, false, false, false, 0, 1, 0));
		this.playStill(40);
		double angle = Math.atan2(600 - link.view.getPlayer().getY(), 800 - link.view.getPlayer().getX());
		this.tickHost();
		link.play(new PlayerInput(0, 0, angle, false, true, false, false, false, 0, 0, 200));
		ProjectileView last = link.view.getProjectiles().get(0);
		for(int i = 0; i < 400; i++) {
			this.playStill(1);
			assertEquals(1, link.view.getProjectiles().size());
			ProjectileView view = link.view.getProjectiles().get(0);
			assertEquals(last.getX(1), view.getX(0), 0.01);
			assertTrue(Math.hypot(view.getX(1) - view.getX(0), view.getY(1) - view.getY(0)) < 7.01);
			last = view;
		}
		assertTrue(last.isLanded());
	}

	@Test
	public void areasLookTheSameOnABadNetwork() {
		Link link = new Link(1);
		Link watcher = new Link(2);
		for(Link any: this.links) {
			any.minDelay = 2;
			any.maxDelay = 8;
			any.loss = 0.15;
		}
		this.playStill(60);
		for(int round = 0; round < 5; round++) {
			this.match.getGroundItems().addStoredEffect(EffectType.FULL_VIEW, link.getHostPlayer().getX(), link.getHostPlayer().getY(), null);
			this.playStill(30);
			this.tickHost();
			link.play(new PlayerInput(0, 0, 0, false, false, false, false, false, 0, 3, 0));
			watcher.play(MatchViewTest.still());
			this.playStill(40);
			assertEquals(EffectType.FULL_VIEW, link.view.getPlayer().getSelectedEffect());
			this.tickHost();
			link.play(new PlayerInput(0, 0, 0, false, true, false, false, false, 0, 0, 0));
			watcher.play(MatchViewTest.still());
			int[] nbTicks = new int[3];
			for(int i = 0; i < 700; i++) {
				this.playStill(1);
				for(Link any: this.links) {
					List<ProjectileView> views = any.view.getProjectiles();
					assertTrue(views.size() <= 1);
					if(!views.isEmpty()) {
						assertEquals(EffectType.FULL_VIEW, views.get(0).getEffect());
						nbTicks[any.id] += views.get(0).isLanded() ? 1 : 0;
					}
				}
			}
			assertEquals(500, nbTicks[1], 40);
			assertEquals(500, nbTicks[2], 15);
			assertTrue(link.getHostPlayer().getEffects().isActive(EffectType.FULL_VIEW));
			assertEquals(null, link.view.getPlayer().getSelectedEffect());
			this.playStill(1100);
		}
	}

	// The button is held: the first shot leaves at the end of the immunity, on both sides
	@Test
	public void ownPlayerGuessesTheEndOfItsImmunity() {
		this.config.save(this.config.attackDuringImmunity, false);
		this.config.save(this.config.pistol.holdToFire, true);
		this.config.save(this.config.spawnImmunity, 1.5);
		Link link = new Link(1);
		link.minDelay = 5;
		link.maxDelay = 5;
		int hostTick = 0;
		int viewTick = 0;
		for(int i = 1; i <= 300; i++) {
			this.tickHost();
			link.play(new PlayerInput(0, 0, 0, false, i > 60, false));
			if(hostTick == 0 && link.getHostPlayer().getGunSlots().getGun(0).magazine < 12) {
				hostTick = i;
			}
			if(viewTick == 0 && !link.view.getBullets().isEmpty()) {
				viewTick = i;
			}
		}
		assertTrue(hostTick > 100);
		// The player is ahead by about the time that its input needs
		assertTrue(viewTick + " " + hostTick, viewTick > 0 && viewTick <= hostTick && viewTick >= hostTick - 15);
	}
}
