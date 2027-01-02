package render;

import java.awt.Color;
import java.awt.Paint;
import java.awt.Stroke;
import java.awt.Graphics2D;
import java.awt.BasicStroke;
import java.awt.GradientPaint;

import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.AffineTransform;

import java.util.List;

import game.Player;
import game.AimLine;

// Shows where the player aims
public class AimRenderer {
	private static final Color LINE_END_COLOR = new Color(255, 255, 255, 0);
	private static final Stroke LINE_STROKE = new BasicStroke(1.5f);
	private static final Color RED_LINE_COLOR = new Color(255, 40, 40, 210);
	private static final Color RED_LINE_END_COLOR = new Color(255, 40, 40, 0);
	private static final Stroke RED_LINE_STROKE = new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND);
	private static final Stroke POINTER_STROKE = new BasicStroke(4);

	// Circle where a throw lands
	private static final double LANDING_RADIUS = 22;
	private static final double WAVE_HEIGHT = 2.5;
	private static final int NB_WAVES = 8;
	// In radians, and in radians per second
	private static final double WAVE_TURN = 0.6;
	private static final double WAVE_SPEED = 2.5;

	private static final Color RETICLE_COLOR = Color.WHITE;
	private static final Stroke RETICLE_STROKE = new BasicStroke(2);
	private static final double RETICLE_MIN_RADIUS = 15;
	private static final double RELOAD_GAP = 5;
	private static final Stroke RELOAD_STROKE = new BasicStroke(4, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND);
	private static final Color RELOAD_BACKGROUND_COLOR = new Color(0, 0, 0, 120);
	// The 4 small lines, on each side of the circle
	private static final double RETICLE_LINE = 7;

