package root.gamestate;

import java.util.HashMap;
import java.util.HashSet;
import java.awt.Font;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.logging.Logger;

import root.Version;
import root.GameLoop;

import config.MatchConfig;
import config.PlayerConfig;

import tools.Log;

import ui.CommandLine;

public class GameStateHandler {
	private static final Logger LOGGER = Log.get(GameStateHandler.class);

	private static final Font VERSION_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 11);
	private static final Color VERSION_COLOR = Color.GRAY;
	private static final int VERSION_MARGIN = 6;

	private GameState activeState = null;
	private GameLoop gameLoop = null;
	// Over every screen. While it is open, the keys, the clicks and the wheel are not for the state.
	private final CommandLine commandLine = new CommandLine(this::getPlayerConfig);

	private HashMap<Integer, Boolean> keyUsed = new HashMap<Integer, Boolean>();
	// Keys still held since a previous state: holding Enter or Esc must not go through several screens
	private HashSet<Integer> keyIgnored = new HashSet<Integer>();

	// After a click that changed the screen: its double click must not choose something in the new one
	private static final long DOUBLE_CLICK_NANOS = 300_000_000L;
	private boolean isPressing = false;
	private boolean isChangedByClick = false;
	private long changeTime = 0;

	private final HashSet<Integer> buttonsDown = new HashSet<Integer>();
	private boolean hasCursor = false;
	private int cursorX = 0;
	private int cursorY = 0;

// ======================================================================================================================================================

	public GameStateHandler(GameLoop gameLoop, GameState firstState) {
		this.gameLoop = gameLoop;
		this.changeState(firstState);
	}

	public void setCursorVisible(boolean isVisible) {
		this.gameLoop.setCursorVisible(isVisible);
	}

	public PlayerConfig getPlayerConfig() {
		return this.gameLoop.getPlayerConfig();
	}

	public MatchConfig getMatchConfig() {
		return this.gameLoop.getMatchConfig();
	}

	public double getTickProgress() {
		return this.gameLoop.getTickProgress();
	}

	public void exit() {
		this.gameLoop.exit();
	}

// ======================================================================================================================================================

	public void changeState(GameState newState)	 {
		this.closeState();
		this.ignoreHeldKeys();
		this.isChangedByClick = this.isPressing;
		this.changeTime = System.nanoTime();
		this.activeState = newState;
		LOGGER.fine("Now in " + newState.getClass().getSimpleName());
		this.init();
		// The new state must not wait for the mouse to move to know where it is
		if(this.hasCursor) {
			this.activeState.mouseMoved(this.cursorX, this.cursorY);
		}
	}

	// Until they are released
	private void ignoreHeldKeys() {
		for(Integer keyCode: this.keyUsed.keySet()) {
			if(this.isKeyDown(keyCode)) {
				this.keyIgnored.add(keyCode);
			}
		}
	}

	public boolean isCommandLineOpen() {
		return this.commandLine.isOpen();
	}

	private void saveCursor(int x, int y) {
		this.hasCursor = true;
		this.cursorX = x;
		this.cursorY = y;
	}

	public void closeState() {
		if(this.activeState != null) {
			GameState closingState = this.activeState;
			// Forget it first, so a state is never closed twice
			this.activeState = null;
			closingState.closeState();
		}
	}

// ======================================================================================================================================================

	public void init() {
		this.activeState.init(this);
	}

	public void tick(double elapsedSecond, long loopID) {
		this.activeState.tick(elapsedSecond, loopID);
		this.commandLine.tick(elapsedSecond);
	}

	public void render(Graphics2D g, int renderWidth, int renderHeight) {
		this.activeState.render(g, renderWidth, renderHeight);
		if(this.activeState.isVersionShown()) {
			g.setFont(GameStateHandler.VERSION_FONT);
			g.setColor(GameStateHandler.VERSION_COLOR);
			g.drawString(Version.getText(), GameStateHandler.VERSION_MARGIN, renderHeight - GameStateHandler.VERSION_MARGIN);
		}
		this.commandLine.render(g, renderWidth, renderHeight, this.activeState.getCommandLineBottom(renderWidth, renderHeight));
	}

// ======================================================================================================================================================

	public void keyPressed(int keyCode) {
		this.keyUsed.put(keyCode, true);
		if(this.keyIgnored.contains(keyCode)) {
			return;
		}
		if(!this.commandLine.isOpen()) {
			this.activeState.keyPressed(keyCode);
			return;
		}
		this.commandLine.press(keyCode, this.isKeyDown(KeyEvent.VK_CONTROL));
		if(!this.commandLine.isOpen()) {
			// Holding Enter or Esc must not choose something behind it
			this.ignoreHeldKeys();
		}
		this.activeState.commandLineUsed();
	}

	public void keyTyped(char keyChar) {
		if(this.commandLine.isOpen()) {
			this.commandLine.type(keyChar);
		} else if(this.activeState.canOpenCommandLine() && this.commandLine.isOpenedBy(keyChar)) {
			this.commandLine.open();
			this.activeState.commandLineUsed();
		} else {
			this.activeState.keyTyped(keyChar);
		}
	}

	public void keyReleased(int keyCode) {
		this.keyUsed.put(keyCode, false);
		this.keyIgnored.remove(keyCode);
	}

	// The window does not receive the releases while it is not focused
	public void releaseAllKeys() {
		this.buttonsDown.clear();
		this.keyUsed.clear();
		this.keyIgnored.clear();
	}

	public boolean isKeyDown(int keyCode) {
		if(!this.keyUsed.containsKey(keyCode)) {
			return false;
		}
		return this.keyUsed.get(keyCode);
	}

	public void mouseClicked(int x, int y, int button) {
		this.activeState.mouseClicked(x, y, button);
	}

	// button: like MouseEvent.BUTTON1
	public boolean isButtonDown(int button) {
		return this.buttonsDown.contains(button);
	}

	public void mousePressed(int x, int y, int button) {
		this.buttonsDown.add(button);
		if(this.commandLine.isOpen() || this.isChangedByClick && System.nanoTime() - this.changeTime < GameStateHandler.DOUBLE_CLICK_NANOS) {
			return;
		}
		this.isPressing = true;
		this.activeState.mousePressed(x, y, button);
		this.isPressing = false;
	}

	public void mouseReleased(int x, int y, int button) {
		this.buttonsDown.remove(button);
		this.activeState.mouseReleased(x, y, button);
	}

	public void mouseDragged(int x, int y) {
		this.saveCursor(x, y);
		this.activeState.mouseDragged(x, y);
	}

	public void mouseMoved(int x, int y) {
		this.saveCursor(x, y);
		this.activeState.mouseMoved(x, y);
	}

	public void mouseWheelMoved(int rotation) {
		if(!this.commandLine.isOpen()) {
			this.activeState.mouseWheelMoved(rotation);
		}
	}
}