package dev.yab1oko.bestbefore;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import java.util.*;

public final class HandMotion {
    private static final Spring[] SPRINGS = {new Spring(), new Spring()};
    private final PoseStack pose;
    private final MultiBufferSource buffers;
    private final int light;
    private VertexConsumer consumer;
    private float clock,volume=1,steep=1;
    private boolean customGlass;

    private HandMotion(PoseStack pose, MultiBufferSource buffers, int light) {
        this.pose=pose;
        this.buffers=buffers;
        this.light=light;
    }

    private static float smooth(float a,float b,float x) {
        float t=Mth.clamp((x-a)/(b-a),0,1);
        return t*t*(3-2*t);
    }

    public static boolean render(AbstractClientPlayer player, float partial, InteractionHand hand,
            float swing, ItemStack stack, float equip, PoseStack pose, MultiBufferSource buffers, int light) {
        if(player==null)return false;
        float scoop=scoopTime(player,partial);
        if(scoop>0) {
            if(hand==InteractionHand.MAIN_HAND)new HandMotion(pose,buffers,light).scoop(player,scoop);
            return true;
        }
        // Hide the vanilla arm only if the other hand is part of our animation.
        if(player.isUsingItem() && player.getUsedItemHand()!=hand) {
            ItemStack used=player.getUseItem();
            if(used.getItem() instanceof Provisions.Sealed seal &&
                    (stack.isEmpty() || seal.can && Provisions.knife(stack)))return true;
            if(stack.isEmpty() && scooping(used))return true;
        }
        if(stack.isEmpty())return false;
        var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
        var custom=BestBefore.bottle(stack);
        if(custom==null && !id.getNamespace().equals("bestbefore")) {
            // Features hides both first-person hands during its body pass. Our own
            // render replaces that pair, so keep the passive item in the other hand.
            if(!ours(player.getItemInHand(Provisions.opposite(hand))) ||
                    !showCompanion(player,stack,partial))return false;
            boolean right=(player.getMainArm()==HumanoidArm.RIGHT)==(hand==InteractionHand.MAIN_HAND);
            int side=right?1:-1;
            float x=side*(.43f-.06f*swing),y=-.24f-.54f*equip+.04f*swing;
            HandMotion renderer=new HandMotion(pose,buffers,light);
            renderer.arm(player,right,new Vector3f(x+side*.025f,y-.07f,-.58f),0);
            pose.pushPose();
            try{
                pose.translate(x,y,-.66f);
                pose.mulPose(Axis.YP.rotationDegrees(side*18));
                pose.scale(.73f,.73f,.73f);
                var context=right?net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                        :net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
                net.minecraft.client.Minecraft.getInstance().getItemRenderer()
                        .renderStatic(player,stack,context,!right,pose,buffers,player.level(),light,OverlayTexture.NO_OVERLAY,0);
            }finally{pose.popPose();}
            return true;
        }
        String name=heldName(stack,custom);
        boolean tin=name.startsWith("tin_");
        boolean flask=name.equals("canteen");
        boolean can=name.startsWith("can_")||name.startsWith("open_can_");
        boolean bar=Provisions.snack(name);
        boolean sachet=Provisions.sachet(name.replace("open_",""));
        boolean packet=bar||name.endsWith("chips")||Provisions.carton(name)||sachet;
        if(stack.getItem() instanceof LegacyFood)return false;
        boolean glass=name.replace("open_","").startsWith("glass_");
        boolean closed=stack.getItem() instanceof Provisions.Sealed;
        boolean right=(player.getMainArm()==HumanoidArm.RIGHT)==(hand==InteractionHand.MAIN_HAND);
        int side=right?1:-1;
        ItemStack other=player.getItemInHand(Provisions.opposite(hand));
        boolean knife=can && Provisions.knife(other);
        boolean active=player.isUsingItem() && player.getUsedItemHand()==hand && player.getUseItem().is(stack.getItem());
        boolean brewing=stack.getItem() instanceof Provisions.MealStep;
        int duration=stack.getItem() instanceof Provisions.Infusion?24:brewing?20:closed?(can||packet?20:14):32;
        float ticks=active?Math.max(0,duration-player.getUseItemRemainingTicks()+partial):0;
        boolean rain=active && stack.getItem() instanceof Provisions.Empty;
        if(rain)ticks=0;
        float time=closed||brewing||sachet?0:ticks;
        float opening=closed?smooth(0,5,ticks)*(1-smooth(duration-4,duration,ticks)):0;
        float lift=flask?smooth(6,15,time)*(1-smooth(24,31,time)):smooth(0,10,time)*(1-.45f*smooth(27,32,time));
        boolean snacking=active && other.isEmpty() && scooping(stack);
        if(snacking)lift*=.28f;
        float bite=lift*Mth.sin((time-2)*Mth.PI/4);
        float tear=closed?smooth(6,15,ticks):1;
        float strike=Mth.sin(Mth.sqrt(swing)*Mth.PI);
        float tilt=10+lift*(can||tin?53:packet?56:flask?91:109)+bite*4+opening*(can?15:3)-strike*28;
        float roll=side*(-5+opening*6-lift*(can||packet?7:21)+strike*16);
        if(Provisions.carton(name) && !closed)tilt+=14;
        float yaw=side*(15-lift*12+opening*3);
        float x=side*(.342f-.255f*lift-.246f*opening-.12f*strike);
        float y=-.177f-.55f*equip+.084f*lift+.055f*opening+.015f*bite+.055f*strike;
        float z=-.68f+.137f*lift-.085f*strike;
        String base=name.replace("open_","");
        boolean large=base.equals("can_beef")||base.equals("can_spaghetti")||base.equals("can_fish_soup");
        Snack snack=bar?shape(base):null;
        float scale=bar?(snack==CRACKER?.034f:snack==GRANOLA?.033f:.030f):packet?.027f:can?(large?.032f:.038f):.038f;
        if(flask)scale=.034f;
        if(sachet)scale=closed?.032f:.035f;
        if(tin)scale=name.startsWith("tin_large")?.032f:.038f;
        if(bar) {
            float eat=snacking?0:nibble(time);
            float motion=snacking?.26f*smooth(0,5,time):eat;
            float pull=pulse(ticks,4,11,18)*(closed?1:0);
            tear=closed?smooth(5,16,ticks):1;
            float slant=snack==GRANOLA?37:snack==CRACKER?21:snack.pouch?9:26;
            roll=side*(slant*(1-opening*.72f)-motion*12-pull*7+strike*24);
            tilt=snack.pouch?14:snack==CRACKER?12:9;
            tilt+=motion*(snack==CRACKER?34:20)+pull*7-strike*25;
            yaw=side*(18-12*motion-10*opening+5*Mth.sin(time*.4f));
            x=side*(.308f-.19f*opening-.279f*motion+.022f*pull-.09f*strike);
            y=-.186f-.5f*equip+.062f*opening+.141f*motion-.02f*pull;
            z=-.573f-.11f*opening+.228f*eat-.07f*strike;
        } else {
            // Sit the base in the palm and leave the front label unobstructed.
            if((can||tin)&&!closed) {
                tilt+=19*(1-lift);
                y+=.024f*(1-lift);
            }
            if(!can&&!packet&&!tin) y+=.044f*(1-lift);
            roll+=side*(packet?11:8)*(1-opening)*(1-lift);
            x-=side*.024f*(1-lift);
            y-=.018f*(1-lift);
            z+=.034f;
        }
        float transfer=0;
        boolean packetSource=false;
        if(player.isUsingItem() && player.getUseItem().getItem() instanceof Provisions.MealStep step){
            float brew=20-player.getUseItemRemainingTicks()+partial;
            float meet=smooth(0,7,brew)*(1-smooth(15,20,brew));
            float pour=smooth(4,9,brew)*(1-smooth(13,19,brew));
            packetSource=step instanceof Provisions.Brew;
            time=0;
            if(active==packetSource) {
                transfer=brew;
                // Keep the spout above the same point regardless of the vessel's length.
                float angle=packetSource?127:tin?103:114;
                float neck=packetSource?2.45f:tin?3:flask?5:glass?3.5f:4.75f;
                float edge=tin?(name.startsWith("tin_large")?2.9f:1.9f):0;
                float rad=angle*Mth.DEG_TO_RAD;
                float dx=scale*(neck*Mth.sin(rad)+edge*Mth.cos(rad));
                float dy=scale*(edge*Mth.sin(rad)-neck*Mth.cos(rad));
                x=Mth.lerp(meet,x,side*(.056f+dx+.072f*(1-pour)));
                y=Mth.lerp(meet,y,.019f+dy);
                z=Mth.lerp(meet,z,-.646f);
                roll=Mth.lerp(meet,roll,side*(4+(angle-4)*pour));
                tilt=Mth.lerp(meet,tilt,0);
                yaw*=1-meet;
                tear=smooth(2,7,brew);
            } else {
                x=Mth.lerp(meet,x,side*.037f);
                y=Mth.lerp(meet,y,-.195f);
                roll*=1-meet;
                tilt=Mth.lerp(meet,tilt,21);
            }
        }
        // Hang the filter on the inner side of the hand, clear of the wrist.
        boolean filter=sachet && !closed && base.equals("tea_bag");
        if(filter){
            x-=side*.068f;
            y+=.016f;
            roll-=side*9;
            yaw=-side*8;
            tilt=3;
        }
        float mixing=mixTime(player,partial);
        if(mixing>0){
            float meet=smooth(0,7,mixing)*(1-smooth(18,24,mixing));
            float dip=smooth(6,10,mixing)*(1-smooth(15,19,mixing));
            if(active){
                boolean tea=base.equals("tea_bag");
                x=Mth.lerp(meet,x,side*(tea?-.045f:.026f));
                float depth=.14f*(1-WaterHandling.fraction(other));
                y=Mth.lerp(meet,y,.026f)-(tea?(.151f+depth+.017f*Mth.sin(mixing*1.6f))*dip:0);
                z=Mth.lerp(meet,z,-.62f);
                tilt=Mth.lerp(meet,tilt,3);
                roll=Mth.lerp(meet,roll,side*(tea?3:132+7*Mth.sin(mixing*2)));
            }else{
                x=Mth.lerp(meet,x,side*.045f);
                y=Mth.lerp(meet,y,-.19f);
                z=Mth.lerp(meet,z,-.62f);
                tilt=Mth.lerp(meet,tilt,24);
                roll*=1-meet;
            }
        }
        if(rain) {
            tilt=player.getViewXRot(partial);
            roll=0;
            y+=.07f;
        }
        HandMotion renderer=new HandMotion(pose,buffers,light);
        renderer.clock=player.tickCount+partial;
        renderer.volume=WaterHandling.fraction(stack);
        if(transfer>0){
            renderer.transfer(side,transfer,packetSource?((Provisions.Brew)stack.getItem()).key:null);
            if(stack.getItem() instanceof Provisions.Drink d)
                renderer.volume=Math.max(0,renderer.volume-4f*smooth(9,15,transfer)/WaterHandling.capacity(d.type));
        }
        renderer.steep=Steeping.progress(stack,player.level());
        float lid=closed?lidAngle(ticks,knife):111;
        float uncap=closed?smooth(5,12,ticks):1;
        var rotation=new org.joml.Quaternionf().rotateZ(roll*Mth.DEG_TO_RAD)
            .rotateX(tilt*Mth.DEG_TO_RAD).rotateY(yaw*Mth.DEG_TO_RAD);
        float r=bar?snack.w*.5f:packet?4:can?(small(base)?2.5f:large?3:2):1.5f;
        float palmX=bar?r*.79f:packet?2.45f:can?r*.97f:2.52f;
        float palmY=bar?-snack.h*.56f:packet?-4.15f:can?(small(base)?-2f:-3.64f):-3.6f;
        if(base.equals("gum"))palmY*=.63f;
        if(tin || can){
            boolean tiny=tin?name.startsWith("tin_small"):small(base);
            boolean wide=large||name.startsWith("tin_large");
            palmX=tiny?3.72f:wide?4.05f:3.02f;
            // The shallow tin exposes its floor. Keep the corner of the sleeve under it.
            palmY=tiny?-4.48f:wide?-5.1f:-4.85f;
        }
        if(flask){palmX=5.1f;palmY=-3.6f;}
        if(!can&&!tin&&!packet&&!flask){
            palmX=(base.equals("milk")||base.equals("sour_milk"))?3.92f:sodaCan(base)?3.04f:3.47f;
            palmY=glass?-3.2f:sodaCan(base)?-5.06f:-3.85f;
        }
        if(Provisions.carton(base)){palmX=4.2f;palmY=-5.4f;}
        if(sachet){
            palmX=filter?3.48f+.48f*(1-smooth(0,7,mixing)):3.2f;
            palmY=filter?2.95f:-2.7f;
        }
        Vector3f grip=new Vector3f(side*palmX,palmY,packet?-.45f:.74f).mul(scale).rotate(rotation).add(x,y,z);
        if(!packet)grip.x+=side*(.015f+.075f*lift);
        renderer.arm(player,right,grip,bar?side*15:0);
        if(snacking) {
            // Two dips into the packet. A crisp leaves the bag only on the upward stroke.
            float phase=(time+1)%16;
            float into=smooth(0,4,phase);
            float mouth=smooth(4,11,phase);
            float back=smooth(11,16,phase);
            Vector3f edge=new Vector3f(-side*(bar?.9f:1.7f),bar?snack.h*.5f:5.2f,.2f).mul(scale).rotate(rotation).add(x,y,z);
            Vector3f rest=new Vector3f(-side*.51f,-.41f,-.56f);
            Vector3f tip=new Vector3f(rest).lerp(edge,into)
                    .lerp(new Vector3f(-side*.03f,-.125f,-.29f),mouth).lerp(rest,back);
            tip.y+=.073f*Mth.sin(mouth*Mth.PI);
            renderer.arm(player,!right,new Vector3f(tip).add(-side*.067f,.01f,0),side*mouth*28);
            if(phase>4 && phase<11) {
                pose.pushPose();
                pose.translate(tip.x,tip.y+.036f,tip.z+.013f);
                pose.mulPose(Axis.ZP.rotationDegrees(25*side));
                pose.mulPose(Axis.XP.rotationDegrees(-24));
                pose.scale(.014f,.014f,.014f);
                renderer.handful(base);
                pose.popPose();
            }
        }
        if(closed && active && (other.isEmpty()||knife)) {
            float reach=smooth(0,5,ticks)*(1-smooth(can||packet?15:10,duration,ticks));
            float arc=lid*Mth.DEG_TO_RAD;
            Vector3f target;
            if(can) {
                float distance=r*1.68f;
                target=new Vector3f(-side*.65f*r,(small(base)?1:3)+distance*Mth.sin(arc),distance*Mth.cos(arc)-r);
                if(knife)target.x+=side*.55f*Mth.sin(ticks*1.8f);
            } else if(bar) {
                target=new Vector3f(-side*(r*.55f+tear*(snack.w+.8f)),snack.h*.5f+.5f+
                        1.25f*Mth.sin(tear*Mth.PI)-tear*tear*2,0);
            } else if(Provisions.carton(base) && !base.endsWith("_food") && !base.equals("paprika_chips")) {
                float angle=tear*2.35f;
                target=new Vector3f(-side*1.35f,5+2*Mth.sin(angle),2-2*Mth.cos(angle));
            } else if(sachet) {
                target=new Vector3f(-side*(2.25f+tear*1.5f),2.65f+tear*1.7f,.1f);
            } else if(packet) {
                target=new Vector3f(-side*(r*.54f+tear*r),6+tear*2,.4f);
            } else if(Beverage.hasTab(base)) {
                float tab=tabAngle(ticks)*Mth.DEG_TO_RAD;
                float length=base.equals("energy_drink")?.9f:1.35f;
                target=new Vector3f(-side*.4f,3.67f+length*Mth.sin(tab),length*Mth.cos(tab));
            } else if((base.equals("milk")||base.equals("sour_milk"))) {
                target=new Vector3f(-side*(.45f+uncap*2.35f),4.8f+uncap*1.35f,1.3f+uncap);
            } else target=new Vector3f(-side*(.55f+uncap*2.7f),(glass?3.9f:5.1f)+uncap*1.6f,0);
            target.mul(scale).rotate(rotation).add(x-side*(1-reach)*.98f,y-(1-reach)*.25f,z);
            if(knife)renderer.knife(player,other,target,side,ticks);
            else renderer.arm(player,!right,target.add(-side*.038f,.041f,0),can||packet||Beverage.hasTab(base)?0:side*105*smooth(3,10,ticks));
        }
        pose.pushPose();
        try {
            pose.translate(x,y,z);
            pose.mulPose(rotation);
            pose.scale(scale,scale,scale);
            if(sodaCan(base))
                renderer.soda(base,closed,ticks);
            else if(base.equals("paprika_chips"))renderer.packet(base,tear,time);
            else if(Provisions.carton(base))renderer.carton(base,tear,time,side);
            else if(sachet)renderer.sachet(base,closed,tear,side,mixing);
            else if(stack.getItem() instanceof Provisions.Brew)renderer.pack(base,active?tear:0);
            else if(custom!=null || tin || flask || Beverage.find(base)!=null) {
                Spring spring=SPRINGS[right?0:1];
                spring.update(player,partial,tilt,roll);
                Vector3f n=new Vector3f(0,1,0);
                if(tin){
                    // The view model angles cans towards the camera to reveal the lip.
                    // Subtract that presentation angle before applying gravity and inertia.
                    n.rotateZ(-roll*Mth.DEG_TO_RAD).rotateX((27-tilt)*Mth.DEG_TO_RAD).rotateY(-yaw*Mth.DEG_TO_RAD);
                    n.add(spring.x*.65f,0,spring.z*.65f).normalize();
                } else n.rotate(rotation.conjugate()).add(spring.x,0,spring.z).normalize();
                if(custom!=null)renderer.scriptedBottle(custom,time,side,n);
                else if(tin)renderer.tin(name,time,n,player,mixing,side,false);
                else renderer.vessel(base,flask?Canteen.balance(stack):0,flask?flaskTime(player,partial,ticks):ticks,closed,side,n);
            }
            else if(bar) renderer.wrapper(base,tear,time,side);
            else if(packet) renderer.packet(base,tear,time);
            else if(can) renderer.can(base,time,lid,false);
            else {
                Spring spring=SPRINGS[right?0:1];
                spring.update(player,partial,tilt,roll);
                renderer.bottle(glass,name.endsWith("_water"),time,spring,yaw,tilt,roll,
                    name.contains("dirty"),closed,uncap,side,ticks);
            }
            renderer.heldSteam(stack,player,time,small(base),side,false);
        } finally { pose.popPose(); }
        return true;
    }

