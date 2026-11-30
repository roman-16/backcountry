package io.github.roman16.backcountry.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "dev.pandasystems.fallingtrees.trees.GenericTree", remap = false)
abstract class FallingTreesTrunkMixin {
    @WrapMethod(method = "gatherLogs", remap = false)
    private Set<BlockPos> backcountry$fromTheGround(Level level, BlockPos hit, Operation<Set<BlockPos>> original) {
        Block log = level.getBlockState(hit).getBlock();
        BlockPos bottom = hit;
        while (level.getBlockState(bottom.below()).is(log)) {
            bottom = bottom.below();
        }
        return original.call(level, bottom);
    }
}
