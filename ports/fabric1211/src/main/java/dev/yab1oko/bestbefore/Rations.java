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
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.attachment.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;

public final class Rations implements ModInitializer {
    static java.nio.file.Path configDir(){return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir();}
    static boolean isWater(ItemStack stack){return stack.is(Items.POTION) && stack.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS,PotionContents.EMPTY).is(Potions.WATER);}
    public static boolean tintableWater(ItemStack stack){
        var contents=stack.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS,PotionContents.EMPTY);
        return contents.is(Potions.WATER) && contents.customColor().isEmpty() && !contents.hasEffects()
            && !stack.has(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);
    }
    static net.minecraft.world.level.storage.loot.LootTable table(net.minecraft.server.level.ServerLevel level, ResourceLocation id){
        return level.getServer().reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,id));
    }
    public static final String ID = "bestbefore";
    private static final AttachmentType<Boolean> DISABLED = AttachmentRegistry.create(id("thirst_disabled"),
        builder -> builder.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.targetOnly()));
    private static final AttachmentType<Integer> WATER = AttachmentRegistry.create(id("water"),
        builder -> builder.persistent(Codec.intRange(0,20)).syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly()));
    private static final AttachmentType<Integer> TIMER = AttachmentRegistry.create(id("timer"),
        builder -> builder.persistent(Codec.INT));
    private static final AttachmentType<Integer> OLD_WATER = AttachmentRegistry.create(LegacyIds.old("water"),
        builder -> builder.persistent(Codec.intRange(0,20)));
    private static final AttachmentType<Integer> OLD_TIMER = AttachmentRegistry.create(LegacyIds.old("timer"),
        builder -> builder.persistent(Codec.INT));
    private final List<Item> items = new ArrayList<>();

    static ResourceLocation id(String key) { return ResourceLocation.fromNamespaceAndPath(ID, key); }

    private Item register(String name, Item item) {
        if(Provisions.listed(item))items.add(item);
        Registry.register(BuiltInRegistries.ITEM, id(name), item);
        BuiltInRegistries.ITEM.addAlias(LegacyIds.old(name), id(name));
        return item;
    }

    @Override public void onInitialize() {
        for (SoundEvent event : OpeningSounds.ALL) {
            Registry.register(BuiltInRegistries.SOUND_EVENT, event.getLocation(), event);
            BuiltInRegistries.SOUND_EVENT.addAlias(LegacyIds.old(event.getLocation().getPath()), event.getLocation());
        }
        disease=Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,id("dysentery"),new Dysentery());
        caffeine=Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT,id("caffeine"),new Caffeine());
        BuiltInRegistries.MOB_EFFECT.addAlias(LegacyIds.old("dysentery"), id("dysentery"));
        BuiltInRegistries.MOB_EFFECT.addAlias(LegacyIds.old("caffeine"), id("caffeine"));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            handler.player.setAttached(DISABLED,!Settings.INSTANCE.thirst);
            migrate(handler.player, OLD_WATER, WATER);
            migrate(handler.player, OLD_TIMER, TIMER);
        });
        Settings.load();
        Provisions.register((name, factory) -> register(name, factory.get()));
        LegacyIds.RETIRED.forEach((previous, replacement) -> {
            BuiltInRegistries.ITEM.addAlias(id(previous), id(replacement));
            BuiltInRegistries.ITEM.addAlias(LegacyIds.old(previous), id(replacement));
        });
        var tab = ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.withDefaultNamespace("food_and_drinks"));
        ItemGroupEvents.modifyEntriesEvent(tab).register(entries -> items.forEach(item -> entries.accept(item)));
        ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(this::tick));
    }
    private static void migrate(ServerPlayer player, AttachmentType<Integer> old, AttachmentType<Integer> current) {
        if (!player.hasAttached(old)) return;
        if (!player.hasAttached(current)) player.setAttached(current, player.getAttachedOrThrow(old));
        player.removeAttached(old);
    }

    private static Holder<MobEffect> disease;
    private static Holder<MobEffect> caffeine;
    static Holder<MobEffect> dysentery() {return disease;}
    static Holder<MobEffect> caffeine() {return caffeine;}
    static int visibleWater(Player p) { return p.getAttachedOrElse(DISABLED,false)?21:water(p); }
    static int water(Player p) { return p.getAttachedOrElse(WATER, 20); }

    public static void hydrate(ServerPlayer p, int delta) {
        p.setAttached(WATER, Math.max(0, Math.min(20, water(p) + delta)));
    }

    private void tick(ServerPlayer p) {
        if (!p.isAlive() || p.isCreative() || p.isSpectator()) return;
        if (!Settings.INSTANCE.thirst) { if(!p.getAttachedOrElse(DISABLED,false)) p.setAttached(DISABLED,true); return; }
        Thirst.sample(p);
        if(p.tickCount % 20 != 0)return;
        if (p.level().getDifficulty() == Difficulty.PEACEFUL) {
            Thirst.cost(p,20);
            if (water(p) < 20) hydrate(p, 20);
            return;
        }
        int elapsed = p.getAttachedOrElse(TIMER, 0) + Thirst.cost(p,water(p));
        if (elapsed >= 6000) { hydrate(p,-(elapsed/6000)); elapsed %= 6000; }
        p.setAttached(TIMER, elapsed);
        if (water(p) == 0 && p.tickCount % 80 == 0) {
            p.displayClientMessage(Component.translatable("message.bestbefore.thirst"), true);
            float damage=Math.min(Settings.INSTANCE.dehydrationDamage,p.getHealth()-2);
            if (damage>0) p.hurt(p.damageSources().starve(),damage);
        }
    }
}

