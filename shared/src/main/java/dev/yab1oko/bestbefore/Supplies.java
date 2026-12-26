package dev.yab1oko.bestbefore;

import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootTable;
import java.util.*;

public final class Supplies {
    private static final List<ResourceLocation> TABLES=List.of("abandoned_mineshaft","pillager_outpost",
        "shipwreck_supply","simple_dungeon","desert_pyramid","igloo_chest","ruined_portal","stronghold_corridor",
        "village/village_plains_house","village/village_savanna_house","village/village_taiga_house",
        "village/village_desert_house","village/village_snowy_house","village/village_butcher")
        .stream().map(path->new ResourceLocation("minecraft","chests/"+path)).toList();

    public static void fill(LootTable table,Container chest,ServerLevel level,long seed){
        var cfg=Settings.INSTANCE;
        if(!cfg.loot || cfg.lootChance<=0 || table==LootTable.EMPTY)return;
        if(TABLES.stream().noneMatch(id->Rations.table(level,id)==table))return;
        var rng=seed==0?level.random:RandomSource.create(seed^0x2d0b1bd562a34d1bL);
        if(rng.nextInt(100)>=cfg.lootChance)return;
        int free=0,slot=-1;
        for(int i=0;i<chest.getContainerSize();i++)
            if(chest.getItem(i).isEmpty() && rng.nextInt(++free)==0)slot=i;
        if(slot<0)return;
        String pool=rng.nextInt(100)<cfg.questionableChance?"questionable_food":"provisions";
        var tag=TagKey.create(Registries.ITEM,new ResourceLocation("bestbefore",pool));
        var selection=BuiltInRegistries.ITEM.getTag(tag).flatMap(items->items.getRandomElement(rng));
        if(selection.isPresent())chest.setItem(slot,new ItemStack(selection.get().value()));
    }
}
