package cosmeticsunlocker;

import net.fabricmc.api.ClientModInitializer;

public final class CosmeticsUnlocker implements ClientModInitializer {

	@Override
	public void onInitializeClient() {
		new CosmeticsUnlockerConfig().preload();
	}
}
