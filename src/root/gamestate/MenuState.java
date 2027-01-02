package root.gamestate;

import java.awt.Font;
import java.awt.Color;
import java.awt.Rectangle;
import java.awt.Graphics2D;
import java.awt.FontMetrics;

import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;

import java.util.Map;
import java.util.HashMap;

import javax.sound.sampled.Clip;

import tools.Function;
import tools.AssetsLoader;

import render.BoxRenderer;

import root.Main;

// A title and a list of options: base of the menu screens
public abstract class MenuState extends GameState {
	private Font menuFont = null;
	private final String title;
	private final String[] menuOptions;
	private int selectedIndex = 0;

	public static final Color OPTION_COLOR = Color.WHITE;
	public static final Color SELECTED_OPTION_COLOR = Function.getColorFromHex("#0206BA");
	protected static final Color HELP_COLOR = Color.LIGHT_GRAY;
	protected static final Color ERROR_COLOR = Function.getColorFromHex("#FA5252");
	protected static final Color BOX_COLOR = BoxRenderer.SOLID_COLOR;

	// The font of the menus has no small letters: these are for names and longer texts
	protected static final Font BIG_TEXT_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 30);
	protected static final Font TEXT_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 20);
	protected static final Font HELP_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 13);

	// Around the text of an option, for the mouse
	private static final int OPTION_MARGIN = 20;
	// On the side of the mouse. The other one, 5, is to go forward.
	public static final int BACK_BUTTON = 4;
	// Above and under everything, in a small window
	private static final int SCREEN_MARGIN = 5;
	private static final String BACK_TEXT = "< Back";
	private static final Rectangle BACK_BOUNDS = new Rectangle(10, 10, 90, 32);

	private static final String COIN_SOUND_FILE_PATH = "pickup-coin-2.wav";
	private static final String MENU_FONT_FILE_PATH = "Android 101.ttf";
	// Loaded once and never closed: in Java 11, closing a sound that has just played can block for 2 seconds
	private static Clip coinSound = null;

	// Where the options are in the last frame
	private final Map<String, Rectangle> optionBounds = new HashMap<String, Rectangle>();
	private boolean isBackShown = false;

	public MenuState(String title, String... menuOptions) {
		this.title = title;
		this.menuOptions = menuOptions;
	}

	protected final Font getMenuFont() {
		return this.menuFont;
	}

	protected final String getTitle() {
		return this.title;
	}

	protected final boolean isSelected(String option) {
		return this.menuOptions[this.selectedIndex].equals(option);
	}

	protected final Color getOptionColor(String option) {
		return this.isSelected(option) ? MenuState.SELECTED_OPTION_COLOR : MenuState.OPTION_COLOR;
	}

	// For an option that is not drawn with drawOption
	protected final void setOptionBounds(String option, Rectangle bounds) {
		this.optionBounds.put(option, bounds);
	}

	protected static void drawCentered(Graphics2D g, String text, int centerX, int y) {
		g.drawString(text, centerX - g.getFontMetrics().stringWidth(text) / 2, y);
	}

	// Called when an option is chosen with Enter
	protected abstract void optionSelected(String option);

	// Called when an option is chosen with a left click
	protected void optionClicked(String option) {
		this.optionSelected(option);
	}

	// Called when Esc is pressed
	protected abstract void escapePressed();

