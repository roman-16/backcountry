package io.github.roman16.backcountry;

import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.body.Afflictions;
import io.github.roman16.backcountry.body.Body;
import io.github.roman16.backcountry.body.Burn;
import io.github.roman16.backcountry.body.Calendar;
import io.github.roman16.backcountry.body.Condition;
import io.github.roman16.backcountry.body.Exertion;
import io.github.roman16.backcountry.body.Load;
import io.github.roman16.backcountry.body.Metabolism;
import io.github.roman16.backcountry.body.Nutrition;
import io.github.roman16.backcountry.body.Skill;
import io.github.roman16.backcountry.food.Rations;
import io.github.roman16.backcountry.gear.Water;
import io.github.roman16.backcountry.gear.WaterVesselItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Backcountry.MODID)
@PrefixGameTestTemplate(false)
public final class BodyTests {
    private static final double KCAL_PER_WATT_HOUR = 0.8598;
    private static final double STRIDE_BLOCKS = 0.2;
    private static final int STRIDES_A_KM = 5000;
    private static final double METRES_A_KM = 1000;
    private static final double SECONDS_AN_HOUR = 3600;
    private static final double WALK_HOURS = 1;
    private static final double CLOSE = 1;
    private static final int DEEP_LAYERS = 4;
    private static final double UPHILL_BLOCKS_A_STRIDE = 0.1;
    private static final double CARRIED_KG = 20;
    private static final double EATEN = 1024;
    private static final int HOURS_A_DAY = 24;
    private static final double HALF_LITRE = 0.5;
    private static final double SIP = 0.01;
    private static final double WATER_AT_BEDTIME = 2;
    private static final long NIGHT_HOURS = 11;
    private static final long TICKS_AN_HOUR = 1000;
    private static final int RATION_BREAD = 16;
    private static final int BITES = 64;
    private static final int CHEST_SLOTS = 27;

    private BodyTests() {}

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static double walkKilometre(ServerPlayer player, Body body, double risePerStride) {
        Vec3 from = player.position();
        Vec3 to = from.add(STRIDE_BLOCKS, risePerStride, 0);
        for (int stride = 0; stride < STRIDES_A_KM; stride++) {
            Exertion.stride(player, body, from, to);
        }
        body.burned[Burn.MOVING.ordinal()] = 0;
        body.burned[Burn.LOAD.ordinal()] = 0;
        Exertion.burn(player, body, WALK_HOURS, false, 0);
        return body.burned[Burn.MOVING.ordinal()];
    }

    private static double flatKilometre(Body body) {
        Balance.Walking walking = Balance.get().walking();
        double hours = METRES_A_KM / walking.walkMS() / SECONDS_AN_HOUR;
        return KCAL_PER_WATT_HOUR * walking.motionWPerKg() * walking.walkMS() * walking.walkMS() * hours * body.weightKg;
    }

