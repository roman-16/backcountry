package io.github.roman16.backcountry.guide;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.network.chat.Component;

public enum Topic {
    RATIONS,
    CACHES("tall_cache", "mouse_trap"),
    WILDLIFE,
    WATER("camp_pot", "birch_tap"),
    FIRE("woodpile", "drying_rack"),
    COLD("night_roof"),
    HEALTH,
    FOOD("cooking_pot"),
    FAT,
    SPIRITS,
    HUNTING("small_snare", "large_snare"),
    FISHING("tip_up", "gill_net", "fish_wheel"),
    ROOMS("cabin", "fireplace", "root_cellar", "snow_shelter"),
    ICE,
    WAYFINDING("cairn", "blaze"),
    COAST,
    ROCK;

    private final List<String> builds;

    Topic(String... builds) {
        this.builds = List.of(builds);
    }

    public List<String> builds() {
        return builds;
    }

    public static Optional<Topic> of(String build) {
        return Arrays.stream(values()).filter(topic -> topic.builds.contains(build)).findFirst();
    }

    public Component title() {
        return Component.translatable("messenger.backcountry.guide." + name().toLowerCase(Locale.ROOT));
    }

    public Component text() {
        return Component.translatable("messenger.backcountry.guide." + name().toLowerCase(Locale.ROOT) + ".text");
    }
}
