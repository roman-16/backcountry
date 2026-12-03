package io.github.roman16.backcountry.food;

import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.body.Metabolism;
import io.github.roman16.backcountry.body.Nutrition;
import io.github.roman16.backcountry.guide.Deed;
import io.github.roman16.backcountry.guide.FieldNotes;
import io.github.roman16.backcountry.guide.Guide;
import io.github.roman16.backcountry.hunt.Hunting;
import io.github.roman16.backcountry.survivor.Team;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class Fish {
    public static final String CAUGHT = "fish";
    public static final String MOD = "riverfishing";
    private static final String COOKED = "Cooked";
    private static final String KIND = "FishItem";
    private static final double GRAMS_A_KG = 1000;

    private Fish() {}

    public static boolean is(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(MOD) && item.getClass().getSimpleName().equals(KIND);
    }

    private static CompoundTag data(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    public static final Catch GRAYLING = new Catch("grayling", 200, 1200);
    public static final Catch WHITEFISH = new Catch("whitefish", 400, 2000);
    public static final Catch SOCKEYE = new Catch("sockeye_salmon", 1500, 4000);
    public static final Catch COHO = new Catch("coho_salmon", 2000, 5000);
    public static final Catch PINK = new Catch("pink_salmon", 1200, 2500);

    public record Catch(String species, int fromG, int toG) {
        public ItemStack stack(RandomSource random) {
            ItemStack fish = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(MOD, species)));
            int grams = fromG + random.nextInt(toG - fromG + 1);
            CompoundTag data = new CompoundTag();
            data.putString("Species", MOD + ":" + species);
            data.putInt("WeightG", grams);
            data.putInt("LengthCm", (int) Math.round(Math.cbrt(grams) * 4));
            data.putBoolean("Legal", true);
            fish.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
            return fish;
        }
    }

    public static double bait(ResourceLocation species, String bait) {
        return Balance.get().fish().baits().getOrDefault(species.getPath() + "/" + bait, 0.0);
    }

    public static boolean cooked(ItemStack stack) {
        return data(stack).getBoolean(COOKED);
    }

    public static ItemStack cook(ItemStack raw) {
        ItemStack cooked = raw.copyWithCount(1);
        CompoundTag data = data(cooked);
        data.putBoolean(COOKED, true);
        cooked.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        cooked.remove(Things.AGE.get());
        cooked.remove(Things.FROZEN.get());
        return cooked;
    }

    public static Optional<Double> kg(ItemStack stack) {
        CompoundTag data = data(stack);
        return data.contains("WeightG") ? Optional.of(data.getInt("WeightG") / GRAMS_A_KG) : Optional.empty();
    }

    public static Optional<Nutrition> nutrition(ItemStack stack) {
        CompoundTag data = data(stack);
        if (!data.contains("WeightG")) {
            return Optional.empty();
        }
        Balance.Fish fish = Balance.get().fish();
        double kg = data.getInt("WeightG") / GRAMS_A_KG;
        boolean raw = !data.getBoolean(COOKED);
        double poisoning = stack.has(Things.SPAWNED_OUT.get()) ? 1 : 0;
        return Optional.of(new Nutrition(kg * fish.kcalPerKg(), kg * fish.fatGPerKg(), kg * fish.proteinGPerKg(), 0, raw ? kg * fish.vitaminCMgPerKg() : 0,
                raw && !frozenThrough(stack), poisoning, Optional.of(raw ? fish.rawDays() : fish.cookedDays()), kg * (raw ? fish.rawWaterLPerKg() : fish.cookedWaterLPerKg())));
    }

    public static boolean frozenThrough(ItemStack stack) {
        return stack.getOrDefault(Things.FROZEN.get(), 0F) >= Balance.get().fish().frozenDays();
    }

    public static void freeze(ItemStack stack, double days, double airC) {
        if (!stack.isEmpty() && is(stack.getItem()) && airC <= Balance.get().fish().frozenC() && !frozenThrough(stack)) {
            stack.set(Things.FROZEN.get(), (float) (stack.getOrDefault(Things.FROZEN.get(), 0F) + days));
        }
    }

    public static void land(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty() || !is(stack.getItem()) || stack.has(Things.LANDED.get()) || !data(stack).contains("WeightG")) {
            return;
        }
        stack.set(Things.LANDED.get(), Unit.INSTANCE);
        if (data(stack).getString("Species").contains("salmon") && Hunting.months(Seasons.month(player.level()), Balance.get().fish().spawnedOutMonths())) {
            stack.set(Things.SPAWNED_OUT.get(), Unit.INSTANCE);
        }
        if (Metabolism.lives(player)) {
            Metabolism.body(player).animals.merge(CAUGHT, stack.getCount(), Integer::sum);
            Team.get(player.server).caught(stack.getCount());
            Guide.did(player, Deed.LANDED_FISH);
            FieldNotes.note(player, FieldNotes.item(FieldNotes.Kind.FISH, stack.getItem()));
        }
    }
}
