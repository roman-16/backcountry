package io.github.roman16.backcountry.mixin;

import com.riverfishing.component.RodClass;
import com.riverfishing.fishing.GuideNudge;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GuideNudge.class)
abstract class GuideNudgeMixin {
    @Inject(method = "failure", at = @At("HEAD"), cancellable = true)
    private static void backcountry$noOffer(ServerPlayer player, RodClass rodClass, String kind, CallbackInfo info) {
        info.cancel();
    }

    @Inject(method = "isOfferable", at = @At("HEAD"), cancellable = true)
    private static void backcountry$noJournal(String guide, CallbackInfoReturnable<Boolean> offerable) {
        offerable.setReturnValue(false);
    }
}
