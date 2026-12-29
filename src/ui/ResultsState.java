package ui;

import java.awt.Graphics2D;

import root.gamestate.MenuState;

// The final scores, until the player goes back to the lobby
public class ResultsState extends MenuState {
	private static final String BACK_TO_LOBBY = "Return to lobby";
	// Of everything, with 10 players: it fits in the smallest window
	private static final int HEIGHT = 340;

	private final String message;
	private final Scoreboard scoreboard;

	// message: why the match ended
	ResultsState(String message, Scoreboard scoreboard) {
		super("Match over", ResultsState.BACK_TO_LOBBY);
		this.message = message;
		this.scoreboard = scoreboard;
	}

// ======================================================================================================================================================
	@Override
	public void render(Graphics2D g, int renderWidth, int renderHeight) {
		super.renderMouseHover(g);
		int centerX = renderWidth / 2;
		int y = (renderHeight - ResultsState.HEIGHT) / 2;
		g.setFont(this.getMenuFont());
		g.setColor(MenuState.OPTION_COLOR);
		MenuState.drawCentered(g, this.getTitle(), centerX, y + 30);
		g.setFont(MenuState.HELP_FONT);
		g.setColor(MenuState.HELP_COLOR);
		MenuState.drawCentered(g, this.message, centerX, y + 50);
		this.scoreboard.render(g, centerX, y + 58);
		this.renderOptions(g, centerX, y + 328);
	}

	@Override
	protected void optionSelected(String option) {
		this.changeState(new LobbyState());
	}

	@Override
	protected void escapePressed() {
		this.changeState(new LobbyState());
	}
}
