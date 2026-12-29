package ui;

import java.awt.Color;
import java.awt.Graphics2D;

import java.util.List;

import config.PlayerConfig;

import net.Client;
import net.Server;
import net.RemotePlayer;
import net.ServerSettings;

import render.PlayerRenderer;

import root.gamestate.MenuState;
import root.gamestate.GameStateHandler;

// The host sees who joins, before the match
public class HostState extends MenuState {
	private static final String START_MATCH = "Start match";
	private static final String CLOSE_SERVER = "Close server";

	private static final int PLAYERS_PER_COLUMN = 5;
	private static final int COLUMN_WIDTH = 250;
	private static final int ROW_HEIGHT = 25;
	private static final int PLAYER_RADIUS = 8;

	private final Server server;
	// The host plays like the others: it joins its own server
	private Client client = null;

	public HostState(Server server) {
		super(server.getSettings().getName(), HostState.START_MATCH, HostState.CLOSE_SERVER);
		this.server = server;
	}

// ======================================================================================================================================================

	@Override
	public void init(GameStateHandler stateHandler) {
		super.init(stateHandler);
		PlayerConfig config = stateHandler.getPlayerConfig();
		this.client = new Client("127.0.0.1", this.server.getPort(), stateHandler.getMatchConfig().connectionTimeout.get(), config.name.get(), config.getColorValue());
	}

	@Override
	public void tick(double elapsedSecond, long loopID) {
		this.server.tick(elapsedSecond);
		this.client.tick(elapsedSecond);
	}

	@Override
	public void render(Graphics2D g, int renderWidth, int renderHeight) {
		super.renderMouseHover(g);
		int centerX = renderWidth / 2;
		int centerY = renderHeight / 2;
		List<RemotePlayer> players = this.server.getPlayers();
		ServerSettings settings = this.server.getSettings();

		g.setFont(MenuState.BIG_TEXT_FONT);
		g.setColor(MenuState.OPTION_COLOR);
		MenuState.drawCentered(g, this.getTitle(), centerX, centerY - 125);
		g.setFont(MenuState.HELP_FONT);
		g.setColor(MenuState.HELP_COLOR);
		MenuState.drawCentered(g, players.size() + " of " + this.stateHandler.getMatchConfig().playerLimit.get() + " players  -  " + settings.getDurationMinutes() + " min  -  " + ServerListState.getMapText(settings.getMapSize()), centerX, centerY - 100);

		g.setFont(MenuState.TEXT_FONT);
		for(int i = 0; i < players.size(); i++) {
			int x = centerX - HostState.COLUMN_WIDTH + i / HostState.PLAYERS_PER_COLUMN * HostState.COLUMN_WIDTH + 30;
			int y = centerY - 70 + i % HostState.PLAYERS_PER_COLUMN * HostState.ROW_HEIGHT;
			PlayerRenderer.render(g, x, y - 7, HostState.PLAYER_RADIUS, 0, new Color(players.get(i).getColor()));
			g.setColor(MenuState.OPTION_COLOR);
			g.drawString(players.get(i).getName(), x + 20, y);
		}
		this.renderOptions(g, centerX, centerY + 95);
	}

// ======================================================================================================================================================

	@Override
	protected void optionSelected(String option) {
		if(option.equals(HostState.START_MATCH)) {
			// TODO Phase 2: play with everyone who joined. For now, the server closes and the host plays alone.
			this.changeState(new MatchState(this.server.getSettings().getMapSize()));
		} else {
			this.escapePressed();
		}
	}

	@Override
	protected void escapePressed() {
		this.changeState(new LobbyState());
	}

	@Override
	public void closeState() {
		this.client.close();
		this.server.close();
	}
}
