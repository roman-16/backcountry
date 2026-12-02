package io.github.roman16.backcountry.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.imasillylittleguy.cnc.procedures.RawMeatConsumedProcedure", remap = false)
abstract class CncRawMeatMixin {
    @Inject(method = "execute", at = @At("HEAD"), cancellable = true)
    private static void backcountry$parasitesDecide(Entity entity, CallbackInfo info) {
        info.cancel();
    }
}
