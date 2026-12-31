package game;

import config.MatchConfig;

// Values of a gun for the player who holds it, with its accessories
public class GunDetails {
	public final int magazineSize;
	// In seconds
	public final double reloadTime;
	// Degrees added by each shot
	public final double recoil;

	public GunDetails(MatchConfig config, GunState state) {
		Gun gun = new Gun(config, state.type);
		gun.setState(state);
		this.magazineSize = gun.getMagazineSize();
		this.reloadTime = gun.getReloadTime();
		this.recoil = gun.getRecoil();
	}
}
