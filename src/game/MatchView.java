package game;

import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;

import config.MatchConfig;

// The match as one player sees it. The host decides everything, but its answers take time:
// - the own player moves at once, then is corrected if the host does not agree
// - the others are shown a bit in the past, between two known positions
public class MatchView {
	// Inputs without an answer. Above this the connection is stuck, and the player stops moving.
	public static final int MAX_PENDING_INPUTS = 100;
	private static final int MAX_SNAPSHOTS = 200;
	// If the clock of the host is further than this, it is not corrected little by little
	private static final int MAX_CLOCK_ERROR = 50;
	private static final double CLOCK_CORRECTION = 0.1;

	private final MatchConfig config;
	private final GridMap map;
	private final double delayTicks;

	private Player player = null;
	private PlayerState correction = null;
	private final ArrayDeque<PlayerInput> pendingInputs = new ArrayDeque<PlayerInput>();
	private int firstPendingInput = 1;

	private final ArrayDeque<Snapshot> snapshots = new ArrayDeque<Snapshot>();
	private final Map<Integer, Player> others = new LinkedHashMap<Integer, Player>();
	private int lastTick = -1;
	private double hostTick = 0;
	private double shownTick = 0;

	// config: the one of the host
	public MatchView(MatchConfig config, GridMap map) {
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
		this.correction = snapshot.getOwnState();
		if(this.player == null) {
			this.player = Match.createPlayer(this.config, this.correction.x, this.correction.y);
		}
	}

	// Called once per tick
	public void tick(PlayerInput input) {
		if(this.player == null) {
			return;
		}
		this.tickPlayer(input);
		this.tickOthers();
	}

	private void tickPlayer(PlayerInput input) {
		double oldX = this.player.getX();
		double oldY = this.player.getY();
		if(this.correction != null) {
			// The inputs that the host did not know yet are done again from its position.
			// Most of the time, this ends exactly where the player already was.
			this.player.setState(this.correction);
			this.correction = null;
			for(PlayerInput pending: this.pendingInputs) {
				this.player.tick(Match.TICK_SECOND, pending, this.map);
			}
		}
		if(this.pendingInputs.size() < MatchView.MAX_PENDING_INPUTS) {
			this.pendingInputs.add(input);
			this.player.tick(Match.TICK_SECOND, input, this.map);
		}
		this.player.setOldPosition(oldX, oldY);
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
		this.others.keySet().retainAll(to.getOthers().keySet());
		for(Map.Entry<Integer, Snapshot.Position> entry: to.getOthers().entrySet()) {
			Snapshot.Position position = entry.getValue();
			Snapshot.Position oldPosition = from.getOthers().get(entry.getKey());
			if(oldPosition != null) {
				position = oldPosition.moveTo(position, progress);
			}
			Player other = this.others.get(entry.getKey());
			if(other == null) {
				other = Match.createPlayer(this.config, position.x, position.y);
				this.others.put(entry.getKey(), other);
			}
			other.moveTo(position);
		}
	}

// ======================================================================================================================================================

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

	// All the inputs that the host may not have: they are sent again until it answers
	public List<PlayerInput> getPendingInputs() {
		return new ArrayList<PlayerInput>((Collection<PlayerInput>) this.pendingInputs);
	}

	public int getFirstPendingInput() {
		return this.firstPendingInput;
	}
}
