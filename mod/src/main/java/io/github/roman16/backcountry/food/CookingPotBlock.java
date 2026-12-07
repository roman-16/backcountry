package io.github.roman16.backcountry.food;

import com.mojang.serialization.MapCodec;
import io.github.roman16.backcountry.Backcountry;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.body.Nutrition;
import io.github.roman16.backcountry.gear.Water;
import io.github.roman16.backcountry.gear.WaterVesselItem;
import io.github.roman16.backcountry.guide.Deed;
import io.github.roman16.backcountry.guide.Guide;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = Backcountry.MODID)
public final class CookingPotBlock extends BaseEntityBlock {
    public static final MapCodec<CookingPotBlock> CODEC = simpleCodec(CookingPotBlock::new);
    private static final VoxelShape SHAPE = Block.box(3, -9, 3, 13, 2, 13);
    private static final double CENTRE = 0.5;
    private static final double RIM = 0.125;
    private static final int HUNDREDTHS = 100;
    private static final int POUR_PARTICLES = 16;
    private static final double POUR_SPREAD = 0.25;

    public CookingPotBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).getBlock() instanceof CampfireBlock;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CookingPotEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Things.COOKING_POT_ENTITY.get(), CookingPotEntity::tick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CookingPotEntity pot)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.getItem() instanceof WaterVesselItem) {
            if (!level.isClientSide) {
                Water held = WaterVesselItem.water(stack);
                float poured = (float) Math.min(pot.room(), held.litres());
                if (poured > 0) {
                    stack.set(Things.WATER.get(), held.take(poured));
                    pot.pour(poured);
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.6F, 1.2F);
                }
                tell(player, pot);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.is(Items.BOWL) && !pot.stew().isEmpty() && pot.stew().has(DataComponents.FOOD) && pot.stew().get(DataComponents.FOOD).usingConvertsTo().isPresent()) {
            if (!level.isClientSide) {
                ItemStack served = pot.serve();
                stack.shrink(1);
                if (!player.getInventory().add(served)) {
                    player.drop(served, false);
                }
                if (player instanceof ServerPlayer survivor) {
                    Guide.did(survivor, Deed.SERVED_STEW);
                }
                tell(player, pot);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide && pot.add(stack)) {
            stack.shrink(1);
            tell(player, pot);
            return ItemInteractionResult.SUCCESS;
        }
        if (!level.isClientSide && !pot.stew().isEmpty() && CookingPotEntity.cooks(level, stack)) {
            String holds = CookingPotEntity.servedInBowls(pot.stew()) ? "message.backcountry.pot_holds_bowls" : "message.backcountry.pot_holds";
            player.displayClientMessage(Component.translatable(holds, pot.stew().getCount(), pot.stew().getHoverName()), true);
            return ItemInteractionResult.CONSUME;
        }
        if (!level.isClientSide && Spoilage.spoiled(stack) && Nutrition.of(stack).isEmpty() && stack.is(Things.MOOSE_HEAD.get())) {
            player.displayClientMessage(Component.translatable("message.backcountry.pot_spoiled"), true);
            return ItemInteractionResult.CONSUME;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CookingPotEntity pot) {
            player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new CookingPotMenu(id, inventory, pot), Component.translatable("block.backcountry.cooking_pot")),
                    buffer -> buffer.writeBlockPos(pos));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @SubscribeEvent
    static void pouredOut(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        Level level = event.getLevel();
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()
                || !(level.getBlockEntity(event.getPos()) instanceof CookingPotEntity pot)) {
            return;
        }
        if (level instanceof ServerLevel server) {
            CookingPotEntity.Poured poured = pot.pourOut();
            boolean water = Math.round(poured.litres() * HUNDREDTHS) > 0;
            String litres = String.format(Locale.ROOT, "%.2f", poured.litres());
            Component said;
            if (!poured.stew().isEmpty()) {
                said = water ? Component.translatable("message.backcountry.poured_out_pot", poured.stew().getCount(), poured.stew().getHoverName(), litres)
                        : Component.translatable("message.backcountry.poured_out_stew", poured.stew().getCount(), poured.stew().getHoverName());
            } else {
                said = water ? Component.translatable("message.backcountry.poured_out", litres) : Component.translatable("message.backcountry.nothing_to_pour");
            }
            player.displayClientMessage(said, true);
            if (water || !poured.stew().isEmpty()) {
                BlockPos at = event.getPos();
                server.playSound(null, at, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.6F, 1.2F);
                server.sendParticles(ParticleTypes.SPLASH, at.getX() + CENTRE, at.getY() + RIM, at.getZ() + CENTRE, POUR_PARTICLES, POUR_SPREAD, POUR_SPREAD, POUR_SPREAD, 0);
            }
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
    }

    private static void tell(Player player, CookingPotEntity pot) {
        player.displayClientMessage(CookingPotEntity.status(player.level(), pot.foods(), pot.stew(), pot.waterL(), pot.cookedHours(), pot.lit()), true);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CookingPotEntity pot) {
            pot.foods().forEach(food -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), food));
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), pot.stew());
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
