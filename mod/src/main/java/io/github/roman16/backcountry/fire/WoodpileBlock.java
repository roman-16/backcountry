package io.github.roman16.backcountry.fire;

import com.google.common.collect.ImmutableMap;
import com.mojang.serialization.MapCodec;
import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.guide.Guide;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class WoodpileBlock extends BaseEntityBlock {
    public static final MapCodec<WoodpileBlock> CODEC = simpleCodec(WoodpileBlock::new);
    public static final IntegerProperty PIECES = IntegerProperty.create("pieces", 1, Balance.get().firewood().pilePieces());
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final int BLOCK = 16;
    private static final int BURN_ODDS = 5;
    private static final int PIECE = 4;
    private static final int ROW = 4;
    private final ImmutableMap<BlockState, VoxelShape> shapes;

    public WoodpileBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PIECES, 1).setValue(AXIS, Direction.Axis.X));
        shapes = getShapeForEachState(WoodpileBlock::stacked);
    }

    private static VoxelShape stacked(BlockState state) {
        int pieces = state.getValue(PIECES);
        int layers = pieces / ROW;
        int top = layers * PIECE;
        VoxelShape full = Block.box(0, 0, 0, BLOCK, top, BLOCK);
        int laid = pieces % ROW * PIECE;
        if (laid == 0) {
            return full;
        }
        VoxelShape row = state.getValue(AXIS) == Direction.Axis.X
                ? Block.box(0, top, 0, BLOCK, top + PIECE, laid)
                : Block.box(BLOCK - laid, top, 0, BLOCK, top + PIECE, BLOCK);
        return Shapes.or(full, row);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PIECES, AXIS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getClockWise().getAxis());
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.get(state);
    }

    public static boolean full(BlockState state) {
        return state.getValue(PIECES) >= Balance.get().firewood().pilePieces();
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WoodpileEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Things.WOODPILE_ENTITY.get(), WoodpileEntity::tick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof FirewoodItem)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (full(state)) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof WoodpileEntity woodpile) {
            woodpile.add(stack.split(1));
            level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1, 0.8F);
            woodpile.tell(player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos top = pos;
        while (level.getBlockState(top.above()).is(this)) {
            top = top.above();
        }
        BlockPos shown = top;
        if (!level.isClientSide && level.getBlockEntity(top) instanceof WoodpileEntity woodpile) {
            player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new WoodpileMenu(id, inventory, woodpile), Component.translatable("block.backcountry.woodpile")),
                    buffer -> buffer.writeBlockPos(shown));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof WoodpileEntity woodpile) {
            woodpile.pieces().forEach(piece -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), piece));
            if (level.getServer() != null) {
                Guide.woodpileGone(level.getServer(), pos);
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return BURN_ODDS;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return BURN_ODDS;
    }
}
