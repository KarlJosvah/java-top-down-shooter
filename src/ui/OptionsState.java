package ui;

import java.awt.Graphics2D;

import config.PlayerConfig;

import tools.Log;

import root.gamestate.MenuState;
import root.gamestate.GameStateHandler;

// Every setting of both files. The panel does everything.
public class OptionsState extends MenuState {
	private OptionsPanel panel = null;

	public OptionsState() {
		super("Options");
	}

// ======================================================================================================================================================

	// What does not read the settings each time that it needs them
	static void apply(PlayerConfig config) {
		Log.setLevel(config.logLevel.get());
		Layout.setStyle(config);
	}

	@Override
	public void init(GameStateHandler stateHandler) {
		super.init(stateHandler);
		PlayerConfig config = stateHandler.getPlayerConfig();
		this.panel = new OptionsPanel(config, stateHandler.getMatchConfig(), stateHandler::isKeyDown, () -> OptionsState.apply(config), this::escapePressed);
	}

	@Override
	public void tick(double elapsedSecond, long loopID) {
		this.panel.tick(elapsedSecond);
	}

	@Override
	public void render(Graphics2D g, int renderWidth, int renderHeight) {
		this.panel.update(renderWidth, renderHeight);
		this.panel.render(g);
	}

	// The panel is as high as a small window
	@Override
	protected boolean isVersionShown() {
		return false;
	}

// ======================================================================================================================================================

	@Override
	protected boolean canOpenCommandLine() {
		return this.panel.canOpenCommandLine();
	}

	@Override
	public void keyTyped(char keyChar) {
		this.panel.type(keyChar);
	}

	@Override
	public void keyPressed(int keyCode) {
		this.panel.press(keyCode);
	}

	@Override
	public void mouseMoved(int x, int y) {
		super.updateMousePosition(x, y);
		this.panel.moveCursor(x, y);
	}

	@Override
	public void mousePressed(int x, int y, int button) {
		this.panel.press(x, y, button);
	}

	@Override
	public void mouseReleased(int x, int y, int button) {
		this.panel.release();
	}

	@Override
	public void mouseWheelMoved(int rotation) {
		this.panel.scroll(rotation);
	}

	@Override
	protected void optionSelected(String option) {
	}

	@Override
	protected void escapePressed() {
		this.changeState(new LobbyState());
	}
}
