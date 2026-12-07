package io.github.roman16.backcountry.body;

import com.mojang.datafixers.util.Either;
import io.github.roman16.backcountry.Backcountry;
import io.github.roman16.backcountry.Balance;
import java.util.List;
import java.util.Locale;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;

@EventBusSubscriber(modid = Backcountry.MODID)
public final class Sleep {
    private static final String BAGS = "sleeping_bags";
    private static final long TICKS_A_DAY = 24000;
    private static final double TICKS_AN_HOUR = 1000;
    private static final double HOURS_A_DAY = 24;

    private Sleep() {}

    public static boolean bag(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(BAGS);
    }

    public static boolean bedtime(long dayTime) {
        Balance.Sleep rules = Balance.get().sleep();
        double clock = Climate.clock(dayTime);
        return clock >= rules.bedHour() || clock < rules.wakeHour();
    }

    public static double hoursLeft(long dayTime, Body body) {
        if (!bedtime(dayTime)) {
            return 0;
        }
        Balance.Sleep rules = Balance.get().sleep();
        return Math.min(rules.nightHours() - sleptTonight(dayTime, body), around(rules.wakeHour() - Climate.clock(dayTime)));
    }

    public static double sleptTonight(long dayTime, Body body) {
        return body.sleepNight == night(dayTime) ? body.sleptHours : 0;
    }

    public static long wakeTime(long dayTime, List<Body> sleepers) {
        double hours = around(Balance.get().sleep().wakeHour() - Climate.clock(dayTime));
        for (Body sleeper : sleepers) {
            hours = Math.min(hours, hoursLeft(dayTime, sleeper));
        }
        return dayTime + Math.max(0, Math.round(hours * TICKS_AN_HOUR));
    }

    public static void pass(Body body, long dayTime, double hours, boolean asleep) {
        long night = night(dayTime);
        if (body.sleepNight == Body.ARRIVAL_NIGHT) {
            body.sleepNight = night;
            body.nightJudged = true;
        } else if (night != body.sleepNight) {
            body.sleepNight = night;
            body.nightHours = 0;
            body.sleptHours = 0;
            body.nightJudged = false;
            Spirits.newNight(body);
        }
        if (bedtime(dayTime)) {
            body.nightHours += hours;
            if (asleep) {
                body.sleptHours += hours;
            }
        } else if (!body.nightJudged) {
            body.nightJudged = true;
            double shortHours = Balance.get().sleep().shortHours();
            if (body.nightHours >= shortHours && body.sleptHours < shortHours) {
                Spirits.shortNight(body);
            }
        }
    }

    public static void lieDown(ServerPlayer player) {
        if (player.isSleeping() || !player.isAlive()) {
            return;
        }
        if (!player.onGround()) {
            player.displayClientMessage(Component.translatable("message.backcountry.sleep_on_ground"), true);
            return;
        }
        Level level = player.level();
        Either<Player.BedSleepingProblem, Unit> vanilla = level.dimensionType().natural() ? Either.right(Unit.INSTANCE)
                : Either.left(Player.BedSleepingProblem.NOT_POSSIBLE_HERE);
        Either<Player.BedSleepingProblem, Unit> result = EventHooks.canPlayerStartSleeping(player, player.blockPosition(), vanilla);
        if (result.left().isPresent()) {
            Component message = result.left().get().getMessage();
            if (message != null) {
                player.displayClientMessage(message, true);
            }
            return;
        }
        player.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        if (player.isPassenger()) {
            player.stopRiding();
        }
        player.setPose(Pose.SLEEPING);
        player.setSleepingPos(player.blockPosition());
        player.setDeltaMovement(Vec3.ZERO);
        player.awardStat(Stats.SLEEP_IN_BED);
        CriteriaTriggers.SLEPT_IN_BED.trigger(player);
        ((ServerLevel) level).updateSleepingPlayerList();
    }

    private static long night(long dayTime) {
        double sinceBed = around(Climate.clock(dayTime) - Balance.get().sleep().bedHour());
        return Math.floorDiv(dayTime - Math.round(sinceBed * TICKS_AN_HOUR), TICKS_A_DAY);
    }

    private static double around(double hours) {
        return (hours % HOURS_A_DAY + HOURS_A_DAY) % HOURS_A_DAY;
    }

    private static String clockText(double hour) {
        return String.format(Locale.ROOT, "%02d:00", (int) hour);
    }

    @SubscribeEvent
    static void ground(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        BlockPos pos = event.getPos();
        BlockState state = event.getLevel().getBlockState(pos);
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()
                || event.getFace() != Direction.UP || event.getLevel().getBlockEntity(pos) != null
                || !(state.isFaceSturdy(event.getLevel(), pos, Direction.UP) || state.getBlock() instanceof SnowLayerBlock)) {
            return;
        }
        if (player instanceof ServerPlayer survivor) {
            lieDown(survivor);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
    }

    @SubscribeEvent
    static void bagUsed(PlayerInteractEvent.RightClickItem event) {
        if (!bag(event.getItemStack())) {
            return;
        }
        if (event.getEntity() instanceof ServerPlayer survivor) {
            lieDown(survivor);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
    }

    @SubscribeEvent
    static void mayLieDown(CanPlayerSleepEvent event) {
        ServerPlayer player = event.getEntity();
        if (event.getProblem() != null) {
            return;
        }
        Balance.Sleep rules = Balance.get().sleep();
        long dayTime = player.level().getDayTime();
        if (!bedtime(dayTime)) {
            refuse(event, player, Component.translatable("message.backcountry.sleep_from", clockText(rules.bedHour())));
            return;
        }
        if (!Metabolism.lives(player)) {
            return;
        }
        Body body = Metabolism.body(player);
        if (hoursLeft(dayTime, body) <= 0) {
            refuse(event, player, Component.translatable("message.backcountry.slept_night", Math.round(sleptTonight(dayTime, body)), clockText(rules.bedHour())));
        } else if (Warmth.tooColdToSleep(player, body)) {
            refuse(event, player, Component.translatable("message.backcountry.too_cold_to_sleep"));
        }
    }

    private static void refuse(CanPlayerSleepEvent event, ServerPlayer player, Component why) {
        event.setProblem(Player.BedSleepingProblem.OTHER_PROBLEM);
        player.displayClientMessage(why, true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void staysAsleep(CanContinueSleepingEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            long dayTime = player.level().getDayTime();
            event.setContinueSleeping(bedtime(dayTime) && (!Metabolism.lives(player) || hoursLeft(dayTime, Metabolism.body(player)) > 0));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void nightPasses(SleepFinishedTimeEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            List<Body> sleepers = level.players().stream().filter(player -> player.isSleeping() && Metabolism.lives(player)).map(Metabolism::body).toList();
            event.setTimeAddition(wakeTime(level.getDayTime(), sleepers));
        }
    }

    @SubscribeEvent
    static void woke(PlayerWakeUpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !Metabolism.lives(player)) {
            return;
        }
        Body body = Metabolism.body(player);
        long hours = Math.round(sleptTonight(player.level().getDayTime(), body));
        if (body.sleptCold && hours >= 1) {
            player.displayClientMessage(Component.translatable("message.backcountry.slept_cold"), true);
        } else if (hours >= 1) {
            player.displayClientMessage(Component.translatable(hours == 1 ? "message.backcountry.slept_hour" : "message.backcountry.slept_hours", hours), true);
        }
        body.sleptCold = false;
    }
}
