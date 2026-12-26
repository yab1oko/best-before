package dev.yab1oko.bestbefore.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.yab1oko.bestbefore.Steeping;
import net.minecraft.client.renderer.blockentity.CampfireRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.Level;

@Mixin(CampfireRenderer.class)
abstract class UprightMealMixin {
    @ModifyArg(index=4,
        method="render(Lnet/minecraft/world/level/block/entity/CampfireBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
        at=@At(value="INVOKE", target="Lnet/minecraft/client/renderer/entity/ItemRenderer;renderStatic(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;IILcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/level/Level;I)V"))
    private PoseStack bestbefore$upright(ItemStack stack, ItemDisplayContext display, int light, int overlay,
                                          PoseStack pose, MultiBufferSource buffers, Level level, int seed) {
        if (!Steeping.onFire(stack)) return pose;
        // The campfire renders a flat food sprite. Undo that tilt inside its slot's push/pop.
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.mulPose(Axis.YP.rotationDegrees(-135));
        pose.translate(0,.526f,0);
        float scale = Steeping.largeTin(stack) ? 2.2f : 2.2f / 1.35f;
        pose.scale(scale,scale,scale);
        return pose;
    }
}
