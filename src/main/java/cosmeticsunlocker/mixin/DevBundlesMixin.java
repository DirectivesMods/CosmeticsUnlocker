package cosmeticsunlocker.mixin;

import cosmeticsunlocker.Unlocker;
import org.polyfrost.polyplus.client.cosmetics.CosmeticSync;
import org.polyfrost.polyplus.client.cosmetics.DevBundles;
import org.polyfrost.polyplus.client.emotes.duo.DuoEmotes;
import org.polyfrost.polyplus.client.network.http.responses.EmoteAnchor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = DevBundles.class, remap = false)
public abstract class DevBundlesMixin {

	@Inject(method = "playEmote", at = @At("HEAD"), cancellable = true)
	private void cosmeticsunlocker$playUnownedEmoteLocally(int emoteId, EmoteAnchor anchor, CallbackInfoReturnable<Boolean> cir) {
		if (!Unlocker.unlocksEmote(emoteId)) return;
		DuoEmotes.INSTANCE.stopBeforeLocalPlay();
		CosmeticSync.INSTANCE.playLocalDevEmote$org_polyfrost_polyplus(emoteId, anchor);
		cir.setReturnValue(true);
	}
}
