package dev.yab1oko.bestbefore;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;

public final class Hud implements ClientModInitializer {

    @Override public void onInitializeClient() {
        HudRenderCallback.EVENT.register((g, timer) -> {
            var mc = Minecraft.getInstance();
            var player = mc.player;
            if (mc.options.hideGui || mc.player==null || Rations.visibleWater(mc.player)>20 || player.isCreative() || player.isSpectator()) return;
            int y = g.guiHeight() - 49;
            y+=Settings.INSTANCE.hudY;
            if (Thirst.moves()) y -= 10;
            if (player.isUnderWater() || player.getAirSupply() < player.getMaxAirSupply()) y -= 10;
            ThirstHud.draw(g,mc.player,y);
        });
    }
}
