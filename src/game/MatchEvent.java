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

	MatchEvent(Type type, int playerId, int killerId) {
		this.type = type;
		this.playerId = playerId;
		this.killerId = killerId;
	}
}
