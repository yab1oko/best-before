package dev.yab1oko.bestbefore;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/** Called by the loader-specific HUD hooks after choosing a free row. */
final class ThirstHud {
    private static final ResourceLocation DROPS = new ResourceLocation(Rations.ID,"textures/gui/drops.png");

    static void draw(GuiGraphics gui, Player player, int y) {
        int water = Rations.visibleWater(player);
        int row = player.hasEffect(Rations.dysentery()) ? 9 : 0;
        int right = gui.guiWidth()/2 + 82 + Settings.INSTANCE.hudX;
        for (int i=0; i<10; i++) {
            int fill = Math.min(2, Math.max(0, water - 2*i));
            gui.blit(DROPS, right - 8*i, y, fill*9, row, 9, 9, 27, 18);
        }
    }

    private ThirstHud() {}
}
