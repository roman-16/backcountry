package io.github.roman16.backcountry.mixin;

import com.riverfishing.fishing.OrderBoard;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OrderBoard.class)
abstract class OrderBoardMixin {
    @Inject(method = "credit", at = @At("HEAD"), cancellable = true)
    private static void backcountry$noOrders(ServerPlayer player, ResourceLocation species, CallbackInfo info) {
        info.cancel();
    }
}
