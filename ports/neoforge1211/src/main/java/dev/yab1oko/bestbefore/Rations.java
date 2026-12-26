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
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Rations.ID)
public final class Rations {
    static java.nio.file.Path configDir(){return net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get();}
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
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(BuiltInRegistries.ITEM, ID);
    static volatile int displayWater = 20;
    static final String WATER = ID + ".water", TIMER = ID + ".timer";

    public Rations(IEventBus bus) {
        Settings.load();
        Provisions.register((name, factory) -> {
            ITEMS.register(name, factory);
            alias(ITEMS, name);
        });
        LegacyIds.RETIRED.forEach((previous, replacement) -> {
            var target = ResourceLocation.fromNamespaceAndPath(ID, replacement);
            ITEMS.addAlias(ResourceLocation.fromNamespaceAndPath(ID, previous), target);
            ITEMS.addAlias(LegacyIds.old(previous), target);
        });
        alias(EFFECTS, "dysentery");
        alias(EFFECTS, "caffeine");
        bus.addListener(this::payloads);
        DeferredRegister<SoundEvent> sounds=DeferredRegister.create(BuiltInRegistries.SOUND_EVENT,ID);
        for (SoundEvent event : OpeningSounds.ALL) {
            String name = event.getLocation().getPath();
            sounds.register(name, () -> event);
            alias(sounds, name);
        }
        sounds.register(bus);
        EFFECTS.register(bus);
        ITEMS.register(bus);
        bus.addListener(this::tab);
        NeoForge.EVENT_BUS.register(this);
    }

    private static void alias(DeferredRegister<?> registry, String name) {
        registry.addAlias(LegacyIds.old(name), ResourceLocation.fromNamespaceAndPath(ID, name));
    }

    private void payloads(RegisterPayloadHandlersEvent e) {
        e.registrar("1").playToClient(Water.TYPE, StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Water::value, Water::new), (msg, ctx) -> displayWater = msg.value());
    }

    record Water(int value) implements CustomPacketPayload {
        static final Type<Water> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ID, "water"));
        @Override public Type<Water> type() { return TYPE; }
    }

    private void tab(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) ITEMS.getEntries().stream().filter(i -> Provisions.listed(i.get())).forEach(i -> e.accept(i.get()));
    }
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(BuiltInRegistries.MOB_EFFECT,ID);
    private static final Holder<MobEffect> DISEASE=EFFECTS.register("dysentery",Dysentery::new);
    private static final Holder<MobEffect> CAFFEINE=EFFECTS.register("caffeine",Caffeine::new);
    static Holder<MobEffect> dysentery(){return DISEASE;}
    static Holder<MobEffect> caffeine(){return CAFFEINE;}
    static int visibleWater(Player p) { return p.level().isClientSide ? displayWater : Settings.INSTANCE.thirst?water(p):21; }
    static int water(Player p) {
        var data = p.getPersistentData();
        return data.contains(WATER) ? data.getInt(WATER) : 20;
    }
    static void hydrate(ServerPlayer p, int delta) {
        int value = Math.max(0,Math.min(20, water(p)+delta));
        p.getPersistentData().putInt(WATER,value);
        PacketDistributor.sendToPlayer(p, new Water(Settings.INSTANCE.thirst?value:21));
    }
    @SubscribeEvent public void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            LegacyIds.migrateThirst(p.getPersistentData());
            hydrate(p,0);
        }
    }
    @SubscribeEvent public void respawn(PlayerEvent.PlayerRespawnEvent e) { if(e.getEntity() instanceof ServerPlayer p) hydrate(p,0); }
    @SubscribeEvent public void clone(PlayerEvent.Clone e) {
        if (!e.isWasDeath()) {
            e.getEntity().getPersistentData().putInt(WATER,water(e.getOriginal()));
            e.getEntity().getPersistentData().putInt(TIMER,e.getOriginal().getPersistentData().getInt(TIMER));
        }
    }
    @SubscribeEvent public void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !p.isAlive()
            || p.isCreative() || p.isSpectator()) return;
        if (!Settings.INSTANCE.thirst) return;
        Thirst.sample(p);
        if(p.tickCount % 20 != 0)return;
        var data = p.getPersistentData();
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


