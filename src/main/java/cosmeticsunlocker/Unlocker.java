package cosmeticsunlocker;

import cosmeticsunlocker.mixin.CosmeticCatalogAccessor;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.polyfrost.polyplus.client.cosmetics.CosmeticCatalog;
import org.polyfrost.polyplus.client.cosmetics.CosmeticSync;
import org.polyfrost.polyplus.client.network.http.responses.BodySlot;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

public final class Unlocker {

	private static final Logger LOGGER = LogManager.getLogger("Cosmetics Unlocker");
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("cosmeticsunlocker-equipped.properties");
	private static final Object LOCK = new Object();

	private static Map<BodySlot, Integer> saved = load();
	private static boolean applied;
	private static boolean applying;

	private Unlocker() {
	}

	public static boolean active() {
		return CosmeticsUnlockerConfig.enabled;
	}

	public static boolean unlocking() {
		return active() && CosmeticCatalog.INSTANCE.isOwnershipListed();
	}

	public static Set<Integer> realOwnedCosmeticIds() {
		return CosmeticCatalogAccessor.getOwnedCosmeticIds();
	}

	public static Set<Integer> realOwnedIds() {
		Set<Integer> owned = new HashSet<>(CosmeticCatalogAccessor.getOwnedCosmeticIds());
		owned.addAll(CosmeticCatalogAccessor.getOwnedEmoteIds());
		return owned;
	}

	public static Set<Integer> withAllCosmetics(Set<Integer> owned) {
		return union(owned, CosmeticCatalogAccessor.getCosmeticDefinitions().keySet());
	}

	public static Set<Integer> withAllEmotes(Set<Integer> owned) {
		return union(owned, CosmeticCatalogAccessor.getEmoteDefinitions().keySet());
	}

	private static Set<Integer> union(Set<Integer> owned, Set<Integer> catalog) {
		if (owned.containsAll(catalog)) return owned;
		Set<Integer> all = new HashSet<>(owned);
		all.addAll(catalog);
		return all;
	}

	public static boolean unlocksCosmetic(int id) {
		return unlocking()
			&& CosmeticCatalogAccessor.getCosmeticDefinitions().containsKey(id)
			&& !CosmeticCatalogAccessor.getOwnedCosmeticIds().contains(id);
	}

	public static boolean unlocksEmote(int id) {
		return unlocking()
			&& CosmeticCatalogAccessor.getEmoteDefinitions().containsKey(id)
			&& !CosmeticCatalogAccessor.getOwnedEmoteIds().contains(id);
	}

	public static boolean wornLocally(int id) {
		return active() && (unlocksCosmetic(id) || CosmeticCatalogAccessor.getLocalSlots().containsValue(id));
	}

	public static void tick() {
		boolean changed;
		synchronized (LOCK) {
			boolean wanted = active();
			if (wanted != applied) {
				applying = true;
				try {
					if (wanted) restore();
					else remove();
				} finally {
					applying = false;
				}
				applied = wanted;
				changed = true;
			} else {
				changed = applied && unlocking() && dropBought();
			}
		}
		if (changed) CosmeticSync.INSTANCE.applyLocalActiveFromCatalog();
	}

	private static void restore() {
		Map<BodySlot, Integer> slots = CosmeticCatalogAccessor.getLocalSlots();
		Map<Integer, ?> dev = CosmeticCatalogAccessor.getLocalDefinitions();
		Set<Integer> owned = unlocking() ? realOwnedCosmeticIds() : Set.of();
		for (Map.Entry<BodySlot, Integer> entry : saved.entrySet()) {
			Integer held = slots.get(entry.getKey());
			if (held != null && dev.containsKey(held)) continue;
			if (owned.contains(entry.getValue())) continue;
			CosmeticCatalog.INSTANCE.setLocalSlot(entry.getKey(), entry.getValue());
		}
	}

	private static void remove() {
		Map<BodySlot, Integer> slots = CosmeticCatalogAccessor.getLocalSlots();
		for (Map.Entry<BodySlot, Integer> entry : saved.entrySet()) {
			if (entry.getValue().equals(slots.get(entry.getKey()))) {
				CosmeticCatalog.INSTANCE.setLocalSlot(entry.getKey(), null);
			}
		}
	}

	private static boolean dropBought() {
		Set<Integer> owned = realOwnedCosmeticIds();
		List<BodySlot> bought = null;
		for (Map.Entry<BodySlot, Integer> entry : saved.entrySet()) {
			if (!owned.contains(entry.getValue())) continue;
			if (bought == null) bought = new ArrayList<>();
			bought.add(entry.getKey());
		}
		if (bought == null) return false;
		Map<BodySlot, Integer> slots = CosmeticCatalogAccessor.getLocalSlots();
		Map<BodySlot, Integer> next = new EnumMap<>(saved);
		applying = true;
		try {
			for (BodySlot slot : bought) {
				if (next.remove(slot).equals(slots.get(slot))) CosmeticCatalog.INSTANCE.setLocalSlot(slot, null);
			}
		} finally {
			applying = false;
		}
		saved = next;
		save(next);
		return true;
	}

	public static void onLocalSlotsChanged() {
		synchronized (LOCK) {
			if (applying || !applied) return;
			Map<BodySlot, Integer> slots = CosmeticCatalogAccessor.getLocalSlots();
			Map<Integer, ?> dev = CosmeticCatalogAccessor.getLocalDefinitions();
			Map<BodySlot, Integer> next = new EnumMap<>(BodySlot.class);
			for (BodySlot slot : BodySlot.values()) {
				Integer id = slots.get(slot);
				if (id == null) continue;
				if (!dev.containsKey(id)) {
					next.put(slot, id);
				} else if (saved.containsKey(slot)) {
					next.put(slot, saved.get(slot));
				}
			}
			if (next.equals(saved)) return;
			saved = next;
			save(next);
		}
	}

	public static void onLocalCleared() {
		synchronized (LOCK) {
			applied = false;
		}
	}

	private static Map<BodySlot, Integer> load() {
		Map<BodySlot, Integer> slots = new EnumMap<>(BodySlot.class);
		if (!Files.isRegularFile(FILE)) return slots;
		Properties properties = new Properties();
		try (Reader reader = Files.newBufferedReader(FILE)) {
			properties.load(reader);
		} catch (IOException | IllegalArgumentException e) {
			LOGGER.warn("Couldn't read {}", FILE, e);
			return slots;
		}
		for (BodySlot slot : BodySlot.values()) {
			if (slot == BodySlot.Unknown) continue;
			String value = properties.getProperty(slot.getSerializedName());
			if (value == null) continue;
			try {
				slots.put(slot, Integer.parseInt(value.trim()));
			} catch (NumberFormatException e) {
				LOGGER.warn("Ignoring {}={} in {}", slot.getSerializedName(), value, FILE);
			}
		}
		return slots;
	}

	private static void save(Map<BodySlot, Integer> slots) {
		Properties properties = new Properties();
		for (Map.Entry<BodySlot, Integer> entry : slots.entrySet()) {
			properties.setProperty(entry.getKey().getSerializedName(), entry.getValue().toString());
		}
		Path temp = FILE.resolveSibling(FILE.getFileName() + ".tmp");
		try {
			try (Writer writer = Files.newBufferedWriter(temp)) {
				properties.store(writer, "Cosmetics equipped through Cosmetics Unlocker (slot=cosmetic id)");
			}
			try {
				Files.move(temp, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(temp, FILE, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			LOGGER.warn("Couldn't save {}", FILE, e);
		}
	}
}
