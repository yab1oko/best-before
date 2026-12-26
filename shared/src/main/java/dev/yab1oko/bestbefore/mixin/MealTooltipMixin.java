package dev.yab1oko.bestbefore.mixin;

import dev.yab1oko.bestbefore.Steeping;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
abstract class MealTooltipMixin {
    @Inject(method="getTooltipLines", at=@At("RETURN"))
    private void bestbefore$status(CallbackInfoReturnable<List<Component>> cir) {
        ItemStack stack = (ItemStack)(Object)this;
        var text = Steeping.status(stack, Minecraft.getInstance().level);
        if (text != null) cir.getReturnValue().add(text.copy().withStyle(ChatFormatting.GOLD));
    }
}
