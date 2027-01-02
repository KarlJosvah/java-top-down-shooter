package net;

import game.Weapon;

// Something that happened to a player during the match, to show it
public class PlayerEvent {
	public enum Type {
		JOINED,
		LEFT,
		// By the host, because it did nothing
		REMOVED,
		KILLED,
		RESPAWNED,
		// Its own statistics, or those of everyone if there is no player
		RESET
	}

	private final Type type;
	private final PlayerInfo player;
	private final PlayerInfo killer;
	private final Weapon weapon;
	private final boolean isOwnKill;

	PlayerEvent(Type type, PlayerInfo player) {
		this(type, player, null, null, false);
	}

	// A kill. See the getters
	PlayerEvent(PlayerInfo player, PlayerInfo killer, Weapon weapon, boolean isOwnKill) {
		this(Type.KILLED, player, killer, weapon, isOwnKill);
	}

	private PlayerEvent(Type type, PlayerInfo player, PlayerInfo killer, Weapon weapon, boolean isOwnKill) {
		this.type = type;
		this.player = player;
		this.killer = killer;
		this.weapon = weapon;
		this.isOwnKill = isOwnKill;
	}

	public Type getType() {
		return this.type;
	}

	// Only null for a reset of everyone
	public PlayerInfo getPlayer() {
		return this.player;
	}

	// Null if nobody else killed the player, or if the killer has left
	public PlayerInfo getKiller() {
		return this.killer;
	}

	// What killed the player, or null if it is not known
	public Weapon getWeapon() {
		return this.weapon;
	}

	// True if nobody else killed the player
	public boolean isOwnKill() {
		return this.isOwnKill;
	}
}
