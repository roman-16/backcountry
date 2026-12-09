package io.github.roman16.backcountry;

import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.body.Afflictions;
import io.github.roman16.backcountry.body.Body;
import io.github.roman16.backcountry.body.Calendar;
import io.github.roman16.backcountry.body.Climate;
import io.github.roman16.backcountry.body.Condition;
import io.github.roman16.backcountry.body.Load;
import io.github.roman16.backcountry.body.Metabolism;
import io.github.roman16.backcountry.body.Rooms;
import io.github.roman16.backcountry.body.Spirits;
import io.github.roman16.backcountry.body.Warmth;
import io.github.roman16.backcountry.fire.Fire;
import io.github.roman16.backcountry.fire.FireBlock;
import io.github.roman16.backcountry.food.CacheEntity;
import io.github.roman16.backcountry.food.SmokerBlock;
import io.github.roman16.backcountry.food.Spoilage;
import io.github.roman16.backcountry.gear.TreatmentItem;
import io.github.roman16.backcountry.survivor.Team;
import io.github.roman16.backcountry.weather.Ice;
import io.github.roman16.backcountry.weather.ThinIceBlock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Backcountry.MODID)
@PrefixGameTestTemplate(false)
public final class ShelterTests {
    private static final int SIDE = 5;
    private static final int HEIGHT = 4;
    private static final int LIGHT_TICKS = 8;
    private static final double OUTSIDE_C = -25;
    private static final double CLOSE_C = 0.5;
    private static final double TICKS_AN_HOUR = 1000;
    private static final double WATTS_A_KW = 1000;
    private static final int SMALL = 4;
    private static final int DUG = 8;
    private static final int DUG_FROM = 3;
    private static final BlockPos DUG_INSIDE = new BlockPos(DUG_FROM, DUG_FROM, DUG_FROM);
    private static final double SNOW_SHELTER_OUTSIDE_C = -40;
    private static final double SNOW_SHELTER_C = -2;
    private static final double CELLAR_C = 14;

    private ShelterTests() {}

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static void hut(GameTestHelper helper) {
        hut(helper, Blocks.SPRUCE_PLANKS.defaultBlockState());
    }

    private static void hut(GameTestHelper helper, BlockState wall) {
        shell(helper, new BlockPos(1, 0, 1), SIDE, wall, wall);
    }

