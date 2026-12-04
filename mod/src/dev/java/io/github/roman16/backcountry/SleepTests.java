package io.github.roman16.backcountry;

import io.github.roman16.backcountry.body.Body;
import io.github.roman16.backcountry.body.Sleep;
import io.github.roman16.backcountry.body.Spirits;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Backcountry.MODID)
@PrefixGameTestTemplate(false)
public final class SleepTests {
    private static final long TICKS_A_DAY = 24000;
    private static final long TICKS_AN_HOUR = 1000;
    private static final double HOURS_A_DAY = 24;
    private static final double CLOCK_AT_TICK_ZERO = 6;
    private static final int DAY = 3;
    private static final double CLOSE = 1e-6;

    private SleepTests() {}

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(message);
        }
    }

    private static long at(int day, double clock) {
        return day * TICKS_A_DAY + Math.round((clock - CLOCK_AT_TICK_ZERO + HOURS_A_DAY) % HOURS_A_DAY * TICKS_AN_HOUR);
    }

    private static Body survivor() {
        Body body = new Body();
        body.reset(DAY, 1);
        return body;
    }

    private static void live(Body body, long from, int hours, boolean asleep) {
        for (int hour = 0; hour < hours; hour++) {
            Sleep.pass(body, from + hour * TICKS_AN_HOUR, 1, asleep);
        }
    }

    @GameTest(template = "empty", batch = "sleep")
    public static void sleepWaitsForTheEveningAndLastsNineHours(GameTestHelper helper) {
        Body body = survivor();
        check(helper, !Sleep.bedtime(at(DAY, 19.5)), "19:30 was bedtime");
        check(helper, Sleep.bedtime(at(DAY, 20)), "20:00 was not bedtime");
        check(helper, Sleep.bedtime(at(DAY, 8.5)), "08:30 was not bedtime");
        check(helper, !Sleep.bedtime(at(DAY + 1, 9)), "09:00 was bedtime");
        check(helper, Sleep.wakeTime(at(DAY, 20), List.of(body)) == at(DAY, 5), "a night begun at 20:00 ended at tick " + Sleep.wakeTime(at(DAY, 20), List.of(body)));
        check(helper, Sleep.wakeTime(at(DAY, 2), List.of(body)) == at(DAY + 1, 9), "a night begun at 02:00 ended past 09:00");
        live(body, at(DAY, 20), 9, true);
        check(helper, Math.abs(Sleep.sleptTonight(at(DAY, 5), body) - 9) < CLOSE, "nine hours asleep counted " + Sleep.sleptTonight(at(DAY, 5), body));
        check(helper, Sleep.hoursLeft(at(DAY, 5), body) <= 0, "a survivor who slept nine hours could sleep " + Sleep.hoursLeft(at(DAY, 5), body) + " more");
        check(helper, Sleep.hoursLeft(at(DAY + 1, 20), body) == 9, "the next evening's night was not a full nine hours");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "sleep")
    public static void theNightPassesWhenTheFirstSleeperIsRested(GameTestHelper helper) {
        Body early = survivor();
        Body late = survivor();
        live(early, at(DAY, 20), 3, true);
        live(late, at(DAY, 20), 3, false);
        long wake = Sleep.wakeTime(at(DAY, 23), List.of(early, late));
        check(helper, wake == at(DAY, 5), "two sleepers lying down at 20:00 and 23:00 woke at tick " + wake + ", not at 05:00");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "sleep")
    public static void aShortNightLowersSpirits(GameTestHelper helper) {
        double drop = Balance.get().spirits().shortNight();
        Body full = survivor();
        live(full, at(DAY, 19), 1, false);
        live(full, at(DAY, 20), 9, true);
        live(full, at(DAY, 5), 5, false);
        double fullSpirits = full.spirits;
        Body shortNight = survivor();
        live(shortNight, at(DAY, 19), 1, false);
        double before = shortNight.spirits;
        live(shortNight, at(DAY, 20), 7, false);
        live(shortNight, at(DAY, 3), 6, true);
        live(shortNight, at(DAY + 1, 9), 1, false);
        check(helper, Math.abs(before - drop - shortNight.spirits) < CLOSE, "six hours of sleep left spirits at " + shortNight.spirits + " from " + before);
        check(helper, (shortNight.spiritCauses & Spirits.Cause.SHORT_NIGHT.bit()) != 0, "a short night was not named among the causes");
        check(helper, full.spirits == fullSpirits && (full.spiritCauses & Spirits.Cause.SHORT_NIGHT.bit()) == 0, "nine hours of sleep counted as a short night");
        live(shortNight, at(DAY + 1, 20), 1, false);
        check(helper, (shortNight.spiritCauses & Spirits.Cause.SHORT_NIGHT.bit()) == 0, "the short night was still named the next evening");
        Body arrived = survivor();
        double arrival = arrived.spirits;
        live(arrived, at(DAY, 2), 8, false);
        check(helper, arrived.spirits == arrival, "a survivor arriving at 02:00 was judged for a short night");
        helper.succeed();
    }
}
