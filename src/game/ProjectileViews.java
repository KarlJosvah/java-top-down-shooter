package game;

import java.util.Map;
import java.util.List;
import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.Collection;
import java.util.LinkedHashMap;

// Player side: what was thrown, and the explosions. Those of the others are shown at the same moment of the match as the other players.
// The own ones leave at once: they are calculated here at first, then the host's one replaces them.
class ProjectileViews {
	private static final int MAX_LISTS = 200;
	// The own ones are kept this long after they land or explode: the host's one must also have done it
	private static final int MEMORY_TICKS = 100;

	// All those that the player sees, at one tick of the host
	private static class Moment {
		private final int tick;
		// By key
		private final Map<Long, ProjectileState> states = new LinkedHashMap<Long, ProjectileState>();

		private Moment(int tick, Collection<ProjectileState> states) {
			this.tick = tick;
			states.forEach(state -> this.states.put(state.getKey(), state));
		}
	}

	private static class Own {
		private final Projectile projectile;
		private int endedTicks = 0;
		private boolean isExploded = false;

		private Own(Projectile projectile) {
			this.projectile = projectile;
		}
	}

	private final ArrayDeque<Moment> moments = new ArrayDeque<Moment>();
	private int lastTick = -1;
	private final Map<Long, Own> own = new LinkedHashMap<Long, Own>();
	private Map<Long, ProjectileView> views = new LinkedHashMap<Long, ProjectileView>();
	private final List<Explosion> waitingExplosions = new ArrayList<Explosion>();
	private final List<ExplosionView> explosions = new ArrayList<ExplosionView>();

// ======================================================================================================================================================

	void add(int tick, Collection<ProjectileState> states) {
		// They can arrive in another order
		if(tick <= this.lastTick) {
			return;
		}
		this.lastTick = tick;
		this.moments.add(new Moment(tick, states));
		if(this.moments.size() > ProjectileViews.MAX_LISTS) {
			this.moments.poll();
		}
	}

	void addOwn(Projectile projectile) {
		this.own.put(projectile.getState().getKey(), new Own(projectile));
	}

	void addExplosion(Explosion explosion) {
		Own thrown = this.own.get(explosion.getKey());
		if(thrown == null) {
			this.waitingExplosions.add(explosion);
			return;
		}
		thrown.isExploded = true;
		thrown.endedTicks = 0;
		this.explosions.add(new ExplosionView(explosion));
	}

	// shownTick: on the clock of the host, see MatchView
	void tick(double shownTick) {
		this.explosions.forEach(ExplosionView::tick);
		this.explosions.removeIf(ExplosionView::isOver);
		Iterator<Explosion> iterator = this.waitingExplosions.iterator();
		while(iterator.hasNext()) {
			Explosion explosion = iterator.next();
			if(explosion.tick <= shownTick) {
				iterator.remove();
				this.explosions.add(new ExplosionView(explosion));
			}
		}

		Map<Long, ProjectileState> states = this.getHostStates(shownTick);
		for(Map.Entry<Long, Own> entry: this.own.entrySet()) {
			Own thrown = entry.getValue();
			// Its end is known by the host only: until then, it waits there
			boolean isEnded = thrown.isExploded || thrown.projectile.isStopped() || thrown.projectile.isOld();
			thrown.endedTicks += isEnded ? 1 : 0;
			if(!thrown.projectile.isOld()) {
				thrown.projectile.tick(Match.TICK_SECOND);
			}
			// Nobody tells the end of an area
			boolean isGone = thrown.isExploded || thrown.projectile.isArea() && thrown.projectile.isOld();
			states.remove(entry.getKey());
			if(!isGone) {
				states.put(entry.getKey(), thrown.projectile.getState());
			}
		}
		this.own.values().removeIf(thrown -> thrown.endedTicks > ProjectileViews.MEMORY_TICKS);

		Map<Long, ProjectileView> newViews = new LinkedHashMap<Long, ProjectileView>();
		states.forEach((key, state) -> newViews.put(key, new ProjectileView(state, this.views.get(key))));
		this.views = newViews;
	}

	private Map<Long, ProjectileState> getHostStates(double shownTick) {
		Map<Long, ProjectileState> result = new LinkedHashMap<Long, ProjectileState>();
		if(this.moments.isEmpty() || this.moments.peek().tick > shownTick) {
			return result;
		}
		Moment from = this.moments.poll();
		while(!this.moments.isEmpty() && this.moments.peek().tick <= shownTick) {
			from = this.moments.poll();
		}
		Moment to = this.moments.isEmpty() ? from : this.moments.peek();
		this.moments.addFirst(from);
		double progress = to == from ? 0 : (shownTick - from.tick) / (to.tick - from.tick);
		for(Map.Entry<Long, ProjectileState> entry: from.states.entrySet()) {
			ProjectileState next = to.states.get(entry.getKey());
			result.put(entry.getKey(), next == null ? entry.getValue() : entry.getValue().moveTo(next, progress));
		}
		return result;
	}

// ======================================================================================================================================================

	List<ProjectileView> getAll() {
		return new ArrayList<ProjectileView>(this.views.values());
	}

	List<ExplosionView> getExplosions() {
		return new ArrayList<ExplosionView>(this.explosions);
	}
}
