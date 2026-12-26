package dev.yab1oko.bestbefore;

import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

// Migration only. No menu, recipes, use action or creative entries.
final class LegacyFood extends Item {
    LegacyFood() { super(new Properties().stacksTo(1)); }

    @Override public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if(!(entity instanceof ServerPlayer player) || stack.isEmpty())return;
        var items=NonNullList.withSize(9,ItemStack.EMPTY);
        if(stack.is(Provisions.item("open_irp")))PackStorage.read(stack,items);
        else {
            String[] ids={"can_beef","can_beans","can_tuna","plastic_water","hardtack","energy_bar"};
            for(int i=0;i<ids.length;i++)items.set(i,new ItemStack(Provisions.item(ids[i])));
        }
        stack.shrink(1);
        for(ItemStack item:items)if(!item.isEmpty())player.getInventory().placeItemBackInInventory(item);
        player.getInventory().setChanged();
    }
}