    private static boolean drawingHand;
    private static final java.lang.reflect.Method RFP=bodyPass();
    private static final java.lang.reflect.Method RFP_BODY=bodyVisibility();
    private static java.lang.reflect.Method bodyVisibility(){
        try {
            return Class.forName("yblk.features.rfp.RealFirstPerson",false,HandMotion.class.getClassLoader())
                    .getMethod("shouldRenderBody",float.class);
        } catch(ReflectiveOperationException | LinkageError absent){return null;}
    }
    private static boolean showCompanion(AbstractClientPlayer player,ItemStack held,float partial){
        if(RFP==null || RFP_BODY==null || player.isVisuallySwimming() || player.isFallFlying() ||
                held.getItem() instanceof net.minecraft.world.item.MapItem ||
                held.getUseAnimation()!=net.minecraft.world.item.UseAnim.NONE)return false;
        try {return (boolean)RFP_BODY.invoke(null,partial);}catch(ReflectiveOperationException ignored){return false;}
    }
    private static java.lang.reflect.Method bodyPass(){
        try {
            return Class.forName("yblk.features.rfp.FpBodyRenderer",false,HandMotion.class.getClassLoader()).getMethod("isRendering");
        } catch(ReflectiveOperationException | LinkageError absent){return null;}
    }
    private static boolean delegated(AbstractClientPlayer p){
        if(RFP==null || drawingHand || p!=net.minecraft.client.Minecraft.getInstance().player ||
            !(ours(p.getMainHandItem())||ours(p.getOffhandItem())||scoopTime(p,0)>0))return false;
        try {return (boolean)RFP.invoke(null);}catch(ReflectiveOperationException ignored){return false;}
    }
    private static String heldName(ItemStack stack,BestBefore.Bottle bottle) {
        if(stack.getItem() instanceof Steeping pending)return pending.result;
        if(stack.getItem() instanceof Provisions.LoadedMeal meal)return meal.key;
        if(bottle!=null)return bottle.type()+"_open_bottle";
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().replace("hot_can_","open_can_");
    }
    private static boolean ours(ItemStack stack) {
        return !stack.isEmpty() && (BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("bestbefore") || BestBefore.bottle(stack)!=null);
    }
    private static float mixTime(AbstractClientPlayer player,float partial){
        return player.isUsingItem() && player.getUseItem().getItem() instanceof Provisions.Infusion
            ?elapsed(player,partial):0;
    }
    private static boolean small(String name) {
        return Provisions.smallCan(name);
    }
    // When the other hand is brewing, open the flask before it tilts and
    // close it on the way back. Only use the lid phase of the sip animation.
    private static float flaskTime(AbstractClientPlayer player,float partial,float sipTime){
        if(!player.isUsingItem() || !(player.getUseItem().getItem() instanceof Provisions.LoadedMeal))return sipTime;
        float progress=elapsed(player,partial);
        return Math.min(7,Math.min(progress,20-progress)*1.4f);
    }

