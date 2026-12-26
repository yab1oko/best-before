package dev.yab1oko.bestbefore;

import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.HitResult;

public final class Provisions {
    static void register(BiConsumer<String,Supplier<Item>> add) {
        add.accept("empty_soda_can",()->new Empty("empty_soda_can"));
        add.accept("canteen",Canteen::new);
        add.accept("tin_small",()->new Empty("tin_small"));
        // Retain the old registry IDs for saved worlds. Neither is a drink or brewing ingredient.
        add.accept("tin_small_water",LegacySmallTin::new);
        add.accept("tin_small_dirty_water",LegacySmallTin::new);
        for(String size:new String[]{"medium","large"}){
            String key="tin_"+size;
            add.accept(key,()->new Empty(key));
            add.accept(key+"_dirty_water",()->new Drink(key,true));
            add.accept(key+"_water",()->new Drink(key,false));
        }
        add.accept("mug",()->new MugPart(false));
        add.accept("tea_bag",()->new MugPart(true));
        add.accept("instant_coffee",()->new MugPart(true));
        add.accept("mug_tea",()->new Brew("open_tea",true));
        add.accept("mug_coffee",()->new Brew("open_coffee",true));
        add.accept("dry_oatmeal",()->new Brew("open_can_oatmeal"));
        add.accept("dry_soup",()->new Brew("open_can_soup"));
        add.accept("dry_noodles",()->new Brew("open_can_noodles"));
        for(Beverage drink:Beverage.values()){
            String key=drink.id();
            if(!drink.cup())add.accept(key,()->new Sealed("open_"+key,false));
            add.accept("open_"+key,()->new Drink(key,false));
        }
        can(add,"condensed_milk",6,2);
        can(add,"peanut_butter",8,0);
        can(add,"noodles",8,4);
        can(add,"oatmeal",7,3);
        can(add,"soup",7,5);
        can(add,"beans",6,0);
        can(add,"apples",5,3);
        can(add,"carrots",5,2);
        can(add,"corn",6,1);
        can(add,"spaghetti",9,1);
        can(add,"beef",10,0);
        can(add,"fish_soup",8,5);
        can(add,"tuna",4,0);
        can(add,"pate",4,0);
        can(add,"sardines",4,0);
        can(add,"mystery",4,0);
        can(add,"expired_pate",3,0);
        can(add,"peas",5,2);
        can(add,"sausages",7,0);
        can(add,"pineapple",5,4);
        snack(add,"cookies",4,.45f);
        snack(add,"gum",1,.1f);
        snack(add,"sausage",6,.7f);
        snack(add,"moldy_bread",2,.2f);
        snack(add,"spoiled_sausage",3,.2f);
        snack(add,"jerky",5,.8f);
        snack(add,"hardtack",4,.6f);
        snack(add,"rusks",3,.55f);
        snack(add,"chocolate",5,.4f);
        snack(add,"energy_bar",6,.75f);
        for(String id:new String[]{"corn_flakes","paprika_chips","sunflower_seeds","cat_food","dog_food"}) {
            add.accept(id,()->new Sealed("open_"+id,false));
            if(id.endsWith("_food")){
                add.accept("open_"+id,()->new PetMeal(id.equals("cat_food")));
                // Keep 0.10 saves readable without listing a second variant.
                add.accept("open_soft_"+id,()->new PetMeal(id.equals("cat_food")));
            } else {
                int points=id.equals("corn_flakes")?5:id.equals("paprika_chips")?4:3;
                add.accept("open_"+id,()->new Item(new Item.Properties().stacksTo(1)
                    .food(new FoodProperties.Builder().nutrition(points).saturationMod(.45f).build())));
            }
        }
        add.accept("chips",()->new Sealed("open_chips",false));
        add.accept("open_chips",()->new Item(new Item.Properties().stacksTo(1)
                .food(new FoodProperties.Builder().nutrition(4).saturationMod(.25f).build())));
        add.accept("irp",LegacyFood::new);
        add.accept("open_irp",LegacyFood::new);
        for(String type:new String[]{"glass","plastic"}) {
            add.accept(type+"_bottle",()->new Sealed(type+"_open_bottle",false));
            add.accept(type+"_open_bottle",()->new Empty(type));
            for(boolean dirty:new boolean[]{false,true}) {
                String suffix=dirty?"dirty_water":"water";
                add.accept(type+"_"+suffix,()->new Sealed(type+"_open_"+suffix,false));
                add.accept(type+"_open_"+suffix,()->new Drink(type,dirty));
            }
        }
    }

