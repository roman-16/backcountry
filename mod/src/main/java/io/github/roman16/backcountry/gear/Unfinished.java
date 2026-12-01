package io.github.roman16.backcountry.gear;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

public record Unfinished(ItemStack made, float done) {
    public static final Codec<Unfinished> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.CODEC.fieldOf("made").forGetter(Unfinished::made),
            Codec.FLOAT.fieldOf("done").forGetter(Unfinished::done)).apply(instance, Unfinished::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Unfinished> STREAM_CODEC = StreamCodec.composite(ItemStack.STREAM_CODEC, Unfinished::made,
            ByteBufCodecs.FLOAT, Unfinished::done, Unfinished::new);

    public double share() {
        double hours = Handwork.hours(made);
        return hours <= 0 ? 1 : Math.min(1, done / hours);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Unfinished work && done == work.done && ItemStack.matches(made, work.made);
    }

    @Override
    public int hashCode() {
        return 31 * ItemStack.hashItemAndComponents(made) + Float.hashCode(done) + made.getCount();
    }
}
