package io.github.roman16.backcountry.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.riverfishing.fishing.FishingManager;
import com.riverfishing.fishing.FishingSession;
import io.github.roman16.backcountry.Balance;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FishingManager.class)
abstract class FishingManagerMixin {
    private static final String BITE = "message.riverfishing.bite";

    @Inject(method = "awardAnglerXp", at = @At("HEAD"), cancellable = true)
    private static void backcountry$noAnglerXp(ServerPlayer player, ServerLevel level, int weightG, int lengthCm, boolean newSpecies, boolean personalBest, boolean trophy,
            CallbackInfo info) {
        info.cancel();
    }

    @Inject(method = "jigBeat", at = @At("HEAD"), cancellable = true)
    private static void backcountry$noBeat(ServerPlayer player, CallbackInfo info) {
        info.cancel();
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lcom/riverfishing/fishing/FishingManager;hookUp(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/server/level/ServerLevel;Lcom/riverfishing/fishing/FishingSession;J)V"),
            require = 1)
    private static void backcountry$strikeThroughTheIce(ServerPlayer player, ServerLevel level, FishingSession session, long now, Operation<Void> original) {
        if (session.iceFishing) {
            player.displayClientMessage(Component.translatable(BITE).withStyle(ChatFormatting.AQUA), true);
        } else {
            original.call(player, level, session, now);
        }
    }

    @ModifyReturnValue(method = "pullOutRod", at = @At("RETURN"))
    private static boolean backcountry$pullThroughTheIce(boolean pull, FishingSession session) {
        return pull || session.iceFishing;
    }

    @ModifyConstant(method = "startIceFishing", constant = {@Constant(doubleValue = 80.0), @Constant(doubleValue = 800.0)}, require = 2)
    private static double backcountry$waitsLongerThroughTheIce(double boundTicks) {
        return boundTicks * Balance.get().fish().rodWait();
    }
}
