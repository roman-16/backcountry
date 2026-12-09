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
    public final Int2ObjectMap<Buried> frozen = new Int2ObjectOpenHashMap<>();

    public record Buried(int y, BlockState block) {}

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("hour", hour);
        tag.put("buried", write(buried));
        tag.put("frozen", write(frozen));
        return tag;
    }

    private static ListTag write(Int2ObjectMap<Buried> held) {
        ListTag blocks = new ListTag();
        held.int2ObjectEntrySet().forEach(entry -> {
            CompoundTag block = new CompoundTag();
            block.putInt("column", entry.getIntKey());
            block.putInt("y", entry.getValue().y());
            block.put("plant", NbtUtils.writeBlockState(entry.getValue().block()));
            blocks.add(block);
        });
        return blocks;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        hour = tag.contains("hour") ? tag.getLong("hour") : UNSEEN;
        read(provider, tag.getList("buried", Tag.TAG_COMPOUND), buried);
        read(provider, tag.getList("frozen", Tag.TAG_COMPOUND), frozen);
    }

    private static void read(HolderLookup.Provider provider, ListTag blocks, Int2ObjectMap<Buried> held) {
        held.clear();
        for (Tag entry : blocks) {
            CompoundTag block = (CompoundTag) entry;
            held.put(block.getInt("column"), new Buried(block.getInt("y"), NbtUtils.readBlockState(provider.lookupOrThrow(Registries.BLOCK), block.getCompound("plant"))));
        }
    }
}
