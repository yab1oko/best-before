package dev.yab1oko.bestbefore;

import java.lang.reflect.*;
import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.HitResult;

final class Thirst {
    private static final Map<ServerPlayer,Thirst> states=new WeakHashMap<>();
    private float last=Float.NaN,spent;
    private int sip;
    private static Method get;
    private static Field stamina;
    static void caffeinate(ServerPlayer p,boolean energy){
        if(!moves())return;
        p.addEffect(new MobEffectInstance(Rations.caffeine(),energy?1200:2400,energy?1:0,false,false,true));
        p.displayClientMessage(Component.translatable("message.bestbefore."+(energy?"energy":"coffee")),true);
    }
    static {
        try {
            Class<?> type=Class.forName("yblk.moves.parkour.ParkourPlayer",false,Thirst.class.getClassLoader());
            stamina=type.getField("stamina");
            get=type.getMethod("get",Player.class);
        } catch(ReflectiveOperationException | LinkageError ignored) { get=null; }
    }
    static boolean moves(){return get!=null;}
    static void sample(ServerPlayer p) {
        Thirst s=states.computeIfAbsent(p,key->new Thirst());
        if(get!=null) {
            try {
                float value=stamina.getFloat(get.invoke(null,p));
                if(Float.isFinite(value) && Float.isFinite(s.last))s.spent+=Math.max(0,s.last-value);
                s.last=value;
            } catch(ReflectiveOperationException | LinkageError ex){get=null;}
        }
        if(p.hasEffect(Rations.dysentery()) && p.getEffect(Rations.dysentery()).getDuration()%300==1
            && Rations.water(p)>0)pulse(p);
        s.sip(p);
    }
    private static void pulse(ServerPlayer p){Rations.hydrate(p,-1);}
    // Timer units are hundredths of a second. Only expenditure above 4/s counts.
    static int cost(ServerPlayer p,int water) {
        Thirst state=states.get(p);
        float extra=Math.min(5,Math.max(0,state.spent-4)*.16f);
        state.spent=0;
        Settings cfg=Settings.INSTANCE;
        double climate=p.level().dimension()==Level.NETHER?cfg.nether:
            p.level().getBiome(p.blockPosition()).is(net.minecraft.world.level.biome.Biomes.DESERT)?cfg.desert:1;
        return (int)Math.round(100*((p.isSprinting()?cfg.sprint:1)+extra)*(.4+.03*water)*climate*cfg.drain);
    }
    static int risk(Level level,net.minecraft.core.BlockPos pos){
        var biome=level.getBiome(pos);
        Settings cfg=Settings.INSTANCE;
        var override=biome.unwrapKey().map(k->cfg.biomeRisk.get(k.location().toString())).orElse(null);
        int chance;
        if(override!=null)chance=override;
        else if(biome.is(net.minecraft.world.level.biome.Biomes.SWAMP) ||
           biome.is(net.minecraft.world.level.biome.Biomes.MANGROVE_SWAMP))chance=cfg.swampRisk;
        else chance=biome.is(net.minecraft.tags.BiomeTags.IS_RIVER)?cfg.riverRisk:cfg.defaultRisk;
        // Zero in old item data means unknown origin. Preserve an explicit zero as -1.
        return chance<=0?-1:Math.min(100,chance);
    }
    static boolean atSource(Player p) {return source(p)!=null;}
    private static net.minecraft.core.BlockPos source(Player p) {
        if(!p.isShiftKeyDown() || !p.getMainHandItem().isEmpty() || !p.getOffhandItem().isEmpty()
            || p.isUnderWater() || p.isCreative() || p.isSpectator() || !p.isAlive())return null;
        var start=p.getEyePosition();
        var hit=p.level().clip(new ClipContext(start,start.add(p.getLookAngle().scale(2.6)),
                ClipContext.Block.OUTLINE,ClipContext.Fluid.SOURCE_ONLY,p));
        var pos=hit.getBlockPos();
        return hit.getType()==HitResult.Type.BLOCK && p.level().getFluidState(pos).is(FluidTags.WATER)
                && p.level().mayInteract(p,pos)?pos:null;
    }
    private void sip(ServerPlayer p) {
        if(!p.isShiftKeyDown()){sip=0;return;}
        if(sip<0)return;
        var pos=source(p);
        if(pos==null || Rations.water(p)>=20){sip=0;return;}
        if(++sip==1)p.displayClientMessage(Component.translatable("message.bestbefore.sip"),true);
        if(sip==30) {
            sip=-1;
            p.level().playSound(null,p.blockPosition(),SoundEvents.GENERIC_DRINK,SoundSource.PLAYERS,.7f,1);
            Rations.hydrate(p,1);
            contaminate(p,risk(p.level(),pos));
            p.displayClientMessage(Component.translatable("message.bestbefore.drank"),true);
        }
    }
    static void dirty(ServerPlayer p,int recorded){
        contaminate(p,recorded==0?Settings.INSTANCE.defaultRisk:recorded);
    }
    static void contaminate(ServerPlayer p,int chance) {
        if(!Settings.INSTANCE.thirst || chance<=0 || p.getRandom().nextInt(100)>=chance)return;
        if(!p.isCreative() && !p.isSpectator())
            p.addEffect(new MobEffectInstance(Rations.dysentery(),900,0));
    }
}

