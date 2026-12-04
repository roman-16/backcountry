package io.github.roman16.backcountry.mixin;

import io.github.roman16.backcountry.weather.Snow;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SpreadingSnowyDirtBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SpreadingSnowyDirtBlock.class)
abstract class GrassUnderSnowMixin {
    @Inject(method = "canBeGrass", at = @At("HEAD"), cancellable = true)
    private static void backcountry$keptUnderSnow(BlockState state, LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> result) {
        if (Snow.layers(level.getBlockState(pos.above())) > 0) {
            result.setReturnValue(true);
        }
    }
}
