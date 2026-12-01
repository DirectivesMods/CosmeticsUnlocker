package cosmeticsunlocker;

import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.annotations.MasterToggle;

public final class CosmeticsUnlockerConfig extends Config {

	@MasterToggle
	public static boolean enabled = true;

	public CosmeticsUnlockerConfig() {
		super("cosmeticsunlocker.json", "Cosmetics Unlocker", Category.VISUALS);
	}
}
