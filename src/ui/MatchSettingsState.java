package ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;

import java.io.IOException;

import java.nio.file.FileSystemException;

import java.util.List;
import java.util.ArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;

import config.MatchConfig;
import config.PlayerConfig;
import config.SavedMatches;

import tools.Log;

import render.BoxRenderer;

import root.gamestate.MenuState;
import root.gamestate.GameStateHandler;

// To save the current match rules with a name, and to use saved ones
public class MatchSettingsState extends MenuState {
	private static final Logger LOGGER = Log.get(MatchSettingsState.class);

	private static final String HELP_TEXT = "Enter or a click to load. To save the current settings, type a name, then Enter. Esc to go back";
	private static final String EMPTY_TEXT = "Nothing is saved yet";
	private static final String IN_USE_TEXT = "in use";
	private static final String NAME_TEXT = "Save as";
	private static final String SAVE_TEXT = "Save";
	private static final String NO_NAME_TEXT = "Type a name first";
	private static final String WRONG_NAME_TEXT = "This name cannot be used";
	private static final String NOT_SAVED_TEXT = "Your current settings are not saved and will be lost. Choose it again to load";

	private static final int NAME_X = 110;
	private static final int NAME_WIDTH = 390;
	private static final int SAVE_WIDTH = 100;
	// A double click is not an answer to a question
	private static final long QUESTION_NANOS = 400_000_000L;

	private final SavedMatches savedMatches = new SavedMatches();
	private final TextField nameField = new TextField(SavedMatches.MAX_NAME_LENGTH);
	private final MenuList list = new MenuList();
	private List<String> names = new ArrayList<String>();
	// The names whose rules are the current ones
	private final List<String> namesInUse = new ArrayList<String>();
	// Line of the list. After the last one, it is the line to save.
	private int selected = 0;

	private String message = MatchSettingsState.HELP_TEXT;
	private Color messageColor = MenuState.HELP_COLOR;
	// Choosing the selected line again is a yes
	private boolean isAsked = false;
	private long askTime = 0;

	public MatchSettingsState() {
		super("Match settings");
	}

// ======================================================================================================================================================

	@Override
	public void init(GameStateHandler stateHandler) {
		super.init(stateHandler);
		this.readNames();
	}

	private void readNames() {
		this.namesInUse.clear();
		try {
			this.names = this.savedMatches.getNames();
		} catch(IOException e) {
			this.showProblem("Could not read the saved settings", e);
		}
		for(String name: this.names) {
			try {
				if(this.savedMatches.load(name).hasSameValues(this.stateHandler.getMatchConfig())) {
					this.namesInUse.add(name);
				}
			} catch(IOException e) {
				// It is told if the player chooses it
				LOGGER.log(Level.WARNING, "Could not read the saved settings " + name, e);
			}
		}
		this.selected = Math.min(this.selected, this.names.size());
	}

	private void show(String text, Color color) {
		this.message = text;
		this.messageColor = color;
		this.isAsked = false;
	}

	private void showProblem(String text, IOException e) {
		LOGGER.log(Level.WARNING, text, e);
		// The message of these is only a path, too long for the screen
		this.show(text + ": " + (e instanceof FileSystemException ? "the log tells why" : e.getMessage()), MenuState.ERROR_COLOR);
	}

	private void ask(String question) {
		this.show(question, MenuState.ERROR_COLOR);
		this.isAsked = true;
		this.askTime = System.nanoTime();
	}

// ======================================================================================================================================================

	@Override
	public void tick(double elapsedSecond, long loopID) {
		this.nameField.tick(elapsedSecond);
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

		this.list.update(centerX, centerY - 95, this.selected, this.names.size());
		for(int i = 0; i < MenuList.NB_ROWS && this.list.getFirstLine() + i < this.names.size(); i++) {
			this.renderName(g, this.list.getFirstLine() + i, this.list.getBounds(i));
		}
		if(this.names.isEmpty()) {
			g.setFont(MenuState.TEXT_FONT);
			g.setColor(MenuState.HELP_COLOR);
			MenuState.drawCentered(g, MatchSettingsState.EMPTY_TEXT, centerX, centerY);
		}
		this.renderSaveLine(g);

		g.setFont(MenuState.HELP_FONT);
		g.setColor(this.messageColor);
		MenuState.drawCentered(g, this.message, centerX, centerY + 158);
	}

	private void renderName(Graphics2D g, int line, Rectangle bounds) {
		String name = this.names.get(line);
		BoxRenderer.renderSolid(g, bounds, line == this.selected ? MenuState.SELECTED_OPTION_COLOR : MenuState.BOX_COLOR);
		g.setFont(MenuState.TEXT_FONT);
		g.setColor(MenuState.OPTION_COLOR);
		g.drawString(name, bounds.x + 12, bounds.y + 28);
		if(this.namesInUse.contains(name)) {
			g.setFont(MenuState.HELP_FONT);
			g.drawString(MatchSettingsState.IN_USE_TEXT, bounds.x + bounds.width - 12 - g.getFontMetrics().stringWidth(MatchSettingsState.IN_USE_TEXT), bounds.y + 26);
		}
	}

