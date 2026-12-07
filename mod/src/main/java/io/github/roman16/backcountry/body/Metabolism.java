package io.github.roman16.backcountry.body;

import io.github.roman16.backcountry.Backcountry;
import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.food.Seasons;
import io.github.roman16.backcountry.food.Spoilage;
import io.github.roman16.backcountry.gear.Water;
import io.github.roman16.backcountry.guide.Deed;
import io.github.roman16.backcountry.guide.FieldNotes;
import io.github.roman16.backcountry.guide.Guide;
import io.github.roman16.backcountry.hunt.Hunting;
import io.github.roman16.backcountry.net.Messages;
import io.github.roman16.backcountry.survivor.Ending;
import io.github.roman16.backcountry.survivor.Team;
import io.github.roman16.backcountry.weather.Ice;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Backcountry.MODID)
public final class Metabolism {
    public static final ResourceKey<DamageType> FROSTBITE = ResourceKey.create(Registries.DAMAGE_TYPE, Backcountry.id("frostbite"));
    public static final ResourceKey<DamageType> HYPOTHERMIA = ResourceKey.create(Registries.DAMAGE_TYPE, Backcountry.id("hypothermia"));
    public static final ResourceKey<DamageType> INFECTION = ResourceKey.create(Registries.DAMAGE_TYPE, Backcountry.id("infection"));
    public static final ResourceKey<DamageType> SHELLFISH = ResourceKey.create(Registries.DAMAGE_TYPE, Backcountry.id("shellfish"));
    public static final ResourceKey<DamageType> THIRST = ResourceKey.create(Registries.DAMAGE_TYPE, Backcountry.id("thirst"));
    public static final int STEP_TICKS = 20;
    private static final double TICKS_AN_HOUR = Exertion.TICKS_AN_HOUR;
    private static final double MINUTES_AN_HOUR = 60;
    private static final double KCAL_A_GRAM_OF_CARBS = 4;
    private static final double TICKS_A_DAY = 24000;
    private static final int TICKS_A_SECOND = 20;
    private static final int TIRED_FOOD = 6;
    private static final int HELD_FOOD = 17;
    private static final float HEART = 2;
    private static final double TELEPORT_BLOCKS = 16;
    private static final double SINK_PER_TICK = 0.04;
    private static final ResourceLocation SLOW_HANDS = Backcountry.id("tired_hands");
    private static final ResourceLocation LOW_SPIRITS = Backcountry.id("low_spirits");
    private static final ResourceLocation OVERLOADED = Backcountry.id("overloaded");
    private static final ResourceLocation POISONED_LEGS = Backcountry.id("poisoned_legs");
    private static final ResourceLocation STILL = Backcountry.id("blacked_out");
    private static final ResourceLocation STILL_JUMP = Backcountry.id("blacked_out_jump");
    private static final ResourceLocation STUMBLE = Backcountry.id("stumble");

    private Metabolism() {}

    public static Body body(Player player) {
        return player.getData(Things.BODY);
    }

