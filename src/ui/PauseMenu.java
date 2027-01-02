package ui;

import java.awt.Font;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

import java.awt.event.KeyEvent;

import java.util.List;
import java.util.ArrayList;

import config.Control;
import config.Controls;

import root.gamestate.MenuState;

// Over the match, which goes on behind it. With the keyboard, or with the mouse.
class PauseMenu {
	enum Choice {
		RESUME("Resume"),
		RESPAWN("Respawn"),
		CONTROLS("Controls"),
		// Its real title depends on the player
		RESET("Reset"),
		QUIT("Quit");

		private final String title;

		private Choice(String title) {
			this.title = title;
		}
	}

	private static final int CONTROLS_WIDTH = 610;
	private static final int CONTROLS_KEY_WIDTH = 120;
	private static final int CONTROLS_ROW_HEIGHT = 24;
	private static final String CONTROLS_HELP_TEXT = "Esc or click: back";

	private static final String TITLE = "Paused";
	// The others do not wait
	private static final String TITLE_HELP_TEXT = "The match goes on";
	private static final String DEAD_TEXT = "You are already respawning.";
	private static final String RESET_ALL_TITLE = "Reset everyone's stats";
	private static final String RESET_OWN_TITLE = "Reset my stats";
	private static final String RESET_TEXT = "Kills, deaths and damage go back to 0. Everyone is told.";
	private static final String RESET_CONFIRM_TITLE = "Are you sure?";
	private static final String RESET_CONFIRM_TEXT = "Choose it again to reset the stats. This cannot be undone.";
	private static final String RESET_FORBIDDEN_TEXT = "The host does not allow it.";
	private static final Color SHADOW_COLOR = new Color(0, 0, 0, 200);
	private static final Color UNAVAILABLE_COLOR = Color.GRAY;
	private static final Font HELP_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
	private static final Font KEY_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 14);
	private static final int OPTION_WIDTH = 560;
	private static final int OPTION_HEIGHT = 42;
	// Of everything: it fits in the smallest window
	private static final int HEIGHT = 330;
	private static final int TITLE_HEIGHT = 84;

	private final Font menuFont;
	// Each one: its keys, and what they do
	private final String[][] controls;
	private final String respawnText;
	private final String quitText;
	private boolean isOpen = false;
	private boolean areControlsShown = false;
	private boolean canRespawn = false;
	private final boolean isResetForAll;
	private final boolean canReset;
	// Chosen once: the second time does it
	private boolean isResetAsked = false;
	private int selected = 0;
	private int width = 0;
	private int height = 0;

	// respawnText and quitText: what these choices do, isResetForAll: true for the host, canReset: false if the host does not allow it
	PauseMenu(Font menuFont, Controls controls, String respawnText, String quitText, boolean isResetForAll, boolean canReset) {
		this.isResetForAll = isResetForAll;
		this.canReset = canReset;
		this.controls = PauseMenu.createRows(controls);
		this.menuFont = menuFont;
		this.respawnText = respawnText;
		this.quitText = quitText;
	}

// ======================================================================================================================================================

	private static String[][] createRows(Controls controls) {
		List<String[]> result = new ArrayList<String[]>();
		for(Control control: Control.values()) {
			boolean isStored = control.compareTo(Control.STORED_1) >= 0 && control.compareTo(Control.STORED_6) <= 0;
			if(control == Control.STORED_1) {
				// All of them on the same line
				String keys = "";
				for(int i = 0; i <= Control.STORED_6.ordinal() - Control.STORED_1.ordinal(); i++) {
					keys += (i == 0 ? "" : " ") + controls.getShortTitle(Control.getStored(i));
				}
				result.add(new String[] {keys, "Stored bonus / malus"});
			} else if(control == Control.ZOOM_IN) {
				result.add(new String[] {controls.getTitle(Control.ZOOM_IN, Control.ZOOM_OUT), "Zoom, with a scope"});
			} else if(!isStored && control != Control.ZOOM_OUT) {
				result.add(new String[] {controls.getTitle(control), control.getTitle()});
			}
		}
		result.add(new String[] {"Mouse", "Look and aim"});
		result.add(new String[] {"Esc", "This menu"});
		return result.toArray(new String[0][]);
	}

	String[][] getControls() {
		return this.controls;
	}

	void setOpen(boolean isOpen) {
		this.isOpen = isOpen;
		this.areControlsShown = false;
		this.select(0);
	}

	// Another choice cancels the reset
	private void select(int index) {
		this.isResetAsked &= index == this.selected;
		this.selected = index;
	}

	boolean isOpen() {
		return this.isOpen;
	}

	// width and height: of the screen, canRespawn: false for a dead player
	void update(int width, int height, boolean canRespawn) {
		this.width = width;
		this.height = height;
		this.canRespawn = canRespawn;
	}

	// Returns what the player chose, or null
	Choice press(int keyCode) {
		if(this.areControlsShown) {
			this.areControlsShown = keyCode != KeyEvent.VK_ESCAPE && keyCode != KeyEvent.VK_ENTER;
			return null;
		}
		int nbChoices = Choice.values().length;
		switch(keyCode) {
			case KeyEvent.VK_UP:
				this.select((this.selected + nbChoices - 1) % nbChoices);
				return null;
			case KeyEvent.VK_DOWN:
				this.select((this.selected + 1) % nbChoices);
				return null;
			case KeyEvent.VK_ENTER:
				return this.choose(Choice.values()[this.selected]);
			case KeyEvent.VK_ESCAPE:
				return Choice.RESUME;
			default:
				return null;
		}
	}

	void moveCursor(int x, int y) {
		Choice choice = this.areControlsShown ? null : this.getChoiceAt(x, y);
		this.select(choice == null ? this.selected : choice.ordinal());
	}

	// Same as with a key
	Choice click(int x, int y) {
		if(this.areControlsShown) {
			this.areControlsShown = false;
			return null;
		}
		Choice choice = this.getChoiceAt(x, y);
		if(choice == null) {
			return null;
		}
		this.select(choice.ordinal());
		return this.choose(choice);
	}

	private Choice choose(Choice choice) {
		if(choice == Choice.CONTROLS) {
			this.areControlsShown = true;
			return null;
		}
		if(!this.isAvailable(choice)) {
			return null;
		}
		if(choice == Choice.RESET && !this.isResetAsked) {
			this.isResetAsked = true;
			return null;
		}
		return choice;
	}

	private boolean isAvailable(Choice choice) {
		return choice == Choice.RESPAWN ? this.canRespawn : choice != Choice.RESET || this.canReset;
	}

	String getTitle(Choice choice) {
		if(choice != Choice.RESET) {
			return choice.title;
		}
		return this.isResetAsked ? PauseMenu.RESET_CONFIRM_TITLE : this.isResetForAll ? PauseMenu.RESET_ALL_TITLE : PauseMenu.RESET_OWN_TITLE;
	}

	private Choice getChoiceAt(int x, int y) {
		for(Choice choice: Choice.values()) {
			if(this.getBounds(choice).contains(x, y)) {
				return choice;
			}
		}
		return null;
	}

	Rectangle getBounds(Choice choice) {
		int top = (this.height - PauseMenu.HEIGHT) / 2 + PauseMenu.TITLE_HEIGHT;
		return new Rectangle((this.width - PauseMenu.OPTION_WIDTH) / 2, top + choice.ordinal() * PauseMenu.OPTION_HEIGHT, PauseMenu.OPTION_WIDTH, PauseMenu.OPTION_HEIGHT);
	}

	boolean areControlsShown() {
		return this.areControlsShown;
	}

