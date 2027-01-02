package net;

import game.MapSize;

// What the host chooses when creating a server
public class ServerSettings {
	public static final int MAX_NAME_LENGTH = 24;

	private final String name;
	// For the duration
	public static final int UNLIMITED = 0;
	// For the kill goal
	public static final int NO_GOAL = 0;

	private final int durationMinutes;
	private final int killGoal;
	private final MapSize mapSize;

	// Without a kill goal
	public ServerSettings(String name, int durationMinutes, MapSize mapSize) {
		this(name, durationMinutes, ServerSettings.NO_GOAL, mapSize);
	}

	// durationMinutes: or UNLIMITED, killGoal: or NO_GOAL
	public ServerSettings(String name, int durationMinutes, int killGoal, MapSize mapSize) {
		this.name = name;
		this.durationMinutes = durationMinutes;
		this.killGoal = killGoal;
		this.mapSize = mapSize;
	}

// ======================================================================================================================================================

	public String getName() {
		return this.name;
	}

	public int getDurationMinutes() {
		return this.durationMinutes;
	}

	// The match ends when a player has this number of kills
	public int getKillGoal() {
		return this.killGoal;
	}

	public MapSize getMapSize() {
		return this.mapSize;
	}
}