    @GameTest(template = "empty")
    public static void aKilometreWalkedCostsWhatItCostsAWalker(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        double flat = walkKilometre(player, body, 0);
        check(helper, Math.abs(flat - flatKilometre(body)) < CLOSE, "a kilometre walked burned " + flat + " kcal above standing, not " + flatKilometre(body));
        double uphill = walkKilometre(player, body, UPHILL_BLOCKS_A_STRIDE);
        check(helper, uphill > 2 * flat, "a kilometre uphill burned " + uphill + " kcal against " + flat + " on the flat");
        Vec3 from = player.position();
        body.metresToday = 0;
        Exertion.stride(player, body, from, from.add(METRES_A_KM, 0, 0));
        check(helper, body.metresToday <= Balance.get().walking().sprintBlocksPerTick() + 1e-9, "a teleport counted " + body.metresToday + " m walked");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deepSnowCostsMoreAndSnowshoesLess(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, DEEP_LAYERS));
        double flat = flatKilometre(body);
        double snow = walkKilometre(player, body, 0);
        check(helper, snow > 4 * flat, "50 cm of snow burned " + snow + " kcal against " + flat + " on bare ground");
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Things.SNOWSHOES.get()));
        double shoes = walkKilometre(player, body, 0);
        check(helper, shoes < snow / 2 && shoes > flat, "snowshoes in 50 cm of snow burned " + shoes + " kcal against " + snow + " without them");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void loadAndDigestionBurnOnTop(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        body.loadKg = CARRIED_KG;
        walkKilometre(player, body, 0);
        double carried = body.burned[Burn.LOAD.ordinal()];
        double expected = flatKilometre(body) * CARRIED_KG / body.weightKg;
        check(helper, carried > expected, "carrying 20 kg for a kilometre burned " + carried + " kcal for the load, under " + expected);
        body.burned[Burn.DIGESTION.ordinal()] = 0;
        Exertion.burn(player, body, 0, false, EATEN);
        double digestion = body.burned[Burn.DIGESTION.ordinal()];
        check(helper, Math.abs(digestion - EATEN * Balance.get().body().thermicShare()) < CLOSE, "digesting 1,024 kcal burned " + digestion);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void practiceRaisesASkillThatDiesWithTheSurvivor(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        int first = Balance.get().skills().usesToLevel().getFirst().intValue();
        Skill.WOODCUTTING.use(player, first);
        check(helper, Skill.WOODCUTTING.level(body) == 2, first + " logs left Woodcutting at " + Skill.WOODCUTTING.level(body));
        check(helper, Math.abs(Skill.WOODCUTTING.effort(body) - (1 - Balance.get().skills().levelShare())) < 1e-9, "Woodcutting 2 works at " + Skill.WOODCUTTING.effort(body));
        int day = Calendar.day(helper.getLevel());
        body.reset(day, Calendar.year(day));
        check(helper, Skill.WOODCUTTING.level(body) == 1, "a new survivor chops at Woodcutting " + Skill.WOODCUTTING.level(body));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aColdCoreIsHypothermiaNotFrostbite(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Things.HIDE_HAT.get()));
        Body body = Metabolism.body(player);
        Balance.Conditions rules = Balance.get().conditions();
        body.coreC = rules.hypothermiaCoreC() - 1;
        Afflictions.advance(player, body, 1.0 / HOURS_A_DAY, 1);
        check(helper, body.has(Condition.HYPOTHERMIA) && !body.has(Condition.FROSTNIP), "a cold core gave " + body.conditions.keySet());
        body.coreC = rules.severeHypothermiaCoreC() - 1;
        Afflictions.advance(player, body, 1.0 / HOURS_A_DAY, 1);
        check(helper, body.has(Condition.SEVERE_HYPOTHERMIA) && !body.has(Condition.HYPOTHERMIA), "a core below 32 °C gave " + body.conditions.keySet());
        body.coreC = rules.hypothermiaCoreC() + 1;
        Afflictions.advance(player, body, 1.0 / HOURS_A_DAY, 1);
        check(helper, !body.has(Condition.SEVERE_HYPOTHERMIA) && !body.has(Condition.HYPOTHERMIA), "a warm core kept " + body.conditions.keySet());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void foodGivesItsWater(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        body.waterL = 0;
        ItemStack ribs = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("alexsmobs:cooked_moose_ribs")));
        double water = Nutrition.of(ribs).map(Nutrition::water).orElse(0.0);
        check(helper, water > HALF_LITRE, "cooked moose ribs hold " + water + " L of water");
        Metabolism.eat(player, ribs);
        check(helper, Math.abs(body.waterL - water) < SIP, "eating cooked moose ribs gave " + body.waterL + " L, not " + water);
        check(helper, Metabolism.tooFull(Balance.get().body().stomachKcal(), ribs), "a full stomach took more food");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aPackIsFullAtItsCapacity(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Inventory inventory = player.getInventory();
        double capacity = Balance.get().load().capacityKg();
        int logs = fill(inventory, new ItemStack(Items.SPRUCE_LOG));
        int fits = (int) Math.floor(capacity / Load.kg(new ItemStack(Items.SPRUCE_LOG)));
        check(helper, logs == fits && Load.kg(player) <= capacity, "a " + capacity + " kg pack took " + logs + " logs, " + Load.kg(player) + " kg");
        ItemStack two = new ItemStack(Items.SPRUCE_LOG, 2);
        inventory.removeItem(0, 1);
        check(helper, inventory.add(two) && two.getCount() == 1, "a pack with room for one log took " + (2 - two.getCount()) + " of two");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aShiftClickTakesWhatFits(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Inventory inventory = player.getInventory();
        double capacity = Balance.get().load().capacityKg();
        fill(inventory, new ItemStack(Items.SPRUCE_LOG));
        inventory.removeItem(0, 1);
        fill(inventory, new ItemStack(Things.SOFTWOOD.get()));
        check(helper, inventory.getFreeSlot() >= 0 && Load.kg(player) > capacity - Load.kg(new ItemStack(Items.SPRUCE_LOG)),
                "the pack has no empty slot or room for a log at " + Load.kg(player) + " kg");
        SimpleContainer chest = new SimpleContainer(CHEST_SLOTS);
        chest.setItem(0, new ItemStack(Items.SPRUCE_LOG, 2));
        ChestMenu menu = ChestMenu.threeRows(0, inventory, chest);
        check(helper, menu.quickMoveStack(player, 0).isEmpty() && chest.getItem(0).getCount() == 2,
                "a full pack with a part stack of logs took " + (2 - chest.getItem(0).getCount()) + " logs from a chest, " + Load.kg(player) + " kg");
        inventory.clearOrCountMatchingItems(stack -> stack.is(Things.SOFTWOOD.get()), -1, player.inventoryMenu.getCraftSlots());
        boolean tookOne = !menu.quickMoveStack(player, 0).isEmpty() && chest.getItem(0).getCount() == 1;
        check(helper, tookOne && menu.quickMoveStack(player, 0).isEmpty() && chest.getItem(0).getCount() == 1 && Load.kg(player) <= capacity,
                "a pack with room for one log left " + chest.getItem(0).getCount() + " of two in a chest at " + Load.kg(player) + " kg");
        helper.succeed();
    }

    private static int fill(Inventory inventory, ItemStack one) {
        int added = 0;
        while (added < inventory.getContainerSize() * one.getMaxStackSize() && inventory.add(one.copy())) {
            added++;
        }
        return added;
    }

    @GameTest(template = "empty")
    public static void aDrinkTakesWhatIsMissing(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        double need = Balance.get().water().needLDay();
        body.waterL = need - HALF_LITRE;
        ItemStack bottle = new ItemStack(Things.WATER_BOTTLE.get());
        bottle.set(Things.WATER.get(), Water.boiled((float) Balance.get().water().bottleL()));
        bottle.getItem().finishUsingItem(bottle, helper.getLevel(), player);
        double left = WaterVesselItem.water(bottle).litres();
        check(helper, Math.abs(body.waterL - need) < SIP && Math.abs(left - (Balance.get().water().bottleL() - HALF_LITRE)) < SIP,
                "one drink left the body at " + body.waterL + " L and the bottle at " + left + " L");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sleepHealsWhileTheWaterLasts(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        body.energy = 1;
        body.waterL = WATER_AT_BEDTIME;
        player.setHealth(player.getMaxHealth() / 2);
        Metabolism.step(player, body, NIGHT_HOURS * TICKS_AN_HOUR, true);
        check(helper, player.getHealth() > player.getMaxHealth() / 2, "a night slept with " + WATER_AT_BEDTIME + " L of water healed nothing, water now " + body.waterL);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theDawnRationFeedsTheNewDay(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        int today = Calendar.day(helper.getLevel());
        body.lastDay = today - 1;
        body.kcalEatenToday = EATEN;
        player.getInventory().add(new ItemStack(Things.PILOT_BREAD.get(), RATION_BREAD));
        double eaten = Rations.eat(player, EATEN, true);
        check(helper, body.lastDay == today && Math.abs(body.kcalEatenToday - eaten) < CLOSE, "the dawn ration counted " + body.kcalEatenToday + " kcal today after eating " + eaten);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void parasitesNameTheirFood(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        ItemStack beef = new ItemStack(Items.BEEF);
        for (int bite = 0; bite < BITES && !body.has(Condition.PARASITES); bite++) {
            body.stomachKcal = 0;
            Metabolism.eat(player, beef.copy());
        }
        Body.Affliction parasites = body.conditions.get(Condition.PARASITES);
        check(helper, parasites != null && parasites.from != null && parasites.from.getString().equals(beef.getHoverName().getString()),
                "parasites from raw beef came from " + (parasites == null ? "nothing" : parasites.from));
        helper.succeed();
    }
}
