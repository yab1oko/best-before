package dev.yab1oko.bestbefore.mixin;

import dev.yab1oko.bestbefore.LegacyIds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Fabric 1.20 lacks registry aliases. Forge can also load stacks from outside a remapped world.
 * CTS stores manually selected item IDs as plain strings inside a tag slip. */
@Mixin(ItemStack.class)
abstract class LegacyStackMixin {
    @ModifyVariable(method = "of", at = @At("HEAD"), argsOnly = true)
    private static CompoundTag bestbefore$readLegacyStack(CompoundTag stack) {
        String id = stack.getString("id");
        String current = LegacyIds.currentItem(id);
        if (!id.equals(current)) {
            CompoundTag copy = stack.copy();
            copy.putString("id", current);
            return copy;
        }
        if (!id.equals("cts:tag_slip")) return stack;
        ListTag picks = stack.getCompound("tag").getList("Pick", Tag.TAG_STRING);
        CompoundTag result = stack;
        for (int i = 0; i < picks.size(); i++) {
            String key = picks.getString(i);
            String updated = LegacyIds.currentItem(key);
            if (key.equals(updated)) continue;
            if (result == stack) result = stack.copy();
            result.getCompound("tag").getList("Pick", Tag.TAG_STRING).set(i,
                StringTag.valueOf(updated));
        }
        return result;
    }
}
