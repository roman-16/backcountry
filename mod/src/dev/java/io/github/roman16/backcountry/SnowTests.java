package io.github.roman16.backcountry;

import com.teamtea.eclipticseasons.common.core.solar.SolarDataManager;
import io.github.roman16.backcountry.body.Calendar;
import io.github.roman16.backcountry.body.Climate;
import io.github.roman16.backcountry.food.SmokerBlock;
import io.github.roman16.backcountry.hunt.Arulaaq;
import io.github.roman16.backcountry.hunt.Moose;
import io.github.roman16.backcountry.hunt.Track;
import io.github.roman16.backcountry.hunt.TrackBlock;
import io.github.roman16.backcountry.hunt.Tracks;
import io.github.roman16.backcountry.weather.Ice;
import io.github.roman16.backcountry.weather.Snow;
import io.github.roman16.backcountry.weather.SnowCover;
import io.github.roman16.backcountry.weather.SnowFilledBlock;
import io.github.roman16.backcountry.weather.ThinIceBlock;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Backcountry.MODID)
@PrefixGameTestTemplate(false)
public final class SnowTests {
    private static final int SEEDS = 8;
    private static final int YEARS = 3;
    private static final int HOURS = 24;
    private static final int NOON = 6;
    private static final int BLOCK = SnowLayerBlock.MAX_HEIGHT;
    private static final double LAYER = 1.0 / BLOCK;
    private static final double CLOSE = 1e-6;
    private static final int LIT = 10;
    private static final int LIGHT_TICKS = 8;
    private static final long TICKS_A_DAY = 24000;
    private static final long TICKS_AN_HOUR = 1000;
    private static final double CLOCK_AT_TICK_ZERO = 6;

    private SnowTests() {}

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static int layers(ServerLevel level, BlockPos pos) {
        return Snow.layers(level.getBlockState(pos));
    }

    private static BlockPos ground(GameTestHelper helper, int x, int z) {
        BlockPos ground = helper.absolutePos(new BlockPos(x, 1, z));
        helper.getLevel().setBlockAndUpdate(ground, Blocks.GRASS_BLOCK.defaultBlockState());
        return ground.above();
    }

    private static int column(BlockPos pos) {
        return (pos.getX() & 15) * 16 + (pos.getZ() & 15);
    }

    private static double month(int month, double localC) {
        double sum = 0;
        int count = 0;
        for (long seed = 1; seed <= SEEDS; seed++) {
            for (int day = 0; day < YEARS * Balance.get().year().days(); day++) {
                if (Calendar.date(day).getMonthValue() == month) {
                    sum += Snow.depth(seed, localC, (long) day * HOURS + NOON);
                    count++;
                }
            }
        }
        return sum / count;
    }

    private static double standing(ServerLevel level, BlockPos pos, LivingEntity walker) {
        return level.getBlockState(pos).getCollisionShape(level, pos, CollisionContext.of(walker)).max(Direction.Axis.Y);
    }

