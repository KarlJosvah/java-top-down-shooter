package net;

// A server of the LAN that answered
public class FoundServer {
	private final String address;
	private ServerInfo info;
	private double silentSecond = 0;

	FoundServer(String address, ServerInfo info) {
		this.address = address;
		this.info = info;
	}

	void update(ServerInfo newInfo) {
		this.info = newInfo;
		this.silentSecond = 0;
	}

	double addSilence(double elapsedSecond) {
		this.silentSecond += elapsedSecond;
		return this.silentSecond;
	}

// ======================================================================================================================================================

	public String getAddress() {
		return this.address;
	}

	public ServerInfo getInfo() {
		return this.info;
	}
}