    private static void shell(GameTestHelper helper, BlockPos corner, int side, BlockState wall, BlockState floor) {
        for (int x = 0; x < side; x++) {
            for (int y = 0; y < HEIGHT; y++) {
                for (int z = 0; z < side; z++) {
                    boolean shell = x == 0 || z == 0 || x == side - 1 || z == side - 1 || y == 0 || y == HEIGHT - 1;
                    helper.setBlock(corner.offset(x, y, z), shell ? y == 0 ? floor : wall : Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    private static void dug(GameTestHelper helper, BlockState ground) {
        for (int x = 0; x < DUG; x++) {
            for (int y = 0; y < DUG; y++) {
                for (int z = 0; z < DUG; z++) {
                    boolean inside = Math.min(Math.min(x, y), z) >= DUG_FROM && Math.max(Math.max(x, y), z) < DUG - DUG_FROM;
                    helper.setBlock(new BlockPos(x, y, z), inside ? Blocks.AIR.defaultBlockState() : ground);
                }
            }
        }
    }

    private static Rooms.Room room(GameTestHelper helper, BlockPos inside) {
        return Rooms.at(helper.getLevel(), helper.absolutePos(inside));
    }

    @GameTest(template = "empty")
    public static void aSealedHutIsACabin(GameTestHelper helper) {
        hut(helper);
        helper.runAfterDelay(LIGHT_TICKS, () -> {
            Rooms.Kind kind = room(helper, new BlockPos(3, 1, 3)).kind();
            check(helper, kind == Rooms.Kind.CABIN, "a sealed plank hut was " + kind);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aRoomInTheRockIsACellar(GameTestHelper helper) {
        dug(helper, Blocks.STONE.defaultBlockState());
        helper.runAfterDelay(LIGHT_TICKS, () -> {
            Rooms.Kind kind = room(helper, DUG_INSIDE).kind();
            check(helper, kind == Rooms.Kind.CELLAR, "a room in the rock was " + kind);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aLiningWithTheGroundBehindItMakesACellar(GameTestHelper helper) {
        dug(helper, Blocks.STONE.defaultBlockState());
        for (int x = DUG_FROM - 1; x <= DUG - DUG_FROM; x++) {
            for (int y = DUG_FROM - 1; y <= DUG - DUG_FROM; y++) {
                for (int z = DUG_FROM - 1; z <= DUG - DUG_FROM; z++) {
                    BlockPos at = new BlockPos(x, y, z);
                    if (helper.getBlockState(at).is(Blocks.STONE)) {
                        helper.setBlock(at, Blocks.COBBLESTONE.defaultBlockState());
                    }
                }
            }
        }
        helper.runAfterDelay(LIGHT_TICKS, () -> {
            Rooms.Kind kind = room(helper, DUG_INSIDE).kind();
            check(helper, kind == Rooms.Kind.CELLAR, "a cobblestone-lined room in the rock was " + kind);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void earthWithAirCloseBehindItIsAWallNotTheGround(GameTestHelper helper) {
        hut(helper, Blocks.DIRT.defaultBlockState());
        helper.runAfterDelay(LIGHT_TICKS, () -> {
            Rooms.Room room = room(helper, new BlockPos(3, 1, 3));
            check(helper, room.kind() == Rooms.Kind.CABIN && room.outsideWPerC() > room.groundWPerC(), "a hut of one block of dirt was a " + room.kind() + " losing "
                    + room.outsideWPerC() + " W per degree to the weather and " + room.groundWPerC() + " to the ground");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aSnowShelterHoldsAboutMinusTwoAtMinusFortyOnASurvivorsHeat(GameTestHelper helper) {
        for (int x = 1; x <= SMALL; x++) {
            for (int y = 0; y < DUG_FROM - 1; y++) {
                for (int z = 1; z <= SMALL; z++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.DIRT.defaultBlockState());
                }
            }
        }
        shell(helper, new BlockPos(1, DUG_FROM - 1, 1), SMALL, Blocks.SNOW_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState());
        helper.runAfterDelay(LIGHT_TICKS, () -> {
            Rooms.Room room = room(helper, new BlockPos(2, DUG_FROM, 2));
            double airC = Rooms.balanceC(helper.getLevel(), room, SNOW_SHELTER_OUTSIDE_C, Balance.get().rooms().bodyW());
            check(helper, room.kind() == Rooms.Kind.SNOW_SHELTER && Math.abs(airC - SNOW_SHELTER_C) < 1,
                    "a 2 by 2 snow shelter was a " + room.kind() + " holding " + airC + " °C at -40 on a survivor's heat, not about -2");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void twoSurvivorsWarmASmallCellarToAbout14(GameTestHelper helper) {
        dug(helper, Blocks.DIRT.defaultBlockState());
        helper.runAfterDelay(LIGHT_TICKS, () -> {
            Rooms.Room room = room(helper, DUG_INSIDE);
            double airC = Rooms.balanceC(helper.getLevel(), room, OUTSIDE_C, 2 * Balance.get().rooms().bodyW());
            check(helper, room.kind() == Rooms.Kind.CELLAR && Math.abs(airC - CELLAR_C) < 1,
                    "two survivors in a 2 by 2 cellar dug in the ground brought its " + room.kind() + " to " + airC + " °C, not about 14");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aFireWarmsAHutByItsHeatAndItsWalls(GameTestHelper helper) {
        BlockPos corner = new BlockPos(1, 2, 1);
        shell(helper, corner, SIDE, Blocks.SPRUCE_PLANKS.defaultBlockState(), Blocks.SPRUCE_PLANKS.defaultBlockState());
        Fire fire = Fire.of(FireTests.burning(helper, corner.offset(2, 1, 2)));
        helper.runAfterDelay(LIGHT_TICKS, () -> {
            ServerLevel level = helper.getLevel();
            BlockPos inside = corner.offset(1, 1, 1);
            double steady = fire.heatKw();
            fire.setting = Fire.Setting.LOW;
            double low = fire.heatKw();
            fire.setting = Fire.Setting.HOT;
            double hot = fire.heatKw();
            fire.setting = Fire.Setting.STEADY;
            Balance.Fire rules = Balance.get().fire();
            check(helper, Math.abs(low / steady - rules.lowKw() / rules.steadyKw()) < 1e-9 && Math.abs(hot / steady - rules.hotKw() / rules.steadyKw()) < 1e-9,
                    "the fire gave " + low + ", " + steady + " and " + hot + " kW at Low, Steady and Hot");
            int faces = 4 * (SIDE - 2) * (HEIGHT - 2) + 2 * (SIDE - 2) * (SIDE - 2);
            Map<String, Double> walls = Balance.get().rooms().wallWPerC();
            double plankC = Rooms.targetC(level, room(helper, inside), OUTSIDE_C);
            double plankExpected = OUTSIDE_C + steady * WATTS_A_KW / (faces * walls.get("planks"));
            check(helper, Math.abs(plankC - plankExpected) < CLOSE_C, "a Steady fire held a plank hut at " + plankC + " °C, not " + plankExpected);
            for (int x = 0; x < SIDE; x++) {
                for (int y = 0; y < HEIGHT; y++) {
                    for (int z = 0; z < SIDE; z++) {
                        if (x == 0 || z == 0 || x == SIDE - 1 || z == SIDE - 1 || y == 0 || y == HEIGHT - 1) {
                            helper.setBlock(corner.offset(x, y, z), Blocks.SPRUCE_LOG.defaultBlockState());
                        }
                    }
                }
            }
            Rooms.forget(level, helper.absolutePos(inside));
            double logC = Rooms.targetC(level, room(helper, inside), OUTSIDE_C);
            double logExpected = OUTSIDE_C + steady * WATTS_A_KW / (faces * walls.get("log"));
            check(helper, Math.abs(logC - logExpected) < CLOSE_C && logC > plankC, "a Steady fire held a log hut at " + logC + " °C, not " + logExpected);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aLitSmokerWarmsItsRoom(GameTestHelper helper) {
        hut(helper);
        BlockPos smoker = new BlockPos(3, 1, 3);
        helper.setBlock(smoker, Things.SMOKER.get().defaultBlockState());
        helper.runAfterDelay(LIGHT_TICKS, () -> {
            ServerLevel level = helper.getLevel();
            Rooms.Room room = room(helper, new BlockPos(2, 1, 2));
            double cold = Rooms.targetC(level, room, OUTSIDE_C);
            helper.setBlock(smoker, Things.SMOKER.get().defaultBlockState().setValue(SmokerBlock.LIT, true));
            double lit = Rooms.targetC(level, room, OUTSIDE_C);
            double expected = Rooms.balanceC(level, room, OUTSIDE_C, Balance.get().rooms().heatKw().get("backcountry:smoker") * WATTS_A_KW);
            check(helper, Math.abs(cold - Rooms.balanceC(level, room, OUTSIDE_C, 0)) < CLOSE_C && Math.abs(lit - expected) < CLOSE_C,
                    "a lit Smoker held its hut at " + lit + " °C, not " + expected + ", and a cold one at " + cold);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aShutDoorPassesSomeOfTheNextRoomsWarmth(GameTestHelper helper) {
        BlockPos warm = new BlockPos(0, 2, 1);
        BlockPos next = new BlockPos(SMALL - 1, 2, 1);
        shell(helper, warm, SMALL, Blocks.SPRUCE_PLANKS.defaultBlockState(), Blocks.SPRUCE_PLANKS.defaultBlockState());
        shell(helper, next, SMALL, Blocks.SPRUCE_PLANKS.defaultBlockState(), Blocks.SPRUCE_PLANKS.defaultBlockState());
        BlockPos door = next.offset(0, 1, 1);
        BlockState shut = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST);
        helper.setBlock(door, shut.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        helper.setBlock(door.above(), shut.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        FireTests.burning(helper, warm.offset(1, 1, 1));
        helper.runAfterDelay(LIGHT_TICKS, () -> {
            ServerLevel level = helper.getLevel();
            Rooms.Room cold = room(helper, next.offset(2, 1, 2));
            double beforeC = Rooms.targetC(level, cold, OUTSIDE_C);
            check(helper, cold.sealed() && !cold.links().isEmpty(), "the room behind the shut door was not joined to the warm one");
            Rooms.Room fired = room(helper, warm.offset(2, 1, 2));
            double warmC = Rooms.airC(level, fired, OUTSIDE_C, level.getDayTime());
            double nextC = Rooms.targetC(level, cold, OUTSIDE_C);
            check(helper, beforeC > OUTSIDE_C + 1 && nextC > OUTSIDE_C + 1 && nextC < warmC - 1,
                    "the room behind the shut door held " + beforeC + " °C, then " + nextC + " beside a room at " + warmC);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aDoorSwungByAPlateOpensTheRoomAtOnce(GameTestHelper helper) {
        hut(helper);
        BlockPos door = new BlockPos(3, 1, 1);
        BlockState shut = Blocks.SPRUCE_DOOR.defaultBlockState();
        helper.setBlock(door, shut.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        helper.setBlock(door.above(), shut.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        helper.runAfterDelay(LIGHT_TICKS, () -> {
            ServerLevel level = helper.getLevel();
            BlockPos inside = new BlockPos(3, 1, 3);
            check(helper, room(helper, inside).sealed(), "the hut was not sealed before its door swung");
            ((DoorBlock) Blocks.SPRUCE_DOOR).setOpen(null, level, helper.getBlockState(door), helper.absolutePos(door), true);
            check(helper, !room(helper, inside).sealed(), "a door swung open by a plate left the hut sealed");
            ((DoorBlock) Blocks.SPRUCE_DOOR).setOpen(null, level, helper.getBlockState(door), helper.absolutePos(door), false);
            check(helper, room(helper, inside).sealed(), "a door swung shut by a plate left the hut open");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aCacheReadsTheAirOfTheRoomItIsShutIn(GameTestHelper helper) {
        hut(helper);
        BlockPos at = new BlockPos(3, 1, 3);
        helper.setBlock(at, Things.FOOD_CACHE.get().defaultBlockState());
        helper.setBlock(at.above(), Blocks.SPRUCE_PLANKS.defaultBlockState());
        FireTests.burning(helper, new BlockPos(2, 1, 2));
        helper.runAfterDelay(LIGHT_TICKS, () -> {
            ServerLevel level = helper.getLevel();
            BlockPos cache = helper.absolutePos(at);
            double roomC = Rooms.airC(level, helper.absolutePos(new BlockPos(4, 1, 4)));
            double cacheC = Spoilage.airC(level, cache);
            double outsideC = Climate.airC(level, cache, Calendar.day(level));
            check(helper, Math.abs(cacheC - roomC) < CLOSE_C && Math.abs(cacheC - outsideC) > 1,
                    "a cache shut in a hut at " + roomC + " °C read " + cacheC + " °C with " + outsideC + " °C outside");
            Team.get(level.getServer()).emptied(cache);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aCacheShutInARoomKeepsRaidersOut(GameTestHelper helper) {
        hut(helper);
        BlockPos at = new BlockPos(3, 1, 3);
        helper.setBlock(at, Things.FOOD_CACHE.get().defaultBlockState());
        helper.runAfterDelay(LIGHT_TICKS, () -> {
            if (!(helper.getLevel().getBlockEntity(helper.absolutePos(at)) instanceof CacheEntity cache)) {
                throw new IllegalStateException("the food cache has no block entity");
            }
            check(helper, cache.reach() == CacheEntity.Reach.ROOM && !cache.reach().raidable(), "a cache shut in a hut was " + cache.reach());
            Team.get(helper.getLevel().getServer()).emptied(helper.absolutePos(at));
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aChimneyRoofsWhatStandsUnderIt(GameTestHelper helper) {
        BlockPos fire = new BlockPos(3, 1, 3);
        helper.setBlock(fire, Things.CAMPFIRE.get().defaultBlockState());
        helper.setBlock(fire.above(2), Things.STONE_CHIMNEY.get().defaultBlockState());
        helper.setBlock(fire.above(3), Things.STONE_CHIMNEY.get().defaultBlockState());
        helper.runAfterDelay(LIGHT_TICKS, () -> {
            check(helper, !helper.getLevel().canSeeSky(helper.absolutePos(fire.above())), "the sky shows down a chimney");
            check(helper, Rooms.vent(helper.getLevel(), helper.absolutePos(fire)).equals(Optional.of(helper.absolutePos(fire.above(4)))),
                    "the fire's smoke leaves at " + Rooms.vent(helper.getLevel(), helper.absolutePos(fire)));
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aChimneyCarriesSmokeAndSteamPastAPot(GameTestHelper helper) {
        BlockPos fire = new BlockPos(2, 1, 3);
        BlockPos smoker = new BlockPos(4, 1, 3);
        helper.setBlock(fire, Things.STONE_FIREPLACE.get().defaultBlockState());
        helper.setBlock(fire.above(), Things.CAMP_POT_BLOCK.get().defaultBlockState());
        helper.setBlock(smoker, Things.SMOKER.get().defaultBlockState());
        for (BlockPos under : List.of(fire.above(), smoker)) {
            helper.setBlock(under.above(), Things.STONE_CHIMNEY.get().defaultBlockState());
            helper.setBlock(under.above(2), Things.STONE_CHIMNEY.get().defaultBlockState());
        }
        helper.runAfterDelay(LIGHT_TICKS, () -> {
            Optional<BlockPos> top = Optional.of(helper.absolutePos(fire.above(4)));
            check(helper, Rooms.chimneyTop(helper.getLevel(), helper.absolutePos(fire)).equals(top), "the fire's smoke leaves at " + Rooms.vent(helper.getLevel(), helper.absolutePos(fire)));
            check(helper, Rooms.chimneyTop(helper.getLevel(), helper.absolutePos(fire.above())).equals(top), "the pot's steam leaves at " + Rooms.vent(helper.getLevel(), helper.absolutePos(fire.above())));
            check(helper, Rooms.chimneyTop(helper.getLevel(), helper.absolutePos(smoker)).equals(Optional.of(helper.absolutePos(smoker.above(3)))),
                    "the smoker's smoke leaves at " + Rooms.vent(helper.getLevel(), helper.absolutePos(smoker)));
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aHoleInTheRoofOpensTheRoom(GameTestHelper helper) {
        hut(helper);
        helper.setBlock(new BlockPos(2, HEIGHT - 1, 2), Blocks.AIR.defaultBlockState());
        helper.runAfterDelay(LIGHT_TICKS, () -> {
            check(helper, !room(helper, new BlockPos(3, 1, 3)).sealed(), "a hut with a hole in its roof was sealed");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void anOpenDoorLetsTheWarmthOut(GameTestHelper helper) {
        hut(helper);
        BlockPos door = new BlockPos(3, 1, 1);
        BlockState shut = Blocks.SPRUCE_DOOR.defaultBlockState();
        helper.setBlock(door, shut.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        helper.setBlock(door.above(), shut.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        FireTests.burning(helper, new BlockPos(3, 1, 3));
        helper.runAfterDelay(LIGHT_TICKS, () -> lettingOut(helper, "an open door", open -> {
            helper.setBlock(door, shut.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER).setValue(DoorBlock.OPEN, open));
            helper.setBlock(door.above(), shut.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER).setValue(DoorBlock.OPEN, open));
        }));
    }

    @GameTest(template = "empty")
    public static void aBrokenWallLetsTheWarmthOut(GameTestHelper helper) {
        hut(helper);
        FireTests.burning(helper, new BlockPos(3, 1, 3));
        helper.runAfterDelay(LIGHT_TICKS, () -> lettingOut(helper, "a broken wall",
                open -> helper.setBlock(new BlockPos(3, 2, 1), open ? Blocks.AIR : Blocks.SPRUCE_PLANKS)));
    }

    @GameTest(template = "empty")
    public static void anUnroofedHutIsNoRoom(GameTestHelper helper) {
        hut(helper);
        helper.runAfterDelay(LIGHT_TICKS, () -> {
            ServerLevel level = helper.getLevel();
            BlockPos inside = helper.absolutePos(new BlockPos(2, 1, 3));
            Rooms.airC(level, Rooms.at(level, inside), OUTSIDE_C, level.getDayTime());
            for (int x = 1; x <= SIDE; x++) {
                for (int z = 1; z <= SIDE; z++) {
                    helper.setBlock(new BlockPos(x, HEIGHT - 1, z), Blocks.AIR);
                }
            }
            Rooms.forget(level, inside);
            Rooms.Room left = Rooms.at(level, inside);
            check(helper, left.kind() == Rooms.Kind.OPEN, "a hut without its roof was still a " + left.kind() + (left.open() ? ", open" : ""));
            helper.succeed();
        });
    }

    private static void lettingOut(GameTestHelper helper, String opening, Consumer<Boolean> open) {
        ServerLevel level = helper.getLevel();
        BlockPos inside = helper.absolutePos(new BlockPos(2, 1, 3));
        long now = level.getDayTime();
        Rooms.Room sealed = Rooms.at(level, inside);
        check(helper, sealed.sealed(), "the hut was not sealed before " + opening);
        double warm = Rooms.airC(level, sealed, OUTSIDE_C, now);
        check(helper, warm > OUTSIDE_C + 1, "the fire left the hut at " + warm + " °C");
        open.accept(true);
        Rooms.forget(level, inside);
        Rooms.Room opened = Rooms.at(level, inside);
        check(helper, opened.open() && opened.kind() == Rooms.Kind.CABIN, opening + " left the hut " + opened.kind() + (opened.open() ? ", open" : ""));
        check(helper, Math.abs(Rooms.airC(level, opened, OUTSIDE_C, now) - warm) < CLOSE_C, opening + " took the hut's warmth at once");
        double draught = Balance.get().rooms().draughtHours();
        long later = now + Math.round(draught * TICKS_AN_HOUR);
        double cooled = Rooms.airC(level, opened, OUTSIDE_C, later);
        double expected = OUTSIDE_C + (warm - OUTSIDE_C) * Math.exp(-1);
        check(helper, Math.abs(cooled - expected) < CLOSE_C, opening + " cooled the hut to " + cooled + " °C in " + draught + " h, not " + expected);
        open.accept(false);
        Rooms.forget(level, inside);
        Rooms.Room again = Rooms.at(level, inside);
        check(helper, again.sealed(), "the hut was not sealed again");
        double shutAgain = Rooms.airC(level, again, OUTSIDE_C, later);
        check(helper, Math.abs(shutAgain - cooled) < CLOSE_C, "shutting " + opening + " brought the hut back to " + shutAgain + " °C, not the " + cooled + " it cooled to");
        open.accept(true);
        Rooms.forget(level, inside);
        ServerPlayer survivor = BackcountryTests.survivor(helper);
        survivor.moveTo(inside.getX() + 0.5, inside.getY(), inside.getZ() + 0.5, 0, 0);
        Body body = Metabolism.body(survivor);
        Warmth.sense(survivor, body, Calendar.day(level));
        check(helper, body.room == Rooms.Kind.OPEN && body.openRoom == Rooms.Kind.CABIN, "in a hut with " + opening + " the survivor's room was " + body.room
                + " and the open one " + body.openRoom);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aFireWithoutASmokeHoleFillsTheRoomWithSmoke(GameTestHelper helper) {
        hut(helper);
        BlockPos fire = new BlockPos(3, 1, 3);
        helper.setBlock(fire, Things.CAMPFIRE.get().defaultBlockState());
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(fire)) instanceof CampfireBlockEntity campfire)) {
            throw new IllegalStateException("the campfire has no block entity");
        }
        helper.runAfterDelay(LIGHT_TICKS, () -> {
            FireBlock.light(helper.getLevel(), helper.absolutePos(fire), helper.getBlockState(fire), campfire);
            Rooms.Room room = room(helper, new BlockPos(2, 1, 2));
            check(helper, room.sealed() && room.smoky(), "a fire in a sealed hut left it clear of smoke");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aSmokeHoleKeepsTheRoomSealedAndClear(GameTestHelper helper) {
        hut(helper);
        BlockPos fire = new BlockPos(3, 1, 3);
        helper.setBlock(fire, Things.CAMPFIRE.get().defaultBlockState());
        helper.setBlock(new BlockPos(3, HEIGHT - 1, 3), Blocks.AIR.defaultBlockState());
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(fire)) instanceof CampfireBlockEntity campfire)) {
            throw new IllegalStateException("the campfire has no block entity");
        }
        helper.runAfterDelay(LIGHT_TICKS, () -> {
            FireBlock.light(helper.getLevel(), helper.absolutePos(fire), helper.getBlockState(fire), campfire);
            Rooms.Room room = room(helper, new BlockPos(2, 1, 2));
            check(helper, room.sealed() && !room.smoky(), "a smoke hole over the fire left the room " + room.kind() + (room.smoky() ? ", smoky" : ""));
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void thinIceBreaksUnderALoad(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        BlockPos under = new BlockPos(1, 0, 1);
        helper.setBlock(under, Things.THIN_ICE.get().defaultBlockState().setValue(ThinIceBlock.THICKNESS, 1));
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1, 1.5));
        player.moveTo(at.x, at.y, at.z);
        player.setOnGround(true);
        Body body = Metabolism.body(player);
        body.loadKg = 0;
        Ice.step(player, body);
        check(helper, helper.getBlockState(under).is(Things.THIN_ICE.get()), "thin ice broke under an empty-handed survivor");
        body.loadKg = Balance.get().ice().thinLoadKg();
        Ice.step(player, body);
        check(helper, helper.getBlockState(under).is(Blocks.WATER), "thin ice held a survivor with a full load");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void threeStrippedPolesMakeATallCache(GameTestHelper helper) {
        for (int y = 0; y < Balance.get().raids().tallPoles(); y++) {
            helper.setBlock(new BlockPos(3, y, 3), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
        }
        BlockPos top = new BlockPos(3, Balance.get().raids().tallPoles(), 3);
        helper.setBlock(top, Things.FOOD_CACHE.get().defaultBlockState());
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(top)) instanceof CacheEntity cache)) {
            throw new IllegalStateException("the food cache has no block entity");
        }
        cache.report();
        check(helper, cache.reach() == CacheEntity.Reach.TALL, "a cache on 3 stripped poles was " + cache.reach());
        helper.setBlock(new BlockPos(4, 1, 3), Blocks.LADDER.defaultBlockState());
        check(helper, cache.reach() == CacheEntity.Reach.LADDER, "a ladder beside the poles let nothing climb");
        helper.setBlock(new BlockPos(3, 0, 3), Blocks.SPRUCE_LOG.defaultBlockState());
        check(helper, cache.reach() == CacheEntity.Reach.GROUND, "a pole with its bark counted as stripped");
        Team.get(helper.getLevel().getServer()).emptied(helper.absolutePos(top));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void leanMeatStartsRabbitStarvation(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        Balance.Conditions rules = Balance.get().conditions();
        for (int day = 0; day < rules.rabbitOnsetDays(); day++) {
            body.kcalEatenToday = 2048;
            body.proteinToday = rules.rabbitProteinG() + 1;
            body.fatToday = 8;
            Afflictions.day(body);
        }
        check(helper, body.has(Condition.RABBIT_STARVATION), "lean days did not bring rabbit starvation");
        for (int day = 0; day < rules.rabbitCureDays(); day++) {
            body.kcalEatenToday = 2048;
            body.proteinToday = 64;
            body.fatToday = 128;
            Afflictions.day(body);
        }
        Afflictions.advance(player, body, 0, 0);
        check(helper, !body.has(Condition.RABBIT_STARVATION), "fatty days did not end rabbit starvation");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void saltedMeatKeepsLonger(GameTestHelper helper) {
        ItemStack beef = new ItemStack(Items.BEEF);
        ItemStack salted = new ItemStack(Items.BEEF);
        salted.set(Things.SALTED.get(), Unit.INSTANCE);
        double fresh = Spoilage.life(beef).orElseThrow();
        double kept = Spoilage.life(salted).orElseThrow();
        check(helper, Math.abs(kept - fresh * Balance.get().drying().saltedLife()) < 1e-3, "salted beef keeps " + kept + " days against " + fresh);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aFireLiftsSpirits(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        double start = Balance.get().spirits().comfortCeiling() / 2;
        body.spirits = start;
        body.fire = false;
        Spirits.step(player, body, 1, false);
        double without = body.spirits;
        body.spirits = start;
        body.fire = true;
        Spirits.step(player, body, 1, false);
        check(helper, Math.abs(body.spirits - without - Balance.get().spirits().firePerHour()) < 1e-6, "an hour by a fire lifted spirits by " + (body.spirits - without));
        check(helper, (body.spiritCauses & Spirits.Cause.FIRE.bit()) != 0, "the fire was not named among the causes");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pitchSalveHealsAWoundWithinADay(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        body.afflict(Condition.INFECTED_WOUND);
        check(helper, Afflictions.treat(body, TreatmentItem.Treatment.SALVE), "pitch salve treated nothing");
        Afflictions.advance(player, body, 1, 24);
        check(helper, !body.has(Condition.INFECTED_WOUND), "the wound outlasted a day under pitch salve");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shellfishCanPoison(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        for (int meal = 0; meal < 512 && !body.has(Condition.SHELLFISH_POISONING); meal++) {
            body.stomachKcal = 0;
            Metabolism.eat(player, new ItemStack(Things.MUSSELS.get()));
        }
        check(helper, body.has(Condition.SHELLFISH_POISONING), "512 meals of mussels poisoned no one");
        helper.succeed();
    }
    @GameTest(template = "empty")
    public static void comfortsHoldSpiritsAtTheMiddle(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        Balance.Spirits rules = Balance.get().spirits();
        body.spirits = rules.comfortCeiling() - 1e-3;
        body.fire = true;
        Spirits.step(player, body, 4, false);
        check(helper, body.spirits <= rules.comfortCeiling() + 1e-9, "a fire lifted spirits past the middle to " + body.spirits);
        body.spirits = 0.99;
        body.fire = true;
        Spirits.step(player, body, 24, false);
        check(helper, body.spirits <= 0.99 - rules.settlePerDay() + 1e-6, "a day by a fire left high spirits at " + body.spirits);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void illnessWearsSpiritsDown(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        body.spirits = Balance.get().spirits().comfortCeiling();
        body.fire = false;
        Spirits.step(player, body, 1, false);
        double well = body.spirits;
        body.spirits = Balance.get().spirits().comfortCeiling();
        body.afflict(Condition.FOOD_POISONING);
        Spirits.step(player, body, 1, false);
        check(helper, Math.abs(well - body.spirits - Balance.get().spirits().illPerHour()) < 1e-6, "an hour of food poisoning took " + (well - body.spirits));
        check(helper, (body.spiritCauses & Spirits.Cause.ILL.bit()) != 0, "illness was not named among the causes");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tooColdToSleepWithoutTheBag(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        body.wetness = 0;
        body.effectiveC = -10;
        check(helper, Warmth.tooColdToSleep(player, body), "a survivor without a bag slept at -10 °C");
        player.getInventory().add(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("sleeping_bags", "brown_sleeping_bag")).getDefaultInstance());
        check(helper, Warmth.tooColdToSleep(player, body), "the Sleeping Bag on the bare ground kept out -10 °C");
        player.getInventory().add(new ItemStack(Things.SLEEPING_PAD.get()));
        check(helper, !Warmth.tooColdToSleep(player, body), "the Sleeping Bag on its Pad did not keep out -10 °C");
        body.effectiveC = -40;
        check(helper, Warmth.tooColdToSleep(player, body), "the Sleeping Bag kept out -40 °C");
        helper.succeed();
    }
    @GameTest(template = "empty")
    public static void icyWaterTakesTheCoreAtRealRates(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        body.coreC = Balance.get().warmth().coreC();
        body.swimming = true;
        body.waterC = 0;
        Warmth.core(body, 0.5);
        check(helper, Math.abs(body.coreC - (Balance.get().warmth().coreC() - Balance.get().warmth().immersionCPerHour() / 2)) < 0.01,
                "half an hour in water at 0 °C left the core at " + body.coreC + " °C");
        body.swimming = false;
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aSleepingBodyMakesLessHeat(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        body.clo = 8;
        body.asleep = false;
        double awake = Warmth.comfortLowC(body);
        body.asleep = true;
        double asleep = Warmth.comfortLowC(body);
        body.asleep = false;
        check(helper, asleep > awake + 1, "asleep, 8 clo kept the body warm down to " + asleep + " °C, as awake (" + awake + " °C)");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aTorchWeighsAQuarterKilo(GameTestHelper helper) {
        check(helper, Load.kg(new ItemStack(Items.TORCH)) == 0.25 && Load.kg(new ItemStack(Things.FUR_HAT.get())) == 0.25, "a torch or a fur hat weighs what a block or clothing weighs");
        helper.succeed();
    }
}
