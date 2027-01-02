package ui;

import java.awt.Graphics2D;

import java.awt.geom.Path2D;

import java.util.Map;
import java.util.List;
import java.util.TreeMap;
import java.util.HashMap;
import java.util.function.Consumer;

import render.Opacity;

// Pictures of what the player has just seen, drawn in the dark for a moment. They never move or change.
// It only uses what is on the screen: the host tells nothing more.
class Memory {
	// Something that the game knows now, seen or not
	static class Thing {
		// The pictures are drawn in the order of the keys
		private final String key;
		private final double x;
		private final double y;
		private final double size;
		private final boolean canMove;
		private final boolean isAlwaysSeen;
		private final Consumer<Graphics2D> picture;

		// size: of the square around its center, canMove: false for what stays where it is, isAlwaysSeen: also out of the view, picture: draws it as it is now
		Thing(String key, double x, double y, double size, boolean canMove, boolean isAlwaysSeen, Consumer<Graphics2D> picture) {
			this.key = key;
			this.x = x;
			this.y = y;
			this.size = size;
			this.canMove = canMove;
			this.isAlwaysSeen = isAlwaysSeen;
			this.picture = picture;
		}

		// At least its center: a small part is not enough to remember everything
		private boolean isClearlySeen(Path2D view) {
			return this.isAlwaysSeen || view.contains(this.x, this.y);
		}

		private boolean isPartlySeen(Path2D view) {
			return view.intersects(this.x - this.size / 2, this.y - this.size / 2, this.size, this.size);
		}

		// What moves can have just left from the side of the view: all its place must be seen to know that nobody is there
		private boolean isPlaceSeen(Path2D view) {
			return this.canMove ? view.contains(this.x - this.size / 2, this.y - this.size / 2, this.size, this.size) : view.contains(this.x, this.y);
		}
	}

	private static class Entry {
		// At the last moment when it was clearly seen
		private final Thing thing;
		private double secondsLeft;
		// A part of it is still seen, a bit farther
		private boolean isHidden = false;

		private Entry(Thing thing, double secondsLeft) {
			this.thing = thing;
			this.secondsLeft = secondsLeft;
		}
	}

	private final Map<String, Entry> entries = new TreeMap<String, Entry>();
	// What must not be remembered, and for how many seconds
	private final Map<String, Double> forgotten = new HashMap<String, Double>();
	private double fade = 0;

// ======================================================================================================================================================

	// view: what the player sees now, things: all that is known now, duration: in seconds, fade: seconds after it to disappear
	void tick(double elapsedSecond, Path2D view, List<Thing> things, double duration, double fade) {
		this.fade = fade;
		Map<String, Thing> known = new HashMap<String, Thing>();
		for(Thing thing: things) {
			known.put(thing.key, thing);
			if(thing.isClearlySeen(view)) {
				this.entries.put(thing.key, new Entry(thing, duration + fade));
			}
		}
		this.entries.values().removeIf(entry -> !this.keep(entry, known.get(entry.thing.key), view, duration, elapsedSecond));
		this.forgotten.replaceAll((key, secondsLeft) -> secondsLeft - elapsedSecond);
		this.forgotten.values().removeIf(secondsLeft -> secondsLeft <= 0);
		this.entries.keySet().removeAll(this.forgotten.keySet());
	}

	// now: the same thing, or null if it is not known anymore
	private boolean keep(Entry entry, Thing now, Path2D view, double duration, double elapsedSecond) {
		entry.isHidden = false;
		if(entry.thing == now) {
			// Seen during this tick
			return true;
		}
		if(now != null && now.isPartlySeen(view)) {
			double distance = Math.hypot(now.x - entry.thing.x, now.y - entry.thing.y);
			entry.isHidden = distance > 0;
			entry.secondsLeft = duration + this.fade;
			return distance <= now.size;
		}
		entry.secondsLeft = Math.min(entry.secondsLeft, duration + this.fade) - elapsedSecond;
		return entry.secondsLeft > 0 && !entry.thing.isPlaceSeen(view);
	}

	// seconds: how long it cannot come back, because the others are shown a bit in the past
	void forget(String key, double seconds) {
		this.entries.remove(key);
		this.forgotten.put(key, seconds);
	}

	void clear() {
		this.entries.clear();
		this.forgotten.clear();
	}

	// From 0 to 1, or 0 if there is no picture to draw
	double getOpacity(String key) {
		Entry entry = this.entries.get(key);
		return entry == null || entry.isHidden ? 0 : this.fade <= 0 ? 1 : Math.min(1, entry.secondsLeft / this.fade);
	}

	boolean isEmpty() {
		return this.entries.isEmpty();
	}

	// Only what is outside of the view must be drawn. opacity: of a new picture, from 0 to 1
	void render(Graphics2D worldG, double opacity) {
		for(Map.Entry<String, Entry> entry: this.entries.entrySet()) {
			double shown = this.getOpacity(entry.getKey()) * opacity;
			if(shown > 0) {
				Graphics2D g = (Graphics2D) worldG.create();
				Opacity.reduce(g, shown);
				entry.getValue().thing.picture.accept(g);
				g.dispose();
			}
		}
	}
}