    public static boolean lives(ServerPlayer player) {
        Body body = body(player);
        GameType mode = player.gameMode.getGameModeForPlayer();
        return body.arrived && body.ended == null && player.isAlive() && (mode == GameType.SURVIVAL || mode == GameType.ADVENTURE);
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !lives(player)) {
            return;
        }
        Body body = body(player);
        move(player, body);
        hold(player, body);
        if (player.tickCount % STEP_TICKS == 0) {
            step(player, body, STEP_TICKS, player.isSleeping());
            if (lives(player)) {
                Messages.view(player, body);
            }
        }
    }

    @SubscribeEvent
    static void sleptThrough(SleepFinishedTimeEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        long skipped = event.getNewTime() - level.getDayTime();
        if (skipped <= 0) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (player.isSleeping() && lives(player)) {
                Body body = body(player);
                step(player, body, skipped, true);
                if (body.sheltered) {
                    Guide.did(player, Deed.SLEPT_ROOFED);
                }
                if (body.room == Rooms.Kind.CABIN) {
                    Guide.did(player, Deed.SLEPT_IN_CABIN);
                }
            }
        }
    }

    public static int turnDay(ServerPlayer player, Body body) {
        int day = Calendar.day(player.level());
        if (day != body.lastDay) {
            body.lastDay = day;
            body.weights.add((float) body.weightKg);
            Afflictions.day(body);
            body.newDay();
        }
        return day;
    }

    public static void step(ServerPlayer player, Body body, long ticks, boolean asleep) {
        Balance balance = Balance.get();
        double energyBefore = body.energy;
        double waterShareBefore = body.waterShare();
        double hours = ticks / TICKS_AN_HOUR;
        double days = ticks / TICKS_A_DAY;
        int day = turnDay(player, body);
        Warmth.sense(player, body, day);
        Sleep.pass(body, player.level().getDayTime(), hours, asleep);
        Spirits.step(player, body, hours, asleep);
        Ice.step(player, body);
        body.loadKg = Load.kg(player);
        double absorbed = digest(body, hours);
        double burn = Exertion.burn(player, body, hours, asleep, absorbed);
        body.weightKg += (absorbed - burn) / balance.body().kcalPerKg();
        body.kcalBurnedToday += burn;
        body.vitaminCMg = Math.max(0, body.vitaminCMg - balance.body().vitaminCMgDay() * days);
        Balance.Energy energy = balance.energy();
        body.energy -= body.exertedKcal / (body.weightKg * energy.workKcalPerKgToEmpty()) * (Spirits.high(body.spirits) ? balance.spirits().highWork() : 1);
        boolean bitten = Mosquitoes.biting(player, body);
        if (bitten) {
            Mosquitoes.swarm(player);
        }
        if (asleep) {
            boolean cold = Warmth.comfort(body) < 0;
            body.sleptCold |= cold;
            body.energy += hours / energy.sleepHoursToFull() * (bitten ? balance.mosquitoes().sleepShare() : 1) * (body.smoky ? balance.rooms().smokySleep() : 1)
                    * (Spirits.low(body.spirits) ? balance.spirits().lowSleep() : 1) * (cold ? balance.sleep().coldShare() : 1);
        } else {
            body.energy -= hours / energy.awakeHoursToEmpty() + (bitten ? hours * balance.mosquitoes().energyPerHour() : 0);
        }
        body.energy += absorbed / energy.digestKcalToFull();
        body.energy = Math.max(0, Math.min(1, body.energy));
        double thirst = balance.water().needLDay() * days * (body.has(Condition.GUT_INFECTION) ? balance.conditions().gutWater() : 1)
                * (body.has(Condition.RABBIT_STARVATION) ? balance.conditions().rabbitWater() : 1);
        if (body.coreC > balance.warmth().sweatCoreC()) {
            thirst += balance.warmth().sweatLPerHour() * hours;
        }
        body.waterL = Math.max(0, body.waterL - thirst);
        Warmth.core(body, hours);
        Warmth.wet(player, body, hours);
        Afflictions.advance(player, body, days, hours);
        heal(player, body, hours, asleep, energyBefore, waterShareBefore);
        if (!asleep) {
            limits(player, body, ticks);
        }
        Team.get(player.server).note(player, body);
        Alerts.check(player, body, day);
        if (player.isAlive() && body.bmi() <= balance.body().extractionBmi()) {
            Ending.extract(player);
        }
    }

    private static double digest(Body body, double hours) {
        if (body.stomachKcal <= 0) {
            return 0;
        }
        Balance balance = Balance.get();
        double digested = Math.min(body.stomachKcal, balance.body().digestKcalPerHour() * hours);
        double share = digested / body.stomachKcal;
        double vitamin = body.stomachVitaminC * share;
        body.vitaminCMg = Math.min(balance.body().vitaminCMgDay() * balance.body().vitaminCStoreDays(), body.vitaminCMg + vitamin);
        body.stomachVitaminC -= vitamin;
        body.stomachFat -= body.stomachFat * share;
        body.stomachProtein -= body.stomachProtein * share;
        body.stomachCarbs -= body.stomachCarbs * share;
        body.stomachKcal -= digested;
        double absorb = (body.has(Condition.GUT_INFECTION) ? balance.conditions().gutAbsorb() : 1) * (body.has(Condition.PARASITES) ? balance.conditions().parasitesAbsorb() : 1)
                * (body.has(Condition.RABBIT_STARVATION) ? balance.conditions().rabbitAbsorb() : 1);
        return digested * absorb;
    }

    private static double[] above(double from, double to, double line) {
        if (from > line && to > line) {
            return new double[] {0, 1};
        }
        if (from <= line && to <= line) {
            return new double[] {0, 0};
        }
        double cross = (line - from) / (to - from);
        return from > line ? new double[] {0, cross} : new double[] {cross, 1};
    }

    private static void heal(ServerPlayer player, Body body, double hours, boolean asleep, double energyBefore, double waterShareBefore) {
        Balance.Healing healing = Balance.get().healing();
        double[] energy = above(energyBefore, body.energy, healing.above());
        double[] water = above(waterShareBefore, body.waterShare(), healing.above());
        double fitShare = Math.max(0, Math.min(energy[1], water[1]) - Math.max(energy[0], water[0]));
        if (fitShare <= 0 || body.has(Condition.INFECTED_WOUND) || body.has(Condition.BURNS) || player.getHealth() >= player.getMaxHealth()) {
            body.healHours = 0;
            return;
        }
        double rate = (asleep ? healing.asleepFactor() : 1) * (body.has(Condition.SCURVY) ? healing.scurvyFactor() : 1) / healing.hoursPerHeart()
                * (Spirits.high(body.spirits) ? Balance.get().spirits().highHealing() : 1);
        body.healHours += hours * fitShare * rate;
        while (body.healHours >= 1 && player.getHealth() < player.getMaxHealth()) {
            player.heal(HEART);
            body.healHours -= 1;
        }
    }

    private static void limits(ServerPlayer player, Body body, long ticks) {
        Balance balance = Balance.get();
        Balance.Energy energy = balance.energy();
        if (body.blackoutTicks == 0 && body.energy <= 0) {
            blackOut(player, body, "message.backcountry.blacked_out_tired");
        }
        if (body.waterL <= 0) {
            body.thirstSeconds += ticks / (double) TICKS_A_SECOND;
            if (body.thirstSeconds >= balance.water().knockoutSeconds()) {
                body.thirstSeconds = 0;
                blackOut(player, body, "message.backcountry.blacked_out_thirst");
                player.hurt(player.damageSources().source(THIRST), balance.water().thirstDamage());
            }
        } else {
            body.thirstSeconds = 0;
        }
        if (body.energy < energy.stumbleBelow() && body.stumbleTicks == 0 && player.onGround() && player.getDeltaMovement().horizontalDistanceSqr() > 0
                && player.getRandom().nextDouble() < energy.stumbleShare()) {
            body.stumbleTicks = energy.stumbleSeconds() * TICKS_A_SECOND;
            player.displayClientMessage(Component.translatable("message.backcountry.stumble"), true);
        }
    }

    private static void blackOut(ServerPlayer player, Body body, String why) {
        body.blackoutTicks = Balance.get().energy().blackoutSeconds() * TICKS_A_SECOND;
        player.sendSystemMessage(Component.translatable(why));
        if (player.isSleeping()) {
            player.stopSleeping();
        }
    }

    private static void move(ServerPlayer player, Body body) {
        Vec3 now = player.position();
        if (body.lastPosition != null) {
            double blocks = Math.sqrt(Math.pow(now.x - body.lastPosition.x, 2) + Math.pow(now.z - body.lastPosition.z, 2));
            if (blocks < TELEPORT_BLOCKS && player.getVehicle() == null) {
                Exertion.stride(player, body, body.lastPosition, now);
            }
        }
        body.lastPosition = now;
    }

    private static void hold(ServerPlayer player, Body body) {
        Balance.Energy energy = Balance.get().energy();
        boolean overloaded = Load.overloaded(body.loadKg);
        if (overloaded && !body.overloaded) {
            player.displayClientMessage(Component.translatable("message.backcountry.overloaded", Math.round(body.loadKg)), true);
        }
        body.overloaded = overloaded;
        boolean tired = body.energy < energy.sprintBelow() || body.has(Condition.FROSTBITE) || body.has(Condition.SEVERE_FROSTBITE)
                || body.has(Condition.HYPOTHERMIA) || body.has(Condition.SEVERE_HYPOTHERMIA) || body.has(Condition.SHELLFISH_POISONING) || overloaded;
        player.getFoodData().setFoodLevel(tired ? TIRED_FOOD : HELD_FOOD);
        player.getFoodData().setSaturation(0);
        player.getFoodData().setExhaustion(0);
        if (tired && player.isSprinting()) {
            player.setSprinting(false);
        }
        if (body.blackoutTicks > 0) {
            body.blackoutTicks--;
            if (body.blackoutTicks == 0) {
                body.energy = Math.max(body.energy, energy.wakeEnergy());
            }
        }
        if (body.stumbleTicks > 0) {
            body.stumbleTicks--;
        }
        boolean sinking = player.isInWater() && !player.onGround() && (body.blackoutTicks > 0 || body.energy < energy.stumbleBelow());
        if (sinking) {
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, Math.min(motion.y, -SINK_PER_TICK), motion.z);
            player.hurtMarked = true;
        }
        modify(player.getAttribute(Attributes.BLOCK_BREAK_SPEED), SLOW_HANDS, body.energy < energy.slowBelow() ? -energy.slowSpeed() : 0);
        modify(player.getAttribute(Attributes.MOVEMENT_SPEED), STILL, body.blackoutTicks > 0 ? -1 : 0);
        modify(player.getAttribute(Attributes.JUMP_STRENGTH), STILL_JUMP, body.blackoutTicks > 0 ? -1 : 0);
        modify(player.getAttribute(Attributes.MOVEMENT_SPEED), STUMBLE, body.stumbleTicks > 0 ? -energy.slowSpeed() : 0);
        modify(player.getAttribute(Attributes.MOVEMENT_SPEED), POISONED_LEGS, body.has(Condition.SHELLFISH_POISONING) ? -energy.slowSpeed() : 0);
        modify(player.getAttribute(Attributes.MOVEMENT_SPEED), OVERLOADED, Load.speedShare(body.loadKg) - 1);
        modify(player.getAttribute(Attributes.BLOCK_BREAK_SPEED), LOW_SPIRITS, Spirits.low(body.spirits) ? Balance.get().spirits().lowWorkSpeed() - 1 : 0);
    }

    public static double loadedShare(Player player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        AttributeModifier overloaded = speed == null ? null : speed.getModifier(OVERLOADED);
        return overloaded == null ? 1 : 1 + overloaded.amount();
    }

    public static void release(ServerPlayer player) {
        for (var attribute : List.of(Attributes.BLOCK_BREAK_SPEED, Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH)) {
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance != null) {
                for (ResourceLocation id : List.of(SLOW_HANDS, STILL, STILL_JUMP, STUMBLE, POISONED_LEGS, OVERLOADED, LOW_SPIRITS)) {
                    instance.removeModifier(id);
                }
            }
        }
    }

    private static void modify(AttributeInstance attribute, ResourceLocation id, double amount) {
        if (attribute == null) {
            return;
        }
        if (amount == 0) {
            attribute.removeModifier(id);
        } else {
            attribute.addOrUpdateTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    public static boolean eat(ServerPlayer player, ItemStack stack) {
        Optional<Nutrition> food = Nutrition.of(stack);
        if (food.isEmpty() || !eat(player, food.get())) {
            return false;
        }
        if (food.get().raw() && player.getRandom().nextDouble() < Balance.get().conditions().parasitesChance()) {
            body(player).afflict(Condition.PARASITES, stack.getHoverName());
        }
        if (Spoilage.spoiled(stack)) {
            poison(player, Component.translatable("condition.backcountry.food_poisoning.spoiled", stack.getHoverName()));
        } else if (stack.has(Things.CONTAMINATED.get())) {
            poison(player, Component.translatable("condition.backcountry.food_poisoning.contaminated", stack.getHoverName()));
        } else if (stack.has(Things.FOULED.get())) {
            poison(player, Component.translatable("condition.backcountry.food_poisoning.fouled", stack.getHoverName()));
        } else if (food.get().poisoning() > 0 && player.getRandom().nextDouble() < food.get().poisoning()) {
            poison(player, stack.getHoverName());
            FieldNotes.sickened(player, stack.getItem());
        }
        if (stack.is(Things.SHELLFISH)) {
            Balance.Conditions rules = Balance.get().conditions();
            double chance = Hunting.months(Seasons.month(player.level()), rules.shellfishMonths()) ? rules.shellfishSummerChance() : rules.shellfishChance();
            if (player.getRandom().nextDouble() < chance) {
                body(player).afflict(Condition.SHELLFISH_POISONING);
            }
        }
        Spirits.ate(player, body(player), stack);
        if (food.get().water() > 0) {
            drink(player, food.get().water(), Water.boiled((float) food.get().water()));
        }
        return true;
    }

    private static boolean eat(ServerPlayer player, Nutrition food) {
        Body body = body(player);
        Balance balance = Balance.get();
        if (body.stomachKcal + food.kcal() > balance.body().stomachKcal() && body.stomachKcal > 0) {
            return false;
        }
        body.stomachKcal += food.kcal();
        body.stomachFat += food.fat();
        body.stomachProtein += food.protein();
        body.stomachCarbs += food.carbs();
        body.stomachVitaminC += food.vitaminC();
        body.kcalEaten += food.kcal();
        body.kcalEatenToday += food.kcal();
        body.fatToday += food.fat();
        body.proteinToday += food.protein();
        body.carbsToday += food.carbs();
        Team.get(player.server).ate(food.kcal());
        return true;
    }

    public static void poison(ServerPlayer player, Component food) {
        Body body = body(player);
        body.afflict(Condition.FOOD_POISONING);
        body.conditions.get(Condition.FOOD_POISONING).told = true;
        player.sendSystemMessage(Component.translatable("condition.backcountry.food_poisoning.from", food));
        body.stomachKcal = 0;
        body.stomachFat = 0;
        body.stomachProtein = 0;
        body.stomachCarbs = 0;
        body.stomachVitaminC = 0;
        body.waterL = Math.max(0, body.waterL - Balance.get().conditions().vomitL());
    }

    public static Map<Condition, Component> causes(Body body) {
        Map<Condition, Component> causes = new EnumMap<>(Condition.class);
        body.conditions.forEach((condition, affliction) -> {
            if (affliction.from != null) {
                causes.put(condition, affliction.from);
            }
        });
        return causes;
    }

    public static double missingL(Player player) {
        return Math.max(0, Balance.get().water().needLDay() - body(player).waterL);
    }

    public static boolean thirsty(Player player) {
        return missingL(player) > Balance.get().water().thirstL();
    }

    public static void drink(ServerPlayer player, double litres, Water drink) {
        Body body = body(player);
        Balance balance = Balance.get();
        body.waterL = Math.min(balance.water().needLDay(), body.waterL + litres);
        switch (drink.drink()) {
            case SPRUCE_TEA -> {
                body.vitaminCMg = Math.min(balance.body().vitaminCMgDay() * balance.body().vitaminCStoreDays(), body.vitaminCMg + balance.forage().teaVitaminCMgPerL() * litres);
                Guide.did(player, Deed.DRANK_TEA);
            }
            case BIRCH_SAP -> {
                double kcal = balance.forage().sapKcalPerL() * litres;
                body.stomachKcal += kcal;
                body.stomachCarbs += kcal / KCAL_A_GRAM_OF_CARBS;
                body.kcalEaten += kcal;
                body.kcalEatenToday += kcal;
                body.carbsToday += kcal / KCAL_A_GRAM_OF_CARBS;
            }
            case WATER, SEA_WATER -> {
            }
        }
        Guide.did(player, Deed.DRANK);
        if (drink.boiled()) {
            Guide.did(player, Deed.DRANK_BOILED);
        } else if (drink.risky() && !Afflictions.incubating(body) && !body.has(Condition.GUT_INFECTION) && player.getRandom().nextDouble() < infection(drink, litres)) {
            body.gutOnsetDays = Balance.get().conditions().gutOnsetDays();
            body.gutFrom = Component.translatable(drink.source() == Water.Source.STREAM ? "condition.backcountry.gut_infection.stream" : "condition.backcountry.gut_infection.lake");
        }
    }

    public static double infection(Water drink, double litres) {
        Balance.Conditions rules = Balance.get().conditions();
        double perLitre = drink.source() == Water.Source.STREAM ? rules.gutStreamChance() : rules.gutLakeChance();
        return 1 - Math.pow(1 - perLitre, litres);
    }

    public static void effort(Player player, Activity activity, double hours) {
        if (player instanceof ServerPlayer server && lives(server)) {
            Body body = body(server);
            body.workKcal += Exertion.activityKcal(activity.met(), body.weightKg, hours);
        }
    }

    public static void effortMinutes(Player player, Activity activity, double minutes) {
        effort(player, activity, minutes / MINUTES_AN_HOUR);
    }

    @SubscribeEvent
    static void broke(BlockEvent.BreakEvent event) {
        var state = event.getState();
        Player player = event.getPlayer();
        float progress = state.getDestroyProgress(player, event.getLevel(), event.getPos());
        double ticks = progress > 0 ? Math.ceil(1 / progress) : 0;
        Activity activity = state.is(BlockTags.LOGS) ? Activity.CHOP
                : state.is(Things.SOLID_ROCK) ? Activity.MINE : Activity.DIG;
        effort(player, activity, ticks / Exertion.TICKS_AN_HOUR);
    }

    @SubscribeEvent
    static void placed(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player player) {
            effortMinutes(player, Activity.BUILD, Balance.get().effort().buildMinutes());
        }
    }

    @SubscribeEvent
    static void attacked(AttackEntityEvent event) {
        effortMinutes(event.getEntity(), Activity.FIGHT, Balance.get().effort().attackMinutes());
    }

    @SubscribeEvent
    static void hurt(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !lives(player) || event.getNewDamage() <= 0) {
            return;
        }
        Body body = body(player);
        body.lastHurt = player.level().getGameTime();
        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.IS_FIRE)) {
            body.afflict(Condition.BURNS);
        } else if (hit(source) && player.getRandom().nextDouble() < Balance.get().conditions().infectionChance()) {
            body.afflict(Condition.INFECTED_WOUND);
        }
    }

    private static boolean hit(DamageSource source) {
        return source.getEntity() != null || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypes.CACTUS) || source.is(DamageTypes.SWEET_BERRY_BUSH)
                || source.is(DamageTypes.STALAGMITE) || source.is(DamageTypes.FALLING_STALACTITE) || source.is(DamageTypes.FALLING_BLOCK);
    }

    @SubscribeEvent
    static void killed(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer hunter && lives(hunter) && !(event.getEntity() instanceof Player)
                && event.getEntity().getType().getCategory() != MobCategory.MONSTER && event.getEntity().getType().getCategory() != MobCategory.MISC) {
            String key = BuiltInRegistries.ENTITY_TYPE.getKey(event.getEntity().getType()).toString();
            body(hunter).animals.merge(key, 1, Integer::sum);
            Team.get(hunter.server).took(key, Calendar.day(hunter.level()));
        }
    }

    @SubscribeEvent
    static void startEating(LivingEntityUseItemEvent.Start event) {
        if (!(event.getEntity() instanceof Player player) || event.getItem().getFoodProperties(player) == null) {
            return;
        }
        if (Nutrition.of(event.getItem()).isEmpty()) {
            event.setCanceled(true);
            return;
        }
        if (!player.level().isClientSide && player instanceof ServerPlayer server && lives(server) && tooFull(body(player).stomachKcal, event.getItem())) {
            player.displayClientMessage(Component.translatable("message.backcountry.too_full"), true);
            event.setCanceled(true);
        }
    }

    public static boolean tooFull(double stomachKcal, ItemStack food) {
        return Nutrition.of(food).map(nutrition -> stomachKcal > 0 && stomachKcal + nutrition.kcal() > Balance.get().body().stomachKcal()).orElse(false);
    }

    @SubscribeEvent
    static void finishEating(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !lives(player)) {
            return;
        }
        if (event.getItem().is(Items.POTION) && event.getItem().getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER)) {
            drink(player, Balance.get().water().glassL(), Water.drawn(Water.Source.LAKE, (float) Balance.get().water().glassL()));
            return;
        }
        eat(player, event.getItem());
        hold(player, body(player));
    }

    @SubscribeEvent
    static void stillHands(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer player && body(player).blackoutTicks > 0) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void stillItem(PlayerInteractEvent.RightClickItem event) {
        if (event.getEntity() instanceof ServerPlayer player && body(player).blackoutTicks > 0) {
            event.setCanceled(true);
        }
    }

    public static List<Condition> shown(Body body) {
        List<Condition> shown = new ArrayList<>();
        for (Map.Entry<Condition, Body.Affliction> entry : body.conditions.entrySet()) {
            shown.add(entry.getKey());
        }
        shown.sort(null);
        return shown;
    }
}
