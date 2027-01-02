package ui;

import java.awt.Graphics2D;

import config.PlayerConfig;

import net.Client;
import net.Protocol;
import net.PlayerInfo;
import net.ServerInfo;
import net.JoinRefused;

import root.gamestate.GameState;
import root.gamestate.MenuState;
import root.gamestate.GameStateHandler;

// A player joins a server, then waits for the host to start
public class WaitingState extends MenuState {
	private static final String LEAVE = "Leave";

	private final String host;
	private final int port;
	private final GameState previousState;
	private Client client = null;
	private Session session = null;
	private boolean isMatchEntered = false;

	// previousState: where to go back
	public WaitingState(String title, String host, int port, GameState previousState) {
		super(title, WaitingState.LEAVE);
		this.host = host;
		this.port = port;
		this.previousState = previousState;
	}

// ======================================================================================================================================================

	@Override
	public void init(GameStateHandler stateHandler) {
		super.init(stateHandler);
		PlayerConfig config = stateHandler.getPlayerConfig();
		this.client = new Client(this.host, this.port, stateHandler.getMatchConfig().connectionTimeout.get(), config.name.get(), config.getColorValue());
		this.session = new Session(null, this.client);
	}

	@Override
	public void tick(double elapsedSecond, long loopID) {
		this.session.tick(elapsedSecond);
		if(this.session.getClient().getMatch() != null && this.session.getClient().getState() == Client.State.JOINED) {
			this.isMatchEntered = true;
			this.changeState(new MatchState(this.session));
		}
	}

	@Override
	public void render(Graphics2D g, int renderWidth, int renderHeight) {
		super.renderMouseHover(g);
		int centerX = renderWidth / 2;
		int centerY = renderHeight / 2;
		Client.State state = this.session.getClient().getState();
		if(state == Client.State.JOINED && this.client.getServerInfo() != null) {
			this.renderRoom(g, centerX, centerY);
			return;
		}
		boolean isFine = state == Client.State.CONNECTING || state == Client.State.JOINED;
		g.setFont(MenuState.BIG_TEXT_FONT);
		g.setColor(MenuState.OPTION_COLOR);
		MenuState.drawCentered(g, this.getTitle(), centerX, centerY - 60);
		g.setFont(MenuState.TEXT_FONT);
		g.setColor(isFine ? MenuState.HELP_COLOR : MenuState.ERROR_COLOR);
		MenuState.drawCentered(g, this.getStatusText(), centerX, centerY - 10);
		g.setFont(MenuState.HELP_FONT);
		g.setColor(MenuState.HELP_COLOR);
		MenuState.drawCentered(g, this.getDetailText(), centerX, centerY + 15);
		this.renderOptions(g, centerX, centerY + 75);
	}

	// Same as what the host sees
	private void renderRoom(Graphics2D g, int centerX, int centerY) {
		ServerInfo info = this.client.getServerInfo();
		g.setFont(MenuState.BIG_TEXT_FONT);
		g.setColor(MenuState.OPTION_COLOR);
		MenuState.drawCentered(g, info.getSettings().getName(), centerX, centerY - 128);
		g.setFont(MenuState.HELP_FONT);
		g.setColor(MenuState.HELP_COLOR);
		MenuState.drawCentered(g, ServerListState.getDetailsText(this.client.getPlayers().size(), info.getPlayerLimit(), info.getSettings()), centerX, centerY - 104);
		MenuState.drawCentered(g, (this.getStatusText() + " " + this.getDetailText()).trim(), centerX, centerY - 86);
		g.setFont(MenuState.TEXT_FONT);
		PlayerList.render(g, this.client.getPlayers(), centerX, centerY - 58);
		this.renderOptions(g, centerX, centerY + 110);
	}

	private String getStatusText() {
		switch(this.session.getClient().getState()) {
			case CONNECTING:
				return "Connecting...";
			case JOINED:
				return "You are in. Waiting for the host to start.";
			case REFUSED:
				return WaitingState.getRefusalText(this.client.getRefusal());
			case FAILED:
				return "The server does not answer.";
			default:
				return "The server is closed.";
		}
	}

	// Under the status, can be empty
	private String getDetailText() {
		if(this.client.getState() == Client.State.FAILED) {
			return "Is it still open? Is the address right? Does the firewall of the host allow Java?";
		}
		if(this.client.getState() == Client.State.REFUSED && this.client.getRefusal().getReason() == JoinRefused.Reason.SERVER_FULL) {
			return "Try again when a player has left.";
		}
		PlayerInfo own = this.client.getPlayer(this.client.getPlayerId());
		if(this.client.getState() == Client.State.JOINED && own != null && !own.getName().equals(this.stateHandler.getPlayerConfig().name.get().trim())) {
			return "Your name is already used here: you are " + own.getName() + ".";
		}
		return "";
	}

	private static String getRefusalText(JoinRefused refusal) {
		if(refusal.getReason() == JoinRefused.Reason.OTHER_VERSION) {
			return refusal.getHostVersion() > Protocol.VERSION ? "The host has a newer version of the game." : "The host has an older version of the game.";
		}
		return refusal.getReason() == JoinRefused.Reason.SERVER_FULL ? "The server is full." : "The host refused your name.";
	}

// ======================================================================================================================================================

	@Override
	protected void optionSelected(String option) {
		this.escapePressed();
	}

	@Override
	protected void escapePressed() {
		this.changeState(this.previousState);
	}

	@Override
	public void closeState() {
		if(!this.isMatchEntered) {
			this.session.close();
		}
	}
}
