package ui;

import java.awt.Font;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.FontMetrics;

import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;

import java.io.IOException;

import java.util.List;
import java.util.Locale;
import java.util.ArrayList;
import java.util.stream.Collectors;
import java.util.function.IntPredicate;
import java.util.logging.Level;
import java.util.logging.Logger;

import config.Config;
import config.Binding;
import config.Control;
import config.Setting;
import config.Controls;
import config.MatchConfig;
import config.PlayerConfig;

import tools.Log;

import render.BoxRenderer;

import root.gamestate.MenuState;

// All the settings of the files, made from their list: a new setting is here by itself. In the lobby, and over a match.
class OptionsPanel {
	private static final Logger LOGGER = Log.get(OptionsPanel.class);

	private static final String BACK_TEXT = "< Back";
	private static final String SEARCH_TEXT = "Type to search";
	private static final String EMPTY_TEXT = "Nothing found in this tab";
	private static final String RESET_GROUP_TEXT = "Reset group";
	private static final String RESET_CONFIRM_TEXT = "Are you sure?";
	private static final String RESET_TEXT = "Reset";
	private static final String HELP_TEXT = "Enter or a click to change. Delete to reset. Page up and down for the groups";
	private static final String TABS_HELP_TEXT = ". Tab for the other tab";
	private static final String KEYS_HELP_TEXT = "Enter or a click for a new key. Insert or a right click for one more";
	private static final String EDIT_HELP_TEXT = "Enter to use it, Esc to cancel";
	private static final String PRESS_TEXT = "Press a key...";
	private static final String NEW_KEY_TEXT = "A key, a mouse button or the wheel, also with Ctrl. It replaces the old ones. Esc to cancel";
	private static final String MORE_KEY_TEXT = "One more key, mouse button or wheel, also with Ctrl. Esc to cancel";
	private static final String UNKNOWN_KEY_TEXT = "The game cannot use this one. Press another one";

	// All the sizes are for a panel scale of 1: see Layout
	private static final int WIDTH = 624;
	private static final int MAX_HEIGHT = 620;
	// Around the panel
	private static final int SPACE = 8;
	private static final int MARGIN = 8;
	private static final int HEADER_HEIGHT = 28;
	private static final int BACK_WIDTH = 76;
	private static final int TAB_WIDTH = 92;
	private static final int SEARCH_WIDTH = 190;
	private static final int FOOTER_HEIGHT = 56;
	private static final int FOOTER_LINE_HEIGHT = 16;
	private static final int GROUP_WIDTH = 120;
	private static final int GROUP_HEIGHT = 23;
	private static final int ROW_HEIGHT = 27;
	private static final int SCROLL_BAR_WIDTH = 4;
	private static final int VALUE_WIDTH = 210;
	private static final int RESET_WIDTH = 46;
	private static final int SWITCH_WIDTH = 34;
	private static final int MAX_TEXT_LENGTH = 200;
	private static final int MAX_SEARCH_LENGTH = 30;

	private static final Font TITLE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 14);
	private static final Font TEXT_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
	private static final Font VALUE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 13);
	private static final int MIN_FONT_SIZE = 10;
	private static final Font SMALL_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
	private static final Color ROW_COLOR = new Color(255, 255, 255, 14);
	private static final Color SELECTED_ROW_COLOR = new Color(255, 255, 255, 48);
	private static final Color BUTTON_COLOR = new Color(40, 45, 57);
	private static final Color HELP_COLOR = Color.LIGHT_GRAY;
	// Of the values that are not the default
	private static final Color CHANGED_COLOR = new Color(255, 212, 59);
	private static final Color ERROR_COLOR = new Color(250, 82, 82);
	private static final Color ON_COLOR = new Color(61, 220, 132);
	private static final Color OFF_COLOR = new Color(115, 118, 126);

	// A double click must not do two things
	private static final double CLICK_DELAY = 0.3;

	private enum Edit {
		NONE,
		TEXT,
		COLOR,
		NEW_KEY,
		MORE_KEY
	}

	private enum Tab {
		PLAYER("Player"),
		MATCH("Match");

		private final String title;

		private Tab(String title) {
			this.title = title;
		}
	}

	private final PlayerConfig playerConfig;
	private final Controls controls;
	// Null during a match: its rules cannot change
	private final MatchConfig matchConfig;
	private final IntPredicate isKeyDown;
	private final Runnable changed;
	private final Runnable closed;

	private Tab tab = Tab.PLAYER;
	private List<String> sections = new ArrayList<String>();
	private String section = "";
	private final TextField searchField = new TextField(OptionsPanel.MAX_SEARCH_LENGTH, OptionsPanel::isWritten);
	// Those of the section, or those that are found
	private List<Setting<?>> shown = new ArrayList<Setting<?>>();
	private int selected = 0;
	private int firstRow = 0;
	private int firstGroup = 0;

	private Edit edit = Edit.NONE;
	private TextField valueField = null;
	private ColorPicker picker = null;
	// Ctrl is down, and can be the new key if nothing comes with it
	private boolean isCtrlPressed = false;
	// Its next presses and letters are not for the panel until it is released, 0 for none
	private int ignoredKey = 0;
	private double clickDelay = 0;
	private boolean isGroupResetAsked = false;

	// Empty for the normal help
	private String message = "";
	private Color messageColor = OptionsPanel.ERROR_COLOR;

	// Of the screen, in the units of the sizes above
	private double scale = 1;
	private int screenWidth = 0;
	private int screenHeight = 0;
	private int cursorX = -1;
	private int cursorY = -1;

	// matchConfig: null to hide its tab, changed: called after each change, closed: when the player leaves
	OptionsPanel(PlayerConfig playerConfig, MatchConfig matchConfig, IntPredicate isKeyDown, Runnable changed, Runnable closed) {
		this.playerConfig = playerConfig;
		this.controls = new Controls(playerConfig);
		this.matchConfig = matchConfig;
		this.isKeyDown = isKeyDown;
		this.changed = changed;
		this.closed = closed;
		this.openTab(Tab.PLAYER);
	}

