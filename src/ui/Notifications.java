package ui;

import java.awt.Font;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Graphics2D;
import java.awt.AlphaComposite;

import java.util.ArrayDeque;

import render.BoxRenderer;

// Short messages on the screen, that disappear after a while. The newest is at the bottom.
class Notifications {
	private static final int MAX_SHOWN = 5;
	private static final double FADE_SECONDS = 0.5;
	private static final int ROW_HEIGHT = 26;
	private static final int MARGIN = 10;
	private static final Font FONT = new Font(Font.SANS_SERIF, Font.BOLD, 14);

	private static class Notification {
		private final TextLine text;
		private double secondsLeft;

		private Notification(TextLine text, double secondsLeft) {
			this.text = text;
			this.secondsLeft = secondsLeft;
		}
	}

	private double duration;
	private final ArrayDeque<Notification> notifications = new ArrayDeque<Notification>();

	Notifications(double durationSecond) {
		this.duration = durationSecond;
	}

// ======================================================================================================================================================

	// For the next ones
	void setDuration(double durationSecond) {
		this.duration = durationSecond;
	}

	void add(String text) {
		this.add(new TextLine(text));
	}

	void add(TextLine text) {
		this.notifications.add(new Notification(text, this.duration));
		if(this.notifications.size() > Notifications.MAX_SHOWN) {
			this.notifications.poll();
		}
	}

	void tick(double elapsedSecond) {
		for(Notification notification: this.notifications) {
			notification.secondsLeft -= elapsedSecond;
		}
		this.notifications.removeIf(notification -> notification.secondsLeft <= 0);
	}

	// y: top of the first one
	void render(Graphics2D g, int centerX, int y) {
		Font oldFont = g.getFont();
		Composite oldComposite = g.getComposite();
		g.setFont(Notifications.FONT);
		for(Notification notification: this.notifications) {
			int width = notification.text.getWidth(g.getFontMetrics());
			g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0, Math.min(1, notification.secondsLeft / Notifications.FADE_SECONDS))));
			BoxRenderer.renderWithoutBorder(g, centerX - width / 2 - Notifications.MARGIN, y, width + Notifications.MARGIN * 2, Notifications.ROW_HEIGHT - 4);
			g.setColor(Color.WHITE);
			notification.text.render(g, centerX - width / 2, y + 16);
			y += Notifications.ROW_HEIGHT;
		}
		g.setComposite(oldComposite);
		g.setFont(oldFont);
	}
}
