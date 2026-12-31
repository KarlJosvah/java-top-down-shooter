package game;

import java.awt.Point;

import java.util.List;
import java.util.Random;
import java.util.ArrayList;

import config.MatchConfig;
import config.TargetType;

// All the targets of the training ground. There are none in the other matches.
class Targets {
	// Their numbers are negative: never the same as a player
	private final List<Target> targets = new ArrayList<Target>();

	Targets() {
	}

	Targets(MatchConfig config, GridMap map, MapFile file, Random random) {
		for(TargetType type: TargetType.values()) {
			for(Point tile: file.getTiles(type.getCharacter())) {
				this.targets.add(new Target(-1 - this.targets.size(), type, config, map, random, (tile.x + 0.5) * map.getTileSize(), (tile.y + 0.5) * map.getTileSize()));
			}
		}
	}

	List<Target> getAll() {
		return this.targets;
	}

	// Null if it is not a target
	Target get(int id) {
		return id < 0 && -id <= this.targets.size() ? this.targets.get(-id - 1) : null;
	}
}
