package io.github.roman16.backcountry.fire;

import com.mojang.serialization.MapCodec;
import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.body.Condition;
import io.github.roman16.backcountry.body.Metabolism;
import io.github.roman16.backcountry.body.Rooms;
import io.github.roman16.backcountry.gear.CampPotItem;
import io.github.roman16.backcountry.guide.Deed;
import io.github.roman16.backcountry.guide.Guide;
import io.github.roman16.backcountry.net.Messages;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.ItemAbilities;

public final class FireBlock extends CampfireBlock {
    public static final MapCodec<FireBlock> CODEC = simpleCodec(FireBlock::new);
    public static final BooleanProperty COALS = BooleanProperty.create("coals");
    private static final int FIRE_DAMAGE = 1;
    private static final int TICKS_A_SECOND = 20;
    private static final int LIT_LIGHT = 15;
    private static final int COALS_LIGHT = 8;
    private static final int COALS_SMOKE_CHANCE = 8;
    private static final float SMOKE_CHANCE = 0.11F;
    private static final float FOOD_SMOKE_CHANCE = 0.2F;
    private static final double FOOD_INSET = 0.3125;
    private static final int FOOD_PUFFS = 4;
    private static final double FOOD_RISE = 5.0E-4;

    private static final Map<Entity, long[]> TOUCHING = new WeakHashMap<>();

    public FireBlock(Properties properties) {
        super(true, FIRE_DAMAGE, properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(COALS, false).setValue(SIGNAL_FIRE, false).setValue(WATERLOGGED, false)
                .setValue(FACING, Direction.NORTH));
    }

    public static int light(BlockState state) {
        if (state.getValue(LIT)) {
            return LIT_LIGHT;
        }
        return state.getValue(COALS) ? COALS_LIGHT : 0;
    }

    public static boolean cold(BlockState state) {
        return !state.getValue(LIT) && !state.getValue(COALS);
    }

    @Override
    @SuppressWarnings("unchecked")
    public MapCodec<CampfireBlock> codec() {
        return (MapCodec<CampfireBlock>) (MapCodec<?>) CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(COALS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        return state == null ? null : state.setValue(LIT, false).setValue(COALS, false);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return state.getValue(LIT) ? createTickerHelper(type, BlockEntityType.CAMPFIRE, FireBlock::smoke) : null;
        }
        return createTickerHelper(type, BlockEntityType.CAMPFIRE, (tickLevel, pos, tickState, campfire) -> {
            if (tickState.getValue(LIT)) {
                CampfireBlockEntity.cookTick(tickLevel, pos, tickState, campfire);
            } else {
                CampfireBlockEntity.cooldownTick(tickLevel, pos, tickState, campfire);
            }
            Fire.tick(tickLevel, pos, tickState, campfire);
        });
    }