    private static float elapsed(AbstractClientPlayer p,float partial) {
        ItemStack used=p.getUseItem();
        int duration=used.getItem() instanceof Provisions.Infusion?24:used.getItem() instanceof Provisions.MealStep?20:used.getItem() instanceof Provisions.Sealed seal?(seal.can||seal.packet?20:14):32;
        return Mth.clamp(duration-p.getUseItemRemainingTicks()+partial,0,duration);
    }
    public static void posePlayer(net.minecraft.client.model.PlayerModel<?> model,AbstractClientPlayer p,float partial) {
        if(drawingHand)return;
        if(delegated(p)){
            model.rightArm.visible=model.leftArm.visible=model.rightSleeve.visible=model.leftSleeve.visible=false;
            return;
        }
        float scoop=scoopTime(p,partial);
        if(scoop>0) {
            float reach=smooth(0,10,scoop)*(1-smooth(30,38,scoop));
            float raise=smooth(11,28,scoop);
            for(int side:new int[]{1,-1}){
                var arm=side==1?model.rightArm:model.leftArm;
                arm.xRot=Mth.lerp(reach,arm.xRot,-.83f-raise*.98f);
                arm.yRot=Mth.lerp(reach,arm.yRot,-side*.51f);
                arm.zRot=Mth.lerp(reach,arm.zRot,side*.1f);
            }
            model.rightSleeve.copyFrom(model.rightArm);
            model.leftSleeve.copyFrom(model.leftArm);
            return;
        }
        // Use the same hand-space grip for the arm and its item, in either hand.
        boolean mainRight=p.getMainArm()==HumanoidArm.RIGHT;
        float frame=Mth.clamp(partial,0,1);
        for(int i=0;i<2;i++){
            boolean right=i==0;
            InteractionHand hand=right==mainRight?InteractionHand.MAIN_HAND:InteractionHand.OFF_HAND;
            ItemStack held=p.getItemInHand(hand);
            if(!ours(held) || held.getItem() instanceof LegacyFood)continue;
            String base=heldName(held,BestBefore.bottle(held)).replace("open_","");
            float t=p.isUsingItem() && p.getUsedItemHand()==hand?elapsed(p,frame):0;
            int side=right?1:-1;
            var grip=grip(p,held,base,side,t,frame);
            var arm=right?model.rightArm:model.leftArm;
            arm.xRot=-grip.pitch;
            arm.yRot=-grip.yaw;
            arm.zRot=0;
            (right?model.rightSleeve:model.leftSleeve).copyFrom(arm);
            if(grip.reach>0){
                var pull=right?model.leftArm:model.rightArm;
                pull.xRot=Mth.lerp(grip.reach,pull.xRot,-grip.pullPitch);
                pull.yRot=Mth.lerp(grip.reach,pull.yRot,-grip.pullYaw);
                pull.zRot*=1-grip.reach;
                (right?model.leftSleeve:model.rightSleeve).copyFrom(pull);
            }
        }
    }

    private static boolean largeCan(String base) {
        return base.startsWith("tin_large")||base.equals("can_beef")||base.equals("can_spaghetti")||base.equals("can_fish_soup");
    }

    // Model pixels measured from the shoulder. The inner face of the fist grips the side
    // of the object. Rotation about this axis leaves the contact surface in place.
    private record Grip(float pitch,float yaw,float across,float along,float height,
                        float tilt,float scale,float reach,float pullPitch,float pullYaw,float bite) {}

