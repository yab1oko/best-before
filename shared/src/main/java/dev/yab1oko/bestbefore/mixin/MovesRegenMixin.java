package dev.yab1oko.bestbefore.mixin;

import dev.yab1oko.bestbefore.Caffeine;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.*;

@Pseudo
@Mixin(targets="yblk.moves.parkour.ParkourController",remap=false)
abstract class MovesRegenMixin {
    // Change the configured gain before Moves applies its movement penalty and cap.
    @ModifyVariable(method="regenerate",at=@At(value="STORE",ordinal=0),ordinal=0,require=0,remap=false)
    private static float bestbefore$regeneration(float gain,Player player,@Coerce Object data){
        return Caffeine.regeneration(player,gain);
    }
}
