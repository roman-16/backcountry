package io.github.roman16.backcountry.hunt;

import io.github.roman16.backcountry.Backcountry;
import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.body.Climate;
import io.github.roman16.backcountry.body.Metabolism;
import io.github.roman16.backcountry.food.Fish;
import io.github.roman16.backcountry.guide.Deed;
import io.github.roman16.backcountry.guide.FieldNotes;
import io.github.roman16.backcountry.guide.Guide;
import io.github.roman16.backcountry.survivor.Team;
import io.github.roman16.backcountry.weather.Snow;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.DoubleSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = Backcountry.MODID)
public final class Arulaaq {
    public static final ResourceLocation TYPE = ResourceLocation.fromNamespaceAndPath("cnc", "sasquatch");
    public static final String NOTE = FieldNotes.Kind.ANIMAL.id() + ":" + TYPE;
    private static final ResourceLocation KNOCK = ResourceLocation.fromNamespaceAndPath("cnc", "sasquatch_knock");
    private static final int TICKS_A_SECOND = 20;
    private static final double TICKS_AN_HOUR = 1000;
    private static final double HOURS_A_DAY = 24;
    private static final float KNOCK_VOLUME = 8;
    private static final float LOOK_BLOCKS = 128;
    private static final int AWAY_BLOCKS = 16;
    private static final int AWAY_HEIGHT = 7;
    private static final int WALK_OFF_TICKS = 200;
    private static final int PRINT_STEP = 2;
    private static final double REACH_BLOCKS = 4;
    private static Optional<Knock> knock = Optional.empty();
    private static Optional<Answer> answer = Optional.empty();

    private Arulaaq() {}

    public enum Reason {
        SIGN,
        BAIT,
        ANSWER
    }

    public record Visit(Reason reason, long leaveAt, Set<UUID> watchers) {
        public static final Visit NONE = new Visit(Reason.SIGN, Long.MIN_VALUE, Set.of());

        Visit(Reason reason, long leaveAt) {
            this(reason, leaveAt, new HashSet<>());
        }

        boolean leaving(long now) {
            return now >= leaveAt;
        }
    }

    private record Knock(long at, BlockPos from) {}

