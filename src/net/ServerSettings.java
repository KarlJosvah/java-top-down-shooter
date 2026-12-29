package net;

import game.MapSize;

// What the host chooses when creating a server
public class ServerSettings {
	public static final int MAX_NAME_LENGTH = 24;

	private final String name;
	private final int durationMinutes;
	private final MapSize mapSize;

	public ServerSettings(String name, int durationMinutes, MapSize mapSize) {
		this.name = name;
		this.durationMinutes = durationMinutes;
		this.mapSize = mapSize;
	}

// ======================================================================================================================================================

	public String getName() {
		return this.name;
	}

	public int getDurationMinutes() {
		return this.durationMinutes;
	}

	public MapSize getMapSize() {
		return this.mapSize;
	}
}
