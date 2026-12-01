package io.github.roman16.backcountry.mixin;

import com.riverfishing.block.IceHoleBlock;
import io.github.roman16.backcountry.Things;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IceHoleBlock.class)
abstract class IceHoleMixin {
    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void backcountry$keptOpenByATipUp(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo info) {
        if (level.getBlockState(pos.above()).is(Things.TIP_UP.get())) {
            info.cancel();
        }
    }
}
