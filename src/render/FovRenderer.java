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
		g.setColor(new Color(0, 0, 0, (int) Math.round(255 * darkness / 100)));
		g.fill(FovRenderer.getOutside(g, view));
	}

	// The whole screen, with a hole. It can be set as the clip: adding it to the current one is much slower
	public static Path2D getOutside(Graphics2D g, FieldOfView view) {
		Rectangle clip = g.getClipBounds();
		Path2D result = new Path2D.Double(Path2D.WIND_EVEN_ODD);
		result.append(clip, false);
		result.append(view.getShape(), false);
		return result;
	}
}
