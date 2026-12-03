package io.github.roman16.backcountry.gear;

import io.github.roman16.backcountry.food.Spoilage;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Comparator;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public final class SortOrder {
    public static final Comparator<ItemStack> STACKS = Comparator.comparing((ItemStack stack) -> BuiltInRegistries.ITEM.getKey(stack.getItem()), Comparator
            .comparing(ResourceLocation::getPath).thenComparing(ResourceLocation::getNamespace))
            .thenComparing(Comparator.comparingDouble((ItemStack stack) -> Spoilage.age(stack)).reversed())
            .thenComparing(stack -> stack.getComponentsPatch().toString());
    private static MethodHandle held;

    private SortOrder() {}

    public static ItemStack held(Object holder) {
        try {
            if (held == null) {
                held = MethodHandles.publicLookup().findVirtual(holder.getClass(), "is", MethodType.methodType(ItemStack.class));
            }
            return (ItemStack) held.invoke(holder);
        } catch (Throwable failure) {
            throw new IllegalStateException("Inventory Sorter's stack holder has no is(): " + failure, failure);
        }
    }
}
