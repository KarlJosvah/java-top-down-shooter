package game;

// Something that everyone must be told, by player id
public class MatchEvent {
	public enum Type {
		KILLED,
		RESPAWNED
	}

	public final Type type;
	public final int playerId;
	// Only for KILLED. The same as playerId if the player killed itself.
	public final int killerId;
	// Only for KILLED. Null if it is not known, or if the host does not want to tell it
	public final Weapon weapon;

	MatchEvent(Type type, int playerId, int killerId, Weapon weapon) {
		this.weapon = weapon;
		this.type = type;
		this.playerId = playerId;
		this.killerId = killerId;
	}
}
