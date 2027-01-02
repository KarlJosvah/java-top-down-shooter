package ui;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;

import java.awt.Graphics2D;

import java.awt.event.KeyEvent;

import java.awt.image.BufferedImage;

import org.junit.Before;
import org.junit.Test;

import config.PlayerConfig;

public class CommandLineTest {
	private final PlayerConfig config = new PlayerConfig();
	private String clipboard = "";
	private final CommandLine line = new CommandLine(() -> this.config, () -> this.clipboard);

	@Before
	public void open() {
		this.line.open();
	}

	private void type(String text) {
		for(char character: text.toCharArray()) {
			this.line.type(character);
		}
	}

	private void press(int... keyCodes) {
		for(int keyCode: keyCodes) {
			this.line.press(keyCode, false);
		}
	}

	private void send(String text) {
		this.line.open();
		this.type(text);
		this.press(KeyEvent.VK_ENTER);
	}

// ======================================================================================================================================================

	@Test
	public void lineIsWrittenWhereTheCursorIs() {
		this.type("hlo");
		this.press(KeyEvent.VK_LEFT, KeyEvent.VK_LEFT);
		this.type("e");
		this.press(KeyEvent.VK_RIGHT);
		this.type("l");
		assertEquals("/hello", this.line.getText());
		this.press(KeyEvent.VK_END, KeyEvent.VK_RIGHT, KeyEvent.VK_BACK_SPACE, KeyEvent.VK_DELETE);
		assertEquals("/hell", this.line.getText());
		this.press(KeyEvent.VK_HOME, KeyEvent.VK_RIGHT, KeyEvent.VK_DELETE);
		assertEquals("/ell", this.line.getText());
	}

	@Test
	public void nothingCanBeBeforeTheSlash() {
		this.type("a");
		this.press(KeyEvent.VK_HOME, KeyEvent.VK_LEFT, KeyEvent.VK_BACK_SPACE);
		this.type("b");
		assertEquals("/a", this.line.getText());
		assertTrue(this.line.isOpen());
	}

	@Test
	public void keysThatWriteNothingAreNotInTheLine() {
		this.type("a\n\b\t\u007f\u001bé");
		assertEquals("/aé", this.line.getText());
	}

	@Test
	public void deletingTheSlashCloses() {
		this.type("a");
		this.press(KeyEvent.VK_BACK_SPACE);
		assertTrue(this.line.isOpen());
		this.press(KeyEvent.VK_BACK_SPACE);
		assertFalse(this.line.isOpen());
		assertEquals("", this.line.getAnswer());
	}

	@Test
	public void escapeClosesWithoutSending() {
		this.type("a");
		this.press(KeyEvent.VK_ESCAPE);
		assertFalse(this.line.isOpen());
		assertEquals("", this.line.getAnswer());
		this.line.open();
		assertEquals("/", this.line.getText());
		this.press(KeyEvent.VK_UP);
		assertEquals("/", this.line.getText());
	}

	@Test
	public void answerGoesAway() {
		this.type("help me ");
		this.press(KeyEvent.VK_ENTER);
		assertFalse(this.line.isOpen());
		assertEquals("Unknown command: /help me", this.line.getAnswer());
		this.line.tick(3.9);
		assertFalse(this.line.getAnswer().isEmpty());
		this.line.tick(0.2);
		assertEquals("", this.line.getAnswer());
	}

	@Test
	public void emptyLineHasNoAnswer() {
		this.type("  ");
		this.press(KeyEvent.VK_ENTER);
		assertFalse(this.line.isOpen());
		assertEquals("", this.line.getAnswer());
	}

	@Test
	public void historyComesBack() {
		this.send("one");
		this.send("two");
		this.send("two");
		this.line.open();
		this.type("new");
		this.press(KeyEvent.VK_UP);
		assertEquals("/two", this.line.getText());
		this.press(KeyEvent.VK_UP, KeyEvent.VK_UP);
		assertEquals("/one", this.line.getText());
		this.press(KeyEvent.VK_DOWN, KeyEvent.VK_DOWN, KeyEvent.VK_DOWN);
		assertEquals("/new", this.line.getText());
	}

	@Test
	public void oldestLinesAreForgotten() {
		for(int i = 1; i <= 52; i++) {
			this.send("line " + i);
		}
		this.line.open();
		for(int i = 0; i < 60; i++) {
			this.press(KeyEvent.VK_UP);
		}
		assertEquals("/line 3", this.line.getText());
	}

	@Test
	public void firstLineOfTheClipboardIsPasted() {
		this.clipboard = "pasted\r\nsecond";
		this.press(KeyEvent.VK_V);
		assertEquals("/", this.line.getText());
		this.line.press(KeyEvent.VK_V, true);
		assertEquals("/pasted", this.line.getText());
	}

	@Test
	public void longTextIsCut() {
		this.clipboard = "a".repeat(500);
		this.line.press(KeyEvent.VK_V, true);
		this.type("b");
		assertEquals("/" + "a".repeat(CommandLine.MAX_LENGTH - 1), this.line.getText());
		// Also drawn in the smallest window, with the cursor on both sides
		Graphics2D g = new BufferedImage(640, 360, BufferedImage.TYPE_INT_RGB).createGraphics();
		this.line.render(g, 640, 360, 0);
		this.press(KeyEvent.VK_HOME);
		this.line.render(g, 640, 360, 0);
		this.press(KeyEvent.VK_ENTER);
		this.line.render(g, 640, 360, 0);
		g.dispose();
	}

	@Test
	public void signIsChosenByThePlayer() {
		assertTrue(this.line.isOpenedBy('/'));
		assertFalse(this.line.isOpenedBy(':'));
	}
}
