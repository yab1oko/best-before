package dev.yab1oko.bestbefore.mixin;

import dev.yab1oko.bestbefore.HandMotion;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
abstract class FoodPoseMixin {
    @Inject(method="setupAnim",at=@At("TAIL"))
    private void bestbefore$pose(LivingEntity entity,float swing,float amount,float age,float yaw,float pitch,CallbackInfo ci) {
        if(entity instanceof AbstractClientPlayer player)
            HandMotion.posePlayer((PlayerModel<?>)(Object)this, player,age-player.tickCount);
    }
}
