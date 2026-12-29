package net;

import java.io.IOException;
import java.io.DataInputStream;
import java.io.DataOutputStream;

import java.util.Map;
import java.util.LinkedHashMap;

import game.Score;

// Sent by the host to everyone when a score changes: all of them, by player id
class ScoreList extends Message {
	private final Map<Integer, Score> scores;

	ScoreList(Map<Integer, Score> scores) {
		this.scores = scores;
	}

	@Override
	MessageType getType() {
		return MessageType.SCORE_LIST;
	}

	@Override
	void write(DataOutputStream output) throws IOException {
		output.writeByte(this.scores.size());
		for(Map.Entry<Integer, Score> entry: this.scores.entrySet()) {
			output.writeInt(entry.getKey());
			output.writeInt(entry.getValue().kills);
			output.writeInt(entry.getValue().deaths);
			output.writeInt(entry.getValue().damage);
		}
	}

	static ScoreList read(DataInputStream input) throws IOException {
		Map<Integer, Score> scores = new LinkedHashMap<Integer, Score>();
		int nbScores = input.readUnsignedByte();
		for(int i = 0; i < nbScores; i++) {
			scores.put(input.readInt(), new Score(input.readInt(), input.readInt(), input.readInt()));
		}
		return new ScoreList(scores);
	}

	Map<Integer, Score> getScores() {
		return this.scores;
	}
}
