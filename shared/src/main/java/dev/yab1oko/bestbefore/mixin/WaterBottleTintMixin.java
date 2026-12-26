package dev.yab1oko.bestbefore.mixin;

import dev.yab1oko.bestbefore.BestBefore;
import dev.yab1oko.bestbefore.Rations;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemColors.class)
abstract class WaterBottleTintMixin {
    // Vanilla tints only layer 0 (potion_overlay). Keep the model and glass intact.
    @Inject(method="getColor", at=@At("RETURN"), cancellable=true)
    private void bestbefore$waterTint(ItemStack stack,int layer,CallbackInfoReturnable<Integer> cir){
        if(layer==0 && stack.is(Items.POTION) && Rations.tintableWater(stack))
            cir.setReturnValue(BestBefore.marked(stack) ? 0xff919653 : 0xff419de8);
    }
}
