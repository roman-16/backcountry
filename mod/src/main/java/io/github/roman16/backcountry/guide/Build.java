package io.github.roman16.backcountry.guide;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public record Build(String name, List<Step> steps, BlockPos size, Optional<BoundingBox> inside, float yaw) {
    public static final int MOST_BLOCKS = 16;
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<String, Optional<Build>> LOADED = new HashMap<>();
    private static final float YAW = 225;
    private static final int SURVIVOR_HEIGHT = 2;

    public record Step(Map<BlockPos, BlockState> blocks, Set<BlockPos> added, List<Need> needs, Optional<Survivor> survivor, boolean inside) {}

    public record Survivor(Vec3 at, float facing) {}

    public Component title() {
        return Component.translatable(key(name));
    }

    public Component step(int index) {
        return Component.translatable(key(name) + "." + (index + 1));
    }

    public Optional<Component> how(int index) {
        String key = key(name) + "." + (index + 1) + ".how";
        return Language.getInstance().has(key) ? Optional.of(Component.translatable(key)) : Optional.empty();
    }

    public static String key(String name) {
        return "build.backcountry." + name;
    }

    public static Optional<Build> named(String name) {
        return LOADED.computeIfAbsent(name, Build::load);
    }

    private static Optional<Build> load(String name) {
        try {
            return Optional.of(read(name));
        } catch (IOException | CommandSyntaxException | RuntimeException failed) {
            LOGGER.error("Build {} failed: {}", name, failed.getMessage());
            return Optional.empty();
        }
    }

    public static Build read(String name) throws IOException, CommandSyntaxException {
        String path = "/assets/backcountry/builds/" + name + ".json";
        try (InputStream stream = Build.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IOException(path + " is missing");
            }
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return parse(name, JsonParser.parseReader(reader).getAsJsonObject());
            }
        }
    }

    private static Build parse(String name, JsonObject json) throws CommandSyntaxException {
        Map<BlockPos, BlockState> built = new LinkedHashMap<>();
        List<Step> steps = new ArrayList<>();
        Optional<Survivor> survivor = Optional.empty();
        BlockPos.MutableBlockPos size = new BlockPos.MutableBlockPos();
        for (JsonElement element : json.getAsJsonArray("steps")) {
            JsonObject step = element.getAsJsonObject();
            Set<BlockPos> added = new HashSet<>();
            for (JsonElement placed : step.getAsJsonArray("place")) {
                JsonObject box = placed.getAsJsonObject();
                BlockPos from = pos(box.getAsJsonArray("from"));
                BlockPos to = box.has("to") ? pos(box.getAsJsonArray("to")) : from;
                BlockState state = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), box.get("block").getAsString(), false).blockState();
                boolean terrain = box.has("ground") && box.get("ground").getAsBoolean();
                for (BlockPos cell : BlockPos.betweenClosed(from, to)) {
                    BlockPos at = cell.immutable();
                    if (state.isAir()) {
                        built.remove(at);
                        added.remove(at);
                        continue;
                    }
                    built.put(at, state);
                    if (terrain) {
                        added.remove(at);
                    } else {
                        added.add(at);
                    }
                    size.set(Math.max(size.getX(), at.getX() + 1), Math.max(size.getY(), at.getY() + 1), Math.max(size.getZ(), at.getZ() + 1));
                }
            }
            if (step.has("survivor")) {
                JsonObject standing = step.getAsJsonObject("survivor");
                BlockPos cell = pos(standing.getAsJsonArray("at"));
                survivor = Optional.of(new Survivor(Vec3.atBottomCenterOf(cell), standing.get("facing").getAsFloat()));
                size.set(size.getX(), Math.max(size.getY(), cell.getY() + SURVIVOR_HEIGHT), size.getZ());
            }
            List<Need> needs = step.has("needs") ? needs(step.getAsJsonArray("needs")) : needs(added, built);
            boolean inside = step.has("inside") && step.get("inside").getAsBoolean();
            steps.add(new Step(Map.copyOf(built), Set.copyOf(added), needs, survivor, inside));
        }
        if (steps.isEmpty()) {
            throw new IllegalArgumentException("it has no steps");
        }
        Optional<BoundingBox> inside = Optional.empty();
        if (json.has("inside")) {
            JsonObject box = json.getAsJsonObject("inside");
            inside = Optional.of(BoundingBox.fromCorners(pos(box.getAsJsonArray("from")), pos(box.getAsJsonArray("to"))));
        }
        float yaw = json.has("yaw") ? json.get("yaw").getAsFloat() : YAW;
        return new Build(name, List.copyOf(steps), size.immutable(), inside, yaw);
    }

    private static List<Need> needs(JsonArray listed) {
        List<Need> needs = new ArrayList<>();
        for (JsonElement element : listed) {
            JsonObject need = element.getAsJsonObject();
            JsonElement items = need.get("item");
            List<Thing> things = new ArrayList<>();
            for (JsonElement id : items.isJsonArray() ? items.getAsJsonArray() : List.of(items)) {
                things.add(thing(id.getAsString()));
            }
            int count = need.has("count") ? need.get("count").getAsInt() : 1;
            needs.add(new Need(things.size() == 1 ? things.getFirst() : Thing.any(things.toArray(Thing[]::new)), count));
        }
        return List.copyOf(needs);
    }

    private static Thing thing(String id) {
        if (id.startsWith("#")) {
            return Thing.of(TagKey.create(Registries.ITEM, ResourceLocation.parse(id.substring(1))));
        }
        if (!BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(id))) {
            throw new IllegalArgumentException("no item " + id);
        }
        return Thing.of(id);
    }

    private static List<Need> needs(Set<BlockPos> added, Map<BlockPos, BlockState> built) {
        Map<Item, Integer> counts = new LinkedHashMap<>();
        added.stream().sorted().map(built::get).forEach(state -> {
            Item item = state.getBlock().asItem();
            boolean upper = state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER;
            if (item != Items.AIR && !upper) {
                counts.merge(item, 1, Integer::sum);
            }
        });
        List<Need> needs = new ArrayList<>();
        counts.forEach((item, count) -> needs.add(new Need(Thing.of(() -> item), count)));
        return List.copyOf(needs);
    }

    private static BlockPos pos(JsonArray xyz) {
        BlockPos pos = new BlockPos(xyz.get(0).getAsInt(), xyz.get(1).getAsInt(), xyz.get(2).getAsInt());
        if (Math.min(pos.getX(), Math.min(pos.getY(), pos.getZ())) < 0 || Math.max(pos.getX(), Math.max(pos.getY(), pos.getZ())) >= MOST_BLOCKS) {
            throw new IllegalArgumentException(pos.toShortString() + " lies outside 0 to " + (MOST_BLOCKS - 1));
        }
        return pos;
    }
}