// ======================================================================================================================================================

	// What can be written with the keyboard
	private static boolean isWritten(char character) {
		return !Character.isISOControl(character) && character != KeyEvent.CHAR_UNDEFINED;
	}

	private Config getConfig() {
		return this.tab == Tab.PLAYER ? this.playerConfig : this.matchConfig;
	}

	private void openTab(Tab newTab) {
		this.tab = newTab;
		this.sections = this.getConfig().getSettings().stream().map(Setting::getSection).distinct().collect(Collectors.toList());
		this.firstGroup = 0;
		this.section = this.sections.get(0);
		this.updateShown();
	}

	private void openSection(String newSection) {
		this.section = newSection;
		this.searchField.setText("");
		this.updateShown();
	}

	private boolean isSearching() {
		return !this.searchField.getText().isEmpty();
	}

	// After the tab, the section or the search changed
	private void updateShown() {
		String[] words = this.searchField.getText().toLowerCase(Locale.ROOT).split("\\s+");
		this.shown = this.getConfig().getSettings().stream().filter(setting -> this.isSearching() ? OptionsPanel.isFound(setting, words) : setting.getSection().equals(this.section)).collect(Collectors.toList());
		this.selected = 0;
		this.firstRow = 0;
		this.isGroupResetAsked = false;
		this.message = "";
	}

	// All the words, anywhere
	private static boolean isFound(Setting<?> setting, String[] words) {
		String text = (setting.getTitle() + " " + setting.getKey() + " " + setting.getDescription()).toLowerCase(Locale.ROOT);
		for(String word: words) {
			if(!text.contains(word)) {
				return false;
			}
		}
		return true;
	}

	List<Setting<?>> getShown() {
		return this.shown;
	}

	// Null if nothing is found
	Setting<?> getSelected() {
		return this.selected < this.shown.size() ? this.shown.get(this.selected) : null;
	}

	String getMessage() {
		return this.message;
	}

	private void show(String text, Color color) {
		this.message = text;
		this.messageColor = color;
	}

	private void select(int row) {
		if(row != this.selected && row >= 0 && row < this.shown.size()) {
			this.selected = row;
			this.message = "";
		}
		this.isGroupResetAsked = false;
	}

