package io.github.roman16.backcountry.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.riverfishing.event.ModEvents;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModEvents.class)
abstract class RiverEventsMixin {
    @Inject(method = "announceDailyOrder", at = @At("HEAD"), cancellable = true)
    private static void backcountry$noDailyOrder(ServerPlayer player, CallbackInfo info) {
        info.cancel();
    }

    @ModifyReturnValue(method = "isDiggableSoil", at = @At("RETURN"))
    private static boolean backcountry$wormsAreThePacks(boolean diggable) {
        return false;
    }
}
