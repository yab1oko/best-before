package dev.yab1oko.bestbefore;

import java.util.Locale;

enum Beverage {
    MINERAL_WATER(10,0,0x6fcee7), TEA(6,0,0xb46024), SOUR_MILK(2,1,0xcac995),
    COLA(6,0,0x522216), BLUE_COLA(6,0,0x472015), CHERRY_COLA(6,0,0x672035), LIME_POP(7,0,0xd3e88f),
    GLASS_KVASS(7,1,0xb46925), GLASS_MORS(8,1,0xc83556),
    LEMON_SODA(7,0,0xe3db46), ORANGE_SODA(7,0,0xff8823),
    APPLE_JUICE(8,1,0xe7a131), GRAPE_JUICE(8,1,0x904193), MILK(6,2,0xfff8dd), COFFEE(4,0,0x623a24), ENERGY_DRINK(6,0,0xbed747);

    final int water,food,color;
    Beverage(int water,int food,int color){this.water=water;this.food=food;this.color=color;}
    String id(){return name().toLowerCase(Locale.ROOT);}
    boolean infusion(){return this==COFFEE || this==TEA;}
    boolean carton(){return this==MILK || this==SOUR_MILK;}
    boolean fizzy(){return this==MINERAL_WATER || this==LEMON_SODA || this==ORANGE_SODA;}
    boolean glass(){return this==GLASS_KVASS || this==GLASS_MORS;}
    boolean sodaCan(){
        return this==COLA || this==BLUE_COLA || this==CHERRY_COLA || this==LIME_POP;
    }
    static boolean hasTab(String name){
        Beverage b=find(name.replace("open_",""));
        return b!=null && (b.sodaCan() || b==ENERGY_DRINK);
    }
    static Beverage find(String key){
        return switch(key) {
            case "mineral_water" -> MINERAL_WATER;
            case "tea" -> TEA;
            case "sour_milk" -> SOUR_MILK;
            case "cola" -> COLA;
            case "blue_cola" -> BLUE_COLA;
            case "cherry_cola" -> CHERRY_COLA;
            case "lime_pop" -> LIME_POP;
            case "lemon_soda" -> LEMON_SODA;
            case "orange_soda" -> ORANGE_SODA;
            case "glass_kvass" -> GLASS_KVASS;
            case "glass_mors" -> GLASS_MORS;
            case "apple_juice" -> APPLE_JUICE;
            case "grape_juice" -> GRAPE_JUICE;
            case "coffee" -> COFFEE;
            case "energy_drink" -> ENERGY_DRINK;
            case "milk" -> MILK;
            default -> null;
        };
    }
}

