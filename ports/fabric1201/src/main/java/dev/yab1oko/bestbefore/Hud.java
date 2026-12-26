package dev.yab1oko.bestbefore;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

public final class Hud implements ClientModInitializer {

    @Override public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(Rations.SYNC, (client,handler,buf,sender) -> {
            int value = buf.readUnsignedByte();
            client.execute(() -> Rations.displayWater = value);
        });
        HudRenderCallback.EVENT.register((g, partial) -> {
            var mc=Minecraft.getInstance();
            var p=mc.player;
            if (mc.options.hideGui || mc.player==null || Rations.visibleWater(mc.player)>20 || mc.gameMode==null || !mc.gameMode.canHurtPlayer()) return;
            int y=g.guiHeight()-49;
            y+=Settings.INSTANCE.hudY;
            if (Thirst.moves()) y -= 10;
            if (p.isUnderWater() || p.getAirSupply()<p.getMaxAirSupply()) y-=10;
            if (p.getVehicle() instanceof LivingEntity mount && mount.showVehicleHealth())
                y-=10*Math.min(2,(int)Math.ceil(mount.getMaxHealth()/20f)-1);
            ThirstHud.draw(g,mc.player,y);
        });
    }
}
