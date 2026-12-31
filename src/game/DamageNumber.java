package game;

// What a player took from someone else, to show it to this one only. The host decides it.
public class DamageNumber {
	public final int attackerId;
	// Of the shot or the throw: the pellets of one shot have the same one. 0 for the poison
	public final int inputNumber;
	public final int targetId;
	// Of the host
	public final int tick;
	// Where the target was
	public final double x;
	public final double y;
	// HP and shield, 0 for a protected target
	public final int damage;
	// Seen even outside of the field of view
	public final boolean isHighlighted;

	public DamageNumber(int attackerId, int inputNumber, int targetId, int tick, double x, double y, int damage, boolean isHighlighted) {
		this.attackerId = attackerId;
		this.inputNumber = inputNumber;
		this.targetId = targetId;
		this.tick = tick;
		this.x = x;
		this.y = y;
		this.damage = damage;
		this.isHighlighted = isHighlighted;
	}

	// True for the pellets of one shot on the same target. They do not always touch it during the same tick.
	public boolean isSameHit(DamageNumber other) {
		return this.inputNumber != 0 && this.inputNumber == other.inputNumber && this.attackerId == other.attackerId && this.targetId == other.targetId;
	}

	// This one with the damage of the other
	public DamageNumber add(DamageNumber other) {
		return new DamageNumber(this.attackerId, this.inputNumber, this.targetId, this.tick, this.x, this.y, this.damage + other.damage, this.isHighlighted);
	}
}