// ======================================================================================================================================================

	@Override
	public void init(GameStateHandler stateHandler) {
		__setGameStateHandler(stateHandler);
		try {
			this.menuFont = AssetsLoader.loadFont(MenuState.MENU_FONT_FILE_PATH, Font.BOLD, 40);
		} catch(Exception e) {
			Main.throwException(e);
		}
		this.selectedIndex = 0;
		// What is under the cursor is only chosen once it is drawn
		this.optionBounds.clear();

		if(MenuState.coinSound == null) {
			try {
				MenuState.coinSound = AssetsLoader.loadClip(MenuState.COIN_SOUND_FILE_PATH, 80);
			} catch(Exception e) {
				Main.throwException(e);
			}
		}
	}

	@Override
	public void tick(double elapsedSecond, long loopID) {
	}

	@Override
	public void render(Graphics2D g, int renderWidth, int renderHeight) {
		super.renderMouseHover(g);

		g.setFont(this.menuFont);

		int yOffset = this.getTitleY(g, renderHeight);

		g.setColor(MenuState.OPTION_COLOR);
		MenuState.drawCentered(g, this.title, renderWidth / 2, yOffset);
		this.renderOptions(g, renderWidth / 2, this.getLineHeight(g, renderHeight), yOffset + this.getLineHeight(g, renderHeight) * 2);
	}

	// Smaller than the font if there are many options for the window
	private int getLineHeight(Graphics2D g, int renderHeight) {
		return Math.min(g.getFontMetrics(this.menuFont).getHeight(), (renderHeight - MenuState.SCREEN_MARGIN * 2) / (this.menuOptions.length + 2));
	}

	// Centered block: the title, an empty line, then the options
	protected final int getTitleY(Graphics2D g, int renderHeight) {
		FontMetrics metrics = g.getFontMetrics(this.menuFont);
		return (renderHeight - this.getLineHeight(g, renderHeight) * (this.menuOptions.length + 2)) / 2 + metrics.getAscent();
	}

	// y: of the first option
	protected final void renderOptions(Graphics2D g, int centerX, int y) {
		g.setFont(this.menuFont);
		this.renderOptions(g, centerX, g.getFontMetrics().getHeight(), y);
	}

	private void renderOptions(Graphics2D g, int centerX, int lineHeight, int y) {
		g.setFont(this.menuFont);
		for(String option: this.menuOptions) {
			this.drawOption(g, option, centerX, y);
			y += lineHeight;
		}
	}

	// With the font of the graphics
	protected final void drawOption(Graphics2D g, String option, int centerX, int y) {
		FontMetrics metrics = g.getFontMetrics();
		int width = metrics.stringWidth(option) + MenuState.OPTION_MARGIN * 2;
		this.setOptionBounds(option, new Rectangle(centerX - width / 2, y - metrics.getAscent(), width, metrics.getHeight()));
		g.setColor(this.getOptionColor(option));
		MenuState.drawCentered(g, option, centerX, y);
	}

	// In the top left corner, for the mouse: same as Esc. For the screens without an option to leave them.
	protected final void renderBack(Graphics2D g) {
		this.isBackShown = true;
		Rectangle bounds = MenuState.BACK_BOUNDS;
		BoxRenderer.renderSolid(g, bounds, bounds.contains(this.getMousePosition()) ? MenuState.SELECTED_OPTION_COLOR : MenuState.BOX_COLOR);
		g.setFont(MenuState.TEXT_FONT);
		g.setColor(MenuState.OPTION_COLOR);
		MenuState.drawCentered(g, MenuState.BACK_TEXT, (int) bounds.getCenterX(), bounds.y + 23);
	}

// ======================================================================================================================================================
	
	@Override
	public void closeState() {
	}

	@Override
	public void keyPressed(int keyCode) {
		if(keyCode == KeyEvent.VK_DOWN) {
			this.playSound();
			this.selectedIndex++;
			if(this.selectedIndex >= this.menuOptions.length) {
				this.selectedIndex -= this.menuOptions.length;
			}
		}else if(keyCode == KeyEvent.VK_UP) {
			this.playSound();
			this.selectedIndex--;
			if(this.selectedIndex < 0) {
				this.selectedIndex += this.menuOptions.length;
			}
		}
		if(keyCode == KeyEvent.VK_ENTER) {
			this.playSound();
			this.optionSelected(this.menuOptions[this.selectedIndex]);
		} else if(keyCode == KeyEvent.VK_ESCAPE) {
			this.escapePressed();
		}
	}

	@Override
	public void mouseClicked(int x, int y, int button) {
	}

	@Override
	public void mousePressed(int x, int y, int button) {
		boolean isBackClicked = button == MouseEvent.BUTTON1 && MenuState.BACK_BOUNDS.contains(x, y);
		if(this.isBackShown && (isBackClicked || button == MenuState.BACK_BUTTON)) {
			this.playSound();
			this.escapePressed();
			return;
		}
		if(button != MouseEvent.BUTTON1) {
			return;
		}
		int index = this.getOptionAt(x, y);
		if(index >= 0) {
			this.selectedIndex = index;
			this.playSound();
			this.optionClicked(this.menuOptions[index]);
		}
	}

	// Selects what is under the cursor. Returns false if there is no option there.
	protected final boolean selectOptionAt(int x, int y) {
		int index = this.getOptionAt(x, y);
		if(index >= 0 && index != this.selectedIndex) {
			this.playSound();
			this.selectedIndex = index;
		}
		return index >= 0;
	}

	// -1 for none
	private int getOptionAt(int x, int y) {
		for(int i = 0; i < this.menuOptions.length; i++) {
			Rectangle bounds = this.optionBounds.get(this.menuOptions[i]);
			if(bounds != null && bounds.contains(x, y)) {
				return i;
			}
		}
		return -1;
	}

	@Override
	public void mouseReleased(int x, int y, int button) {
	}

	@Override
	public void mouseDragged(int x, int y) {
		this.mouseMoved(x, y);
	}

	@Override
	public void mouseMoved(int x, int y) {
		super.updateMousePosition(x, y);
		this.selectOptionAt(x, y);
	}

	@Override
	public void mouseWheelMoved(int rotation) {
	}

// ======================================================================================================================================================

	protected final void playSound() {
		if(MenuState.coinSound == null) {
			return;
		}
		MenuState.coinSound.stop();
		MenuState.coinSound.setFramePosition(0);
		MenuState.coinSound.start();
	}
}
