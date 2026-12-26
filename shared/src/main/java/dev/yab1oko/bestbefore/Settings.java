package dev.yab1oko.bestbefore;

import com.google.gson.GsonBuilder;
import com.mojang.logging.LogUtils;
import java.nio.file.*;
import java.util.*;

final class Settings {
    static final Settings INSTANCE = read();
    static void load() { /* Trigger initialization after loader paths become available. */ }

    boolean thirst = true;
    double drain = 1, sprint = 3, desert = 1.35, nether = 1.6;
    float dehydrationDamage = 1;
    int riverRisk = 40, swampRisk = 100, defaultRisk = 80;
    int hudX, hudY;
    int teaSteepSeconds = 180, coffeeSteepSeconds = 180;
    int campfireBrewSeconds = 10, campfireMealSeconds = 10, reheatSeconds = 5, hotSeconds = 60;

    static int ticks(int seconds) {
        return Math.max(1, Math.min(86400, seconds)) * 20;
    }
    boolean loot = true, rain = true, vanillaWaterRisk = true;
    int lootChance = 35, questionableChance = 12;
    List<String> disabledRecipes = new ArrayList<>();
    Map<String,Integer> biomeRisk = new LinkedHashMap<>();
    Map<String,Integer> foodWater = new LinkedHashMap<>();
    Map<String,BestBefore.Drink> drinks = new LinkedHashMap<>();

    Settings() {
        for (String id : List.of("melon_slice","sweet_berries","glow_berries","mushroom_stew",
                                 "beetroot_soup","rabbit_stew","suspicious_stew"))
            foodWater.put("minecraft:"+id,id.endsWith("berries")?1:id.equals("melon_slice")?2:3);
    }

    private static Settings read() {
        var file=Rations.configDir().resolve("bestbefore.json");
        var json=new GsonBuilder().setPrettyPrinting().create();
        try {
            if(Files.notExists(file)) {
                Files.createDirectories(file.getParent());
                var defaults=new Settings();
                Files.writeString(file,json.toJson(defaults),StandardOpenOption.CREATE_NEW);
                return defaults;
            }
            var document=com.google.gson.JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            Settings cfg=Objects.requireNonNull(json.fromJson(document,Settings.class));
            Objects.requireNonNull(cfg.disabledRecipes);
            for(var map:List.of(cfg.biomeRisk,cfg.foodWater,cfg.drinks))
                map.values().forEach(Objects::requireNonNull);
            cfg.disabledRecipes.removeIf(Objects::isNull);
            cfg.disabledRecipes.replaceAll(s->s.indexOf(':')<0?"bestbefore:"+s:s);
            cfg.drain=Math.max(0,Math.min(10,cfg.drain));
            cfg.sprint=Math.max(0,Math.min(10,cfg.sprint));
            cfg.desert=Math.max(0,Math.min(10,cfg.desert));
            cfg.nether=Math.max(0,Math.min(10,cfg.nether));
            cfg.dehydrationDamage=Math.max(0,Math.min(20,cfg.dehydrationDamage));
            // Keep unknown pack fields and user overrides when upgrading an existing config.
            var values=json.toJsonTree(cfg).getAsJsonObject();
            boolean changed=false;
            for(String key:List.of("teaSteepSeconds","coffeeSteepSeconds","campfireBrewSeconds",
                    "campfireMealSeconds","reheatSeconds","hotSeconds")){
                if(document.has(key))continue;
                document.add(key,values.get(key));
                changed=true;
            }
            if(changed)try {
                Path tmp=Files.createTempFile(file.getParent(),"bestbefore-", ".tmp");
                try {
                    Files.writeString(tmp,json.toJson(document));
                    Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);
                } finally {Files.deleteIfExists(tmp);}
            } catch(java.io.IOException ex) {
                LogUtils.getLogger().warn("Could not add brewing defaults to {}",file,ex);
            }
            return cfg;
        } catch(Exception ex) {
            LogUtils.getLogger().error("Could not load {}. Using Best Before defaults.",file,ex);
            return new Settings();
        }
    }
}
