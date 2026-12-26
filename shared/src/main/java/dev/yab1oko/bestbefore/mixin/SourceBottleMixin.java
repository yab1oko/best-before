package dev.yab1oko.bestbefore.mixin;

import dev.yab1oko.bestbefore.BestBefore;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ClipContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BottleItem.class)
abstract class SourceBottleMixin extends Item {
    private SourceBottleMixin(Properties p){super(p);}
    @Inject(method="turnBottleIntoItem",at=@At("HEAD"))
    private void bestbefore$source(ItemStack empty, Player player, ItemStack filled,CallbackInfoReturnable<ItemStack> cir){
        if(empty.is(Items.GLASS_BOTTLE) && filled.is(Items.POTION))
            BestBefore.markWater(filled,player,getPlayerPOVHitResult(player.level(),player,ClipContext.Fluid.SOURCE_ONLY).getBlockPos());
    }
}
