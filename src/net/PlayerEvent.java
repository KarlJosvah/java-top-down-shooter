package net;

// Something that happened to a player during the match, to show it
// TODO Phase 3: kills and spawns
public class PlayerEvent {
	public enum Type {
		JOINED,
		LEFT
	}

	private final Type type;
	private final PlayerInfo player;

	PlayerEvent(Type type, PlayerInfo player) {
		this.type = type;
		this.player = player;
	}

	public Type getType() {
		return this.type;
	}

	public PlayerInfo getPlayer() {
		return this.player;
	}
}
