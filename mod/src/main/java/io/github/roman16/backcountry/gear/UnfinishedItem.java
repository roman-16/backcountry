package io.github.roman16.backcountry.gear;

import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.client.Look;
import io.github.roman16.backcountry.client.Words;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class UnfinishedItem extends Item {
    private static final int BAR_WIDTH = 13;
    private static final int MINUTES_AN_HOUR = 60;
    private static final int HELD_TICKS = 72000;

    public UnfinishedItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public Component getName(ItemStack stack) {
        Unfinished work = stack.get(Things.UNFINISHED.get());
        return work == null ? super.getName(stack) : Component.translatable("item.backcountry.unfinished.named", work.made().getHoverName());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || !stack.has(Things.UNFINISHED.get())) {
            return InteractionResultHolder.pass(stack);
        }
        if (player instanceof ServerPlayer survivor) {
            Handwork.clicked(survivor);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return HELD_TICKS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Unfinished work = stack.get(Things.UNFINISHED.get());
        if (work == null) {
            return;
        }
        double left = Math.max(0, Handwork.hours(work.made()) - work.done());
        tooltip.add(Component.translatable("tooltip.backcountry.work_left", Math.round(work.share() * 100), Words.duration((int) Math.ceil(left * MINUTES_AN_HOUR)))
                .withStyle(ChatFormatting.GRAY));
        Handwork.kind(work.made()).ifPresent(kind -> tooltip.add(Component.translatable("tooltip.backcountry.work." + kind.id()).withStyle(ChatFormatting.GRAY)));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean slotChanged) {
        Unfinished was = before.get(Things.UNFINISHED.get());
        Unfinished is = after.get(Things.UNFINISHED.get());
        return slotChanged || was == null || is == null || !ItemStack.isSameItemSameComponents(was.made(), is.made());
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        Unfinished work = stack.get(Things.UNFINISHED.get());
        return work == null ? 0 : Math.round(BAR_WIDTH * (float) work.share());
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Look.WORK_BAR;
    }
}
