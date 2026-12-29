package ui;

import root.gamestate.MenuState;

public class LobbyState extends MenuState {
	private static final String CREATE_SERVER = "Create server";
	private static final String JOIN_SERVER = "Join server";
	private static final String QUIT_GAME = "Quit game";

	public LobbyState() {
		super("Lobby", LobbyState.CREATE_SERVER, LobbyState.JOIN_SERVER, LobbyState.QUIT_GAME);
	}

// ======================================================================================================================================================
	@Override
	protected void optionSelected(String option) {
		switch(option) {
			case LobbyState.CREATE_SERVER:
				// TODO Phase 2: choose the server name, duration and map size first
				this.changeState(new MatchState());
				break;
			case LobbyState.JOIN_SERVER:
				// TODO Phase 2: list the servers of the LAN
				break;
			case LobbyState.QUIT_GAME:
				this.stateHandler.exit();
				break;
			default:
				break;
		}
	}

	@Override
	protected void escapePressed() {
		this.stateHandler.exit();
	}
}
