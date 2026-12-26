package dev.yab1oko.bestbefore;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import java.util.*;

// A plain Java bridge for KubeJS startup scripts. No script engine is needed for JSON packs.
public final class BestBefore {
    private BestBefore() {}
    static final Settings CFG=Settings.INSTANCE;
    /** Optional in-hand rendering for a custom drink. Its inventory sprite stays with the item. */
    public record Bottle(String type, String color, boolean fizzy) {
        public Bottle {
            if(!"glass".equals(type) && !"plastic".equals(type))
                throw new IllegalArgumentException("Expected glass or plastic");
            if(color==null || !color.matches("#[0-9a-fA-F]{6}"))
                throw new IllegalArgumentException("Expected #RRGGBB");
        }
        public boolean glass(){return type.equals("glass");}
        public int rgb(){return Integer.parseInt(color.substring(1),16);}
    }

    public record Drink(int water, int food, int risk, String container, Bottle bottle) {
        public Drink(int water,int food,int risk,String container){this(water,food,risk,container,null);}
        public Drink {
            if(water<0 || water>20 || food<0 || food>20 || risk<0 || risk>100)
                throw new IllegalArgumentException("Expected 0..20 food/water and 0..100 risk");
            if(container==null || container.isBlank())
                container=bottle==null?"minecraft:air":"bestbefore:"+bottle.type()+"_open_bottle";
            if(ResourceLocation.tryParse(container)==null)throw new IllegalArgumentException(container);
        }
    }

    private static String key(String id) {return Objects.requireNonNull(ResourceLocation.tryParse(id),id).toString();}
    public static void drink(String id,int water,int food,int risk,String empty) {
        register(id,new Drink(water,food,risk,empty));
    }
    public static void physicalDrink(String id,int water,int food,int risk,String type,String color,boolean fizzy){
        register(id,new Drink(water,food,risk,null,new Bottle(type,color,fizzy)));
    }
    private static void register(String id,Drink drink){
        String name=key(id);
        if(name.startsWith("bestbefore:") || name.equals("minecraft:air") || name.equals("minecraft:potion"))
            throw new IllegalArgumentException("Use an external drink item");
        CFG.drinks.put(name,drink);
    }
    public static void food(String id,int water) {CFG.foodWater.put(key(id),Math.max(-20,Math.min(20,water)));}
    public static void biomeRisk(String biome,int chance) {CFG.biomeRisk.put(key(biome),percent(chance));}
    public static void risks(int river,int swamp,int other) {
        CFG.riverRisk=percent(river);CFG.swampRisk=percent(swamp);CFG.defaultRisk=percent(other);
    }
    public static int water(ServerPlayer player){return Rations.water(player);}
    public static void hydrate(ServerPlayer player,int delta){Rations.hydrate(player,Math.max(-20,Math.min(20,delta)));}
    public static void expose(ServerPlayer player,int chance){Thirst.contaminate(player,percent(chance));}
    static int percent(int value){return Math.max(0,Math.min(100,value));}
    public static boolean disabled(ResourceLocation id){
        return id.getNamespace().equals("bestbefore") && CFG.disabledRecipes.contains(id.toString());
    }
    static Bottle bottle(ItemStack stack){
        if(CFG.drinks.isEmpty() || stack.isEmpty())return null;
        var drink=CFG.drinks.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        return drink==null?null:drink.bottle;
    }
    public static boolean custom(ItemStack stack){
        if(CFG.drinks.isEmpty() || stack.isEmpty())return false;
        return CFG.drinks.containsKey(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }
    public static ItemStack consume(ItemStack stack,LivingEntity entity){
        if(!(entity instanceof Player player))return stack;
        Drink d=CFG.drinks.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        if(player instanceof ServerPlayer p){
            hydrate(p,d.water);
            if(d.food>0)p.getFoodData().eat(d.food,.3f);
            expose(p,d.risk);
        }
        if(player.isCreative())return stack;
        var empty=BuiltInRegistries.ITEM.getOptional(ResourceLocation.tryParse(d.container)).orElse(Items.AIR);
        if(empty==Items.AIR){stack.shrink(1);return stack;}
        return ItemUtils.createFilledResult(stack,player,new ItemStack(empty));
    }
    public static void onConsumed(ItemStack stack,ServerPlayer p){
        if(Rations.isWater(stack)){
            int chance=CanteenData.risk(stack);
            if(chance!=0 && CFG.vanillaWaterRisk) {
                hydrate(p,1);
                Thirst.contaminate(p,chance);
            } else hydrate(p,5);
            return;
        }
        Integer water=CFG.foodWater.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        if(water!=null)hydrate(p,water);
    }
    public static boolean marked(ItemStack stack) {
        return CFG.vanillaWaterRisk && Rations.isWater(stack) && CanteenData.risk(stack)!=0;
    }
    public static boolean filter(ItemStack stack,Player player){
        if(!player.isShiftKeyDown() || !marked(stack))return false;
        if(!player.level().isClientSide && Canteen.filter(player)){
            CanteenData.setRisk(stack,0);
            player.getCooldowns().addCooldown(stack.getItem(),8);
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.bestbefore.canteen.filtered"),true);
        }
        return true;
    }
    public static void markWater(ItemStack result,Player player,net.minecraft.core.BlockPos pos){
        if(CFG.vanillaWaterRisk && Rations.isWater(result)) {
            CanteenData.setRisk(result,Thirst.risk(player.level(),pos));

        }
    }
}
