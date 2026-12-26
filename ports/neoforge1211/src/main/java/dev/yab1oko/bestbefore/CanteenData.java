package dev.yab1oko.bestbefore;

import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;

final class CanteenData {
    static int get(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getInt("Sips");
    }
    static void set(ItemStack stack,int sips) {
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            if(sips==0)tag.remove("Sips");else tag.putInt("Sips",sips);
        });
    }
    static int amount(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getInt("BestBeforeVolume");
    }
    static void amount(ItemStack stack,int sips) {
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            if(sips==0)tag.remove("BestBeforeVolume");else tag.putInt("BestBeforeVolume",sips);
        });
    }
    static int risk(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getInt("WaterRisk");
    }
    static void setRisk(ItemStack stack,int chance) {
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            if(chance==0)tag.remove("WaterRisk");else tag.putInt("WaterRisk",chance);
        });
    }
}
