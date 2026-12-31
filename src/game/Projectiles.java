package game;

import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.Iterator;

import config.ThrowableType;

// Host side: everything that was thrown, until it explodes or disappears
class Projectiles {
	private final List<Projectile> projectiles = new ArrayList<Projectile>();

	void add(Projectile projectile) {
		this.projectiles.add(projectile);
	}

	// Returns those that explode now. bodies: the players and the targets, by number
	List<Projectile> tick(double elapsedSecond, Map<Integer, Body> bodies) {
		List<Projectile> result = new ArrayList<Projectile>();
		Iterator<Projectile> iterator = this.projectiles.iterator();
		while(iterator.hasNext()) {
			Projectile projectile = iterator.next();
			projectile.tick(elapsedSecond);
			if(projectile.getEffect() != null) {
				if(projectile.isOld()) {
					iterator.remove();
				}
				continue;
			}
			ThrowableType type = projectile.getSettings().type;
			boolean isTriggered = bodies.entrySet().stream().anyMatch(entry -> projectile.isTriggeredBy(entry.getKey(), entry.getValue())) || Projectile.isBouncing(type) && projectile.isStopped();
			if(isTriggered || projectile.isOld()) {
				iterator.remove();
				// An old mine only disappears
				if(isTriggered || type != ThrowableType.MINE) {
					result.add(projectile);
				}
			}
		}
		return result;
	}

	// The bonuses and maluses that have landed
	List<Projectile> getAreas() {
		List<Projectile> result = new ArrayList<Projectile>(this.projectiles);
		result.removeIf(projectile -> !projectile.isArea());
		return result;
	}

	List<ProjectileState> getAll() {
		List<ProjectileState> result = new ArrayList<ProjectileState>();
		this.projectiles.forEach(projectile -> result.add(projectile.getState()));
		return result;
	}

	// True if one of them touches this tile
	boolean isOn(int tileX, int tileY, int tileSize) {
		return this.projectiles.stream().anyMatch(projectile -> Math.abs(projectile.getX() - (tileX + 0.5) * tileSize) < tileSize / 2.0 + projectile.getRadius() && Math.abs(projectile.getY() - (tileY + 0.5) * tileSize) < tileSize / 2.0 + projectile.getRadius());
	}
}