// ======================================================================================================================================================

	// Width and height: of the screen
	void update(int width, int height) {
		this.scale = Layout.getPanelScale(width, height);
		this.screenWidth = (int) (width / this.scale);
		this.screenHeight = (int) (height / this.scale);
		this.firstRow = Math.max(0, Math.min(this.firstRow, this.shown.size() - this.getNbRows()));
		// The open group is always visible
		int group = this.sections.indexOf(this.section);
		this.firstGroup = Math.max(group - this.getNbGroups() + 1, Math.min(group, this.firstGroup));
	}

	private Rectangle getBounds() {
		int height = Math.min(OptionsPanel.MAX_HEIGHT, this.screenHeight - OptionsPanel.SPACE * 2);
		return new Rectangle((this.screenWidth - OptionsPanel.WIDTH) / 2, (this.screenHeight - height) / 2, OptionsPanel.WIDTH, height);
	}

	private Rectangle getBackBounds() {
		Rectangle panel = this.getBounds();
		return new Rectangle(panel.x + OptionsPanel.MARGIN, panel.y + OptionsPanel.MARGIN, OptionsPanel.BACK_WIDTH, OptionsPanel.HEADER_HEIGHT);
	}

	private Rectangle getTabBounds(Tab shownTab) {
		Rectangle back = this.getBackBounds();
		return new Rectangle(back.x + back.width + OptionsPanel.MARGIN * 2 + shownTab.ordinal() * (OptionsPanel.TAB_WIDTH + OptionsPanel.MARGIN), back.y, OptionsPanel.TAB_WIDTH, back.height);
	}

	private Rectangle getSearchBounds() {
		Rectangle panel = this.getBounds();
		return new Rectangle(panel.x + panel.width - OptionsPanel.MARGIN - OptionsPanel.SEARCH_WIDTH, panel.y + OptionsPanel.MARGIN, OptionsPanel.SEARCH_WIDTH, OptionsPanel.HEADER_HEIGHT);
	}

	// Between the header and the footer: the groups and the settings
	private Rectangle getBodyBounds() {
		Rectangle panel = this.getBounds();
		int top = OptionsPanel.MARGIN * 2 + OptionsPanel.HEADER_HEIGHT;
		return new Rectangle(panel.x + OptionsPanel.MARGIN, panel.y + top, panel.width - OptionsPanel.MARGIN * 2, panel.height - top - OptionsPanel.FOOTER_HEIGHT);
	}

	private int getNbRows() {
		return this.getBodyBounds().height / OptionsPanel.ROW_HEIGHT;
	}

	// One less: the button to reset is under them
	private int getNbGroups() {
		return this.getBodyBounds().height / OptionsPanel.GROUP_HEIGHT - 1;
	}

	// index: in the sections
	private Rectangle getGroupBounds(int index) {
		Rectangle body = this.getBodyBounds();
		return new Rectangle(body.x, body.y + (index - this.firstGroup) * OptionsPanel.GROUP_HEIGHT, OptionsPanel.GROUP_WIDTH, OptionsPanel.GROUP_HEIGHT - 2);
	}

	private Rectangle getResetGroupBounds() {
		Rectangle body = this.getBodyBounds();
		return new Rectangle(body.x, body.y + this.getNbGroups() * OptionsPanel.GROUP_HEIGHT, OptionsPanel.GROUP_WIDTH, OptionsPanel.GROUP_HEIGHT - 2);
	}

	// index: in the shown settings
	Rectangle getRowBounds(int index) {
		Rectangle body = this.getBodyBounds();
		int left = OptionsPanel.GROUP_WIDTH + OptionsPanel.MARGIN;
		return new Rectangle(body.x + left, body.y + (index - this.firstRow) * OptionsPanel.ROW_HEIGHT, body.width - left - OptionsPanel.SCROLL_BAR_WIDTH - 4, OptionsPanel.ROW_HEIGHT - 2);
	}

	private static Rectangle getValueBounds(Rectangle row) {
		return new Rectangle(row.x + row.width - OptionsPanel.RESET_WIDTH - 6 - OptionsPanel.VALUE_WIDTH, row.y, OptionsPanel.VALUE_WIDTH, row.height);
	}

	private static Rectangle getResetBounds(Rectangle row) {
		return new Rectangle(row.x + row.width - OptionsPanel.RESET_WIDTH - 2, row.y + 3, OptionsPanel.RESET_WIDTH, row.height - 6);
	}

	// Or -1
	private int getRowAt(int x, int y) {
		for(int i = this.firstRow; i < Math.min(this.shown.size(), this.firstRow + this.getNbRows()); i++) {
			if(this.getRowBounds(i).contains(x, y)) {
				return i;
			}
		}
		return -1;
	}

