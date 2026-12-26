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
            for(Beverage flavor:new Beverage[]{Beverage.TEA,Beverage.COFFEE}){
                String result=key+"_"+flavor.id();
                add.accept(result,()->new Drink(flavor.id(),false,key));
                add.accept("steeping_"+result,()->new Steeping(result,key));
            }
        }
        add.accept("tea_bag",()->new Sealed("open_tea_bag",false));
        add.accept("instant_coffee",()->new Sealed("open_instant_coffee",false));
        add.accept("open_tea_bag",()->new Infusion(Beverage.TEA));
        add.accept("open_instant_coffee",()->new Infusion(Beverage.COFFEE));
        add.accept("dry_oatmeal",()->new Brew("oatmeal"));
        add.accept("dry_soup",()->new Brew("soup"));
        add.accept("dry_noodles",()->new Brew("noodles"));
        for(Beverage drink:Beverage.values()){
            String key=drink.id();
            if(drink.infusion())continue;
            add.accept(key,()->new Sealed("open_"+key,false));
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
        if(item instanceof Meal m && bowl(m.key) && m.vessel==null)return false;
        if(item instanceof LoadedMeal || item instanceof Steeping || item instanceof LegacyFood || item instanceof LegacySmallTin)return false;
        return !(item instanceof PetMeal && BuiltInRegistries.ITEM.getKey(item).getPath().startsWith("open_soft_"));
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
        if(bowl(key)){
            // Old portions in saves keep their bowl and their registry IDs.
            add.accept("steeping_open_can_"+key,()->new Steeping("open_can_"+key,null));
            for(String vessel:new String[]{"tin_medium","tin_large"}){
                String result=vessel+"_"+key;
                add.accept("dry_"+result,()->new LoadedMeal(result));
                add.accept("steeping_"+result,()->new Steeping(result,vessel));
                add.accept(result,()->new Meal(key,food,water,false,vessel));
            }
        }
        else add.accept("can_"+key,()->new Sealed("open_can_"+key,true));
        add.accept("open_can_"+key,()->new Meal(key,food,water,false,null));
        if(!bowl(key) && !key.equals("mystery") && !key.equals("expired_pate"))
            add.accept("hot_can_"+key,()->new Meal(key,food,water,true,null));
    }
    static final class Meal extends Item {
        final String key, vessel;
        final int water;
        final boolean hot;
        Meal(String key,int food,int water,boolean hot,String vessel) {
            super(new Item.Properties().stacksTo(1)
                .food(new FoodProperties.Builder().nutrition(food).saturationMod(hot?.95f:.65f).build()));
            this.key=key;
            this.water=water;
            this.hot=hot;
            this.vessel=vessel;
        }
        @Override public void inventoryTick(ItemStack stack,Level level,net.minecraft.world.entity.Entity owner,int slot,boolean selected){
            if(hot && owner instanceof ServerPlayer player && CanteenData.deadline(stack)>0 && Steeping.warmth(stack,level)==0)
                Steeping.replace(player,stack,slot,new ItemStack(item("open_can_"+key)));
        }
        @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity user) {
            if(user instanceof ServerPlayer p && water>0) Rations.hydrate(p,water);
            ItemStack rest=super.finishUsingItem(stack,level,user);
            if(user instanceof Player p && !p.isCreative() && rest.isEmpty()) {
                if(bowl(key)){
                    if(vessel==null)return new ItemStack(Items.BOWL);
                    p.getCooldowns().addCooldown(item(vessel),8);
                    return new ItemStack(item(vessel));
                }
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
    static boolean sachet(String base){
        return base.equals("tea_bag") || base.equals("instant_coffee");
    }
    static class Sealed extends Item {
        final String result;
        final boolean can;
        final boolean packet;
        Sealed(String result,boolean can) {
            super(new Properties().stacksTo(can||snack(result)||sachet(result.replace("open_",""))||result.endsWith("_bottle")?16:1));
            this.result=result;
            this.can=can;
            packet=snack(result)||carton(result)||result.equals("open_chips")||sachet(result.replace("open_",""));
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
            if(p.getItemInHand(opposite(hand)).getItem() instanceof Brew || !canFill(type))return InteractionResultHolder.pass(stack);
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

    /** The opened ingredient is used, the water vessel in the other hand becomes the drink. */
    static final class Infusion extends Item {
        final Beverage flavor;
        Infusion(Beverage flavor){super(new Properties().stacksTo(1));this.flavor=flavor;}
        private static String target(ItemStack water){
            if(water.getCount()!=1 || !(water.getItem() instanceof Drink d) || d.dirty || WaterHandling.amount(water)<4)return null;
            return switch(d.type){
                case "tin_medium","tin_large" -> d.type;
                default -> null;
            };
        }
        @Override public int getUseDuration(ItemStack stack){return 24;}
        @Override public UseAnim getUseAnimation(ItemStack stack){return UseAnim.NONE;}
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
            if(target(player.getItemInHand(opposite(hand)))==null){
                if(!level.isClientSide)player.displayClientMessage(Component.translatable("message.bestbefore.infuse"),true);
                return InteractionResultHolder.fail(player.getItemInHand(hand));
            }
            return ItemUtils.startUsingInstantly(level,player,hand);
        }
        @Override public void onUseTick(Level level,LivingEntity user,ItemStack ingredient,int remaining){
            if(target(user.getItemInHand(opposite(user.getUsedItemHand())))==null){user.stopUsingItem();return;}
            if(!level.isClientSide && remaining==13)
                level.playSound(null,user.blockPosition(),SoundEvents.BREWING_STAND_BREW,SoundSource.PLAYERS,.42f,1.32f);
        }
        @Override public ItemStack finishUsingItem(ItemStack ingredient,Level level,LivingEntity user){
            if(!(user instanceof Player player))return ingredient;
            InteractionHand other=opposite(player.getUsedItemHand());
            String vessel=target(player.getItemInHand(other));
            if(vessel==null)return ingredient;
            ItemStack brewed=Steeping.start(vessel+"_"+flavor.id(),level);
            ItemStack water=player.getItemInHand(other);
            // Block a second use on the client until the server replaces the water stack.
            player.getCooldowns().addCooldown(water.getItem(),10);
            player.getCooldowns().addCooldown(brewed.getItem(),10);
            if(!level.isClientSide){
                if(WaterHandling.fraction(water)<1)CanteenData.amount(brewed,WaterHandling.amount(water));
                player.setItemInHand(other,brewed);
            }
            if(!player.isCreative())ingredient.shrink(1);
            return ingredient;
        }
    }

    /** Both steps validate the other hand again at completion, before consuming either stack. */
    abstract static class MealStep extends Item {
        final String key;
        MealStep(String key,int maxStack){super(new Properties().stacksTo(maxStack));this.key=key;}
        abstract boolean accepts(ItemStack source);
        @Override public int getUseDuration(ItemStack stack){return 20;}
        @Override public UseAnim getUseAnimation(ItemStack stack){return UseAnim.NONE;}
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
            if(!accepts(player.getItemInHand(opposite(hand))))return InteractionResultHolder.fail(player.getItemInHand(hand));
            return ItemUtils.startUsingInstantly(level,player,hand);
        }
        @Override public void onUseTick(Level level,LivingEntity user,ItemStack dry,int remaining){
            if(!accepts(user.getItemInHand(opposite(user.getUsedItemHand())))){user.stopUsingItem();return;}
            if(!level.isClientSide && remaining==10)
                level.playSound(null,user.blockPosition(),this instanceof Brew?SoundEvents.WOOL_BREAK:SoundEvents.BOTTLE_EMPTY,
                        SoundSource.PLAYERS,.8f,this instanceof Brew?1.7f:.9f);
        }
    }

    static final class Brew extends MealStep {
        Brew(String key){super(key,16);}
        @Override boolean accepts(ItemStack source){
            return source.getItem() instanceof Empty e && (e.type.equals("tin_medium") || e.type.equals("tin_large"));
        }
        @Override public ItemStack finishUsingItem(ItemStack dry,Level level,LivingEntity user){
            if(!(user instanceof Player player))return dry;
            var other=opposite(player.getUsedItemHand());
            var tins=player.getItemInHand(other);
            if(!accepts(tins))return dry;
            ItemStack loaded=new ItemStack(item("dry_"+((Empty)tins.getItem()).type+"_"+key));
            player.getCooldowns().addCooldown(loaded.getItem(),8);
            player.getCooldowns().addCooldown(this,8);
            if(!level.isClientSide){
                if(tins.getCount()==1)player.setItemInHand(other,loaded);
                else {
                    if(!player.isCreative())tins.shrink(1);
                    if(!player.getInventory().add(loaded))player.drop(loaded,false);
                }
            }
            if(!player.isCreative())dry.shrink(1);
            return dry;
        }
    }

    static final class LoadedMeal extends MealStep {
        LoadedMeal(String result){super(result,1);}
        @Override boolean accepts(ItemStack source){
            return source.getCount()==1 && WaterHandling.amount(source)>=4 &&
                (source.getItem() instanceof Canteen || source.getItem() instanceof Drink d && !d.dirty);
        }
        @Override public ItemStack finishUsingItem(ItemStack dry,Level level,LivingEntity user){
            if(!(user instanceof Player player))return dry;
            var other=opposite(player.getUsedItemHand());
            var water=player.getItemInHand(other);
            if(!accepts(water))return dry;
            if(!level.isClientSide && !player.isCreative()){
                String type=water.getItem() instanceof Drink drink?drink.type:"";
                player.setItemInHand(other,WaterHandling.balance(water,type,WaterHandling.amount(water)-4));
            }
            var prepared=Steeping.start(key,level);
            player.getCooldowns().addCooldown(water.getItem(),10);
            player.getCooldowns().addCooldown(prepared.getItem(),10);
            return prepared;
        }
    }
    static class Drink extends Item {
        final String type;
        final boolean dirty;
        @Override public Component getName(ItemStack stack) {
            if(!dirty && servedIn==null && WaterHandling.fraction(stack)<1)
                return super.getName(stack).copy().append(" "+WaterHandling.amount(stack)+"/"+WaterHandling.capacity(type));
            return super.getName(stack);
        }
        final String servedIn;
        Drink(String type,boolean dirty){this(type,dirty,null);}
        Drink(String type,boolean dirty,String servedIn){
            super(new Properties().stacksTo(1));
            this.type=type;
            this.dirty=dirty;
            this.servedIn=servedIn;
        }
        @Override public UseAnim getUseAnimation(ItemStack stack){return UseAnim.DRINK;}
        @Override public int getUseDuration(ItemStack stack){return 32;}
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player p,InteractionHand hand) {
            Beverage drink=Beverage.find(type);
            if(drink==null){
                var other=p.getItemInHand(opposite(hand)).getItem();
                // Let the sachet handle the action even if water is in the main hand.
                if(other instanceof MealStep || other instanceof Infusion || other instanceof Sealed seal && sachet(seal.result.replace("open_","")))
                    return InteractionResultHolder.pass(p.getItemInHand(hand));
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
            Item empty;
            if(servedIn!=null)empty=item(servedIn);
            else if(tin)empty=item(type);
            else if(drink!=null && (drink.sodaCan() || drink==Beverage.ENERGY_DRINK))empty=item("empty_soda_can");
            else empty=item((drink==null?type:drink.glass()?"glass":"plastic")+"_open_bottle");
            if(user instanceof ServerPlayer p) {
                int water=servedIn!=null?Steeping.hydration(stack,level,servedIn,drink==Beverage.TEA)
                    :drink!=null?drink.water:WaterHandling.amount(stack);
                Rations.hydrate(p,dirty?1:water);
                if(dirty)Thirst.dirty(p,CanteenData.risk(stack));
                if(drink==Beverage.SOUR_MILK)Thirst.contaminate(p,60);
                if(drink==Beverage.COFFEE && Steeping.progress(stack,level)>=1)Thirst.caffeinate(p,false);
                if(drink==Beverage.ENERGY_DRINK)Thirst.caffeinate(p,true);
                if(drink!=null && drink.food>0)p.getFoodData().eat(drink.food,.25f);
            }
            if(user instanceof Player p) {
                if(p.isCreative())return stack;
                if(drink!=null && drink.carton())return ItemStack.EMPTY;
                p.getCooldowns().addCooldown(empty,8);
            }
            return new ItemStack(empty);
        }
    }
}

