package ui;

import java.awt.Color;
import java.awt.Graphics2D;

import java.awt.geom.Path2D;

import java.util.Map;
import java.util.LinkedHashMap;

import game.Noise;

import render.NoiseRenderer;

// The red areas: what the player has just heard in the dark, more or less where it was
class NoiseAreas {
	private static class Area {
		// The last one of this area
		private final Noise noise;
		private double secondsLeft;

		private Area(Noise noise, double secondsLeft) {
			this.noise = noise;
			this.secondsLeft = secondsLeft;
		}
	}

	// By number of the area
	private final Map<Integer, Area> areas = new LinkedHashMap<Integer, Area>();
	// Seconds that an area takes to disappear
	private final double duration;
	private final double radius;
	private final boolean hasOwnBlasts;
	private final NoiseRenderer renderer = new NoiseRenderer();

	// hasOwnBlasts: also for what the player threw
	NoiseAreas(double duration, double radius, boolean hasOwnBlasts) {
		this.duration = duration;
		this.radius = radius;
		this.hasOwnBlasts = hasOwnBlasts;
	}

// ======================================================================================================================================================

	// view: what the player sees now
	void add(Noise noise, Path2D view) {
		// The host also tells the real place a bit out of the view: there, the player only hears it
		// What the player itself does needs no area: it knows where it is
		if(noise.isOwn && (noise.kind.isFromPlayer() || !this.hasOwnBlasts)) {
			return;
		}
		boolean isSeen = noise.isHighlighted || noise.realPlace != null && view.contains(noise.realPlace);
		this.areas.remove(noise.areaNumber);
		if(!isSeen && this.duration > 0) {
			this.areas.put(noise.areaNumber, new Area(noise, this.duration));
		}
	}

	void tick(double elapsedSecond) {
		this.areas.values().forEach(area -> area.secondsLeft -= elapsedSecond);
		this.areas.values().removeIf(area -> area.secondsLeft <= 0);
	}

	void clear() {
		this.areas.clear();
	}

	boolean isEmpty() {
		return this.areas.isEmpty();
	}

	// From 0 to 1, or 0 without this area
	double getOpacity(int areaNumber) {
		Area area = this.areas.get(areaNumber);
		return area == null ? 0 : area.secondsLeft / this.duration;
	}

	// Only what is outside of the view must be drawn. opacity: of a new area, from 0 to 1
	void render(Graphics2D worldG, Color color, double opacity) {
		for(Area area: this.areas.values()) {
			this.renderer.render(worldG, area.noise.x, area.noise.y, this.radius, color, area.secondsLeft / this.duration * opacity);
		}
	}
}
