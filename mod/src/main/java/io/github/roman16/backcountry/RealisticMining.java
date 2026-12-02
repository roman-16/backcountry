package io.github.roman16.backcountry;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

@EventBusSubscriber(modid = Backcountry.MODID)
public final class RealisticMining {
    private RealisticMining() {}

    @SubscribeEvent
    static void breakSpeed(PlayerEvent.BreakSpeed event) {
        if (event.getState().is(Things.SOLID_ROCK)) {
            event.setNewSpeed((float) (event.getNewSpeed() * Balance.get().mining().speed()));
        }
    }
}
