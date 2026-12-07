package io.github.roman16.backcountry.mixin;

import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.body.Calendar;
import io.github.roman16.backcountry.body.Climate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IceBlock.class)
abstract class IceOverflowMixin {
    @Inject(method = "randomTick", at = @At("HEAD"))
    private void backcountry$riverIceFloods(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo info) {
        Balance.Ice ice = Balance.get().ice();
        if (state.is(Blocks.ICE) && Climate.airC(level, pos, Calendar.day(level)) <= ice.freezeAtC() && level.getBiome(pos).is(BiomeTags.IS_RIVER)
                && level.getBlockState(pos.above()).isAir() && random.nextDouble() < ice.overflowChance()) {
            level.setBlockAndUpdate(pos.above(), Things.OVERFLOW.get().defaultBlockState());
        }
    }
}
