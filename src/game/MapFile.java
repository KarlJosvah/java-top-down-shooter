package game;

import java.awt.Point;

import java.io.IOException;
import java.io.FileNotFoundException;

import java.util.List;
import java.util.ArrayList;
import java.util.ArrayDeque;

import tools.AssetsLoader;

import config.MatchConfig;
import config.TargetType;

// A map that is not generated: a text file with one character for each tile. A wrong file is refused.
public class MapFile {
	static final char WALL = '#';
	static final char FLOOR = '.';
	static final char SPAWN = 'S';
	static final char EQUIPMENT = 'E';

	// In tiles. The biggest is the same as for the generated maps
	static final int MIN_SIZE = 5;
	static final int MAX_SIZE = 200;

	private final String name;
	// By line, then by column
	private final List<String> lines;

	// Throws an exception with the line and the problem if the map is wrong. name: only for the messages
	MapFile(String name, List<String> lines) throws IOException {
		this.name = name;
		this.lines = new ArrayList<String>(lines);
		// An empty line at the end is not a problem
		while(!this.lines.isEmpty() && this.lines.get(this.lines.size() - 1).isEmpty()) {
			this.lines.remove(this.lines.size() - 1);
		}
		this.checkSize();
		this.checkTiles();
		if(this.getTiles(MapFile.SPAWN).isEmpty()) {
			throw this.createError("no place to spawn: at least one " + MapFile.SPAWN + " is needed");
		}
		this.checkPaths();
	}

	// The one of the training ground, for these settings
	public static MapFile load(MatchConfig config) throws IOException {
		MapFile result = MapFile.load(config.trainingMap.get());
		result.checkCircles(config);
		return result;
	}

	// name: without the folder and the extension
	static MapFile load(String name) throws IOException {
		try {
			return new MapFile(name, AssetsLoader.loadMap(name + ".txt"));
		} catch(FileNotFoundException e) {
			throw new IOException("Map " + name + ": the file assets/maps/" + name + ".txt does not exist");
		}
	}

// ======================================================================================================================================================

	private IOException createError(String problem) {
		return new IOException("Map " + this.name + ": " + problem);
	}

	// x and y: from 0
	private IOException createError(int x, int y, String problem) {
		return this.createError("line " + (y + 1) + ", character " + (x + 1) + ": " + problem);
	}

	private void checkSize() throws IOException {
		if(this.getHeight() < MapFile.MIN_SIZE || this.getHeight() > MapFile.MAX_SIZE) {
			throw this.createError(this.getHeight() + " lines, but it must be from " + MapFile.MIN_SIZE + " to " + MapFile.MAX_SIZE);
		}
		if(this.getWidth() < MapFile.MIN_SIZE || this.getWidth() > MapFile.MAX_SIZE) {
			throw this.createError("line 1: " + this.getWidth() + " characters, but it must be from " + MapFile.MIN_SIZE + " to " + MapFile.MAX_SIZE);
		}
		for(int y = 0; y < this.getHeight(); y++) {
			if(this.lines.get(y).length() != this.getWidth()) {
				throw this.createError("line " + (y + 1) + ": " + this.lines.get(y).length() + " characters, but the first line has " + this.getWidth());
			}
		}
	}

	private void checkTiles() throws IOException {
		String known = "" + MapFile.WALL + MapFile.FLOOR + MapFile.SPAWN + MapFile.EQUIPMENT;
		for(TargetType type: TargetType.values()) {
			known += type.getCharacter();
		}
		for(int y = 0; y < this.getHeight(); y++) {
			for(int x = 0; x < this.getWidth(); x++) {
				boolean isBorder = x == 0 || y == 0 || x == this.getWidth() - 1 || y == this.getHeight() - 1;
				if(known.indexOf(this.getTile(x, y)) == -1) {
					throw this.createError(x, y, "unknown character '" + this.getTile(x, y) + "'");
				}
				if(isBorder && !this.isWall(x, y)) {
					throw this.createError(x, y, "the border must be a wall");
				}
			}
		}
	}

	// A player must be able to go everywhere, through gaps of at least 2 tiles: from one place of 2 x 2 free tiles to the next one
	private void checkPaths() throws IOException {
		boolean[][] isReached = this.findReached(1);
		boolean[][] isReachedWide = this.findReached(2);
		for(int y = 0; y < this.getHeight(); y++) {
			for(int x = 0; x < this.getWidth(); x++) {
				if(!this.isWall(x, y) && !isReached[x][y]) {
					throw this.createError(x, y, "this tile cannot be reached");
				}
				if(!this.isWall(x, y) && !isReachedWide[x][y]) {
					throw this.createError(x, y, "the way to this tile is less than 2 tiles wide");
				}
			}
		}
	}

