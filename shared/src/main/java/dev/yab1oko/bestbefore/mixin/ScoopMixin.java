package dev.yab1oko.bestbefore.mixin;

import dev.yab1oko.bestbefore.HandMotion;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class ScoopMixin {
    @Inject(method="tick",at=@At("TAIL"))
    private void bestbefore$scoop(CallbackInfo ci){
        if((Object)this instanceof AbstractClientPlayer player)HandMotion.updateScoop(player);
    }
}
