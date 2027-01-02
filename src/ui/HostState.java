package ui;

import java.awt.Graphics2D;

import java.util.List;
import java.util.Random;
import java.util.Collection;

import config.MatchConfig;
import config.PlayerConfig;

import net.Client;
import net.Server;
import net.LanAddress;
import net.PlayerInfo;

import root.gamestate.MenuState;
import root.gamestate.GameStateHandler;

// The host sees who joins, before the match
public class HostState extends MenuState {
	private static final String START_MATCH = "Start match";
	private static final String CLOSE_SERVER = "Close server";


	private final Server server;
	// The host plays like the others: it joins its own server
	private Session session = null;
	private String addressText = "";
	private boolean isMatchEntered = false;

	public HostState(Server server) {
		super(server.getSettings().getName(), HostState.START_MATCH, HostState.CLOSE_SERVER);
		this.server = server;
	}

// ======================================================================================================================================================

	@Override
	public void init(GameStateHandler stateHandler) {
		super.init(stateHandler);
		PlayerConfig config = stateHandler.getPlayerConfig();
		Client client = new Client("127.0.0.1", this.server.getPort(), stateHandler.getMatchConfig().connectionTimeout.get(), config.name.get(), config.getColorValue());
		this.session = new Session(this.server, client);
		MatchConfig matchConfig = stateHandler.getMatchConfig();
		List<String> addresses = LanAddress.getOwnAddresses(this.server.getPort(), matchConfig.networkPort.get(), matchConfig.onlyThisComputer.get());
		this.addressText = addresses.isEmpty() ? "No network" : "IP address: " + String.join(" or ", addresses);
	}

	@Override
	public void tick(double elapsedSecond, long loopID) {
		this.session.tick(elapsedSecond);
		if(this.session.getClient().getMatch() != null) {
			this.isMatchEntered = true;
			this.changeState(new MatchState(this.session));
		}
	}

	@Override
	public void render(Graphics2D g, int renderWidth, int renderHeight) {
		super.renderMouseHover(g);
		int centerX = renderWidth / 2;
		int centerY = renderHeight / 2;
		// Like the others see it
		Collection<PlayerInfo> players = this.session.getClient().getPlayers();

		g.setFont(MenuState.BIG_TEXT_FONT);
		g.setColor(MenuState.OPTION_COLOR);
		MenuState.drawCentered(g, this.getTitle(), centerX, centerY - 128);
		g.setFont(MenuState.HELP_FONT);
		g.setColor(MenuState.HELP_COLOR);
		MenuState.drawCentered(g, ServerListState.getDetailsText(players.size(), this.stateHandler.getMatchConfig().playerLimit.get(), this.server.getSettings()), centerX, centerY - 104);
		MenuState.drawCentered(g, this.addressText, centerX, centerY - 86);

		g.setFont(MenuState.TEXT_FONT);
		PlayerList.render(g, players, centerX, centerY - 58);
		this.renderOptions(g, centerX, centerY + 95);
	}

// ======================================================================================================================================================

	@Override
	protected void optionSelected(String option) {
		if(option.equals(HostState.START_MATCH)) {
			// The host enters the match like the others, when its client is told
			this.server.start(this.stateHandler.getMatchConfig(), new Random().nextLong());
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
		if(!this.isMatchEntered) {
			this.session.close();
		}
	}
}
