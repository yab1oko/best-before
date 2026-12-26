package dev.yab1oko.bestbefore;

import static dev.yab1oko.bestbefore.Settings.ticks;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

/** World time also advances for items in chests. The original duration travels with the stack. */
public final class Steeping extends Item {
    final String result;
    final String vessel;
    private final boolean beverage;

    Steeping(String result, String vessel) {
        super(new Properties().stacksTo(1));
        this.result = result;
        this.vessel = vessel;
        beverage = result.endsWith("_tea") || result.endsWith("_coffee");
    }

    public static int recipeTicks(ResourceLocation id) {
        if (!id.getNamespace().equals(Rations.ID)) return 0;
        var cfg = BestBefore.CFG;
        String name = id.getPath();
        if (name.startsWith("reheat_")) return ticks(cfg.reheatSeconds);
        if (!name.startsWith("steep_")) return 0;
        return ticks(name.endsWith("_tea") || name.endsWith("_coffee")
            ? cfg.campfireBrewSeconds : cfg.campfireMealSeconds);
    }

    private static void timer(ItemStack stack, Level level, int seconds) {
        int ticks = ticks(seconds);
        CanteenData.duration(stack,ticks);
        CanteenData.deadline(stack,level.getGameTime()+ticks);
    }

    static ItemStack start(String result, Level level) {
        ItemStack pending = new ItemStack(Provisions.item("steeping_" + result));
        if (((Steeping)pending.getItem()).beverage) {
            var cfg = BestBefore.CFG;
            timer(pending,level,result.endsWith("_tea") ? cfg.teaSteepSeconds : cfg.coffeeSteepSeconds);
        }
        return pending;
    }

    private static long remaining(ItemStack stack, Level level) {
        return Math.max(0, CanteenData.deadline(stack) - level.getGameTime());
    }

    static float progress(ItemStack stack, Level level) {
        if (stack.getItem() instanceof Provisions.LoadedMeal) return 0;
        if (!(stack.getItem() instanceof Steeping input)) return 1f;
        if (!input.beverage) return .42f;
        int duration = CanteenData.duration(stack);
        return Math.max(0, 1f - (float)remaining(stack, level) / (duration>0 ? duration : 3600));
    }

    public static boolean largeTin(ItemStack stack) {
        if (stack.getItem() instanceof Steeping prep) return "tin_large".equals(prep.vessel);
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().startsWith("tin_large_");
    }

    public static boolean onFire(ItemStack stack) {
        if (stack.getItem() instanceof Steeping) return true;
        if (stack.getItem() instanceof Provisions.Drink drink) return drink.servedIn != null;
        return stack.getItem() instanceof Provisions.Meal meal && Provisions.bowl(meal.key);
    }

    public static float warmth(ItemStack stack, Level level) {
        if (stack.isEmpty() || stack.getItem() instanceof Steeping) return 0;
        if (!(onFire(stack) || stack.getItem() instanceof Provisions.Meal meal && meal.hot)) return 0;
        long remaining = remaining(stack,level);
        if (remaining==0) return 0;
        int duration = CanteenData.duration(stack);
        return Math.min(1, remaining / (float)(duration>0 ? duration : 1200));
    }

    // One point is half a drop. Only the liquid actually present in the tin contributes.
    static int hydration(ItemStack stack, Level level, String vessel, boolean tea) {
        int amount = Math.round(WaterHandling.capacity(vessel)*WaterHandling.fraction(stack));
        if (progress(stack,level)<1) return Math.max(1, Math.round(amount*(tea?.4f:.25f)));
        int brewed = tea ? amount+1 : Math.round(amount*.75f);
        return brewed + (warmth(stack,level)>0 ? 1 : 0);
    }

    public static Component status(ItemStack stack, Level level) {
        if (level == null) return null;
        if (stack.getItem() instanceof Provisions.Brew) return Component.translatable("message.bestbefore.load_meal");
        if (stack.getItem() instanceof Provisions.LoadedMeal) return Component.translatable("message.bestbefore.brew");
        if (stack.getItem() instanceof Steeping input) {
            if (!input.beverage) return Component.translatable("message.bestbefore.needs_fire");
            long seconds = (remaining(stack, level) + 19) / 20;
            if (seconds == 0) return Component.translatable("message.bestbefore.ready");
            String time = String.format(Locale.ROOT, "%d:%02d", seconds/60, seconds%60);
            return Component.translatable("message.bestbefore.steeping", time);
        }
        if (warmth(stack, level) > 0) return Component.translatable("message.bestbefore.steaming");
        if (onFire(stack)) return Component.translatable("message.bestbefore.reheat");
        return null;
    }

    @Override public UseAnim getUseAnimation(ItemStack stack) {return beverage ? UseAnim.DRINK : UseAnim.NONE;}
    @Override public int getUseDuration(ItemStack stack) {return 32;}
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!beverage || (!player.isCreative() && Rations.visibleWater(player)==20))
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        return ItemUtils.startUsingInstantly(level,player,hand);
    }

    @Override public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (!beverage) return stack;
        return Provisions.item(result).finishUsingItem(stack,level,user);
    }

    @Override public void inventoryTick(ItemStack stack, Level level, Entity owner, int slot, boolean selected) {
        if (!beverage || !(owner instanceof ServerPlayer player) || stack.isEmpty() || remaining(stack,level)>0) return;
        ItemStack ready = new ItemStack(Provisions.item(result));
        transferVolume(stack, ready);
        replace(player,stack,slot,ready);
    }

    static void replace(ServerPlayer player, ItemStack stack, int slot, ItemStack ready) {
        if (player.isUsingItem() && player.getUseItem()==stack) return;
        var inventory = player.getInventory();
        int index = player.getOffhandItem() == stack ? Inventory.SLOT_OFFHAND : slot;
        if (inventory.getItem(index) != stack) return;
        inventory.setItem(index, ready);
        inventory.setChanged();
    }

    private static void transferVolume(ItemStack input, ItemStack ready) {
        int amount = CanteenData.amount(input);
        if (amount > 0) CanteenData.amount(ready, amount);
    }

    // Vanilla clears each finished slot before advancing to the next, including simultaneous drops.
    public static ItemStack campfire(ItemStack output, Level level, List<ItemStack> slots, int[] progress, int[] times) {
        for (int i=0; i<slots.size(); i++) {
            if (progress[i] < times[i]) continue;
            ItemStack input = slots.get(i);
            if (input.isEmpty() || input==output) continue;
            if (input.getItem() instanceof Steeping prep && output.is(Provisions.item(prep.result))) {
                transferVolume(input, output);
            } else if (input.is(output.getItem()) && onFire(input)) {
                output = input.copy();
            } else {
                var id = BuiltInRegistries.ITEM.getKey(output.getItem());
                if (!id.getNamespace().equals(Rations.ID) || !id.getPath().startsWith("hot_can_")
                        || !input.is(Provisions.item("open_"+id.getPath().substring(4)))) continue;
            }
            timer(output,level,BestBefore.CFG.hotSeconds);
            break;
        }
        return output;
    }
}
