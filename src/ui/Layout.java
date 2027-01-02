package ui;

import java.awt.Graphics2D;

import config.PlayerConfig;

import render.BoxRenderer;

// Sizes and margins of what is over the match, for the size of the window and the choices of the player
public class Layout {
	// The window for which the sizes are written
	private static final double WIDTH = 1280;
	private static final double HEIGHT = 720;
	// Smaller, the texts cannot be read
	private static final double MIN_SCALE = 0.85;
	// Where everything of the HUD still has its place
	private static final double MIN_WIDTH = 600;
	private static final double MIN_HEIGHT = 380;
	// The widest panel, with its margins
	private static final double PANEL_WIDTH = 640;
	// Under the FPS
	static final int PING_TOP = 22;
	static final int PING_HEIGHT = 20;
	private static final int PING_GAP = 7;

	private static volatile double size = 1;
	private static volatile double margin = 16;

// ======================================================================================================================================================

	public static void setStyle(PlayerConfig config) {
		Layout.size = config.hudSize.get() / 100;
		Layout.margin = config.hudMargin.get();
		BoxRenderer.setStyle(config.boxCorners.get(), config.boxOpacity.get());
	}

	// Of the HUD: it grows with the window
	static double getScale(int screenWidth, int screenHeight) {
		double scale = Math.max(Layout.MIN_SCALE, Math.min(screenWidth / Layout.WIDTH, screenHeight / Layout.HEIGHT)) * Layout.size;
		return Math.min(scale, Math.min(screenWidth / Layout.MIN_WIDTH, screenHeight / Layout.MIN_HEIGHT));
	}

	// Of the panels, with longer texts: never smaller than written, unless the window is too narrow
	static double getPanelScale(int screenWidth, int screenHeight) {
		return Math.min(Math.max(1, Layout.getScale(screenWidth, screenHeight)), screenWidth / Layout.PANEL_WIDTH);
	}

	// Around the screen, in units of the HUD
	static double getMargin() {
		return Layout.margin;
	}

	// Around the screen, in pixels
	static int getPixelMargin(int screenWidth, int screenHeight) {
		return (int) Math.round(Layout.margin * Layout.getScale(screenWidth, screenHeight));
	}

	// Of the panels, under the FPS and the ping
	static int getPanelTop(int screenWidth, int screenHeight) {
		return (int) Math.ceil(Layout.PING_TOP + Layout.PING_HEIGHT * Layout.getScale(screenWidth, screenHeight)) + Layout.PING_GAP;
	}

	// To dispose after use
	static Graphics2D createGraphics(Graphics2D g, double scale) {
		Graphics2D result = (Graphics2D) g.create();
		result.scale(scale, scale);
		return result;
	}
}
