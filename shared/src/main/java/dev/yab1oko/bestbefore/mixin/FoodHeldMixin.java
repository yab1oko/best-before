package dev.yab1oko.bestbefore.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.yab1oko.bestbefore.HandMotion;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class FoodHeldMixin {
    @Inject(method="renderItem",at=@At("HEAD"),cancellable=true)
    private void bestbefore$held(LivingEntity entity, ItemStack stack, ItemDisplayContext context,
            boolean left, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if(entity instanceof AbstractClientPlayer p && HandMotion.third(p,stack,context,left,pose,buffers,light))ci.cancel();
    }
}
