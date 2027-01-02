package ui;

import java.awt.Color;

import tools.Function;

import game.Weapon;

import config.MatchConfig;

import net.PlayerInfo;
import net.PlayerEvent;

// What the notifications and the game log tell about the players
class EventTexts {
	// config: of the host, areVisualsShown: false for only texts
	static TextLine create(PlayerEvent event, MatchConfig config, boolean areVisualsShown) {
		if(event.getPlayer() == null) {
			return new TextLine("The host reset everyone's stats");
		}
		String name = event.getPlayer().getName();
		switch(event.getType()) {
			case JOINED:
				return new TextLine(name + " joined");
			case LEFT:
				return new TextLine(name + " left");
			case REMOVED:
				return new TextLine(name + " was removed (AFK)");
			case RESPAWNED:
				return new TextLine(name + " respawned");
			case RESET:
				return new TextLine(name + " reset their stats");
			default:
				return EventTexts.createKill(event, config, areVisualsShown);
		}
	}

	private static TextLine createKill(PlayerEvent event, MatchConfig config, boolean areVisualsShown) {
		TextLine result = new TextLine();
		Weapon weapon = event.getWeapon();
		if(event.getKiller() != null) {
			EventTexts.addPlayer(result, event.getKiller(), areVisualsShown);
			result.add(" killed ");
		}
		EventTexts.addPlayer(result, event.getPlayer(), areVisualsShown);
		if(event.getKiller() == null) {
			boolean isUsed = event.isOwnKill() && weapon != null && weapon != Weapon.POISON;
			// The killer may have left
			result.add(isUsed ? " killed themself" : event.isOwnKill() ? " died" : " was killed");
		}
		if(weapon == null) {
			return result;
		}
		result.add(event.isOwnKill() && weapon == Weapon.POISON ? " from " : " with ");
		if(!weapon.getArticle().isEmpty()) {
			result.add(weapon.getArticle() + " ");
		}
		if(areVisualsShown) {
			result.addWeapon(weapon, weapon.gun == null ? null : Function.getColorFromHex(config.getGun(weapon.gun).color.get()));
		}
		return result.add(weapon.getTitle());
	}

	private static void addPlayer(TextLine line, PlayerInfo player, boolean isColorShown) {
		if(isColorShown) {
			line.addSquare(new Color(player.getColor()));
		}
		line.add(player.getName());
	}
}
