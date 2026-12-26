package dev.yab1oko.bestbefore;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.HitResult;

final class Canteen extends Item {
    static final int CAPACITY=4;
    Canteen(){super(new Properties().stacksTo(1));}

    // A negative balance denotes untreated water. Zero always means empty.
    static int balance(ItemStack stack){
        return Math.max(-CAPACITY,Math.min(CAPACITY,CanteenData.get(stack)));
    }
    @Override public Component getName(ItemStack stack){
        int n=balance(stack);
        return n==0?super.getName(stack):Component.translatable(
                n<0?"item.bestbefore.canteen.dirty":"item.bestbefore.canteen.clean",Math.abs(n),CAPACITY);
    }
    @Override public boolean isBarVisible(ItemStack stack){return balance(stack)!=0;}
    @Override public int getBarWidth(ItemStack stack){return Math.round(13f*Math.abs(balance(stack))/CAPACITY);}
    @Override public int getBarColor(ItemStack stack){return balance(stack)<0?0xa9b567:0x50caff;}
    @Override public UseAnim getUseAnimation(ItemStack stack){return UseAnim.DRINK;}
    @Override public int getUseDuration(ItemStack stack){return 32;}

    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        ItemStack stack=player.getItemInHand(hand);
        if(player.getItemInHand(Provisions.opposite(hand)).getItem() instanceof Provisions.MealStep)
            return InteractionResultHolder.pass(stack);
        var pour=WaterHandling.pour(player,hand);
        if(pour!=null)return pour;
        int n=balance(stack);
        if(n==0){
            var hit=getPlayerPOVHitResult(level,player,ClipContext.Fluid.SOURCE_ONLY);
            var pos=hit.getBlockPos();
            if(hit.getType()!=HitResult.Type.BLOCK || !level.mayInteract(player,pos)
                    || !level.getFluidState(pos).is(FluidTags.WATER) || !level.getFluidState(pos).isSource()){
                hint(player,"empty");
                return InteractionResultHolder.pass(stack);
            }
            if(!level.isClientSide){
                CanteenData.set(stack,-CAPACITY);
                CanteenData.setRisk(stack,Thirst.risk(level,pos));
                hint(player,"filled");
                level.playSound(null,player.blockPosition(),SoundEvents.BOTTLE_FILL,SoundSource.PLAYERS,.9f,.8f);
            }
        } else if(n<0 && player.isShiftKeyDown()){
            if(!level.isClientSide){
                if(!filter(player))return InteractionResultHolder.fail(stack);
                CanteenData.set(stack,-n);
                CanteenData.setRisk(stack,0);
                hint(player,"filtered");
                level.playSound(null,player.blockPosition(),SoundEvents.BREWING_STAND_BREW,SoundSource.PLAYERS,.6f,1.3f);
            }
        } else {
            if(player.isShiftKeyDown() || (!player.isCreative() && Rations.visibleWater(player)==20))
                return InteractionResultHolder.fail(stack);
            return ItemUtils.startUsingInstantly(level,player,hand);
        }
        player.getCooldowns().addCooldown(this,8);
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }

    static boolean filter(Player player) {
        if(player.isCreative())return true;
        var inventory=player.getInventory();
        var paper=ItemStack.EMPTY;
        var charcoal=ItemStack.EMPTY;
        for(int i=0;i<inventory.getContainerSize();i++) {
            var slot=inventory.getItem(i);
            if(slot.is(Items.PAPER))paper=slot;
            if(slot.is(Items.CHARCOAL))charcoal=slot;
        }
        if(paper.isEmpty() || charcoal.isEmpty()){hint(player,"filter");return false;}
        paper.shrink(1);
        charcoal.shrink(1);
        return true;
    }
    private static void hint(Player player,String key){
        if(player instanceof ServerPlayer)
            player.displayClientMessage(Component.translatable("message.bestbefore.canteen."+key),true);
    }
    @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity user){
        int n=balance(stack);
        if(n!=0 && user instanceof ServerPlayer player){
            Rations.hydrate(player,n<0?1:4);
            if(n<0)Thirst.dirty(player,CanteenData.risk(stack));
            if(!player.isCreative()){
                CanteenData.set(stack,n-Integer.signum(n));
                if(Math.abs(n)==1)CanteenData.setRisk(stack,0);
            }
            player.getCooldowns().addCooldown(this,8);
            player.displayClientMessage(getName(stack),true);
        }
        return stack;
    }
}
