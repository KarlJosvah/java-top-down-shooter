package ui;

import java.awt.Graphics2D;

import java.io.IOException;

import java.util.Random;
import java.util.logging.Logger;

import tools.Log;

import config.MatchConfig;
import config.PlayerConfig;

import game.MapFile;

import net.TrainingClient;

import root.gamestate.MenuState;

public class LobbyState extends MenuState {
	private static final Logger LOGGER = Log.get(LobbyState.class);

	private static final String CREATE_SERVER = "Create server";
	private static final String JOIN_SERVER = "Join server";
	private static final String TRAINING_GROUND = "Training ground";
	private static final String MATCH_SETTINGS = "Match settings";
	private static final String OPTIONS = "Options";
	private static final String QUIT_GAME = "Quit game";
	// Under the title
	private static final int ERROR_SPACE = 20;

	// Why the training ground cannot start, or empty
	private String error = "";

	public LobbyState() {
		super("Lobby", LobbyState.CREATE_SERVER, LobbyState.JOIN_SERVER, LobbyState.TRAINING_GROUND, LobbyState.MATCH_SETTINGS, LobbyState.OPTIONS, LobbyState.QUIT_GAME);
	}

// ======================================================================================================================================================
	@Override
	protected void optionSelected(String option) {
		switch(option) {
			case LobbyState.CREATE_SERVER:
				this.changeState(new CreateServerState());
				break;
			case LobbyState.JOIN_SERVER:
				this.changeState(new ServerListState());
				break;
			case LobbyState.TRAINING_GROUND:
				this.startTraining();
				break;
			case LobbyState.MATCH_SETTINGS:
				this.changeState(new MatchSettingsState());
				break;
			case LobbyState.OPTIONS:
				this.changeState(new OptionsState());
				break;
			case LobbyState.QUIT_GAME:
				this.stateHandler.exit();
				break;
			default:
				break;
		}
	}

	private void startTraining() {
		MatchConfig matchConfig = this.stateHandler.getMatchConfig();
		PlayerConfig config = this.stateHandler.getPlayerConfig();
		try {
			MapFile map = MapFile.load(matchConfig);
			this.changeState(new MatchState(new Session(null, new TrainingClient(matchConfig, map, new Random().nextLong(), config.name.get(), config.getColorValue()))));
		} catch(IOException e) {
			LOGGER.warning("Could not start the training ground: " + e);
			this.error = e.getMessage();
		}
	}

	@Override
	public void render(Graphics2D g, int renderWidth, int renderHeight) {
		super.render(g, renderWidth, renderHeight);
		int titleY = this.getTitleY(g, renderHeight);
		g.setFont(MenuState.HELP_FONT);
		g.setColor(MenuState.ERROR_COLOR);
		MenuState.drawCentered(g, this.error, renderWidth / 2, titleY + LobbyState.ERROR_SPACE);
	}

	@Override
	protected void escapePressed() {
		this.stateHandler.exit();
	}
}
