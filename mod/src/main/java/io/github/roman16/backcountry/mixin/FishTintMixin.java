package io.github.roman16.backcountry.mixin;

import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.riverfishing.client.FishTint", remap = false)
abstract class FishTintMixin {
    private static final int UNTINTED = -1;

    @Inject(method = "itemColor", at = @At("HEAD"), cancellable = true)
    private static void backcountry$keepsItsColours(ItemStack stack, int tintIndex, CallbackInfoReturnable<Integer> result) {
        result.setReturnValue(UNTINTED);
    }
}
