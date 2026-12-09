package io.github.roman16.backcountry.weather;

import io.github.roman16.backcountry.Backcountry;
import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.body.Calendar;
import io.github.roman16.backcountry.body.Climate;
import io.github.roman16.backcountry.hunt.TrackBlock;
import it.unimi.dsi.fastutil.bytes.ByteArrayList;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.IntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

@EventBusSubscriber(modid = Backcountry.MODID)
public final class Snow {
    public static final int LAYERS_A_BLOCK = SnowLayerBlock.MAX_HEIGHT;
    private static final int HOURS = Weather.HOURS;
    private static final double MID_HOUR = 0.5;
    private static final int CHUNK_BLOCKS = 16;
    private static final int LIGHT_THAT_KEEPS_SNOW_OFF = 10;
    private static final double PIXELS_A_LAYER = 16.0 / LAYERS_A_BLOCK;
    private static final VoxelShape[] SHAPES = new VoxelShape[LAYERS_A_BLOCK + 1];
    private static final Map<Long, Model> MODELS = new HashMap<>();
    private static final Map<ServerLevel, Set<BlockPos>> CLEARED = new HashMap<>();
    private static final Map<ServerLevel, Queue<ChunkPos>> LOADED = new ConcurrentHashMap<>();
    private static long budgetTick = Long.MIN_VALUE;
    private static int sweptThisTick;

    static {
        for (int layers = 0; layers <= LAYERS_A_BLOCK; layers++) {
            SHAPES[layers] = Block.box(0, 0, 0, 16, layers * PIXELS_A_LAYER, 16);
        }
    }

    private Snow() {}

    public static synchronized void forget() {
        MODELS.clear();
        CLEARED.clear();
    }

    public static long hour(Level level) {
        return (long) Calendar.day(level) * HOURS + (long) Climate.hour(level);
    }

    public static synchronized double depth(long seed, double heightC, long hour) {
        return MODELS.computeIfAbsent(seed, Model::new).depth(heightC, hour);
    }

    public static synchronized double frostDays(long seed, double heightC, long hour) {
        return MODELS.computeIfAbsent(seed, Model::new).frost(heightC, hour);
    }

    public static int open(double depth) {
        return layers(depth);
    }

    public static int underTrees(double depth) {
        return layers(depth * Balance.get().snow().treeShare());
    }

    public static int onLeaves(double depth) {
        return Math.min(Balance.get().snow().leafLayers(), layers(depth));
    }

    private static int layers(double depth) {
        return (int) Math.max(0, Math.min(Balance.get().snow().deepestLayers(), Math.round(depth)));
    }

    public static int layers(BlockState state) {
        if (state.is(Blocks.SNOW)) {
            return state.getValue(SnowLayerBlock.LAYERS);
        }
        return state.getBlock() instanceof TrackBlock ? state.getValue(TrackBlock.SNOW) : 0;
    }

    public static int column(BlockGetter level, BlockPos pos) {
        if (layers(level.getBlockState(pos)) == 0) {
            return 0;
        }
        return beneath(level, pos) + upward(level, pos);
    }

    public static BlockPos top(BlockGetter level, BlockPos pos) {
        BlockPos at = pos;
        while (layers(level.getBlockState(at)) == LAYERS_A_BLOCK && layers(level.getBlockState(at.above())) > 0) {
            at = at.above();
        }
        return at;
    }

    public static BlockPos surface(BlockGetter level, BlockPos ground) {
        BlockPos top = top(level, ground);
        return layers(level.getBlockState(top)) > 0 ? top.above() : ground;
    }

    public static int depthAt(BlockGetter level, BlockPos feet) {
        int here = column(level, feet);
        return here > 0 ? here : column(level, feet.below());
    }

    private static int beneath(BlockGetter level, BlockPos pos) {
        int layers = 0;
        BlockPos below = pos.below();
        for (int each = layers(level.getBlockState(below)); each == LAYERS_A_BLOCK; each = layers(level.getBlockState(below))) {
            layers += each;
            below = below.below();
        }
        return layers;
    }

    private static int upward(BlockGetter level, BlockPos pos) {
        int layers = 0;
        BlockPos at = pos;
        for (int each = layers(level.getBlockState(at)); each > 0; each = layers(level.getBlockState(at))) {
            layers += each;
            if (each < LAYERS_A_BLOCK) {
                break;
            }
            at = at.above();
        }
        return layers;
    }

    public static boolean floats(LivingEntity living) {
        return living.getItemBySlot(EquipmentSlot.FEET).is(Things.SNOWSHOES.get()) || living.getType().is(Things.LIGHT_ON_SNOW);
    }

