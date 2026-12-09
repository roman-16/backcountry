package io.github.roman16.backcountry.hunt;

import io.github.roman16.backcountry.Backcountry;
import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.body.Calendar;
import io.github.roman16.backcountry.body.Climate;
import io.github.roman16.backcountry.body.Metabolism;
import io.github.roman16.backcountry.body.Rooms;
import io.github.roman16.backcountry.food.Fish;
import io.github.roman16.backcountry.gear.Hotbar;
import io.github.roman16.backcountry.gear.Water;
import io.github.roman16.backcountry.gear.WaterVesselItem;
import io.github.roman16.backcountry.guide.Deed;
import io.github.roman16.backcountry.guide.FieldNotes;
import io.github.roman16.backcountry.guide.Guide;
import io.github.roman16.backcountry.survivor.Team;
import io.github.roman16.backcountry.weather.Snow;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.DoubleSupplier;
import java.util.stream.Collectors;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(modid = Backcountry.MODID)
public final class Arulaaq {
    public static final ResourceLocation TYPE = ResourceLocation.fromNamespaceAndPath("cnc", "sasquatch");
    public static final ResourceLocation KNOCK = ResourceLocation.fromNamespaceAndPath("cnc", "entity.sasquatch.knock");
    public static final String NOTE = FieldNotes.Kind.ANIMAL.id() + ":" + TYPE;
    public static final long UNTIL_SUNRISE = Long.MAX_VALUE;
    private static final Logger LOGGER = LoggerFactory.getLogger(Backcountry.MODID);
    private static final int TICKS_A_SECOND = 20;
    private static final double TICKS_AN_HOUR = 1000;
    private static final double MORNING_HOURS = 6;
    private static final float BLOCKS_A_VOLUME = 16;
    private static final float TEAR_PITCH = 0.8F;
    private static final float LOOK_BLOCKS = 128;
    private static final int AWAY_BLOCKS = 16;
    private static final int AWAY_HEIGHT = 7;
    private static final int WALK_OFF_TICKS = 200;
    private static final int PRINT_STEP = 2;
    private static final int RING_PRINTS = 16;
    private static final int LEADING_PRINTS = 4;
    private static final int WALL_BLOCKS = 2;
    private static final int ROOM_BLOCKS = 16;
    private static final int TRUNK_SEARCH = 4;
    private static final double HEAD_SHARE = 0.9;
    private static final double SURFACE_LIFT = 0.125;
    private static final double REACH_BLOCKS = 4;
    private static Optional<Knock> knock = Optional.empty();
    private static Optional<Door> door = Optional.empty();

    private Arulaaq() {}

    public enum Reason {
        SIGN,
        BAIT,
        ANSWER,
        DOOR
    }

    public record Visit(Reason reason, long leaveAt, Set<UUID> watchers) {
        public static final Visit NONE = new Visit(Reason.SIGN, Long.MIN_VALUE, Set.of());

        public Visit(Reason reason, long leaveAt) {
            this(reason, leaveAt, new HashSet<>());
        }

        boolean leaving(long now) {
            return now >= leaveAt;
        }
    }

    private record Knock(long at, BlockPos from) {}

    private record Door(long at, Set<UUID> hearers) {}

    private record Spot(double angle, BlockPos ground) {}

