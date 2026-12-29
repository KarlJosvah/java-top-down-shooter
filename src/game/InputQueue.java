package game;

import java.util.List;
import java.util.ArrayList;
import java.util.ArrayDeque;

// Host side: the inputs of one player. They arrive irregularly, several times, or not at all,
// but each one is used once and in order. An input is one tick of movement.
// They are used one by one, even if several arrive together: else the others would see the player jump.
// After a late input, the next ones wait here, and this reserve hides the next delays.
public class InputQueue {
	// A bit more than 1, because two computers never count the time exactly the same way
	private static final double INPUTS_PER_TICK = 1.02;
	// The ticks without an input can be used later, up to this many.
	// It must stay small: nobody can move faster by sending more inputs.
	private static final int MAX_CATCH_UP = 30;
	// Above this reserve, two inputs are used per tick
	private static final int MAX_RESERVE = 20;
	// Only after a long cut of the network: the oldest are lost, else the player would stay late for a long time.
	// Not sooner, because a lost input can be a shot.
	private static final int MAX_WAITING = 50;
	// The part of the reserve that was not needed during this many ticks is used, to be less late
	private static final int CHECK_TICKS = 200;
	// One more input every few ticks: the player is only a bit faster
	private static final int TICKS_PER_EXTRA_INPUT = 5;

	private final ArrayDeque<PlayerInput> waiting = new ArrayDeque<PlayerInput>();
	private double allowed = 0;
	private int lastReceived = 0;
	private PlayerInput newest = null;

	private int tick = 0;
	private int smallestReserve = InputQueue.MAX_RESERVE;
	private int nbExtraInputs = 0;

	// firstNumber: number of the first input of the list, the others follow. The first input of a match is 1.
	public void add(int firstNumber, List<PlayerInput> inputs) {
		for(int i = 0; i < inputs.size(); i++) {
			// As a long: a number near the maximum must not become negative
			long number = (long) firstNumber + i;
			if(number > this.lastReceived && number <= Integer.MAX_VALUE) {
				this.waiting.add(inputs.get(i));
				this.lastReceived = (int) number;
				this.newest = inputs.get(i);
			}
		}
	}

	// Inputs to use in this tick, called once per tick
	public List<PlayerInput> take() {
		this.allowed = Math.min(this.allowed + InputQueue.INPUTS_PER_TICK, InputQueue.MAX_CATCH_UP);
		List<PlayerInput> result = new ArrayList<PlayerInput>();
		this.tick++;
		int nbInputs = this.waiting.size() > InputQueue.MAX_RESERVE ? 2 : 1;
		if(this.nbExtraInputs > 0 && this.tick % InputQueue.TICKS_PER_EXTRA_INPUT == 0) {
			this.nbExtraInputs--;
			nbInputs++;
		}
		while(result.size() < nbInputs && this.allowed >= 1 && !this.waiting.isEmpty()) {
			result.add(this.waiting.poll());
			this.allowed--;
		}
		while(this.waiting.size() > InputQueue.MAX_WAITING) {
			this.waiting.poll();
		}

		this.smallestReserve = Math.min(this.smallestReserve, this.waiting.size());
		if(this.tick % InputQueue.CHECK_TICKS == 0) {
			this.nbExtraInputs = this.smallestReserve;
			this.smallestReserve = InputQueue.MAX_RESERVE;
		}
		return result;
	}

	// Last one that arrived, even if it is still waiting. Null before the first one.
	public PlayerInput getNewest() {
		return this.newest;
	}

	// Number of the last input that was used or lost
	public int getLastInput() {
		return this.lastReceived - this.waiting.size();
	}
}
