package game;

// A heal or a shield. Stays there for a player who does not need it.
public class GroundPickup extends GroundItem {
	public final PickupType type;

	public GroundPickup(int id, PickupType type, double x, double y) {
		super(id, x, y);
		this.type = type;
	}
}
