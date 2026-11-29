package io.github.roman16.backcountry.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.riverfishing.item.NetItem;
import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(NetItem.class)
abstract class NetItemMixin {
    @ModifyVariable(method = "haul", at = @At("STORE"), name = "poachedFish", require = 1)
    private boolean backcountry$wildWaterIsNobodys(boolean poached, @Local(name = "pondOwner") UUID pondOwner, @Local(name = "owner") UUID owner) {
        return poached && (pondOwner != null || owner != null);
    }
}
