package dev.yab1oko.bestbefore;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import java.util.List;

final class OpeningSounds {
    private static SoundEvent sound(String name){
        return SoundEvent.createVariableRangeEvent(new ResourceLocation("bestbefore",name));
    }
    static final SoundEvent TIN=sound("tin_open"), TAB=sound("tab_open");
    static final List<SoundEvent> ALL=List.of(TIN,TAB);
}
