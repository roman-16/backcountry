package io.github.roman16.backcountry.weather;

import io.github.roman16.backcountry.Things;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.ItemAbilities;

public final class SnowFilledBlock extends Block implements EntityBlock {
    public SnowFilledBlock(Properties properties) {
        super(properties);
    }

    public static boolean fills(BlockGetter level, BlockPos pos, BlockState state) {
        if (state.isAir() || Snow.layers(state) > 0 || state.hasBlockEntity() || !state.getFluidState().isEmpty() || !state.canOcclude()
                || state.is(Things.STAYS_BARE)) {
            return false;
        }
        VoxelShape shape = state.getCollisionShape(level, pos);
        return !shape.isEmpty() && shape.max(Direction.Axis.Y) <= 1 && !Block.isFaceFull(shape, Direction.UP);
    }

    public static BlockState covered(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof SnowFilledEntity filled ? filled.covered() : Blocks.AIR.defaultBlockState();
    }

    public static void fill(Level level, BlockPos pos, BlockState covered) {
        level.setBlockAndUpdate(pos, Things.SNOW_FILLED.get().defaultBlockState());
        if (level.getBlockEntity(pos) instanceof SnowFilledEntity filled) {
            filled.cover(covered);
        }
    }

    public static void thaw(Level level, BlockPos pos) {
        BlockState covered = covered(level, pos);
        level.setBlockAndUpdate(pos, covered.isAir() ? covered : Block.updateFromNeighbourShapes(covered, level, pos));
    }

    public static int snowballs(BlockGetter level, BlockPos pos, BlockState covered) {
        double filled = 1;
        for (AABB box : covered.getCollisionShape(level, pos).toAabbs()) {
            filled -= box.getXsize() * box.getYsize() * box.getZsize();
        }
        return (int) Math.round(Math.max(0, filled) * Snow.LAYERS_A_BLOCK);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SnowFilledEntity(pos, state);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        BlockState covered = covered(level, pos);
        return covered.isAir() ? ItemStack.EMPTY : covered.getCloneItemStack(target, level, pos, player);
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        BlockState covered = covered(level, pos);
        return shovelled(player) || covered.isAir() ? super.getDestroyProgress(state, player, level, pos) : covered.getDestroyProgress(player, level, pos);
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, boolean willHarvest, FluidState fluid) {
        if (!shovelled(player)) {
            return super.onDestroyedByPlayer(state, level, pos, player, willHarvest, fluid);
        }
        if (!level.isClientSide) {
            int balls = snowballs(level, pos, covered(level, pos));
            thaw(level, pos);
            if (balls > 0 && !player.isCreative()) {
                level.addFreshEntity(new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, new ItemStack(Items.SNOWBALL, balls)));
            }
        }
        return false;
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        BlockState covered = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof SnowFilledEntity filled ? filled.covered() : Blocks.AIR.defaultBlockState();
        ItemStack tool = params.getOptionalParameter(LootContextParams.TOOL);
        if (covered.isAir() || covered.requiresCorrectToolForDrops() && (tool == null || !tool.isCorrectToolForDrops(covered))) {
            return List.of();
        }
        return covered.getDrops(params);
    }

    private static boolean shovelled(Player player) {
        return player.getMainHandItem().canPerformAction(ItemAbilities.SHOVEL_DIG);
    }
}
