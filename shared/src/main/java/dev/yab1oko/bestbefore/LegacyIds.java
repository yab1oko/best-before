package dev.yab1oko.bestbefore;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/** Read pre-0.12 saves without registering duplicate items. */
public final class LegacyIds {
    public static final String NAMESPACE = "tinandtide";
    private LegacyIds() {}

    private static final String PREFIX = NAMESPACE + ":";

    public static boolean isLegacy(String id) {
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
