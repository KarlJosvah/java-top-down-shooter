package game;

import config.EffectType;
import config.ThrowableType;

// Something that was thrown, at one moment
public class ProjectileState {
	// These two tell them apart, like a Shot
	public final int throwerId;
	public final int inputNumber;
	// Null for a bonus or malus
	public final ThrowableType type;
	// Null for a throwable. Once landed, it is an area.
	public final EffectType effect;
	public final double x;
	public final double y;
	public final boolean isLanded;

	public ProjectileState(int throwerId, int inputNumber, ThrowableType type, EffectType effect, double x, double y, boolean isLanded) {
		this.throwerId = throwerId;
		this.inputNumber = inputNumber;
		this.type = type;
		this.effect = effect;
		this.x = x;
		this.y = y;
		this.isLanded = isLanded;
	}

	// progress: 0 for this position, 1 for the other one
	ProjectileState moveTo(ProjectileState other, double progress) {
		return new ProjectileState(this.throwerId, this.inputNumber, this.type, this.effect, this.x + (other.x - this.x) * progress, this.y + (other.y - this.y) * progress, this.isLanded);
	}

	long getKey() {
		return Shot.getKey(this.throwerId, this.inputNumber);
	}
}
