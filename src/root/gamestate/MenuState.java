package root.gamestate;

import java.awt.Font;
import java.awt.Color;
import java.awt.Graphics2D;

import java.awt.event.KeyEvent;

import javax.sound.sampled.Clip;

import tools.Function;
import tools.AssetsLoader;

import root.Main;

// A title and a list of options: base of the menu screens
public abstract class MenuState extends GameState {
	private Font menuFont = null;
	private final String title;
	private final String[] menuOptions;
	private int selectedIndex = 0;

	public static final Color OPTION_COLOR = Color.WHITE;
	public static final Color SELECTED_OPTION_COLOR = Function.getColorFromHex("#0206BA");

	private static final String COIN_SOUND_FILE_PATH = "pickup-coin-2.wav";
	private static final String MENU_FONT_FILE_PATH = "Android 101.ttf";
	// Loaded once and never closed: in Java 11, closing a sound that has just played can block for 2 seconds
	private static Clip coinSound = null;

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

	// Called when an option is chosen with Enter
	protected abstract void optionSelected(String option);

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

		int fontHeight = g.getFontMetrics().getHeight();
		// Centered block: the title, an empty line, then the options
		int yOffset = (renderHeight - fontHeight * (menuOptions.length + 2)) / 2 + g.getFontMetrics().getAscent();

		g.setColor(MenuState.OPTION_COLOR);
		g.drawString(this.title, (renderWidth - g.getFontMetrics().stringWidth(this.title)) / 2, yOffset);
		yOffset += fontHeight * 2;

		for(int i = 0; i < menuOptions.length; i++) {
			if(i == this.selectedIndex) {
				g.setColor(MenuState.SELECTED_OPTION_COLOR);
			} else {
				g.setColor(MenuState.OPTION_COLOR);
			}

			int x = (renderWidth - g.getFontMetrics().stringWidth(menuOptions[i])) / 2;
			g.drawString(menuOptions[i], x, yOffset);
			yOffset += fontHeight;
		}
	}

// ======================================================================================================================================================
	
	@Override
	public void closeState() {
	}

	@Override
	public void keyPressed(int keyCode) {
		if(keyCode == KeyEvent.VK_DOWN) {
			this.coinSound();
			this.selectedIndex++;
			if(this.selectedIndex >= this.menuOptions.length) {
				this.selectedIndex -= this.menuOptions.length;
			}
		}else if(keyCode == KeyEvent.VK_UP) {
			this.coinSound();
			this.selectedIndex--;
			if(this.selectedIndex < 0) {
				this.selectedIndex += this.menuOptions.length;
			}
		}
		if(keyCode == KeyEvent.VK_ENTER) {
			this.coinSound();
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
	}

	@Override
	public void mouseReleased(int x, int y, int button) {
	}

	@Override
	public void mouseDragged(int x, int y) {
	}

	@Override
	public void mouseMoved(int x, int y) {
		super.updateMousePosition(x, y);
	}

	@Override
	public void mouseWheelMoved(int rotation) {
	}

// ======================================================================================================================================================

	private void coinSound() {
		if(MenuState.coinSound == null) {
			return;
		}
		MenuState.coinSound.stop();
		MenuState.coinSound.setFramePosition(0);
		MenuState.coinSound.start();
	}
}
