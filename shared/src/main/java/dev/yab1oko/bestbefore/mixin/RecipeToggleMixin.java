package dev.yab1oko.bestbefore.mixin;

import com.google.gson.JsonElement;
import dev.yab1oko.bestbefore.BestBefore;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import java.util.*;

@Mixin(RecipeManager.class)
abstract class RecipeToggleMixin {
    @ModifyVariable(method="apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at=@At("HEAD"),argsOnly=true)
    private Map<ResourceLocation,JsonElement> bestbefore$filter(Map<ResourceLocation,JsonElement> recipes){
        if(recipes.keySet().stream().noneMatch(BestBefore::disabled))return recipes;
        var copy=new LinkedHashMap<>(recipes);
        copy.keySet().removeIf(BestBefore::disabled);
        return copy;
    }
}
