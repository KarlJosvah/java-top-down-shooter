package game;

import config.EffectType;

// A bonus or malus that works at once for the player who walks on it
// TODO Phase 6: also those that are stored, to throw them
public class GroundEffect extends GroundItem {
	public final EffectType type;

	public GroundEffect(int id, EffectType type, double x, double y) {
		super(id, x, y);
		this.type = type;
	}
}