	// A target that moves in a circle never turns back: nothing must be on its way
	void checkCircles(MatchConfig config) throws IOException {
		int size = config.tileSize.get();
		double radius = config.targetCircleRadius.get();
		double targetRadius = config.collisionSize.get() / 2.0;
		for(Point target: this.getTiles(TargetType.CIRCLE.getCharacter())) {
			for(Point wall: this.getTiles(MapFile.WALL)) {
				// From the center of the circle to the center of the wall, then to its closest and farthest points
				double x = Math.abs(wall.x - target.x) * size;
				double y = Math.abs(wall.y - target.y) * size;
				double closest = Math.hypot(Math.max(0, x - size / 2.0), Math.max(0, y - size / 2.0));
				double farthest = Math.hypot(x + size / 2.0, y + size / 2.0);
				if(closest < radius + targetRadius && farthest > radius - targetRadius) {
					throw this.createError(target.x, target.y, "the circle of this target touches a wall");
				}
			}
			// Larger than the map
			double border = (Math.min(Math.min(target.x, this.getWidth() - 1 - target.x), Math.min(target.y, this.getHeight() - 1 - target.y)) + 0.5) * size;
			if(radius > border) {
				throw this.createError(target.x, target.y, "the circle of this target goes out of the map");
			}
		}
	}

	// Tiles where a square can go, from the first spawn point. size: of the square, in tiles
	private boolean[][] findReached(int size) {
		boolean[][] result = new boolean[this.getWidth()][this.getHeight()];
		boolean[][] isKnown = new boolean[this.getWidth()][this.getHeight()];
		ArrayDeque<Point> places = new ArrayDeque<Point>();
		Point spawn = this.getTiles(MapFile.SPAWN).get(0);
		for(int i = 0; i < size * size && places.isEmpty(); i++) {
			this.addPlace(places, isKnown, spawn.x - i % size, spawn.y - i / size, size);
		}
		while(!places.isEmpty()) {
			Point place = places.poll();
			for(int i = 0; i < size * size; i++) {
				result[place.x + i % size][place.y + i / size] = true;
			}
			this.addPlace(places, isKnown, place.x - 1, place.y, size);
			this.addPlace(places, isKnown, place.x + 1, place.y, size);
			this.addPlace(places, isKnown, place.x, place.y - 1, size);
			this.addPlace(places, isKnown, place.x, place.y + 1, size);
		}
		return result;
	}

	// The border stops it before the end of the map. x and y: the first tile of the square
	private void addPlace(ArrayDeque<Point> places, boolean[][] isKnown, int x, int y, int size) {
		for(int i = 0; i < size * size; i++) {
			if(this.isWall(x + i % size, y + i / size)) {
				return;
			}
		}
		if(!isKnown[x][y]) {
			isKnown[x][y] = true;
			places.add(new Point(x, y));
		}
	}

// ======================================================================================================================================================

	private int getWidth() {
		return this.lines.isEmpty() ? 0 : this.lines.get(0).length();
	}

	private int getHeight() {
		return this.lines.size();
	}

	private char getTile(int x, int y) {
		return this.lines.get(y).charAt(x);
	}

	private boolean isWall(int x, int y) {
		return this.getTile(x, y) == MapFile.WALL;
	}

	// tileSize: in pixels
	GridMap createMap(int tileSize) {
		GridMap result = new GridMap(this.getWidth(), this.getHeight(), tileSize);
		for(Point wall: this.getTiles(MapFile.WALL)) {
			result.addWall(wall.x, wall.y);
		}
		for(Point tile: this.getTiles(MapFile.EQUIPMENT)) {
			result.addEquipment(tile.x, tile.y);
		}
		return result;
	}

	// All those with this character, line by line
	List<Point> getTiles(char character) {
		List<Point> result = new ArrayList<Point>();
		for(int y = 0; y < this.getHeight(); y++) {
			for(int x = 0; x < this.getWidth(); x++) {
				if(this.getTile(x, y) == character) {
					result.add(new Point(x, y));
				}
			}
		}
		return result;
	}
}
