package io.github.roman16.backcountry.body;

import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Cuts;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.food.Fish;
import io.github.roman16.backcountry.gear.ItemRules;
import io.github.roman16.backcountry.gear.Unfinished;
import io.github.roman16.backcountry.gear.Water;
import io.github.roman16.backcountry.gear.Worn;
import io.github.roman16.backcountry.hunt.Animal;
import io.github.roman16.backcountry.hunt.CarcassItem;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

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
        double each = WEIGHTS.find(BuiltInRegistries.ITEM.getKey(stack.getItem())).or(() -> ownKg(stack)).orElse(0.0);
        double contents = stack.getOrDefault(Things.WATER.get(), Water.EMPTY).litres();
        for (ItemStack inside : stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems()) {
            contents += kg(inside);
        }
        return each * stack.getCount() + contents;
    }

    private static Optional<Double> ownKg(ItemStack stack) {
        if (stack.getItem() instanceof CarcassItem) {
            return Animal.of(CarcassItem.animal(stack)).map(Animal::kg);
        }
        double dried = stack.has(Things.DRIED.get()) ? Balance.get().drying().weightShare() : 1;
        return Fish.kg(stack).map(kg -> kg * dried).or(() -> Nutrition.of(stack).map(food -> food.kcal() * Balance.get().load().foodKgPerKcal() * dried));
    }

    public static List<ResourceLocation> unweighed() {
        return BuiltInRegistries.ITEM.stream().filter(item -> item != Items.AIR && item != Things.UNFINISHED_ITEM.get() && !Cuts.cut(item))
                .filter(item -> !(item instanceof CarcassItem) && !Fish.is(item) && WEIGHTS.find(BuiltInRegistries.ITEM.getKey(item)).isEmpty() && ownKg(new ItemStack(item)).isEmpty())
                .map(BuiltInRegistries.ITEM::getKey).sorted().toList();
    }
}
