package io.github.roman16.backcountry.trap;

import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Inspectable;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.body.Calendar;
import io.github.roman16.backcountry.food.Fish;
import io.github.roman16.backcountry.food.Seasons;
import io.github.roman16.backcountry.hunt.Animal;
import io.github.roman16.backcountry.hunt.Track;
import io.github.roman16.backcountry.hunt.TrackBlock;
import io.github.roman16.backcountry.survivor.Team;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class TrapEntity extends BlockEntity implements Inspectable {
    private static final int STEP_TICKS = 20;
    private static final double TICKS_AN_HOUR = 1000;
    private static final double HOURS_A_DAY = 24;
    private static final List<Fish.Catch> FISH = List.of(Fish.GRAYLING, new Fish.Catch("northern_pike", 800, 6000), new Fish.Catch("lake_trout", 1000, 8000),
            new Fish.Catch("char", 500, 3000), new Fish.Catch("burbot", 500, 3000), Fish.WHITEFISH, Fish.SOCKEYE, Fish.COHO, Fish.PINK);
    private ItemStack caught = ItemStack.EMPTY;
    private ItemStack bait = ItemStack.EMPTY;
    private long clock;
    private boolean awake;

    public TrapEntity(BlockPos pos, BlockState state) {
        super(Things.TRAP_ENTITY.get(), pos, state);
    }

    public Kind kind() {
        return ((TrapBlock) getBlockState().getBlock()).kind();
    }

    public ItemStack caught() {
        return caught;
    }

    public ItemStack bait() {
        return bait;
    }

    public void bait(ItemStack offered) {
        bait = offered.copyWithCount(1);
        setChanged();
    }

    public ItemStack take() {
        ItemStack taken = caught;
        caught = ItemStack.EMPTY;
        show();
        return taken;
    }

    public List<ItemStack> contents() {
        return List.of(caught, bait);
    }

    private void show() {
        setChanged();
        if (level != null && getBlockState().getValue(TrapBlock.SPRUNG) != !caught.isEmpty()) {
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(TrapBlock.SPRUNG, !caught.isEmpty()));
        }
    }

    public void watch(ServerLevel level, double hours) {
        if (!caught.isEmpty() || hours <= 0) {
            return;
        }
        Balance.Traps traps = Balance.get().traps();
        double share = hours / HOURS_A_DAY * (bait.isEmpty() ? 1 : traps.baitShare());
        if (kind().fish()) {
            if (level.random.nextDouble() < traps.fishPerDay() * traps.fishShare() * share) {
                caught = fish(level);
                bait = ItemStack.EMPTY;
                show();
            }
            return;
        }
        int day = Calendar.day(level);
        Team team = Team.get(level.getServer());
        for (ResourceLocation id : kind().animals()) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
            Optional<Animal> animal = Animal.of(type);
            if (animal.isEmpty() || !animal.get().inSeason(Seasons.month(level)) || day - team.lastTaken(id.toString()) < animal.get().restDays()
                    || !level.getBiome(worldPosition).is(animal.get().habitat()) || animal.get().nearWater() && !TrapBlock.nearWater(level, worldPosition)) {
                continue;
            }
            double run = kind() == Kind.SMALL_SNARE && animal.get().track().map(track -> onRun(level, track)).orElse(false) ? traps.runShare() : 1;
            if (level.random.nextDouble() < animal.get().perDay() * traps.share() * share * run) {
                ItemStack carcass = new ItemStack(Things.CARCASS_ITEM.get());
                carcass.set(Things.ANIMAL_TYPE.get(), id);
                caught = carcass;
                bait = ItemStack.EMPTY;
                team.took(id.toString(), day);
                show();
                return;
            }
        }
    }

    public boolean onRun(ServerLevel level, Track track) {
        int reach = Balance.get().traps().runBlocks();
        for (BlockPos near : BlockPos.betweenClosed(worldPosition.offset(-reach, -1, -reach), worldPosition.offset(reach, 1, reach))) {
            BlockState state = level.getBlockState(near);
            if (state.is(Things.TRACKS.get()) && state.getValue(TrackBlock.KIND) == track) {
                return true;
            }
        }
        return false;
    }

    private static ItemStack fish(ServerLevel level) {
        return FISH.get(level.random.nextInt(FISH.size())).stack(level.random);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, TrapEntity trap) {
        long now = level.getDayTime();
        if (!trap.awake) {
            trap.awake = true;
            trap.clock = now;
        }
        if ((level.getGameTime() + pos.asLong()) % STEP_TICKS != 0 || !(level instanceof ServerLevel server)) {
            return;
        }
        double hours = Math.max(0, now - trap.clock) / TICKS_AN_HOUR;
        trap.clock = now;
        trap.watch(server, hours);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        if (!caught.isEmpty()) {
            tag.put("caught", caught.save(provider));
        }
        if (!bait.isEmpty()) {
            tag.put("bait", bait.save(provider));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        caught = ItemStack.parseOptional(provider, tag.getCompound("caught"));
        bait = ItemStack.parseOptional(provider, tag.getCompound("bait"));
    }

    @Override
    public List<Component> inspect() {
        if (!caught().isEmpty()) {
            return List.of(Component.translatable("trap.backcountry.caught", caught().getHoverName()));
        }
        return List.of(Component.translatable(bait().isEmpty() ? "message.backcountry.trap_set" : "message.backcountry.trap_set_baited"));
    }
}
