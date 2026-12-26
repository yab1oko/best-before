package dev.yab1oko.bestbefore.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.yab1oko.bestbefore.HandMotion;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
abstract class DroppedSteamMixin {
    @Inject(method="render(Lnet/minecraft/world/entity/item/ItemEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at=@At("TAIL"))
    private void bestbefore$steam(ItemEntity entity, float yaw, float partial, PoseStack pose,
                                  MultiBufferSource buffers, int light, CallbackInfo ci) {
        HandMotion.droppedSteam(entity,partial,pose,buffers,light);
    }
}
