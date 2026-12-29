package net;

// A player who joined, seen by the host
public class RemotePlayer {
	private final int id;
	private final String name;
	private final int color;
	private final Connection connection;

	RemotePlayer(int id, String name, int color, Connection connection) {
		this.id = id;
		this.name = name;
		this.color = color;
		this.connection = connection;
	}

// ======================================================================================================================================================

	public int getId() {
		return this.id;
	}

	public String getName() {
		return this.name;
	}

	// 0xRRGGBB
	public int getColor() {
		return this.color;
	}

	Connection getConnection() {
		return this.connection;
	}
}
