package ui;

import java.awt.Font;
import java.awt.Color;
import java.awt.Toolkit;
import java.awt.Rectangle;
import java.awt.Graphics2D;
import java.awt.FontMetrics;

import java.awt.datatransfer.DataFlavor;

import java.awt.event.KeyEvent;

import java.util.List;
import java.util.ArrayList;
import java.util.function.Supplier;

import config.PlayerConfig;

import render.BoxRenderer;

// A line of text over any screen, to write commands. There is no command yet: see getAnswer.
public class CommandLine {
	static final int MAX_LENGTH = 100;
	// At the start of each line, whatever the key that opens it
	private static final String PREFIX = "/";
	private static final String UNKNOWN_TEXT = "Unknown command: ";
	private static final String HELP_TEXT = "Enter: send, Esc: close";

	private static final int MAX_WIDTH = 620;
	private static final int HEIGHT = 30;
	private static final int GAP = 6;
	private static final int TEXT_MARGIN = 10;
	private static final int TEXT_Y = 20;
	private static final int CURSOR_TOP = 7;
	private static final double BLINK_SECONDS = 0.5;
	private static final Font TEXT_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 15);
	private static final Font HELP_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);

	private final Supplier<PlayerConfig> config;
	private final Supplier<String> clipboard;
	private boolean isOpen = false;
	private String text = "";
	// Number of characters before it
	private int cursor = 0;
	private double blinkTime = 0;
	// From the oldest to the newest
	private final List<String> history = new ArrayList<String>();
	// Of the line that is shown: the size of the history for the one that the player is writing
	private int historyIndex = 0;
	// What was written before looking at the history
	private String draft = "";
	private String answer = "";
	private double answerLeft = 0;

	// config: read each time that it is needed, because the player can change it
	public CommandLine(Supplier<PlayerConfig> config) {
		this(config, CommandLine::readClipboard);
	}

	CommandLine(Supplier<PlayerConfig> config, Supplier<String> clipboard) {
		this.config = config;
		this.clipboard = clipboard;
	}

