package render;

import java.awt.geom.AffineTransform;

import config.MatchConfig;

// Follows the player, and moves toward the cursor to show more of what is aimed at.
// Every screen shows the same part of the map, so a big one is not an advantage.
public class Camera {
	// Seconds to do about two thirds of the way to the cursor
	private static final double SMOOTHING = 0.1;

	private final double viewWidth;
	private final double viewHeight;
	private final double cursorRatio;
	private final double rangeRatio;

	// From the player to the center of the screen, in world pixels
	private double offsetX = 0;
	private double offsetY = 0;
	private double oldOffsetX = 0;
	private double oldOffsetY = 0;

	public Camera(MatchConfig config) {
		this.viewWidth = config.viewWidth.get();
		this.viewHeight = config.viewHeight.get();
		this.cursorRatio = config.cameraCursorPercentage.get() / 100;
		this.rangeRatio = config.cameraRangePercentage.get() / 100;
	}

// ======================================================================================================================================================

	// Cursor and screen: in screen pixels, range: of the active gun, in world pixels
	public void tick(double elapsedSecond, double cursorX, double cursorY, int screenWidth, int screenHeight, double range) {
		this.oldOffsetX = this.offsetX;
		this.oldOffsetY = this.offsetY;

		// While dragging, the cursor can be out of the window
		double scale = this.getScale(screenWidth, screenHeight);
		double targetX = (Math.max(0, Math.min(cursorX, screenWidth)) - screenWidth / 2.0) / scale * this.cursorRatio;
		double targetY = (Math.max(0, Math.min(cursorY, screenHeight)) - screenHeight / 2.0) / scale * this.cursorRatio;
		double distance = Math.hypot(targetX, targetY);
		double maxDistance = range * this.rangeRatio;
		if(distance > maxDistance) {
			targetX *= maxDistance / distance;
			targetY *= maxDistance / distance;
		}

		double progress = 1 - Math.exp(-elapsedSecond / Camera.SMOOTHING);
		this.offsetX += (targetX - this.offsetX) * progress;
		this.offsetY += (targetY - this.offsetY) * progress;
	}

	// Screen pixels for one world pixel. If the screen has another shape than the view, less is shown on one side.
	private double getScale(int screenWidth, int screenHeight) {
		return Math.max(screenWidth / this.viewWidth, screenHeight / this.viewHeight);
	}

	// From the world to the screen. tickProgress: from 0 (previous tick) to 1 (last tick)
	public AffineTransform getTransform(double playerX, double playerY, int screenWidth, int screenHeight, double tickProgress) {
		double scale = this.getScale(screenWidth, screenHeight);
		double centerX = playerX + this.oldOffsetX + (this.offsetX - this.oldOffsetX) * tickProgress;
		double centerY = playerY + this.oldOffsetY + (this.offsetY - this.oldOffsetY) * tickProgress;
		AffineTransform result = AffineTransform.getTranslateInstance(screenWidth / 2.0, screenHeight / 2.0);
		result.scale(scale, scale);
		result.translate(-centerX, -centerY);
		return result;
	}
}
