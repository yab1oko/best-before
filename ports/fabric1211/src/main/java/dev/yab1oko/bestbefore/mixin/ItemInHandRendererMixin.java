package dev.yab1oko.bestbefore.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.yab1oko.bestbefore.HandMotion;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class ItemInHandRendererMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void renderMotion(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand,
                              float swing, ItemStack stack, float equip, PoseStack pose, MultiBufferSource buffers,
                              int light, CallbackInfo ci) {
        if (HandMotion.render(player, partial, hand, swing, stack, equip, pose, buffers, light)) ci.cancel();
    }
}