    static boolean listed(Item item){
        return !(item instanceof LegacyFood) && !(item instanceof PetMeal && BuiltInRegistries.ITEM.getKey(item).getPath().startsWith("open_soft_")) && !(item instanceof LegacySmallTin);
    }
    public static boolean carton(String id){
        return switch(id.replace("open_","").replace("soft_","")){
            case "corn_flakes","paprika_chips","sunflower_seeds","cat_food","dog_food" -> true;
            default -> false;
        };
    }

    static boolean snack(String name) {
        return switch(name.replace("open_","")) {
            case "cookies","gum","sausage","moldy_bread","spoiled_sausage","jerky","hardtack","rusks","chocolate","energy_bar" -> true;
            default -> false;
        };
    }
    private static void snack(BiConsumer<String,Supplier<Item>> add,String key,int food,float saturation) {
        add.accept(key,()->new Sealed("open_"+key,false));
        add.accept("open_"+key,()->new Item(new Item.Properties().stacksTo(1)
            .food(new FoodProperties.Builder().nutrition(food).saturationMod(saturation).build())) {
            @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
                var rest=super.finishUsingItem(stack,level,user);
                if(user instanceof ServerPlayer p && !p.isCreative()){
                    if(key.equals("moldy_bread") && p.getRandom().nextFloat()<.55f)
                        p.addEffect(new MobEffectInstance(MobEffects.HUNGER,400));
                    if(key.equals("spoiled_sausage") && p.getRandom().nextFloat()<.65f)
                        p.addEffect(new MobEffectInstance(MobEffects.POISON,100));
                }
                return rest;
            }
        });
    }

    static boolean smallCan(String id) {
        return switch(id) {
            case "can_pate","can_sardines","can_tuna","can_mystery","can_expired_pate" -> true;
            default -> false;
        };
    }

    static boolean bowl(String key){
        return key.equals("noodles") || key.equals("oatmeal") || key.equals("soup");
    }
    private static void can(BiConsumer<String,Supplier<Item>> add,String key,int food,int water) {
        if(!bowl(key))add.accept("can_"+key,()->new Sealed("open_can_"+key,true));
        add.accept("open_can_"+key,()->meal(key,food,water,false));
        if(!bowl(key) && !key.equals("mystery") && !key.equals("expired_pate"))
            add.accept("hot_can_"+key,()->meal(key,food,water,true));
    }
    private static Item meal(String key,int food,int water,boolean hot) {
        return new Item(new Item.Properties().stacksTo(1)
            .food(new FoodProperties.Builder().nutrition(food).saturationMod(hot?.95f:.65f).build())) {
            @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity user) {
                if(user instanceof ServerPlayer p && water>0) Rations.hydrate(p,water);
                ItemStack rest=super.finishUsingItem(stack,level,user);
                if(user instanceof Player p && !p.isCreative() && rest.isEmpty()) {
                    if(bowl(key))return new ItemStack(Items.BOWL);
                    if(p instanceof ServerPlayer server) {
                        if(key.equals("mystery") && server.getRandom().nextBoolean())
                            server.addEffect(new MobEffectInstance(MobEffects.HUNGER,400));
                        if(key.equals("expired_pate"))
                            server.addEffect(new MobEffectInstance(MobEffects.HUNGER,600));
                    }
                    String size=smallCan("can_"+key)?"small":switch(key){
                        case "spaghetti","beef","fish_soup" -> "large";
                        default -> "medium";
                    };
                    Item empty=item("tin_"+size);
                    p.getCooldowns().addCooldown(empty,8);
                    return new ItemStack(empty);
                }
                return rest;
            }
        };
    }
    static Item item(String key) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation("bestbefore",key));
    }
    static boolean knife(ItemStack stack) {
        var key=BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key.getNamespace().equals("cold_weapons") &&
            (key.getPath().equals("knife") || key.getPath().equals("military_knife"));
    }
    static InteractionHand opposite(InteractionHand hand) {
        return hand==InteractionHand.MAIN_HAND?InteractionHand.OFF_HAND:InteractionHand.MAIN_HAND;
    }
    static class Sealed extends Item {
        final String result;
        final boolean can;
        final boolean packet;
        Sealed(String result,boolean can) {
            super(new Properties().stacksTo(can||snack(result)||result.endsWith("_bottle")?16:1));
            this.result=result;
            this.can=can;
            packet=snack(result)||carton(result)||result.equals("open_chips");
        }
        @Override public UseAnim getUseAnimation(ItemStack stack){return UseAnim.NONE;}
        @Override public void onUseTick(Level level,LivingEntity user,ItemStack stack,int remaining){
            if(level.isClientSide)return;
            boolean tab=Beverage.hasTab(result);
            if((can && remaining==14) || (tab && remaining==10)){
                level.playSound(null,user.blockPosition(),can?OpeningSounds.TIN:OpeningSounds.TAB,
                        SoundSource.PLAYERS,.8f,1f);
            }
        }
        @Override public int getUseDuration(ItemStack stack){return can||packet?20:14;}
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand) {
            return ItemUtils.startUsingInstantly(level,player,hand);
        }
        @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity user) {
            if(!(user instanceof Player p))return stack;
            InteractionHand other=opposite(p.getUsedItemHand());
            ItemStack tool=p.getItemInHand(other);
            boolean cut=can && knife(tool);
            if(!level.isClientSide) {
                if(!can && !Beverage.hasTab(result))
                    level.playSound(null,p.blockPosition(),packet?SoundEvents.WOOL_BREAK:SoundEvents.BOTTLE_EMPTY,
                        SoundSource.PLAYERS,.55f,1.9f);
                if(result.equals("open_can_mystery") || result.equals("open_can_expired_pate"))
                    p.displayClientMessage(Component.translatable("warning.bestbefore."+result),true);
                if(cut && !p.isCreative())tool.hurtAndBreak(1,p,v->v.broadcastBreakEvent(other));
            }
            ItemStack opened=new ItemStack(item(result));
            if(result.endsWith("_dirty_water"))CanteenData.setRisk(opened,CanteenData.risk(stack));
            // Give the player time to release use before eating, filling or drinking.
            p.getCooldowns().addCooldown(opened.getItem(),8);
            p.getCooldowns().addCooldown(stack.getItem(),8);
            if(stack.getCount()==1)return opened;
            return ItemUtils.createFilledResult(stack,p,opened);
        }
    }
    static class Empty extends Item {
        @Override public int getUseDuration(ItemStack stack){return 100;}
        @Override public UseAnim getUseAnimation(ItemStack stack){return UseAnim.NONE;}
        @Override public void onUseTick(Level level,LivingEntity entity,ItemStack stack,int remaining){
            if(entity instanceof Player player && !WaterHandling.catchingRain(player,type))entity.stopUsingItem();
        }
        @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user){
            return user instanceof Player p?WaterHandling.rain(stack,p,type):stack;
        }
        final String type;
        Empty(String type){super(new Properties().stacksTo(16));this.type=type;}
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player p,InteractionHand hand) {
            var stack=p.getItemInHand(hand);
            boolean soda=type.equals("empty_soda_can");
            if((soda || type.startsWith("tin_")) && hand==InteractionHand.MAIN_HAND && p.isShiftKeyDown()){
                InteractionHand other=InteractionHand.OFF_HAND;
                ItemStack tool=p.getItemInHand(other);
                if(knife(tool)){
                    var scrap=BuiltInRegistries.ITEM.getOptional(new ResourceLocation("roleplay_materials","scrap"));
                    if(scrap.isEmpty())return InteractionResultHolder.fail(stack);
                    if(!level.isClientSide){
                        int count=type.equals("tin_large")?3:type.equals("tin_medium")?2:1;
                        ItemStack metal=new ItemStack(scrap.get(),count);
                        if(!p.isCreative()){
                            tool.hurtAndBreak(1,p,v->v.broadcastBreakEvent(other));
                            stack.shrink(1);
                        }
                        level.playSound(null,p.blockPosition(),SoundEvents.SHEEP_SHEAR,SoundSource.PLAYERS,.85f,.72f);
                        if(stack.isEmpty())stack=metal;
                        else if(!p.getInventory().add(metal))p.drop(metal,false);
                    }
                    p.getCooldowns().addCooldown(this,10);
                    return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
                }
            }
            if(!canFill(type))return InteractionResultHolder.pass(stack);
            if(WaterHandling.catchingRain(p,type)){
                if(!level.isClientSide)p.displayClientMessage(Component.translatable("message.bestbefore.rain"),true);
                return ItemUtils.startUsingInstantly(level,p,hand);
            }
            var hit=getPlayerPOVHitResult(level,p,ClipContext.Fluid.SOURCE_ONLY);
            var pos=hit.getBlockPos();
            if(hit.getType()!=HitResult.Type.BLOCK || !level.mayInteract(p,pos) ||
                    !level.getFluidState(pos).is(FluidTags.WATER))return InteractionResultHolder.pass(stack);
            p.getCooldowns().addCooldown(item(type+"_dirty_water"),8);
            level.playSound(p,p.blockPosition(),SoundEvents.BOTTLE_FILL,SoundSource.PLAYERS,1,1);
            var filled=new ItemStack(item(type+"_dirty_water"));
            CanteenData.setRisk(filled,Thirst.risk(level,pos));
            return InteractionResultHolder.sidedSuccess(ItemUtils.createFilledResult(stack,p,filled),level.isClientSide);
        }
    }
    private static boolean canFill(String type) {
        return switch(type) {
            case "tin_medium", "tin_large", "plastic", "glass" -> true;
            default -> false;
        };
    }

    private static final class LegacySmallTin extends Empty {
        LegacySmallTin(){super("tin_small");}

        @Override public void inventoryTick(ItemStack stack,Level level,net.minecraft.world.entity.Entity owner,int slot,boolean selected){
            if(!(owner instanceof ServerPlayer player) || stack.isEmpty())return;
            var inventory=player.getInventory();
            // The index passed by the offhand sub-list is relative to that list.
            int index=player.getOffhandItem()==stack?net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND:slot;
            if(inventory.getItem(index)==stack) {
                inventory.setItem(index,new ItemStack(item("tin_small"),stack.getCount()));
                inventory.setChanged();
            }
        }
    }

    // A sachet and an empty mug are ingredients. Only the combined mug accepts water.
    static final class MugPart extends Item {
        final boolean packet;
        MugPart(boolean packet){super(new Properties().stacksTo(16));this.packet=packet;}
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
            var held=player.getItemInHand(hand);
            var other=player.getItemInHand(opposite(hand));
            if(!Brew.usable(other) && !(other.getItem() instanceof MugPart part && part.packet!=packet))
                return InteractionResultHolder.pass(held);
            if(!level.isClientSide)
                player.displayClientMessage(Component.translatable("message.bestbefore.prepare_mug"),true);
            return InteractionResultHolder.fail(held);
        }
    }

    static final class Brew extends Item {
        final String result;
        Brew(String result){this(result,false);}
        Brew(String result,boolean mug){
            super(new Properties().stacksTo(mug?1:16));
            this.result=result;
        }
        private static boolean usable(ItemStack stack){
            return stack.getItem() instanceof Canteen && Canteen.balance(stack)>0 ||
                stack.getItem() instanceof Drink drink && !drink.dirty && WaterHandling.amount(stack)>=4;
        }
        @Override public int getUseDuration(ItemStack stack){return 20;}
        @Override public UseAnim getUseAnimation(ItemStack stack){return UseAnim.NONE;}
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
            var dry=player.getItemInHand(hand);
            if(!usable(player.getItemInHand(opposite(hand)))){
                if(!level.isClientSide)player.displayClientMessage(Component.translatable("message.bestbefore.brew"),true);
                return InteractionResultHolder.fail(dry);
            }
            return ItemUtils.startUsingInstantly(level,player,hand);
        }
        @Override public void onUseTick(Level level,LivingEntity user,ItemStack dry,int remaining){
            if(!usable(user.getItemInHand(opposite(user.getUsedItemHand())))){user.stopUsingItem();return;}
            if(!level.isClientSide && remaining==10)
                level.playSound(null,user.blockPosition(),SoundEvents.BOTTLE_EMPTY,SoundSource.PLAYERS,.8f,.9f);
        }
        @Override public ItemStack finishUsingItem(ItemStack dry,Level level,LivingEntity user){
            if(!(user instanceof Player player))return dry;
            var other=opposite(player.getUsedItemHand());
            var water=player.getItemInHand(other);
            if(!usable(water))return dry;
            if(!level.isClientSide && !player.isCreative()){
                if(water.getItem() instanceof Canteen)CanteenData.set(water,Canteen.balance(water)-1);
                else player.setItemInHand(other,WaterHandling.empty(((Drink)water.getItem()).type));
            }
            ItemStack prepared=new ItemStack(item(result));
            player.getCooldowns().addCooldown(prepared.getItem(),10);
            player.getCooldowns().addCooldown(this,10);
            return ItemUtils.createFilledResult(dry,player,prepared);
        }
    }
    static class Drink extends Item {
        final String type;
        final boolean dirty;
        @Override public Component getName(ItemStack stack) {
            if(!dirty && WaterHandling.fraction(stack)<1)
                return super.getName(stack).copy().append(" "+WaterHandling.amount(stack)+"/"+WaterHandling.capacity(type));
            return super.getName(stack);
        }
        Drink(String type,boolean dirty){super(new Properties().stacksTo(1));this.type=type;this.dirty=dirty;}
        @Override public UseAnim getUseAnimation(ItemStack stack){return UseAnim.DRINK;}
        @Override public int getUseDuration(ItemStack stack){return 32;}
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player p,InteractionHand hand) {
            Beverage drink=Beverage.find(type);
            if(drink==null){
                var pour=WaterHandling.pour(p,hand);
                if(pour!=null)return pour;
            }
            if(drink!=Beverage.COFFEE && drink!=Beverage.ENERGY_DRINK && !p.isCreative() && Rations.visibleWater(p)==20 && (drink==null || drink.food==0 || !p.getFoodData().needsFood()))
                return InteractionResultHolder.fail(p.getItemInHand(hand));
            return ItemUtils.startUsingInstantly(level,p,hand);
        }
        @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity user) {
            Beverage drink=Beverage.find(type);
            boolean tin=type.startsWith("tin_");
            String bottle=drink==null?type:drink.glass()?"glass":"plastic";
            Item empty=item(drink!=null && (drink.sodaCan() || drink==Beverage.ENERGY_DRINK)
                    ?"empty_soda_can":tin?type:bottle+"_open_bottle");
            if(user instanceof ServerPlayer p) {
                int water=drink!=null?drink.water:WaterHandling.amount(stack);
                Rations.hydrate(p,dirty?1:water);
                if(dirty)Thirst.dirty(p,CanteenData.risk(stack));
                if(drink==Beverage.SOUR_MILK)Thirst.contaminate(p,60);
                if(drink==Beverage.COFFEE)Thirst.caffeinate(p,false);
                if(drink==Beverage.ENERGY_DRINK)Thirst.caffeinate(p,true);
                if(drink!=null && drink.food>0)p.getFoodData().eat(drink.food,.25f);
            }
            if(user instanceof Player p) {
                if(p.isCreative())return stack;
                if(drink!=null && drink.carton())return ItemStack.EMPTY;
                if(drink!=null && drink.cup())empty=item("mug");
                p.getCooldowns().addCooldown(empty,8);
            }
            return new ItemStack(empty);
        }
    }
}

