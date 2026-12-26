package dev.yab1oko.bestbefore;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.player.Player;

public final class Caffeine extends MobEffect {
    Caffeine(){super(MobEffectCategory.BENEFICIAL,0xb67838);}

    public static float regeneration(Player player,float amount){
        var effect=player.getEffect(Rations.caffeine());
        return effect==null?amount:amount*(effect.getAmplifier()>0?2f:1.5f);
    }
}
