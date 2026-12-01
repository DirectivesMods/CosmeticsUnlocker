package cosmeticsunlocker.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import cosmeticsunlocker.Unlocker;
import org.polyfrost.polyplus.client.cosmetics.CosmeticCatalog;
import org.polyfrost.polyplus.client.cosmetics.CosmeticSync;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Set;

@Mixin(value = CosmeticSync.class, remap = false)
public abstract class CosmeticSyncMixin {

	@WrapOperation(
		method = "trimAssets",
		at = @At(value = "INVOKE", target = "Lorg/polyfrost/polyplus/client/cosmetics/CosmeticCatalog;ownedIds()Ljava/util/Set;")
	)
	private Set<Integer> cosmeticsunlocker$trimByRealOwnership(CosmeticCatalog catalog, Operation<Set<Integer>> original) {
		return Unlocker.realOwnedIds();
	}
}
