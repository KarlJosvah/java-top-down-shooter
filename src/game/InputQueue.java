package game;

import java.util.List;
import java.util.ArrayList;
import java.util.ArrayDeque;

// Host side: the inputs of one player. They arrive irregularly, several times, or not at all,
// but each one is used once and in order. An input is one tick of movement.
public class InputQueue {
	// A bit more than 1, because two computers never count the time exactly the same way
	private static final double INPUTS_PER_TICK = 1.02;
	// After a short cut of the network, the player can catch up this many ticks at once.
	// It must stay small: nobody can move faster by sending more inputs.
	private static final int MAX_CATCH_UP = 30;
	// Too many waiting: the oldest are lost, else the player would stay late for a long time
	private static final int MAX_WAITING = 10;

	private final ArrayDeque<PlayerInput> waiting = new ArrayDeque<PlayerInput>();
	private double allowed = 0;
	private int lastReceived = 0;

	// firstNumber: number of the first input of the list, the others follow. The first input of a match is 1.
	public void add(int firstNumber, List<PlayerInput> inputs) {
		for(int i = 0; i < inputs.size(); i++) {
			// As a long: a number near the maximum must not become negative
			long number = (long) firstNumber + i;
			if(number > this.lastReceived && number <= Integer.MAX_VALUE) {
				this.waiting.add(inputs.get(i));
				this.lastReceived = (int) number;
			}
		}
	}

	// Inputs to use in this tick, called once per tick
	public List<PlayerInput> take() {
		this.allowed = Math.min(this.allowed + InputQueue.INPUTS_PER_TICK, InputQueue.MAX_CATCH_UP);
		List<PlayerInput> result = new ArrayList<PlayerInput>();
		while(this.allowed >= 1 && !this.waiting.isEmpty()) {
			result.add(this.waiting.poll());
			this.allowed--;
		}
		while(this.waiting.size() > InputQueue.MAX_WAITING) {
			this.waiting.poll();
		}
		return result;
	}

	// Number of the last input that was used or lost
	public int getLastInput() {
		return this.lastReceived - this.waiting.size();
	}
}
