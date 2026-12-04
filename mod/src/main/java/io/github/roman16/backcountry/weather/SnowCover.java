package io.github.roman16.backcountry.weather;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.util.INBTSerializable;

public final class SnowCover implements INBTSerializable<CompoundTag> {
    public static final long UNSEEN = Long.MIN_VALUE;

    public long hour = UNSEEN;
    public final Int2ObjectMap<Buried> buried = new Int2ObjectOpenHashMap<>();

    public record Buried(int y, BlockState plant) {}

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("hour", hour);
        ListTag plants = new ListTag();
        buried.int2ObjectEntrySet().forEach(entry -> {
            CompoundTag plant = new CompoundTag();
            plant.putInt("column", entry.getIntKey());
            plant.putInt("y", entry.getValue().y());
            plant.put("plant", NbtUtils.writeBlockState(entry.getValue().plant()));
            plants.add(plant);
        });
        tag.put("buried", plants);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        hour = tag.contains("hour") ? tag.getLong("hour") : UNSEEN;
        buried.clear();
        for (Tag entry : tag.getList("buried", Tag.TAG_COMPOUND)) {
            CompoundTag plant = (CompoundTag) entry;
            buried.put(plant.getInt("column"), new Buried(plant.getInt("y"), NbtUtils.readBlockState(provider.lookupOrThrow(Registries.BLOCK), plant.getCompound("plant"))));
        }
    }
}
