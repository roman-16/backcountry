package io.github.roman16.backcountry;

import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.body.Body;
import io.github.roman16.backcountry.body.DeepSnow;
import io.github.roman16.backcountry.body.Metabolism;
import io.github.roman16.backcountry.body.Mosquitoes;
import io.github.roman16.backcountry.body.Rooms;
import io.github.roman16.backcountry.gear.Water;
import io.github.roman16.backcountry.guide.Chapter;
import io.github.roman16.backcountry.guide.Deed;
import io.github.roman16.backcountry.guide.FieldNotes;
import io.github.roman16.backcountry.guide.Guide;
import io.github.roman16.backcountry.guide.Step;
import io.github.roman16.backcountry.guide.Task;
import io.github.roman16.backcountry.hunt.Animal;
import io.github.roman16.backcountry.hunt.Arulaaq;
import io.github.roman16.backcountry.hunt.ArulaaqDays;
import io.github.roman16.backcountry.hunt.Bears;
import io.github.roman16.backcountry.hunt.CarcassBlock;
import io.github.roman16.backcountry.hunt.CarcassEntity;
import io.github.roman16.backcountry.hunt.CarcassItem;
import io.github.roman16.backcountry.hunt.Director;
import io.github.roman16.backcountry.hunt.Hunting;
import io.github.roman16.backcountry.hunt.TornBarkBlock;
import io.github.roman16.backcountry.hunt.Track;
import io.github.roman16.backcountry.hunt.TrackBlock;
import io.github.roman16.backcountry.hunt.TrackEntity;
import io.github.roman16.backcountry.hunt.Tracks;
import io.github.roman16.backcountry.hunt.Wolves;
import io.github.roman16.backcountry.hunt.Wound;
import io.github.roman16.backcountry.mixin.TargetTypeAccessor;
import io.github.roman16.backcountry.weather.Day;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Backcountry.MODID)
@PrefixGameTestTemplate(false)
public final class HuntTests {
    static final ResourceLocation MOOSE = ResourceLocation.fromNamespaceAndPath("alexsmobs", "moose");
    private static final int WATER_SETTLES = 20;
    private static final int ANIMALS = 16;
    private static final float ARROW_DAMAGE = 2;
    private static final int SCAVENGE_STEP = 40;
    private static final int LIGHT_TICKS = 8;
    private static final int ROLLED_DAYS = 256;
    private static final double SHARE_SLACK = 0.125;

    private static final float GRIZZLY_HEALTH = 55;
    private static final double GRIZZLY_SWIPE = 8;

    private HuntTests() {}

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static LivingEntity moose(GameTestHelper helper) {
        helper.setBlock(new BlockPos(3, 0, 3), Blocks.STONE);
        if (!(BuiltInRegistries.ENTITY_TYPE.get(MOOSE).spawn(helper.getLevel(), helper.absolutePos(new BlockPos(3, 1, 3)), MobSpawnType.EVENT) instanceof Mob moose)) {
            throw new IllegalStateException("no moose");
        }
        moose.setNoAi(true);
        return moose;
    }

    private static void shoot(GameTestHelper helper, ServerPlayer hunter, LivingEntity animal, double heightShare) {
        shoot(helper, hunter, animal, heightShare, false);
    }

    private static void shoot(GameTestHelper helper, ServerPlayer hunter, LivingEntity animal, double heightShare, boolean heavy) {
        animal.invulnerableTime = 0;
        Arrow arrow = new Arrow(helper.getLevel(), hunter, new ItemStack(Things.BROADHEAD_ARROW.get()), new ItemStack(Things.LIGHT_HUNTING_BOW.get()));
        arrow.setData(Things.HEAVY_ARROW, heavy);
        arrow.setPos(animal.getX() - 1, animal.getY() + animal.getBbHeight() * heightShare, animal.getZ());
        animal.hurt(helper.getLevel().damageSources().arrow(arrow, hunter), ARROW_DAMAGE);
    }