    private static Grip grip(AbstractClientPlayer p,ItemStack held,String base,int side,float t,float partial){
        if(held.getItem() instanceof Provisions.Empty)t=0;
        boolean closed=held.getItem() instanceof Provisions.Sealed;
        boolean can=base.startsWith("can_"), tin=base.startsWith("tin_");
        boolean soda=sodaCan(base),small=small(base)||base.startsWith("tin_small"),big=largeCan(base);
        boolean pack=base.endsWith("chips")||Provisions.carton(base);
        boolean bar=Provisions.snack(base),flask=base.equals("canteen");
        boolean milk=(base.equals("milk")||base.equals("sour_milk"));
        boolean brewing=held.getItem() instanceof Provisions.Brew;
        boolean dry=Provisions.sachet(base) || brewing;
        boolean filter=!closed && base.equals("tea_bag");
        float scale=pack?.485f:bar?.535f:big||flask?.56f:.64f;
        float width=pack?4:bar?shape(base).w*.5f:big||flask?3:small||dry?2.5f:
                base.equals("energy_drink")?1.5f:can||tin||soda||milk?2:1.55f;
        float top=pack?5:bar?shape(base).h*.5f:small?1:can||tin||dry?3:soda?3.5f:
                flask?5:milk?4.7f:base.startsWith("glass")?4.5f:5.5f;
        float across=1+scale*(filter?1.69f:width)-.18f;
        float along=8.94f;
        float height=small?.82f:bar?1.38f:pack?1.16f:.96f;
        float yaw=side*(pack?-.185f:big||flask?-.09f:-.035f);
        float walk=p.walkAnimation.speed(partial)*Mth.cos(p.walkAnimation.position(partial)*.6662f);
        float pitch=.92f+side*.105f*walk;
        float tilt=small?-.16f:pack||bar?-.22f:-.13f;
        float reach=0,pullPitch=0,pullYaw=0,bite=0;
        if(p.isUsingItem() && p.getUseItem().getItem() instanceof Provisions.MealStep){
            float progress=elapsed(p,partial);
            float converge=pulse(progress,0,10,20);
            pitch+=converge*(tin && !base.endsWith("_water")?.08f:.53f);
            yaw+=side*converge*.3f;
            tilt+=tin && !base.endsWith("_water")?0:1.75f*converge;
            t=0;
        }
        float mix=mixTime(p,partial);
        if(mix>0){
            float meet=smooth(0,7,mix)*(1-smooth(18,24,mix));
            float dip=smooth(6,10,mix)*(1-smooth(15,19,mix));
            float depth=1-WaterHandling.fraction(p.getItemInHand(Provisions.opposite(p.getUsedItemHand())));
            float raise=filter?1.76f-(.39f+.32f*depth)*dip:1.83f;
            pitch=Mth.lerp(meet,pitch,dry?raise:1.04f);
            yaw=Mth.lerp(meet,yaw,side*(filter?.372f:dry?.31f:.22f));
            tilt*=1-meet;
            t=0;
        }
        if(t>0){
            float headYaw=Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(partial,p.yHeadRotO,p.yHeadRot)
                    -Mth.rotLerp(partial,p.yBodyRotO,p.yBodyRot))*Mth.DEG_TO_RAD,-1.15f,1.15f);
            float headPitch=Mth.clamp(p.getViewXRot(partial)*Mth.DEG_TO_RAD,-.62f,.62f);
            boolean free=(side==1?p.getMainArm()==HumanoidArm.RIGHT:p.getMainArm()==HumanoidArm.LEFT)
                    ?p.getOffhandItem().isEmpty():p.getMainHandItem().isEmpty();
            boolean scoop=!closed && (can||scooping(held)) && free;
            if(closed || scoop){
                int duration=scoop?32:can||pack||bar||dry?20:14;
                float lift=smooth(0,5,t)*(1-smooth(duration-5,duration,t));
                pitch=Mth.lerp(lift,pitch,1.14f+headPitch*-.14f);
                yaw=Mth.lerp(lift,yaw,side*(pack?.07f:.18f)-headYaw*.12f);
                tilt=Mth.lerp(lift,tilt,small?-.18f:-.035f);
                if(free){
                    float phase=scoop?t%16:t;
                    reach=smooth(0,5,t)*(1-smooth(duration-5,duration,t));
                    float pick=scoop?smooth(4,9,phase)*(1-smooth(11,16,phase)):0;
                    float pull=closed?pulse(phase,3,7,12):0;
                    float eatingPitch=1.72f-headPitch*.34f;
                    pullPitch=Mth.lerp(pick,1.24f+(scale*top+height)*.103f+pull*.14f,eatingPitch);
                    // Align the pinch with the centre of the face in the head's
                    // horizontal plane, including the offset of the far shoulder.
                    float forward=BITE_REACH*Mth.sin(eatingPitch)+BITE_HEIGHT*Mth.cos(eatingPitch);
                    float pinchYaw=aimAtFace(headYaw,side,BITE_INSET,forward);
                    pullYaw=Mth.lerp(pick,-side*.78f-headYaw*.12f,pinchYaw);
                    if(scoop)bite=smooth(4,6,phase)*(1-smooth(11,12,phase));
                }
            }else{
                // Solve for the rim at the lips. Turn the whole arm inward, avoiding
                // the separate yaw and roll that used to spin the label across the face.
                float lift=smooth(0,9,t)*(1-smooth(25,32,t));
                float sip=smooth(2,11,t)*(1-smooth(23,31,t));
                float beat=bar?nibble(t):.5f-.5f*Mth.cos((t-11)*.85f);
                if(bar)height+=lift*(base.equals("hardtack")?.48f:1.05f);
                float targetTilt=(bar?.42f:can||pack?.92f:1.04f)+beat*(bar?.16f:.10f);
                tilt=Mth.lerp(sip,tilt,targetTilt);
                float face=4.23f*Mth.cos(headPitch)+1.55f*Mth.sin(headPitch);
                float x=5*side-face*Mth.sin(headYaw);
                float z=face*Mth.cos(headYaw);
                float dist=Mth.sqrt(x*x+z*z);
                float tangent=Mth.sqrt(Math.max(.01f,dist*dist-across*across));
                float aim=(float)(Math.atan2(x,z)-Math.atan2(side*across,tangent));
                float lip=bar?.12f:Math.min(.85f,width*scale*.68f);
                // As the wrapper empties, bring the remaining edge closer with each bite.
                float h=top*scale;
                if(bar)h-=Math.min(1.6f,h*.65f)*smooth(8,27,t);
                float up=3.45f-4.1f*Mth.sin(headPitch)-h*Mth.cos(targetTilt)+lip*Mth.sin(targetTilt);
                float forward=tangent+h*Mth.sin(targetTilt)+lip*Mth.cos(targetTilt);
                float length=Mth.clamp(Mth.sqrt(Math.max(.01f,up*up+forward*forward-height*height)),6.15f,9.3f);
                float targetPitch=Mth.HALF_PI+(float)(Math.atan2(up,forward)-Math.atan2(height,length));
                if(bar){
                    float edge=length*Mth.sin(targetPitch)+height*Mth.cos(targetPitch)-h*Mth.sin(targetTilt);
                    aim=-aimAtFace(-headYaw,side,across,edge);
                }
                pitch=Mth.lerp(lift,pitch,targetPitch);
                yaw=Mth.lerp(lift,yaw,aim);
                along=Mth.lerp(lift,along,length);
            }
        }
        return new Grip(pitch,yaw,across,along,height,tilt,scale/16,reach,pullPitch,pullYaw,bite);
    }

    private static final float BITE_REACH=7.95f, BITE_HEIGHT=2.38f, BITE_INSET=1.65f;

    private static float aimAtFace(float yaw,int side,float inset,float forward){
        float radius=Mth.sqrt(inset*inset+forward*forward);
        float offset=5*Mth.cos(yaw);
        return -yaw+side*(float)(Math.atan2(inset,forward)-Math.asin(Math.min(.99f,offset/radius)));
    }


    public static boolean third(AbstractClientPlayer p,ItemStack stack,net.minecraft.world.item.ItemDisplayContext context,
            boolean left,PoseStack pose,MultiBufferSource buffers,int light) {
        if(context!=net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_LEFT_HAND &&
           context!=net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)return false;
        if(delegated(p))return true;
        if(!ours(stack)||stack.getItem() instanceof LegacyFood)return false;
        var custom=BestBefore.bottle(stack);
        String name=heldName(stack,custom);
        boolean closed=stack.getItem() instanceof Provisions.Sealed;
        boolean active=p.isUsingItem() && p.getUseItem().is(stack.getItem())
                && left==((p.getMainArm()==HumanoidArm.LEFT)==(p.getUsedItemHand()==InteractionHand.MAIN_HAND));
        String base=name.replace("open_","");
        float t=active?elapsed(p,net.minecraft.client.Minecraft.getInstance().getFrameTime()):0;
        int side=left?-1:1;
        float partial=net.minecraft.client.Minecraft.getInstance().getFrameTime();
        Grip grip=grip(p,stack,base,side,t,partial);
        HandMotion renderer=new HandMotion(pose,buffers,light);
        renderer.clock=p.tickCount+partial;
        renderer.volume=WaterHandling.fraction(stack);
        renderer.steep=Steeping.progress(stack,p.level());
        pose.pushPose();
        try {
            // Recover arm-local axes from ItemInHandLayer, whose translation is
            // (-side, 10, -2) model pixels. Grip at the middle of the fist.
            pose.mulPose(Axis.YP.rotationDegrees(180));
            if(grip.bite>0)renderer.thirdBite(base,side,grip);
            pose.translate(side*(1+grip.across)/16,(grip.height-2)/16,(grip.along-10)/16);
            pose.mulPose(Axis.XP.rotation(grip.pitch-Mth.HALF_PI-grip.tilt));
            pose.scale(grip.scale,grip.scale,grip.scale);
            float tear=closed?smooth(6,15,t):1,time=closed || stack.getItem() instanceof Provisions.MealStep?0:t;
            Vector3f normal=new Vector3f(0,1,0).rotateX(grip.tilt);
            if(custom!=null)renderer.scriptedBottle(custom,time,side,normal);
            else if(sodaCan(base))renderer.soda(base,closed,t);
            else if(base.startsWith("tin_"))renderer.tin(base,time,normal,p,mixTime(p,partial),side,true);
            else if(base.startsWith("can_")){
                boolean knife=Provisions.knife(p.getItemInHand(Provisions.opposite(p.getUsedItemHand())));
                // Tuck the lid away from the face when the other hand is occupied.
                float fold=grip.reach>0?0:54*smooth(0,8,time)*(1-smooth(25,32,time));
                renderer.can(base,time,closed?lidAngle(t,knife):111+fold,true);
            } else if(base.endsWith("chips"))renderer.packet(base,tear,time);
            else if(Provisions.carton(base))renderer.carton(base,tear,time,side);
            else if(Provisions.sachet(base)){
                if(!closed && base.equals("instant_coffee"))
                    pose.mulPose(Axis.ZP.rotationDegrees(side*135*smooth(0,7,t)*(1-smooth(18,24,t))));
                renderer.sachet(base,closed,tear,side,mixTime(p,partial));
            }
            else if(stack.getItem() instanceof Provisions.Brew)renderer.pack(base,active?smooth(2,7,t):0);
            else if(base.equals("canteen")||Beverage.find(base)!=null)
                renderer.vessel(base,base.equals("canteen")?Canteen.balance(stack):0,
                    base.equals("canteen")?flaskTime(p,partial,t):t,closed,side,normal);
            else if(Provisions.snack(base))renderer.wrapper(base,closed?smooth(5,16,t):1,time,side);
            else renderer.bottle(base.startsWith("glass"),base.endsWith("_water"),time,
                new Spring(),0,-grip.tilt*Mth.RAD_TO_DEG,0,name.contains("dirty"),closed,smooth(5,12,t),side,t);
            renderer.heldSteam(stack,p,time,small(base),side,true);
        }finally{pose.popPose();}
        return true;
    }

    private void thirdBite(String base,int side,Grip grip){
        pose.pushPose();
        try {
            // Walk back to the shoulder and across to the hand taking the bite.
            pose.translate(side/16f,-2/16f,-10/16f);
            pose.mulPose(Axis.XP.rotation(grip.pitch-Mth.HALF_PI));
            pose.mulPose(Axis.YP.rotation(-grip.yaw));
            pose.translate(side*10/16f,0,0);
            pose.mulPose(Axis.YP.rotation(grip.pullYaw));
            pose.mulPose(Axis.XP.rotation(-grip.pullPitch));
            pose.translate(-side*BITE_INSET/16,-BITE_REACH/16,BITE_HEIGHT/16);
            pose.mulPose(Axis.XP.rotation(grip.pullPitch));
            float size=.0375f*grip.bite;
            pose.scale(size,size,size);
            if(base.startsWith("can_")){
                texture(base+"_food");
                panel(3,2,0,1,1,3,0xffffff);
                pose.mulPose(Axis.YP.rotationDegrees(90));
                panel(2,2,0,2,1,3,0xdddddd);
            }else handful(base);
        }finally{pose.popPose();}
    }



    private void panel(float width,float height,float z,float u,float v,float span,int color) {
        panel(width,height,z,u,v,span,color,width);
    }
    private void panel(float width,float height,float z,float u,float v,float span,int color,float pixels) {
        float x=width/2,y=height/2;
        vertex(-x,-y,z,u/32,(v+span)/32,color,255);
        vertex(x,-y,z,(u+pixels)/32,(v+span)/32,color,255);
        vertex(x,y,z,(u+pixels)/32,v/32,color,255);
        vertex(-x,y,z,u/32,v/32,color,255);
    }
    private void horizontal(float w,float depth,float y,float u,float v,int color) {
        float x=w/2,z=depth/2;
        vertex(-x,y,-z,u/32,v/32,color,255);
        vertex(-x,y,z,u/32,(v+depth)/32,color,255);
        vertex(x,y,z,(u+w)/32,(v+depth)/32,color,255);
        vertex(x,y,-z,(u+w)/32,v/32,color,255);
    }
    private record Snack(int w,int h,int d,int exposed,boolean pouch) {}
    private static final Snack CRACKER=new Snack(6,6,2,6,false);
    private static final Snack RUSKS=new Snack(6,7,3,1,true);
    private static final Snack CHOCOLATE=new Snack(5,9,1,5,false);
    private static final Snack GRANOLA=new Snack(3,9,2,5,false);
    private static final Snack JERKY=new Snack(6,8,2,1,true);
    private static Snack shape(String base) {
        return switch(base) {
            case "hardtack","cookies","moldy_bread" -> CRACKER;
            case "rusks" -> RUSKS;
            case "chocolate" -> CHOCOLATE;
            case "energy_bar","gum","sausage","spoiled_sausage" -> GRANOLA;
            case "jerky" -> JERKY;
            default -> throw new IllegalArgumentException(base);
        };
    }

    private static boolean scooping(ItemStack stack) {
        if(stack.isEmpty())return false;
        var id=BuiltInRegistries.ITEM.getKey(stack.getItem());
        return id.getNamespace().equals("bestbefore") && switch(id.getPath()) {
            case "open_chips","open_rusks","open_jerky","open_corn_flakes","open_sunflower_seeds",
                 "open_paprika_chips","open_cat_food","open_dog_food","open_soft_cat_food","open_soft_dog_food" -> true;
            default -> false;
        };
    }
    private static float pulse(float t,float start,float peak,float end) {
        return smooth(start,peak,t)*(1-smooth(peak,end,t));
    }
    private static float nibble(float t) {
        return pulse(t,0,9,15)+pulse(t,12,18,23)+pulse(t,20,27,32);
    }

    // Render a solid vertical slice, keeping texels attached to the food as it is bitten.
    private void portion(Snack s,int x,int width,float lo,float hi,boolean food) {
        if(hi-lo<.001f)return;
        float h=hi-lo,d=s.d, v=(food?16:0)+s.h-hi;
        pose.pushPose();
        pose.translate(x+(width-s.w)*.5f,(lo+hi-s.h)*.5f,0);
        panel(width,h,d/2,x,v,h,0xffffff);
        pose.mulPose(Axis.YP.rotationDegrees(90));
        panel(d,h,width/2f,2*s.w,v,h,0xe3e3e3);
        pose.mulPose(Axis.YP.rotationDegrees(90));
        panel(width,h,d/2,2*s.w-x-width,v,h,0xffffff);
        pose.mulPose(Axis.YP.rotationDegrees(90));
        panel(d,h,width/2f,2*s.w+d,v,h,0xe3e3e3);
        pose.mulPose(Axis.YP.rotationDegrees(90));
        horizontal(width,d,h/2,x,(food?16:0)+s.h,0xffffff);
        horizontal(width,d,-h/2,s.w+x,(food?16:0)+s.h,0xbcbcbc);
        pose.popPose();
    }

    private void wrapper(String base,float tear,float time,int side) {
        Snack s=shape(base);
        if(base.equals("gum"))pose.scale(1,.63f,.54f);
        texture(base);
        float peel=smooth(.19f,.94f,tear);
        float cover=s.h-s.exposed*peel;
        portion(s,0,s.w,0,cover,false);
        if(s.pouch) {
            float left=1-.36f*smooth(4,6,time)-.6f*smooth(20,22,time);
            portion(s,0,s.w,cover,cover+peel*left,true);
        } else if(time<8) {
            portion(s,0,s.w,cover,s.h,true);
        } else {
            // Alternating corners leave a bite mark instead of shrinking the entire model.
            int bites=time<17?1:time<26?2:3;
            for(int x=0;x<s.w;x++) {
                int col=side>0?x:s.w-1-x;
                float lost=bites==1?(col<s.w/2f?2:col==s.w/2?1:0)
                        :bites==2?(col<s.w/2f?2:3):s.exposed*(col==s.w-1?.74f:.91f);
                portion(s,x,1,cover,s.h-lost,true);
            }
        }
        if(tear<1) {
            pose.pushPose();
            pose.translate(-side*tear*(s.w+.8f),s.h/2f+.5f+1.25f*Mth.sin(tear*Mth.PI)-tear*tear*2,0);
            pose.mulPose(Axis.ZP.rotationDegrees(side*tear*48));
            panel(s.w,1,0,0,13,1,0xffffff);
            pose.popPose();
        }
        if(peel>0 && cover>.01f) {
            for(int sign:new int[]{1,-1}) {
                pose.pushPose();
                pose.translate(0,cover-s.h/2f,sign*(s.d/2f+.008f));
                pose.mulPose(Axis.XP.rotationDegrees(sign*peel*(s.pouch?50:146)));
                pose.translate(0,.5f,0);
                panel(s.w,1,0,0,13,1,0xfafafa);
                pose.popPose();
            }
        }
    }

    private void handful(String base) {
        if(Provisions.carton(base)){
            texture(base.replace("soft_",""));
            float w=base.equals("sunflower_seeds")?2.3f:base.equals("paprika_chips")?4:3;
            panel(w,w*.75f,0,base.equals("paprika_chips")?9:24,10,3,0xffffff,4);
            return;
        }
        texture(base);
        if(base.equals("chips"))panel(4,3,0,9,11,3,0xffffff);
        else if(base.equals("jerky"))portion(JERKY,2,2,2,7,true);
        else portion(RUSKS,2,2,2,4,true);
    }


    private void carton(String base,float tear,float time,int side) {
        boolean pouch=base.endsWith("_food");
        texture(base.replace("soft_",""));
        pose.pushPose();
        for(int i=0;i<4;i++){
            boolean wide=i%2==0;
            panel(wide?8:4,10,wide?2:4,wide?i*4:i==1?16:20,0,10,wide?0xffffff:0xd9d9d9);
            pose.mulPose(Axis.YP.rotationDegrees(90));
        }
        pose.popPose();
        horizontal(8,4,-5,8,10,0xababab);
        float eaten=smooth(4,9,time)+smooth(20,25,time);
        horizontal(8,4,4.25f-4.5f*eaten,16,10,0xffffff);
        for(int sign:new int[]{1,-1}){
            pose.pushPose();
            pose.translate(0,5,sign*2);
            float fold=pouch?tear*112:smooth(sign==1?0:.18f,sign==1?.8f:1,tear)*136;
            pose.mulPose(Axis.XP.rotationDegrees(sign*(-90+fold)));
            pose.translate(0,1,0);
            panel(8,2,0,0,sign==1?10:12,2,0xffffff);
            pose.popPose();
        }
        if(pouch && tear<1){
            pose.pushPose();
            pose.translate(-side*tear*6,5.5f+tear*2,0);
            pose.mulPose(Axis.ZP.rotationDegrees(-side*tear*22));
            panel(8,1,0,0,14,1,0xffffff);
            pose.popPose();
        }
    }

    private static boolean sodaCan(String base){
        return base.equals("empty_soda_can") || Beverage.hasTab(base);
    }

    private static float tabAngle(float ticks){
        return 84*smooth(2,6,ticks)+82*smooth(6,10,ticks)-8.5f*smooth(10,13,ticks);
    }

    private void soda(String base,boolean closed,float tick){
        // Solid metal, including the sides of the tab as it passes edge-on.
        consumer=buffers.getBuffer(RenderType.entitySolid(new ResourceLocation("bestbefore","textures/item/"+base+".png")));
        var pieces=base.equals("energy_drink")?VesselMesh.ENERGY:VesselMesh.SODA;
        box(pieces[0]);
        pose.pushPose();
        pose.translate(0,3.67f,0);
        pose.mulPose(Axis.XP.rotationDegrees(closed?-tabAngle(tick):-157.5f));
        box(pieces[1]);
        pose.popPose();
        if(!closed && !base.equals("empty_soda_can") && tick<11){
            startFluid();
            for(int i=0;i<5;i++){
                float phase=(clock*.042f+i*.21f)%1f;
                sparkle(.23f*Mth.sin(i+phase),3.7f+phase*.93f,.57f+.13f*Mth.cos(i),.068f,(int)(230*(1-phase)));
            }
        }
    }

    private void packet(String base,float tear,float time) {
        float w=8,h=10,d=6;
        texture(base);
        pose.pushPose();
        for(int i=0;i<4;i++) {
            boolean front=i%2==0;
            panel(front?w:d,h,(front?d:w)/2,front?i*w/2:2*w+(i==3?d:0),0,h,front?0xffffff:0xc2c2c2);
            pose.mulPose(Axis.YP.rotationDegrees(90));
        }
        pose.popPose();
        horizontal(w,d,-h/2,0,10,0x979797);
        horizontal(w,d,h/2-.06f-time*.21f,w,10,0xffffff);
        for(int sign:new int[]{-1,1}) {
            pose.pushPose();
            pose.translate(0,h/2,sign*d/2);
            pose.mulPose(Axis.XP.rotationDegrees(sign*(-90+tear*135)));
            pose.translate(0,d/4,0);
            panel(w,d/2,0,0,tear<.25f?16:18,2,0xffffff);
            pose.popPose();
        }
        if(tear<1) {
            pose.pushPose();
            pose.translate(-tear*w*.82f,h/2+1+tear*2,0);
            pose.mulPose(Axis.ZP.rotationDegrees(-tear*24));
            panel(w,2,0,0,16,2,0xf2f2f2);
            pose.popPose();
        }
    }

    private static float lidAngle(float t,boolean knife) {
        float start=knife?9:6;
        float angle=knife?6*smooth(4,8,t)+105*smooth(9,15,t):18*smooth(4,8,t)+93*smooth(8,14,t);
        float recoil=Math.max(0,t-start-6);
        return angle+Mth.sin(recoil*1.3f)*13*(float)Math.exp(-.6*recoil);
    }

    // Attach the skin and sleeve at the wrist, directing the forearm off screen.
    private void arm(AbstractClientPlayer player,boolean right,Vector3f wrist,float twist) {
        if(player.isInvisible())return;
        var dispatcher=net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher();
        if(!(dispatcher.getRenderer(player) instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer skin))return;
        int side=right?1:-1;
        Vector3f direction=new Vector3f(wrist).sub(side*.48f,-.57f,-.30f).normalize();
        pose.pushPose();
        pose.translate(wrist.x,wrist.y,wrist.z);
        pose.mulPose(new org.joml.Quaternionf().rotationTo(new Vector3f(0,1,0),direction));
        pose.mulPose(Axis.YP.rotationDegrees(twist));
        pose.scale(.82f,.82f,.82f);
        pose.translate(side*.375f,-.71f,0);
        drawingHand=true;
        try {
            if(right)skin.renderRightHand(pose,buffers,light,player);
            else skin.renderLeftHand(pose,buffers,light,player);
        } finally { drawingHand=false; }
        pose.popPose();
    }

    private void knife(AbstractClientPlayer player,ItemStack tool,Vector3f tip,int side,float t) {
        boolean military=BuiltInRegistries.ITEM.getKey(tool.getItem()).getPath().equals("military_knife");
        float size=military?.36f:.49f;
        float angle=side*(52+9*Mth.sin(t*1.55f)-10*smooth(9,14,t))*Mth.DEG_TO_RAD;
        var q=new org.joml.Quaternionf().rotateZ(Mth.PI+angle).rotateY(Mth.HALF_PI);
        Vector3f center=new Vector3f(0,-size*(military?5.8f:1)/16,0).rotate(q).add(tip);
        arm(player,side<0,new Vector3f(0,-size*6/16,0).rotate(q).add(center),0);
        pose.pushPose();
        pose.translate(center.x,center.y,center.z);
        pose.mulPose(q);
        pose.scale(size,size,size);
        net.minecraft.client.Minecraft.getInstance().getItemRenderer().renderStatic(tool,
            net.minecraft.world.item.ItemDisplayContext.NONE,light,OverlayTexture.NO_OVERLAY,pose,buffers,player.level(),0);
        pose.popPose();
    }
    private void texture(String name) {
        consumer=buffers.getBuffer(RenderType.entityTranslucent(new ResourceLocation("bestbefore","textures/item/"+name+".png")));
    }

    private void vertex(float x,float y,float z,float u,float v,int rgb,int alpha) {
        var p=pose.last();
        consumer.vertex(p.pose(),x,y,z).color((rgb>>16)&255,(rgb>>8)&255,rgb&255,alpha)
            .uv(u,v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(p.normal(),0,1,0).endVertex();
    }

    private void flat(float r,float y,float u,float v,float size,int color) {
        vertex(-r,y,-r,u,v,color,255);
        vertex(-r,y,r,u,v+size,color,255);
        vertex(r,y,r,u+size,v+size,color,255);
        vertex(r,y,-r,u+size,v,color,255);
    }

    // The full can and the reusable container share the same walls, bottom and rim.
    private void metalShell(String name,boolean big){
        texture(name);
        float r=big?3:2, w=big?3/16f:.25f, h=big?w:.375f;
        int[] order=big?new int[]{0,2,1,3}:new int[]{2,1,0,3};
        for(int i=0;i<4;i++) {
            float u=(order[i]%2)*w,v=(order[i]/2)*h;
            int shade=i==0?0xffffff:i==1?0xbcbcbc:0xd9d9d9;
            vertex(-r,-3,r,u,v+h,shade,255);
            vertex(r,-3,r,u+w,v+h,shade,255);
            vertex(r,3,r,u+w,v,shade,255);
            vertex(-r,3,r,u,v,shade,255);
            pose.mulPose(Axis.YP.rotationDegrees(90));
        }
        flat(r,-3,0,big?.375f:.75f,w,0xaaaaaa);
        flat(r,3,big?.375f:.5f,big?0:.5f,w,0xffffff);
    }

    private void can(String name,float time,float pop,boolean third) {
        boolean big=largeCan(name);
        if(small(name)){
            texture(name);
            box(pop<=.001f?VesselMesh.SMALL_CLOSED:VesselMesh.SMALL[0]);
            if(pop<=.001f)return;
            texture(name+"_food");
            flat(2.485f,.31f-1.19f*smooth(8,31,time),0,0,10/32f,0xffffff);
            lid(name,third,pop,2.5f,1,2/32f,6/32f,10/32f);
            return;
        }


        metalShell(name,big);
        float r=big?3:2,w=big?3/16f:.25f;
        float eaten=.28f*smooth(11,15,time)+.34f*smooth(18,22,time)+.38f*smooth(25,31,time);
        texture(name+"_food");
        float top=big?1.75f:1.96f;
        boolean compact=name.equals("can_condensed_milk")||name.equals("can_peanut_butter")||Provisions.bowl(name.substring(4));
        float rise=.62f*(1-steep);
        int tint=steep<1 ? (int)(192+63*steep)*0x010101 : 0xffffff;
        flat(r,top-rise-eaten*(top+2.75f),0,0,compact?.25f:1,tint);
        if(Provisions.bowl(name.substring(4)))return;
        lid(name,third,pop,r,3.001f,big?w:.5f,big?.375f:.25f,w);
    }

    private void lid(String name,boolean third,float angle,float radius,float y,float u,float v,float span) {
        texture(name);
        pose.pushPose();
        // +Z points away from the torso in arm space and toward the eye in view space.
        // Reverse just the hinge, leaving the label and food in place.
        if(third)pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.translate(0,y,-radius);
        pose.mulPose(Axis.XP.rotationDegrees(-angle));
        pose.translate(0,0,radius);
        flat(radius,0,u,v,span,0xffffff);
        pose.popPose();
    }

    // Damped motion in the two horizontal axes, integrated at a bounded time step.
    private static final class Spring {
        float last=-100, yaw,pitch,vx,vz,x,z,dx,dz;
        void update(AbstractClientPlayer p,float partial,float tilt,float roll) {
            float now=p.tickCount+partial,dt=now-last;
            float a=p.getViewYRot(partial)+roll,b=p.getViewXRot(partial)+tilt;
            var velocity=p.getDeltaMovement();
            float forward=(float)velocity.z*Mth.cos(a*Mth.DEG_TO_RAD)-(float)velocity.x*Mth.sin(a*Mth.DEG_TO_RAD);
            float lateral=(float)velocity.x*Mth.cos(a*Mth.DEG_TO_RAD)+(float)velocity.z*Mth.sin(a*Mth.DEG_TO_RAD);
            if(dt<=0 || dt>4) { if(dt==0)return; x=z=dx=dz=0; }
            else {
                dx+=Mth.clamp(Mth.wrapDegrees(a-yaw)*.014f+(lateral-vx)*1.6f,-.28f,.28f);
                dz+=Mth.clamp((b-pitch)*.009f+(forward-vz)*1.6f,-.28f,.28f);
                for(float left=dt;left>0;left-=.15f) {
                    float step=Math.min(left,.15f);
                    dx-=step*(.34f*x+.29f*dx);
                    dz-=step*(.34f*z+.29f*dz);
                    x=Mth.clamp(x+step*dx,-.58f,.58f);
                    z=Mth.clamp(z+step*dz,-.58f,.58f);
                }
            }
            last=now;yaw=a;pitch=b;vx=lateral;vz=forward;
        }
    }

    private static final Map<AbstractClientPlayer,Integer> SCOOPS=new WeakHashMap<>();
    public static void updateScoop(AbstractClientPlayer p) {
        int t=SCOOPS.getOrDefault(p,0);
        if(!p.isShiftKeyDown()){SCOOPS.remove(p);return;}
        if(t>=30){SCOOPS.put(p,Math.min(38,t+1));return;}
        if(!Thirst.atSource(p) || (p==net.minecraft.client.Minecraft.getInstance().player && Rations.visibleWater(p)>=20)){
            SCOOPS.remove(p);
            return;
        }
        SCOOPS.put(p,t+1);
    }
    private static float scoopTime(AbstractClientPlayer p,float partial) {
        int ticks=SCOOPS.getOrDefault(p,0);
        return ticks==0 || ticks>=38 || !p.getMainHandItem().isEmpty() || !p.getOffhandItem().isEmpty()?0:ticks+partial;
    }
    private void scoop(AbstractClientPlayer p,float t) {
        float reach=smooth(0,10,t), raise=smooth(11,28,t), drop=smooth(30,38,t);
        float gap=.49f*(1-reach)+.078f+drop*.44f;
        float y=-.54f+.31f*reach+.135f*raise-.4f*drop;
        float z=-.43f-.39f*reach+.54f*raise;
        for(int side:new int[]{-1,1})
            arm(p,side>0,new Vector3f(side*gap,y,z),side*(72*reach-21*raise));
    }

    private void scriptedBottle(BestBefore.Bottle bottle,float time,int side,Vector3f normal){
        customGlass=bottle.glass();
        float amount=(bottle.fizzy()?.81f:.65f)*(1-smooth(10,30,time));
        if(amount>.001f){
            // A nonzero high byte distinguishes custom black from the default water tint.
            float surface=liquid(bottle.glass(),normal,amount,false,0xff000000|bottle.rgb());
            if(bottle.fizzy())bubbles(normal,surface,false,bottle.glass());
        }
        bottle(bottle.glass(),false,0,new Spring(),0,0,0,false,false,0,side,time);
    }

    private void vessel(String base,int sips,float t,boolean sealed,int side,Vector3f normal) {
        boolean flask=base.equals("canteen");
        Beverage beverage=Beverage.find(base);
        float cap=flask?smooth(1,7,t)*(1-smooth(25,32,t)):smooth(4,12,t);
        float drink=sealed?0:flask?smooth(16,24,t):smooth(10,30,t);
        if(!flask && !beverage.carton()){
            boolean glass=beverage.glass();
            if(drink<1) {
                float surface=liquid(glass,normal,(beverage.fizzy()?.81f:.63f)*(1-drink),false,beverage.color);
                if(beverage.fizzy())bubbles(normal,surface,sealed && cap<.6f,glass);
            }
            bottle(glass,false,0,new Spring(),0,0,0,false,sealed,cap,side,t);
            texture(base);
            pose.translate(0,-1.75f,0);
            for(int i=0;i<4;i++){
                if(glass)panel(3,2.5f,1.51f,(i/2)*8,i%2==0?11:1,5,0xffffff,6);
                else panel(3.045f,beverage.fizzy()?3:4,1.522f,i*8,0,10,0xffffff,8);
                pose.mulPose(Axis.YP.rotationDegrees(90));
            }
            return;
        }
        if(flask && Math.abs(sips)>drink){
            fluidColor=sips<0?0x77865c:0x238bda;
            fluidAlpha=148;
            boxLiquid(2.91f,3.91f,1.90f,normal,(Math.abs(sips)-drink)*.235f);
        }
        texture(base);
        var parts=flask?VesselMesh.CANTEEN:VesselMesh.MILK;
        for(int i=0;i<parts.length;i++){
            if(!flask && i==2 && !sealed)continue;
            pose.pushPose();
            if(i==2){
                if(flask){
                    pose.translate(0,5,-1);
                    pose.mulPose(Axis.XP.rotationDegrees(-124*cap));
                    pose.translate(0,-5,1);
                } else pose.translate(-side*cap*2.35f,cap*1.35f,cap);
            }
            if(!flask && i!=0 && i!=3){
                var part=parts[i];
                pose.translate(0,part.y(),part.z());
                pose.mulPose(Axis.XP.rotationDegrees(45));
                if(i==2)pose.mulPose(Axis.YP.rotationDegrees(220*cap));
                pose.translate(0,-part.y(),-part.z());
            }
            box(parts[i]);
            pose.popPose();
        }
    }
    // Render the same folded paper and label in the inventory and in both hand views.
    private void model(String key){
        pose.pushPose();
        pose.scale(16,16,16);
        var mc=net.minecraft.client.Minecraft.getInstance();
        mc.getItemRenderer().renderStatic(new ItemStack(Provisions.item(key)),net.minecraft.world.item.ItemDisplayContext.NONE,
            light,OverlayTexture.NO_OVERLAY,pose,buffers,mc.level,0);
        pose.popPose();
    }

    private void sachet(String base,boolean sealed,float tear,int side,float mixing){
        if(!sealed){
            pose.pushPose();
            if(base.equals("tea_bag")){
                // At release the can takes over rendering the filter, including its string.
                if(mixing>=14){pose.popPose();return;}
                // A light swing about the label settles when the paper enters the water.
                float dip=smooth(6,10,mixing)*(1-smooth(15,19,mixing));
                float swing=(2.6f*Mth.sin(clock*.16f)+4f*Mth.sin(mixing*.55f))*(1-dip);
                pose.translate(0,2.57f,0);
                pose.mulPose(Axis.ZP.rotationDegrees(side*swing));
                pose.mulPose(Axis.YP.rotationDegrees(side*7*Mth.sin(clock*.10f)));
                pose.translate(0,-2.57f,0);
            }
            model("open_"+base);
            pose.popPose();
            return;
        }
        pack(base,tear);
    }

    private void liquidTint(String name,AbstractClientPlayer player,float mixing){
        boolean tea=name.endsWith("tea"),coffee=name.endsWith("coffee");
        float brew=tea||coffee?.17f+.83f*steep:0;
        if(mixing>0 && player.getUseItem().getItem() instanceof Provisions.Infusion ingredient){
            tea=ingredient.flavor==Beverage.TEA;
            brew=.17f*smooth(8,19,mixing);
        }
        int target=tea?0xe58126:0x754028;
        fluidColor=0;
        for(int i=0;i<24;i+=8)
            fluidColor|=(int)Mth.lerp(brew,(0x398dfa>>i)&255,(target>>i)&255)<<i;
        fluidAlpha=220+(int)(30*brew);
    }

    private void grounds(AbstractClientPlayer player,float mixing,float surface){
        if(mixing<7 || mixing>18 || !(player.getUseItem().getItem() instanceof Provisions.Infusion ingredient)
                || ingredient.flavor!=Beverage.COFFEE)return;
        texture("instant_coffee");
        for(int j=0;j<8;j++){
            float phase=(mixing-7+j*.39f)%3/3f;
            if(mixing-7<3*phase || mixing-15>3*phase)continue;
            pose.pushPose();
            pose.translate(.24f*Mth.sin(j*3.4f),surface+2.55f*(1-phase*phase),.28f*Mth.cos(j*2.7f));
            pose.mulPose(Axis.YP.rotationDegrees(47*j));
            panel(.21f,.23f,0,1,3,1,j%2==0?0xb68653:0xffffff,1);
            pose.popPose();
        }
    }

    // A short ballistic path from the opening down into the can. Its head and tail
    // travel separately so the last droplets keep falling as the bottle lifts away.
    private void transfer(int side,float t,String packet){
        if(t<8.8f || t>16.6f)return;
        if(packet!=null){
            texture("can_"+packet+"_food");
            for(int i=0;i<15;i++){
                float u=(t-8.8f-i*.3f)/3.3f;
                if(u<0 || u>1)continue;
                float x=side*(.056f-.105f*u)+.022f*Mth.sin(i*2.7f);
                float y=.019f-.22f*u*u;
                float w=i%3==0?.011f:.007f;
                float s=(1+i%6)/32f,v=(1+i*3%6)/32f;
                float z=-.642f+i*.0004f;
                vertex(x-w,y-w,z,s,v,0xffffff,255);
                vertex(x+w,y-w,z,s+.03f,v,0xffffff,255);
                vertex(x+w,y+w,z,s+.03f,v+.03f,0xffffff,255);
                vertex(x-w,y+w,z,s,v+.03f,0xffffff,255);
            }
            return;
        }
        consumer=buffers.getBuffer(RenderType.entityTranslucent(new ResourceLocation("minecraft","textures/block/white_concrete.png")));
        for(int i=0;i<16;i++){
            float a=Math.max(i/16f,(t-13.2f)/3.25f),b=Math.min((i+1)/16f,(t-8.8f)/3.25f);
            if(a>=b)continue;
            float x=side*(.056f-.098f*a),x1=side*(.056f-.098f*b);
            float y=.019f-.209f*a*a,y1=.019f-.209f*b*b;
            float w=.0105f-.003f*a;
            int color=(i-(int)(3*t))%5==0?0x90dafa:0x5baded;
            vertex(x-w,y,-.646f,.1f,.1f,color,170);
            vertex(x1-w,y1,-.646f,.1f,.4f,color,170);
            vertex(x1+w,y1,-.646f,.4f,.4f,color,170);
            vertex(x+w,y,-.646f,.4f,.1f,color,170);
        }
    }

    private void pack(String name,float torn){
        texture(name);
        if(torn<=0){box(VesselMesh.PACKET[0]);return;}
        pose.pushPose();
        pose.translate(0,-.25f,0);pose.scale(1,11/12f,1);
        box(VesselMesh.PACKET[0]);
        pose.popPose();
        if(torn>=1)return;
        pose.pushPose();
        pose.translate(-2.5f,2.52f,0);
        pose.mulPose(Axis.ZP.rotationDegrees(68*torn));
        pose.translate(2.5f,.25f,0);
        panel(5,.5f,0,0,0,1,0xffffff,10);
        pose.popPose();
    }

    private void box(VesselMesh.Box b){
        pose.pushPose();
        pose.translate(b.x(),b.y(),b.z());
        float w=b.w()/2,h=b.h()/2,d=b.d()/2;
        int[] uv=b.coords();
        for(int i=0;i<6;i++) {
            float u=uv[4*i]/32f,v=uv[4*i+1]/32f,r=uv[4*i+2]/32f,s=uv[4*i+3]/32f;
            if(i<4) {
                float x=i%2==0?w:d,z=i%2==0?d:w;
                int c=i%2==0?0xffffff:0xd9d9d9;
                vertex(-x,-h,z,u,s,c,255);vertex(x,-h,z,r,s,c,255);
                vertex(x,h,z,r,v,c,255);vertex(-x,h,z,u,v,c,255);
                pose.mulPose(Axis.YP.rotationDegrees(90));
            } else {
                float y=i==4?h:-h,z=i==4?d:-d;
                vertex(-w,y,-z,u,v,0xffffff,255);vertex(-w,y,z,u,s,0xffffff,255);
                vertex(w,y,z,r,s,0xffffff,255);vertex(w,y,-z,r,v,0xffffff,255);
            }
        }
        pose.popPose();
    }

    // Integrate along the largest component to keep the surface stable near horizontal.
    private void boxLiquid(float x,float y,float z,Vector3f n,float amount){
        boxLiquid(x,y,z,n,amount,false);
    }
    private void boxLiquid(float x,float y,float z,Vector3f n,float amount,boolean open){
        Vector3f span=new Vector3f(n).mul(x,y,z).absolute();
        float a=span.x,b=span.y,c=span.z;
        if(a>c){float q=c;c=a;a=q;}
        if(b>c){float q=c;c=b;b=q;}
        float hi=a+b+c,lo=-hi;
        for(int i=0;i<12;i++){
            float mid=(hi+lo)/2,sum=0;
            for(int j=-7;j<=7;j+=2)for(int k=-7;k<=7;k+=2)
                sum+=Mth.clamp(.5f+(mid-(a*j+b*k)/8)/(2*c),0,1);
            if(sum<64*amount)lo=mid;else hi=mid;
        }
        var p=new Vector3f[8];
        for(int j=0;j<8;j++)p[j]=new Vector3f((j&1)==0?-x:x,(j&2)==0?-y:y,(j&4)==0?-z:z);
        startFluid();
        List<Vector3f> rim=new ArrayList<>(6);
        float level=(lo+hi)/2;
        if(open)level=Math.min(level,y*n.y-span.x-span.z-.015f);
        for(int[] f:BOX_FACES)clip(n,level,rim,p[f[0]],p[f[1]],p[f[2]],p[f[3]]);
        capLiquid(n,rim,open);
    }
    private static final int[][] BOX_FACES={{0,1,5,4},{2,6,7,3},{0,2,3,1},{4,5,7,6},{0,4,6,2},{1,3,7,5}};

    // A folded paper filter rests just below the surface. Its string passes over the rim.
    private void teaFilter(float radius,float surface,int side,boolean third) {
        texture("tea_filter");
        pose.pushPose();
        if(third)pose.mulPose(Axis.YP.rotationDegrees(180));
        float x=-side*radius*.32f, z=radius*.11f;
        float top=surface+.54f, bottom=Math.max(-2.87f,top-1.95f);
        pose.pushPose();
        pose.translate(x,(top+bottom)*.5f,z);
        pose.mulPose(Axis.XP.rotationDegrees(-24));
        for(int half=0;half<2;half++){
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(half==0?22.5f:-22.5f));
            pose.translate(half==0?-.47f:.47f,0,0);
            panel(.94f,top-bottom,0,2+5*half,2,12,0xe4c89e,5);
            pose.popPose();
        }
        pose.popPose();
        float fx=x+side*.36f, edge=radius+.065f;
        thread(x,top,z-.35f,fx,3.075f,radius-.24f);
        thread(fx,3.075f,radius-.24f,fx,3.075f,edge);
        thread(fx,3.075f,edge,fx,2.19f,edge+.04f);
        pose.translate(fx,1.66f,edge+.05f);
        pose.mulPose(Axis.ZP.rotationDegrees(5*side+2*Mth.sin(clock*.16f)));
        panel(1.43f,1.19f,0,22,2,5,0xffffff,6);
        pose.popPose();
    }

    private void thread(float x,float y,float z,float x1,float y1,float z1) {
        float u=15.5f/32,v=3.5f/32,w=.048f;
        vertex(x-w,y,z,u,v,0xffedc4,255);
        vertex(x+w,y,z,u,v,0xffedc4,255);
        vertex(x1+w,y1,z1,u,v,0xffedc4,255);
        vertex(x1-w,y1,z1,u,v,0xffedc4,255);
    }

    // The small white disc from the vanilla particles gives the overlapping lobes
    // a pixel edge. No additional texture or particle registration is needed.
    private static final ResourceLocation VAPOUR = new ResourceLocation("minecraft","textures/particle/explosion_2.png");

    public static void droppedSteam(net.minecraft.world.entity.item.ItemEntity entity, float partial,
                                    PoseStack pose,MultiBufferSource buffers,int light){
        ItemStack stack=entity.getItem();
        float heat=Steeping.warmth(stack,entity.level());
        if(heat<=0)return;
        var model=net.minecraft.client.Minecraft.getInstance().getItemRenderer()
                .getModel(stack,entity.level(),null,entity.getId());
        var ground=model.getTransforms().getTransform(net.minecraft.world.item.ItemDisplayContext.GROUND);
        // Follow the dropped model's actual bob and ground transform, including the shallow tins.
        float bob=.1f+.1f*Mth.sin((entity.getAge()+partial)*.1f+entity.bobOffs);
        float scale=ground.scale.y()/16;
        boolean shallow=small(heldName(stack,null).replace("open_",""));
        HandMotion renderer=new HandMotion(pose,buffers,light);
        renderer.clock=entity.tickCount+partial;
        pose.pushPose();
        pose.translate(0,bob+ground.translation.y()+4*scale,0);
        pose.scale(scale,scale,scale);
        renderer.steam(heat,shallow?-.4f:1,entity.getId(),true);
        pose.popPose();
    }

    private void heldSteam(ItemStack stack,AbstractClientPlayer player,float time,boolean shallow,int side,boolean third) {
        float heat=Steeping.warmth(stack,player.level())*(1-smooth(1,8,time));
        if(heat<=0)return;
        float surface=shallow?.4f:1.9f;
        if(stack.getItem() instanceof Provisions.Drink)surface=4.62f*volume-2.86f;
        steam(heat,surface,player.getId()*2+(side==1?1:0),third);
    }

    // Stagger births evenly, but give each puff its own origin, lifetime and drift.
    // Reconstruct from the clock so a render pass never spawns duplicate particles.
    private void steam(float heat,float surface,int seed,boolean world) {
        pose.pushPose();
        pose.translate(0,surface,0);
        pose.mulPose(pose.last().pose().getUnnormalizedRotation(new org.joml.Quaternionf()).conjugate());
        consumer=buffers.getBuffer(RenderType.entityTranslucent(VAPOUR));
        float pitch=world ? net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getXRot()*Mth.DEG_TO_RAD : 0;
        float up=Mth.cos(pitch),toward=Mth.sin(pitch);
        // Retain a readable plume while hot, then let the final wisps fade to zero.
        float strength=smooth(0,.44f,heat)*(.72f+.28f*heat);
        float t=clock+(seed&31)*2.71f;
        int latest=Mth.floor(t/7);
        for(int i=latest-4;i<=latest;i++){
            int bits=(int)Mth.getSeed(seed,i,31);
            float life=28+(bits&7);
            float age=(t-i*7)/life;
            if(age>=1)continue;
            float fade=smooth(0,.19f,age)*(1-smooth(.32f,1,age));
            int alpha=(int)(fade*strength*(world?88:62));
            if(alpha<2)continue;
            float side=(bits&8)==0?-1:1;
            float start=((bits>>>4&255)/255f-.5f)*2.25f;
            float drift=side*(.4f+(bits>>>12&15)*.055f);
            float rise=age*(3.25f+2.25f*strength)*(.85f+(bits>>>16&15)*.02f);
            float x=start+drift*age+.19f*Mth.sin(age*5.2f+(bits>>>20&7));
            float y=rise*up;
            float z=rise*toward+((bits>>>23&15)-7)*.035f;
            float r=(.225f+.74f*age)*(.84f+.02f*(bits>>>27&15))*(world?1.14f:1);
            // A denser centre spreads into two uneven, translucent edges.
            vapour(x,y,z,r*.84f,r,alpha);
            vapour(x+side*r*.68f,y+r*.24f,z+.008f,r*.76f,r*.7f,alpha*2/3);
            vapour(x-side*r*(.46f+.42f*age),y-r*.34f,z+.016f,r*.76f,r*.57f,alpha/2);
        }
        pose.popPose();
    }

    private void vapour(float x,float y,float z,float w,float h,int alpha){
        float u=11/32f,v=21/32f;
        vertex(x-w,y-h,z,u,v,0xfffcf6,alpha);
        vertex(x+w,y-h,z,v,v,0xfffcf6,alpha);
        vertex(x+w,y+h,z,v,u,0xfffcf6,alpha);
        vertex(x-w,y+h,z,u,u,0xfffcf6,alpha);
    }

    private void tin(String name,float time,Vector3f normal,AbstractClientPlayer player,float mixing,int side,boolean third){
        boolean tiny=name.startsWith("tin_small"),big=name.startsWith("tin_large");
        float r=big?3:2,h=3;
        if(tiny){
            texture("tin_small");
            box(VesselMesh.SMALL[0]);
            return;
        }
        metalShell(big?"tin_large":"tin_medium",big);
        float action=20-player.getUseItemRemainingTicks()+clock-(int)clock;
        if((name.equals("tin_medium") || name.equals("tin_large")) && player.isUsingItem()
                && player.getUseItem().getItem() instanceof Provisions.Brew packet && action>10){
            texture("can_"+packet.key+"_food");
            flat(r,Mth.lerp(smooth(10,17,action),-2.85f,-.45f),0,0,.25f,0xb9b9b9);
            return;
        }
        String food=name.substring(name.lastIndexOf('_')+1);
        if(Provisions.bowl(food)){
            float stage=steep;
            if(stage==0 && player.isUsingItem() && player.getUseItem().getItem() instanceof Provisions.LoadedMeal)
                stage=.42f*smooth(10,17,action);
            float top=Mth.lerp(stage,-.45f,big?1.75f:1.92f);
            float eaten=.28f*smooth(11,15,time)+.34f*smooth(18,22,time)+.38f*smooth(25,31,time);
            texture("can_"+food+"_food");
            flat(r,top-eaten*(top+2.75f),0,0,.25f,(int)(185+70*stage)*0x010101);
            if(stage>0 && stage<1){
                fluidColor=0x75bcef;
                fluidAlpha=65;
                boxLiquid(r-.025f,h-.04f,r-.025f,new Vector3f(0,1,0),(top+h+.12f)/(2*h),true);
            }
            return;
        }
        boolean hot=name.endsWith("_tea") || name.endsWith("_coffee");
        if((name.endsWith("_water") || hot) && time<30) {
            liquidTint(name,player,mixing);
            if(name.contains("dirty"))fluidColor=0x79a67b;
            float amount=volume*.77f*(1-smooth(7,30,time));
            boxLiquid(r-.025f,h-.04f,r-.025f,normal,amount,true);
            grounds(player,mixing,2*h*amount-h);
        }
        boolean placing=mixing>=14 && player.getUseItem().getItem() instanceof Provisions.Infusion ingredient
                && ingredient.flavor==Beverage.TEA;
        if(name.endsWith("_tea") || placing) {
            float surface=2*h*volume*.77f*(1-smooth(7,30,time))-h;
            teaFilter(r,Math.max(-2.2f,surface),side,third);
        }
    }

    private void bottle(boolean glass,boolean full,float time,Spring spring,float yaw,float tilt,float roll,boolean dirty,boolean closed,float uncap,int side,float ticks) {
        float[][] mesh=glass?BottleMesh.GLASS:BottleMesh.PLASTIC;
        if(full) {
            Vector3f normal=new Vector3f(0,1,0).rotateZ(-roll*Mth.DEG_TO_RAD)
                    .rotateX(-tilt*Mth.DEG_TO_RAD).rotateY(-yaw*Mth.DEG_TO_RAD);
            normal.add(spring.x,0,spring.z).normalize();
            float amount=volume*.63f*(1-.33f*smooth(11,15,time)-.34f*smooth(18,22,time)-.33f*smooth(25,31,time));
            if(amount>.001f) liquid(glass,normal,amount,dirty,0);
        }
        var shell=RenderType.entityTranslucentCull(new ResourceLocation("bestbefore",
                "textures/item/"+(glass?"glass_bottle":"plastic_bottle")+".png"));
        consumer=buffers.getBuffer(shell);
        for(int i=0;i<mesh.length;i++) {
            boolean cap=i>=mesh.length-6;
            if(cap && !closed) continue;
            if(cap) {
                pose.pushPose();
                float away=smooth(10,14,ticks);
                pose.translate(-side*(uncap*2.7f+away*20),uncap*1.6f-away*5,0);
                pose.mulPose(Axis.YP.rotationDegrees(uncap*210));
            }
            float[] face=mesh[i];
            // Keep each transparent face intact. Its original texture supplies
            // the shading and alpha, including when there is liquid behind it.
            int opacity=cap?255:customGlass?125:glass?198:155;
            for(int j=0;j<20;j+=5)
                vertex(face[j],face[j+1],face[j+2],face[j+3],face[j+4],0xffffff,opacity);
            if(cap)pose.popPose();
        }
    }

    private static Vector3f point(float r,float y,int i) {
        return new Vector3f((i==0||i==3)?-r:r,y,(i<2)?-r:r);
    }

    // Clip the interior against the free surface. A volume search keeps the
    // fill amount constant while the bottle rolls through horizontal.
    private int fluidColor,fluidAlpha;
    private static final ResourceLocation STILL=new ResourceLocation("minecraft","block/water_still");
    private TextureAtlasSprite water;

    private void startFluid(){
        // Fetch from the live atlas so that resource packs, animation and reloads work.
        water=net.minecraft.client.Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(STILL);
        consumer=buffers.getBuffer(RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS));
    }
    private float liquid(boolean glass,Vector3f n,float amount,boolean dirty,int tint) {
        fluidColor=tint!=0?tint:dirty?0x789565:0x278fe7;
        fluidAlpha=tint!=0?196:dirty?172:186;
        float bottom=glass?-3.93f:-5.18f, shoulder=glass?0:1.75f, neck=glass?1:4.25f, top=glass?3.47f:4.72f;
        float[] ys={bottom,shoulder,neck,top},rs={1.44f,1.44f,.44f,.44f};
        float low=-7,high=7;
        for(int i=0;i<12;i++){
            float level=(low+high)*.5f,volume=0,total=0;
            for(int band=0;band<3;band++) {
                int slices=band==1?6:1;
                float height=(ys[band+1]-ys[band])/slices;
                for(int s=0;s<slices;s++) {
                    float r=Mth.lerp((s+.5f)/slices,rs[band],rs[band+1]);
                    float base=ys[band]+s*height;
                    for(int x=-7;x<=7;x+=2)for(int z=-7;z<=7;z+=2) {
                        float delta=level-(n.x*x+n.z*z)*r/8-n.y*base;
                        float fraction=Math.abs(n.y)<.0001f?(delta>0?1:0):Mth.clamp(delta/(n.y*height),0,1);
                        if(n.y<-.0001f) fraction=1-fraction;
                        volume+=fraction*r*r*height;total+=r*r*height;
                    }
                }
            }
            if(volume<amount*total) low=level; else high=level;
        }
        float level=(low+high)*.5f;
        startFluid();
        List<Vector3f> rim=new ArrayList<>();
        for(int k=0;k<3;k++)for(int j=0;j<4;j++) {
            int b=(j+1)%4;
            clip(n,level,rim,point(rs[k],ys[k],j),point(rs[k],ys[k],b),
                    point(rs[k+1],ys[k+1],b),point(rs[k+1],ys[k+1],j));
        }
        for(int i:new int[]{0,3}) clip(n,level,rim,point(rs[i],ys[i],0),point(rs[i],ys[i],1),
                point(rs[i],ys[i],2),point(rs[i],ys[i],3));
        capLiquid(n,rim,false);
        return level;
    }

    // Follow gravity in bottle-local coordinates. A bubble disappears before it
    // reaches the moving free surface or the sloping shoulder of the bottle.
    private void bubbles(Vector3f n,float surface,boolean sealed,boolean glass){
        for(int i=0;i<32;i++){
            float phase=(clock*(sealed?.011f:.019f)*(1+(i%5)*.11f)+i*.618034f)%1f;
            float a=i*2.39996f, r=.58f+.205f*(i%4);
            Vector3f p=new Vector3f(r*Mth.sin(a),glass?-3.75f:-5f,r*Mth.cos(a));
            p.fma(phase*(glass?5.4f:7.9f),n);
            p.x+=.06f*Mth.sin(phase*14+a);
            float size=.072f+.022f*(i%4);
            float shoulder=glass?0:1.75f;
            float limit=1.42f-size-Math.max(0,p.y-shoulder)*(glass?1f:.4f);
            if(p.y-size<(glass?-3.93f:-5.18f))continue;
            if(p.dot(n)+size>surface || p.y>4.2f || Math.abs(p.x)>limit || Math.abs(p.z)>limit)continue;
            sparkle(p.x,p.y,p.z,size,246);
        }
    }
    private void sparkle(float x,float y,float z,float r,int alpha){
        float u=water.getU(.5f),v=water.getV(.5f);
        for(int k=0;k<2;k++){
            float dx=k==0?r:0,dz=k==0?0:r;
            vertex(x-dx,y-r,z-dz,u,v,0x48778e,alpha);
            vertex(x+dx,y-r,z+dz,u,v,0x99deee,alpha);
            vertex(x+dx,y+r,z+dz,u,v,0xffffff,alpha);
            vertex(x-dx,y+r,z-dz,u,v,0xffffff,alpha);
        }
    }
    private void capLiquid(Vector3f n,List<Vector3f> rim,boolean cup) {
        if(rim.size()<3)return;
        Vector3f c=new Vector3f();
        rim.forEach(c::add);c.div(rim.size());
        // Follow the plane continuously when the bottle tips through horizontal.
        Vector3f u=Math.abs(n.x)<.98f?new Vector3f(1,0,0):new Vector3f(0,0,1);
        u.fma(-u.dot(n),n).normalize();
        Vector3f v=new Vector3f(n).cross(u);
        rim.sort(Comparator.comparingDouble(p->Math.atan2(p.dot(v)-c.dot(v),p.dot(u)-c.dot(u))));
        // Fixed texture scale and origin: tilting a bottle must not stretch
        // the water as the free surface crosses the shoulder or neck.
        fan(rim,cup?fluidColor:((fluidColor&0xfefefe)>>1)+0x7f7f7f,u,v);
    }
    private void clip(Vector3f n,float level,List<Vector3f> rim,Vector3f... face) {
        List<Vector3f> polygon=new ArrayList<>(5);
        Vector3f prev=face[3];
        for(Vector3f p:face) {
            float a=prev.dot(n)-level,b=p.dot(n)-level;
            if((a<0)!=(b<0)) {
                Vector3f cut=new Vector3f(prev).lerp(p,a/(a-b));
                polygon.add(cut);
                if(rim.stream().noneMatch(q->q.distanceSquared(cut)<.000001f))rim.add(cut);
            }
            if(b<0)polygon.add(p);
            prev=p;
        }
        if(polygon.size()<3)return;
        // Project the uncut face, never the moving clipped bounds. Keep the same
        // texel density across the body and shoulders as the fluid level drops.
        boolean horizontal=face[0].y==face[1].y && face[0].y==face[2].y;
        Vector3f edge=face[0].y==face[1].y?face[1]:face[3];
        Vector3f u=horizontal || edge.x!=face[0].x?new Vector3f(1,0,0):new Vector3f(0,0,1);
        Vector3f v=horizontal?new Vector3f(0,0,1):new Vector3f(0,-1,0);
        fan(polygon,fluidColor,u,v);
    }
    private void fan(List<Vector3f> poly,int color,Vector3f u,Vector3f v) {
        for(int i=2;i<poly.size();i++) {
            fluidVertex(poly.get(0),color,u,v);fluidVertex(poly.get(i-1),color,u,v);
            fluidVertex(poly.get(i),color,u,v);fluidVertex(poly.get(i),color,u,v);
        }
    }
    private void fluidVertex(Vector3f p,int color,Vector3f u,Vector3f v) {
        float s=Mth.lerp(.5f+p.dot(u)/12,water.getU0(),water.getU1());
        float t=Mth.lerp(.5f+p.dot(v)/12,water.getV0(),water.getV1());
        vertex(p.x,p.y,p.z,s,t,color,fluidAlpha);
    }
}













