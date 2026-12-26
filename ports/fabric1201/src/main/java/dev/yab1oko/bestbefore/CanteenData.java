package dev.yab1oko.bestbefore;

import net.minecraft.world.item.ItemStack;

final class CanteenData {
    static int get(ItemStack stack) {
        return stack.hasTag()?stack.getTag().getInt("Sips"):0;
    }
    static void set(ItemStack stack,int sips) {
        if(sips==0)stack.removeTagKey("Sips");else stack.getOrCreateTag().putInt("Sips",sips);
    }
    static int amount(ItemStack stack) {
        return stack.hasTag()?stack.getTag().getInt("BestBeforeVolume"):0;
    }
    static void amount(ItemStack stack,int sips) {
        if(sips==0)stack.removeTagKey("BestBeforeVolume");else stack.getOrCreateTag().putInt("BestBeforeVolume",sips);
    }
    static int risk(ItemStack stack) {
        return stack.hasTag()?stack.getTag().getInt("WaterRisk"):0;
    }
    static void setRisk(ItemStack stack,int chance) {
        if(chance==0)stack.removeTagKey("WaterRisk");else stack.getOrCreateTag().putInt("WaterRisk",chance);
    }
}