// ======================================================================================================================================================

	void tick(double elapsedSecond) {
		this.searchField.tick(elapsedSecond);
		this.clickDelay = Math.max(0, this.clickDelay - elapsedSecond);
		if(this.valueField != null) {
			this.valueField.tick(elapsedSecond);
		}
		if(this.picker != null) {
			this.picker.tick(elapsedSecond);
		}
		if(this.ignoredKey != 0 && !this.isKeyDown.test(this.ignoredKey)) {
			this.ignoredKey = 0;
		}
		if(this.isCtrlPressed && !this.isKeyDown.test(KeyEvent.VK_CONTROL)) {
			// Nothing came with it
			this.capture(Binding.Type.KEY, KeyEvent.VK_CONTROL);
		}
	}

	private boolean isCapturing() {
		return this.edit == Edit.NEW_KEY || this.edit == Edit.MORE_KEY;
	}

	// Not while a value, a key or a search is written
	boolean canOpenCommandLine() {
		return this.edit == Edit.NONE && !this.isSearching() && this.ignoredKey == 0;
	}

	void type(char character) {
		if(this.ignoredKey != 0 || this.isCapturing()) {
			return;
		}
		if(this.edit == Edit.TEXT) {
			this.valueField.type(character);
		} else if(this.edit == Edit.COLOR) {
			this.picker.type(character);
		} else {
			this.searchField.type(character);
			this.updateShown();
		}
	}

	void press(int keyCode) {
		if(keyCode == this.ignoredKey) {
			return;
		}
		if(this.isCapturing()) {
			this.pressCaptured(keyCode);
			return;
		}
		// The others can be held
		if(keyCode == KeyEvent.VK_ENTER || keyCode == KeyEvent.VK_ESCAPE || keyCode == KeyEvent.VK_TAB || keyCode == KeyEvent.VK_DELETE || keyCode == KeyEvent.VK_INSERT) {
			this.ignoredKey = keyCode;
		}
		if(this.edit != Edit.NONE) {
			this.pressEdited(keyCode);
			return;
		}
		switch(keyCode) {
			case KeyEvent.VK_ESCAPE:
				if(this.isSearching()) {
					this.openSection(this.section);
				} else {
					this.closed.run();
				}
				break;
			case KeyEvent.VK_TAB:
				this.openOtherTab();
				break;
			case KeyEvent.VK_BACK_SPACE:
				this.searchField.erase();
				this.updateShown();
				break;
			case KeyEvent.VK_UP:
			case KeyEvent.VK_DOWN:
				this.moveSelection(keyCode == KeyEvent.VK_UP ? -1 : 1);
				break;
			case KeyEvent.VK_PAGE_UP:
			case KeyEvent.VK_PAGE_DOWN:
				this.moveSection(keyCode == KeyEvent.VK_PAGE_UP ? -1 : 1);
				break;
			case KeyEvent.VK_LEFT:
			case KeyEvent.VK_RIGHT:
				this.changeBy(keyCode == KeyEvent.VK_LEFT ? -1 : 1);
				break;
			case KeyEvent.VK_ENTER:
				this.start(false);
				break;
			case KeyEvent.VK_INSERT:
				this.start(true);
				break;
			case KeyEvent.VK_DELETE:
				this.reset();
				break;
			default:
				break;
		}
	}

	private void pressEdited(int keyCode) {
		if(keyCode == KeyEvent.VK_ESCAPE) {
			this.stop();
		} else if(keyCode == KeyEvent.VK_ENTER) {
			this.use();
		} else if(this.edit == Edit.COLOR) {
			this.picker.press(keyCode);
		} else if(keyCode == KeyEvent.VK_BACK_SPACE) {
			this.valueField.erase();
		}
	}

	private void pressCaptured(int keyCode) {
		if(keyCode == KeyEvent.VK_ESCAPE) {
			this.ignoredKey = keyCode;
			this.stop();
		} else if(keyCode == KeyEvent.VK_CONTROL) {
			this.isCtrlPressed = true;
		} else {
			// Its letter is not for the search
			this.ignoredKey = keyCode;
			this.capture(Binding.Type.KEY, keyCode);
		}
	}

	private void openOtherTab() {
		if(this.matchConfig != null) {
			this.openTab(this.tab == Tab.PLAYER ? Tab.MATCH : Tab.PLAYER);
		}
	}

	private void moveSelection(int direction) {
		if(this.shown.isEmpty()) {
			return;
		}
		this.select((this.selected + direction + this.shown.size()) % this.shown.size());
		this.firstRow = Math.max(this.selected - this.getNbRows() + 1, Math.min(this.selected, this.firstRow));
	}

	private void moveSection(int direction) {
		int nbSections = this.sections.size();
		this.openSection(this.sections.get((this.sections.indexOf(this.section) + direction + nbSections) % nbSections));
	}

// ======================================================================================================================================================

	// x and y: on the screen
	void moveCursor(int x, int y) {
		this.cursorX = (int) (x / this.scale);
		this.cursorY = (int) (y / this.scale);
		if(this.edit == Edit.COLOR) {
			this.picker.drag(this.cursorX, this.cursorY);
		} else if(this.edit == Edit.NONE && !this.isGroupResetAsked) {
			this.select(this.getRowAt(this.cursorX, this.cursorY));
		}
	}

	void release() {
		if(this.picker != null) {
			this.picker.release();
		}
	}

	// button: like MouseEvent.BUTTON1
	void press(int x, int y, int button) {
		if(this.clickDelay > 0) {
			return;
		}
		this.moveCursor(x, y);
		if(this.isCapturing()) {
			this.capture(Binding.Type.BUTTON, button);
			return;
		}
		if(this.edit == Edit.COLOR && this.picker.contains(this.cursorX, this.cursorY)) {
			this.picker.press(this.cursorX, this.cursorY);
			return;
		}
		boolean isField = this.edit == Edit.TEXT && OptionsPanel.getValueBounds(this.getRowBounds(this.selected)).contains(this.cursorX, this.cursorY);
		if(isField) {
			return;
		}
		if(this.edit != Edit.NONE) {
			// A click beside it is a yes. If the value is not valid, the player sees why.
			this.use();
			this.clickDelay = OptionsPanel.CLICK_DELAY;
			return;
		}
		if(button == MenuState.BACK_BUTTON) {
			this.closed.run();
		} else if(button == MouseEvent.BUTTON1 && this.clickButtons()) {
			return;
		} else if(button == MouseEvent.BUTTON1 || button == MouseEvent.BUTTON3) {
			this.clickRow(button == MouseEvent.BUTTON3);
		}
	}

	// Everything but the rows. Returns false if nothing is there.
	private boolean clickButtons() {
		if(this.getBackBounds().contains(this.cursorX, this.cursorY)) {
			this.closed.run();
			return true;
		}
		for(Tab shownTab: Tab.values()) {
			if(this.matchConfig != null && shownTab != this.tab && this.getTabBounds(shownTab).contains(this.cursorX, this.cursorY)) {
				this.openTab(shownTab);
				return true;
			}
		}
		for(int i = this.firstGroup; i < Math.min(this.sections.size(), this.firstGroup + this.getNbGroups()); i++) {
			if(this.getGroupBounds(i).contains(this.cursorX, this.cursorY)) {
				this.openSection(this.sections.get(i));
				return true;
			}
		}
		if(!this.isSearching() && this.getResetGroupBounds().contains(this.cursorX, this.cursorY)) {
			this.resetGroup();
			return true;
		}
		return false;
	}

	private void clickRow(boolean isRight) {
		int row = this.getRowAt(this.cursorX, this.cursorY);
		if(row < 0) {
			this.isGroupResetAsked = false;
			return;
		}
		this.select(row);
		if(!isRight && this.canReset(this.getSelected()) && OptionsPanel.getResetBounds(this.getRowBounds(row)).contains(this.cursorX, this.cursorY)) {
			this.reset();
		} else if(isRight && this.getSelected().getKind() != Setting.Kind.KEYS) {
			this.changeBy(-1);
		} else {
			this.start(isRight);
		}
	}

	void scroll(int rotation) {
		if(this.isCapturing()) {
			if(rotation != 0) {
				this.capture(Binding.Type.WHEEL, rotation < 0 ? Binding.WHEEL_UP : Binding.WHEEL_DOWN);
			}
			return;
		}
		if(this.edit != Edit.NONE) {
			return;
		}
		Rectangle body = this.getBodyBounds();
		if(this.cursorX >= body.x && this.cursorX < body.x + OptionsPanel.GROUP_WIDTH) {
			this.openSection(this.sections.get(Math.max(0, Math.min(this.sections.indexOf(this.section) + rotation, this.sections.size() - 1))));
			return;
		}
		this.firstRow = Math.max(0, Math.min(this.firstRow + rotation, this.shown.size() - this.getNbRows()));
		this.select(this.getRowAt(this.cursorX, this.cursorY));
	}