    public static VoxelShape collision(BlockGetter level, BlockPos pos, int layers, CollisionContext context) {
        if (!(context instanceof EntityCollisionContext walker) || !(walker.getEntity() instanceof LivingEntity living) || floats(living)) {
            return SHAPES[Math.max(0, layers - 1)];
        }
        Balance.Snow rules = Balance.get().snow();
        int beneath = beneath(level, pos);
        int total = beneath + upward(level, pos);
        int deepest = (int) Math.floor(living.getType().getDimensions().height() * rules.bodySinkShare() * LAYERS_A_BLOCK);
        int stand = Math.max((int) Math.floor(total * (1 - rules.sinkShare())), total - deepest);
        return SHAPES[Math.max(0, Math.min(layers, stand - beneath))];
    }

    public static void tick(ServerLevel level, LevelChunk chunk) {
        if (stale(level, chunk) && spend(level)) {
            sweep(level, chunk, hour(level));
        }
    }

    private static boolean stale(ServerLevel level, LevelChunk chunk) {
        return level.dimension() == Level.OVERWORLD && level.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE)
                && chunk.getData(Things.SNOW_COVER).hour != hour(level);
    }

    private static boolean spend(ServerLevel level) {
        long now = level.getGameTime();
        if (now != budgetTick) {
            budgetTick = now;
            sweptThisTick = 0;
        }
        if (sweptThisTick >= Balance.get().snow().chunksATick()) {
            return false;
        }
        sweptThisTick++;
        return true;
    }

    @SubscribeEvent
    static void loaded(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk) {
            LOADED.computeIfAbsent(level, key -> new ConcurrentLinkedQueue<>()).add(chunk.getPos());
        }
    }

    @SubscribeEvent
    static void catchUp(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Queue<ChunkPos> loaded = LOADED.get(level);
        while (loaded != null && !loaded.isEmpty()) {
            ChunkPos at = loaded.peek();
            LevelChunk chunk = level.getChunkSource().getChunkNow(at.x, at.z);
            if (chunk != null && stale(level, chunk)) {
                if (!spend(level)) {
                    return;
                }
                sweep(level, chunk, hour(level));
            }
            loaded.poll();
        }
    }

    public static void sweep(ServerLevel level, LevelChunk chunk, long hour) {
        SnowCover cover = chunk.getData(Things.SNOW_COVER);
        ChunkPos at = chunk.getPos();
        for (int x = 0; x < CHUNK_BLOCKS; x++) {
            for (int z = 0; z < CHUNK_BLOCKS; z++) {
                sweepColumn(level, chunk, cover, hour, x, z, at.getMinBlockX() + x, at.getMinBlockZ() + z);
            }
        }
        cover.hour = hour;
        chunk.setUnsaved(true);
    }

    private static void sweepColumn(ServerLevel level, LevelChunk chunk, SnowCover cover, long hour, int localX, int localZ, int x, int z) {
        int groundY = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, localX, localZ) + 1;
        int topY = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, localX, localZ) + 1;
        BlockPos heightmapped = new BlockPos(x, groundY, z);
        BlockPos ground = buries(level.getBlockState(heightmapped.below())) ? heightmapped.below() : heightmapped;
        double heightC = Climate.heightC(ground);
        boolean seen = cover.hour != SnowCover.UNSEEN;
        double now = depth(level.getSeed(), heightC, hour);
        double then = seen ? depth(level.getSeed(), heightC, cover.hour) : 0;
        int column = key(localX, localZ);
        BlockPos surface = heightmapped.below();
        Ice.settle(level, cover, column, buries(level.getBlockState(surface)) ? surface.below() : surface, hour, seen ? cover.hour : SnowCover.UNSEEN);
        if (topY > groundY) {
            settle(level, cover, column, new BlockPos(x, topY, z), onLeaves(now), seen ? onLeaves(then) : -1);
            settle(level, cover, column, ground, underTrees(now), seen ? underTrees(then) : -1);
        } else {
            settle(level, cover, column, ground, open(now), seen ? open(then) : -1);
        }
        SnowCover.Buried buried = cover.buried.get(column);
        if (buried != null) {
            uncover(level, cover, column, new BlockPos(x, buried.y(), z));
        }
    }

    private static int key(int localX, int localZ) {
        return localX * CHUNK_BLOCKS + localZ;
    }

    public static boolean holds(LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        if (below.is(Things.STAYS_BARE)) {
            return false;
        }
        int layers = layers(below);
        return layers == LAYERS_A_BLOCK || layers == 0 && !below.getCollisionShape(level, pos.below()).isEmpty();
    }

    private static int reach(ServerLevel level, BlockPos pos, int target) {
        BlockState below = level.getBlockState(pos.below());
        if (below.is(Things.STAYS_BARE)) {
            return 0;
        }
        if (below.is(Things.SNOW_FILLED.get())) {
            return Math.max(0, target - LAYERS_A_BLOCK);
        }
        if (Block.isFaceFull(below.getCollisionShape(level, pos.below()), Direction.UP) || layers(below) == LAYERS_A_BLOCK) {
            return target;
        }
        return holds(level, pos) ? Math.max(0, target - LAYERS_A_BLOCK) : 0;
    }

    public static void settle(ServerLevel level, SnowCover cover, int column, BlockPos pos, int target, int before) {
        BlockPos under = pos.below();
        BlockState beneath = level.getBlockState(under);
        if (target >= LAYERS_A_BLOCK && (before < LAYERS_A_BLOCK || layers(level.getBlockState(pos)) > 0) && SnowFilledBlock.fills(level, under, beneath)
                && level.getBrightness(LightLayer.BLOCK, pos) < LIGHT_THAT_KEEPS_SNOW_OFF && level.getEntities((Entity) null, new AABB(under)).isEmpty()) {
            SnowFilledBlock.fill(level, under, beneath);
        }
        lie(level, cover, column, pos, target, before);
        if (target < LAYERS_A_BLOCK && level.getBlockState(under).is(Things.SNOW_FILLED.get()) && layers(level.getBlockState(pos)) == 0) {
            SnowFilledBlock.thaw(level, under);
        }
    }

    private static void lie(ServerLevel level, SnowCover cover, int column, BlockPos pos, int target, int before) {
        int reachNow = reach(level, pos, target);
        BlockState state = level.getBlockState(pos);
        int current = layers(state) > 0 ? upward(level, pos) : 0;
        int next;
        if (reachNow == 0) {
            next = 0;
        } else if (before < 0) {
            next = reachNow;
        } else {
            int change = reachNow - reach(level, pos, before);
            next = change >= 0 ? Math.min(current + change, Math.max(current, reachNow)) : Math.max(0, current + change);
        }
        if (next == current) {
            return;
        }
        if (next > current) {
            boolean covered = state.is(Things.BLOOD.get()) || state.getBlock() instanceof TrackBlock;
            boolean buried = current == 0 && !state.isAir() && !covered && buries(state);
            if (current == 0 && !state.isAir() && !buried && !covered
                    || level.getBrightness(LightLayer.BLOCK, pos.above(current / LAYERS_A_BLOCK)) >= LIGHT_THAT_KEEPS_SNOW_OFF) {
                return;
            }
            if (buried) {
                cover.buried.put(column, new SnowCover.Buried(pos.getY(), state));
                if (state.getBlock() instanceof DoublePlantBlock) {
                    level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
                }
            }
        }
        lay(level, pos, current, next);
    }

    public static boolean buries(BlockState state) {
        return loose(state) && state.getFluidState().isEmpty();
    }

    public static boolean loose(BlockState state) {
        VoxelShape body = state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        boolean flat = body.isEmpty() || body.max(Direction.Axis.Y) * LAYERS_A_BLOCK <= 1;
        return !state.isAir() && layers(state) == 0 && (flat || !Heightmap.Types.MOTION_BLOCKING.isOpaque().test(state)) && !state.hasBlockEntity()
                && !state.is(BlockTags.SNOW) && !state.is(Things.STAYS_BARE);
    }

    private static void lay(ServerLevel level, BlockPos pos, int current, int next) {
        int blocks = (Math.max(current, next) + LAYERS_A_BLOCK - 1) / LAYERS_A_BLOCK;
        boolean growing = next > current;
        for (int step = 0; step < blocks; step++) {
            int index = growing ? step : blocks - 1 - step;
            BlockPos cell = pos.above(index);
            int want = Math.max(0, Math.min(LAYERS_A_BLOCK, next - index * LAYERS_A_BLOCK));
            BlockState old = level.getBlockState(cell);
            if (layers(old) == want && (want > 0 || old.isAir())) {
                continue;
            }
            if (growing && index > 0 && layers(old) == 0 && !old.isAir()) {
                return;
            }
            BlockState placed;
            if (want == 0) {
                placed = Blocks.AIR.defaultBlockState();
            } else if (old.getBlock() instanceof TrackBlock) {
                placed = old.setValue(TrackBlock.SNOW, want);
            } else {
                placed = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, want);
            }
            level.setBlockAndUpdate(cell, placed);
            if (growing) {
                Block.pushEntitiesUp(old, placed, level, cell);
            }
        }
    }

    public static void uncovered(Level level, BlockPos pos) {
        if (level instanceof ServerLevel server) {
            CLEARED.computeIfAbsent(server, key -> new HashSet<>()).add(pos.immutable());
        }
    }

    @SubscribeEvent
    static void regrow(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Set<BlockPos> cleared = CLEARED.remove(level);
        if (cleared == null) {
            return;
        }
        for (BlockPos pos : cleared) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            SnowCover cover = level.getChunkAt(pos).getExistingDataOrNull(Things.SNOW_COVER);
            if (cover != null) {
                uncover(level, cover, key(pos.getX() & (CHUNK_BLOCKS - 1), pos.getZ() & (CHUNK_BLOCKS - 1)), pos);
            }
        }
    }

    private static void uncover(ServerLevel level, SnowCover cover, int column, BlockPos pos) {
        SnowCover.Buried buried = cover.buried.get(column);
        if (buried == null || buried.y() != pos.getY()) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (layers(state) > 0) {
            return;
        }
        BlockState block = buried.block();
        boolean tall = block.getBlock() instanceof DoublePlantBlock;
        if (state.isAir() && tall && layers(level.getBlockState(pos.above())) > 0) {
            return;
        }
        cover.buried.remove(column);
        if (!state.isAir() || !block.canSurvive(level, pos)) {
            return;
        }
        if (tall) {
            if (level.isEmptyBlock(pos.above())) {
                DoublePlantBlock.placeAt(level, block, pos, Block.UPDATE_ALL);
            }
        } else {
            level.setBlockAndUpdate(pos, block);
        }
    }

    @SubscribeEvent
    static void landed(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        int layers = depthAt(entity.level(), entity.blockPosition());
        if (layers > 0) {
            double softened = layers * Balance.get().snow().landingShare();
            event.setDamageMultiplier(event.getDamageMultiplier() * (float) Math.max(0, 1 - softened));
        }
    }

    private static final class Model {
        private final long seed;
        private final int firstDay = -Balance.get().year().days();
        private final DoubleArrayList air = new DoubleArrayList();
        private final ByteArrayList falling = new ByteArrayList();
        private final Int2ObjectMap<DoubleArrayList> depths = new Int2ObjectOpenHashMap<>();
        private final Int2ObjectMap<DoubleArrayList> frosts = new Int2ObjectOpenHashMap<>();

        private Model(long seed) {
            this.seed = seed;
        }

        private double depth(double heightC, long hour) {
            long index = hour - (long) firstDay * HOURS;
            if (index <= 0) {
                return 0;
            }
            Balance.Snow rules = Balance.get().snow();
            double snowBelowC = Balance.get().weather().snowBelowC();
            int bucket = (int) Math.round(heightC / rules.airStepC());
            double shift = bucket * rules.airStepC();
            DoubleArrayList layers = depths.computeIfAbsent(bucket, key -> DoubleArrayList.of(0));
            weather((int) index);
            while (layers.size() <= index) {
                int i = layers.size() - 1;
                double airC = air.getDouble(i) + shift;
                double depth = layers.getDouble(i) * (1 - rules.settleSharePerHour());
                int intensity = falling.getByte(i);
                if (airC <= snowBelowC) {
                    depth += rules.coldLayersPerHour() + (intensity == Day.DRY ? 0 : rules.fallLayersPerHour().get(intensity - Day.LIGHT));
                }
                if (airC > 0) {
                    depth -= rules.meltLayersPerCHour() * airC;
                }
                layers.add(Math.max(0, Math.min(rules.deepestLayers(), depth)));
            }
            return layers.getDouble((int) index);
        }

        private double frost(double heightC, long hour) {
            long index = hour - (long) firstDay * HOURS;
            if (index <= 0) {
                return 0;
            }
            Balance.Ice ice = Balance.get().ice();
            int bucket = (int) Math.round(heightC / Balance.get().snow().airStepC());
            double shift = bucket * Balance.get().snow().airStepC();
            DoubleArrayList days = frosts.computeIfAbsent(bucket, key -> DoubleArrayList.of(0));
            weather((int) index);
            while (days.size() <= index) {
                int i = days.size() - 1;
                double airC = air.getDouble(i) + shift;
                double frost = days.getDouble(i);
                if (airC <= ice.freezeAtC()) {
                    frost += 1.0 / HOURS;
                } else if (airC > ice.thawAboveC()) {
                    frost = 0;
                }
                days.add(frost);
            }
            return days.getDouble((int) index);
        }

        private void weather(int hours) {
            IntFunction<Day> days = each -> Weather.day(seed, each);
            while (air.size() < hours) {
                int i = air.size();
                int day = firstDay + i / HOURS;
                double hour = i % HOURS + MID_HOUR;
                Day today = days.apply(day);
                air.add(Climate.airC(day, hour, Weather.driftC(days, day, hour), Weather.cloud(days, day, hour), 0));
                falling.add((byte) (today.falling(hour) ? today.intensity() : Day.DRY));
            }
        }
    }
}
