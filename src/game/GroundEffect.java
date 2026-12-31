package game;

import config.EffectType;

// A bonus or malus: it works at once for the player who walks on it, or it is stored to be thrown
public class GroundEffect extends GroundItem {
	public final EffectType type;
	public final boolean isStored;

	public GroundEffect(int id, EffectType type, boolean isStored, double x, double y) {
		super(id, x, y);
		this.type = type;
		this.isStored = isStored;
	}
}