// ======================================================================================================================================================

	// isMore: to add a key instead of replacing them
	private void start(boolean isMore) {
		Setting<?> setting = this.getSelected();
		if(setting == null || isMore && setting.getKind() != Setting.Kind.KEYS) {
			return;
		}
		this.message = "";
		this.isGroupResetAsked = false;
		switch(setting.getKind()) {
			case SWITCH:
			case CHOICE:
				this.changeBy(1);
				break;
			case COLOR:
				this.picker = new ColorPicker(setting.getText());
				this.edit = Edit.COLOR;
				break;
			case KEYS:
				this.edit = isMore ? Edit.MORE_KEY : Edit.NEW_KEY;
				this.clickDelay = OptionsPanel.CLICK_DELAY;
				break;
			default:
				this.valueField = new TextField(OptionsPanel.MAX_TEXT_LENGTH, OptionsPanel::isWritten);
				this.valueField.setText(OptionsPanel.getValueText(setting));
				this.edit = Edit.TEXT;
				break;
		}
	}

	private void stop() {
		this.edit = Edit.NONE;
		this.valueField = null;
		this.picker = null;
		this.isCtrlPressed = false;
		this.message = "";
	}

	// What the player wrote
	private void use() {
		Setting<?> setting = this.getSelected();
		String text = this.edit == Edit.COLOR ? this.picker.getText() : this.valueField.getText();
		if(setting.getKind() == Setting.Kind.NUMBER) {
			// Some keyboards have a comma beside their numbers
			text = text.replace(',', '.');
		}
		if(text.equals(setting.getText()) || this.change(setting, text)) {
			this.stop();
		}
	}

	// Only for what has a next value
	private void changeBy(int direction) {
		Setting<?> setting = this.getSelected();
		if(setting != null && setting.getKind() == Setting.Kind.SWITCH) {
			this.change(setting, setting.getText().equals("true") ? "false" : "true");
		} else if(setting != null && setting.getKind() == Setting.Kind.CHOICE) {
			List<String> choices = setting.getChoices();
			this.change(setting, choices.get((choices.indexOf(setting.getText()) + direction + choices.size()) % choices.size()));
		}
	}

	private void capture(Binding.Type type, int code) {
		boolean isCtrlDown = this.isCtrlPressed && !(type == Binding.Type.KEY && code == KeyEvent.VK_CONTROL);
		this.isCtrlPressed = false;
		Setting<?> setting = this.getSelected();
		Binding binding = Binding.find(type, code, isCtrlDown);
		if(binding == null) {
			this.show(OptionsPanel.UNKNOWN_KEY_TEXT, OptionsPanel.ERROR_COLOR);
			return;
		}
		Control other = this.playerConfig.findOther(this.playerConfig.getControl(setting), binding);
		if(other != null) {
			this.show(binding.getTitle() + " is already used: " + other.getTitle() + ". Press another one, or Esc", OptionsPanel.ERROR_COLOR);
			return;
		}
		boolean isThere = List.of(setting.getText().split(", ")).contains(binding.toString());
		String text = this.edit == Edit.NEW_KEY ? binding.toString() : isThere ? setting.getText() : setting.getText() + ", " + binding;
		if(this.change(setting, text)) {
			this.stop();
			this.clickDelay = OptionsPanel.CLICK_DELAY;
		}
	}

	// Returns false if the value is refused
	private boolean change(Setting<?> setting, String text) {
		return this.tryChange(setting.getTitle(), () -> this.getConfig().change(setting, text));
	}

	private interface Change {
		void run() throws IOException;
	}

	private boolean tryChange(String title, Change change) {
		this.message = "";
		try {
			change.run();
		} catch(IllegalArgumentException e) {
			// A problem between two settings already has their names
			this.show(e.getMessage().startsWith("\"") ? e.getMessage() : title + ": " + e.getMessage(), OptionsPanel.ERROR_COLOR);
			return false;
		} catch(IOException e) {
			LOGGER.log(Level.WARNING, "Could not save " + title, e);
			this.show("Used now, but it could not be saved: the log tells why", OptionsPanel.ERROR_COLOR);
		}
		this.changed.run();
		return true;
	}

	private boolean canReset(Setting<?> setting) {
		return !setting.isDefault() && this.getConfig().canReset(setting);
	}

	// The selected one
	private void reset() {
		Setting<?> setting = this.getSelected();
		if(setting != null && this.canReset(setting)) {
			this.tryChange(setting.getTitle(), () -> this.getConfig().reset(List.of(setting)));
		}
	}

	// The second time does it
	private void resetGroup() {
		if(!this.isGroupResetAsked) {
			this.isGroupResetAsked = true;
			this.clickDelay = OptionsPanel.CLICK_DELAY;
			return;
		}
		this.isGroupResetAsked = false;
		this.tryChange(OptionsPanel.getSectionTitle(this.section), () -> this.getConfig().reset(this.shown));
	}

