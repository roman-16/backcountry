package io.github.roman16.backcountry.coast;

import io.github.roman16.backcountry.Backcountry;
import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.IslandShape;
import io.github.roman16.backcountry.net.Messages;
import io.netty.buffer.ByteBuf;
import java.util.BitSet;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = Backcountry.MODID)
public final class Sea {
    public static final Sea NONE = new Sea(1, 0, new BitSet(), new BitSet());
    public static final StreamCodec<ByteBuf, Sea> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Sea::step, ByteBufCodecs.VAR_INT, Sea::reach,
            ByteBufCodecs.BYTE_ARRAY.map(BitSet::valueOf, BitSet::toByteArray), sea -> sea.open, (step, reach, open) -> new Sea(step, reach, new BitSet(), open));
    private static final Map<Long, Sea> WORLDS = new ConcurrentHashMap<>();
    private static volatile Sea shown = NONE;
    private final int step;
    private final int reach;
    private final int size;
    private final BitSet water;
    private final BitSet open;

    private Sea(int step, int reach, BitSet water, BitSet open) {
        this.step = step;
        this.reach = reach;
        this.size = 2 * reach + 1;
        this.water = water;
        this.open = open;
    }

    public static Sea of(RandomState state) {
        int step = Balance.get().world().seaStepBlocks();
        int reach = Balance.get().world().edgeBlocks() / step;
        int size = 2 * reach + 1;
        BitSet water = new BitSet(size * size);
        DensityFunction continents = state.router().continents();
        for (int i = -reach; i <= reach; i++) {
            for (int j = -reach; j <= reach; j++) {
                if (i * i + j * j > reach * reach || continents.compute(new DensityFunction.SinglePointContext(i * step, 0, j * step)) <= IslandShape.LAND) {
                    water.set((i + reach) * size + j + reach);
                }
            }
        }
        Sea sea = new Sea(step, reach, water, new BitSet(size * size));
        sea.flood(sea.index(-reach, -reach), sea.open, true);
        return sea;
    }

    public static Sea of(Level level) {
        if (level.isClientSide) {
            return shown;
        }
        if (level instanceof ServerLevel server && server.dimension() == Level.OVERWORLD && server.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator) {
            return WORLDS.computeIfAbsent(server.getSeed(), seed -> of(server.getChunkSource().randomState()));
        }
        return NONE;
    }

    @SubscribeEvent
    static void joined(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Messages.shore(player, of(player.level()));
        }
    }

    public static void show(Sea sea) {
        shown = sea;
    }

    public static boolean salt(Level level, BlockPos pos) {
        return of(level).open(pos.getX(), pos.getZ());
    }

    public boolean open(int x, int z) {
        if (reach == 0) {
            return false;
        }
        int i = Math.floorDiv(x, step);
        int j = Math.floorDiv(z, step);
        for (int di = 0; di <= 1; di++) {
            for (int dj = 0; dj <= 1; dj++) {
                if (!inside(i + di, j + dj) || open.get(index(i + di, j + dj))) {
                    return true;
                }
            }
        }
        return false;
    }

    public int step() {
        return step;
    }

    public int reach() {
        return reach;
    }

    public boolean water(int i, int j) {
        return water.get(index(i, j));
    }

    public boolean openCell(int i, int j) {
        return open.get(index(i, j));
    }

    public boolean inside(int i, int j) {
        return Math.abs(i) <= reach && Math.abs(j) <= reach;
    }

    public int index(int i, int j) {
        return (i + reach) * size + j + reach;
    }

    public BitSet flood(int start, boolean wanted) {
        BitSet reached = new BitSet(size * size);
        flood(start, reached, wanted);
        return reached;
    }

    private void flood(int start, BitSet reached, boolean wanted) {
        int[] queue = new int[size * size];
        int head = 0;
        int tail = 0;
        reached.set(start);
        queue[tail++] = start;
        while (head < tail) {
            int cell = queue[head++];
            int i = cell / size - reach;
            int j = cell % size - reach;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                int ni = i + side.getStepX();
                int nj = j + side.getStepZ();
                if (inside(ni, nj) && !reached.get(index(ni, nj)) && water(ni, nj) == wanted) {
                    reached.set(index(ni, nj));
                    queue[tail++] = index(ni, nj);
                }
            }
        }
    }
}
