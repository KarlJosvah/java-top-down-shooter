package ui;

import java.awt.Color;
import java.awt.Graphics2D;

import java.awt.event.KeyEvent;

import root.gamestate.GameState;
import root.gamestate.GameStateHandler;

// Empty for now: the game itself starts in Phase 1
public class MatchState extends GameState {
	private static final String HELP_TEXT = "Match - press Esc to end it";

// ======================================================================================================================================================
	@Override
	public void init(GameStateHandler stateHandler) {
		__setGameStateHandler(stateHandler);
	}

	@Override
	public void tick(double elapsedSecond, long loopID) {
	}

	@Override
	public void render(Graphics2D g, int renderWidth, int renderHeight) {
		g.setColor(Color.WHITE);
		int x = (renderWidth - g.getFontMetrics().stringWidth(MatchState.HELP_TEXT)) / 2;
		g.drawString(MatchState.HELP_TEXT, x, renderHeight / 2);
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