    private static Mob grizzly(GameTestHelper helper) {
        helper.setBlock(new BlockPos(3, 0, 3), Blocks.STONE);
        if (!(BuiltInRegistries.ENTITY_TYPE.get(Bears.GRIZZLY).spawn(helper.getLevel(), helper.absolutePos(new BlockPos(3, 1, 3)), MobSpawnType.EVENT) instanceof Mob bear)) {
            throw new IllegalStateException("no grizzly");
        }
        bear.setNoAi(true);
        return bear;
    }

    @GameTest(template = "empty")
    public static void theArulaaqVanishesWhenHit(GameTestHelper helper) {
        Entity figure = helper.spawn(arulaaq(), new BlockPos(3, 1, 3));
        check(helper, figure.hasData(Things.VISIT), "the Arula'aq came without its visit");
        figure.hurt(helper.getLevel().damageSources().generic(), 1);
        check(helper, figure.isRemoved(), "the Arula'aq stayed when hit");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aSecondArulaaqTeachesThatItWalksUpright(GameTestHelper helper) {
        ServerPlayer survivor = BackcountryTests.survivor(helper);
        Entity first = helper.spawn(arulaaq(), new BlockPos(3, 1, 3));
        FieldNotes.studied(survivor, first.getId());
        check(helper, Arulaaq.knows(survivor), "watching the Arula'aq did not note it");
        FieldNotes.studied(survivor, first.getId());
        Step upright = Task.STUDY_ARULAAQ.steps().getFirst();
        check(helper, !Guide.get(helper.getLevel().getServer()).view(survivor).done(Task.STUDY_ARULAAQ, upright), "watching the same Arula'aq again taught that it walks upright");
        first.discard();
        Entity second = helper.spawn(arulaaq(), new BlockPos(3, 1, 3));
        FieldNotes.studied(survivor, second.getId());
        check(helper, Guide.get(helper.getLevel().getServer()).view(survivor).done(Task.STUDY_ARULAAQ, upright), "a second Arula'aq did not teach that it walks upright");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theArulaaqStandsOnlyOnFirmGround(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.GRASS_BLOCK);
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.WATER);
        helper.setBlock(new BlockPos(5, 1, 5), Blocks.POWDER_SNOW);
        check(helper, Arulaaq.firm(level, helper.absolutePos(new BlockPos(1, 2, 1))), "the Arula'aq would not stand on grass");
        check(helper, !Arulaaq.firm(level, helper.absolutePos(new BlockPos(3, 2, 3))), "the Arula'aq would stand on water");
        check(helper, !Arulaaq.firm(level, helper.absolutePos(new BlockPos(5, 1, 5))), "the Arula'aq would stand in powder snow");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theArulaaqKnocksAloud(GameTestHelper helper) {
        check(helper, BuiltInRegistries.SOUND_EVENT.containsKey(Arulaaq.KNOCK), "the Arula'aq's knock has no sound");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theFirstSignOpensTheChapter(GameTestHelper helper) {
        ServerPlayer survivor = BackcountryTests.survivor(helper);
        check(helper, !Guide.get(helper.getLevel().getServer()).view(survivor).started(Chapter.ARULAAQ), "the Arula'aq's chapter was open before any sign");
        Guide.did(survivor, Deed.HEARD_KNOCK);
        check(helper, Guide.get(helper.getLevel().getServer()).view(survivor).started(Chapter.ARULAAQ), "hearing its knock did not open the Arula'aq's chapter");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void clayAndWaterCastItsPrint(GameTestHelper helper) {
        ServerPlayer survivor = BackcountryTests.survivor(helper);
        helper.setBlock(new BlockPos(2, 0, 2), Blocks.DIRT);
        BlockPos print = helper.absolutePos(new BlockPos(2, 1, 2));
        helper.getLevel().setBlockAndUpdate(print, Things.TRACKS.get().defaultBlockState().setValue(TrackBlock.KIND, Track.ARULAAQ));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(print), Direction.UP, print, false);
        survivor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CLAY_BALL));
        NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(survivor, InteractionHand.MAIN_HAND, print, hit));
        check(helper, survivor.getInventory().countItem(Things.PRINT_CAST.get()) == 0, "clay pressed into a print without water made a cast");
        ItemStack bottle = new ItemStack(Things.WATER_BOTTLE.get());
        bottle.set(Things.WATER.get(), Water.boiled((float) Balance.get().water().bottleL()));
        survivor.getInventory().setItem(1, bottle);
        NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(survivor, InteractionHand.MAIN_HAND, print, hit));
        check(helper, survivor.getInventory().countItem(Things.PRINT_CAST.get()) == 1, "clay and water pressed into its print made no cast");
        check(helper, survivor.getInventory().countItem(Items.CLAY_BALL) == 0, "the clay was not used");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tornBarkGivesItsHairOnce(GameTestHelper helper) {
        ServerPlayer survivor = BackcountryTests.survivor(helper);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.SPRUCE_LOG);
        BlockPos torn = helper.absolutePos(new BlockPos(2, 1, 1));
        helper.getLevel().setBlockAndUpdate(torn, Things.TORN_BARK.get().defaultBlockState().setValue(TornBarkBlock.FACING, Direction.NORTH));
        ItemStack knife = new ItemStack(Things.BELT_KNIFE.get());
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(torn), Direction.NORTH, torn, false);
        for (int cut = 0; cut < 2; cut++) {
            helper.getLevel().getBlockState(torn).useItemOn(knife, helper.getLevel(), survivor, InteractionHand.MAIN_HAND, hit);
        }
        check(helper, survivor.getInventory().countItem(Things.LONG_DARK_HAIR.get()) == 1, "the torn bark gave " + survivor.getInventory().countItem(Things.LONG_DARK_HAIR.get()) + " hairs");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aBrushBlindHidesASneakingSurvivor(GameTestHelper helper) {
        ServerPlayer survivor = BackcountryTests.survivor(helper);
        BlockPos blind = new BlockPos(2, 1, 1);
        helper.setBlock(blind, Things.BRUSH_BLIND.get().defaultBlockState());
        survivor.setPose(Pose.CROUCHING);
        check(helper, Arulaaq.hidden(survivor), "a survivor sneaking beside a Brush Blind was not hidden");
        double top = helper.getBlockState(blind).getShape(helper.getLevel(), helper.absolutePos(blind)).max(Direction.Axis.Y);
        check(helper, survivor.getEyeHeight(Pose.CROUCHING) > top, "a sneaking survivor's eyes are below the Brush Blind's top, " + top + " blocks up");
        survivor.setPose(Pose.STANDING);
        check(helper, !Arulaaq.hidden(survivor), "a survivor standing beside a Brush Blind was hidden");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aDueSignWaitsForSomeoneToMeetIt(GameTestHelper helper) {
        for (int x = 1; x <= 5; x++) {
            for (int y = 0; y <= 3; y++) {
                for (int z = 1; z <= 5; z++) {
                    boolean shell = x == 1 || x == 5 || y == 0 || y == 3 || z == 1 || z == 5;
                    helper.setBlock(new BlockPos(x, y, z), shell ? Blocks.SPRUCE_PLANKS : Blocks.AIR);
                }
            }
        }
        ServerPlayer survivor = BackcountryTests.survivor(helper);
        Vec3 inside = helper.absoluteVec(new Vec3(3.5, 1, 3.5));
        survivor.moveTo(inside.x, inside.y, inside.z, 0, 0);
        helper.runAfterDelay(LIGHT_TICKS, () -> {
            ServerLevel level = helper.getLevel();
            check(helper, !Arulaaq.meet(level, arulaaq(), List.of(survivor), false), "a sign by daylight came to a survivor shut in a cabin");
            Vec3 outside = helper.absoluteVec(new Vec3(7.5, 1, 7.5));
            survivor.moveTo(outside.x, outside.y, outside.z, 0, 0);
            survivor.startSleeping(survivor.blockPosition());
            check(helper, !Arulaaq.meet(level, arulaaq(), List.of(survivor), true), "a sign in the dark came to a survivor asleep");
            survivor.stopSleeping();
            check(helper, Arulaaq.meet(level, arulaaq(), List.of(survivor), true), "a sign in the dark found no one awake to hear it");
            check(helper, Guide.get(level.getServer()).view(survivor).started(Chapter.ARULAAQ), "the sign in the dark was not heard");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theDaysSignIsRolledOnceADay(GameTestHelper helper) {
        RandomSource random = RandomSource.create(1);
        ArulaaqDays days = new ArulaaqDays();
        Arulaaq.roll(days, 5, random);
        double due = days.dueHours();
        boolean waiting = days.waiting();
        Arulaaq.roll(days, 5, random);
        check(helper, days.day() == 5 && days.dueHours() == due && days.waiting() == waiting, "a second check on the same day rolled again");
        int signs = 0;
        for (int day = 6; day < 6 + ROLLED_DAYS; day++) {
            Arulaaq.roll(days, day, random);
            signs += days.waiting() ? 1 : 0;
            days.met();
        }
        double share = signs / (double) ROLLED_DAYS;
        check(helper, Math.abs(share - Balance.get().arulaaq().signShare()) < SHARE_SLACK, "a sign came on " + Math.round(share * 100) + "% of days");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aLuredOneLeavesAtSunrise(GameTestHelper helper) {
        Arulaaq.Visit lured = new Arulaaq.Visit(Arulaaq.Reason.BAIT, Arulaaq.UNTIL_SUNRISE);
        check(helper, Arulaaq.dawn(lured, true, 100) == lured, "a lured one left in the dark");
        check(helper, Arulaaq.dawn(lured, false, 100).leaveAt() == 100, "a lured one stayed past sunrise");
        Arulaaq.Visit glimpse = new Arulaaq.Visit(Arulaaq.Reason.SIGN, 50);
        check(helper, Arulaaq.dawn(glimpse, false, 100) == glimpse, "sunrise moved a glimpse's own hours");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mosquitoesKeepOutOfAClosedRoomAndAFire(GameTestHelper helper) {
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.WATER);
        helper.setBlock(new BlockPos(4, 1, 3), Blocks.WATER);
        ServerPlayer survivor = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(survivor);
        body.fire = false;
        body.room = Rooms.Kind.OPEN;
        check(helper, Mosquitoes.near(survivor, body), "mosquitoes missed a survivor beside water");
        body.room = Rooms.Kind.CABIN;
        check(helper, !Mosquitoes.near(survivor, body), "mosquitoes reached a survivor in a closed cabin");
        body.room = Rooms.Kind.OPEN;
        body.fire = true;
        check(helper, !Mosquitoes.near(survivor, body), "mosquitoes stayed by a fire");
        helper.succeed();
    }

    private static EntityType<?> arulaaq() {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(Arulaaq.TYPE).orElseThrow(() -> new IllegalStateException("Critters n' Crawlers has no Sasquatch to be the Arula'aq"));
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void aGrizzlyTakesThreeChestArrows(GameTestHelper helper) {
        Mob bear = grizzly(helper);
        ServerPlayer hunter = BackcountryTests.survivor(helper);
        check(helper, bear.getMaxHealth() >= 4 * GRIZZLY_HEALTH, "the grizzly has its mod's health, " + bear.getMaxHealth());
        shoot(helper, hunter, bear, 0.6);
        shoot(helper, hunter, bear, 0.6);
        check(helper, bear.isAlive() && bear.getData(Things.WOUND).bleeding(), "two chest arrows did not leave the grizzly alive and bleeding");
        check(helper, bear.getTarget() == hunter, "the shot grizzly does not go for its hunter");
        shoot(helper, hunter, bear, 0.6);
        helper.runAfterDelay(2, () -> {
            check(helper, !bear.isAlive(), "a third chest arrow left the grizzly alive");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aGrizzlySwipeTakesTwoHearts(GameTestHelper helper) {
        Mob bear = grizzly(helper);
        check(helper, bear.getAttributeValue(Attributes.ATTACK_DAMAGE) == GRIZZLY_SWIPE / 2, "a grizzly swipe does " + bear.getAttributeValue(Attributes.ATTACK_DAMAGE));
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void twoHeavyChestArrowsDropAGrizzly(GameTestHelper helper) {
        Mob bear = grizzly(helper);
        ServerPlayer hunter = BackcountryTests.survivor(helper);
        shoot(helper, hunter, bear, 0.6, true);
        shoot(helper, hunter, bear, 0.6, true);
        helper.runAfterDelay(2, () -> {
            check(helper, !bear.isAlive(), "two heavy chest arrows left the grizzly alive");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void anAxeOnlyAngersAGrizzly(GameTestHelper helper) {
        Mob bear = grizzly(helper);
        ServerPlayer hunter = BackcountryTests.survivor(helper);
        bear.hurt(helper.getLevel().damageSources().playerAttack(hunter), ARROW_DAMAGE);
        check(helper, bear.isAlive() && !bear.getData(Things.WOUND).bleeding(), "an axe blow set the grizzly bleeding out");
        check(helper, bear.getTarget() == hunter, "the struck grizzly does not go for whoever hit it");
        helper.succeed();
    }

    private static Optional<CarcassEntity> carcass(GameTestHelper helper) {
        for (BlockPos near : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(1, 1, 1)), helper.absolutePos(new BlockPos(6, 4, 6)))) {
            if (helper.getLevel().getBlockEntity(near) instanceof CarcassEntity carcass) {
                return Optional.of(carcass);
            }
        }
        return Optional.empty();
    }

    @GameTest(template = "empty")
    public static void theDirectorKnowsItsAnimals(GameTestHelper helper) {
        check(helper, BuiltInRegistries.ENTITY_TYPE.getDataMap(Things.ANIMAL).size() >= ANIMALS, "the director knows too few animals");
        Animal moose = Animal.of(BuiltInRegistries.ENTITY_TYPE.get(MOOSE)).orElseThrow();
        check(helper, moose.kg() > Balance.get().hunting().organKg() && !moose.cuts().isEmpty(), "the moose has no weight or cuts");
        check(helper, Animal.of(EntityType.ZOMBIE).isEmpty(), "zombies are on the list");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void aChestShotKillsAMoose(GameTestHelper helper) {
        LivingEntity moose = moose(helper);
        ServerPlayer hunter = BackcountryTests.survivor(helper);
        shoot(helper, hunter, moose, 0.6);
        helper.runAfterDelay(2, () -> {
            check(helper, !moose.isAlive(), "a chest shot left the moose alive");
            check(helper, carcass(helper).isPresent(), "the moose left no carcass");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 80)
    public static void aLowShotWoundsAndBleedsOut(GameTestHelper helper) {
        LivingEntity moose = moose(helper);
        ServerPlayer hunter = BackcountryTests.survivor(helper);
        shoot(helper, hunter, moose, 0.1);
        check(helper, moose.isAlive() && moose.getData(Things.WOUND).bleeding(), "a low shot did not wound the moose");
        moose.setData(Things.WOUND, new Wound(helper.getLevel().getGameTime(), Optional.of(hunter.getUUID()), List.of(), 0));
        helper.runAfterDelay(40, () -> {
            check(helper, !moose.isAlive(), "the wounded moose never bled out");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aCarcassIsDressedWithAKnife(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, Things.CARCASS.get().defaultBlockState());
        BlockPos at = helper.absolutePos(pos);
        CarcassEntity carcass = (CarcassEntity) helper.getLevel().getBlockEntity(at);
        carcass.hold(BuiltInRegistries.ENTITY_TYPE.get(MOOSE), List.of(new ItemStack(Things.BROADHEAD_ARROW.get())), 0);
        ServerPlayer player = BackcountryTests.survivor(helper);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false);
        ItemStack stick = new ItemStack(Items.STICK);
        helper.getLevel().getBlockState(at).useItemOn(stick, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        check(helper, helper.getBlockState(pos).is(Things.CARCASS.get()), "a stick dressed the carcass");
        ItemStack knife = new ItemStack(Things.KNIFE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, knife);
        int clicks = CarcassBlock.clicks(carcass, Metabolism.body(player));
        for (int click = 0; click < clicks; click++) {
            helper.getLevel().getBlockState(at).useItemOn(knife, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        }
        check(helper, helper.getBlockState(pos).isAir(), "the carcass outlasted " + clicks + " clicks of the knife");
        List<ItemEntity> cuts = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(2));
        check(helper, cuts.stream().anyMatch(item -> BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).getPath().equals("moose_ribs")), "the moose gave no meat");
        check(helper, cuts.stream().anyMatch(item -> item.getItem().is(Things.HEART.get())), "the moose gave no heart");
        check(helper, cuts.stream().anyMatch(item -> item.getItem().is(Things.BROADHEAD_ARROW.get())), "the embedded arrow stayed in");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aSmallCarcassIsCarried(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, Things.CARCASS.get().defaultBlockState());
        BlockPos at = helper.absolutePos(pos);
        ((CarcassEntity) helper.getLevel().getBlockEntity(at)).hold(EntityType.RABBIT, List.of(), 0);
        ServerPlayer player = BackcountryTests.survivor(helper);
        player.setShiftKeyDown(true);
        helper.getLevel().getBlockState(at).useWithoutItem(helper.getLevel(), player, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        ItemStack carried = player.getMainHandItem();
        check(helper, carried.is(Things.CARCASS_ITEM.get()) && CarcassItem.animal(carried) == EntityType.RABBIT, "the hare was not carried: " + carried);
        check(helper, helper.getBlockState(pos).isAir(), "the carried carcass stayed on the ground");
        BlockPos ground = at.east(2);
        helper.getLevel().setBlockAndUpdate(ground.below(), Blocks.STONE.defaultBlockState());
        carried.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ground.below()), Direction.UP, ground.below(), false)));
        check(helper, helper.getLevel().getBlockState(ground).is(Things.CARCASS.get()), "the carcass was not set down");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void strengthFollowsWeightAndEnergy(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        body.energy = 1;
        check(helper, Hunting.strength(player) >= 1, "a rested survivor of BMI " + body.bmi() + " was weak");
        body.energy = 0;
        check(helper, Hunting.strength(player) <= 0, "an exhausted survivor had strength");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void peltsBecomeHides(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CraftingInput scraping = CraftingInput.of(2, 1, List.of(new ItemStack(Things.PELT.get()), new ItemStack(Things.KNIFE.get())));
        ItemStack scraped = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, scraping, level).orElseThrow().value().assemble(scraping, level.registryAccess());
        check(helper, scraped.is(Things.SCRAPED_HIDE.get()), "a scraped pelt became " + scraped);
        CraftingInput curing = CraftingInput.of(2, 1, List.of(scraped, new ItemStack(Things.RENDERED_FAT.get())));
        ItemStack cured = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, curing, level).orElseThrow().value().assemble(curing, level.registryAccess());
        check(helper, cured.is(Things.CURED_HIDE.get()), "a cured hide came out as " + cured);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deepSnowNeedsSnowshoes(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos.below(), Blocks.SNOW_BLOCK);
        check(helper, DeepSnow.deep(helper.getLevel(), helper.absolutePos(pos)), "a snow block underfoot was not deep snow");
        helper.setBlock(pos.below(), Blocks.STONE);
        check(helper, !DeepSnow.deep(helper.getLevel(), helper.absolutePos(pos)), "bare stone was deep snow");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wolvesNeverHuntSurvivors(GameTestHelper helper) {
        helper.setBlock(new BlockPos(3, 0, 3), Blocks.STONE);
        if (!(BuiltInRegistries.ENTITY_TYPE.get(Wolves.TIMBER_WOLF).spawn(helper.getLevel(), helper.absolutePos(new BlockPos(3, 1, 3)), MobSpawnType.EVENT) instanceof Mob wolf)) {
            throw new IllegalStateException("no timber wolf");
        }
        boolean hunts = wolf.targetSelector.getAvailableGoals().stream().anyMatch(goal -> goal.getGoal() instanceof NearestAttackableTargetGoal<?> hunt
                && Player.class.isAssignableFrom(((TargetTypeAccessor) hunt).backcountry$targetType()));
        boolean keepsOff = wolf.goalSelector.getAvailableGoals().stream().anyMatch(goal -> goal.getGoal() instanceof AvoidEntityGoal<?>);
        wolf.discard();
        check(helper, !hunts && keepsOff, "a timber wolf hunts survivors (" + hunts + ") or keeps no distance (" + !keepsOff + ")");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bigGameLeavesSignThatFades(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(new BlockPos(2, 0, 2), Blocks.MUD);
        helper.setBlock(new BlockPos(4, 0, 2), Blocks.GRASS_BLOCK);
        helper.setBlock(new BlockPos(2, 0, 4), Blocks.STONE);
        helper.setBlock(new BlockPos(2, 1, 4), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 3));
        long now = level.getDayTime();
        Tracks.mark(level, helper.absolutePos(new BlockPos(2, 1, 2)), Track.MOOSE, Direction.NORTH, now, false);
        Tracks.mark(level, helper.absolutePos(new BlockPos(4, 1, 2)), Track.MOOSE, Direction.NORTH, now, false);
        Tracks.mark(level, helper.absolutePos(new BlockPos(2, 1, 4)), Track.HARE, Direction.NORTH, now, false);
        check(helper, helper.getBlockState(new BlockPos(2, 1, 2)).is(Things.TRACKS.get()), "a moose left no print in mud");
        check(helper, helper.getBlockState(new BlockPos(4, 1, 2)).isAir(), "a moose printed on grass");
        BlockState hare = helper.getBlockState(new BlockPos(2, 1, 4));
        check(helper, hare.is(Things.TRACKS.get()) && hare.getValue(TrackBlock.SNOW) == 3, "a hare's print in snow is " + hare);
        Tracks.mark(level, helper.absolutePos(new BlockPos(2, 1, 2)), Track.MOOSE, Direction.NORTH, now, true);
        check(helper, helper.getBlockState(new BlockPos(2, 1, 2)).is(Things.DROPPINGS.get()), "the moose dropped nothing");
        if (!(level.getBlockEntity(helper.absolutePos(new BlockPos(2, 1, 4))) instanceof TrackEntity print)) {
            throw new IllegalStateException("the print has no block entity");
        }
        check(helper, Tracks.Age.of(print.age()) == Tracks.Age.FRESH, "a print just laid reads " + Tracks.Age.of(print.age()));
        print.laid(now - (long) (Balance.get().tracking().signDays() * 24000));
        Tracks.weather(level, helper.absolutePos(new BlockPos(2, 1, 4)), hare);
        BlockState after = helper.getBlockState(new BlockPos(2, 1, 4));
        check(helper, after.is(Blocks.SNOW) && after.getValue(SnowLayerBlock.LAYERS) == 3, "a faded print in snow left " + after);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scentCarriesDownwind(GameTestHelper helper) {
        Day northerly = new Day(1, 0, 0, 20, 0, Day.DRY, 0, 0, false);
        Day calm = new Day(1, 0, 0, 0, 0, Day.DRY, 0, 0, false);
        Vec3 survivor = Vec3.ZERO;
        check(helper, Tracks.carries(northerly, survivor, new Vec3(0, 0, 48)), "a moose downwind did not smell the survivor");
        check(helper, !Tracks.carries(northerly, survivor, new Vec3(0, 0, -48)), "a moose upwind smelled the survivor");
        check(helper, !Tracks.carries(northerly, survivor, new Vec3(0, 0, 96)), "the scent carried past its reach");
        check(helper, Tracks.carries(calm, survivor, new Vec3(8, 0, 0)) && !Tracks.carries(calm, survivor, new Vec3(32, 0, 0)), "calm air carried the scent wrong");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scavengersTakeAnUndressedCarcass(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, Things.CARCASS.get().defaultBlockState());
        CarcassEntity carcass = (CarcassEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        carcass.hold(EntityType.RABBIT, List.of(), 0);
        check(helper, carcass.ticksLeft() > 0, "a fresh carcass was already scavenged");
        carcass.hold(EntityType.RABBIT, List.of(), (long) (Balance.get().hunting().scavengedDays() * 24000));
        ItemStack carried = carcass.item();
        check(helper, carried.getOrDefault(Things.LAIN.get(), 0L) >= (long) (Balance.get().hunting().scavengedDays() * 24000), "a carried carcass forgot how long it lay");
        helper.runAfterDelay(SCAVENGE_STEP, () -> {
            check(helper, helper.getBlockState(pos).isAir(), "an old carcass was never scavenged");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aWolfGivesItsShareOfMeat(GameTestHelper helper) {
        Animal wolf = Animal.of(BuiltInRegistries.ENTITY_TYPE.get(Wolves.TIMBER_WOLF)).orElseThrow();
        int pieces = wolf.cuts().stream().filter(cut -> cut.item() == BuiltInRegistries.ITEM.get(ResourceLocation.parse("cnc:raw_game"))).mapToInt(Animal.Cut::count).sum();
        check(helper, pieces == 12, "a timber wolf gives " + pieces + " pieces of Raw Game");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 40)
    public static void anAnimalWithNoCutsLeavesNoCarcass(GameTestHelper helper) {
        LivingEntity otter = (LivingEntity) helper.spawn(BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath("animalgarden_seaotter", "seaotter")),
                new BlockPos(3, 1, 3));
        otter.hurt(helper.getLevel().damageSources().generic(), Float.MAX_VALUE);
        helper.runAfterDelay(2, () -> {
            check(helper, !otter.isAlive(), "the sea otter lived");
            check(helper, carcass(helper).isEmpty(), "a sea otter left a carcass");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 60)
    public static void aCarcassFloatsUpFromTheWater(GameTestHelper helper) {
        for (BlockPos pool : BlockPos.betweenClosed(new BlockPos(2, 1, 2), new BlockPos(4, 3, 4))) {
            helper.setBlock(pool, Blocks.WATER.defaultBlockState());
        }
        LivingEntity beaver = (LivingEntity) helper.spawn(BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath("cnc", "beaver")), new BlockPos(3, 1, 3));
        beaver.hurt(helper.getLevel().damageSources().generic(), Float.MAX_VALUE);
        helper.runAfterDelay(WATER_SETTLES, () -> {
            Optional<CarcassEntity> carcass = carcass(helper);
            int surface = helper.absolutePos(new BlockPos(3, 3, 3)).getY();
            check(helper, carcass.isPresent() && carcass.get().getBlockPos().getY() == surface,
                    "a beaver killed under water left its carcass at " + carcass.map(found -> found.getBlockPos().toShortString()).orElse("nowhere"));
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void stoatsWearTheSeason(GameTestHelper helper) {
        Entity stoat = helper.spawn(BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath("clutterbestiary", "stoat")), new BlockPos(3, 1, 3));
        Director.coat(helper.getLevel(), stoat);
        String coat = stoat.saveWithoutId(new CompoundTag()).getString("Variant");
        String expected = "clutterbestiary:" + (Hunting.white(helper.getLevel()) ? "winter" : "summer");
        check(helper, coat.equals(expected), "a stoat wore " + coat + " where the season calls for " + expected);
        Entity otter = helper.spawn(BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath("animalgarden_seaotter", "seaotter")), new BlockPos(5, 1, 5));
        Director.coat(helper.getLevel(), otter);
        check(helper, otter.saveWithoutId(new CompoundTag()).getInt("FurColor") == 0, "a sea otter wore a coat but the usual brown");
        helper.succeed();
    }
}