    @GameTest(template = "empty", batch = "snow_model")
    public static void snowLiesOneAndAHalfBlocksDeepInMidwinter(GameTestHelper helper) {
        double july = month(7, 0);
        double november = month(11, 0);
        double january = month(1, 0);
        double march = month(3, 0);
        double april = month(4, 0);
        check(helper, july == 0, "snow lay " + july + " layers deep in July at sea level");
        check(helper, november >= 2 && november <= 6, "snow lay " + november + " layers deep in November at sea level, not about half a block");
        check(helper, january >= 10 && january <= 15, "snow lay " + january + " layers deep in January at sea level, not about 1.5 blocks");
        check(helper, march >= 11 && march <= 16, "snow lay " + march + " layers deep in March at sea level, not about 1.75 blocks");
        check(helper, april >= 5 && april <= 13, "snow lay " + april + " layers deep in April at sea level, not about a block");
        check(helper, month(3, -4) > march && month(3, 2) < march, "colder ground did not keep deeper snow");
        check(helper, month(3, -16) <= Balance.get().snow().deepestLayers(), "snow lay deeper than 3 blocks");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "snow")
    public static void deepSnowStacksMeltsAndKeepsWhatWasDug(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SnowCover cover = new SnowCover();
        BlockPos at = ground(helper, 1, 1);
        Snow.settle(level, cover, 0, at, 12, -1);
        check(helper, layers(level, at) == BLOCK && layers(level, at.above()) == 4, "12 layers lay as " + layers(level, at) + " and " + layers(level, at.above()));
        check(helper, Snow.column(level, at.above()) == 12 && Snow.depthAt(level, at.above()) == 12, "the column counted " + Snow.column(level, at.above()) + " layers");
        level.setBlockAndUpdate(at.above(), Blocks.AIR.defaultBlockState());
        Snow.settle(level, cover, 0, at, 13, 12);
        check(helper, layers(level, at.above()) == 1, "a dug-down column took " + layers(level, at.above()) + " layers from one layer of snowfall");
        Snow.settle(level, cover, 0, at, 5, 13);
        check(helper, layers(level, at) == 1 && level.getBlockState(at.above()).isAir(), "a thaw of 8 layers left " + layers(level, at) + " and " + level.getBlockState(at.above()));
        Snow.settle(level, cover, 0, at, 0, 5);
        check(helper, level.getBlockState(at).isAir(), "the end of the season's snow left " + level.getBlockState(at));
        check(helper, Snow.underTrees(12) == 6 && Snow.onLeaves(12) == 1 && Snow.open(40) == Balance.get().snow().deepestLayers(), "the trees and the leaves did not take their share");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "snow")
    public static void buriedPlantsAreBackWhenDugOut(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos bush = ground(helper, 1, 1);
        BlockState ripe = Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, SweetBerryBushBlock.MAX_AGE);
        level.setBlockAndUpdate(bush, ripe);
        Snow.settle(level, level.getChunkAt(bush).getData(Things.SNOW_COVER), column(bush), bush, 12, -1);
        check(helper, layers(level, bush) == BLOCK, "snow left the berry bush standing");
        level.destroyBlock(bush.above(), false);
        level.destroyBlock(bush, false);
        BlockPos grass = ground(helper, 3, 1);
        DoublePlantBlock.placeAt(level, Blocks.TALL_GRASS.defaultBlockState(), grass, 3);
        SnowCover cover = level.getChunkAt(grass).getData(Things.SNOW_COVER);
        Snow.settle(level, cover, column(grass), grass, 12, -1);
        check(helper, layers(level, grass) == BLOCK && layers(level, grass.above()) == 4, "tall grass stood through 12 layers");
        Snow.settle(level, cover, column(grass), grass, 0, 12);
        BlockPos under = ground(helper, 5, 1);
        level.setBlockAndUpdate(under, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, BLOCK));
        level.getBlockState(under.below()).randomTick(level, under.below(), level.random);
        check(helper, level.getBlockState(under.below()).is(Blocks.GRASS_BLOCK), "grass under a block of snow turned to " + level.getBlockState(under.below()));
        helper.startSequence().thenExecuteAfter(1, () -> {
            check(helper, level.getBlockState(bush).equals(ripe), "the dug-out bush came back as " + level.getBlockState(bush));
            check(helper, level.getBlockState(grass).is(Blocks.TALL_GRASS) && level.getBlockState(grass.above()).getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER,
                    "the tall grass did not come back whole after the thaw");
        }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "snow")
    public static void snowLiesLevelOverWhatHasNoBodyAndGivesItBack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<BlockState> small = List.of(block("projectvibrantjourneys:beached_kelp"), block("projectvibrantjourneys:seashells"), Blocks.MOSS_CARPET.defaultBlockState(),
                Things.DRIFTWOOD.get().defaultBlockState());
        List<BlockPos> spots = new ArrayList<>();
        for (int i = 0; i < small.size(); i++) {
            BlockPos spot = helper.absolutePos(new BlockPos(1 + 2 * i, 2, 1));
            level.setBlockAndUpdate(spot.below(), Blocks.SAND.defaultBlockState());
            level.setBlockAndUpdate(spot, small.get(i));
            SnowCover cover = level.getChunkAt(spot).getData(Things.SNOW_COVER);
            Snow.settle(level, cover, column(spot), spot, 12, -1);
            check(helper, layers(level, spot) == BLOCK && layers(level, spot.above()) == 4, "12 layers left a pit over " + small.get(i));
            Snow.settle(level, cover, column(spot), spot, 0, 12);
            spots.add(spot);
        }
        check(helper, Snow.buries(block("projectvibrantjourneys:bark_mushroom")) && Snow.buries(block("projectvibrantjourneys:twigs"))
                && Snow.buries(block("projectvibrantjourneys:pinecones")), "snow would leave a bark mushroom, twigs or pinecones bare");
        check(helper, !Snow.buries(Blocks.OAK_SIGN.defaultBlockState()) && !Snow.buries(Blocks.SEAGRASS.defaultBlockState()) && !Snow.buries(Blocks.POWDER_SNOW.defaultBlockState())
                && !Snow.buries(Things.CAMPFIRE.get().defaultBlockState()), "snow would bury a sign, a plant in water, powder snow or a campfire");
        helper.startSequence().thenExecuteAfter(1, () -> {
            for (int i = 0; i < small.size(); i++) {
                check(helper, level.getBlockState(spots.get(i)).equals(small.get(i)), small.get(i) + " came back from the thaw as " + level.getBlockState(spots.get(i)));
            }
        }).thenSucceed();
    }

    private static BlockState block(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)).defaultBlockState();
    }

    @GameTest(template = "empty", batch = "snow")
    public static void deepSnowBuriesSlabsButNotWorkingBlocks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SnowCover cover = new SnowCover();
        BlockPos slab = helper.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(slab, Blocks.SPRUCE_SLAB.defaultBlockState());
        Snow.settle(level, cover, 0, slab.above(), 6, -1);
        check(helper, layers(level, slab.above()) == 0, "snow under a block deep lay on a slab");
        Snow.settle(level, cover, 0, slab.above(), 12, 6);
        check(helper, layers(level, slab.above()) == 4, "1.5 blocks of snow left " + layers(level, slab.above()) + " layers over a slab, not the 4 above one block");
        check(helper, level.getBlockState(slab).is(Things.SNOW_FILLED.get()) && SnowFilledBlock.covered(level, slab).is(Blocks.SPRUCE_SLAB),
                "deep snow left the slab's upper half empty under the snow above it");
        level.setBlockAndUpdate(slab.above().north(), Blocks.STONE.defaultBlockState());
        check(helper, layers(level, slab.above()) == 4, "the snow over the slab fell away at a neighbour's change");
        BlockPos stairs = helper.absolutePos(new BlockPos(1, 1, 3));
        level.setBlockAndUpdate(stairs, Blocks.SPRUCE_STAIRS.defaultBlockState());
        Snow.settle(level, cover, 4, stairs.above(), 12, -1);
        check(helper, SnowFilledBlock.covered(level, stairs).is(Blocks.SPRUCE_STAIRS), "deep snow left the stairs' empty quarter open");
        Snow.settle(level, cover, 4, stairs.above(), 0, 12);
        check(helper, level.getBlockState(stairs).is(Blocks.SPRUCE_STAIRS), "the thaw did not give the stairs back");
        BlockPos fire = helper.absolutePos(new BlockPos(3, 1, 1));
        level.setBlockAndUpdate(fire, Things.CAMPFIRE.get().defaultBlockState().setValue(BlockStateProperties.LIT, false));
        Snow.settle(level, cover, 1, fire.above(), 16, -1);
        check(helper, layers(level, fire.above()) == 0, "snow buried a campfire");
        BlockPos onIce = helper.absolutePos(new BlockPos(5, 2, 1));
        level.setBlockAndUpdate(onIce.below(), Things.THIN_ICE.get().defaultBlockState());
        Snow.settle(level, cover, 2, onIce, 4, -1);
        check(helper, layers(level, onIce) == 0, "snow lay on thin ice");
        BlockPos lit = ground(helper, 4, 4);
        level.setBlockAndUpdate(lit.east(), Blocks.TORCH.defaultBlockState());
        helper.startSequence().thenWaitUntil(() -> check(helper, level.getBrightness(LightLayer.BLOCK, lit) >= LIT, "the torch has not lit the ground yet")).thenExecute(() -> {
            Snow.settle(level, cover, 3, lit, 4, -1);
            check(helper, layers(level, lit) == 0, "snow lay beside a torch");
        }).thenSucceed();
    }

    @GameTest(template = "empty", batch = "snow")
    public static void printsInSnowMeltWithIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SnowCover cover = new SnowCover();
        BlockPos print = ground(helper, 1, 1);
        level.setBlockAndUpdate(print, Things.TRACKS.get().defaultBlockState().setValue(TrackBlock.SNOW, 3));
        check(helper, Snow.depthAt(level, print) == 3, "a print in 3 layers of snow counted " + Snow.depthAt(level, print));
        Snow.settle(level, cover, 0, print, 1, 3);
        check(helper, level.getBlockState(print).getBlock() instanceof TrackBlock && level.getBlockState(print).getValue(TrackBlock.SNOW) == 1, "a thaw left the print at " + level.getBlockState(print));
        Snow.settle(level, cover, 0, print, 0, 1);
        check(helper, level.getBlockState(print).isAir(), "the print outlasted its snow as " + level.getBlockState(print));
        BlockPos deep = ground(helper, 3, 1);
        Snow.settle(level, cover, 1, deep, 12, -1);
        Tracks.mark(level, deep, Track.MOOSE, Direction.NORTH, 0, false);
        level.setBlockAndUpdate(deep.above().north(), Blocks.STONE.defaultBlockState());
        check(helper, layers(level, deep) == BLOCK && level.getBlockState(deep.above()).getBlock() instanceof TrackBlock && Snow.column(level, deep.above()) == 12,
                "a print in 1.5 blocks of snow left " + level.getBlockState(deep) + " under " + level.getBlockState(deep.above()));
        check(helper, !Heightmap.Types.MOTION_BLOCKING_NO_LEAVES.isOpaque().test(level.getBlockState(deep.above())), "the snow's sweep takes a print for the ground");
        BlockPos under = ground(helper, 5, 1);
        level.setBlockAndUpdate(under, Things.TRACKS.get().defaultBlockState().setValue(TrackBlock.SNOW, BLOCK));
        Snow.settle(level, cover, 2, under, 12, 8);
        level.setBlockAndUpdate(under.above().north(), Blocks.STONE.defaultBlockState());
        check(helper, layers(level, under.above()) == 4, "snowfall on a print a block deep left " + level.getBlockState(under.above()) + " on it");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "snow")
    public static void placedBlocksPackTheLooseSnow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = BackcountryTests.survivor(helper);
        BlockPos at = ground(helper, 3, 3);
        Snow.settle(level, new SnowCover(), 0, at, 12, -1);
        BlockPos top = at.above();
        BlockPlaceContext stone = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE), new BlockHitResult(Vec3.atCenterOf(top), Direction.UP, top, false));
        BlockPlaceContext snow = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(Items.SNOW), new BlockHitResult(Vec3.atCenterOf(top), Direction.UP, top, false));
        check(helper, level.getBlockState(top).canBeReplaced(stone), "a block placed on loose snow did not take its place");
        check(helper, !level.getBlockState(at).canBeReplaced(stone), "a block placed on packed snow took its place");
        check(helper, level.getBlockState(top).canBeReplaced(snow), "snow placed on snow did not add a layer");
        check(helper, level.getBlockState(at).isFaceSturdy(level, at, Direction.UP), "packed snow is no firm ground");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "snow")
    public static void survivorsAndHeavyAnimalsSinkThroughTheWholeDepth(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = BackcountryTests.survivor(helper);
        BlockPos at = ground(helper, 5, 5);
        Snow.settle(level, new SnowCover(), 0, at, 12, -1);
        check(helper, Math.abs(standing(level, at, player) - 6 * LAYER) < CLOSE && level.getBlockState(at.above()).getCollisionShape(level, at.above(), CollisionContext.of(player)).isEmpty(),
                "an unshod survivor in 1.5 blocks stood " + standing(level, at, player) + " into the lower block");
        LivingEntity goat = EntityType.GOAT.create(level);
        LivingEntity hare = EntityType.RABBIT.create(level);
        check(helper, goat != null && hare != null, "no goat or hare to test with");
        double goatSinks = Math.floor(EntityType.GOAT.getDimensions().height() * Balance.get().snow().bodySinkShare() * BLOCK);
        check(helper, Math.abs(standing(level, at, goat) - (12 - goatSinks) * LAYER) < CLOSE, "a goat in 1.5 blocks stood " + standing(level, at, goat) + " into the lower block, not sunk half its height");
        check(helper, Math.abs(standing(level, at.above(), hare) - 3 * LAYER) < CLOSE, "a hare in 1.5 blocks sank");
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Things.SNOWSHOES.get()));
        check(helper, Math.abs(standing(level, at.above(), player) - 3 * LAYER) < CLOSE, "snowshoes in 1.5 blocks stood " + standing(level, at.above(), player) + " up, not on top");
        check(helper, level.getBlockState(at).isPathfindable(PathComputationType.LAND), "animals cannot path through a block of snow");
        BlockPos mountain = ground(helper, 1, 5);
        Snow.settle(level, new SnowCover(), 0, mountain, 24, -1);
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        double survivorSinks = Math.floor(EntityType.PLAYER.getDimensions().height() * Balance.get().snow().bodySinkShare() * BLOCK);
        check(helper, Math.abs(standing(level, mountain.above(2), player) - (24 - survivorSinks - 2 * BLOCK) * LAYER) < CLOSE && standing(level, mountain.above(), player) == 1,
                "an unshod survivor in 3 blocks stood " + standing(level, mountain.above(2), player) + " into the top block, not sunk half their height");
        player.setPos(Vec3.atBottomCenterOf(at).add(0, 0.5, 0));
        LivingFallEvent fall = NeoForge.EVENT_BUS.post(new LivingFallEvent(player, 8, 1));
        check(helper, fall.getDamageMultiplier() == 0, "a fall into 1.5 blocks of snow kept " + fall.getDamageMultiplier() + " of its damage");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "snow", timeoutTicks = 200)
    public static void aWadingMooseWalksWithoutJumping(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SnowCover cover = new SnowCover();
        BlockPos corner = ground(helper, 1, 1);
        for (int x = 1; x <= 6; x++) {
            for (int z = 1; z <= 6; z++) {
                Snow.settle(level, cover, x * 16 + z, ground(helper, x, z), 12, -1);
            }
        }
        Mob moose = (Mob) helper.spawn(BuiltInRegistries.ENTITY_TYPE.get(Moose.MOOSE), new BlockPos(1, 3, 3));
        int sinks = (int) Math.floor(moose.getType().getDimensions().height() * Balance.get().snow().bodySinkShare() * BLOCK);
        double wading = Math.max(12 * (1 - Balance.get().snow().sinkShare()), 12 - sinks) * LAYER;
        Vec3 far = helper.absoluteVec(new Vec3(6.5, 3, 3.5));
        double[] highest = {0};
        helper.startSequence().thenExecuteAfter(20, () -> moose.getNavigation().moveTo(far.x, far.y, far.z, 1))
                .thenExecuteFor(60, () -> highest[0] = Math.max(highest[0], moose.getY() - corner.getY()))
                .thenExecute(() -> check(helper, highest[0] < wading + LAYER, "a moose wading in 1.5 blocks rose to " + highest[0] + ", not staying at " + wading))
                .thenSucceed();
    }

    @GameTest(template = "empty", batch = "snow")
    public static void bodiesAreSetOnTopOfTheSnow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos bare = ground(helper, 1, 1);
        BlockPos deep = ground(helper, 3, 3);
        Snow.settle(level, new SnowCover(), column(deep), deep, 12, -1);
        check(helper, Snow.surface(level, bare).equals(bare), "bare ground was set on " + (Snow.surface(level, bare).getY() - bare.getY()) + " blocks of nothing");
        check(helper, Snow.surface(level, deep).equals(deep.above(2)), "1.5 blocks of snow set a body " + (Snow.surface(level, deep).getY() - deep.getY()) + " blocks up, not on top");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "snow", timeoutTicks = 100)
    public static void theArulaaqWadesInDeepSnow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SnowCover cover = new SnowCover();
        for (int x = 1; x <= 5; x++) {
            for (int z = 1; z <= 5; z++) {
                Snow.settle(level, cover, x * 16 + z, ground(helper, x, z), 12, -1);
            }
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(Arulaaq.TYPE).orElseThrow(() -> new IllegalStateException("Critters n' Crawlers has no Sasquatch to be the Arula'aq"));
        level.getEntities(type, entity -> true).forEach(Entity::discard);
        BlockPos ground = helper.absolutePos(new BlockPos(3, 2, 3));
        Arulaaq.appear(level, type, ground, new Arulaaq.Visit(Arulaaq.Reason.SIGN, level.getGameTime() + TICKS_AN_HOUR, new HashSet<>()));
        List<? extends Entity> came = level.getEntities(type, entity -> entity.blockPosition().closerThan(ground, 4));
        check(helper, came.size() == 1, came.size() + " Arula'aq came to the snow");
        Entity figure = came.getFirst();
        int sinks = (int) Math.floor(type.getDimensions().height() * Balance.get().snow().bodySinkShare() * BLOCK);
        double wading = Math.max(12 * (1 - Balance.get().snow().sinkShare()), 12 - sinks) * LAYER;
        helper.startSequence()
                .thenExecuteAfter(15, () -> check(helper, Math.abs(figure.getY() - ground.getY() - wading) < LAYER,
                        "the Arula'aq stood " + (figure.getY() - ground.getY()) + " blocks up in 1.5 blocks of snow, not wading at " + wading))
                .thenExecute(figure::discard)
                .thenSucceed();
    }

    @GameTest(template = "empty", batch = "snow")
    public static void theNightIsTheDarkOfTheSeason(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long daylight = SolarDataManager.get(level).getSolarTerm().getDayTime();
        long noon = Math.round((12 - CLOCK_AT_TICK_ZERO) * TICKS_AN_HOUR);
        check(helper, !Climate.dark(level, noon), "noon was dark");
        check(helper, !Climate.dark(level, noon + daylight / 2 - TICKS_AN_HOUR), "an hour before sunset was dark");
        check(helper, Climate.dark(level, noon + daylight / 2 + TICKS_AN_HOUR), "an hour after sunset was not dark");
        check(helper, Climate.dark(level, noon - daylight / 2 - TICKS_AN_HOUR + TICKS_A_DAY), "an hour before sunrise was not dark");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "snow")
    public static void aSignOnDeepSnowIsSeenAndTearsBarkAboveIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SnowCover cover = new SnowCover();
        BlockPos trunk = new BlockPos(6, 2, 6);
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 8; z++) {
                BlockPos ground = ground(helper, x, z);
                if (x != trunk.getX() || z != trunk.getZ()) {
                    Snow.settle(level, cover, x * 16 + z, ground, 12, -1);
                }
            }
        }
        for (int y = trunk.getY(); y < 8; y++) {
            helper.setBlock(new BlockPos(trunk.getX(), y, trunk.getZ()), Blocks.SPRUCE_LOG);
        }
        ServerPlayer survivor = BackcountryTests.survivor(helper);
        BlockPos stand = Snow.surface(level, helper.absolutePos(new BlockPos(1, 2, 1)));
        survivor.moveTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0, 0);
        BlockPos spot = helper.absolutePos(new BlockPos(5, 2, 1));
        check(helper, Arulaaq.inView(level, survivor, spot, 0), "open snow 4 blocks off was out of sight");
        Optional<BlockPos> torn = Arulaaq.tearBark(level, helper.absolutePos(new BlockPos(5, 2, 3)), survivor.blockPosition());
        check(helper, torn.isPresent(), "no bark was torn on the spruce beside the prints");
        BlockPos beside = Snow.surface(level, new BlockPos(torn.get().getX(), helper.absolutePos(trunk).getY(), torn.get().getZ()));
        check(helper, torn.get().getY() - beside.getY() == Balance.get().arulaaq().barkHeight() - 1,
                "the bark was torn " + (torn.get().getY() - beside.getY() + 1) + " blocks above the snow, not " + Balance.get().arulaaq().barkHeight());
        helper.succeed();
    }

    private static BlockPos pool(GameTestHelper helper, int x, int z, int deep) {
        ServerLevel level = helper.getLevel();
        BlockPos water = helper.absolutePos(new BlockPos(x, 1 + deep, z));
        for (int down = 0; down < deep; down++) {
            BlockPos at = water.below(down);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                level.setBlockAndUpdate(at.relative(side), Blocks.STONE.defaultBlockState());
            }
            level.setBlockAndUpdate(at, Blocks.WATER.defaultBlockState());
        }
        level.setBlockAndUpdate(water.below(deep), Blocks.SAND.defaultBlockState());
        return water;
    }

    private static long hourWithFrost(ServerLevel level, BlockPos at, double atLeastDays, int steadyDays) {
        double heightC = Climate.heightC(at);
        for (long hour = 1; hour < (long) YEARS * Balance.get().year().days() * HOURS; hour++) {
            double days = Snow.frostDays(level.getSeed(), heightC, hour);
            if (days >= atLeastDays && Snow.frostDays(level.getSeed(), heightC, hour - 1) > 0
                    && Math.abs(Snow.frostDays(level.getSeed(), heightC, hour + (long) steadyDays * HOURS) - days - steadyDays) < CLOSE) {
                return hour;
            }
        }
        return -1;
    }

    private static long thawAfter(ServerLevel level, BlockPos at, long hour) {
        double heightC = Climate.heightC(at);
        for (long later = hour; later < hour + (long) YEARS * Balance.get().year().days() * HOURS; later++) {
            if (Snow.frostDays(level.getSeed(), heightC, later) <= 0) {
                return later;
            }
        }
        return -1;
    }

    @GameTest(template = "empty", batch = "freeze")
    public static void inlandWaterFreezesWhereverItIsAndThaws(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos water = pool(helper, 2, 2, 1);
        server(helper).getCommands().performPrefixedCommand(server(helper).createCommandSourceStack().withSuppressedOutput(),
                String.format(Locale.ROOT, "fillbiome %d %d %d %d %d %d minecraft:cold_ocean", water.getX(), level.getMinBuildHeight(), water.getZ(), water.getX(), water.getY(), water.getZ()));
        long frozen = hourWithFrost(level, water, 3 * Balance.get().ice().thickenDays(), 0);
        long thawed = thawAfter(level, water, frozen);
        check(helper, frozen >= 0 && thawed > frozen, "the years have no 3 frosty days followed by a thaw");
        SnowCover cover = new SnowCover();
        Ice.settle(level, cover, 0, water, frozen, SnowCover.UNSEEN);
        check(helper, level.getBlockState(water).is(Blocks.ICE), "3 days of frost left an ocean biome's inland water as " + level.getBlockState(water));
        Ice.settle(level, cover, 0, water, thawed, frozen);
        check(helper, level.getBlockState(water).is(Blocks.WATER), "a thaw left " + level.getBlockState(water) + " on the lake");
        level.setBlockAndUpdate(water.above(), Things.TIP_UP.get().defaultBlockState());
        Ice.settle(level, cover, 0, water, frozen, SnowCover.UNSEEN);
        check(helper, level.getBlockState(water).is(Blocks.WATER), "water under a Tip-Up froze");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "freeze")
    public static void aHoleBrokenLateInTheFrostThickensAStepADay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos water = pool(helper, 2, 2, 1);
        int days = ThinIceBlock.THICKEST + 1;
        long hour = hourWithFrost(level, water, 2 * days * Balance.get().ice().thickenDays(), days);
        check(helper, hour >= 0, "the years have no long frost to break a hole in");
        SnowCover cover = new SnowCover();
        Ice.settle(level, cover, 0, water, hour, hour - 1);
        check(helper, thickness(level, water) == 0, "a hole broken after days of frost froze over as " + level.getBlockState(water) + ", not the thinnest ice");
        for (int day = 1; day < days; day++) {
            Ice.settle(level, cover, 0, water, hour + (long) day * HOURS, hour + (long) (day - 1) * HOURS);
            check(helper, thickness(level, water) == day, "day " + day + " of the new ice left it as " + level.getBlockState(water));
        }
        Ice.settle(level, cover, 0, water, hour + (long) days * HOURS, hour + (long) (days - 1) * HOURS);
        check(helper, level.getBlockState(water).is(Blocks.ICE), days + " freezing days left the new ice as " + level.getBlockState(water));
        helper.succeed();
    }

    private static int thickness(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof ThinIceBlock ? state.getValue(ThinIceBlock.THICKNESS) : -1;
    }

    @GameTest(template = "empty", batch = "freeze")
    public static void waterPlantsFreezeInAndComeBackAtTheThaw(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos grass = pool(helper, 1, 1, 1);
        level.setBlockAndUpdate(grass, Blocks.SEAGRASS.defaultBlockState());
        BlockPos tall = pool(helper, 4, 1, 2);
        DoublePlantBlock.placeAt(level, Blocks.TALL_SEAGRASS.defaultBlockState(), tall.below(), Block.UPDATE_ALL);
        long frozen = hourWithFrost(level, grass, 3 * Balance.get().ice().thickenDays(), 0);
        long thawed = thawAfter(level, grass, frozen);
        check(helper, frozen >= 0 && thawed > frozen, "the years have no 3 frosty days followed by a thaw");
        SnowCover cover = new SnowCover();
        Ice.settle(level, cover, column(grass), grass, frozen, SnowCover.UNSEEN);
        Ice.settle(level, cover, column(tall), tall, frozen, SnowCover.UNSEEN);
        check(helper, level.getBlockState(grass).is(Blocks.ICE), "seagrass at the surface kept the water open as " + level.getBlockState(grass));
        check(helper, level.getBlockState(tall).is(Blocks.ICE) && level.getBlockState(tall.below()).is(Blocks.WATER),
                "tall seagrass left " + level.getBlockState(tall) + " over " + level.getBlockState(tall.below()));
        Ice.settle(level, cover, column(grass), grass, thawed, frozen);
        Ice.settle(level, cover, column(tall), tall, thawed, frozen);
        check(helper, level.getBlockState(grass).is(Blocks.SEAGRASS), "the thaw gave the seagrass back as " + level.getBlockState(grass));
        check(helper, level.getBlockState(tall.below()).is(Blocks.TALL_SEAGRASS) && level.getBlockState(tall).is(Blocks.TALL_SEAGRASS)
                && level.getBlockState(tall).getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER, "the thaw did not give the tall seagrass back whole");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "freeze")
    public static void waterUnderAPierFreezes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos water = pool(helper, 2, 2, 1);
        level.setBlockAndUpdate(water.above(), Blocks.SPRUCE_SLAB.defaultBlockState());
        long frozen = hourWithFrost(level, water, 3 * Balance.get().ice().thickenDays(), 0);
        check(helper, frozen >= 0, "the years have no 3 frosty days");
        Ice.settle(level, new SnowCover(), 0, water.above(), frozen, SnowCover.UNSEEN);
        check(helper, level.getBlockState(water).is(Blocks.ICE), "the water under a slab pier stayed " + level.getBlockState(water));
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "freeze")
    public static void waterInAWarmRoomStaysOpen(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int x = 1; x <= 5; x++) {
            for (int y = 1; y <= 4; y++) {
                for (int z = 1; z <= 5; z++) {
                    boolean shell = x == 1 || z == 1 || x == 5 || z == 5 || y == 1 || y == 4;
                    helper.setBlock(new BlockPos(x, y, z), shell ? Blocks.SPRUCE_PLANKS : Blocks.AIR);
                }
            }
        }
        helper.setBlock(new BlockPos(3, 0, 3), Blocks.STONE);
        BlockPos water = helper.absolutePos(new BlockPos(3, 1, 3));
        level.setBlockAndUpdate(water, Blocks.WATER.defaultBlockState());
        for (BlockPos smoker : List.of(new BlockPos(2, 2, 2), new BlockPos(4, 2, 2), new BlockPos(2, 2, 4))) {
            helper.setBlock(smoker, Things.SMOKER.get().defaultBlockState().setValue(SmokerBlock.LIT, true));
        }
        long frozen = hourWithFrost(level, water, 3 * Balance.get().ice().thickenDays(), 0);
        check(helper, frozen >= 0, "the years have no 3 frosty days");
        helper.runAfterDelay(LIGHT_TICKS, () -> {
            Ice.settle(level, new SnowCover(), 0, helper.absolutePos(new BlockPos(3, 4, 3)), frozen, SnowCover.UNSEEN);
            check(helper, level.getBlockState(water).is(Blocks.WATER), "water in a room warmed by three smokers froze to " + level.getBlockState(water));
            helper.succeed();
        });
    }

    private static MinecraftServer server(GameTestHelper helper) {
        return helper.getLevel().getServer();
    }
}