    private static void smoke(Level level, BlockPos pos, BlockState state, CampfireBlockEntity campfire) {
        BlockPos vent = Rooms.vent(level, pos).filter(open -> level.getBlockState(open.below()).is(Things.STONE_CHIMNEY.get())).orElse(null);
        if (vent == null) {
            CampfireBlockEntity.particleTick(level, pos, state, campfire);
            return;
        }
        RandomSource random = level.random;
        if (random.nextFloat() < SMOKE_CHANCE) {
            for (int puff = 0; puff < random.nextInt(2) + 2; puff++) {
                CampfireBlock.makeParticles(level, vent, state.getValue(SIGNAL_FIRE), false);
            }
        }
        int facing = state.getValue(FACING).get2DDataValue();
        for (int slot = 0; slot < campfire.getItems().size(); slot++) {
            if (campfire.getItems().get(slot).isEmpty() || random.nextFloat() >= FOOD_SMOKE_CHANCE) {
                continue;
            }
            Direction side = Direction.from2DDataValue(Math.floorMod(slot + facing, 4));
            double x = pos.getX() + 0.5 - side.getStepX() * FOOD_INSET + side.getClockWise().getStepX() * FOOD_INSET;
            double z = pos.getZ() + 0.5 - side.getStepZ() * FOOD_INSET + side.getClockWise().getStepZ() * FOOD_INSET;
            for (int puff = 0; puff < FOOD_PUFFS; puff++) {
                level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 0.5, z, 0, FOOD_RISE, 0);
            }
        }
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (level.isClientSide || !state.getValue(LIT) || !(entity instanceof LivingEntity)) {
            return;
        }
        long now = level.getGameTime();
        long[] touch = TOUCHING.get(entity);
        if (touch == null || now - touch[1] > 1) {
            touch = new long[] {now, now};
            TOUCHING.put(entity, touch);
            if (entity instanceof ServerPlayer player) {
                player.displayClientMessage(Component.translatable("message.backcountry.too_close_to_fire"), true);
            }
        }
        touch[1] = now;
        if (now - touch[0] >= Balance.get().fire().touchSeconds() * TICKS_A_SECOND) {
            entity.hurt(level.damageSources().campfire(), FIRE_DAMAGE);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CampfireBlockEntity campfire)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.canPerformAction(ItemAbilities.SHOVEL_DOUSE) && !cold(state)) {
            if (!level.isClientSide) {
                Fire fire = Fire.of(campfire);
                fire.putOut();
                Fire.show(level, pos, state, fire);
                campfire.setChanged();
                level.playSound(null, pos, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 1, 1);
                stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
            } else {
                dowse(player, level, pos, state);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.getItem() instanceof FirewoodItem) {
            return feed(stack, level, pos, player, campfire);
        }
        if (!cold(state) && stack.is(Things.TINDER_FUNGI)) {
            if (!level.isClientSide) {
                stack.consume(1, player);
                ItemStack smouldering = SmoulderingFungusItem.lit(level);
                if (!player.getInventory().add(smouldering)) {
                    player.drop(smouldering, false);
                }
                level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.4F, 1.6F);
                player.displayClientMessage(Component.translatable("message.backcountry.fungus_lit"), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.getItem() instanceof BlockItem || stack.getItem() instanceof CampPotItem) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (cold(state) && stack.is(Things.SMOULDERING_FUNGUS.get())) {
            if (level.isClientSide) {
                return ItemInteractionResult.SUCCESS;
            }
            ServerPlayer survivor = (ServerPlayer) player;
            if (!Kindling.carried(survivor)) {
                survivor.displayClientMessage(Component.translatable("message.backcountry.needs_kindling", Balance.get().fire().kindlingSticks()), true);
            } else {
                Kindling.use(survivor, pos);
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5F, 1.2F);
                light(level, pos, state, campfire);
                Guide.did(survivor, Deed.LIT_FIRE);
            }
            return ItemInteractionResult.CONSUME;
        }
        if (cold(state) && (stack.is(Things.BOW_DRILL.get()) || stack.is(Things.STRIKERS))) {
            if (level.isClientSide) {
                return ItemInteractionResult.SUCCESS;
            }
            ServerPlayer survivor = (ServerPlayer) player;
            if (!Kindling.carried(survivor)) {
                survivor.displayClientMessage(Component.translatable("message.backcountry.needs_kindling", Balance.get().fire().kindlingSticks()), true);
            } else if (stack.is(Things.STRIKERS)) {
                Kindling.use(survivor, pos);
                stack.hurtAndBreak(1, player, hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
                level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1, level.random.nextFloat() * 0.4F + 0.8F);
                light(level, pos, state, campfire);
                Guide.did(survivor, Deed.LIT_FIRE);
            } else {
                Messages.bowDrill(survivor, pos, Kindling.wet(survivor, pos) || Metabolism.body(survivor).has(Condition.NUMB_HANDS));
            }
            return ItemInteractionResult.CONSUME;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    private static ItemInteractionResult feed(ItemStack stack, Level level, BlockPos pos, Player player, CampfireBlockEntity campfire) {
        Fire fire = Fire.of(campfire);
        int free = fire.free();
        if (FirewoodItem.catches(stack) && free < 0) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            if (!FirewoodItem.catches(stack)) {
                player.displayClientMessage(Component.translatable("tooltip.backcountry.too_green"), true);
            } else {
                fire.queue.set(free, stack.split(1));
                campfire.setChanged();
                if (player instanceof ServerPlayer server) {
                    Guide.did(server, Deed.FED_FIRE);
                }
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1, 0.8F);
                player.displayClientMessage(Component.translatable("message.backcountry.queued", fire.queue.stream().filter(piece -> !piece.isEmpty()).count(), Fire.QUEUE),
                        true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CampfireBlockEntity campfire) {
            player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new FireMenu(id, inventory, campfire), Component.translatable("block.backcountry.campfire")),
                    buffer -> buffer.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static void light(Level level, BlockPos pos, BlockState state, CampfireBlockEntity campfire) {
        Fire fire = Fire.of(campfire);
        fire.light();
        Fire.show(level, pos, state, fire);
        campfire.setChanged();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        super.animateTick(state, level, pos, random);
        if (state.getValue(COALS) && random.nextInt(COALS_SMOKE_CHANCE) == 0) {
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.25 + random.nextDouble() / 2, pos.getY() + 0.4, pos.getZ() + 0.25 + random.nextDouble() / 2, 0, 0.02, 0);
            if (random.nextBoolean()) {
                level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.3 + random.nextDouble() * 0.4, pos.getY() + 0.3, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.005, 0);
            }
        }
    }
}
