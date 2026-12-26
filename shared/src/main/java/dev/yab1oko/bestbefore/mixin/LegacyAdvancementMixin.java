package dev.yab1oko.bestbefore.mixin;

import dev.yab1oko.bestbefore.LegacyIds;
import dev.yab1oko.bestbefore.Rations;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ServerAdvancementManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ServerAdvancementManager.class)
abstract class LegacyAdvancementMixin {
    @ModifyVariable(method = "getAdvancement", at = @At("HEAD"), argsOnly = true)
    private ResourceLocation bestbefore$progress(ResourceLocation id) {
        if (id == null || !LegacyIds.NAMESPACE.equals(id.getNamespace()) || !id.getPath().startsWith("recipes/")) return id;
        return new ResourceLocation(Rations.ID, id.getPath());
    }
}
