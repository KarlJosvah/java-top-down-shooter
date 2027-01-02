package ui;

import net.Server;
import net.MatchClient;

// The connection of a player, kept from the waiting screen to the match. The host also has the server.
class Session {
	private final Server server;
	private final MatchClient client;

	// server: null for the other players, and for the training ground
	Session(Server server, MatchClient client) {
		this.server = server;
		this.client = client;
	}

	void tick(double elapsedSecond) {
		if(this.server != null) {
			this.server.tick(elapsedSecond);
			this.server.setHostId(this.client.getPlayerId());
		}
		this.client.tick(elapsedSecond);
	}

	MatchClient getClient() {
		return this.client;
	}

	boolean isHost() {
		return this.server != null;
	}

	void close() {
		this.client.close();
		if(this.server != null) {
			this.server.close();
		}
	}
}
