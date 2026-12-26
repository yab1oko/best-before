package dev.yab1oko.bestbefore;

import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/** Read older saves without registering duplicate items. */
public final class LegacyIds {
    public static final String NAMESPACE = "tinandtide";
    private LegacyIds() {}

    private static final String PREFIX = NAMESPACE + ":";

    // Removed vessels are read as existing items, never registered as extra variants.
    static final Map<String,String> RETIRED = Map.of(
        "mug", "tin_medium", "mug_water", "tin_medium_water",
        "mug_tea", "open_tea_bag", "mug_coffee", "open_instant_coffee",
        "open_tea", "tin_medium_tea", "open_coffee", "tin_medium_coffee"
    );

    public static String currentItem(String id) {
        String key = current(id);
        if (key == null || !key.startsWith(Rations.ID + ":")) return key;
        String replacement = RETIRED.get(key.substring(Rations.ID.length() + 1));
        return replacement == null ? key : Rations.ID + ":" + replacement;
    }

    private static boolean isLegacy(String id) {
        return id != null && id.startsWith(PREFIX);
    }

    public static String current(String id) {
        return isLegacy(id) ? Rations.ID + ":" + id.substring(PREFIX.length()) : id;
    }

    static ResourceLocation old(String path) {
        return new ResourceLocation(NAMESPACE, path);
    }

    static void migrateThirst(CompoundTag data) {
        move(data, ".water");
        move(data, ".timer");
    }

    private static void move(CompoundTag data, String suffix) {
        String old = NAMESPACE + suffix, current = Rations.ID + suffix;
        if (data.contains(old)) {
            if (!data.contains(current)) data.putInt(current, data.getInt(old));
            data.remove(old);
        }
    }
}
