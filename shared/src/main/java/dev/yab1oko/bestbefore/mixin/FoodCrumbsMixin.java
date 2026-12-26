package dev.yab1oko.bestbefore.mixin;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
abstract class FoodCrumbsMixin {
    // Limit the vanilla burst so the moving hands and bite marks stay visible.
    @ModifyVariable(method="spawnItemParticles",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private int bestbefore$crumbs(int count,ItemStack stack,int original) {
        var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
        if(!id.getNamespace().equals("bestbefore"))return count;
        // Third-person bites already carry a piece of food. A whole atlas particle
        // covers the player's face and is larger than the portion in the hand.
        var mc=net.minecraft.client.Minecraft.getInstance();
        if((Object)this!=mc.player || !mc.options.getCameraType().isFirstPerson())return 0;
        if(id.getPath().startsWith("open_can_") || id.getPath().startsWith("hot_can_") || dev.yab1oko.bestbefore.Provisions.carton(id.getPath()))return 0;
        return Math.min(count,1);
    }
}
