package dev.yab1oko.bestbefore;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

public final class PetMeal extends Item {
    private final boolean fish;

    PetMeal(boolean fish) {
        super(new Properties().stacksTo(1).food(new FoodProperties.Builder()
                .nutrition(fish ? 3 : 4).saturationMod(.25f).build()));
        this.fish=fish;
    }

    @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        ItemStack rest=super.finishUsingItem(stack,level,user);
        if(user instanceof ServerPlayer player && !player.isCreative() && rest.isEmpty()){
            if(player.getRandom().nextFloat()<.25f)
                player.addEffect(new MobEffectInstance(MobEffects.HUNGER,300));
        }
        return rest;
    }

    public static boolean feed(Player owner, Entity target, InteractionHand hand) {
        ItemStack stack=owner.getItemInHand(hand);
        if(!(stack.getItem() instanceof PetMeal meal) || owner.isSpectator()
                || !(target instanceof TamableAnimal pet) || !pet.isAlive() || !pet.isOwnedBy(owner)
                || !(meal.fish ? pet instanceof Cat : pet instanceof Wolf)
                || pet.getHealth()>=pet.getMaxHealth())return false;
        if(!owner.level().isClientSide){
            pet.heal(6);
            if(owner instanceof ServerPlayer player)
                player.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.HEART,
                        pet.getX(),pet.getY()+pet.getBbHeight(),pet.getZ(),4,.18,.12,.18,.02);
            if(!owner.isCreative())stack.shrink(1);
            owner.level().playSound(null,pet.blockPosition(),SoundEvents.GENERIC_EAT,
                    SoundSource.NEUTRAL,.8f,1.15f);
        }
        return true;
    }
}

