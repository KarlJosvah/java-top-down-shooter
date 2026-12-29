package ui;

import root.gamestate.MenuState;

// TODO Phase 3: show the scoreboard, and tell if the host quit
public class ResultsState extends MenuState {
	private static final String BACK_TO_LOBBY = "Return to lobby";

	public ResultsState() {
		super("Match over", ResultsState.BACK_TO_LOBBY);
	}

// ======================================================================================================================================================
	@Override
	protected void optionSelected(String option) {
		this.changeState(new LobbyState());
	}

	@Override
	protected void escapePressed() {
		this.changeState(new LobbyState());
	}
}
