package dev.yab1oko.bestbefore.mixin;

import dev.yab1oko.bestbefore.Supplies;
import net.minecraft.world.Container;
import net.minecraft.world.level.storage.loot.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LootTable.class)
abstract class SuppliesMixin {
    @Inject(method="fill",at=@At("TAIL"))
    private void bestbefore$provisions(Container chest,LootParams params,long seed,CallbackInfo ci){
        Supplies.fill((LootTable)(Object)this,chest,params.getLevel(),seed);
    }
}
