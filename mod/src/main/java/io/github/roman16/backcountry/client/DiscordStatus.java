package io.github.roman16.backcountry.client;

import io.github.roman16.backcountry.Backcountry;
import io.github.roman16.backcountry.body.BodyView;
import io.github.roman16.backcountry.body.Calendar;
import io.github.roman16.backcountry.survivor.Summary;
import io.github.roman16.backcountry.weather.Kind;
import io.github.roman16.backcountry.weather.WeatherView;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid = Backcountry.MODID, value = Dist.CLIENT)
public final class DiscordStatus {
    private static final String ICON = "https://raw.githubusercontent.com/roman-16/backcountry/main/mod/src/generated/discord/icon.png";
    private static final int TICKS_A_SECOND = 20;
    private static int ticks;

    private DiscordStatus() {}

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        if (FMLEnvironment.production && ticks++ % TICKS_A_SECOND == 0) {
            Discord.show(status(Minecraft.getInstance()));
        }
    }

    public static String line(Minecraft minecraft) {
        return status(minecraft).line();
    }

    private static Discord.Status status(Minecraft minecraft) {
        String pack = Component.translatable("discord.backcountry.pack").getString();
        ClientPacketListener connection = minecraft.getConnection();
        if (minecraft.level == null || connection == null) {
            return new Discord.Status(pack, Component.translatable("discord.backcountry.title_screen").getString(), ICON, pack);
        }
        Summary ended = ClientState.ended;
        BodyView view = ClientState.view;
        String details = ended != null ? date(ended.day()) : view == BodyView.NONE ? pack : date(view.day());
        int team = connection.getOnlinePlayers().size();
        Component company = team > 1 ? Component.translatable("discord.backcountry.team", team) : Component.translatable("discord.backcountry.alone");
        String state = doing(minecraft, ended).<Component>map(doing -> Component.translatable("discord.backcountry.state", doing, company)).orElse(company).getString();
        return new Discord.Status(details, state.substring(0, 1).toUpperCase(Locale.ROOT) + state.substring(1), ICON, pack);
    }

    private static String date(int day) {
        return Component.translatable("discord.backcountry.date", Calendar.label(day)).getString();
    }

    private static Optional<Component> doing(Minecraft minecraft, Summary ended) {
        if (ended != null) {
            return Optional.of(Component.translatable("discord.backcountry." + ended.kind().name().toLowerCase(Locale.ROOT)));
        }
        if (minecraft.screen instanceof KitScreen) {
            return Optional.of(Component.translatable("discord.backcountry.choosing"));
        }
        WeatherView weather = ClientState.weather;
        if (weather == WeatherView.NONE) {
            return Optional.empty();
        }
        Component sky = weather.falling().filter(falling -> weather.now()).map(falling -> falling.title(weather.intensity()))
                .orElseGet(() -> Kind.sky(weather.cloud()).title());
        return Optional.of(Component.translatable("discord.backcountry.air", Words.degrees(ClientState.airC()), sky.getString().toLowerCase(Locale.ROOT)));
    }
}
