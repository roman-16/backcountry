package io.github.roman16.backcountry.client;

import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.body.BodyView;
import io.github.roman16.backcountry.body.Rooms;
import io.github.roman16.backcountry.coast.Sea;
import io.github.roman16.backcountry.guide.FieldNotes;
import io.github.roman16.backcountry.guide.GuideView;
import io.github.roman16.backcountry.survivor.Summary;
import io.github.roman16.backcountry.weather.Weather;
import io.github.roman16.backcountry.weather.WeatherView;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

public final class ClientState {
    public static BodyView view = BodyView.NONE;
    public static WeatherView weather = WeatherView.NONE;
    public static GuideView guide = GuideView.NONE;
    public static Map<String, FieldNotes.Note> notes = Map.of();
    public static Set<String> sickening = Set.of();
    static boolean viewed;
    @Nullable
    static Summary ended;
    @Nullable
    static Summary year;
    static int blackout;
    private static boolean readSent;

    private ClientState() {}

    public static double stomachKcal() {
        return view.stomach() * Balance.get().body().stomachKcal();
    }

    public static boolean indoors() {
        return view.room() != Rooms.Kind.OPEN.ordinal() || view.openRoom() != Rooms.Kind.OPEN.ordinal();
    }

    public static float airC() {
        return indoors() ? view.roomC() : weather.airC();
    }

    public static boolean hungry() {
        return view != BodyView.NONE && view.stomach() <= 0 && view.kcalEaten() < view.kcalBurned();
    }

    public static boolean noted(String id) {
        return notes.containsKey(id);
    }

    static boolean unread() {
        return view.unread() && !readSent;
    }

    static void read() {
        readSent = true;
    }

    static void received(BodyView received) {
        view = received;
        if (!received.unread()) {
            readSent = false;
        }
    }

    static void clear() {
        Sea.show(Sea.NONE);
        view = BodyView.NONE;
        weather = WeatherView.NONE;
        guide = GuideView.NONE;
        notes = Map.of();
        sickening = Set.of();
        Weather.unshare();
        viewed = false;
        ended = null;
        year = null;
        blackout = 0;
        readSent = false;
        LocatorBar.received(false, List.of());
    }
}
