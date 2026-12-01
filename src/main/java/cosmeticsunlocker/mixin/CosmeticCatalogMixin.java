package cosmeticsunlocker.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import cosmeticsunlocker.Unlocker;
import org.polyfrost.polyplus.client.cosmetics.CosmeticCatalog;
import org.polyfrost.polyplus.client.cosmetics.CosmeticGroupView;
import org.polyfrost.polyplus.client.network.http.responses.BodySlot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Mixin(value = CosmeticCatalog.class, remap = false)
public abstract class CosmeticCatalogMixin {

	@Shadow @Final private static ConcurrentHashMap<BodySlot, Integer> localSlots;
	@Shadow private static Integer selectedEmoteId;

	@Shadow
	private void overlayLocal() {
	}

	@Shadow
	public abstract List<CosmeticGroupView> cosmeticGroupViews();

	@Inject(method = "ownedIds", at = @At("RETURN"), cancellable = true)
	private void cosmeticsunlocker$ownEverything(CallbackInfoReturnable<Set<Integer>> cir) {
		if (Unlocker.unlocking()) cir.setReturnValue(Unlocker.withAllEmotes(Unlocker.withAllCosmetics(cir.getReturnValue())));
	}

	@Inject(method = "ownedCosmeticIds", at = @At("RETURN"), cancellable = true)
	private void cosmeticsunlocker$ownEveryCosmetic(CallbackInfoReturnable<Set<Integer>> cir) {
		if (Unlocker.unlocking()) cir.setReturnValue(Unlocker.withAllCosmetics(cir.getReturnValue()));
	}

	@Inject(method = "ownedEmoteIds", at = @At("RETURN"), cancellable = true)
	private void cosmeticsunlocker$ownEveryEmote(CallbackInfoReturnable<Set<Integer>> cir) {
		if (Unlocker.unlocking()) cir.setReturnValue(Unlocker.withAllEmotes(cir.getReturnValue()));
	}

	@Inject(method = "ownedCosmeticGroups", at = @At("RETURN"), cancellable = true)
	private void cosmeticsunlocker$ownEveryGroup(CallbackInfoReturnable<List<CosmeticGroupView>> cir) {
		if (Unlocker.unlocking()) cir.setReturnValue(cosmeticGroupViews());
	}

	@Inject(method = "isLocal", at = @At("RETURN"), cancellable = true)
	private void cosmeticsunlocker$equipUnownedLocally(int cosmeticId, CallbackInfoReturnable<Boolean> cir) {
		if (!cir.getReturnValueZ() && Unlocker.unlocksCosmetic(cosmeticId)) cir.setReturnValue(true);
	}

	@WrapOperation(
		method = "applyRemoteEquipped(Ljava/util/UUID;Ljava/util/Map;)V",
		at = @At(value = "INVOKE", target = "Ljava/util/concurrent/ConcurrentHashMap;containsKey(Ljava/lang/Object;)Z")
	)
	private boolean cosmeticsunlocker$keepServerItemUnderUnlocked(ConcurrentHashMap<?, ?> localDefinitions, Object cosmeticId, Operation<Boolean> original) {
		return original.call(localDefinitions, cosmeticId) || cosmeticId instanceof Integer id && Unlocker.wornLocally(id);
	}

	@Inject(method = "applyLocal", at = @At("RETURN"))
	private void cosmeticsunlocker$overlayUnlockedSlots(CallbackInfo ci) {
		if (Unlocker.active() && !localSlots.isEmpty()) overlayLocal();
	}

	@Inject(method = "setLocalSlot", at = @At("RETURN"))
	private void cosmeticsunlocker$saveUnlockedSlots(CallbackInfo ci) {
		Unlocker.onLocalSlotsChanged();
	}

	@Inject(method = "clearLocal", at = @At("RETURN"))
	private void cosmeticsunlocker$reapplyAfterDevBundleClear(CallbackInfoReturnable<Integer> cir) {
		if (cir.getReturnValueI() > 0) Unlocker.onLocalCleared();
	}

	@Inject(method = "setSelectedEmote", at = @At("HEAD"), cancellable = true)
	private void cosmeticsunlocker$selectUnownedEmote(Integer emoteId, CallbackInfo ci) {
		if (emoteId == null || !Unlocker.unlocksEmote(emoteId)) return;
		selectedEmoteId = emoteId;
		ci.cancel();
	}
}
