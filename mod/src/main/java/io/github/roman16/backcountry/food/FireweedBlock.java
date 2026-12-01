package io.github.roman16.backcountry.food;

import com.mojang.serialization.MapCodec;
import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.hunt.Hunting;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class FireweedBlock extends BushBlock {
    public static final MapCodec<FireweedBlock> CODEC = simpleCodec(FireweedBlock::new);
    public static final EnumProperty<Stage> STAGE = EnumProperty.create("stage", Stage.class);
    private static final VoxelShape LOW = Block.box(4, 0, 4, 12, 8, 12);
    private static final VoxelShape TALL = Block.box(4, 0, 4, 12, 16, 12);

    public enum Stage implements StringRepresentable {
        SHOOTS,
        PICKED,
        FLOWERS,
        FLUFF,
        STALK;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public FireweedBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STAGE, Stage.SHOOTS));
    }

    public static Stage stage(int month) {
        Balance.Forage forage = Balance.get().forage();
        if (Hunting.months(month, forage.greensMonths())) {
            return Stage.SHOOTS;
        }
        if (Hunting.months(month, forage.fireweedFlowerMonths())) {
            return Stage.FLOWERS;
        }
        return Hunting.months(month, forage.fireweedFluffMonths()) ? Stage.FLUFF : Stage.STALK;
    }

    public BlockState asTheDateStands(Level level) {
        return defaultBlockState().setValue(STAGE, stage(Seasons.month(level)));
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STAGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Stage stage = state.getValue(STAGE);
        return stage == Stage.SHOOTS || stage == Stage.PICKED ? LOW : TALL;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Stage now = stage(Seasons.month(level));
        Stage stage = state.getValue(STAGE);
        if (stage == Stage.PICKED && now == Stage.SHOOTS) {
            if (random.nextDouble() < Balance.get().forage().shootsRegrowChance()) {
                level.setBlock(pos, state.setValue(STAGE, Stage.SHOOTS), Block.UPDATE_CLIENTS);
            }
        } else if (stage != now) {
            level.setBlock(pos, state.setValue(STAGE, now), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(STAGE) != Stage.SHOOTS) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            popResource(level, pos, new ItemStack(Things.FIREWEED_SHOOTS.get(), 1 + level.random.nextInt(Balance.get().forage().shootsAPick())));
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + level.random.nextFloat() * 0.4F);
            BlockState picked = state.setValue(STAGE, Stage.PICKED);
            level.setBlock(pos, picked, Block.UPDATE_CLIENTS);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, picked));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
