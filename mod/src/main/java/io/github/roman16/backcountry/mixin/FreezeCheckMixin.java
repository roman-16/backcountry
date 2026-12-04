package io.github.roman16.backcountry.mixin;

import com.teamtea.eclipticseasons.common.handler.CustomRandomTickHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = CustomRandomTickHandler.class, remap = false)
abstract class FreezeCheckMixin {
    @Inject(method = "checkExtraFreezeCondition", at = @At("HEAD"), cancellable = true)
    private static void backcountry$freezesWhereTheAirFreezes(ServerLevel level, Holder<Biome> biome, BlockPos water, CallbackInfoReturnable<Boolean> result) {
        result.setReturnValue(biome.value().shouldFreeze(level, water));
    }
}
