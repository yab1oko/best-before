package dev.yab1oko.bestbefore;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

final class WaterHandling {
    static int capacity(String type) {
        return switch(type) {
            case "plastic" -> 12;
            case "glass" -> 7;
            case "tin_medium" -> 5;
            case "tin_large" -> 8;
            default -> 0;
        };
    }
    static int amount(ItemStack stack) {
        if(stack.getItem() instanceof Canteen)return Canteen.balance(stack)*4;
        if(stack.getItem() instanceof Provisions.Drink drink && capacity(drink.type)>0){
            int stored=CanteenData.amount(stack),full=capacity(drink.type);
            return stored>0?Math.min(stored,full):full;
        }
        return 0;
    }
    static float fraction(ItemStack stack){
        if(stack.getItem() instanceof Steeping pending && pending.vessel!=null){
            int stored=CanteenData.amount(stack);
            return stored>0?Math.min(1,stored/(float)capacity(pending.vessel)):1;
        }
        if(stack.getItem() instanceof Provisions.Drink d){
            if(capacity(d.type)>0)return amount(stack)/(float)capacity(d.type);
            // A partially filled tin keeps its level, but brewed drinks cannot be poured as water.
            if(d.servedIn!=null && CanteenData.amount(stack)>0)
                return Math.min(1,CanteenData.amount(stack)/(float)capacity(d.servedIn));
        }
        return 1;
    }
    static ItemStack empty(String type){
        return new ItemStack(Provisions.item(type.startsWith("tin_")?type:type+"_open_bottle"));
    }
    private static ItemStack filled(String type,boolean dirty){
        String prefix=type.startsWith("tin_")?type:type+"_open";
        return new ItemStack(Provisions.item(prefix+(dirty?"_dirty_water":"_water")));
    }
    static ItemStack balance(ItemStack stack,String type,int units) {
        if(stack.getItem() instanceof Canteen){
            CanteenData.set(stack,units/4);
            if(units==0)CanteenData.setRisk(stack,0);
        } else {
            if(units==0)return empty(type);
            CanteenData.amount(stack,units==capacity(type)?0:units);
        }
        return stack;
    }

    // Only pour into the offhand. Reject overflow into a stack rather than changing the whole stack.
    static InteractionResultHolder<ItemStack> pour(Player p,InteractionHand hand){
        if(hand!=InteractionHand.MAIN_HAND || !p.isShiftKeyDown())return null;
        var src=p.getMainHandItem();
        var dst=p.getOffhandItem();
        boolean fromFlask=src.getItem() instanceof Canteen, toFlask=dst.getItem() instanceof Canteen;
        String from=src.getItem() instanceof Provisions.Drink d?d.type:"";
        String to=dst.getItem() instanceof Provisions.Empty e?e.type:
            dst.getItem() instanceof Provisions.Drink d?d.type:"";
        if((!toFlask && capacity(to)==0)||amount(src)<=0)return null;
        boolean dirty=src.getItem() instanceof Provisions.Drink d && d.dirty;
        int available=amount(src),current=amount(dst);
        if(dst.getCount()!=1 || current<0 || (dst.getItem() instanceof Provisions.Drink d && d.dirty)
            || (dirty && (toFlask || current!=0))){
            hint(p,"separate");return InteractionResultHolder.fail(src);
        }
        int move=Math.min(available,(toFlask?16:capacity(to))-current);
        if(fromFlask || toFlask)move-=move%4;
        if(move<=0){hint(p,"no_room");return InteractionResultHolder.fail(src);}
        if(!p.level().isClientSide){
            ItemStack target=dst.getItem() instanceof Provisions.Empty?filled(to,dirty):dst;
            if(dirty) {
                // Both unfiltered vessels represent one unsafe drink. Never split the sample.
                CanteenData.setRisk(target,CanteenData.risk(src));
                src=empty(from);
            } else {
                src=balance(src,from,available-move);
                target=balance(target,to,current+move);
            }
            p.setItemInHand(InteractionHand.OFF_HAND,target);
            p.getCooldowns().addCooldown(src.getItem(),10);
            p.level().playSound(null,p.blockPosition(),SoundEvents.BOTTLE_FILL,SoundSource.PLAYERS,.8f,.86f);
        }
        return InteractionResultHolder.sidedSuccess(src,p.level().isClientSide);
    }
    private static void hint(Player player,String key){
        if(player instanceof ServerPlayer)
            player.displayClientMessage(Component.translatable("message.bestbefore."+key),true);
    }
    static boolean catchingRain(Player player,String type){
        return Settings.INSTANCE.rain && capacity(type)>0 && player.getXRot()<-40 &&
            player.level().isRainingAt(player.blockPosition().above()) && !player.isUnderWater();
    }
    static ItemStack rain(ItemStack stack,Player player,String type){
        if(!catchingRain(player,type))return stack;
        player.level().playSound(player,player.blockPosition(),SoundEvents.BOTTLE_FILL,SoundSource.PLAYERS,.75f,1.3f);
        player.getCooldowns().addCooldown(stack.getItem(),10);
        hint(player,"rain_done");
        return ItemUtils.createFilledResult(stack,player,filled(type,false));
    }
}
