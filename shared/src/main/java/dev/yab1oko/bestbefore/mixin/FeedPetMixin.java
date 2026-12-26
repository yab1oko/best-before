package dev.yab1oko.bestbefore.mixin;

import dev.yab1oko.bestbefore.PetMeal;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class FeedPetMixin {
    // Feed the pet before vanilla handles the owner's sit/stand command.
    @Inject(method="interactOn", at=@At("HEAD"), cancellable=true)
    private void bestbefore$feedPet(Entity target, InteractionHand hand, CallbackInfoReturnable<InteractionResult> ci){
        Player player=(Player)(Object)this;
        if(PetMeal.feed(player,target,hand))ci.setReturnValue(InteractionResult.sidedSuccess(player.level().isClientSide));
    }
}
