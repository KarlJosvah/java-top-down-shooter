package sound;

import config.GunType;
import config.ThrowableType;

// Names of all the sounds of the game. How each one is made is only known by Sounds.
public enum Sound {
	// A line of a menu is selected or chosen
	MENU(Group.INTERFACE),
	// The player hit someone, and killed someone
	HIT(Group.INTERFACE),
	KILL(Group.INTERFACE),
	PICKUP(Group.INTERFACE),

	// One for each gun, with the same name: see getShot
	SHOT_PISTOL(Group.GUNS),
	SHOT_ASSAULT_RIFLE(Group.GUNS),
	SHOT_SMG(Group.GUNS),
	SHOT_MARKSMAN_RIFLE(Group.GUNS),
	SHOT_SNIPER(Group.GUNS),
	SHOT_SHOTGUN(Group.GUNS),
	SHOT_MACHINE_GUN(Group.GUNS),

	BLAST(Group.BLASTS),
	BLAST_FLASHBANG(Group.BLASTS),

	BREAK(Group.ACTIONS),
	DODGE(Group.ACTIONS),
	RELOAD(Group.ACTIONS),
	SWITCH(Group.ACTIONS),
	STEP(Group.ACTIONS),
	THROW(Group.ACTIONS),
	// The player is hit, and dies
	HURT(Group.ACTIONS),
	DEATH(Group.ACTIONS),

	// High-pitched, for those who are blinded by a flashbang
	FLASHBANG(Group.FLASHBANG);

	// Those of a group have the same volume in the settings
	enum Group {
		GUNS, BLASTS, ACTIONS, INTERFACE, FLASHBANG
	}

	final Group group;

	private Sound(Group group) {
		this.group = group;
	}

	public static Sound getShot(GunType type) {
		return Sound.valueOf("SHOT_" + type.name());
	}

	public static Sound getBlast(ThrowableType type) {
		return type == ThrowableType.FLASHBANG ? Sound.BLAST_FLASHBANG : Sound.BLAST;
	}
}