    private record Answer(long at, UUID by, BlockPos from) {}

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
        int interval = Balance.get().director().checkSeconds() * TICKS_A_SECOND;
        if (level.getGameTime() % interval != 0) {
            return;
        }
        Optional<EntityType<?>> type = BuiltInRegistries.ENTITY_TYPE.getOptional(TYPE);
        List<ServerPlayer> living = level.players().stream().filter(Metabolism::lives).toList();
        if (type.isEmpty() || living.isEmpty()) {
            return;
        }
        Balance.Arulaaq rules = Balance.get().arulaaq();
        double rollsADay = HOURS_A_DAY * TICKS_AN_HOUR / interval;
        if (level.random.nextDouble() < rules.signPerDay() / rollsADay) {
            sign(level, type.get(), living.get(level.random.nextInt(living.size())));
        }
        if (night(level)) {
            double rollsANight = (HOURS_A_DAY - rules.duskHour() + rules.firstLightHour()) * TICKS_AN_HOUR / interval;
            lure(level, type.get(), rules.lurePerNight() / rollsANight);
        }
    }

    private static boolean night(ServerLevel level) {
        return night(level.getDayTime());
    }

    public static boolean night(long dayTime) {
        Balance.Arulaaq rules = Balance.get().arulaaq();
        double clock = Climate.clock(dayTime);
        return clock >= rules.duskHour() || clock < rules.firstLightHour();
    }

    private static long firstLight(ServerLevel level) {
        return level.getGameTime() + untilFirstLight(level.getDayTime());
    }

    public static long untilFirstLight(long dayTime) {
        long day = (long) (HOURS_A_DAY * TICKS_AN_HOUR);
        return Math.floorMod((long) Math.ceil((Balance.get().arulaaq().firstLightHour() - Climate.clock(dayTime)) * TICKS_AN_HOUR), day);
    }

    private static boolean wild(ServerLevel level, BlockPos pos) {
        return level.canSeeSky(pos.above()) && (level.getBiome(pos).is(BiomeTags.IS_TAIGA) || level.getBiome(pos).is(BiomeTags.IS_FOREST));
    }

    private static BlockPos ground(ServerLevel level, Vec3 from, double angle, double blocks) {
        BlockPos column = BlockPos.containing(from.x + Math.cos(angle) * blocks, from.y, from.z + Math.sin(angle) * blocks);
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
    }

    private static double direction(ServerLevel level) {
        return level.random.nextDouble() * Math.PI * 2;
    }

    private static double distance(ServerLevel level) {
        Balance.Arulaaq rules = Balance.get().arulaaq();
        return rules.nearBlocks() + level.random.nextDouble() * (rules.farBlocks() - rules.nearBlocks());
    }

    public static boolean firm(BlockGetter level, BlockPos ground) {
        return !Director.wet(level, ground) && !level.getBlockState(ground).is(Blocks.POWDER_SNOW) && !level.getBlockState(ground.below()).is(Blocks.POWDER_SNOW);
    }

    private static Optional<Spot> firmGround(ServerLevel level, Vec3 from, DoubleSupplier angles) {
        for (int attempt = 0; attempt < Balance.get().arulaaq().tries(); attempt++) {
            double angle = angles.getAsDouble();
            BlockPos ground = ground(level, from, angle, distance(level));
            if (firm(level, ground)) {
                return Optional.of(new Spot(angle, ground));
            }
        }
        return Optional.empty();
    }

    private static void sign(ServerLevel level, EntityType<?> type, ServerPlayer player) {
        if (!wild(level, player.blockPosition())) {
            return;
        }
        Balance.Arulaaq rules = Balance.get().arulaaq();
        Optional<Spot> glimpse = level.random.nextDouble() < rules.glimpseShare() ? firmGround(level, player.position(), () -> direction(level)) : Optional.empty();
        double angle = glimpse.map(Spot::angle).orElseGet(() -> direction(level));
        if (night(level)) {
            knock(level, ground(level, player.position(), angle, rules.knockBlocks()));
        } else {
            prints(level, ground(level, player.position(), angle, rules.trackBlocks()));
        }
        glimpse.ifPresent(spot -> appear(level, type, spot.ground(), new Visit(Reason.SIGN, level.getGameTime() + (long) (rules.stayHours() * TICKS_AN_HOUR))));
    }

    private static void knock(ServerLevel level, BlockPos from) {
        BuiltInRegistries.SOUND_EVENT.getOptional(KNOCK).ifPresent(sound -> level.playSound(null, from, sound, SoundSource.AMBIENT, KNOCK_VOLUME, 1));
        knock = Optional.of(new Knock(level.getGameTime(), from));
        double heard = Balance.get().arulaaq().knockBlocks() * 2;
        for (ServerPlayer player : level.players()) {
            if (Metabolism.lives(player) && player.blockPosition().distSqr(from) <= heard * heard) {
                player.displayClientMessage(Component.translatable("message.backcountry.arulaaq.knock"), true);
            }
        }
    }

    private static void prints(ServerLevel level, BlockPos start) {
        Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(level.random);
        for (int print = 0; print < Balance.get().arulaaq().prints(); print++) {
            BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, start.relative(facing, print * PRINT_STEP));
            Tracks.mark(level, at, Track.ARULAAQ, facing, level.getGameTime(), false);
        }
    }

    private static Optional<Mob> abroad(ServerLevel level, EntityType<?> type) {
        return level.getEntities(type, Arulaaq::visiting).stream().filter(Mob.class::isInstance).map(Mob.class::cast).findFirst();
    }

    private static boolean visiting(Entity entity) {
        return entity.hasData(Things.VISIT);
    }

    public static void appear(ServerLevel level, EntityType<?> type, BlockPos ground, Visit visit) {
        if (abroad(level, type).isPresent() || !(type.create(level) instanceof Mob figure)) {
            return;
        }
        BlockPos at = Snow.surface(level, ground);
        figure.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        figure.setData(Things.VISIT, visit);
        level.addFreshEntity(figure);
    }

    private static void lure(ServerLevel level, EntityType<?> type, double chance) {
        if (abroad(level, type).isPresent()) {
            return;
        }
        Balance.Arulaaq rules = Balance.get().arulaaq();
        boolean answered = answer.filter(heard -> level.getGameTime() - heard.at() <= nightTicks(rules)).isPresent();
        for (ItemEntity bait : level.getEntities(EntityType.ITEM, item -> item.hasData(Things.BAIT) && !item.isInWater())) {
            boolean watchedClose = level.players().stream().anyMatch(player -> Metabolism.lives(player) && player.distanceTo(bait) < rules.vanishBlocks());
            if (!watchedClose && level.random.nextDouble() < chance * (answered ? 2 : 1)) {
                appear(level, type, bait.blockPosition(), new Visit(Reason.BAIT, firstLight(level)));
                return;
            }
        }
        answer.filter(heard -> level.getGameTime() - heard.at() <= nightTicks(rules)).ifPresent(heard -> {
            if (!(level.getPlayerByUUID(heard.by()) instanceof ServerPlayer player) || !Metabolism.lives(player) || level.random.nextDouble() >= chance) {
                return;
            }
            double toward = Math.atan2(heard.from().getZ() - player.getZ(), heard.from().getX() - player.getX());
            firmGround(level, player.position(), () -> toward).ifPresent(spot -> {
                appear(level, type, spot.ground(), new Visit(Reason.ANSWER, firstLight(level)));
                answer = Optional.empty();
            });
        });
    }

    private static long nightTicks(Balance.Arulaaq rules) {
        return (long) ((HOURS_A_DAY - rules.duskHour() + rules.firstLightHour()) * TICKS_AN_HOUR);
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
        Visit visit = figure.getData(Things.VISIT);
        long now = level.getGameTime();
        Optional<ServerPlayer> nearest = level.players().stream().filter(Metabolism::lives).min(Comparator.comparingDouble(player -> player.distanceToSqr(figure)));
        double distance = nearest.map(player -> player.distanceTo(figure)).orElse(Float.MAX_VALUE);
        if (distance < rules.vanishBlocks() || distance > rules.goneBlocks()) {
            figure.discard();
            return;
        }
        if (!visit.leaving(now)) {
            return;
        }
        if (visit.reason() == Reason.BAIT && now < visit.leaveAt() + TICKS_A_SECOND) {
            level.getEntities(EntityType.ITEM, item -> item.hasData(Things.BAIT) && item.distanceTo(figure) <= REACH_BLOCKS).forEach(Entity::discard);
        }
        if (now >= visit.leaveAt() + WALK_OFF_TICKS) {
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
        player.displayClientMessage(Component.translatable("message.backcountry.arulaaq.baited", (int) Balance.get().arulaaq().vanishBlocks()), true);
    }

    @SubscribeEvent
    static void answered(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START || !knows(player)
                || !player.getMainHandItem().is(ItemTags.AXES) || !player.level().getBlockState(event.getPos()).is(BlockTags.LOGS)) {
            return;
        }
        Balance.Arulaaq rules = Balance.get().arulaaq();
        long now = player.level().getGameTime();
        knock.filter(heard -> now - heard.at() <= (long) rules.answerSeconds() * TICKS_A_SECOND
                && heard.from().distSqr(player.blockPosition()) <= 4 * rules.knockBlocks() * rules.knockBlocks()).ifPresent(heard -> {
                    answer = Optional.of(new Answer(now, player.getUUID(), heard.from()));
                    knock = Optional.empty();
                    Guide.did(player, Deed.ANSWERED_KNOCK);
                    player.displayClientMessage(Component.translatable("message.backcountry.arulaaq.answered"), true);
                });
    }

    @SubscribeEvent
    static void stopped(ServerStoppedEvent event) {
        knock = Optional.empty();
        answer = Optional.empty();
    }

    public static void sighted(ServerPlayer player, Entity seen) {
        Visit visit = seen.getData(Things.VISIT);
        boolean known = knows(player);
        FieldNotes.note(player, NOTE);
        if (known && visit.watchers().add(player.getUUID())) {
            Guide.did(player, Deed.SAW_ARULAAQ_AGAIN);
        }
        visit.watchers().add(player.getUUID());
        if (visit.reason() != Reason.SIGN && player.distanceTo(seen) > Balance.get().arulaaq().vanishBlocks()) {
            Guide.did(player, Deed.SAW_ARULAAQ_LURED);
            Guide.did(player, visit.reason() == Reason.BAIT ? Deed.SAW_ARULAAQ_AT_BAIT : Deed.SAW_ARULAAQ_ANSWER);
            if (visit.leaving(player.level().getGameTime())) {
                Guide.did(player, Deed.SAW_ARULAAQ_LEAVE);
            }
        }
    }
}
