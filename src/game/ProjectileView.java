package game;

import config.EffectType;
import config.ThrowableType;

// Something that was thrown, as a player sees it during one tick
public class ProjectileView {
	private final ProjectileState state;
	private final double oldX;
	private final double oldY;

	// last: the same one during the last tick, or null
	ProjectileView(ProjectileState state, ProjectileView last) {
		this.state = state;
		this.oldX = last == null ? state.x : last.state.x;
		this.oldY = last == null ? state.y : last.state.y;
	}

	// To tell them apart
	public long getKey() {
		return this.state.getKey();
	}

	// Null for a bonus or malus
	public ThrowableType getType() {
		return this.state.type;
	}

	// Null for a throwable. Once landed, it is an area.
	public EffectType getEffect() {
		return this.state.effect;
	}

	public boolean isLanded() {
		return this.state.isLanded;
	}

	// Position to draw. tickProgress: from 0 (previous tick) to 1 (last tick)
	public double getX(double tickProgress) {
		return this.oldX + (this.state.x - this.oldX) * tickProgress;
	}

	public double getY(double tickProgress) {
		return this.oldY + (this.state.y - this.oldY) * tickProgress;
	}
}
