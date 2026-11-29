package io.github.roman16.backcountry.mixin;

import com.riverfishing.client.JigClient;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(JigClient.class)
abstract class JigBarMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private static void backcountry$noBeatBar(GuiGraphics graphics, int width, int height, float partialTick, CallbackInfo info) {
        info.cancel();
    }
}
