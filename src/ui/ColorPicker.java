package ui;

import java.awt.Font;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.GradientPaint;

import java.awt.event.KeyEvent;

import render.BoxRenderer;

// To choose a color with the mouse, or to write it like #37C2FF
class ColorPicker {
	static final int WIDTH = 330;
	static final int HEIGHT = 170;
	private static final int MARGIN = 12;
	private static final int SQUARE_WIDTH = 170;
	private static final int SQUARE_HEIGHT = ColorPicker.HEIGHT - ColorPicker.MARGIN * 2;
	private static final int BAR_WIDTH = 18;
	private static final int TEXT_LENGTH = 7;
	private static final int NB_HUES = 24;
	private static final Font TEXT_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 14);
	private static final Font HELP_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 11);

	private enum Part {
		SQUARE,
		BAR
	}

	private final TextField field = new TextField(ColorPicker.TEXT_LENGTH, character -> "#0123456789abcdefABCDEF".indexOf(character) >= 0);
	// From 0 to 1. Kept apart from the color: a black one has no hue
	private float hue = 0;
	private float saturation = 0;
	private float brightness = 0;
	// What the mouse holds, or null
	private Part held = null;
	private int x = 0;
	private int y = 0;

	// color: like #37C2FF
	ColorPicker(String color) {
		this.field.setText(color);
		this.readText();
	}

// ======================================================================================================================================================

	// Of its top left corner
	void setPosition(int x, int y) {
		this.x = x;
		this.y = y;
	}

	private Rectangle getSquare() {
		return new Rectangle(this.x + ColorPicker.MARGIN, this.y + ColorPicker.MARGIN, ColorPicker.SQUARE_WIDTH, ColorPicker.SQUARE_HEIGHT);
	}

	private Rectangle getBar() {
		Rectangle square = this.getSquare();
		return new Rectangle(square.x + square.width + ColorPicker.MARGIN, square.y, ColorPicker.BAR_WIDTH, square.height);
	}

	boolean contains(int pointX, int pointY) {
		return new Rectangle(this.x, this.y, ColorPicker.WIDTH, ColorPicker.HEIGHT).contains(pointX, pointY);
	}

	// As the player wrote it: it can be not valid
	String getText() {
		return this.field.getText();
	}

	private Color getColor() {
		return Color.getHSBColor(this.hue, this.saturation, this.brightness);
	}

	private void readText() {
		if(!this.field.getText().matches("#[0-9a-fA-F]{6}")) {
			return;
		}
		Color color = Color.decode(this.field.getText());
		float[] values = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
		// A grey has no hue, and a black no saturation: the cursors stay where they are
		this.hue = values[1] == 0 ? this.hue : values[0];
		this.saturation = values[2] == 0 ? this.saturation : values[1];
		this.brightness = values[2];
	}

// ======================================================================================================================================================

	void tick(double elapsedSecond) {
		this.field.tick(elapsedSecond);
	}

	void type(char character) {
		this.field.type(character);
		this.readText();
	}

	void press(int keyCode) {
		if(keyCode == KeyEvent.VK_BACK_SPACE) {
			this.field.erase();
			this.readText();
		}
	}

	void press(int pointX, int pointY) {
		this.held = this.getSquare().contains(pointX, pointY) ? Part.SQUARE : this.getBar().contains(pointX, pointY) ? Part.BAR : null;
		this.drag(pointX, pointY);
	}

	void drag(int pointX, int pointY) {
		if(this.held == null) {
			return;
		}
		Rectangle square = this.getSquare();
		float ratioX = Math.max(0, Math.min(1, (pointX - square.x) / (float) (square.width - 1)));
		float ratioY = Math.max(0, Math.min(1, (pointY - square.y) / (float) (square.height - 1)));
		if(this.held == Part.SQUARE) {
			this.saturation = ratioX;
			this.brightness = 1 - ratioY;
		} else {
			// The last one would be the first again
			this.hue = Math.min(0.999f, ratioY);
		}
		this.field.setText(String.format("#%06X", this.getColor().getRGB() & 0xFFFFFF));
	}

	void release() {
		this.held = null;
	}

// ======================================================================================================================================================

	void render(Graphics2D g) {
		BoxRenderer.renderSolid(g, new Rectangle(this.x, this.y, ColorPicker.WIDTH, ColorPicker.HEIGHT), BoxRenderer.SOLID_COLOR);
		Rectangle square = this.getSquare();
		// White to the color from left to right, and black at the bottom
		g.setPaint(new GradientPaint(square.x, 0, Color.WHITE, square.x + square.width, 0, Color.getHSBColor(this.hue, 1, 1)));
		g.fill(square);
		g.setPaint(new GradientPaint(0, square.y, new Color(0, 0, 0, 0), 0, square.y + square.height, Color.BLACK));
		g.fill(square);
		Rectangle bar = this.getBar();
		for(int i = 0; i < ColorPicker.NB_HUES; i++) {
			int top = bar.y + bar.height * i / ColorPicker.NB_HUES;
			int bottom = bar.y + bar.height * (i + 1) / ColorPicker.NB_HUES;
			g.setPaint(new GradientPaint(0, top, Color.getHSBColor((float) i / ColorPicker.NB_HUES, 1, 1), 0, bottom, Color.getHSBColor((float) (i + 1) / ColorPicker.NB_HUES, 1, 1)));
			g.fillRect(bar.x, top, bar.width, bottom - top);
		}
		int cursorX = square.x + Math.round(this.saturation * (square.width - 1));
		int cursorY = square.y + Math.round((1 - this.brightness) * (square.height - 1));
		g.setColor(Color.BLACK);
		g.drawOval(cursorX - 6, cursorY - 6, 12, 12);
		g.setColor(Color.WHITE);
		g.drawOval(cursorX - 5, cursorY - 5, 10, 10);
		int hueY = bar.y + Math.round(this.hue * (bar.height - 1));
		g.fillRect(bar.x - 3, hueY - 1, bar.width + 6, 3);

		int left = bar.x + bar.width + ColorPicker.MARGIN;
		int width = this.x + ColorPicker.WIDTH - ColorPicker.MARGIN - left;
		BoxRenderer.renderSolid(g, new Rectangle(left, bar.y, width, 50), this.getColor());
		this.field.render(g, left, bar.y + 58, width, 28, ColorPicker.TEXT_FONT, true);
		g.setFont(ColorPicker.HELP_FONT);
		g.setColor(Color.LIGHT_GRAY);
		g.drawString("Enter: use it", left, bar.y + 108);
		g.drawString("Esc: cancel", left, bar.y + 124);
	}
}
