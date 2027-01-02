package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import game.MapSize;

// What the list of servers and the waiting room show. Up to the port, the content must stay the same in every version of the game.
public class ServerInfo extends Message {
	private final int version;
	private final long serverId;
	private final int port;
	private final int nbPlayers;
	private final int playerLimit;
	private final ServerSettings settings;

	// serverId: a random number, to know that several answers come from the same server
	ServerInfo(int version, long serverId, int port, int nbPlayers, int playerLimit, ServerSettings settings) {
		this.version = version;
		this.serverId = serverId;
		this.port = port;
		this.nbPlayers = nbPlayers;
		this.playerLimit = playerLimit;
		this.settings = settings;
	}

// ======================================================================================================================================================

	@Override
	MessageType getType() {
		return MessageType.SERVER_INFO;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeInt(Protocol.MARK);
		output.writeInt(this.version);
		output.writeLong(this.serverId);
		output.writeUTF(this.settings.getName());
		output.writeShort(this.port);
		output.writeByte(this.nbPlayers);
		output.writeByte(this.playerLimit);
		output.writeShort(this.settings.getDurationMinutes());
		output.writeShort(this.settings.getKillGoal());
		output.writeByte(this.settings.getMapSize().ordinal());
	}

	static ServerInfo read(DataInputStream input) throws IOException {
		Protocol.checkMark(input);
		int version = input.readInt();
		long serverId = input.readLong();
		String name = input.readUTF();
		int port = input.readUnsignedShort();
		if(name.length() > ServerSettings.MAX_NAME_LENGTH) {
			throw new IOException("server name of " + name.length() + " characters");
		}
		if(version != Protocol.VERSION) {
			// Still shown in the list, but nobody can join it from here
			input.skipBytes(input.available());
			return new ServerInfo(version, serverId, port, 0, 0, new ServerSettings(name, 0, MapSize.RANDOM));
		}
		int nbPlayers = input.readUnsignedByte();
		int playerLimit = input.readUnsignedByte();
		int durationMinutes = input.readUnsignedShort();
		int killGoal = input.readUnsignedShort();
		int mapSize = input.readUnsignedByte();
		if(mapSize >= MapSize.values().length) {
			throw new IOException("unknown map size " + mapSize);
		}
		return new ServerInfo(version, serverId, port, nbPlayers, playerLimit, new ServerSettings(name, durationMinutes, killGoal, MapSize.values()[mapSize]));
	}

// ======================================================================================================================================================

	public boolean isSameVersion() {
		return this.version == Protocol.VERSION;
	}

	public long getServerId() {
		return this.serverId;
	}

	public int getPort() {
		return this.port;
	}

	public int getNbPlayers() {
		return this.nbPlayers;
	}

	public int getPlayerLimit() {
		return this.playerLimit;
	}

	public ServerSettings getSettings() {
		return this.settings;
	}
}
