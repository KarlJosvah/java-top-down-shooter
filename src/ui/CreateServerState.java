package ui;

import java.awt.Graphics2D;

import java.awt.event.KeyEvent;

import java.io.IOException;

import java.net.InetAddress;

import java.util.logging.Level;
import java.util.logging.Logger;

import game.MapSize;

import config.MatchConfig;

import net.Server;
import net.ServerSettings;

import tools.Log;

import root.gamestate.MenuState;
import root.gamestate.GameStateHandler;

public class CreateServerState extends MenuState {
	private static final Logger LOGGER = Log.get(CreateServerState.class);

	private static final String NAME = "Name";
	private static final String DURATION = "Duration";
	private static final String KILL_GOAL = "Kill goal";
	private static final String MAP_SIZE = "Map size";
	private static final String CREATE = "Create";
	private static final String HELP_TEXT = "Up and Down to move, Left and Right to change, Enter to create, Esc to go back";

	private static final int NAME_WIDTH = 290;
	private static final int NAME_HEIGHT = 36;
	// Between the names of the settings and their values
	private static final int COLUMN_SPACE = 15;

	private final TextField nameField = new TextField(ServerSettings.MAX_NAME_LENGTH);
	private int[] durations = null;
	private int durationIndex = 0;
	private int[] killGoals = null;
	private int killGoalIndex = 0;
	private int mapSizeIndex = MapSize.RANDOM.ordinal();
	private String error = null;

	public CreateServerState() {
		super("New server", CreateServerState.NAME, CreateServerState.DURATION, CreateServerState.KILL_GOAL, CreateServerState.MAP_SIZE, CreateServerState.CREATE);
	}

// ======================================================================================================================================================

	@Override
	public void init(GameStateHandler stateHandler) {
		super.init(stateHandler);
		this.nameField.setText(stateHandler.getPlayerConfig().name.get() + "'s game");
		this.durations = stateHandler.getMatchConfig().getDurationChoices();
		this.killGoals = stateHandler.getMatchConfig().getKillGoalChoices();
	}

	@Override
	public void tick(double elapsedSecond, long loopID) {
		this.nameField.tick(elapsedSecond);
	}

	@Override
	public void render(Graphics2D g, int renderWidth, int renderHeight) {
		super.renderMouseHover(g);
		int centerX = renderWidth / 2;
		int centerY = renderHeight / 2;

		g.setFont(this.getMenuFont());
		int rowHeight = g.getFontMetrics().getHeight();
		int y = centerY - 70;
		g.setColor(MenuState.OPTION_COLOR);
		MenuState.drawCentered(g, this.getTitle(), centerX, centerY - 120);

		this.renderRow(g, CreateServerState.NAME, null, centerX, y);
		this.nameField.render(g, centerX + CreateServerState.COLUMN_SPACE, y - 32, CreateServerState.NAME_WIDTH, CreateServerState.NAME_HEIGHT, MenuState.TEXT_FONT, this.isSelected(CreateServerState.NAME));
		int duration = this.durations[this.durationIndex];
		int killGoal = this.killGoals[this.killGoalIndex];
		this.renderRow(g, CreateServerState.DURATION, duration == ServerSettings.UNLIMITED ? "Unlimited" : duration + " min", centerX, y + rowHeight);
		this.renderRow(g, CreateServerState.KILL_GOAL, killGoal == ServerSettings.NO_GOAL ? "None" : killGoal + " kills", centerX, y + rowHeight * 2);
		this.renderRow(g, CreateServerState.MAP_SIZE, MapSize.values()[this.mapSizeIndex].name(), centerX, y + rowHeight * 3);
		g.setFont(this.getMenuFont());
		g.setColor(this.getOptionColor(CreateServerState.CREATE));
		MenuState.drawCentered(g, CreateServerState.CREATE, centerX, y + rowHeight * 4 + 15);

		g.setFont(MenuState.HELP_FONT);
		g.setColor(this.error != null ? MenuState.ERROR_COLOR : MenuState.HELP_COLOR);
		MenuState.drawCentered(g, this.error != null ? this.error : CreateServerState.HELP_TEXT, centerX, centerY + 158);
	}

	private void renderRow(Graphics2D g, String option, String value, int centerX, int y) {
		g.setFont(this.getMenuFont());
		g.setColor(this.getOptionColor(option));
		g.drawString(option, centerX - CreateServerState.COLUMN_SPACE - g.getFontMetrics().stringWidth(option), y);
		if(value != null) {
			g.setColor(MenuState.OPTION_COLOR);
			g.drawString(value, centerX + CreateServerState.COLUMN_SPACE, y);
		}
	}

// ======================================================================================================================================================

	@Override
	public void keyTyped(char keyChar) {
		if(this.isSelected(CreateServerState.NAME)) {
			this.nameField.type(keyChar);
		}
	}

	@Override
	public void keyPressed(int keyCode) {
		this.error = null;
		switch(keyCode) {
			case KeyEvent.VK_BACK_SPACE:
				if(this.isSelected(CreateServerState.NAME)) {
					this.nameField.erase();
				}
				break;
			case KeyEvent.VK_LEFT:
				this.changeValue(-1);
				break;
			case KeyEvent.VK_RIGHT:
				this.changeValue(1);
				break;
			default:
				super.keyPressed(keyCode);
				break;
		}
	}

	private void changeValue(int step) {
		if(this.isSelected(CreateServerState.DURATION)) {
			this.durationIndex = Math.floorMod(this.durationIndex + step, this.durations.length);
		} else if(this.isSelected(CreateServerState.KILL_GOAL)) {
			this.killGoalIndex = Math.floorMod(this.killGoalIndex + step, this.killGoals.length);
		} else if(this.isSelected(CreateServerState.MAP_SIZE)) {
			this.mapSizeIndex = Math.floorMod(this.mapSizeIndex + step, MapSize.values().length);
		}
	}

	// Enter creates the server from any line
	@Override
	protected void optionSelected(String option) {
		String name = this.nameField.getText();
		if(name.isEmpty()) {
			this.error = "Type a name first";
			return;
		}
		ServerSettings settings = new ServerSettings(name, this.durations[this.durationIndex], this.killGoals[this.killGoalIndex], MapSize.values()[this.mapSizeIndex]);
		MatchConfig config = this.stateHandler.getMatchConfig();
		InetAddress address = config.onlyThisComputer.get() ? InetAddress.getLoopbackAddress() : null;
		try {
			this.changeState(new HostState(new Server(address, config.networkPort.get(), config.connectionTimeout.get(), settings, config.playerLimit.get())));
		} catch(IOException e) {
			LOGGER.log(Level.WARNING, "Could not open the server", e);
			this.error = "Could not open the server: " + e.getMessage();
		}
	}

	@Override
	protected void escapePressed() {
		this.changeState(new LobbyState());
	}
}
