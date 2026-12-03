package io.github.roman16.backcountry.client;

import io.github.roman16.backcountry.body.Spirits;
import java.time.Month;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

public final class Words {
    private static final String[] COMPASS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    private static final int DAY_START_HOUR = 6;
    private static final double GRAMS_A_KG = 1000;
    private static final int HOURS = 24;
    private static final int MINUTES_AN_HOUR = 60;
    private static final int SECONDS_A_MINUTE = 60;
    private static final int TICKS_AN_HOUR = 1000;
    private static final double WHOLE_KG = 10;

    private Words() {}

    public static String kcal(double kcal) {
        return String.format(Locale.ENGLISH, "%,d", Math.round(kcal));
    }

    public static String one(double number) {
        return String.format(Locale.ROOT, "%.1f", number);
    }

    static String lifetime(long ticks) {
        long hours = (ticks + TICKS_AN_HOUR - 1) / TICKS_AN_HOUR;
        long days = hours / HOURS;
        long rest = hours % HOURS;
        if (days == 0) {
            return rest + " h";
        }
        String whole = days == 1 ? "1 day" : days + " days";
        return rest == 0 ? whole : whole + " " + rest + " h";
    }

    static String litres(double litres) {
        return String.format(Locale.ROOT, "%.2f", litres);
    }

    static String grams(double grams) {
        return Math.abs(grams - Math.round(grams)) < 0.05 ? Long.toString(Math.round(grams)) : one(grams);
    }

    static String weight(double kg) {
        if (kg < 1) {
            return Math.max(1, Math.round(kg * GRAMS_A_KG)) + " g";
        }
        return (kg >= WHOLE_KG ? Long.toString(Math.round(kg)) : grams(kg)) + " kg";
    }

    static String degrees(double celsius) {
        return Math.round(celsius) + " °C";
    }

    static String clockHour(int hour) {
        return String.format(Locale.ROOT, "%02d:00", hour);
    }

    static String clock(int hoursIntoDay) {
        return String.format(Locale.ROOT, "%02d:00", (hoursIntoDay + DAY_START_HOUR) % HOURS);
    }

    static String time(long dayTime) {
        int minutes = (int) (Math.floorMod(dayTime, (long) HOURS * TICKS_AN_HOUR) * MINUTES_AN_HOUR / TICKS_AN_HOUR);
        return String.format(Locale.ROOT, "%02d:%02d", (minutes / MINUTES_AN_HOUR + DAY_START_HOUR) % HOURS, minutes % MINUTES_AN_HOUR);
    }

    static String month(int month) {
        return Month.of(month).getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }

    static String compass(int from) {
        return COMPASS[Math.floorMod(from, COMPASS.length)];
    }

    public static String duration(int minutes) {
        int hours = minutes / MINUTES_AN_HOUR;
        int rest = minutes % MINUTES_AN_HOUR;
        if (hours == 0) {
            return rest + " min";
        }
        return rest == 0 ? hours + " h" : hours + " h " + rest + " min";
    }

    static String seconds(int seconds) {
        int minutes = seconds / SECONDS_A_MINUTE;
        int rest = seconds % SECONDS_A_MINUTE;
        if (minutes == 0) {
            return rest + " s";
        }
        return rest == 0 ? minutes + " min" : minutes + " min " + rest + " s";
    }

    public static String days(double days) {
        return days < 10 ? one(days) : Long.toString(Math.round(days));
    }

    static String percent(double share) {
        return Math.round(share * 100) + "%";
    }

    static Component comfort(int comfort) {
        return Component.translatable("messenger.backcountry.comfort." + switch (comfort) {
            case -2 -> "very_cold";
            case -1 -> "cold";
            case 1 -> "warm";
            case 2 -> "hot";
            default -> "comfortable";
        });
    }

    static Component trend(int trend) {
        return Component.translatable("messenger.backcountry.trend." + (trend < 0 ? "cooling" : trend > 0 ? "warming" : "steady"));
    }

    static Component spiritCauses(int causes) {
        List<String> lifts = new ArrayList<>();
        List<String> lowers = new ArrayList<>();
        for (Spirits.Cause cause : Spirits.Cause.values()) {
            if ((causes & cause.bit()) != 0) {
                (cause.lifts ? lifts : lowers).add(Component.translatable("spirits.backcountry." + cause.id()).getString());
            }
        }
        if (lifts.isEmpty() && lowers.isEmpty()) {
            return Component.empty();
        }
        String up = lifts.isEmpty() ? "" : "+ " + String.join(", ", lifts);
        String down = lowers.isEmpty() ? "" : "- " + String.join(", ", lowers);
        return Component.literal(up.isEmpty() ? down : down.isEmpty() ? up : up + "   " + down);
    }
}
