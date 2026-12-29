package net;

// Something that happened to a player during the match, to show it
public class PlayerEvent {
	public enum Type {
		JOINED,
		LEFT,
		KILLED,
		RESPAWNED
	}

	private final Type type;
	private final PlayerInfo player;
	private final PlayerInfo killer;

	// killer: see getKiller
	PlayerEvent(Type type, PlayerInfo player, PlayerInfo killer) {
		this.type = type;
		this.player = player;
		this.killer = killer;
	}

	public Type getType() {
		return this.type;
	}

	public PlayerInfo getPlayer() {
		return this.player;
	}

	// Null if nobody else killed the player, or if the killer has left
	public PlayerInfo getKiller() {
		return this.killer;
	}
}
