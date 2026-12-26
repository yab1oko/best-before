package dev.yab1oko.bestbefore;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.ContainerHelper;

final class PackStorage {
    static void read(ItemStack pack,NonNullList<ItemStack> items) {
        if(pack.hasTag())ContainerHelper.loadAllItems(pack.getTag(),items);
    }
}
