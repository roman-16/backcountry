package io.github.roman16.backcountry;

import io.github.roman16.backcountry.body.Body;
import io.github.roman16.backcountry.body.Condition;
import io.github.roman16.backcountry.body.Exertion;
import io.github.roman16.backcountry.body.Load;
import io.github.roman16.backcountry.body.Metabolism;
import io.github.roman16.backcountry.body.Skill;
import io.github.roman16.backcountry.gear.Handwork;
import io.github.roman16.backcountry.gear.Unfinished;
import io.github.roman16.backcountry.gear.Worn;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Backcountry.MODID)
@PrefixGameTestTemplate(false)
public final class HandworkTests {
    private static final int LAMP_LIGHT = 13;
    private static final double CLOSE = 1e-6;
    private static final int HALF_AN_HOUR = 500;

    private HandworkTests() {}

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static ItemStack unfinished(Item made) {
        return Handwork.unfinished(new ItemStack(made));
    }

    private static ItemStack crafted(ServerPlayer player, ItemStack... grid) {
        InventoryMenu menu = player.inventoryMenu;
        for (int slot = 0; slot < grid.length; slot++) {
            menu.getSlot(InventoryMenu.CRAFT_SLOT_START + slot).set(grid[slot]);
        }
        ItemStack result = menu.getSlot(InventoryMenu.RESULT_SLOT).getItem().copy();
        for (int slot = 0; slot < grid.length; slot++) {
            menu.getSlot(InventoryMenu.CRAFT_SLOT_START + slot).set(ItemStack.EMPTY);
        }
        return result;
    }