	private void renderSaveLine(Graphics2D g) {
		Rectangle bounds = this.list.getLastBounds();
		BoxRenderer.renderSolid(g, bounds, this.isSaveSelected() ? MenuState.SELECTED_OPTION_COLOR : MenuState.BOX_COLOR);
		g.setFont(MenuState.TEXT_FONT);
		g.setColor(MenuState.OPTION_COLOR);
		g.drawString(MatchSettingsState.NAME_TEXT, bounds.x + 12, bounds.y + 28);
		MenuState.drawCentered(g, MatchSettingsState.SAVE_TEXT, (int) this.getSaveBounds().getCenterX(), bounds.y + 28);
		this.nameField.render(g, bounds.x + MatchSettingsState.NAME_X, bounds.y + 4, MatchSettingsState.NAME_WIDTH, bounds.height - 8, MenuState.TEXT_FONT, true);
	}

	// Only this part of the line saves with a click: the player can also click on the name to write it
	private Rectangle getSaveBounds() {
		Rectangle line = this.list.getLastBounds();
		return new Rectangle(line.x + line.width - MatchSettingsState.SAVE_WIDTH, line.y, MatchSettingsState.SAVE_WIDTH, line.height);
	}

// ======================================================================================================================================================

	private boolean isSaveSelected() {
		return this.selected == this.names.size();
	}

	// Another line cancels the question
	private void select(int line) {
		if(line != this.selected) {
			this.playSound();
			this.selected = line;
			this.show(MatchSettingsState.HELP_TEXT, MenuState.HELP_COLOR);
		}
	}

	// The selected line
	private void choose() {
		boolean isSure = this.isAsked;
		if(isSure && System.nanoTime() - this.askTime < MatchSettingsState.QUESTION_NANOS) {
			return;
		}
		this.playSound();
		try {
			if(this.isSaveSelected()) {
				this.save(isSure);
			} else {
				this.load(this.names.get(this.selected), isSure);
			}
		} catch(IOException e) {
			this.showProblem(this.isSaveSelected() ? "Could not save" : "Could not load", e);
		}
	}

	private void save(boolean isSure) throws IOException {
		String name = this.nameField.getText();
		if(!SavedMatches.isValidName(name)) {
			this.show(name.isEmpty() ? MatchSettingsState.NO_NAME_TEXT : MatchSettingsState.WRONG_NAME_TEXT, MenuState.ERROR_COLOR);
			return;
		}
		String oldName = this.savedMatches.find(name);
		if(oldName != null && !isSure) {
			this.ask("\"" + oldName + "\" already exists. Save again to replace it");
			return;
		}
		this.savedMatches.save(name, this.stateHandler.getMatchConfig());
		this.nameField.setText("");
		this.readNames();
		this.selected = this.names.indexOf(oldName == null ? name : oldName);
		this.show("Saved as \"" + this.names.get(this.selected) + "\"", MenuState.HELP_COLOR);
	}

	private void load(String name, boolean isSure) throws IOException {
		MatchConfig config = this.stateHandler.getMatchConfig();
		boolean isLost = this.namesInUse.isEmpty() && !config.hasSameValues(new MatchConfig());
		if(isLost && !isSure) {
			this.ask(MatchSettingsState.NOT_SAVED_TEXT);
			return;
		}
		this.savedMatches.use(name, config);
		this.readNames();
		this.show("\"" + name + "\" is now used for your servers and the training ground", MenuState.HELP_COLOR);
	}

// ======================================================================================================================================================

	// From any line: writing is always for the name to save
	// A name is always being written here
	@Override
	protected boolean canOpenCommandLine() {
		return false;
	}

	@Override
	public void keyTyped(char keyChar) {
		if(PlayerConfig.isNameCharacter(keyChar)) {
			this.editName(() -> this.nameField.type(keyChar));
		}
	}

	private void editName(Runnable change) {
		this.select(this.names.size());
		this.show(MatchSettingsState.HELP_TEXT, MenuState.HELP_COLOR);
		change.run();
	}

	@Override
	public void keyPressed(int keyCode) {
		int nbLines = this.names.size() + 1;
		switch(keyCode) {
			case KeyEvent.VK_ESCAPE:
				this.escapePressed();
				break;
			case KeyEvent.VK_BACK_SPACE:
				this.editName(this.nameField::erase);
				break;
			case KeyEvent.VK_UP:
				this.select((this.selected + nbLines - 1) % nbLines);
				break;
			case KeyEvent.VK_DOWN:
				this.select((this.selected + 1) % nbLines);
				break;
			case KeyEvent.VK_ENTER:
				this.choose();
				break;
			default:
				break;
		}
	}

	// Line under the cursor, or -1
	private int getLineAt(int x, int y) {
		if(this.list.getLastBounds().contains(x, y)) {
			return this.names.size();
		}
		int row = this.list.getRowAt(x, y);
		return row >= 0 && this.list.getFirstLine() + row < this.names.size() ? this.list.getFirstLine() + row : -1;
	}

	@Override
	public void mouseMoved(int x, int y) {
		super.mouseMoved(x, y);
		int line = this.getLineAt(x, y);
		if(line >= 0) {
			this.select(line);
		}
	}

	@Override
	public void mousePressed(int x, int y, int button) {
		int line = this.getLineAt(x, y);
		if(button != MouseEvent.BUTTON1 || line < 0) {
			super.mousePressed(x, y, button);
			return;
		}
		this.select(line);
		if(line < this.names.size() || this.getSaveBounds().contains(x, y)) {
			this.choose();
		}
	}

	// Moves the choice, and the list follows it
	@Override
	public void mouseWheelMoved(int rotation) {
		if(!this.names.isEmpty()) {
			this.select(Math.max(0, Math.min(this.selected + rotation, this.names.size() - 1)));
		}
	}

	@Override
	protected void optionSelected(String option) {
	}

	@Override
	protected void escapePressed() {
		this.changeState(new LobbyState());
	}
}
