package ui;

import java.awt.Graphics2D;

import java.awt.event.KeyEvent;

import java.io.IOException;

import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import net.ServerInfo;
import net.FoundServer;
import net.ServerFinder;
import net.ServerSettings;

import tools.Log;

import root.gamestate.MenuState;
import root.gamestate.GameStateHandler;

// Servers of the LAN, updated all the time
public class ServerListState extends MenuState {
	private static final Logger LOGGER = Log.get(ServerListState.class);

	private static final String HELP_TEXT = "Up and Down to choose, Enter to join, Esc to go back";
	private static final String ADDRESS_TEXT = "Not in the list? Type its IP address";
	private static final String SEARCH_TEXT = "Looking for servers...";
	private static final int NB_ROWS = 4;
	private static final int ROW_WIDTH = 610;
	private static final int ROW_HEIGHT = 42;

	private ServerFinder finder = null;
	private String error = null;
	// The list can change at any time: the choice is a server, not a line
	private long selectedId = 0;
	// The line under the servers
	private boolean isAddressSelected = false;

	public ServerListState() {
		super("Servers");
	}

	// Like "2 of 10 players  -  10 min  -  first to 20 kills  -  small map"
	static String getDetailsText(int nbPlayers, int playerLimit, ServerSettings settings) {
		String duration = settings.getDurationMinutes() == ServerSettings.UNLIMITED ? "no time limit" : settings.getDurationMinutes() + " min";
		String goal = settings.getKillGoal() == ServerSettings.NO_GOAL ? "" : "  -  first to " + settings.getKillGoal() + " kills";
		return nbPlayers + " of " + playerLimit + " players  -  " + duration + goal + "  -  " + settings.getMapSize().name().toLowerCase() + " map";
	}

// ======================================================================================================================================================

	@Override
	public void init(GameStateHandler stateHandler) {
		super.init(stateHandler);
		this.error = null;
		try {
			this.finder = new ServerFinder(stateHandler.getMatchConfig().networkPort.get(), stateHandler.getMatchConfig().onlyThisComputer.get());
		} catch(IOException e) {
			LOGGER.log(Level.WARNING, "Could not look for servers", e);
			this.error = "Could not use the network: " + e.getMessage();
		}
	}

	@Override
	public void tick(double elapsedSecond, long loopID) {
		if(this.finder != null) {
			this.finder.tick(elapsedSecond);
		}
	}

	private List<FoundServer> getServers() {
		return this.finder != null ? this.finder.getServers() : List.of();
	}

	// The first one if the chosen server is gone. After the last server, it is the line of the address.
	private int getSelectedLine(List<FoundServer> servers) {
		if(this.isAddressSelected) {
			return servers.size();
		}
		for(int i = 0; i < servers.size(); i++) {
			if(servers.get(i).getInfo().getServerId() == this.selectedId) {
				return i;
			}
		}
		return 0;
	}

	@Override
	public void render(Graphics2D g, int renderWidth, int renderHeight) {
		super.renderMouseHover(g);
		int centerX = renderWidth / 2;
		int centerY = renderHeight / 2;
		g.setFont(this.getMenuFont());
		g.setColor(MenuState.OPTION_COLOR);
		MenuState.drawCentered(g, this.getTitle(), centerX, centerY - 120);

		List<FoundServer> servers = this.getServers();
		int selected = this.getSelectedLine(servers);
		// The chosen one is always visible
		int first = Math.max(0, Math.min(selected - ServerListState.NB_ROWS / 2, servers.size() - ServerListState.NB_ROWS));
		for(int i = first; i < servers.size() && i < first + ServerListState.NB_ROWS; i++) {
			this.renderServer(g, servers.get(i), i == selected, centerX - ServerListState.ROW_WIDTH / 2, centerY - 95 + (i - first) * (ServerListState.ROW_HEIGHT + 4));
		}

		if(servers.isEmpty() && this.error == null) {
			g.setFont(MenuState.TEXT_FONT);
			g.setColor(MenuState.HELP_COLOR);
			MenuState.drawCentered(g, ServerListState.SEARCH_TEXT, centerX, centerY);
		}

		int addressY = centerY - 95 + ServerListState.NB_ROWS * (ServerListState.ROW_HEIGHT + 4) + 8;
		g.setColor(selected == servers.size() ? MenuState.SELECTED_OPTION_COLOR : MenuState.BOX_COLOR);
		g.fillRect(centerX - ServerListState.ROW_WIDTH / 2, addressY, ServerListState.ROW_WIDTH, ServerListState.ROW_HEIGHT);
		g.setFont(MenuState.TEXT_FONT);
		g.setColor(MenuState.OPTION_COLOR);
		MenuState.drawCentered(g, ServerListState.ADDRESS_TEXT, centerX, addressY + 28);

		g.setFont(MenuState.HELP_FONT);
		g.setColor(this.error != null ? MenuState.ERROR_COLOR : MenuState.HELP_COLOR);
		MenuState.drawCentered(g, this.error != null ? this.error : ServerListState.HELP_TEXT, centerX, centerY + 158);
	}

	private void renderServer(Graphics2D g, FoundServer server, boolean isSelected, int x, int y) {
		ServerInfo info = server.getInfo();
		g.setColor(isSelected ? MenuState.SELECTED_OPTION_COLOR : MenuState.BOX_COLOR);
		g.fillRect(x, y, ServerListState.ROW_WIDTH, ServerListState.ROW_HEIGHT);
		g.setColor(info.isSameVersion() ? MenuState.OPTION_COLOR : MenuState.HELP_COLOR);
		g.setFont(MenuState.TEXT_FONT);
		g.drawString(info.getSettings().getName(), x + 12, y + 28);
		g.setFont(MenuState.HELP_FONT);
		String details = "other version of the game";
		if(info.isSameVersion()) {
			details = ServerListState.getDetailsText(info.getNbPlayers(), info.getPlayerLimit(), info.getSettings());
		}
		g.drawString(details, x + ServerListState.ROW_WIDTH - 12 - g.getFontMetrics().stringWidth(details), y + 26);
	}

// ======================================================================================================================================================

	@Override
	public void keyPressed(int keyCode) {
		List<FoundServer> servers = this.getServers();
		if(keyCode == KeyEvent.VK_ESCAPE) {
			this.escapePressed();
		} else if(keyCode == KeyEvent.VK_UP || keyCode == KeyEvent.VK_DOWN) {
			this.playSound();
			int selected = Math.floorMod(this.getSelectedLine(servers) + (keyCode == KeyEvent.VK_UP ? -1 : 1), servers.size() + 1);
			// Without servers there is nothing to choose: the first one found is selected
			this.isAddressSelected = selected == servers.size() && !servers.isEmpty();
			if(selected < servers.size()) {
				this.selectedId = servers.get(selected).getInfo().getServerId();
			}
		} else if(keyCode == KeyEvent.VK_ENTER) {
			this.playSound();
			int selected = this.getSelectedLine(servers);
			if(selected == servers.size()) {
				this.changeState(new JoinAddressState());
			} else {
				FoundServer server = servers.get(selected);
				this.changeState(new WaitingState(server.getInfo().getSettings().getName(), server.getAddress(), server.getInfo().getPort(), this));
			}
		}
	}

	@Override
	protected void optionSelected(String option) {
	}

	@Override
	protected void escapePressed() {
		this.changeState(new LobbyState());
	}

	@Override
	public void closeState() {
		if(this.finder != null) {
			this.finder.close();
		}
	}
}