    public static boolean is(Entity entity) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).equals(TYPE);
    }

    public static boolean knows(ServerPlayer player) {
        return FieldNotes.get(player.server).of(player).stream().anyMatch(note -> note.id().equals(NOTE));
    }

    @SubscribeEvent
    static void tick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().overworld();
        if (level.getGameTime() % ((long) Balance.get().director().checkSeconds() * TICKS_A_SECOND) != 0) {
            return;
        }
        Optional<EntityType<?>> type = BuiltInRegistries.ENTITY_TYPE.getOptional(TYPE);
        if (type.isEmpty()) {
            return;
        }
        ArulaaqDays days = ArulaaqDays.get(level.getServer());
        roll(days, Calendar.day(level), level.random);
        List<ServerPlayer> living = level.players().stream().filter(Metabolism::lives).toList();
        boolean dark = Climate.dark(level);
        if (days.waiting() && Climate.hour(level) >= days.dueHours() && meet(level, type.get(), living, dark)) {
            days.met();
        }
        if (dark) {
            lure(level, type.get(), days, living);
        } else {
            days.answer(Optional.empty());
        }
    }

    public static void roll(ArulaaqDays days, int day, RandomSource random) {
        if (days.day() == day) {
            return;
        }
        if (days.waiting()) {
            LOGGER.info("Day {}: today's sign found no one to meet it", Calendar.dayOfYear(days.day()));
        }
        boolean comes = random.nextDouble() < Balance.get().arulaaq().signShare();
        days.begin(day, comes, random.nextDouble() * (Balance.get().sleep().bedHour() - Climate.clock(0L)));
        if (!comes) {
            LOGGER.info("Day {}: nothing today", Calendar.dayOfYear(day));
        }
    }

    public static boolean meet(ServerLevel level, EntityType<?> type, List<ServerPlayer> survivors, boolean dark) {
        List<ServerPlayer> awake = new ArrayList<>(survivors.stream().filter(player -> !player.isSleeping()).toList());
        Util.shuffle(awake, level.random);
        for (ServerPlayer player : awake) {
            if (dark ? knockFor(level, player, survivors) : marks(level, type, player)) {
                return true;
            }
        }
        return false;
    }

    private static String day(ServerLevel level) {
        return Integer.toString(Calendar.dayOfYear(Calendar.day(level)));
    }

    private static String at(BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }

    private static String names(List<ServerPlayer> players) {
        return players.stream().map(player -> player.getGameProfile().getName()).collect(Collectors.joining(", "));
    }

    private static int night(ServerLevel level) {
        int day = Calendar.day(level);
        return Climate.hour(level) < MORNING_HOURS ? day - 1 : day;
    }

    private static BlockPos ground(ServerLevel level, Vec3 from, double angle, double blocks) {
        BlockPos column = BlockPos.containing(from.x + Math.cos(angle) * blocks, from.y, from.z + Math.sin(angle) * blocks);
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
    }

    private static double direction(ServerLevel level) {
        return level.random.nextDouble() * Math.PI * 2;
    }

    private static double between(ServerLevel level, double near, double far) {
        return near + level.random.nextDouble() * (far - near);
    }

    public static boolean firm(BlockGetter level, BlockPos ground) {
        return !Director.wet(level, ground) && !level.getBlockState(ground).is(Blocks.POWDER_SNOW) && !level.getBlockState(ground.below()).is(Blocks.POWDER_SNOW);
    }

    private static Optional<Spot> firmGround(ServerLevel level, Vec3 from, DoubleSupplier angles) {
        Balance.Arulaaq rules = Balance.get().arulaaq();
        for (int attempt = 0; attempt < rules.tries(); attempt++) {
            double angle = angles.getAsDouble();
            BlockPos ground = ground(level, from, angle, between(level, rules.nearBlocks(), rules.farBlocks()));
            if (firm(level, ground)) {
                return Optional.of(new Spot(angle, ground));
            }
        }
        return Optional.empty();
    }

    private static double headHeight() {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(TYPE).map(type -> (double) type.getDimensions().height()).orElse(2.0) * HEAD_SHARE;
    }

    private static boolean clear(ServerLevel level, Vec3 eye, Vec3 target, Entity looker) {
        return level.clip(new ClipContext(eye, target, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, looker)).getType() == HitResult.Type.MISS;
    }

    public static boolean inView(ServerLevel level, ServerPlayer player, BlockPos ground, double high) {
        BlockPos surface = Snow.surface(level, ground);
        return firm(level, ground) && level.canSeeSky(surface)
                && clear(level, player.getEyePosition(), Vec3.atBottomCenterOf(surface).add(0, SURFACE_LIFT + high, 0), player);
    }

    private static Optional<Spot> inSight(ServerLevel level, ServerPlayer player, double near, double far, double high) {
        Balance.Arulaaq rules = Balance.get().arulaaq();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double facing = Math.atan2(look.z, look.x);
        double half = Math.toRadians(rules.viewDegrees() / 2);
        for (int attempt = 0; attempt < rules.sightTries(); attempt++) {
            double angle = facing + (level.random.nextDouble() * 2 - 1) * half;
            double blocks = between(level, near, far);
            BlockPos column = BlockPos.containing(eye.x + Math.cos(angle) * blocks, eye.y, eye.z + Math.sin(angle) * blocks);
            if (!level.isLoaded(column)) {
                continue;
            }
            BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            if (inView(level, player, ground, high)) {
                return Optional.of(new Spot(angle, ground));
            }
        }
        return Optional.empty();
    }

    public static boolean watching(ServerPlayer player, Entity figure) {
        Balance.Arulaaq rules = Balance.get().arulaaq();
        Vec3 eye = player.getEyePosition();
        Vec3 toward = figure.getEyePosition().subtract(eye);
        if (toward.length() > rules.goneBlocks()) {
            return false;
        }
        return player.getLookAngle().dot(toward.normalize()) >= Math.cos(Math.toRadians(rules.viewDegrees() / 2))
                && clear(player.serverLevel(), eye, figure.getEyePosition(), player);
    }

    public static boolean hidden(ServerPlayer player) {
        return player.isCrouching() && BrushBlindBlock.near(player.level(), player.blockPosition(), Balance.get().arulaaq().blindBlocks());
    }

    private static double vanishes(ServerPlayer player, Visit visit) {
        Balance.Arulaaq rules = Balance.get().arulaaq();
        if (visit.reason() == Reason.DOOR) {
            return rules.doorNearBlocks() / 2;
        }
        return hidden(player) ? rules.hiddenVanishBlocks() : rules.vanishBlocks();
    }

    private static boolean knockFor(ServerLevel level, ServerPlayer player, List<ServerPlayer> survivors) {
        if (Rooms.around(level, player.blockPosition()).sealed()) {
            knockOnRoom(level, player, survivors);
        } else {
            knock(level, ground(level, player.position(), direction(level), Balance.get().arulaaq().knockBlocks()), survivors);
        }
        return true;
    }

    private static boolean marks(ServerLevel level, EntityType<?> type, ServerPlayer player) {
        Balance.Arulaaq rules = Balance.get().arulaaq();
        Optional<Spot> prints = inSight(level, player, rules.printsNearBlocks(), rules.printsFarBlocks(), 0);
        if (prints.isEmpty()) {
            return false;
        }
        Optional<BlockPos> bark = lay(level, prints.get().ground(), prints.get().angle(), player.blockPosition());
        LOGGER.info("Day {}: {} at {}, for {}", day(level), bark.isPresent() ? "prints and torn bark" : "prints", at(prints.get().ground()), names(List.of(player)));
        if (abroad(level, type).isEmpty() && level.random.nextDouble() < rules.glimpseShare()) {
            inSight(level, player, rules.nearBlocks(), rules.farBlocks(), headHeight()).ifPresent(spot -> {
                if (appear(level, type, spot.ground(), new Visit(Reason.SIGN, level.getGameTime() + (long) (rules.stayHours() * TICKS_AN_HOUR)))) {
                    LOGGER.info("Day {}: a figure at {}, in sight of {}", day(level), at(spot.ground()), names(List.of(player)));
                }
            });
        }
        return true;
    }

    private static void knock(ServerLevel level, BlockPos from, List<ServerPlayer> survivors) {
        double heard = Balance.get().arulaaq().knockHeardBlocks();
        sound(level, from, (float) (heard / BLOCKS_A_VOLUME));
        knock = Optional.of(new Knock(level.getGameTime(), from));
        List<ServerPlayer> hearers = survivors.stream().filter(player -> !player.isSleeping() && player.blockPosition().distSqr(from) <= heard * heard).toList();
        for (ServerPlayer player : hearers) {
            player.displayClientMessage(Component.translatable("message.backcountry.arulaaq.knock"), true);
            Guide.did(player, Deed.HEARD_KNOCK);
        }
        LOGGER.info("Day {}: a knock on wood at {}, heard by {}", day(level), at(from), names(hearers));
    }

    private static void sound(ServerLevel level, BlockPos at, float volume) {
        BuiltInRegistries.SOUND_EVENT.getOptional(KNOCK).ifPresent(sound -> level.playSound(null, at, sound, SoundSource.AMBIENT, volume, 1));
    }

    private static void knockOnRoom(ServerLevel level, ServerPlayer knocked, List<ServerPlayer> survivors) {
        BlockPos centre = knocked.blockPosition();
        List<ServerPlayer> hearers = survivors.stream().filter(player -> !player.isSleeping() && player.blockPosition().closerThan(centre, ROOM_BLOCKS)
                && Rooms.around(level, player.blockPosition()).sealed()).toList();
        sound(level, centre.relative(Direction.Plane.HORIZONTAL.getRandomDirection(level.random), WALL_BLOCKS), 1);
        for (ServerPlayer player : hearers) {
            player.displayClientMessage(Component.translatable("message.backcountry.arulaaq.wall"), true);
            Guide.did(player, Deed.HEARD_KNOCK);
        }
        door = Optional.of(new Door(level.getGameTime(), hearers.stream().map(Entity::getUUID).collect(Collectors.toSet())));
        ring(level, centre);
        LOGGER.info("Day {}: three knocks on a room at {}, heard by {}", day(level), at(centre), names(hearers));
    }

    private static void ring(ServerLevel level, BlockPos centre) {
        double radius = Balance.get().arulaaq().ringBlocks();
        long now = level.getDayTime();
        Vec3 middle = Vec3.atBottomCenterOf(centre);
        BlockPos last = centre;
        for (int print = 0; print < RING_PRINTS; print++) {
            double angle = 2 * Math.PI * print / RING_PRINTS;
            BlockPos at = ground(level, middle, angle, radius);
            Direction along = Direction.getNearest(-Math.sin(angle), 0, Math.cos(angle));
            if (at.getY() <= centre.getY() + 1) {
                Tracks.mark(level, at, Track.ARULAAQ, along, now, false);
            }
            last = at;
        }
        Direction away = Direction.getNearest(last.getX() - centre.getX(), 0, last.getZ() - centre.getZ());
        for (int print = 1; print <= LEADING_PRINTS; print++) {
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, last.relative(away, print * PRINT_STEP));
            Tracks.mark(level, at, Track.ARULAAQ, away, now, false);
        }
    }

    public static Optional<BlockPos> lay(ServerLevel level, BlockPos spot, double angle, BlockPos watcher) {
        Balance.Arulaaq rules = Balance.get().arulaaq();
        Direction across = Direction.getNearest(Math.cos(angle + Math.PI / 2), 0, Math.sin(angle + Math.PI / 2));
        BlockPos start = spot.relative(across.getOpposite(), rules.prints() / 2 * PRINT_STEP);
        long now = level.getDayTime();
        for (int print = 0; print < rules.prints(); print++) {
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, start.relative(across, print * PRINT_STEP));
            Tracks.mark(level, at, Track.ARULAAQ, across, now, false);
        }
        Optional<BlockPos> bark = tearBark(level, spot, watcher);
        bark.ifPresent(torn -> level.playSound(null, torn, SoundEvents.AXE_STRIP, SoundSource.AMBIENT, (float) (rules.tearHeardBlocks() / BLOCKS_A_VOLUME), TEAR_PITCH));
        return bark;
    }

    public static Optional<BlockPos> tearBark(ServerLevel level, BlockPos near, BlockPos watcher) {
        Balance.Arulaaq rules = Balance.get().arulaaq();
        int reach = rules.barkSearchBlocks();
        List<BlockPos> columns = new ArrayList<>();
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                columns.add(near.offset(x, 0, z));
            }
        }
        columns.sort(Comparator.comparingDouble(column -> column.distSqr(near)));
        for (BlockPos column : columns) {
            for (int dy = TRUNK_SEARCH; dy >= -TRUNK_SEARCH; dy--) {
                BlockPos base = column.above(dy);
                if (!level.getBlockState(base).is(BlockTags.LOGS) || level.getBlockState(base.below()).is(BlockTags.LOGS)) {
                    continue;
                }
                List<Direction> faces = new ArrayList<>(Direction.Plane.HORIZONTAL.stream().toList());
                faces.sort(Comparator.comparingDouble(face -> base.relative(face).distSqr(watcher)));
                for (Direction face : faces) {
                    BlockPos cell = Snow.surface(level, base.relative(face)).above(rules.barkHeight() - 1);
                    if (level.getBlockState(cell.relative(face.getOpposite())).is(BlockTags.LOGS) && level.getBlockState(cell).isAir()) {
                        level.setBlockAndUpdate(cell, Things.TORN_BARK.get().defaultBlockState().setValue(TornBarkBlock.FACING, face));
                        return Optional.of(cell);
                    }
                }
                break;
            }
        }
        return Optional.empty();
    }

    private static Optional<Mob> abroad(ServerLevel level, EntityType<?> type) {
        return level.getEntities(type, Arulaaq::visiting).stream().filter(Mob.class::isInstance).map(Mob.class::cast).findFirst();
    }

    private static boolean visiting(Entity entity) {
        return entity.hasData(Things.VISIT);
    }

    public static boolean appear(ServerLevel level, EntityType<?> type, BlockPos ground, Visit visit) {
        if (abroad(level, type).isPresent() || !(type.create(level) instanceof Mob figure)) {
            return false;
        }
        BlockPos at = Snow.surface(level, ground);
        figure.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        figure.setData(Things.VISIT, visit);
        return level.addFreshEntity(figure);
    }

    private static void lure(ServerLevel level, EntityType<?> type, ArulaaqDays days, List<ServerPlayer> living) {
        Balance.Arulaaq rules = Balance.get().arulaaq();
        int night = night(level);
        if (days.night() != night) {
            days.night(night, level.random.nextDouble() < rules.lurePerNight());
        }
        days.answer().filter(answer -> level.getGameTime() >= answer.arriveAt()).ifPresent(answer -> arrive(level, type, days, answer));
        if (!days.lured() || abroad(level, type).isPresent()) {
            return;
        }
        for (ItemEntity bait : level.getEntities(EntityType.ITEM, item -> item.hasData(Things.BAIT) && !item.isInWater() && level.isPositionEntityTicking(item.blockPosition()))) {
            boolean watchedClose = living.stream().anyMatch(player -> player.distanceTo(bait) < rules.vanishBlocks() && !hidden(player));
            boolean watched = living.stream().anyMatch(player -> player.distanceTo(bait) <= rules.goneBlocks());
            if (watched && !watchedClose && appear(level, type, bait.blockPosition(), new Visit(Reason.BAIT, UNTIL_SUNRISE))) {
                LOGGER.info("Day {}: came to the bait at {}", day(level), at(bait.blockPosition()));
                return;
            }
        }
    }

    private static void arrive(ServerLevel level, EntityType<?> type, ArulaaqDays days, ArulaaqDays.Answer answer) {
        long late = answer.arriveAt() + (long) (Balance.get().arulaaq().answerHours() * TICKS_AN_HOUR);
        if (!(level.getPlayerByUUID(answer.by()) instanceof ServerPlayer player) || !Metabolism.lives(player) || player.isSleeping() || level.getGameTime() > late) {
            days.answer(Optional.empty());
            return;
        }
        if (abroad(level, type).isPresent()) {
            return;
        }
        double toward = Math.atan2(answer.from().getZ() - player.getZ(), answer.from().getX() - player.getX());
        firmGround(level, player.position(), () -> toward).ifPresent(spot -> {
            if (appear(level, type, spot.ground(), new Visit(Reason.ANSWER, UNTIL_SUNRISE))) {
                LOGGER.info("Day {}: came to an answered knock at {}, for {}", day(level), at(spot.ground()), names(List.of(player)));
            }
            days.answer(Optional.empty());
        });
    }

    public static Visit dawn(Visit visit, boolean dark, long now) {
        return visit.leaveAt() == UNTIL_SUNRISE && !dark ? new Visit(visit.reason(), now, visit.watchers()) : visit;
    }

    @SubscribeEvent
    static void steppedOut(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % TICKS_A_SECOND != 0 || door.isEmpty()) {
            return;
        }
        Balance.Arulaaq rules = Balance.get().arulaaq();
        ServerLevel level = player.serverLevel();
        Door knocked = door.get();
        if (level.getGameTime() - knocked.at() > (long) rules.doorSeconds() * TICKS_A_SECOND) {
            door = Optional.empty();
            return;
        }
        Optional<EntityType<?>> type = BuiltInRegistries.ENTITY_TYPE.getOptional(TYPE);
        if (type.isEmpty() || !knocked.hearers().contains(player.getUUID()) || !Metabolism.lives(player)
                || !level.canSeeSky(BlockPos.containing(player.getEyePosition())) || abroad(level, type.get()).isPresent()) {
            return;
        }
        inSight(level, player, rules.doorNearBlocks(), rules.doorFarBlocks(), headHeight()).ifPresent(spot -> {
            if (appear(level, type.get(), spot.ground(), new Visit(Reason.DOOR, level.getGameTime()))) {
                LOGGER.info("Day {}: walking off at {}, for {}", day(level), at(spot.ground()), names(List.of(player)));
            }
            door = Optional.empty();
        });
    }

    @SubscribeEvent
    static void joined(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !is(event.getEntity()) || !(event.getEntity() instanceof Mob figure)) {
            return;
        }
        if (event.loadedFromDisk()) {
            event.setCanceled(true);
            return;
        }
        if (!figure.hasData(Things.VISIT)) {
            figure.setData(Things.VISIT, new Visit(Reason.SIGN, event.getLevel().getGameTime() + (long) (Balance.get().arulaaq().stayHours() * TICKS_AN_HOUR)));
        }
        figure.goalSelector.removeAllGoals(goal -> true);
        figure.targetSelector.removeAllGoals(goal -> true);
        figure.goalSelector.addGoal(1, new LookAtPlayerGoal(figure, Player.class, LOOK_BLOCKS, 1));
    }

    @SubscribeEvent
    static void watch(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof PathfinderMob figure) || figure.level().isClientSide || figure.tickCount % TICKS_A_SECOND != 0 || !visiting(figure)) {
            return;
        }
        ServerLevel level = (ServerLevel) figure.level();
        Balance.Arulaaq rules = Balance.get().arulaaq();
        long now = level.getGameTime();
        Visit visit = dawn(figure.getData(Things.VISIT), Climate.dark(level), now);
        figure.setData(Things.VISIT, visit);
        List<ServerPlayer> living = level.players().stream().filter(Metabolism::lives).toList();
        Optional<ServerPlayer> nearest = living.stream().min(Comparator.comparingDouble(player -> player.distanceToSqr(figure)));
        if (nearest.isEmpty() || nearest.get().distanceTo(figure) > rules.goneBlocks()
                || living.stream().anyMatch(player -> player.distanceTo(figure) < vanishes(player, visit))) {
            figure.discard();
            return;
        }
        for (ServerPlayer player : living) {
            if (watching(player, figure)) {
                Guide.did(player, Deed.SAW_ARULAAQ);
                if (visit.reason() == Reason.DOOR) {
                    Guide.did(player, Deed.SAW_ARULAAQ_DOOR);
                }
            }
        }
        if (visit.reason() == Reason.DOOR && (now >= visit.leaveAt() + (long) rules.doorSeconds() * TICKS_A_SECOND || !level.canSeeSky(figure.blockPosition().above()))) {
            figure.discard();
            return;
        }
        if (!visit.leaving(now)) {
            return;
        }
        if (visit.reason() == Reason.BAIT && now < visit.leaveAt() + TICKS_A_SECOND) {
            List<? extends ItemEntity> taken = level.getEntities(EntityType.ITEM, item -> item.hasData(Things.BAIT) && item.distanceTo(figure) <= REACH_BLOCKS);
            taken.forEach(Entity::discard);
            if (!taken.isEmpty()) {
                LOGGER.info("Day {}: took the bait at {}", day(level), at(figure.blockPosition()));
            }
        }
        if (visit.reason() != Reason.DOOR && now >= visit.leaveAt() + WALK_OFF_TICKS) {
            figure.discard();
            return;
        }
        if (figure.getNavigation().isDone()) {
            Vec3 away = DefaultRandomPos.getPosAway(figure, AWAY_BLOCKS, AWAY_HEIGHT, nearest.get().position());
            if (away != null) {
                figure.getNavigation().moveTo(away.x, away.y, away.z, 1);
            }
        }
    }

    @SubscribeEvent
    static void hit(LivingIncomingDamageEvent event) {
        if (!event.getEntity().level().isClientSide && visiting(event.getEntity())) {
            event.setCanceled(true);
            event.getEntity().discard();
        }
    }

    @SubscribeEvent
    static void baited(ItemTossEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player) || !knows(player)) {
            return;
        }
        ItemStack bait = event.getEntity().getItem();
        if (!Fish.is(bait.getItem()) || !bait.has(Things.SMOKED.get())) {
            return;
        }
        double camp = Balance.get().arulaaq().baitCampBlocks();
        boolean nearCamp = Team.get(player.server).caches().stream().anyMatch(cache -> cache.distSqr(player.blockPosition()) < camp * camp);
        if (nearCamp) {
            player.displayClientMessage(Component.translatable("message.backcountry.arulaaq.near_camp", (int) camp), true);
            return;
        }
        event.getEntity().setData(Things.BAIT, true);
        event.getEntity().lifespan = Integer.MAX_VALUE;
        Guide.did(player, Deed.BAITED_ARULAAQ);
        player.displayClientMessage(Component.translatable("message.backcountry.arulaaq.baited", (int) Balance.get().arulaaq().vanishBlocks(), (int) Balance.get().arulaaq().hiddenVanishBlocks()), true);
    }

    @SubscribeEvent
    static void answered(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START || !knows(player)
                || !player.getMainHandItem().is(ItemTags.AXES) || !player.level().getBlockState(event.getPos()).is(BlockTags.LOGS)) {
            return;
        }
        Balance.Arulaaq rules = Balance.get().arulaaq();
        RandomSource random = player.level().getRandom();
        long now = player.level().getGameTime();
        knock.filter(heard -> now - heard.at() <= (long) rules.answerSeconds() * TICKS_A_SECOND
                && heard.from().distSqr(player.blockPosition()) <= 4 * rules.knockBlocks() * rules.knockBlocks()).ifPresent(heard -> {
                    knock = Optional.empty();
                    Guide.did(player, Deed.ANSWERED_KNOCK);
                    player.displayClientMessage(Component.translatable("message.backcountry.arulaaq.answered"), true);
                    ArulaaqDays days = ArulaaqDays.get(player.server);
                    if (random.nextDouble() < rules.answerShare()) {
                        days.answer(Optional.of(new ArulaaqDays.Answer(player.getUUID(), heard.from(), now + (long) (random.nextDouble() * rules.answerHours() * TICKS_AN_HOUR))));
                    }
                    if (!days.lured() && random.nextDouble() < rules.lurePerNight() / (1 - rules.lurePerNight())) {
                        days.lure();
                    }
                });
    }

    @SubscribeEvent
    static void pressed(PlayerInteractEvent.RightClickBlock event) {
        if (!event.getItemStack().is(Items.CLAY_BALL)) {
            return;
        }
        BlockState print = event.getLevel().getBlockState(event.getPos());
        if (!(print.getBlock() instanceof TrackBlock) || print.getValue(TrackBlock.KIND) != Track.ARULAAQ) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        double needed = Balance.get().arulaaq().castWaterL();
        Optional<ItemStack> vessel = Hotbar.held(player).stream()
                .filter(stack -> stack.getItem() instanceof WaterVesselItem && WaterVesselItem.water(stack).litres() >= needed).findFirst();
        if (vessel.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.backcountry.arulaaq.cast_dry"), true);
            return;
        }
        Water water = WaterVesselItem.water(vessel.get());
        float left = (float) (water.litres() - needed);
        vessel.get().set(Things.WATER.get(), left > 0 ? new Water(water.drink(), water.boiled(), water.source(), left) : Water.EMPTY);
        event.getItemStack().shrink(1);
        ItemStack cast = new ItemStack(Things.PRINT_CAST.get());
        if (!player.getInventory().add(cast)) {
            player.drop(cast, false);
        }
        player.level().playSound(null, event.getPos(), SoundEvents.MUD_PLACE, SoundSource.PLAYERS, 1, 1);
        player.displayClientMessage(Component.translatable("message.backcountry.arulaaq.cast"), true);
        Guide.did(player, Deed.PRESSED_CAST);
    }

    public static void read(ServerPlayer player, BlockState state) {
        if (state.getBlock() instanceof TrackBlock && state.getValue(TrackBlock.KIND) == Track.ARULAAQ) {
            Guide.did(player, Deed.READ_ARULAAQ_TRACKS);
        } else if (state.getBlock() instanceof TornBarkBlock) {
            Guide.did(player, Deed.READ_TORN_BARK);
        }
    }

    @SubscribeEvent
    static void stopped(ServerStoppedEvent event) {
        knock = Optional.empty();
        door = Optional.empty();
    }

    public static void sighted(ServerPlayer player, Entity seen) {
        Visit visit = seen.getData(Things.VISIT);
        boolean known = knows(player);
        FieldNotes.note(player, NOTE);
        Guide.did(player, Deed.NOTED_ARULAAQ);
        if (known && visit.watchers().add(player.getUUID())) {
            Guide.did(player, Deed.SAW_ARULAAQ_AGAIN);
        }
        visit.watchers().add(player.getUUID());
        if (visit.reason() == Reason.DOOR) {
            Guide.did(player, Deed.SAW_ARULAAQ_DOOR);
        }
        boolean lured = visit.reason() == Reason.BAIT || visit.reason() == Reason.ANSWER;
        if (lured && player.distanceTo(seen) > vanishes(player, visit)) {
            Guide.did(player, Deed.SAW_ARULAAQ_LURED);
            Guide.did(player, visit.reason() == Reason.BAIT ? Deed.SAW_ARULAAQ_AT_BAIT : Deed.SAW_ARULAAQ_ANSWER);
            if (visit.leaving(player.level().getGameTime())) {
                Guide.did(player, Deed.SAW_ARULAAQ_LEAVE);
            }
        }
    }
}
