package game;

import config.EffectType;
import config.TargetType;

// A target of the training ground, to draw it
public class TargetState {
	public final int id;
	public final TargetType type;
	public final double x;
	public final double y;
	// At the previous tick
	private final double oldX;
	private final double oldY;
	public final double radius;
	public final int hp;
	// From 0 to 1: it fades out before it hides
	public final double opacity;
	// The malus to show around it, or null
	public final EffectType shownEffect;

	TargetState(int id, TargetType type, double x, double y, double oldX, double oldY, double radius, int hp, double opacity, EffectType shownEffect) {
		this.id = id;
		this.type = type;
		this.x = x;
		this.y = y;
		this.oldX = oldX;
		this.oldY = oldY;
		this.radius = radius;
		this.hp = hp;
		this.opacity = opacity;
		this.shownEffect = shownEffect;
	}

	// Position to draw. tickProgress: from 0 (previous tick) to 1 (last tick)
	public double getX(double tickProgress) {
		return this.oldX + (this.x - this.oldX) * tickProgress;
	}

	public double getY(double tickProgress) {
		return this.oldY + (this.y - this.oldY) * tickProgress;
	}
}
