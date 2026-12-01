package cosmeticsunlocker.mixin;

import org.polyfrost.polyplus.client.cosmetics.CosmeticCatalog;
import org.polyfrost.polyplus.client.network.http.responses.BodySlot;
import org.polyfrost.polyplus.client.network.http.responses.CosmeticDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Mixin(value = CosmeticCatalog.class, remap = false)
public interface CosmeticCatalogAccessor {

	@Accessor("ownedCosmeticIds")
	static Set<Integer> getOwnedCosmeticIds() {
		throw new AssertionError();
	}

	@Accessor("ownedEmoteIds")
	static Set<Integer> getOwnedEmoteIds() {
		throw new AssertionError();
	}

	@Accessor("cosmeticDefinitions")
	static ConcurrentHashMap<Integer, CosmeticDefinition> getCosmeticDefinitions() {
		throw new AssertionError();
	}

	@Accessor("emoteDefinitions")
	static ConcurrentHashMap<Integer, CosmeticDefinition> getEmoteDefinitions() {
		throw new AssertionError();
	}

	@Accessor("localDefinitions")
	static ConcurrentHashMap<Integer, CosmeticDefinition> getLocalDefinitions() {
		throw new AssertionError();
	}

	@Accessor("localSlots")
	static ConcurrentHashMap<BodySlot, Integer> getLocalSlots() {
		throw new AssertionError();
	}
}
