package io.github.roman16.backcountry.body;

import io.github.roman16.backcountry.Backcountry;
import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.fire.ChimneyBlock;
import io.github.roman16.backcountry.fire.Fire;
import io.github.roman16.backcountry.fire.FireBlock;
import io.github.roman16.backcountry.gear.TarpBlock;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

@EventBusSubscriber(modid = Backcountry.MODID)
public final class Rooms {
    private static final int SMOKE_REACH = 8;
    private static final double TICKS_AN_HOUR = 1000;
    private static final double WATTS_A_KW = 1000;
    private static final String EARTH = "earth";
    private static final String OTHER = "other";
    private static final String SNOW = "snow";
    private static final Map<Level, Map<BlockPos, Seen>> SEEN = new WeakHashMap<>();
    private static final Map<Level, Map<BlockPos, Held>> HELD = new WeakHashMap<>();
    private static final Room OPEN = new Room(BlockPos.ZERO, Map.of(), Set.of(), 0, List.of(), Kind.OPEN, List.of(), false, 0, false);

    private Rooms() {}

    public enum Kind {
        OPEN,
        CABIN,
        SNOW_SHELTER,
        CELLAR;

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public record Room(BlockPos anchor, Map<BlockPos, Double> beyond, Set<BlockPos> cells, double groundWPerC, List<BlockPos> heaters, Kind kind, List<Link> links, boolean open,
            double outsideWPerC, boolean smoky) {
        public boolean sealed() {
            return kind != Kind.OPEN && !open;
        }

        Room opened() {
            return new Room(anchor, beyond, cells, groundWPerC, heaters, kind, links, true, outsideWPerC, false);
        }

        double beyondWPerC() {
            return beyond.values().stream().mapToDouble(Double::doubleValue).sum();
        }
    }

    public record Link(Room room, double wPerC) {}

    private record Space(Room room, Set<BlockPos> visited) {}

    private enum Side {
        BEYOND,
        GROUND,
        OUTSIDE,
        SAME_ROOM
    }

    private record Through(Side side, double wPerC, BlockPos beyond, String face) {}

    private record Seen(Room room, long tick) {}

    private record Held(Room room, double airC, long tick, boolean open) {}

    public static Room at(Level level, BlockPos pos) {
        long now = level.getGameTime();
        Map<BlockPos, Seen> seen = SEEN.computeIfAbsent(level, key -> new HashMap<>());
        Seen known = seen.get(pos);
        if (known != null && now - known.tick() < Balance.get().rooms().recheckTicks()) {
            return known.room();
        }
        Room room = measure(level, pos);
        if (seen.size() + room.cells().size() > Balance.get().rooms().remembered()) {
            seen.clear();
        }
        Seen fresh = new Seen(room, now);
        seen.put(pos.immutable(), fresh);
        if (room.sealed()) {
            room.cells().forEach(cell -> seen.put(cell, fresh));
        }
        return room;
    }

    private static Room fresh(Level level, BlockPos pos) {
        Map<BlockPos, Seen> seen = SEEN.get(level);
        Seen known = seen == null ? null : seen.get(pos);
        return known != null && level.getGameTime() - known.tick() < Balance.get().rooms().recheckTicks() ? known.room() : null;
    }

    public static Room around(Level level, BlockPos pos) {
        Room inside = OPEN;
        for (Direction direction : Direction.values()) {
            BlockPos next = pos.relative(direction);
            if (wall(level, next, level.getBlockState(next)) || inside.cells().contains(next)) {
                continue;
            }
            Room room = at(level, next);
            if (!room.sealed()) {
                return OPEN;
            }
            inside = room;
        }
        return inside;
    }

    public static boolean ground(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(Blocks.GRAVEL) || state.is(Blocks.CLAY) || state.is(Things.SOLID_ROCK);
    }

    private static BlockPos start(Level level, BlockPos pos) {
        if (!wall(level, pos, level.getBlockState(pos))) {
            return pos;
        }
        BlockPos head = pos.above();
        return wall(level, head, level.getBlockState(head)) ? null : head;
    }