// ======================================================================================================================================================

	void render(Graphics2D g) {
		Font oldFont = g.getFont();
		g.setColor(PauseMenu.SHADOW_COLOR);
		g.fillRect(0, 0, this.width, this.height);
		if(this.areControlsShown) {
			this.renderControls(g);
		} else {
			this.renderChoices(g);
		}
		g.setFont(oldFont);
	}

	private void renderChoices(Graphics2D g) {
		int top = (this.height - PauseMenu.HEIGHT) / 2;
		this.drawCentered(g, this.menuFont, Color.WHITE, PauseMenu.TITLE, top + 36);
		this.drawCentered(g, PauseMenu.HELP_FONT, Color.LIGHT_GRAY, PauseMenu.TITLE_HELP_TEXT, top + 60);
		for(Choice choice: Choice.values()) {
			Rectangle bounds = this.getBounds(choice);
			if(choice.ordinal() == this.selected) {
				g.setColor(MenuState.SELECTED_OPTION_COLOR);
				g.fill(bounds);
			}
			this.drawCentered(g, this.menuFont, this.isAvailable(choice) ? Color.WHITE : PauseMenu.UNAVAILABLE_COLOR, this.getTitle(choice), bounds.y + 31);
		}
		this.drawCentered(g, PauseMenu.HELP_FONT, Color.LIGHT_GRAY, this.getHelpText(), top + PauseMenu.HEIGHT - 14);
	}

	// About the selected choice, can be empty
	private String getHelpText() {
		switch(Choice.values()[this.selected]) {
			case RESPAWN:
				return this.canRespawn ? this.respawnText : PauseMenu.DEAD_TEXT;
			case RESET:
				return !this.canReset ? PauseMenu.RESET_FORBIDDEN_TEXT : this.isResetAsked ? PauseMenu.RESET_CONFIRM_TEXT : PauseMenu.RESET_TEXT;
			case QUIT:
				return this.quitText;
			default:
				return "";
		}
	}

	// In two columns, to fit in the smallest window
	private void renderControls(Graphics2D g) {
		int nbRows = (this.controls.length + 1) / 2;
		int top = (this.height - nbRows * PauseMenu.CONTROLS_ROW_HEIGHT) / 2;
		this.drawCentered(g, this.menuFont, Color.WHITE, Choice.CONTROLS.title, top - 24);
		for(int i = 0; i < this.controls.length; i++) {
			int x = (this.width - PauseMenu.CONTROLS_WIDTH) / 2 + i / nbRows * (PauseMenu.CONTROLS_WIDTH / 2 + 10);
			int y = top + i % nbRows * PauseMenu.CONTROLS_ROW_HEIGHT + 17;
			g.setFont(PauseMenu.KEY_FONT);
			// Many keys for the same thing are written smaller
			double keyWidth = g.getFontMetrics().stringWidth(this.controls[i][0]);
			g.setFont(PauseMenu.KEY_FONT.deriveFont((float) (PauseMenu.KEY_FONT.getSize() * Math.min(1, (PauseMenu.CONTROLS_KEY_WIDTH - 8) / keyWidth))));
			g.setColor(Color.WHITE);
			g.drawString(this.controls[i][0], x, y);
			g.setFont(PauseMenu.HELP_FONT);
			g.setColor(Color.LIGHT_GRAY);
			g.drawString(this.controls[i][1], x + PauseMenu.CONTROLS_KEY_WIDTH, y);
		}
		this.drawCentered(g, PauseMenu.HELP_FONT, Color.LIGHT_GRAY, PauseMenu.CONTROLS_HELP_TEXT, top + nbRows * PauseMenu.CONTROLS_ROW_HEIGHT + 28);
	}

	private void drawCentered(Graphics2D g, Font font, Color color, String text, int y) {
		g.setFont(font);
		g.setColor(color);
		g.drawString(text, (this.width - g.getFontMetrics().stringWidth(text)) / 2, y);
	}
}
