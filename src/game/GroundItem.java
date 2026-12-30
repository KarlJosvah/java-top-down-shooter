package game;

// Something that lies on the map, as the players know it. It never changes: the host replaces it by another one.
// TODO Phase 5: also the heals, shields and accessories
public abstract class GroundItem {
	// To tell them apart, never 0
	public final int id;
	// Its center, in world pixels
	public final double x;
	public final double y;

	GroundItem(int id, double x, double y) {
		this.id = id;
		this.x = x;
		this.y = y;
	}
}
