package game;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import java.util.Map;
import java.util.List;
import java.util.Random;
import java.util.TreeMap;
import java.util.ArrayList;
import java.util.Collections;

import org.junit.Test;

import config.MatchConfig;

// A host and its players, with a simulated network between them
public class MatchViewTest {
	private static final double DELTA = 1E-9;
	private static final int SNAPSHOT_TICKS = 2;

	private final MatchConfig config = new MatchConfig();
	private final Match match = new Match(this.config, MapSize.SMALL, 3);
	private final List<Link> links = new ArrayList<Link>();
	private int hostTick = 0;

	// One player and its connection. Delays are in ticks.
	private class Link {
		private final int id;
		private final Random random;
		private final MatchView view = new MatchView(MatchViewTest.this.config, MatchViewTest.this.match.getMap());
		private final InputQueue queue = new InputQueue();
		private final TreeMap<Integer, List<Runnable>> network = new TreeMap<Integer, List<Runnable>>();
		private int minDelay = 0;
		private int maxDelay = 0;
		private double loss = 0;
		private boolean isCut = false;
		private int now = 0;

		private Link(int id) {
			this.id = id;
			this.random = new Random(id);
			MatchViewTest.this.match.addPlayer(id);
			MatchViewTest.this.links.add(this);
		}

		private void send(Runnable arrival) {
			if(!this.isCut && this.random.nextDouble() >= this.loss) {
				int time = this.now + this.minDelay + this.random.nextInt(this.maxDelay - this.minDelay + 1);
				this.network.computeIfAbsent(time, key -> new ArrayList<Runnable>()).add(arrival);
			}
		}

		private void receive() {
			while(!this.network.isEmpty() && this.network.firstKey() <= this.now) {
				List<Runnable> arrivals = this.network.pollFirstEntry().getValue();
				Collections.shuffle(arrivals, this.random);
				arrivals.forEach(Runnable::run);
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
			for(PlayerInput input: link.queue.take()) {
				this.match.tickPlayer(link.id, input);
			}
		}
		this.hostTick++;
		if(this.hostTick % MatchViewTest.SNAPSHOT_TICKS == 0) {
			for(Link link: this.links) {
				Snapshot snapshot = this.match.createSnapshot(this.hostTick, link.id, link.queue.getLastInput());
				link.send(() -> link.view.addSnapshot(snapshot));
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
}
