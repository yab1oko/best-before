package dev.yab1oko.bestbefore.mixin;

import dev.yab1oko.bestbefore.*;

import net.minecraft.world.entity.player.Player;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class WaterDataMixin implements WaterData {
    @Unique private CompoundTag bestbefore$water = new CompoundTag();
    @Override public CompoundTag bestbefore$getWaterData() { return bestbefore$water; }

    @Inject(method="addAdditionalSaveData", at=@At("TAIL"))
    private void bestbefore$save(CompoundTag tag, CallbackInfo ci) {
        tag.put(Rations.ID, bestbefore$water.copy());
    }

    @Inject(method="readAdditionalSaveData", at=@At("TAIL"))
    private void bestbefore$load(CompoundTag tag, CallbackInfo ci) {
        bestbefore$water = tag.getCompound(tag.contains(Rations.ID) ? Rations.ID : LegacyIds.NAMESPACE).copy();
    }
}
