package io.github.roman16.backcountry.hunt;

import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

public final class ArulaaqDays extends SavedData {
    private static final String NAME = "backcountry_arulaaq";
    private static final int NONE = Integer.MIN_VALUE;

    private int day = NONE;
    private double dueHours;
    private boolean waiting;
    private int night = NONE;
    private boolean lured;
    private Optional<Answer> answer = Optional.empty();

    public record Answer(UUID by, BlockPos from, long arriveAt) {}

    public static ArulaaqDays get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(ArulaaqDays::new, ArulaaqDays::load, null), NAME);
    }

    private static ArulaaqDays load(CompoundTag tag, HolderLookup.Provider provider) {
        ArulaaqDays days = new ArulaaqDays();
        days.day = tag.getInt("day");
        days.dueHours = tag.getDouble("due_hours");
        days.waiting = tag.getBoolean("waiting");
        days.night = tag.getInt("night");
        days.lured = tag.getBoolean("lured");
        if (tag.contains("answer")) {
            CompoundTag answer = tag.getCompound("answer");
            days.answer = Optional.of(new Answer(answer.getUUID("by"), BlockPos.of(answer.getLong("from")), answer.getLong("arrive_at")));
        }
        return days;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        tag.putInt("day", day);
        tag.putDouble("due_hours", dueHours);
        tag.putBoolean("waiting", waiting);
        tag.putInt("night", night);
        tag.putBoolean("lured", lured);
        answer.ifPresent(each -> {
            CompoundTag saved = new CompoundTag();
            saved.putUUID("by", each.by());
            saved.putLong("from", each.from().asLong());
            saved.putLong("arrive_at", each.arriveAt());
            tag.put("answer", saved);
        });
        return tag;
    }

    public int day() {
        return day;
    }

    public double dueHours() {
        return dueHours;
    }

    public boolean waiting() {
        return waiting;
    }

    public void begin(int day, boolean comes, double dueHours) {
        this.day = day;
        this.waiting = comes;
        this.dueHours = dueHours;
        setDirty();
    }

    public void met() {
        waiting = false;
        setDirty();
    }

    public int night() {
        return night;
    }

    public boolean lured() {
        return lured;
    }

    public void night(int night, boolean lured) {
        this.night = night;
        this.lured = lured;
        setDirty();
    }

    public void lure() {
        lured = true;
        setDirty();
    }

    public Optional<Answer> answer() {
        return answer;
    }

    public void answer(Optional<Answer> answer) {
        if (!this.answer.equals(answer)) {
            this.answer = answer;
            setDirty();
        }
    }
}
