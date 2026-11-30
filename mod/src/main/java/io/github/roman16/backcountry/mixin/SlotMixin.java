package io.github.roman16.backcountry.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.roman16.backcountry.body.Capacity;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Slot.class)
abstract class SlotMixin {
    @Shadow
    @Final
    public Container container;

    @Shadow
    public abstract ItemStack getItem();

    @ModifyReturnValue(method = "getMaxStackSize(Lnet/minecraft/world/item/ItemStack;)I", at = @At("RETURN"))
    private int backcountry$holdsWhatFits(int most, ItemStack stack) {
        if (!(container instanceof Inventory inventory)) {
            return most;
        }
        ItemStack here = getItem();
        int held = ItemStack.isSameItemSameComponents(here, stack) ? here.getCount() : 0;
        return Math.min(most, held + Capacity.fits(inventory.player, stack));
    }
}
