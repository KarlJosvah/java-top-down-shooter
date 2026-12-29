package ui;

import java.awt.Font;
import java.awt.Color;
import java.awt.Stroke;
import java.awt.Graphics2D;
import java.awt.BasicStroke;

import java.awt.event.KeyEvent;

import tools.Function;

import config.PlayerConfig;

import render.PlayerRenderer;

import root.gamestate.MenuState;
import root.gamestate.GameStateHandler;

// Only shown while no name is saved
public class NameState extends MenuState {
	private static final String CONTINUE = "Continue";
	private static final String HELP_TEXT = "Type your name, choose a color with Left and Right, then press Enter";
	private static final String NO_NAME_TEXT = "Type a name first";

	// One for each player of a full match
	private static final String[] COLORS = {
		PlayerConfig.DEFAULT_COLOR
		,"#EF5DA8"
		,"#3DDC84"
		,"#FFD43B"
		,"#FF922B"
		,"#FA5252"
		,"#9775FA"
		,"#12B5A5"
		,"#C0EB75"
		,"#F1F3F5"
	};

	// The font of the menus has no small letters
	private static final Font NAME_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 26);
	private static final Font HELP_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
	private static final Color BOX_COLOR = new Color(40, 40, 40);
	private static final Color HELP_COLOR = Color.LIGHT_GRAY;
	private static final Color ERROR_COLOR = Function.getColorFromHex("#FA5252");
	private static final Stroke SELECTED_STROKE = new BasicStroke(3);

	private static final int BOX_WIDTH = 360;
	private static final int BOX_HEIGHT = 44;
	private static final int SWATCH_SIZE = 28;
	private static final int SWATCH_SPACE = 38;
	private static final int PREVIEW_RADIUS = 22;
	private static final double BLINK_SECONDS = 0.5;

	private String name = "";
	private int colorIndex = 0;
	private boolean isNameMissing = false;
	private double blinkTime = 0;

	// Place of the first color in the last frame, to click on them
	private int swatchX = 0;
	private int swatchY = 0;

	public NameState() {
		super("Your name", NameState.CONTINUE);
	}

// ======================================================================================================================================================

	@Override
	public void tick(double elapsedSecond, long loopID) {
		this.blinkTime = (this.blinkTime + elapsedSecond) % (NameState.BLINK_SECONDS * 2);
	}

	@Override
	public void render(Graphics2D g, int renderWidth, int renderHeight) {
		super.renderMouseHover(g);
		int centerX = renderWidth / 2;
		int centerY = renderHeight / 2;

		g.setFont(this.getMenuFont());
		g.setColor(MenuState.OPTION_COLOR);
		NameState.drawCentered(g, this.getTitle(), centerX, centerY - 110);
		g.setColor(MenuState.SELECTED_OPTION_COLOR);
		NameState.drawCentered(g, NameState.CONTINUE, centerX, centerY + 130);

		this.renderName(g, centerX, centerY - 90);
		this.renderColors(g, centerX, centerY - 22);
		PlayerRenderer.render(g, centerX, centerY + 50, NameState.PREVIEW_RADIUS, 0, this.getColor(this.colorIndex));

		g.setFont(NameState.HELP_FONT);
		g.setColor(this.isNameMissing ? NameState.ERROR_COLOR : NameState.HELP_COLOR);
		NameState.drawCentered(g, this.isNameMissing ? NameState.NO_NAME_TEXT : NameState.HELP_TEXT, centerX, centerY + 158);
	}

	private void renderName(Graphics2D g, int centerX, int y) {
		g.setColor(NameState.BOX_COLOR);
		g.fillRect(centerX - NameState.BOX_WIDTH / 2, y, NameState.BOX_WIDTH, NameState.BOX_HEIGHT);
		g.setFont(NameState.NAME_FONT);
		g.setColor(MenuState.OPTION_COLOR);
		int textWidth = g.getFontMetrics().stringWidth(this.name);
		int x = centerX - textWidth / 2;
		g.drawString(this.name, x, y + 31);
		if(this.blinkTime < NameState.BLINK_SECONDS) {
			g.fillRect(x + textWidth + 1, y + 9, 2, NameState.BOX_HEIGHT - 18);
		}
	}

	private void renderColors(Graphics2D g, int centerX, int y) {
		int totalWidth = (NameState.COLORS.length - 1) * NameState.SWATCH_SPACE + NameState.SWATCH_SIZE;
		this.swatchX = centerX - totalWidth / 2;
		this.swatchY = y;
		for(int i = 0; i < NameState.COLORS.length; i++) {
			int x = this.swatchX + i * NameState.SWATCH_SPACE;
			g.setColor(this.getColor(i));
			g.fillRect(x, y, NameState.SWATCH_SIZE, NameState.SWATCH_SIZE);
			if(i == this.colorIndex) {
				Stroke oldStroke = g.getStroke();
				g.setColor(MenuState.OPTION_COLOR);
				g.setStroke(NameState.SELECTED_STROKE);
				g.drawRect(x - 4, y - 4, NameState.SWATCH_SIZE + 8, NameState.SWATCH_SIZE + 8);
				g.setStroke(oldStroke);
			}
		}
	}

	private static void drawCentered(Graphics2D g, String text, int centerX, int y) {
		g.drawString(text, centerX - g.getFontMetrics().stringWidth(text) / 2, y);
	}

	private Color getColor(int index) {
		return Function.getColorFromHex(NameState.COLORS[index]);
	}

// ======================================================================================================================================================

	@Override
	public void keyTyped(char keyChar) {
		if(PlayerConfig.isNameCharacter(keyChar) && this.name.length() < PlayerConfig.MAX_NAME_LENGTH) {
			this.name += keyChar;
			this.nameChanged();
		}
	}

	@Override
	public void keyPressed(int keyCode) {
		switch(keyCode) {
			case KeyEvent.VK_BACK_SPACE:
				if(!this.name.isEmpty()) {
					this.name = this.name.substring(0, this.name.length() - 1);
				}
				this.nameChanged();
				break;
			case KeyEvent.VK_LEFT:
				this.colorIndex = (this.colorIndex + NameState.COLORS.length - 1) % NameState.COLORS.length;
				break;
			case KeyEvent.VK_RIGHT:
				this.colorIndex = (this.colorIndex + 1) % NameState.COLORS.length;
				break;
			case KeyEvent.VK_ENTER:
			case KeyEvent.VK_ESCAPE:
				super.keyPressed(keyCode);
				break;
			default:
				break;
		}
	}

	private void nameChanged() {
		this.isNameMissing = false;
		this.blinkTime = 0;
	}

	@Override
	public void mousePressed(int x, int y, int button) {
		for(int i = 0; i < NameState.COLORS.length; i++) {
			int left = this.swatchX + i * NameState.SWATCH_SPACE;
			if(x >= left && x < left + NameState.SWATCH_SIZE && y >= this.swatchY && y < this.swatchY + NameState.SWATCH_SIZE) {
				this.colorIndex = i;
			}
		}
	}

	@Override
	protected void optionSelected(String option) {
		String finalName = this.name.trim();
		if(finalName.isEmpty()) {
			this.isNameMissing = true;
			return;
		}
		PlayerConfig config = this.stateHandler.getPlayerConfig();
		config.save(config.name, finalName);
		config.save(config.color, NameState.COLORS[this.colorIndex]);
		this.changeState(new LobbyState());
	}

	@Override
	protected void escapePressed() {
		this.stateHandler.exit();
	}
}
