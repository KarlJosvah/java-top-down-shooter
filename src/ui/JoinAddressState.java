package ui;

import java.awt.Graphics2D;

import java.awt.event.KeyEvent;

import net.LanAddress;

import root.gamestate.MenuState;

// To join a server that the list does not show: some networks block the search
public class JoinAddressState extends MenuState {
	private static final String JOIN = "Join";
	private static final String QUESTION_TEXT = "Address shown on the screen of the host:";
	private static final String HELP_TEXT = "Enter to join, Esc to go back";
	private static final String ERROR_TEXT = "Type a full address, like 192.168.1.20";

	// How most home networks start
	private static final String FIRST_TEXT = "192.168.";

	private static final int BOX_WIDTH = 360;
	private static final int BOX_HEIGHT = 44;

	private final TextField addressField = new TextField(LanAddress.MAX_LENGTH, LanAddress::isAddressCharacter);
	private boolean isWrong = false;

	public JoinAddressState() {
		super("IP address", JoinAddressState.JOIN);
		this.addressField.setText(JoinAddressState.FIRST_TEXT);
	}

// ======================================================================================================================================================

	@Override
	public void tick(double elapsedSecond, long loopID) {
		this.addressField.tick(elapsedSecond);
	}

	@Override
	public void render(Graphics2D g, int renderWidth, int renderHeight) {
		super.renderMouseHover(g);
		this.renderBack(g);
		int centerX = renderWidth / 2;
		int centerY = renderHeight / 2;
		g.setFont(this.getMenuFont());
		g.setColor(MenuState.OPTION_COLOR);
		MenuState.drawCentered(g, this.getTitle(), centerX, centerY - 120);
		g.setFont(MenuState.TEXT_FONT);
		g.setColor(MenuState.HELP_COLOR);
		MenuState.drawCentered(g, JoinAddressState.QUESTION_TEXT, centerX, centerY - 55);
		this.addressField.render(g, centerX - JoinAddressState.BOX_WIDTH / 2, centerY - 35, JoinAddressState.BOX_WIDTH, JoinAddressState.BOX_HEIGHT, MenuState.BIG_TEXT_FONT, true);
		this.renderOptions(g, centerX, centerY + 85);

		g.setFont(MenuState.HELP_FONT);
		g.setColor(this.isWrong ? MenuState.ERROR_COLOR : MenuState.HELP_COLOR);
		MenuState.drawCentered(g, this.isWrong ? JoinAddressState.ERROR_TEXT : JoinAddressState.HELP_TEXT, centerX, centerY + 158);
	}

// ======================================================================================================================================================

	// An address is always being written here
	@Override
	protected boolean canOpenCommandLine() {
		return false;
	}

	@Override
	public void keyTyped(char keyChar) {
		this.addressField.type(keyChar);
	}

	@Override
	public void keyPressed(int keyCode) {
		this.isWrong = false;
		if(keyCode == KeyEvent.VK_BACK_SPACE) {
			this.addressField.erase();
		} else {
			super.keyPressed(keyCode);
		}
	}

	@Override
	public void mousePressed(int x, int y, int button) {
		this.isWrong = false;
		super.mousePressed(x, y, button);
	}

	@Override
	protected void optionSelected(String option) {
		LanAddress address = LanAddress.parse(this.addressField.getText(), this.stateHandler.getMatchConfig().networkPort.get());
		if(address == null) {
			this.isWrong = true;
			return;
		}
		// Coming back here keeps the text, to correct it
		this.changeState(new WaitingState(this.addressField.getText(), address.getHost(), address.getPort(), this));
	}

	@Override
	protected void escapePressed() {
		this.changeState(new ServerListState());
	}
}
