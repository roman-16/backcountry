package io.github.roman16.backcountry.guide;

import java.util.List;
import net.minecraft.world.item.ItemStack;

public record Need(Thing thing, int count) {
    public int have(List<ItemStack> carried) {
        return carried.stream().filter(thing::matches).mapToInt(ItemStack::getCount).sum();
    }
}