// ======================================================================================================================================================

	// In world pixels. Only a hint of the direction: it fades out up to the cursor, and ignores the walls. opacity: where it starts, in percent
	public static void renderLine(Graphics2D g, Player player, Point2D cursor, double opacity, double tickProgress) {
		double playerX = player.getX(tickProgress);
		double playerY = player.getY(tickProgress);
		double distance = cursor.distance(playerX, playerY);
		double start = PlayerRenderer.getPointDistance(player);
		if(distance <= start) {
			return;
		}
		double startX = playerX + (cursor.getX() - playerX) * start / distance;
		double startY = playerY + (cursor.getY() - playerY) * start / distance;

		Color startColor = new Color(255, 255, 255, (int) Math.round(255 * opacity / 100));
		Paint oldPaint = g.getPaint();
		Stroke oldStroke = g.getStroke();
		g.setPaint(new GradientPaint(new Point2D.Double(startX, startY), startColor, cursor, AimRenderer.LINE_END_COLOR));
		g.setStroke(AimRenderer.LINE_STROKE);
		g.draw(new Line2D.Double(startX, startY, cursor.getX(), cursor.getY()));
		g.setPaint(oldPaint);
		g.setStroke(oldStroke);
	}

	// In world pixels, for the aiming line of a gun. farOpacity: of the part that the bullets cannot reach, in percent of the rest
	public static void renderAimingLine(Graphics2D g, Player player, double angle, AimLine line, double farOpacity, double tickProgress) {
		AimRenderer.renderRedLine(g, player, angle, line.fullLength, tickProgress);
		Color color = new Color(AimRenderer.RED_LINE_COLOR.getRed(), AimRenderer.RED_LINE_COLOR.getGreen(), AimRenderer.RED_LINE_COLOR.getBlue(), (int) Math.round(AimRenderer.RED_LINE_COLOR.getAlpha() * farOpacity / 100));
		AimRenderer.renderRedPart(g, player, angle, Math.max(line.fullLength, PlayerRenderer.getPointDistance(player)), line.length, color, tickProgress);
	}

	// In world pixels: shows where something stops. length: from the center of the player
	private static void renderRedLine(Graphics2D g, Player player, double angle, double length, double tickProgress) {
		AimRenderer.renderRedPart(g, player, angle, PlayerRenderer.getPointDistance(player), length, AimRenderer.RED_LINE_COLOR, tickProgress);
	}

	// start, end: from the center of the player
	private static void renderRedPart(Graphics2D g, Player player, double angle, double start, double end, Color color, double tickProgress) {
		if(end <= start) {
			return;
		}
		double x = player.getX(tickProgress);
		double y = player.getY(tickProgress);
		Stroke oldStroke = g.getStroke();
		g.setColor(color);
		g.setStroke(AimRenderer.RED_LINE_STROKE);
		g.draw(new Line2D.Double(x + Math.cos(angle) * start, y + Math.sin(angle) * start, x + Math.cos(angle) * end, y + Math.sin(angle) * end));
		g.setStroke(oldStroke);
	}

	// In world pixels: from the player to where what it throws lands
	public static void renderThrow(Graphics2D g, Player player, double angle, double distance, double tickProgress) {
		AimRenderer.renderRedLine(g, player, angle, distance, tickProgress);
		double centerX = player.getX(tickProgress) + Math.cos(angle) * distance;
		double centerY = player.getY(tickProgress) + Math.sin(angle) * distance;
		// Waves around the circle. They turn one way, then the other way.
		double turn = Math.sin(System.nanoTime() / 1E9 * AimRenderer.WAVE_SPEED) * AimRenderer.WAVE_TURN;
		Path2D shape = new Path2D.Double();
		for(int degrees = 0; degrees < 360; degrees += 5) {
			double direction = Math.toRadians(degrees);
			double radius = AimRenderer.LANDING_RADIUS + AimRenderer.WAVE_HEIGHT * Math.sin((direction + turn) * AimRenderer.NB_WAVES);
			if(degrees == 0) {
				shape.moveTo(centerX + Math.cos(direction) * radius, centerY + Math.sin(direction) * radius);
			} else {
				shape.lineTo(centerX + Math.cos(direction) * radius, centerY + Math.sin(direction) * radius);
			}
		}
		shape.closePath();
		Stroke oldStroke = g.getStroke();
		g.setColor(AimRenderer.RED_LINE_COLOR);
		g.setStroke(AimRenderer.RED_LINE_STROKE);
		g.draw(shape);
		g.setStroke(oldStroke);
	}

	// In world pixels: up to the first wall, then the reflected part, which fades out. points: see Projectile.getAimPoints
	public static void renderRicochet(Graphics2D g, Player player, List<Point2D> points, double tickProgress) {
		Point2D start = points.get(0);
		Point2D bounce = points.get(1);
		AimRenderer.renderRedLine(g, player, Math.atan2(bounce.getY() - start.getY(), bounce.getX() - start.getX()), start.distance(bounce), tickProgress);
		if(points.size() < 3 || bounce.distance(points.get(2)) == 0) {
			return;
		}
		Paint oldPaint = g.getPaint();
		Stroke oldStroke = g.getStroke();
		g.setPaint(new GradientPaint(bounce, AimRenderer.RED_LINE_COLOR, points.get(2), AimRenderer.RED_LINE_END_COLOR));
		g.setStroke(AimRenderer.RED_LINE_STROKE);
		g.draw(new Line2D.Double(bounce, points.get(2)));
		g.setPaint(oldPaint);
		g.setStroke(oldStroke);
	}

	// In screen pixels: towards a player who is out of the screen. x and y: its tip
	public static void renderPointer(Graphics2D g, double x, double y, double angle, Color color) {
		Path2D shape = new Path2D.Double();
		shape.moveTo(0, 0);
		shape.lineTo(-20, -11);
		shape.lineTo(-20, 11);
		shape.closePath();
		AffineTransform transform = AffineTransform.getTranslateInstance(x, y);
		transform.rotate(angle);
		shape.transform(transform);
		Stroke oldStroke = g.getStroke();
		g.setColor(Color.WHITE);
		g.setStroke(AimRenderer.POINTER_STROKE);
		g.draw(shape);
		g.setColor(color);
		g.fill(shape);
		g.setStroke(oldStroke);
	}

	// In screen pixels, at the place of the mouse cursor. spread: radius in world pixels, reload: from 0 to 1 around it, or -1
	public static void renderReticle(Graphics2D g, double x, double y, double scale, double spread, double reload) {
		AffineTransform oldTransform = g.getTransform();
		Stroke oldStroke = g.getStroke();
		g.translate(x, y);
		g.scale(scale, scale);
		g.setColor(AimRenderer.RETICLE_COLOR);
		g.setStroke(AimRenderer.RETICLE_STROKE);
		double radius = Math.max(AimRenderer.RETICLE_MIN_RADIUS, spread);
		g.draw(new Ellipse2D.Double(-radius, -radius, radius * 2, radius * 2));
		for(int i = 0; i < 4; i++) {
			g.draw(new Line2D.Double(radius - AimRenderer.RETICLE_LINE, 0, radius + AimRenderer.RETICLE_LINE, 0));
			g.rotate(Math.PI / 2);
		}
		if(reload >= 0) {
			double reloadRadius = radius + AimRenderer.RETICLE_LINE + AimRenderer.RELOAD_GAP;
			g.setStroke(AimRenderer.RELOAD_STROKE);
			g.setColor(AimRenderer.RELOAD_BACKGROUND_COLOR);
			g.draw(new Ellipse2D.Double(-reloadRadius, -reloadRadius, reloadRadius * 2, reloadRadius * 2));
			g.setColor(AimRenderer.RETICLE_COLOR);
			// From the top, clockwise
			g.draw(new Arc2D.Double(-reloadRadius, -reloadRadius, reloadRadius * 2, reloadRadius * 2, 90, -360 * reload, Arc2D.OPEN));
		}
		g.setTransform(oldTransform);
		g.setStroke(oldStroke);
	}
}
