package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import java.util.Map;
import java.util.LinkedHashMap;

import game.GridMap;
import game.DestructibleState;

import config.MatchConfig;

// Sent by the host when the match starts, or to a player who joins later: the rules, the map and the duration
class MatchStart extends Message {
	private static final int MAX_MAP_SIDE = 200;

	private final MatchConfig config;
	private final GridMap map;
	private final int durationSecond;

	// durationSecond: of the whole match, also for those who join later
	MatchStart(MatchConfig config, GridMap map, int durationSecond) {
		this.config = config;
		this.map = map;
		this.durationSecond = durationSecond;
	}

// ======================================================================================================================================================

	@Override
	MessageType getType() {
		return MessageType.MATCH_START;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		Map<String, String> values = this.config.getValues();
		output.writeInt(this.durationSecond);
		output.writeShort(values.size());
		for(Map.Entry<String, String> entry: values.entrySet()) {
			output.writeUTF(entry.getKey());
			output.writeUTF(entry.getValue());
		}
		output.writeShort(this.map.getWidth());
		output.writeShort(this.map.getHeight());
		output.writeShort(this.map.getTileSize());
		output.write(this.map.toBytes());
		output.writeShort(this.map.getDestructibles().size());
		for(DestructibleState destructible: this.map.getDestructibles()) {
			DestructibleChange.writeState(output, destructible);
		}
	}

	static MatchStart read(DataInputStream input) throws IOException {
		int durationSecond = input.readInt();
		Map<String, String> values = new LinkedHashMap<String, String>();
		int nbValues = input.readUnsignedShort();
		for(int i = 0; i < nbValues; i++) {
			values.put(input.readUTF(), input.readUTF());
		}
		MatchConfig config = new MatchConfig();
		try {
			config.setValues(values);
		} catch(IllegalArgumentException e) {
			throw new IOException("rules that are not valid: " + e.getMessage());
		}

		int width = input.readUnsignedShort();
		int height = input.readUnsignedShort();
		int tileSize = input.readUnsignedShort();
		if(width < 1 || height < 1 || width > MatchStart.MAX_MAP_SIDE || height > MatchStart.MAX_MAP_SIDE || tileSize != config.tileSize.get()) {
			throw new IOException("map of " + width + " x " + height + " tiles of " + tileSize);
		}
		byte[] tiles = new byte[(width * height + 7) / 8];
		input.readFully(tiles);
		GridMap map = GridMap.fromBytes(width, height, tileSize, tiles);
		int nbDestructibles = input.readUnsignedShort();
		for(int i = 0; i < nbDestructibles; i++) {
			DestructibleState destructible = DestructibleChange.readState(input);
			if(!map.setDestructible(destructible.x, destructible.y, destructible.hp)) {
				throw new IOException("destructible that cannot be there");
			}
		}
		return new MatchStart(config, map, durationSecond);
	}

// ======================================================================================================================================================

	MatchConfig getConfig() {
		return this.config;
	}

	GridMap getMap() {
		return this.map;
	}

	int getDurationSecond() {
		return this.durationSecond;
	}
}
