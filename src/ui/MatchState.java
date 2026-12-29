package ui;

import java.awt.Color;
import java.awt.Graphics2D;

import java.awt.event.KeyEvent;

import java.awt.geom.Point2D;

import java.util.Random;
import java.util.logging.Logger;

import game.Match;
import game.Player;
import game.GridMap;
import game.MapSize;

import render.Camera;
import render.AimRenderer;
import render.MapRenderer;
import render.PlayerRenderer;

import tools.Log;
import tools.Function;

import root.gamestate.GameState;
import root.gamestate.GameStateHandler;

public class MatchState extends GameState {
	private static final Logger LOGGER = Log.get(MatchState.class);
	private static final String HELP_TEXT = "Match - WASD or arrows to move, mouse to aim, Esc to end it, Space to dodge: ";
	private static final int HELP_HEIGHT = 24;
	private static final double MIN_AIM_DISTANCE = 2;

	private static final Color HELP_BACKGROUND_COLOR = new Color(0, 0, 0, 150);

	private final MapSize mapSize;
	private Match match = null;
	private Camera camera = null;
	private double gunRange = 0;
	private Color playerColor = null;

	// Size of the last frame
	private int screenWidth = 0;
	private int screenHeight = 0;
	private boolean hasCursor = false;
	private int cursorX = 0;
	private int cursorY = 0;
	private double aimAngle = 0;
	// Windows repeats a held key: a dodge only starts when Space goes down
	private boolean isDodgeKeyHeld = false;
	private boolean isDodgeAsked = false;

	public MatchState(MapSize mapSize) {
		this.mapSize = mapSize;
	}

// ======================================================================================================================================================
	@Override
	public void init(GameStateHandler stateHandler) {
		__setGameStateHandler(stateHandler);
		// TODO Phase 2: the host sends the map to the other players
		long seed = new Random().nextLong();
		this.match = new Match(stateHandler.getMatchConfig(), this.mapSize, seed);
		this.playerColor = Function.getColorFromHex(stateHandler.getPlayerConfig().color.get());
		this.camera = new Camera(stateHandler.getMatchConfig());
		this.gunRange = stateHandler.getMatchConfig().placeholderGunRange.get();
		GridMap map = this.match.getMap();
		stateHandler.setCursorVisible(false);
		LOGGER.info("Map of " + map.getWidth() + " x " + map.getHeight() + " tiles, seed " + seed);
	}

	@Override
	public void tick(double elapsedSecond, long loopID) {
		// Opposite keys cancel each other
		int directionX = this.keyDirection(KeyEvent.VK_D, KeyEvent.VK_RIGHT) - this.keyDirection(KeyEvent.VK_A, KeyEvent.VK_LEFT);
		int directionY = this.keyDirection(KeyEvent.VK_S, KeyEvent.VK_DOWN) - this.keyDirection(KeyEvent.VK_W, KeyEvent.VK_UP);
		boolean canAim = this.hasCursor && this.screenWidth > 0 && this.screenHeight > 0;
		if(canAim) {
			this.updateAimAngle();
		}
		this.match.tick(elapsedSecond, directionX, directionY, this.aimAngle, this.isDodgeAsked);
		this.isDodgeAsked = false;
		this.isDodgeKeyHeld = this.isKeyDown(KeyEvent.VK_SPACE);
		if(canAim) {
			this.camera.tick(elapsedSecond, this.cursorX, this.cursorY, this.screenWidth, this.screenHeight, this.gunRange);
		}
	}

	private void updateAimAngle() {
		Player player = this.match.getPlayer();
		Point2D cursor = this.getWorldCursor(1);
		// Too close to the center of the player, the direction would jump around
		if(cursor.distance(player.getX(), player.getY()) >= MatchState.MIN_AIM_DISTANCE) {
			this.aimAngle = Math.atan2(cursor.getY() - player.getY(), cursor.getX() - player.getX());
		}
	}

	// Point of the map under the cursor
	private Point2D getWorldCursor(double tickProgress) {
		Player player = this.match.getPlayer();
		return this.camera.toWorld(this.cursorX, this.cursorY, player.getX(tickProgress), player.getY(tickProgress), this.screenWidth, this.screenHeight, tickProgress);
	}

	// 1 if one of the keys is held, else 0
	private int keyDirection(int keyCode, int otherKeyCode) {
		return this.isKeyDown(keyCode) || this.isKeyDown(otherKeyCode) ? 1 : 0;
	}

	@Override
	public void render(Graphics2D g, int renderWidth, int renderHeight) {
		this.screenWidth = renderWidth;
		this.screenHeight = renderHeight;

		double tickProgress = this.stateHandler.getTickProgress();
		Player player = this.match.getPlayer();
		Graphics2D worldG = (Graphics2D) g.create(0, 0, renderWidth, renderHeight);
		worldG.transform(this.camera.getTransform(player.getX(tickProgress), player.getY(tickProgress), renderWidth, renderHeight, tickProgress));
		MapRenderer.render(worldG, this.match.getMap());
		if(this.hasCursor) {
			AimRenderer.renderLine(worldG, player, this.getWorldCursor(tickProgress), tickProgress);
		}
		PlayerRenderer.render(worldG, player, this.playerColor, tickProgress);
		worldG.dispose();

		// TODO Phase 7: show the dodges in the HUD
		String helpText = MatchState.HELP_TEXT + player.getDodgeCharges();
		int textWidth = g.getFontMetrics().stringWidth(helpText);
		g.setColor(MatchState.HELP_BACKGROUND_COLOR);
		g.fillRect((renderWidth - textWidth) / 2 - 10, 0, textWidth + 20, MatchState.HELP_HEIGHT);
		g.setColor(Color.WHITE);
		g.drawString(helpText, (renderWidth - textWidth) / 2, 16);

		if(this.hasCursor) {
			AimRenderer.renderReticle(g, this.cursorX, this.cursorY, this.camera.getScale(renderWidth, renderHeight));
		}
	}

	@Override
	public void closeState() {
		this.stateHandler.setCursorVisible(true);
	}

// ======================================================================================================================================================
	@Override
	public void keyPressed(int keyCode) {
		if(keyCode == KeyEvent.VK_ESCAPE) {
			// TODO Phase 7: open the pause menu instead
			this.changeState(new ResultsState());
		} else if(keyCode == KeyEvent.VK_SPACE && !this.isDodgeKeyHeld) {
			this.isDodgeKeyHeld = true;
			this.isDodgeAsked = true;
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
		this.mouseMoved(x, y);
	}

	@Override
	public void mouseMoved(int x, int y) {
		this.hasCursor = true;
		this.cursorX = x;
		this.cursorY = y;
	}

	@Override
	public void mouseWheelMoved(int rotation) {
	}
}
