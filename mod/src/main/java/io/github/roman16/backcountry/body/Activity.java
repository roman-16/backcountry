package io.github.roman16.backcountry.body;

import io.github.roman16.backcountry.Balance;
import java.util.Locale;

public enum Activity {
    BOW_DRILL,
    BUILD,
    BUTCHER,
    CARVE,
    CHOP,
    CLIMB,
    CRANK,
    DIG,
    FIGHT,
    KNOT,
    MINE,
    RUN,
    SCRAPE,
    SEW,
    SPLIT,
    SWIM;

    public double met() {
        return Balance.get().met().get(name().toLowerCase(Locale.ROOT));
    }
}
