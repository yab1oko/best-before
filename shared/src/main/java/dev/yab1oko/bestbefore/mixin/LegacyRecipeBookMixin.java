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
        for (int i = 0; i < ids.size(); i++) {
            String id = ids.getString(i);
            if (!LegacyIds.isLegacy(id)) continue;
            if (result == ids) result = ids.copy();
            result.set(i, StringTag.valueOf(LegacyIds.current(id)));
        }
        return result;
    }
}
