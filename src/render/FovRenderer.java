package render;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

import java.awt.geom.Path2D;

import game.FieldOfView;

// Darkens what the player does not see, in world pixels
public class FovRenderer {
	// darkness: in percent, 100 for black
	public static void render(Graphics2D g, FieldOfView view, double darkness) {
		Rectangle clip = g.getClipBounds();
		// The whole screen, with a hole
		Path2D outside = new Path2D.Double(Path2D.WIND_EVEN_ODD);
		outside.append(clip, false);
		outside.append(view.getShape(), false);
		g.setColor(new Color(0, 0, 0, (int) Math.round(255 * darkness / 100)));
		g.fill(outside);
	}
}