    public static void forget(Level level, BlockPos changed) {
        Balance.Rooms rules = Balance.get().rooms();
        Map<BlockPos, Seen> seen = SEEN.get(level);
        if (seen != null) {
            seen.keySet().removeIf(pos -> Math.abs(pos.getX() - changed.getX()) <= rules.acrossBlocks() && Math.abs(pos.getY() - changed.getY()) <= rules.highBlocks()
                    && Math.abs(pos.getZ() - changed.getZ()) <= rules.acrossBlocks());
        }
    }

    @SubscribeEvent
    static void swung(VanillaGameEvent event) {
        Level level = event.getLevel();
        if (level.isClientSide() || !event.getVanillaEvent().is(GameEvent.BLOCK_OPEN.key()) && !event.getVanillaEvent().is(GameEvent.BLOCK_CLOSE.key())) {
            return;
        }
        BlockPos pos = BlockPos.containing(event.getEventPosition());
        Block block = level.getBlockState(pos).getBlock();
        if (block instanceof DoorBlock || block instanceof TrapDoorBlock || block instanceof FenceGateBlock) {
            forget(level, pos);
        }
    }

    @SubscribeEvent
    static void broken(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof Level level && !level.isClientSide()) {
            forget(level, event.getPos());
        }
    }

    @SubscribeEvent
    static void placed(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel() instanceof Level level && !level.isClientSide()) {
            forget(level, event.getPos());
        }
    }

    private static Room measure(Level level, BlockPos pos) {
        BlockPos first = start(level, pos);
        if (first == null) {
            return OPEN;
        }
        Space space = fill(level, first);
        return space.room().kind() == Kind.OPEN ? remembered(level, first) : linked(level, space.room());
    }

    private static Room linked(Level level, Room room) {
        List<Space> found = new ArrayList<>();
        Map<Space, Double> through = new IdentityHashMap<>();
        for (Map.Entry<BlockPos, Double> face : room.beyond().entrySet()) {
            Space there = found.stream().filter(each -> each.visited().contains(face.getKey())).findFirst().orElseGet(() -> {
                Room known = fresh(level, face.getKey());
                Space each = known != null && known.kind() != Kind.OPEN ? new Space(known, known.cells()) : resolved(level, fill(level, face.getKey()), face.getKey());
                found.add(each);
                return each;
            });
            if (there.room().kind() != Kind.OPEN) {
                through.merge(there, face.getValue(), Double::sum);
            }
        }
        List<Link> links = through.entrySet().stream().map(each -> new Link(each.getKey().room(), each.getValue())).toList();
        return new Room(room.anchor(), room.beyond(), room.cells(), room.groundWPerC(), room.heaters(), room.kind(), links, false, room.outsideWPerC(), room.smoky());
    }

    private static Space resolved(Level level, Space space, BlockPos cell) {
        return space.room().kind() == Kind.OPEN ? new Space(remembered(level, cell), space.visited()) : space;
    }

    private static Room remembered(Level level, BlockPos cell) {
        Map<BlockPos, Held> held = HELD.get(level);
        if (held == null) {
            return OPEN;
        }
        return held.values().stream().filter(each -> each.room().cells().contains(cell) && stands(level, each.room())).findFirst().map(each -> each.room().opened())
                .orElse(OPEN);
    }

    private static boolean stands(Level level, Room room) {
        int gaps = 0;
        for (BlockPos cell : room.cells()) {
            for (Direction direction : Direction.values()) {
                BlockPos next = cell.relative(direction);
                if (!room.cells().contains(next) && !wall(level, next, level.getBlockState(next)) && !smokeColumn(level, next) && ++gaps > Balance.get().rooms().gapBlocks()) {
                    return false;
                }
            }
        }
        return true;
    }

    private static Space fill(Level level, BlockPos first) {
        Balance.Rooms rules = Balance.get().rooms();
        Set<BlockPos> cells = new HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        open.add(first.immutable());
        cells.add(first.immutable());
        int minX = first.getX();
        int maxX = minX;
        int minY = first.getY();
        int maxY = minY;
        int minZ = first.getZ();
        int maxZ = minZ;
        List<BlockPos> fires = new ArrayList<>();
        Set<BlockPos> heaters = new LinkedHashSet<>();
        List<BlockPos> faceCells = new ArrayList<>();
        List<Direction> faceSides = new ArrayList<>();
        BlockPos anchor = first.immutable();
        while (!open.isEmpty()) {
            BlockPos cell = open.poll();
            BlockState here = level.getBlockState(cell);
            boolean fire = here.getBlock() instanceof FireBlock;
            if (level.canSeeSky(cell) && !smokeColumn(level, cell) && !(fire && vented(level, cell))) {
                return new Space(OPEN, cells);
            }
            if (fire) {
                fires.add(cell);
            }
            if (heats(here)) {
                heaters.add(cell);
            }
            if (cell.getY() < anchor.getY() || cell.getY() == anchor.getY() && (cell.getX() < anchor.getX() || cell.getX() == anchor.getX() && cell.getZ() < anchor.getZ())) {
                anchor = cell;
            }
            for (Direction direction : Direction.values()) {
                BlockPos next = cell.relative(direction).immutable();
                if (cells.contains(next)) {
                    continue;
                }
                if (wall(level, next, level.getBlockState(next))) {
                    faceCells.add(cell);
                    faceSides.add(direction);
                    continue;
                }
                if (smokeColumn(level, next)) {
                    continue;
                }
                minX = Math.min(minX, next.getX());
                maxX = Math.max(maxX, next.getX());
                minY = Math.min(minY, next.getY());
                maxY = Math.max(maxY, next.getY());
                minZ = Math.min(minZ, next.getZ());
                maxZ = Math.max(maxZ, next.getZ());
                if (maxX - minX >= rules.acrossBlocks() || maxZ - minZ >= rules.acrossBlocks() || maxY - minY >= rules.highBlocks()) {
                    return new Space(OPEN, cells);
                }
                cells.add(next);
                open.add(next);
            }
        }
        double outside = 0;
        double ground = 0;
        int earthFaces = 0;
        int snowFaces = 0;
        Map<BlockPos, Double> beyond = new HashMap<>();
        for (int face = 0; face < faceCells.size(); face++) {
            Through through = through(level, faceCells.get(face), faceSides.get(face), cells, heaters);
            if (through.face().equals(SNOW)) {
                snowFaces++;
            }
            switch (through.side()) {
                case GROUND -> {
                    ground += through.wPerC();
                    earthFaces++;
                }
                case OUTSIDE -> outside += through.wPerC();
                case BEYOND -> beyond.merge(through.beyond(), through.wPerC(), Double::sum);
                case SAME_ROOM -> {}
            }
        }
        int faces = Math.max(1, faceCells.size());
        boolean smoky = fires.stream().anyMatch(fire -> lit(level, fire) && !vented(level, fire));
        Kind kind = earthFaces >= rules.cellarShare() * faces ? Kind.CELLAR : snowFaces >= rules.snowShare() * faces ? Kind.SNOW_SHELTER : Kind.CABIN;
        return new Space(new Room(anchor, Map.copyOf(beyond), Set.copyOf(cells), ground, List.copyOf(heaters), kind, List.of(), false, outside, smoky), cells);
    }

    private static Through through(Level level, BlockPos cell, Direction outward, Set<BlockPos> cells, Set<BlockPos> heaters) {
        Balance.Rooms rules = Balance.get().rooms();
        Map<String, Double> walls = rules.wallWPerC();
        double resistance = 0;
        double toEarth = -1;
        String face = null;
        BlockPos at = cell.relative(outward);
        for (int layer = 0; layer < rules.wallBlocks(); layer++) {
            BlockState state = level.getBlockState(at);
            if (!wall(level, at, state)) {
                Side side = cells.contains(at) ? Side.SAME_ROOM : level.canSeeSky(at) ? Side.OUTSIDE : Side.BEYOND;
                return new Through(side, 1 / resistance, at.immutable(), face);
            }
            String material = material(state);
            if (face == null) {
                face = material;
                if (heats(state)) {
                    heaters.add(at.immutable());
                }
            }
            if (material.equals(EARTH) && toEarth < 0) {
                toEarth = resistance;
            }
            resistance += 1 / walls.getOrDefault(material, walls.get(OTHER));
            at = at.relative(outward);
        }
        return toEarth >= 0 ? new Through(Side.GROUND, 1 / (toEarth + 1 / walls.get(EARTH)), at.immutable(), face) : new Through(Side.OUTSIDE, 1 / resistance, at.immutable(), face);
    }

    private static boolean heats(BlockState state) {
        return state.getBlock() instanceof FireBlock || Balance.get().rooms().heatKw().containsKey(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
    }

    private static boolean wall(Level level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof FireBlock) {
            return false;
        }
        if (state.getBlock() instanceof DoorBlock || state.getBlock() instanceof TrapDoorBlock || state.getBlock() instanceof FenceGateBlock) {
            return !state.getValue(BlockStateProperties.OPEN);
        }
        return state.getBlock() instanceof SlabBlock || state.getBlock() instanceof StairBlock || state.getBlock() instanceof IronBarsBlock
                || state.getBlock() instanceof TarpBlock || state.getBlock() instanceof ChimneyBlock || state.is(Blocks.SNOW) && state.getValue(BlockStateProperties.LAYERS) >= 8
                || state.isCollisionShapeFullBlock(level, pos);
    }

    private static String material(BlockState state) {
        if (state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.SNOW) || state.is(Blocks.POWDER_SNOW) || state.is(Things.SNOW_FILLED.get())) {
            return SNOW;
        }
        if (state.is(BlockTags.ICE)) {
            return "ice";
        }
        if (state.is(BlockTags.LOGS)) {
            return "log";
        }
        if (state.getBlock() instanceof DoorBlock || state.getBlock() instanceof TrapDoorBlock || state.getBlock() instanceof FenceGateBlock) {
            return "door";
        }
        if (state.is(BlockTags.PLANKS) || state.is(BlockTags.WOODEN_SLABS) || state.is(BlockTags.WOODEN_STAIRS)) {
            return "planks";
        }
        if (ground(state)) {
            return EARTH;
        }
        if (state.is(Tags.Blocks.GLASS_BLOCKS) || state.is(Tags.Blocks.GLASS_PANES)) {
            return "glass";
        }
        if (state.is(Blocks.COBBLESTONE) || state.is(Blocks.MOSSY_COBBLESTONE) || state.is(Things.STONE_CHIMNEY.get()) || state.is(BlockTags.STONE_BRICKS)) {
            return "stone";
        }
        return state.getBlock() instanceof TarpBlock ? "cloth" : OTHER;
    }

    private static boolean smokeColumn(Level level, BlockPos cell) {
        BlockPos below = cell.below();
        for (int step = 0; step < SMOKE_REACH; step++) {
            BlockState state = level.getBlockState(below);
            if (state.getBlock() instanceof FireBlock) {
                return vented(level, below);
            }
            if (wall(level, below, state)) {
                return false;
            }
            below = below.below();
        }
        return false;
    }

    private static boolean vented(Level level, BlockPos fire) {
        return vent(level, fire).isPresent();
    }

    public static Optional<BlockPos> chimneyTop(Level level, BlockPos under) {
        return vent(level, under).filter(open -> level.getBlockState(open.below()).is(Things.STONE_CHIMNEY.get()));
    }

    public static Optional<BlockPos> vent(Level level, BlockPos fire) {
        BlockPos up = fire.above();
        for (int step = 0; step < Balance.get().rooms().chimneyBlocks(); step++) {
            BlockState state = level.getBlockState(up);
            if (state.is(Things.STONE_CHIMNEY.get())) {
                up = up.above();
                continue;
            }
            if (wall(level, up, state)) {
                return Optional.empty();
            }
            if (level.canSeeSky(up)) {
                return Optional.of(up);
            }
            up = up.above();
        }
        return Optional.empty();
    }

    private static boolean lit(Level level, BlockPos fire) {
        return level.getBlockState(fire).hasProperty(BlockStateProperties.LIT) && level.getBlockState(fire).getValue(BlockStateProperties.LIT);
    }

    private static double heatW(Level level, Room room) {
        double watts = 0;
        for (BlockPos at : room.heaters()) {
            BlockState state = level.getBlockState(at);
            if (state.getBlock() instanceof FireBlock) {
                if (level.getBlockEntity(at) instanceof CampfireBlockEntity campfire) {
                    watts += Fire.of(campfire).heatKw() * WATTS_A_KW;
                }
                continue;
            }
            Double kw = Balance.get().rooms().heatKw().get(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
            if (kw != null && (!state.hasProperty(BlockStateProperties.LIT) || state.getValue(BlockStateProperties.LIT))) {
                watts += kw * WATTS_A_KW;
            }
        }
        return watts;
    }

    private static int occupants(Level level, Room room) {
        int inside = 0;
        for (Player player : level.players()) {
            if (!player.isSpectator() && room.cells().contains(player.blockPosition())) {
                inside++;
            }
        }
        return inside;
    }

    public static double targetC(Level level, Room room, double outsideC) {
        return targetC(level, room, outsideC, level.getDayTime(), true);
    }

    private static double targetC(Level level, Room room, double outsideC, long now, boolean drifting) {
        return balanceC(level, room, outsideC, now, drifting, given(level, room));
    }

    private static double given(Level level, Room room) {
        return heatW(level, room) + occupants(level, room) * Balance.get().rooms().bodyW();
    }

    public static double balanceC(Level level, Room room, double outsideC, double watts) {
        return balanceC(level, room, outsideC, level.getDayTime(), true, watts);
    }

    private static double balanceC(Level level, Room room, double outsideC, long now, boolean drifting, double watts) {
        double groundC = Balance.get().rooms().groundC();
        double toOutside = room.outsideWPerC() + room.beyondWPerC() - room.links().stream().mapToDouble(Link::wPerC).sum();
        double conductance = toOutside + room.groundWPerC();
        double drawn = toOutside * outsideC + room.groundWPerC() * groundC + watts;
        for (Link link : room.links()) {
            Room next = link.room();
            Held known = held(level, next);
            if (known != null) {
                conductance += link.wPerC();
                drawn += link.wPerC() * (drifting ? drifted(level, known, outsideC, now) : known.airC());
                continue;
            }
            double elsewhere = next.beyond().entrySet().stream().filter(face -> !room.cells().contains(face.getKey())).mapToDouble(Map.Entry::getValue).sum();
            double away = next.outsideWPerC() + elsewhere;
            double through = away + next.groundWPerC() + link.wPerC();
            double share = link.wPerC() / through;
            conductance += link.wPerC() * (1 - share);
            drawn += link.wPerC() * (away * outsideC + next.groundWPerC() * groundC + given(level, next)) / through;
        }
        return conductance > 0 ? drawn / conductance : outsideC;
    }

    private static Held held(Level level, Room room) {
        Map<BlockPos, Held> held = HELD.get(level);
        return held == null ? null : held.get(room.anchor());
    }

    private static double drifted(Level level, Held known, double outsideC, long now) {
        Balance.Rooms rules = Balance.get().rooms();
        double hours = Math.max(0, now - known.tick()) / TICKS_AN_HOUR;
        double toward = known.open() ? outsideC : targetC(level, known.room(), outsideC, now, false);
        return known.airC() + (toward - known.airC()) * (1 - Math.exp(-hours / (known.open() ? rules.draughtHours() : rules.warmHours())));
    }

    public static double airC(Level level, BlockPos pos) {
        double outside = Climate.airC(level, pos, Calendar.day(level));
        Room room = at(level, pos);
        if (room.kind() == Kind.OPEN && wall(level, pos, level.getBlockState(pos))) {
            room = around(level, pos);
        }
        if (room.kind() == Kind.OPEN) {
            return outside;
        }
        return airC(level, room, outside);
    }

    public static double airC(Level level, Room room, double outsideC) {
        return airC(level, room, outsideC, level.getDayTime());
    }

    public static double airC(Level level, Room room, double outsideC, long now) {
        Balance.Rooms rules = Balance.get().rooms();
        Map<BlockPos, Held> held = HELD.computeIfAbsent(level, key -> new HashMap<>());
        Held known = held.get(room.anchor());
        Room walls = room.open() && known != null ? known.room() : room;
        double current = room.open() ? outsideC : targetC(level, walls, outsideC, now, true);
        if (known != null) {
            double hours = Math.max(0, now - known.tick()) / TICKS_AN_HOUR;
            double toward = known.open() ? outsideC : targetC(level, walls, outsideC, now, true);
            current = known.airC() + (toward - known.airC()) * (1 - Math.exp(-hours / (known.open() ? rules.draughtHours() : rules.warmHours())));
        }
        if (held.size() > rules.remembered()) {
            held.clear();
        }
        held.put(room.anchor(), new Held(walls, current, now, room.open()));
        return current;
    }
}
