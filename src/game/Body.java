package game;

// Something round that bullets, blasts and areas can touch: a player, or a target of the training ground
interface Body {
	// Its center, in world pixels
	double getX();

	double getY();

	double getRadius();

	// False while it is not there: a dead player, or a target that is broken or hidden
	boolean isTouchable();

	// False if an area cannot start its effect now
	boolean canGetEffects();
}
