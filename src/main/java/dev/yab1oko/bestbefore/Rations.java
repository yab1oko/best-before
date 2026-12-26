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
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.*;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.*;
import java.util.Optional;

@Mod(Rations.ID)
public final class Rations {
    static java.nio.file.Path configDir(){return net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get();}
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
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    static final SimpleChannel NET = NetworkRegistry.newSimpleChannel(new ResourceLocation(ID,"water"), () -> "1", "1"::equals, "1"::equals);
    static volatile int displayWater = 20;
    static final String WATER = ID + ".water", TIMER = ID + ".timer";

    public Rations() {
        Settings.load();
        Provisions.register((name, factory) -> ITEMS.register(name, factory));
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        DeferredRegister<SoundEvent> sounds=DeferredRegister.create(ForgeRegistries.SOUND_EVENTS,ID);
        for(SoundEvent event:OpeningSounds.ALL)sounds.register(event.getLocation().getPath(),()->event);
        sounds.register(bus);
        EFFECTS.register(bus);
        ITEMS.register(bus);
        bus.addListener(this::tab);
        MinecraftForge.EVENT_BUS.register(this);
        NET.registerMessage(0, Water.class, (msg,b) -> b.writeByte(msg.value), b -> new Water(b.readUnsignedByte()),
            (msg,ctx) -> { displayWater = msg.value; ctx.get().setPacketHandled(true); }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }
    record Water(int value) {}

    @SubscribeEvent public void remap(MissingMappingsEvent event) {
        for (String namespace : new String[]{ID, LegacyIds.NAMESPACE}) {
            for (var missing : event.getMappings(ForgeRegistries.ITEMS.getRegistryKey(), namespace)) {
                // The replacement already has its own numeric ID in the saved registry.
                // LegacyStackMixin converts the old stack before the item is looked up.
                String path = missing.getKey().getPath();
                if (LegacyIds.RETIRED.containsKey(path)) {
                    missing.ignore();
                } else if (LegacyIds.NAMESPACE.equals(namespace)) {
                    ResourceLocation key = new ResourceLocation(ID, path);
                    if (ForgeRegistries.ITEMS.containsKey(key)) missing.remap(ForgeRegistries.ITEMS.getValue(key));
                }
            }
        }
        remap(event, ForgeRegistries.MOB_EFFECTS);
        remap(event, ForgeRegistries.SOUND_EVENTS);
    }

    private static <T> void remap(MissingMappingsEvent event, IForgeRegistry<T> registry) {
        for (var missing : event.getMappings(registry.getRegistryKey(), LegacyIds.NAMESPACE)) {
            ResourceLocation key = new ResourceLocation(ID, missing.getKey().getPath());
            if (registry.containsKey(key)) missing.remap(registry.getValue(key));
        }
    }

    private void tab(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) ITEMS.getEntries().stream().filter(i -> Provisions.listed(i.get())).forEach(i -> e.accept(i.get()));
    }
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS,ID);
    private static final RegistryObject<MobEffect> DISEASE=EFFECTS.register("dysentery",Dysentery::new);
    private static final RegistryObject<MobEffect> CAFFEINE=EFFECTS.register("caffeine",Caffeine::new);
    static MobEffect dysentery(){return DISEASE.get();}
    static MobEffect caffeine(){return CAFFEINE.get();}
    static int visibleWater(Player p) { return p.level().isClientSide ? displayWater : Settings.INSTANCE.thirst?water(p):21; }
    static int water(Player p) {
        var data = p.getPersistentData();
        return data.contains(WATER) ? data.getInt(WATER) : 20;
    }
    static void hydrate(ServerPlayer p, int delta) {
        int value = Math.max(0,Math.min(20, water(p)+delta));
        p.getPersistentData().putInt(WATER,value);
        NET.send(PacketDistributor.PLAYER.with(() -> p),new Water(Settings.INSTANCE.thirst?value:21));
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
    @SubscribeEvent public void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || !p.isAlive()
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


