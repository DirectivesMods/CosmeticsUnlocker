package cosmeticsunlocker.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import cosmeticsunlocker.Unlocker;
import org.polyfrost.polyplus.client.cosmetics.CosmeticCatalog;
import org.polyfrost.polyplus.client.gui.wardrobe.WardrobePreviewKt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Set;

@Mixin(value = WardrobePreviewKt.class, remap = false)
public abstract class WardrobePreviewKtMixin {

	@WrapOperation(
		method = "customPieces",
		at = @At(value = "INVOKE", target = "Lorg/polyfrost/polyplus/client/cosmetics/CosmeticCatalog;ownedCosmeticIds()Ljava/util/Set;")
	)
	private static Set<Integer> cosmeticsunlocker$colorOnlyOwned(CosmeticCatalog catalog, Operation<Set<Integer>> original) {
		return Unlocker.realOwnedCosmeticIds();
	}
}
