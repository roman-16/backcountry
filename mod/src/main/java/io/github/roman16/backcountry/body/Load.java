package io.github.roman16.backcountry.body;

import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.fire.FirewoodItem;
import io.github.roman16.backcountry.food.Fish;
import io.github.roman16.backcountry.gear.ItemRules;
import io.github.roman16.backcountry.gear.Unfinished;
import io.github.roman16.backcountry.gear.Water;
import io.github.roman16.backcountry.gear.Worn;
import io.github.roman16.backcountry.hunt.Animal;
import io.github.roman16.backcountry.hunt.CarcassItem;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.neoforge.common.Tags;

public final class Load {
    private static final ItemRules WEIGHTS = new ItemRules(Balance.get().weight());
    private Load() {}

    public static double kg(Player player) {
        double total = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            total += kg(player.getInventory().getItem(slot));
        }
        for (Worn worn : Worn.values()) {
            total += kg(worn.get(player));
        }
        return total;
    }

    public static boolean overloaded(double kg) {
        return kg > Balance.get().load().overloadKg();
    }

    public static double speedShare(double kg) {
        Balance.Load load = Balance.get().load();
        double over = Math.max(0, (kg - load.overloadKg()) / (load.slowestKg() - load.overloadKg()));
        return Math.max(load.slowestSpeed(), 1 - (1 - load.slowestSpeed()) * over);
    }

    public static double kg(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        Unfinished work = stack.get(Things.UNFINISHED.get());
        if (work != null) {
            return kg(work.made()) * stack.getCount();
        }
        Balance.Load load = Balance.get().load();
        double each = load.itemKg();
        var nutrition = Nutrition.of(stack);
        Optional<Double> weighed = WEIGHTS.find(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        Optional<Double> fish = Fish.kg(stack);
        double dried = stack.has(Things.DRIED.get()) ? Balance.get().drying().weightShare() : 1;
        if (weighed.isPresent()) {
            each = weighed.get();
        } else if (stack.getItem() instanceof CarcassItem) {
            each = Animal.of(CarcassItem.animal(stack)).map(Animal::kg).orElse(each);
        } else if (fish.isPresent()) {
            each = fish.get() * dried;
        } else if (nutrition.isPresent()) {
            each = nutrition.get().kcal() * load.foodKgPerKcal() * dried;
        } else if (stack.getItem() instanceof FirewoodItem) {
            each = load.firewoodKg();
        } else if (stack.is(ItemTags.LOGS)) {
            each = load.logKg();
        } else if (stack.getItem() instanceof BlockItem block && (block.getBlock().defaultBlockState().is(Things.SOLID_ROCK)
                || block.getBlock().defaultBlockState().is(Tags.Blocks.COBBLESTONES))) {
            each = load.stoneKg();
        } else if (stack.getItem() instanceof BlockItem) {
            each = load.blockKg();
        } else if (stack.getItem() instanceof ArmorItem) {
            each = load.clothingKg();
        } else if (stack.getItem() instanceof TieredItem) {
            each = load.toolKg();
        }
        double contents = stack.getOrDefault(Things.WATER.get(), Water.EMPTY).litres();
        for (ItemStack inside : stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems()) {
            contents += kg(inside);
        }
        return each * stack.getCount() + contents;
    }
}
