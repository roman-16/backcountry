package io.github.roman16.backcountry.guide;

import java.util.List;
import java.util.Optional;

public record Step(String id, Check check, List<Need> needs, Optional<String> build) {
    public static Step of(String id, Check check, Need... needs) {
        return new Step(id, check, List.of(needs), Optional.empty());
    }

    public static Need need(Thing thing, int count) {
        return new Need(thing, count);
    }

    public Step shows(String shown) {
        return new Step(id, check, needs, Optional.of(shown));
    }

    public List<Need> shown() {
        if (!needs.isEmpty()) {
            return needs;
        }
        return check instanceof Check.Held held ? List.of(new Need(held.thing(), held.count())) : List.of();
    }
}
