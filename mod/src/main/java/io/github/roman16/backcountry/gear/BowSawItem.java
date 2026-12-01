package io.github.roman16.backcountry.gear;

import io.github.roman16.backcountry.Balance;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.block.state.BlockState;

public final class BowSawItem extends AxeItem {
    public BowSawItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        float speed = super.getDestroySpeed(stack, state);
        return state.is(BlockTags.MINEABLE_WITH_AXE) ? (float) (speed * Balance.get().kit().bowSawSpeed()) : speed;
    }
}