// ======================================================================================================================================================

	// Empty if there is no text in it
	private static String readClipboard() {
		try {
			return (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
		} catch(Exception e) {
			// Something else than a text, or another program is using it
			return "";
		}
	}

	public boolean isOpen() {
		return this.isOpen;
	}

	// character: what the keyboard has just written
	public boolean isOpenedBy(char character) {
		return this.config.get().commandKey.get().charAt(0) == character;
	}

	public void open() {
		this.isOpen = true;
		this.historyIndex = this.history.size();
		this.setText(CommandLine.PREFIX);
	}

	public void tick(double elapsedSecond) {
		this.blinkTime = (this.blinkTime + elapsedSecond) % (CommandLine.BLINK_SECONDS * 2);
		this.answerLeft = Math.max(0, this.answerLeft - elapsedSecond);
	}

	public void type(char character) {
		this.insert(String.valueOf(character));
	}

	public void press(int keyCode, boolean isCtrlDown) {
		switch(keyCode) {
			case KeyEvent.VK_ENTER:
				this.send();
				break;
			case KeyEvent.VK_ESCAPE:
				this.isOpen = false;
				break;
			case KeyEvent.VK_BACK_SPACE:
				if(this.cursor > 0) {
					this.moveCursor(this.cursor - 1);
					this.erase();
				}
				break;
			case KeyEvent.VK_DELETE:
				this.erase();
				break;
			case KeyEvent.VK_LEFT:
				this.moveCursor(this.cursor - 1);
				break;
			case KeyEvent.VK_RIGHT:
				this.moveCursor(this.cursor + 1);
				break;
			case KeyEvent.VK_HOME:
				this.moveCursor(0);
				break;
			case KeyEvent.VK_END:
				this.moveCursor(this.text.length());
				break;
			case KeyEvent.VK_UP:
				this.showHistory(this.historyIndex - 1);
				break;
			case KeyEvent.VK_DOWN:
				this.showHistory(this.historyIndex + 1);
				break;
			case KeyEvent.VK_V:
				if(isCtrlDown) {
					// Only its first line
					this.insert(this.clipboard.get().trim().split("\\R", 2)[0]);
				}
				break;
			default:
				break;
		}
	}

// ======================================================================================================================================================

	private void setText(String newText) {
		this.text = newText;
		this.moveCursor(newText.length());
	}

	private void moveCursor(int newCursor) {
		// Always visible just after a key
		this.blinkTime = 0;
		this.cursor = Math.max(0, Math.min(this.text.length(), newCursor));
	}

	// Where the cursor is. What is too long is cut.
	private void insert(String added) {
		// Enter, Backspace and others also write a character
		String written = added.codePoints().filter(character -> !Character.isISOControl(character)).collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString();
		written = written.substring(0, Math.min(written.length(), CommandLine.MAX_LENGTH - this.text.length()));
		String newText = this.text.substring(0, this.cursor) + written + this.text.substring(this.cursor);
		if(!newText.startsWith(CommandLine.PREFIX)) {
			// Nothing can be before it
			return;
		}
		this.text = newText;
		this.moveCursor(this.cursor + written.length());
	}

	// The character after the cursor
	private void erase() {
		if(this.cursor < this.text.length()) {
			this.text = this.text.substring(0, this.cursor) + this.text.substring(this.cursor + 1);
			this.moveCursor(this.cursor);
			// Without its first character, it is not a command anymore
			this.isOpen = this.text.startsWith(CommandLine.PREFIX);
		}
	}

	private void showHistory(int index) {
		if(index < 0 || index > this.history.size()) {
			return;
		}
		if(this.historyIndex == this.history.size()) {
			this.draft = this.text;
		}
		this.historyIndex = index;
		this.setText(index == this.history.size() ? this.draft : this.history.get(index));
	}

	private void send() {
		this.isOpen = false;
		String line = this.text.trim();
		if(line.equals(CommandLine.PREFIX)) {
			// Nothing was written
			return;
		}
		// The same one many times is kept once
		if(this.history.isEmpty() || !this.history.get(this.history.size() - 1).equals(line)) {
			this.history.add(line);
		}
		int nbTooMany = this.history.size() - this.config.get().commandHistory.get();
		if(nbTooMany > 0) {
			this.history.subList(0, nbTooMany).clear();
		}
		this.answer = CommandLine.getAnswer(line);
		this.answerLeft = this.config.get().commandAnswerDuration.get();
	}

	// The commands will be here
	private static String getAnswer(String line) {
		return CommandLine.UNKNOWN_TEXT + line;
	}

	String getText() {
		return this.text;
	}

	// Empty when there is nothing to show
	String getAnswer() {
		return this.answerLeft > 0 ? this.answer : "";
	}

// ======================================================================================================================================================

	// bottom: height in pixels to leave free under it
	public void render(Graphics2D screenG, int renderWidth, int renderHeight, int bottom) {
		if(!this.isOpen && this.getAnswer().isEmpty()) {
			return;
		}
		double scale = Layout.getPanelScale(renderWidth, renderHeight);
		int margin = Layout.getPixelMargin(renderWidth, renderHeight);
		Graphics2D g = Layout.createGraphics(screenG, scale);
		g.translate(margin / scale, (renderHeight - Math.max(margin, bottom)) / scale - CommandLine.HEIGHT);
		int width = (int) Math.min(CommandLine.MAX_WIDTH, (renderWidth - margin * 2) / scale);
		g.setFont(CommandLine.TEXT_FONT);
		if(!this.getAnswer().isEmpty()) {
			this.renderAnswer(g, width);
		}
		if(this.isOpen) {
			this.renderField(g, width);
		}
		g.dispose();
	}

	// Above the field, or at its place when it is closed: higher, it could hide the player in a small window
	private void renderAnswer(Graphics2D g, int width) {
		FontMetrics metrics = g.getFontMetrics();
		int maxWidth = width - CommandLine.TEXT_MARGIN * 2;
		String shown = this.getAnswer();
		if(metrics.stringWidth(shown) > maxWidth) {
			while(metrics.stringWidth(shown + "...") > maxWidth) {
				shown = shown.substring(0, shown.length() - 1);
			}
			shown += "...";
		}
		int top = this.isOpen ? -CommandLine.HEIGHT - CommandLine.GAP : 0;
		BoxRenderer.renderSolid(g, new Rectangle(0, top, metrics.stringWidth(shown) + CommandLine.TEXT_MARGIN * 2, CommandLine.HEIGHT), BoxRenderer.SOLID_COLOR);
		g.setColor(Color.LIGHT_GRAY);
		g.drawString(shown, CommandLine.TEXT_MARGIN, top + CommandLine.TEXT_Y);
	}

	private void renderField(Graphics2D g, int width) {
		BoxRenderer.renderSolid(g, new Rectangle(0, 0, width, CommandLine.HEIGHT), BoxRenderer.SOLID_COLOR);
		FontMetrics metrics = g.getFontMetrics();
		int textWidth = metrics.stringWidth(this.text);
		int cursorX = metrics.stringWidth(this.text.substring(0, this.cursor));
		int maxWidth = width - CommandLine.TEXT_MARGIN * 2;
		int helpWidth = g.getFontMetrics(CommandLine.HELP_FONT).stringWidth(CommandLine.HELP_TEXT);
		if(textWidth + helpWidth + CommandLine.TEXT_MARGIN * 2 < maxWidth) {
			g.setFont(CommandLine.HELP_FONT);
			g.setColor(Color.GRAY);
			g.drawString(CommandLine.HELP_TEXT, width - CommandLine.TEXT_MARGIN - helpWidth, CommandLine.TEXT_Y - 1);
			g.setFont(CommandLine.TEXT_FONT);
		}
		// The cursor is always in the field, and the end of a long text is on its right side
		int hidden = Math.max(0, Math.min(cursorX, textWidth - maxWidth));
		g.clipRect(CommandLine.TEXT_MARGIN, 0, maxWidth + 1, CommandLine.HEIGHT);
		g.setColor(Color.WHITE);
		g.drawString(this.text, CommandLine.TEXT_MARGIN - hidden, CommandLine.TEXT_Y);
		if(this.blinkTime < CommandLine.BLINK_SECONDS) {
			g.fillRect(CommandLine.TEXT_MARGIN + cursorX - hidden, CommandLine.CURSOR_TOP, 1, CommandLine.HEIGHT - CommandLine.CURSOR_TOP * 2);
		}
	}
}
