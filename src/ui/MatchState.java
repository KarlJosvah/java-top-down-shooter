package ui;

import java.awt.Color;
import java.awt.Graphics2D;

import java.awt.event.KeyEvent;

import java.awt.geom.AffineTransform;

import java.util.Random;
import java.util.logging.Logger;

import game.Match;
import game.GridMap;
import game.MapSize;

import render.MapRenderer;
import render.PlayerRenderer;

import tools.Log;
import tools.Function;

import root.gamestate.GameState;
import root.gamestate.GameStateHandler;

public class MatchState extends GameState {
	private static final Logger LOGGER = Log.get(MatchState.class);
	private static final String HELP_TEXT = "Match - WASD or arrows to move, Esc to end it";
	private static final int HELP_HEIGHT = 24;

	// TODO Phase 2: the color chosen by the player
	private static final Color PLAYER_COLOR = Function.getColorFromHex("#37C2FF");

	private Match match = null;

// ======================================================================================================================================================
	@Override
	public void init(GameStateHandler stateHandler) {
		__setGameStateHandler(stateHandler);
		// TODO Phase 2: the host chooses the size, and sends the map to the other players
		long seed = new Random().nextLong();
		this.match = new Match(stateHandler.getMatchConfig(), MapSize.RANDOM, seed);
		GridMap map = this.match.getMap();
		LOGGER.info("Map of " + map.getWidth() + " x " + map.getHeight() + " tiles, seed " + seed);
	}

	@Override
	public void tick(double elapsedSecond, long loopID) {
		// Opposite keys cancel each other
		int directionX = this.keyDirection(KeyEvent.VK_D, KeyEvent.VK_RIGHT) - this.keyDirection(KeyEvent.VK_A, KeyEvent.VK_LEFT);
		int directionY = this.keyDirection(KeyEvent.VK_S, KeyEvent.VK_DOWN) - this.keyDirection(KeyEvent.VK_W, KeyEvent.VK_UP);
		this.match.tick(elapsedSecond, directionX, directionY);
	}

	// 1 if one of the keys is held, else 0
	private int keyDirection(int keyCode, int otherKeyCode) {
		return this.isKeyDown(keyCode) || this.isKeyDown(otherKeyCode) ? 1 : 0;
	}

	@Override
	public void render(Graphics2D g, int renderWidth, int renderHeight) {
		g.setColor(Color.WHITE);
		int x = (renderWidth - g.getFontMetrics().stringWidth(MatchState.HELP_TEXT)) / 2;
		g.drawString(MatchState.HELP_TEXT, x, 15);
		this.renderMap(g, renderWidth, renderHeight - MatchState.HELP_HEIGHT);
	}

	// The whole map, below the help text
	// TODO Phase 1: follow the player with the camera instead
	private void renderMap(Graphics2D g, int availableWidth, int availableHeight) {
		GridMap map = this.match.getMap();
		double mapWidth = map.getWidth() * map.getTileSize();
		double mapHeight = map.getHeight() * map.getTileSize();
		double scale = Math.min(availableWidth / mapWidth, availableHeight / mapHeight);
		if(scale <= 0) {
			return;
		}
		AffineTransform oldTransform = g.getTransform();
		g.translate((availableWidth - mapWidth * scale) / 2, MatchState.HELP_HEIGHT + (availableHeight - mapHeight * scale) / 2);
		g.scale(scale, scale);
		MapRenderer.render(g, map);
		PlayerRenderer.render(g, this.match.getPlayer(), MatchState.PLAYER_COLOR);
		g.setTransform(oldTransform);
	}

	@Override
	public void closeState() {
	}

// ======================================================================================================================================================
	@Override
	public void keyPressed(int keyCode) {
		if(keyCode == KeyEvent.VK_ESCAPE) {
			// TODO Phase 7: open the pause menu instead
			this.changeState(new ResultsState());
		}
	}

	@Override
	public void mouseClicked(int x, int y, int button) {
	}

	@Override
	public void mousePressed(int x, int y, int button) {
	}

	@Override
	public void mouseReleased(int x, int y, int button) {
	}

	@Override
	public void mouseDragged(int x, int y) {
	}

	@Override
	public void mouseMoved(int x, int y) {
	}

	@Override
	public void mouseWheelMoved(int rotation) {
	}
}
