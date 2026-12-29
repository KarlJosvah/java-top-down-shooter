package game;

import java.util.Map;
import java.util.Collections;
import java.util.LinkedHashMap;

// The match at one tick of the host, for one player
public class Snapshot {
	public static class Position {
		public final double x;
		public final double y;
		public final double angle;

		public Position(double x, double y, double angle) {
			this.x = x;
			this.y = y;
			this.angle = angle;
		}

		// progress: 0 for this position, 1 for the other one
		Position moveTo(Position other, double progress) {
			// By the shortest way around
			double turn = Math.IEEEremainder(other.angle - this.angle, Math.PI * 2);
			return new Position(this.x + (other.x - this.x) * progress, this.y + (other.y - this.y) * progress, this.angle + turn * progress);
		}
	}

	private final int tick;
	private final int lastInput;
	private final PlayerState ownState;
	private final Map<Integer, Position> others;

	// lastInput: number of the last input of the player that is included, others: by player id, without the player
	public Snapshot(int tick, int lastInput, PlayerState ownState, Map<Integer, Position> others) {
		this.tick = tick;
		this.lastInput = lastInput;
		this.ownState = ownState;
		this.others = Collections.unmodifiableMap(new LinkedHashMap<Integer, Position>(others));
	}

// ======================================================================================================================================================

	public int getTick() {
		return this.tick;
	}

	public int getLastInput() {
		return this.lastInput;
	}

	public PlayerState getOwnState() {
		return this.ownState;
	}

	public Map<Integer, Position> getOthers() {
		return this.others;
	}
}
