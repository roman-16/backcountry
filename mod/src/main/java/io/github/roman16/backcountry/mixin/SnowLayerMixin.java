package io.github.roman16.backcountry.mixin;

import io.github.roman16.backcountry.weather.Snow;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SnowLayerBlock.class)
abstract class SnowLayerMixin extends Block {
    protected SnowLayerMixin(Properties properties) {
        super(properties);
    }

    @Inject(method = "getCollisionShape", at = @At("HEAD"), cancellable = true)
    private void backcountry$sinksThroughTheWholeDepth(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context, CallbackInfoReturnable<VoxelShape> result) {
        result.setReturnValue(Snow.collision(level, pos, state.getValue(SnowLayerBlock.LAYERS), context));
    }

    @Inject(method = "isPathfindable", at = @At("HEAD"), cancellable = true)
    private void backcountry$wadeableAtAnyDepth(BlockState state, PathComputationType type, CallbackInfoReturnable<Boolean> result) {
        if (type == PathComputationType.LAND) {
            result.setReturnValue(true);
        }
    }

    @Inject(method = "canBeReplaced", at = @At("HEAD"), cancellable = true)
    private void backcountry$placedBlocksPackLooseSnow(BlockState state, BlockPlaceContext context, CallbackInfoReturnable<Boolean> result) {
        if (!context.getItemInHand().is(asItem()) && state.getValue(SnowLayerBlock.LAYERS) < SnowLayerBlock.MAX_HEIGHT) {
            result.setReturnValue(true);
        }
    }

    @Inject(method = "canSurvive", at = @At("RETURN"), cancellable = true)
    private void backcountry$liesOverWhatIsLowerThanABlock(BlockState state, LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValue() && Snow.holds(level, pos)) {
            result.setReturnValue(true);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (newState.isAir()) {
            Snow.uncovered(level, pos);
        }
    }
}
