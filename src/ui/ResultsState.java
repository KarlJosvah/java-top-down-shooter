package ui;

import java.awt.Graphics2D;

import root.gamestate.MenuState;

// TODO Phase 3: show the scoreboard
public class ResultsState extends MenuState {
	private static final String BACK_TO_LOBBY = "Return to lobby";

	private final String message;

	// message: why the match ended, or an empty text
	public ResultsState(String message) {
		super("Match over", ResultsState.BACK_TO_LOBBY);
		this.message = message;
	}

// ======================================================================================================================================================
	@Override
	public void render(Graphics2D g, int renderWidth, int renderHeight) {
		super.render(g, renderWidth, renderHeight);
		g.setFont(MenuState.TEXT_FONT);
		g.setColor(MenuState.HELP_COLOR);
		MenuState.drawCentered(g, this.message, renderWidth / 2, renderHeight / 2 - 5);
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
