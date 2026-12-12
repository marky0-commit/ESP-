package esp;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityTypes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class EspFilters {
	private static final BlockEntityType<?>[] CONTAINER_TYPES = {
		BlockEntityTypes.CHEST,
		BlockEntityTypes.TRAPPED_CHEST,
		BlockEntityTypes.BARREL,
		BlockEntityTypes.SHULKER_BOX,
		BlockEntityTypes.HOPPER,
		BlockEntityTypes.DISPENSER,
		BlockEntityTypes.DROPPER,
		BlockEntityTypes.FURNACE,
		BlockEntityTypes.SMOKER,
		BlockEntityTypes.BLAST_FURNACE,
		BlockEntityTypes.BREWING_STAND,
		BlockEntityTypes.CRAFTER,
		BlockEntityTypes.CHISELED_BOOKSHELF,
		BlockEntityTypes.SHELF,
		BlockEntityTypes.DECORATED_POT
	};

	private EspFilters() {
	}

	public static List<Entry> mobs() {
		List<Entry> entries = new ArrayList<>();
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
			// getBaseClass() is Entity for every type in 26.3, so category is the mob test.
			if (type.getCategory() == MobCategory.MISC) continue;
			Identifier id = EntityType.getKey(type);
			if (id == null) continue;
			entries.add(new Entry(id.toString(), type.getDescription().getString()));
		}
		entries.sort(Comparator.comparing(Entry::label, String.CASE_INSENSITIVE_ORDER));
		return entries;
	}

	public static List<Entry> containers() {
		List<Entry> entries = new ArrayList<>();
		for (BlockEntityType<?> type : CONTAINER_TYPES) {
			Identifier id = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);
			if (id == null) continue;
			entries.add(new Entry(id.toString(), pretty(id.getPath())));
		}
		entries.sort(Comparator.comparing(Entry::label, String.CASE_INSENSITIVE_ORDER));
		return entries;
	}

	private static String pretty(String path) {
		StringBuilder result = new StringBuilder();
		boolean capitalize = true;
		for (char character : path.toCharArray()) {
			if (character == '_') {
				result.append(' ');
				capitalize = true;
			} else {
				result.append(capitalize ? Character.toUpperCase(character) : character);
				capitalize = false;
			}
		}
		return result.toString();
	}

	public record Entry(String id, String label) {
	}
}
