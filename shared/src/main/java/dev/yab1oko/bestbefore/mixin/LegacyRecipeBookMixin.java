package dev.yab1oko.bestbefore.mixin;

import dev.yab1oko.bestbefore.LegacyIds;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.stats.ServerRecipeBook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ServerRecipeBook.class)
abstract class LegacyRecipeBookMixin {
    @ModifyVariable(method = "loadRecipes", at = @At("HEAD"), argsOnly = true)
    private ListTag bestbefore$recipes(ListTag ids) {
        ListTag result = ids;
        for (int i = ids.size() - 1; i >= 0; i--) {
            String id = ids.getString(i);
            String current = LegacyIds.current(id);
            if (current.equals("bestbefore:mug") || current.equals("bestbefore:mug_tea")
                    || current.equals("bestbefore:mug_coffee")) {
                if (result == ids) result = ids.copy();
                result.remove(i);
                continue;
            }
            if (current.equals(id)) continue;
            if (result == ids) result = ids.copy();
            result.set(i, StringTag.valueOf(current));
        }
        return result;
    }
}
