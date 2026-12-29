package ui;

import root.gamestate.MenuState;

// TODO Phase 2: enter the name and color, and only show this screen on the first launch
public class NameState extends MenuState {
	private static final String CONTINUE = "Continue";

	public NameState() {
		super("Your name", NameState.CONTINUE);
	}

// ======================================================================================================================================================
	@Override
	protected void optionSelected(String option) {
		this.changeState(new LobbyState());
	}

	@Override
	protected void escapePressed() {
		this.stateHandler.exit();
	}
}