    @GameTest(template = "empty")
    public static void bigCraftsComeOutUnfinished(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        ItemStack mittens = crafted(player, new ItemStack(Things.CURED_HIDE.get()), new ItemStack(Things.FOX_PELT.get()));
        Unfinished work = mittens.get(Things.UNFINISHED.get());
        check(helper, work != null && work.made().is(Things.FUR_MITTENS.get()) && work.done() == 0, "a cured hide and a fox pelt came out as " + mittens);
        ItemStack fibre = new ItemStack(Things.PLANT_FIBRE.get());
        ItemStack cordage = crafted(player, fibre.copy(), fibre.copy(), fibre.copy(), fibre.copy());
        check(helper, cordage.is(Things.CORDAGE.get()), "four plant fibre came out as " + cordage);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void workFinishesIntoTheMadeItemAndBurnsItsKind(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        ItemStack work = unfinished(Things.HIDE_HAT.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, work);
        double before = body.workKcal;
        boolean finished = Handwork.work(player, work, HALF_AN_HOUR);
        double half = HALF_AN_HOUR / Exertion.TICKS_AN_HOUR;
        double burned = body.workKcal - before;
        double sewing = Exertion.activityKcal(Balance.get().met().get("sew"), body.weightKg, half);
        check(helper, !finished && Math.abs(work.get(Things.UNFINISHED.get()).share() - half) < CLOSE, "half an hour's sewing left the hat at " + work);
        check(helper, Math.abs(burned - sewing) < CLOSE, "half an hour's sewing burned " + burned + " kcal, not " + sewing);
        Handwork.work(player, work, HALF_AN_HOUR);
        check(helper, player.getMainHandItem().is(Things.HIDE_HAT.get()), "an hour's sewing left " + player.getMainHandItem() + " in hand");
        check(helper, body.skills.getOrDefault(Skill.HANDCRAFT, 0) == 1, "an hour of work counted " + body.skills.get(Skill.HANDCRAFT) + " Handcraft uses");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void numbHandsWorkAtHalfSpeed(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        double warm = Handwork.speed(player);
        Metabolism.body(player).afflict(Condition.NUMB_HANDS);
        check(helper, Math.abs(Handwork.speed(player) - warm / 2) < CLOSE, "numb hands work at " + Handwork.speed(player) + " of " + warm);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void movingStopsTheWork(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, unfinished(Things.SNOWSHOES.get()));
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
        Handwork.clicked(player);
        check(helper, Handwork.working(player), "a survivor with a torch in hand did not start working");
        Handwork.step(player);
        check(helper, Handwork.working(player), "standing still stopped the work");
        Vec3 at = player.position();
        player.moveTo(at.x + 1, at.y, at.z);
        Handwork.step(player);
        check(helper, !Handwork.working(player), "walking off left the survivor working");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aBlackoutStopsTheWork(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, unfinished(Things.SNOWSHOES.get()));
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
        Handwork.clicked(player);
        Metabolism.body(player).blackoutTicks = 1;
        Handwork.step(player);
        check(helper, !Handwork.working(player), "a blackout left the survivor working");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void darknessStopsTheWork(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        for (int x = 0; x <= 2; x++) {
            for (int y = 0; y <= 3; y++) {
                for (int z = 0; z <= 2; z++) {
                    if (x != 1 || z != 1 || y == 0 || y == 3) {
                        helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                    }
                }
            }
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, unfinished(Things.SNOWSHOES.get()));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(!Handwork.lit(player), "a sealed stone box is still light"))
                .thenExecute(() -> {
                    Handwork.clicked(player);
                    helper.assertFalse(Handwork.working(player), "work started in the dark");
                    player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
                })
                .thenExecute(() -> {
                    Handwork.clicked(player);
                    helper.assertTrue(Handwork.working(player), "a torch in hand gave no light to work by");
                    player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                    Worn.HEADLAMP.set(player, new ItemStack(Things.HEADLAMP.get()));
                    Handwork.step(player);
                    helper.assertTrue(Handwork.working(player), "a charged Headlamp gave no light to work by");
                    Worn.HEADLAMP.set(player, ItemStack.EMPTY);
                    Handwork.step(player);
                    helper.assertFalse(Handwork.working(player), "the work went on in the dark");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void lightEightIsEnoughToWorkBy(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        for (int x = 0; x <= 7; x++) {
            for (int y = 0; y <= 3; y++) {
                for (int z = 0; z <= 2; z++) {
                    if (z != 1 || y == 0 || y == 3 || x == 0 || x == 7) {
                        helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                    }
                }
            }
        }
        BlockPos lamp = new BlockPos(6, 2, 1);
        helper.setBlock(lamp, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, LAMP_LIGHT));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(Handwork.lit(player), "light 8 was too dark to work by"))
                .thenExecute(() -> helper.setBlock(lamp, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, LAMP_LIGHT - 1)))
                .thenWaitUntil(() -> helper.assertFalse(Handwork.lit(player), "light 7 was light enough to work by"))
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void unfinishedWorkWeighsWhatItMakes(GameTestHelper helper) {
        ItemStack parka = new ItemStack(Things.FUR_PARKA.get());
        check(helper, Load.kg(Handwork.unfinished(parka)) == Load.kg(parka), "an unfinished Fur Parka weighs " + Load.kg(Handwork.unfinished(parka)) + " kg");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void creativeWorkCostsNothing(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        player.setGameMode(GameType.CREATIVE);
        Body body = Metabolism.body(player);
        double before = body.workKcal;
        ItemStack work = unfinished(Things.HIDE_MITTENS.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, work);
        Handwork.work(player, work, (int) Exertion.TICKS_AN_HOUR);
        check(helper, player.getMainHandItem().is(Things.HIDE_MITTENS.get()), "an hour's sewing in creative left " + player.getMainHandItem());
        check(helper, body.workKcal == before && body.handworkHours == 0, "sewing in creative burned " + body.workKcal + " kcal and counted " + body.handworkHours + " hours");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyWorkNamesACraft(GameTestHelper helper) {
        List<CraftingRecipe> recipes = helper.getLevel().getServer().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream()
                .map(holder -> holder.value()).toList();
        List<String> wrong = new ArrayList<>();
        for (Handwork.Kind kind : Handwork.Kind.values()) {
            for (Map.Entry<String, Double> craft : kind.crafts().entrySet()) {
                Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(craft.getKey()));
                if (item == Items.AIR || recipes.stream().noneMatch(recipe -> recipe.getResultItem(helper.getLevel().registryAccess()).is(item))) {
                    wrong.add(craft.getKey());
                }
            }
        }
        check(helper, wrong.isEmpty(), "balance.toml [work] names what no recipe makes: " + String.join(", ", wrong));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void twoWornToolsMakeNoNewOne(GameTestHelper helper) {
        boolean repairs = helper.getLevel().getServer().getRecipeManager().getRecipes().stream().anyMatch(recipe -> recipe.value() instanceof RepairItemRecipe);
        check(helper, !repairs, "two worn tools in the grid still mend into one");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theBowSawSplitsForHalfTheWork(GameTestHelper helper) {
        ServerPlayer player = BackcountryTests.survivor(helper);
        Body body = Metabolism.body(player);
        double axe = split(player, body, new ItemStack(Items.IRON_AXE));
        double saw = split(player, body, new ItemStack(Things.BOW_SAW.get()));
        check(helper, Math.abs(saw - axe / Balance.get().kit().bowSawSpeed()) < CLOSE, "splitting with the Bow Saw burned " + saw + " kcal beside the axe's " + axe);
        ItemStack bowSaw = new ItemStack(Things.BOW_SAW.get());
        ItemStack ironAxe = new ItemStack(Items.IRON_AXE);
        check(helper, bowSaw.getDestroySpeed(Blocks.STONE.defaultBlockState()) == ironAxe.getDestroySpeed(Blocks.STONE.defaultBlockState()),
                "the Bow Saw breaks stone faster than an axe");
        check(helper, bowSaw.getDestroySpeed(Blocks.SPRUCE_LOG.defaultBlockState()) == ironAxe.getDestroySpeed(Blocks.SPRUCE_LOG.defaultBlockState()) * Balance.get().kit().bowSawSpeed(),
                "the Bow Saw does not cut a log twice as fast as an axe");
        helper.succeed();
    }

    private static double split(ServerPlayer player, Body body, ItemStack tool) {
        double before = body.workKcal;
        NeoForge.EVENT_BUS.post(new PlayerEvent.ItemCraftedEvent(player, new ItemStack(Things.SOFTWOOD.get(), 2), new SimpleContainer(new ItemStack(Items.SPRUCE_LOG), tool)));
        return body.workKcal - before;
    }
}
