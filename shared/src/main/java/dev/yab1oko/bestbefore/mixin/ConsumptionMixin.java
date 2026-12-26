package dev.yab1oko.bestbefore.mixin;

import dev.yab1oko.bestbefore.BestBefore;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
abstract class ConsumptionMixin {
    @Inject(method="getHoverName",at=@At("HEAD"),cancellable=true)
    private void bestbefore$waterName(CallbackInfoReturnable<net.minecraft.network.chat.Component> cir){
        var stack=(ItemStack)(Object)this;
        if(stack.is(Items.POTION) && BestBefore.marked(stack))
            cir.setReturnValue(net.minecraft.network.chat.Component.translatable("item.bestbefore.raw_vanilla_water"));
    }
    @Inject(method="use",at=@At("HEAD"),cancellable=true)
    private void bestbefore$use(Level level,Player player,InteractionHand hand,CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir){
        var stack=(ItemStack)(Object)this;
        if(BestBefore.custom(stack))cir.setReturnValue(ItemUtils.startUsingInstantly(level,player,hand));
        else if(BestBefore.filter(stack,player))cir.setReturnValue(InteractionResultHolder.sidedSuccess(stack,level.isClientSide));
    }
    @Inject(method="getUseAnimation",at=@At("HEAD"),cancellable=true)
    private void bestbefore$animation(CallbackInfoReturnable<UseAnim> cir){
        if(BestBefore.custom((ItemStack)(Object)this))cir.setReturnValue(UseAnim.DRINK);
    }
    @Inject(method="getUseDuration",at=@At("HEAD"),cancellable=true)
    private void bestbefore$duration(CallbackInfoReturnable<Integer> cir){
        if(BestBefore.custom((ItemStack)(Object)this))cir.setReturnValue(32);
    }
    @Inject(method="finishUsingItem",at=@At("HEAD"),cancellable=true)
    private void bestbefore$consume(Level level,LivingEntity entity,CallbackInfoReturnable<ItemStack> cir){
        var stack=(ItemStack)(Object)this;
        if(BestBefore.custom(stack))cir.setReturnValue(BestBefore.consume(stack,entity));
        else if(entity instanceof ServerPlayer player)BestBefore.onConsumed(stack,player);
    }
}
