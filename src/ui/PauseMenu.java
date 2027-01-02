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

import render.BoxRenderer;

import root.gamestate.MenuState;

// Over the match, which goes on behind it. With the keyboard, or with the mouse.
class PauseMenu {
	enum Choice {
		RESUME("Resume"),
		RESPAWN("Respawn"),
		CONTROLS("Controls"),
		OPTIONS("Options"),
		RESET("Reset my stats"),
		// Only for the host
		RESET_ALL("Reset everyone's stats"),
		QUIT("Quit");

		private final String title;

		private Choice(String title) {
			this.title = title;
		}
	}

	private static final int CONTROLS_WIDTH = 610;
	private static final int CONTROLS_KEY_WIDTH = 120;
	private static final int CONTROLS_ROW_HEIGHT = 23;
	private static final String CONTROLS_HELP_TEXT = "Esc or click: back";

	private static final String TITLE = "Paused";
	// The others do not wait
	private static final String TITLE_HELP_TEXT = "The match goes on";
	private static final String DEAD_TEXT = "You are already respawning.";
	private static final String RESET_TEXT = "Your kills, deaths and damage go back to 0. Everyone is told.";
	private static final String RESET_ALL_TEXT = "The kills, deaths and damage of all the players go back to 0.";
	private static final String RESET_CONFIRM_TITLE = "Are you sure?";
	private static final String RESET_CONFIRM_TEXT = "Choose it again to reset the stats. This cannot be undone.";
	private static final String RESET_FORBIDDEN_TEXT = "The host does not allow it.";
	private static final Color SHADOW_COLOR = new Color(0, 0, 0, 130);
	// Around the choices: with all of them, it still fits in the smallest window
	private static final int BOX_MARGIN = 10;
	private static final Color UNAVAILABLE_COLOR = Color.GRAY;
	private static final Font HELP_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 14);
	private static final Font KEY_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 14);
	private static final int OPTION_WIDTH = 560;
	// With all the choices, everything fits in the smallest window
	private static final int OPTION_HEIGHT = 34;
	private static final int TITLE_HEIGHT = 84;
	private static final int HELP_HEIGHT = 30;

	private final Font menuFont;
	// Each one: its keys, and what they do
	private final String[][] controls;
	private final String respawnText;
	private final String quitText;
	private boolean isOpen = false;
	private boolean areControlsShown = false;
	private boolean canRespawn = false;
	// In the order of the screen
	private final List<Choice> choices = new ArrayList<Choice>(List.of(Choice.values()));
	private final boolean canReset;
	// Chosen once: the second time does it
	private boolean isResetAsked = false;
	private int selected = 0;
	// Of the screen, in the units of the sizes above
	private int width = 0;
	private int height = 0;
	private double scale = 1;

	// respawnText and quitText: what these choices do, canResetAll: true for the host, canReset: false if the host does not allow it
	PauseMenu(Font menuFont, Controls controls, String respawnText, String quitText, boolean canResetAll, boolean canReset) {
		if(!canResetAll) {
			this.choices.remove(Choice.RESET_ALL);
		}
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
		result.add(new String[] {controls.getCommandKey(), "Command line"});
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
		this.scale = Layout.getPanelScale(width, height);
		this.width = (int) Math.ceil(width / this.scale);
		this.height = (int) Math.ceil(height / this.scale);
		this.canRespawn = canRespawn;
	}

	// Returns what the player chose, or null
	Choice press(int keyCode) {
		if(this.areControlsShown) {
			this.areControlsShown = keyCode != KeyEvent.VK_ESCAPE && keyCode != KeyEvent.VK_ENTER;
			return null;
		}
		int nbChoices = this.choices.size();
		switch(keyCode) {
			case KeyEvent.VK_UP:
				this.select((this.selected + nbChoices - 1) % nbChoices);
				return null;
			case KeyEvent.VK_DOWN:
				this.select((this.selected + 1) % nbChoices);
				return null;
			case KeyEvent.VK_ENTER:
				return this.choose(this.choices.get(this.selected));
			case KeyEvent.VK_ESCAPE:
				return Choice.RESUME;
			default:
				return null;
		}
	}

	void moveCursor(int x, int y) {
		Choice choice = this.areControlsShown ? null : this.getChoiceAt(x, y);
		this.select(choice == null ? this.selected : this.choices.indexOf(choice));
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
		this.select(this.choices.indexOf(choice));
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
		if(PauseMenu.isReset(choice) && !this.isResetAsked) {
			this.isResetAsked = true;
			return null;
		}
		return choice;
	}

	private static boolean isReset(Choice choice) {
		return choice == Choice.RESET || choice == Choice.RESET_ALL;
	}

	private boolean isAvailable(Choice choice) {
		return choice == Choice.RESPAWN ? this.canRespawn : choice != Choice.RESET || this.canReset;
	}

	String getTitle(Choice choice) {
		boolean isAsked = this.isResetAsked && PauseMenu.isReset(choice) && choice == this.choices.get(this.selected);
		return isAsked ? PauseMenu.RESET_CONFIRM_TITLE : choice.title;
	}

	List<Choice> getChoices() {
		return this.choices;
	}

	// x and y: on the screen
	private Choice getChoiceAt(int x, int y) {
		for(Choice choice: this.choices) {
			if(this.getBounds(choice).contains(x / this.scale, y / this.scale)) {
				return choice;
			}
		}
		return null;
	}

	// Of everything
	private int getHeight() {
		return PauseMenu.TITLE_HEIGHT + this.choices.size() * PauseMenu.OPTION_HEIGHT + PauseMenu.HELP_HEIGHT;
	}

	// choice: one of getChoices
	Rectangle getBounds(Choice choice) {
		int top = (this.height - this.getHeight()) / 2 + PauseMenu.TITLE_HEIGHT;
		return new Rectangle((this.width - PauseMenu.OPTION_WIDTH) / 2, top + this.choices.indexOf(choice) * PauseMenu.OPTION_HEIGHT, PauseMenu.OPTION_WIDTH, PauseMenu.OPTION_HEIGHT);
	}

	boolean areControlsShown() {
		return this.areControlsShown;
	}

