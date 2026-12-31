package game;

import java.util.List;
import java.util.Random;
import java.util.ArrayList;

import java.awt.Point;
import java.awt.geom.Point2D;

// Chooses where a player appears: as far as possible from the others, and from where it died
class SpawnFinder {
	// The place is chosen among the best ones: else it could be guessed
	private static final double GOOD_ENOUGH = 0.9;

	private final GridMap map;
	private final Random random;
	// Where a player fits. A destructible can be there for a while.
	private final List<Point2D> places = new ArrayList<Point2D>();
	// True if the places are single tiles, else the middles of 2 x 2 tiles
	private final boolean isOnTiles;

	// Everywhere on the map
	SpawnFinder(GridMap map, Random random) {
		this.map = map;
		this.isOnTiles = false;
		int size = map.getTileSize();
		this.random = random;
		for(int x = 1; x < map.getWidth() - 1; x++) {
			for(int y = 1; y < map.getHeight() - 1; y++) {
				if(!map.isWall(x, y) && !map.isWall(x + 1, y) && !map.isWall(x, y + 1) && !map.isWall(x + 1, y + 1)) {
					this.places.add(new Point2D.Double((x + 1) * size, (y + 1) * size));
				}
			}
		}
	}

	// Only on these tiles
	SpawnFinder(GridMap map, Random random, List<Point> tiles) {
		this.map = map;
		this.random = random;
		this.isOnTiles = true;
		for(Point tile: tiles) {
			this.places.add(new Point2D.Double((tile.x + 0.5) * map.getTileSize(), (tile.y + 0.5) * map.getTileSize()));
		}
	}

// ======================================================================================================================================================

	// death: null for a first spawn. deathWeight: 1 if it counts as much as the other players, 0 if it does not count
	Point2D find(List<Point2D> others, Point2D death, double deathWeight) {
		List<Point2D> freePlaces = new ArrayList<Point2D>(this.places);
		freePlaces.removeIf(place -> !this.isFree(place));
		double[] distances = new double[freePlaces.size()];
		double best = 0;
		for(int i = 0; i < distances.length; i++) {
			distances[i] = SpawnFinder.getDistance(freePlaces.get(i), others, death, deathWeight);
			best = Math.max(best, distances[i]);
		}
		List<Point2D> goodPlaces = new ArrayList<Point2D>();
		for(int i = 0; i < distances.length; i++) {
			if(distances[i] >= best * SpawnFinder.GOOD_ENOUGH) {
				goodPlaces.add(freePlaces.get(i));
			}
		}
		return goodPlaces.get(this.random.nextInt(goodPlaces.size()));
	}

	private boolean isFree(Point2D place) {
		int size = this.map.getTileSize();
		if(this.isOnTiles) {
			return !this.map.isBlocked((int) (place.getX() / size), (int) (place.getY() / size));
		}
		return this.map.isFreePlace((int) Math.round(place.getX() / size) - 1, (int) Math.round(place.getY() / size) - 1);
	}

	// To the closest danger
	private static double getDistance(Point2D place, List<Point2D> others, Point2D death, double deathWeight) {
		double result = Double.POSITIVE_INFINITY;
		for(Point2D other: others) {
			result = Math.min(result, place.distance(other));
		}
		if(death != null && deathWeight > 0) {
			result = Math.min(result, place.distance(death) / deathWeight);
		}
		return result;
	}
}