// ======================================================================================================================================================

	private static String getSectionTitle(String section) {
		return section.substring(0, 1).toUpperCase(Locale.ROOT) + section.substring(1);
	}

	// Without the .0 of a whole number
	private static String clean(Setting<?> setting, String text) {
		if(setting.getKind() == Setting.Kind.NUMBER && text.endsWith(".0")) {
			return text.substring(0, text.length() - 2);
		}
		if(setting.getKind() == Setting.Kind.CHOICE) {
			return text.charAt(0) + text.substring(1).toLowerCase(Locale.ROOT).replace('_', ' ');
		}
		return setting.getKind() != Setting.Kind.SWITCH ? text : text.equals("true") ? "yes" : "no";
	}

	private static String getValueText(Setting<?> setting) {
		return OptionsPanel.clean(setting, setting.getText());
	}

	// Over a shadow: what is behind is not important now
	void render(Graphics2D screenG) {
		Graphics2D g = Layout.createGraphics(screenG, this.scale);
		Rectangle panel = this.getBounds();
		BoxRenderer.renderSolid(g, panel, BoxRenderer.SOLID_COLOR);
		this.renderHeader(g);
		this.renderGroups(g);
		this.renderRows(g);
		this.renderFooter(g);
		if(this.edit == Edit.COLOR) {
			this.picker.setPosition(panel.x + (panel.width - ColorPicker.WIDTH) / 2, panel.y + (panel.height - ColorPicker.HEIGHT) / 2);
			this.picker.render(g);
		}
		g.dispose();
	}

	private void renderButton(Graphics2D g, Rectangle bounds, String text, Font font, boolean isSelected) {
		boolean isHovered = this.edit == Edit.NONE && bounds.contains(this.cursorX, this.cursorY);
		BoxRenderer.renderSolid(g, bounds, isSelected || isHovered ? MenuState.SELECTED_OPTION_COLOR : OptionsPanel.BUTTON_COLOR);
		g.setColor(Color.WHITE);
		this.drawFitted(g, text, font, bounds, true);
	}

	// Smaller if it is too long, then without its end. In the middle, or on the left
	private void drawFitted(Graphics2D g, String text, Font font, Rectangle bounds, boolean isCentered) {
		double width = g.getFontMetrics(font).stringWidth(text);
		double maxWidth = bounds.width - 8;
		g.setFont(width > maxWidth ? font.deriveFont((float) Math.max(OptionsPanel.MIN_FONT_SIZE, font.getSize() * maxWidth / width)) : font);
		FontMetrics metrics = g.getFontMetrics();
		if(metrics.stringWidth(text) > maxWidth) {
			while(!text.isEmpty() && metrics.stringWidth(text + "...") > maxWidth) {
				text = text.substring(0, text.length() - 1);
			}
			text += "...";
		}
		int x = isCentered ? bounds.x + (bounds.width - metrics.stringWidth(text)) / 2 : bounds.x + 4;
		g.drawString(text, x, bounds.y + (bounds.height - metrics.getHeight()) / 2 + metrics.getAscent());
	}

	private void renderHeader(Graphics2D g) {
		this.renderButton(g, this.getBackBounds(), OptionsPanel.BACK_TEXT, OptionsPanel.TITLE_FONT, false);
		for(Tab shownTab: Tab.values()) {
			if(shownTab == Tab.PLAYER || this.matchConfig != null) {
				this.renderButton(g, this.getTabBounds(shownTab), shownTab.title, OptionsPanel.TITLE_FONT, shownTab == this.tab);
			}
		}
		Rectangle search = this.getSearchBounds();
		this.searchField.render(g, search.x, search.y, search.width, search.height, OptionsPanel.TEXT_FONT, this.edit == Edit.NONE);
		if(!this.isSearching()) {
			g.setColor(OptionsPanel.OFF_COLOR);
			this.drawFitted(g, OptionsPanel.SEARCH_TEXT, OptionsPanel.TEXT_FONT, new Rectangle(search.x + 4, search.y, search.width / 2, search.height), false);
		}
	}

	private void renderGroups(Graphics2D g) {
		for(int i = this.firstGroup; i < Math.min(this.sections.size(), this.firstGroup + this.getNbGroups()); i++) {
			Rectangle bounds = this.getGroupBounds(i);
			boolean isOpen = !this.isSearching() && this.sections.get(i).equals(this.section);
			if(isOpen || this.edit == Edit.NONE && bounds.contains(this.cursorX, this.cursorY)) {
				BoxRenderer.fill(g, bounds.x, bounds.y, bounds.width, bounds.height, isOpen ? MenuState.SELECTED_OPTION_COLOR : OptionsPanel.SELECTED_ROW_COLOR);
			}
			g.setColor(Color.WHITE);
			this.drawFitted(g, OptionsPanel.getSectionTitle(this.sections.get(i)), OptionsPanel.TEXT_FONT, bounds, false);
		}
		Rectangle first = this.getGroupBounds(this.firstGroup);
		OptionsPanel.renderScrollBar(g, first.x + first.width, first.y, this.getNbGroups() * OptionsPanel.GROUP_HEIGHT - 2, this.firstGroup, this.getNbGroups(), this.sections.size());
		if(!this.isSearching()) {
			this.renderButton(g, this.getResetGroupBounds(), this.isGroupResetAsked ? OptionsPanel.RESET_CONFIRM_TEXT : OptionsPanel.RESET_GROUP_TEXT, OptionsPanel.SMALL_FONT, this.isGroupResetAsked);
		}
	}

	private void renderRows(Graphics2D g) {
		if(this.shown.isEmpty()) {
			g.setColor(OptionsPanel.HELP_COLOR);
			this.drawFitted(g, OptionsPanel.EMPTY_TEXT, OptionsPanel.TEXT_FONT, this.getRowBounds(this.firstRow), false);
			return;
		}
		int nbRows = this.getNbRows();
		for(int i = this.firstRow; i < Math.min(this.shown.size(), this.firstRow + nbRows); i++) {
			this.renderRow(g, this.shown.get(i), this.getRowBounds(i), i == this.selected);
		}
		Rectangle body = this.getBodyBounds();
		OptionsPanel.renderScrollBar(g, body.x + body.width - OptionsPanel.SCROLL_BAR_WIDTH, body.y, nbRows * OptionsPanel.ROW_HEIGHT - 2, this.firstRow, nbRows, this.shown.size());
	}

	// Only if some lines are hidden. first: line at the top, nbShown and nbLines: on the screen and in all
	private static void renderScrollBar(Graphics2D g, double x, double y, double height, int first, int nbShown, int nbLines) {
		if(nbLines > nbShown) {
			BoxRenderer.fill(g, x, y + height * first / nbLines, OptionsPanel.SCROLL_BAR_WIDTH, height * nbShown / nbLines, OptionsPanel.OFF_COLOR);
		}
	}

	private void renderRow(Graphics2D g, Setting<?> setting, Rectangle row, boolean isSelected) {
		BoxRenderer.fill(g, row.x, row.y, row.width, row.height, isSelected ? OptionsPanel.SELECTED_ROW_COLOR : OptionsPanel.ROW_COLOR);
		Rectangle value = OptionsPanel.getValueBounds(row);
		g.setColor(Color.WHITE);
		String title = this.isSearching() ? OptionsPanel.getSectionTitle(setting.getSection()) + ": " + setting.getTitle() : setting.getTitle();
		this.drawFitted(g, title, OptionsPanel.TEXT_FONT, new Rectangle(row.x + 4, row.y, value.x - row.x - 4, row.height), false);
		if(isSelected && this.edit == Edit.TEXT) {
			this.valueField.render(g, value.x, value.y + 1, value.width, value.height - 2, OptionsPanel.VALUE_FONT, true);
		} else {
			this.renderValue(g, setting, value, isSelected && this.isCapturing());
		}
		if(this.canReset(setting)) {
			this.renderButton(g, OptionsPanel.getResetBounds(row), OptionsPanel.RESET_TEXT, OptionsPanel.SMALL_FONT, false);
		}
	}

	private void renderValue(Graphics2D g, Setting<?> setting, Rectangle value, boolean isCaptured) {
		Color color = this.canReset(setting) ? OptionsPanel.CHANGED_COLOR : Color.WHITE;
		if(setting.getKind() == Setting.Kind.SWITCH) {
			boolean isOn = setting.getText().equals("true");
			double size = value.height - 9;
			double left = value.x + (value.width - OptionsPanel.SWITCH_WIDTH) / 2.0;
			g.setColor(isOn ? OptionsPanel.ON_COLOR : OptionsPanel.OFF_COLOR);
			g.fillRoundRect((int) left, value.y + 4, OptionsPanel.SWITCH_WIDTH, (int) size + 1, (int) size, (int) size);
			g.setColor(Color.WHITE);
			g.fillOval((int) (isOn ? left + OptionsPanel.SWITCH_WIDTH - size + 1 : left + 2), value.y + 6, (int) size - 3, (int) size - 3);
			return;
		}
		if(setting.getKind() == Setting.Kind.COLOR) {
			BoxRenderer.renderSolid(g, new Rectangle(value.x + 40, value.y + 4, 30, value.height - 8), Color.decode(setting.getText()));
		}
		String text = OptionsPanel.getValueText(setting);
		if(isCaptured) {
			text = this.isCtrlPressed ? "Ctrl + ..." : OptionsPanel.PRESS_TEXT;
		} else if(setting.getKind() == Setting.Kind.KEYS) {
			text = this.controls.getTitle(this.playerConfig.getControl(setting));
		} else if(setting.getKind() == Setting.Kind.CHOICE) {
			text = "<  " + text + "  >";
		}
		g.setColor(isCaptured ? OptionsPanel.ON_COLOR : color);
		this.drawFitted(g, text, OptionsPanel.VALUE_FONT, value, true);
	}