// ======================================================================================================================================================

	void render(Graphics2D screenG) {
		Graphics2D g = Layout.createGraphics(screenG, this.scale);
		g.setColor(PauseMenu.SHADOW_COLOR);
		g.fillRect(0, 0, this.width, this.height);
		if(this.areControlsShown) {
			this.renderControls(g);
		} else {
			this.renderChoices(g);
		}
		g.dispose();
	}

	private void renderChoices(Graphics2D g) {
		int top = (this.height - this.getHeight()) / 2;
		this.renderBox(g, PauseMenu.OPTION_WIDTH, top, this.getHeight());
		this.drawCentered(g, this.menuFont, Color.WHITE, PauseMenu.TITLE, top + 36);
		this.drawCentered(g, PauseMenu.HELP_FONT, Color.LIGHT_GRAY, PauseMenu.TITLE_HELP_TEXT, top + 60);
		for(Choice choice: this.choices) {
			Rectangle bounds = this.getBounds(choice);
			if(choice == this.choices.get(this.selected)) {
				BoxRenderer.fill(g, bounds.x, bounds.y, bounds.width, bounds.height, MenuState.SELECTED_OPTION_COLOR);
			}
			this.drawCentered(g, this.menuFont, this.isAvailable(choice) ? Color.WHITE : PauseMenu.UNAVAILABLE_COLOR, this.getTitle(choice), bounds.y + 27);
		}
		this.drawCentered(g, PauseMenu.HELP_FONT, Color.LIGHT_GRAY, this.getHelpText(), top + this.getHeight() - 14);
	}

	// width: of what is inside
	private void renderBox(Graphics2D g, int boxWidth, int top, int boxHeight) {
		BoxRenderer.render(g, (this.width - boxWidth) / 2 - PauseMenu.BOX_MARGIN, top, boxWidth + PauseMenu.BOX_MARGIN * 2, boxHeight);
	}

	// About the selected choice, can be empty
	private String getHelpText() {
		switch(this.choices.get(this.selected)) {
			case RESPAWN:
				return this.canRespawn ? this.respawnText : PauseMenu.DEAD_TEXT;
			case RESET:
				return !this.canReset ? PauseMenu.RESET_FORBIDDEN_TEXT : this.isResetAsked ? PauseMenu.RESET_CONFIRM_TEXT : PauseMenu.RESET_TEXT;
			case RESET_ALL:
				return this.isResetAsked ? PauseMenu.RESET_CONFIRM_TEXT : PauseMenu.RESET_ALL_TEXT;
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
		this.renderBox(g, PauseMenu.CONTROLS_WIDTH, top - 52, nbRows * PauseMenu.CONTROLS_ROW_HEIGHT + 92);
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
