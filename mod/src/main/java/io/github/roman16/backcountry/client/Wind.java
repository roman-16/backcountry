package io.github.roman16.backcountry.client;

import io.github.roman16.backcountry.Backcountry;
import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.body.Calendar;
import io.github.roman16.backcountry.body.Rooms;
import io.github.roman16.backcountry.weather.Weather;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = Backcountry.MODID, value = Dist.CLIENT)
public final class Wind {
    private static final ResourceLocation BLOWING = ResourceLocation.fromNamespaceAndPath("ambientsounds", "wind.heavy-wind");
    private static final ResourceLocation HOWLING = ResourceLocation.fromNamespaceAndPath("ambientsounds", "wind.howling-wind");
    private static final float FADE_A_TICK = 0.025F;
    private static Loop blowing;
    private static Loop howling;

    private Wind() {}

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null || Minecraft.getInstance().player == null) {
            blowing = null;
            howling = null;
            return;
        }
        Balance.Weather rules = Balance.get().weather();
        double kmh = Weather.day(level, Calendar.day(level)).windKmh();
        Shelter shelter = Shelter.of(ClientState.view.room(), ClientState.view.sheltered());
        double heard = shelter.share(rules);
        float blow = (float) (Mth.clamp((kmh - rules.windHeardKmh()) / (rules.blizzardWindKmh() - rules.windHeardKmh()), 0, 1) * heard);
        float howl = (float) (Mth.clamp((kmh - rules.blizzardWindKmh()) / rules.windHowlRiseKmh(), 0, 1) * heard);
        blowing = play(blowing, BLOWING, blow);
        howling = play(howling, HOWLING, howl);
    }

    private static Loop play(Loop loop, ResourceLocation sound, float target) {
        if (loop != null && !loop.isStopped() && Minecraft.getInstance().getSoundManager().isActive(loop)) {
            loop.target = target;
            return loop;
        }
        if (target <= 0) {
            return null;
        }
        Loop fresh = new Loop(sound, target);
        Minecraft.getInstance().getSoundManager().play(fresh);
        return fresh;
    }

    private enum Shelter {
        OPEN,
        ROOFED,
        ROOM;

        static Shelter of(int room, boolean sheltered) {
            if (room != Rooms.Kind.OPEN.ordinal()) {
                return ROOM;
            }
            return sheltered ? ROOFED : OPEN;
        }

        double share(Balance.Weather rules) {
            return switch (this) {
                case OPEN -> 1;
                case ROOFED -> rules.windRoofedShare();
                case ROOM -> rules.windRoomShare();
            };
        }
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private float target;

        private Loop(ResourceLocation sound, float target) {
            super(SoundEvent.createVariableRangeEvent(sound), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            this.target = target;
            looping = true;
            delay = 0;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = 0;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            volume = Mth.approach(volume, target, FADE_A_TICK);
            if (volume <= 0 && target <= 0) {
                stop();
            }
        }
    }
}
