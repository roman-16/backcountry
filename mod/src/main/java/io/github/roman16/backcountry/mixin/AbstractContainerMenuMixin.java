package io.github.roman16.backcountry.mixin;

import io.github.roman16.backcountry.body.Capacity;
import io.github.roman16.backcountry.gear.Hotbar;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
abstract class AbstractContainerMenuMixin {
    @Shadow
    @Final
    public NonNullList<Slot> slots;

    @ModifyVariable(method = "addSlot", at = @At("HEAD"), argsOnly = true)
    private Slot backcountry$lockRows(Slot slot) {
        return Hotbar.replace(slot);
    }

    @Inject(method = "doClick", at = @At("HEAD"), cancellable = true)
    private void backcountry$swapsWhatFits(int slotId, int button, ClickType type, Player player, CallbackInfo info) {
        if (type == ClickType.SWAP && slotId >= 0 && slotId < slots.size() && Capacity.refusesSwap(player, slots.get(slotId), button)) {
            Capacity.refuse(player);
            info.cancel();
        }
    }
}