// ======================================================================================================================================================

	// What the selected setting does, then what the player can do
	private void renderFooter(Graphics2D g) {
		Rectangle panel = this.getBounds();
		int x = panel.x + OptionsPanel.MARGIN;
		int y = panel.y + panel.height - OptionsPanel.FOOTER_HEIGHT + OptionsPanel.FOOTER_LINE_HEIGHT;
		int width = panel.width - OptionsPanel.MARGIN * 2;
		Setting<?> setting = this.getSelected();
		if(setting != null) {
			g.setColor(Color.WHITE);
			List<String> lines = OptionsPanel.wrap(this.getDescription(setting), g.getFontMetrics(OptionsPanel.SMALL_FONT), width);
			for(int i = 0; i < Math.min(2, lines.size()); i++) {
				// The last line gets the rest
				String line = i == 1 ? String.join(" ", lines.subList(1, lines.size())) : lines.get(i);
				this.drawFitted(g, line, OptionsPanel.SMALL_FONT, new Rectangle(x - 4, y - 12 + i * OptionsPanel.FOOTER_LINE_HEIGHT, width + 8, OptionsPanel.FOOTER_LINE_HEIGHT), false);
			}
		}
		g.setColor(this.message.isEmpty() ? OptionsPanel.HELP_COLOR : this.messageColor);
		this.drawFitted(g, this.message.isEmpty() ? this.getHelpText() : this.message, OptionsPanel.SMALL_FONT, new Rectangle(x - 4, y - 12 + 2 * OptionsPanel.FOOTER_LINE_HEIGHT, width + 8, OptionsPanel.FOOTER_LINE_HEIGHT), false);
	}

	private String getDescription(Setting<?> setting) {
		String result = setting.getKind() == Setting.Kind.KEYS ? OptionsPanel.KEYS_HELP_TEXT + "." : setting.getDescription() + (setting.getDescription().endsWith(".") ? "" : ".");
		if(this.canReset(setting)) {
			String text = setting.getKind() == Setting.Kind.KEYS ? setting.getDefaultText() : OptionsPanel.clean(setting, setting.getDefaultText());
			result += " Default: " + (text.isEmpty() ? "nothing" : text) + ".";
		}
		String applyText = this.getConfig().getApplyText(setting);
		return applyText.isEmpty() ? result : result + " " + applyText;
	}

	private String getHelpText() {
		switch(this.edit) {
			case TEXT:
			case COLOR:
				return OptionsPanel.EDIT_HELP_TEXT;
			case NEW_KEY:
				return OptionsPanel.NEW_KEY_TEXT;
			case MORE_KEY:
				return OptionsPanel.MORE_KEY_TEXT;
			default:
				return OptionsPanel.HELP_TEXT + (this.matchConfig == null ? "" : OptionsPanel.TABS_HELP_TEXT);
		}
	}

	private static List<String> wrap(String text, FontMetrics metrics, int width) {
		List<String> result = new ArrayList<String>();
		String line = "";
		for(String word: text.split(" ")) {
			if(!line.isEmpty() && metrics.stringWidth(line + " " + word) > width) {
				result.add(line);
				line = word;
			} else {
				line += (line.isEmpty() ? "" : " ") + word;
			}
		}
		result.add(line);
		return result;
	}
}
