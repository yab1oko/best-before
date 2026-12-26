package dev.yab1oko.bestbefore;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=Rations.ID, value=Dist.CLIENT)
public final class Hands {
    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.HIGHEST) public static void render(RenderHandEvent e) {
        if (HandMotion.render(Minecraft.getInstance().player,e.getPartialTick(),e.getHand(),
            e.getSwingProgress(),e.getItemStack(),e.getEquipProgress(),e.getPoseStack(),
            e.getMultiBufferSource(),e.getPackedLight())) e.setCanceled(true);
    }
}
