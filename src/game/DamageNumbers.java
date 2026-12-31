package game;

import java.util.Map;
import java.util.HashMap;
import java.util.ArrayDeque;

import config.MatchConfig;

// Host side: the damage to tell to the players who made it
class DamageNumbers {
	private static final double EPSILON = 1E-9;

	// The poison hurts a bit at a time: it is added together
	private static class Poison {
		private final int poisonerId;
		private double seconds = 0;
		private int damage = 0;

		private Poison(int poisonerId) {
			this.poisonerId = poisonerId;
		}
	}

	private final MatchConfig config;
	private final GridMap map;
	// By player id
	private final Map<Integer, Player> players;
	// By player or target
	private final Map<Integer, Poison> poisons = new HashMap<Integer, Poison>();
	private final ArrayDeque<DamageNumber> numbers = new ArrayDeque<DamageNumber>();

	// players: the ones of the match, always up to date
	DamageNumbers(MatchConfig config, GridMap map, Map<Integer, Player> players) {
		this.config = config;
		this.map = map;
		this.players = players;
	}

// ======================================================================================================================================================

	// inputNumber: see DamageNumber. wasHighlighted: before the hit, because a dead player is not anymore
	void add(int attackerId, int inputNumber, int targetId, Body target, int tick, int damage, boolean wasHighlighted) {
		Player attacker = this.players.get(attackerId);
		if(!this.config.damageNumbers.get() || attackerId == targetId || attacker == null || !this.isSeen(attacker, target, wasHighlighted)) {
			return;
		}
		DamageNumber number = new DamageNumber(attackerId, inputNumber, targetId, tick, target.getX(), target.getY(), damage, wasHighlighted);
		DamageNumber last = this.numbers.peekLast();
		if(last != null && last.tick == tick && last.isSameHit(number)) {
			this.numbers.pollLast();
			number = last.add(number);
		}
		this.numbers.add(number);
	}

	// Else the damage of a blast behind a wall would tell that someone is there
	private boolean isSeen(Player attacker, Body target, boolean isHighlighted) {
		if(!this.config.damageNumbersOnlyInView.get()) {
			return true;
		}
		return isHighlighted && !attacker.isBlind() || new Sight(this.config, this.map, attacker, attacker.getAngle()).sees(target);
	}

	// Once per tick for each player and target. poisonerId: 0 without any poison from someone else, damage: during this tick
	void addPoison(int targetId, Body target, int poisonerId, int tick, int damage, boolean wasHighlighted) {
		Poison poison = this.poisons.get(targetId);
		if(poison != null && poison.poisonerId != poisonerId) {
			// The end is shorter than the others
			this.poisons.remove(targetId);
			if(poison.damage > 0) {
				this.add(poison.poisonerId, 0, targetId, target, tick, poison.damage, wasHighlighted);
			}
			poison = null;
		}
		if(poisonerId == 0) {
			return;
		}
		if(poison == null) {
			poison = new Poison(poisonerId);
			this.poisons.put(targetId, poison);
		}
		poison.seconds += Match.TICK_SECOND;
		poison.damage += damage;
		if(poison.seconds >= this.config.poisonNumberInterval.get() - DamageNumbers.EPSILON || !target.isTouchable()) {
			this.poisons.remove(targetId);
			this.add(poisonerId, 0, targetId, target, tick, poison.damage, wasHighlighted);
		}
	}

	void removePlayer(int id) {
		this.poisons.remove(id);
	}

	// Next one that was not told yet, or null
	DamageNumber poll() {
		return this.numbers.poll();
	}
}
