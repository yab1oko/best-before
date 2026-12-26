package dev.yab1oko.bestbefore.mixin;

import dev.yab1oko.bestbefore.LegacyIds;
import net.minecraft.stats.ServerStatsCounter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ServerStatsCounter.class)
abstract class LegacyStatsMixin {
    @ModifyVariable(method = "getStat", at = @At("HEAD"), argsOnly = true)
    private String bestbefore$statKey(String id) {
        return LegacyIds.currentItem(id);
    }
}
