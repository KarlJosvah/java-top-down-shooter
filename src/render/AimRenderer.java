package render;

import java.awt.Color;
import java.awt.Paint;
import java.awt.Stroke;
import java.awt.Graphics2D;
import java.awt.BasicStroke;
import java.awt.GradientPaint;

import java.awt.geom.Path2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.AffineTransform;

import game.Player;

// Shows where the player aims
public class AimRenderer {
	private static final Color LINE_START_COLOR = new Color(255, 255, 255, 200);
	private static final Color LINE_END_COLOR = new Color(255, 255, 255, 0);
	private static final Stroke LINE_STROKE = new BasicStroke(1.5f);
	private static final Color RED_LINE_COLOR = new Color(255, 40, 40, 210);
	private static final Stroke RED_LINE_STROKE = new BasicStroke(2);
	private static final Stroke POINTER_STROKE = new BasicStroke(4);

	private static final Color RETICLE_COLOR = Color.WHITE;
	private static final Stroke RETICLE_STROKE = new BasicStroke(2);
	private static final double RETICLE_MIN_RADIUS = 15;
	// The 4 small lines, on each side of the circle
	private static final double RETICLE_LINE = 7;

// ======================================================================================================================================================

	// In world pixels. Only a hint of the direction: it fades out up to the cursor, and ignores the walls.
	public static void renderLine(Graphics2D g, Player player, Point2D cursor, double tickProgress) {
		double playerX = player.getX(tickProgress);
		double playerY = player.getY(tickProgress);
		double distance = cursor.distance(playerX, playerY);
		double start = PlayerRenderer.getPointDistance(player);
		if(distance <= start) {
			return;
		}
		double startX = playerX + (cursor.getX() - playerX) * start / distance;
		double startY = playerY + (cursor.getY() - playerY) * start / distance;

		Paint oldPaint = g.getPaint();
		Stroke oldStroke = g.getStroke();
		g.setPaint(new GradientPaint(new Point2D.Double(startX, startY), AimRenderer.LINE_START_COLOR, cursor, AimRenderer.LINE_END_COLOR));
		g.setStroke(AimRenderer.LINE_STROKE);
		g.draw(new Line2D.Double(startX, startY, cursor.getX(), cursor.getY()));
		g.setPaint(oldPaint);
		g.setStroke(oldStroke);
	}

	// In world pixels, for the aiming line of a gun: shows where a bullet without spread stops. length: from the center of the player
	public static void renderRedLine(Graphics2D g, Player player, double angle, double length, double tickProgress) {
		double start = PlayerRenderer.getPointDistance(player);
		if(length <= start) {
			return;
		}
		double x = player.getX(tickProgress);
		double y = player.getY(tickProgress);
		Stroke oldStroke = g.getStroke();
		g.setColor(AimRenderer.RED_LINE_COLOR);
		g.setStroke(AimRenderer.RED_LINE_STROKE);
		g.draw(new Line2D.Double(x + Math.cos(angle) * start, y + Math.sin(angle) * start, x + Math.cos(angle) * length, y + Math.sin(angle) * length));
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

	// In screen pixels, at the place of the mouse cursor. spread: radius in world pixels
	public static void renderReticle(Graphics2D g, double x, double y, double scale, double spread) {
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
		g.setTransform(oldTransform);
		g.setStroke(oldStroke);
	}
}
