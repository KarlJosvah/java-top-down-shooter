package ui;

import java.awt.Graphics2D;

import config.PlayerConfig;

import net.Client;
import net.Protocol;
import net.FoundServer;
import net.JoinRefused;

import root.gamestate.MenuState;
import root.gamestate.GameStateHandler;

// A player joins a server, then waits for the host to start
public class WaitingState extends MenuState {
	private static final String LEAVE = "Leave";

	private final FoundServer server;
	private Client client = null;

	public WaitingState(FoundServer server) {
		super(server.getInfo().getSettings().getName(), WaitingState.LEAVE);
		this.server = server;
	}

// ======================================================================================================================================================

	@Override
	public void init(GameStateHandler stateHandler) {
		super.init(stateHandler);
		PlayerConfig config = stateHandler.getPlayerConfig();
		this.client = new Client(this.server.getAddress(), this.server.getInfo().getPort(), stateHandler.getMatchConfig().connectionTimeout.get(), config.name.get(), config.getColorValue());
	}

	@Override
	public void tick(double elapsedSecond, long loopID) {
		this.client.tick(elapsedSecond);
	}

	@Override
	public void render(Graphics2D g, int renderWidth, int renderHeight) {
		super.renderMouseHover(g);
		int centerX = renderWidth / 2;
		int centerY = renderHeight / 2;
		boolean isFine = this.client.getState() == Client.State.CONNECTING || this.client.getState() == Client.State.JOINED;
		g.setFont(MenuState.BIG_TEXT_FONT);
		g.setColor(MenuState.OPTION_COLOR);
		MenuState.drawCentered(g, this.getTitle(), centerX, centerY - 60);
		g.setFont(MenuState.TEXT_FONT);
		g.setColor(isFine ? MenuState.HELP_COLOR : MenuState.ERROR_COLOR);
		MenuState.drawCentered(g, this.getStatusText(), centerX, centerY - 10);
		this.renderOptions(g, centerX, centerY + 60);
	}

	private String getStatusText() {
		switch(this.client.getState()) {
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

	private static String getRefusalText(JoinRefused refusal) {
		if(refusal.getReason() == JoinRefused.Reason.OTHER_VERSION) {
			return refusal.getHostVersion() > Protocol.VERSION ? "The host has a newer version of the game." : "The host has an older version of the game.";
		}
		return "The host refused your name.";
	}

// ======================================================================================================================================================

	@Override
	protected void optionSelected(String option) {
		this.escapePressed();
	}

	@Override
	protected void escapePressed() {
		this.changeState(new ServerListState());
	}

	@Override
	public void closeState() {
		this.client.close();
	}
}
