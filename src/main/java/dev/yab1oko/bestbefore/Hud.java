package dev.yab1oko.bestbefore;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=Rations.ID, bus=Mod.EventBusSubscriber.Bus.MOD, value=Dist.CLIENT)
public final class Hud {
    @SubscribeEvent public static void register(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.FOOD_LEVEL.id(),"thirst",(gui,g,partial,w,h) -> {
            var mc=Minecraft.getInstance();
            if (mc.options.hideGui || mc.player==null || Rations.visibleWater(mc.player)>20 || !gui.shouldDrawSurvivalElements()) return;
            int y=h-gui.rightHeight;
            y+=Settings.INSTANCE.hudY;
            if (Thirst.moves()) y -= 10;
            gui.rightHeight+=10;
            ThirstHud.draw(g,mc.player,y);
        });
    }
}
