package io.github.roman16.backcountry.hunt;

import com.mojang.serialization.MapCodec;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.guide.Deed;
import io.github.roman16.backcountry.guide.Guide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class TornBarkBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<TornBarkBlock> CODEC = simpleCodec(TornBarkBlock::new);
    public static final BooleanProperty HAIR = BooleanProperty.create("hair");
    private static final VoxelShape NORTH = Block.box(3, 0, 15, 13, 16, 16);
    private static final VoxelShape SOUTH = Block.box(3, 0, 0, 13, 16, 1);
    private static final VoxelShape EAST = Block.box(0, 0, 3, 1, 16, 13);
    private static final VoxelShape WEST = Block.box(15, 0, 3, 16, 16, 13);

    public TornBarkBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HAIR, true));
    }

    @Override
    protected MapCodec<TornBarkBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HAIR);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case EAST -> EAST;
            case WEST -> WEST;
            default -> NORTH;
        };
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    public static BlockPos trunk(BlockState state, BlockPos pos) {
        return pos.relative(state.getValue(FACING).getOpposite());
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(trunk(state, pos)).is(BlockTags.LOGS);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Things.KNIVES)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            if (!state.getValue(HAIR)) {
                player.displayClientMessage(Component.translatable("message.backcountry.arulaaq.no_hair"), true);
                return ItemInteractionResult.sidedSuccess(false);
            }
            level.setBlockAndUpdate(pos, state.setValue(HAIR, false));
            level.playSound(null, pos, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 0.5F, 1.2F);
            ItemStack hair = new ItemStack(Things.LONG_DARK_HAIR.get());
            if (!player.getInventory().add(hair)) {
                player.drop(hair, false);
            }
            player.displayClientMessage(Component.translatable("message.backcountry.arulaaq.hair"), true);
            if (player instanceof ServerPlayer survivor) {
                Guide.did(survivor, Deed.TOOK_HAIR);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
