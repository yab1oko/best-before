package dev.yab1oko.bestbefore;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.level.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import java.util.ArrayList;
import java.util.List;

public final class Rations implements ModInitializer {
    static java.nio.file.Path configDir(){return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();}
    static boolean isWater(ItemStack stack){return stack.is(Items.POTION) && PotionUtils.getPotion(stack)==Potions.WATER;}
    public static boolean tintableWater(ItemStack stack){
        var tag=stack.getTag();
        return isWater(stack) && tag!=null && !tag.contains("CustomModelData")
            && !tag.contains("CustomPotionColor") && !tag.contains("CustomPotionEffects");
    }
    static net.minecraft.world.level.storage.loot.LootTable table(net.minecraft.server.level.ServerLevel level, ResourceLocation id){
        return level.getServer().getLootData().getLootTable(id);
    }
    public static final String ID = "bestbefore";
    static final ResourceLocation SYNC = new ResourceLocation(ID,"water");
    static final List<Item> ITEMS = new ArrayList<>();
    static volatile int displayWater = 20;
    static final String WATER = "water", TIMER = "timer";

    @Override public void onInitialize() {
        for(SoundEvent event:OpeningSounds.ALL)Registry.register(BuiltInRegistries.SOUND_EVENT,event.getLocation(),event);
        disease=Registry.register(BuiltInRegistries.MOB_EFFECT,new ResourceLocation(ID,"dysentery"),new Dysentery());
        caffeine=Registry.register(BuiltInRegistries.MOB_EFFECT,new ResourceLocation(ID,"caffeine"),new Caffeine());
        Settings.load();
        Provisions.register((name, factory) -> register(name, factory.get()));
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS)
            .register(entries -> ITEMS.forEach(entries::accept));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> hydrate(handler.player,0));
        ServerPlayerEvents.COPY_FROM.register((old, player, alive) -> {
            if (alive) data(player).merge(data(old));
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((old, player, alive) -> hydrate(player,0));
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(this::tick));
    }

    private Item register(String name, Item item) {
        if(Provisions.listed(item))ITEMS.add(item);
        return Registry.register(BuiltInRegistries.ITEM, new ResourceLocation(ID,name), item);
    }
    private static MobEffect disease;
    private static MobEffect caffeine;
    static MobEffect dysentery() {return disease;}
    static MobEffect caffeine() {return caffeine;}
    static int visibleWater(Player p) { return p.level().isClientSide ? displayWater : Settings.INSTANCE.thirst?water(p):21; }
    private static CompoundTag data(Player p) {
        return ((WaterData)p).bestbefore$getWaterData();
    }
    static int water(Player p) {
        return data(p).contains(WATER) ? data(p).getInt(WATER) : 20;
    }
    public static void hydrate(ServerPlayer p, int delta) {
        int value = Math.max(0, Math.min(20, water(p) + delta));
        data(p).putInt(WATER,value);
        var buf = PacketByteBufs.create();
        buf.writeByte(Settings.INSTANCE.thirst?value:21);
        ServerPlayNetworking.send(p,SYNC,buf);
    }
    private void tick(ServerPlayer p) {
        if (!p.isAlive() || p.isCreative() || p.isSpectator()) return;
        if (!Settings.INSTANCE.thirst) return;
        Thirst.sample(p);
        if(p.tickCount % 20 != 0)return;
        var data = data(p);
        if (p.level().getDifficulty() == Difficulty.PEACEFUL) {
            Thirst.cost(p,20);
            if (water(p)<20) hydrate(p,20);
            return;
        }
        int elapsed = data.getInt(TIMER) + Thirst.cost(p,water(p));
        if (elapsed >= 6000) { hydrate(p,-(elapsed/6000)); elapsed %= 6000; }
        data.putInt(TIMER,elapsed);
        if (water(p)==0 && p.tickCount%80==0) {
            p.displayClientMessage(Component.translatable("message.bestbefore.thirst"),true);
            float damage=Math.min(Settings.INSTANCE.dehydrationDamage,p.getHealth()-2);
            if (damage>0) p.hurt(p.damageSources().starve(),damage);
        }
    }
}



