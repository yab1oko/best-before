package dev.yab1oko.bestbefore;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid=Rations.ID, bus=EventBusSubscriber.Bus.MOD, value=Dist.CLIENT)
public final class Hud {

    @SubscribeEvent public static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.FOOD_LEVEL, ResourceLocation.fromNamespaceAndPath(Rations.ID, "thirst"), (g,delta) -> {
            var mc=Minecraft.getInstance();
            if (mc.options.hideGui || mc.player==null || Rations.visibleWater(mc.player)>20 || mc.gameMode == null || !mc.gameMode.canHurtPlayer()) return;
            int y=g.guiHeight()-mc.gui.rightHeight;
            y+=Settings.INSTANCE.hudY;
            if (Thirst.moves()) y -= 10;
            mc.gui.rightHeight+=10;
            ThirstHud.draw(g,mc.player,y);
        });
    }

    @EventBusSubscriber(modid=Rations.ID, value=Dist.CLIENT)
    public static final class Hands {
        @SubscribeEvent public static void render(RenderHandEvent e) {
            var player = Minecraft.getInstance().player;
            if (player != null && HandMotion.render(player, e.getPartialTick(), e.getHand(), e.getSwingProgress(),
                    e.getItemStack(), e.getEquipProgress(), e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight())) {
                e.setCanceled(true);
            }
        }
    }
}
