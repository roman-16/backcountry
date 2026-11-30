package io.github.roman16.backcountry.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.github.roman16.backcountry.body.Capacity;
import io.github.roman16.backcountry.gear.Hotbar;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Inventory.class)
abstract class InventoryMixin {
    @Shadow
    @Final
    public Player player;

    @WrapMethod(method = "add(ILnet/minecraft/world/item/ItemStack;)Z")
    private boolean backcountry$addsWhatFits(int slot, ItemStack stack, Operation<Boolean> original) {
        int fits = Capacity.fits(player, stack);
        if (fits >= stack.getCount()) {
            return original.call(slot, stack);
        }
        Capacity.refuse(player);
        if (fits == 0) {
            return false;
        }
        ItemStack part = stack.split(fits);
        boolean added = original.call(slot, part);
        stack.grow(part.getCount());
        return added;
    }

    @WrapMethod(method = "placeItemBackInInventory(Lnet/minecraft/world/item/ItemStack;Z)V")
    private void backcountry$placesWhatFits(ItemStack stack, boolean sendPacket, Operation<Void> original) {
        int fits = Capacity.fits(player, stack);
        if (fits < stack.getCount()) {
            Capacity.refuse(player);
            player.drop(stack.split(stack.getCount() - fits), false);
        }
        original.call(stack, sendPacket);
    }

    @Inject(method = "getFreeSlot", at = @At("RETURN"), cancellable = true)
    private void backcountry$hotbarFree(CallbackInfoReturnable<Integer> result) {
        if (!player.isCreative() && result.getReturnValue() >= Hotbar.ROW) {
            result.setReturnValue(-1);
        }
    }

    @Inject(method = "getSlotWithRemainingSpace", at = @At("RETURN"), cancellable = true)
    private void backcountry$hotbarSpace(CallbackInfoReturnable<Integer> result) {
        int slot = result.getReturnValue();
        if (!player.isCreative() && slot >= Hotbar.ROW && slot < Inventory.INVENTORY_SIZE) {
            result.setReturnValue(-1);
        }
    }
}
