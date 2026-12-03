package io.github.roman16.backcountry.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.riverfishing.engine.BiteContext;
import com.riverfishing.engine.BiteEngine;
import com.riverfishing.fish.FishProfile;
import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Cuts;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BiteEngine.class)
abstract class BiteEngineMixin {
    @Inject(method = "environmentScore", at = @At("HEAD"), cancellable = true)
    private static void backcountry$onlyAlaskasFish(FishProfile profile, BiteContext context, CallbackInfoReturnable<Double> result) {
        if (!Cuts.livesOnTheIsland(profile.id)) {
            result.setReturnValue(0.0);
        }
    }

    @ModifyExpressionValue(method = "naturalScore", at = @At(value = "FIELD", target = "Lcom/riverfishing/engine/BiteContext;province:Ljava/lang/String;", opcode = Opcodes.GETFIELD),
            require = 1)
    private static String backcountry$alaskaEverywhere(String province) {
        return "";
    }

    @ModifyExpressionValue(method = "speciesWeight", at = @At(value = "FIELD", target = "Lcom/riverfishing/fish/FishProfile;minAnglerLevel:I", opcode = Opcodes.GETFIELD),
            require = 1)
    private static int backcountry$noAnglerLevels(int level) {
        return 0;
    }

    @ModifyExpressionValue(method = "speciesWeight", at = @At(value = "FIELD", target = "Lcom/riverfishing/fish/FishProfile;requiresLeader:Z", opcode = Opcodes.GETFIELD),
            require = 1)
    private static boolean backcountry$pikeBiteLikeAnyFish(boolean requiresLeader) {
        return false;
    }

    @ModifyConstant(method = "evaluate", constant = @Constant(doubleValue = 160.0), require = 1)
    private static double backcountry$waitsLonger(double meanTicks) {
        return meanTicks * Balance.get().fish().rodWait();
    }
}
