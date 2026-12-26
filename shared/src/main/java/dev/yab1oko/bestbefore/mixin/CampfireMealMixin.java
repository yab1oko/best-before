package dev.yab1oko.bestbefore.mixin;

import dev.yab1oko.bestbefore.Steeping;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.Optional;

@Mixin(CampfireBlockEntity.class)
abstract class CampfireMealMixin {
    @Shadow @Final private int[] cookingProgress;
    @Shadow @Final private int[] cookingTime;

    @Inject(method="getCookableRecipe", at=@At("HEAD"), cancellable=true)
    private void bestbefore$alreadyHot(ItemStack stack, CallbackInfoReturnable<Optional<?>> cir) {
        Level level=((CampfireBlockEntity)(Object)this).getLevel();
        if (level != null && Steeping.warmth(stack,level)>0) cir.setReturnValue(Optional.empty());
    }

    // The second ItemStack is the assembled result, just before vanilla drops it.
    @ModifyVariable(method="cookTick", at=@At("STORE"), ordinal=1)
    private static ItemStack bestbefore$heated(ItemStack result, Level level, BlockPos pos,
                                                BlockState state, CampfireBlockEntity fire) {
        CampfireMealMixin access = (CampfireMealMixin)(Object)fire;
        return Steeping.campfire(result, level, fire.getItems(), access.cookingProgress, access.cookingTime);
    }
}
