package dev.yab1oko.bestbefore;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemContainerContents;

final class PackStorage {
    static void read(ItemStack pack,NonNullList<ItemStack> items) {
        pack.getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY).copyInto(items);
    }
}
