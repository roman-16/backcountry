package io.github.roman16.backcountry.gear;

import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.body.Activity;
import io.github.roman16.backcountry.body.Calendar;
import io.github.roman16.backcountry.body.Climate;
import io.github.roman16.backcountry.body.Exertion;
import io.github.roman16.backcountry.body.Metabolism;
import io.github.roman16.backcountry.client.Words;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public final class HeadlampItem extends Item implements ICurioItem {
    private static final int TICKS_A_SECOND = 20;
    private static final double TICKS_AN_HOUR = 1000;
    private static final int MINUTES_AN_HOUR = 60;
    private static final int WINDING = 72000;
    private static final int BAR_WIDTH = 13;

    public HeadlampItem(Properties properties) {
        super(properties.stacksTo(1).component(Things.CHARGE.get(), (float) Balance.get().headlamp().chargeHours()).component(Things.LIGHT.get(), 0));
    }

    public static double charge(ItemStack stack) {
        return stack.getOrDefault(Things.CHARGE.get(), 0F);
    }

    public static int light(double charge, double airC) {
        Balance.Headlamp lamp = Balance.get().headlamp();
        if (charge <= 0) {
            return 0;
        }
        double cold = Math.max(0, Math.min(1, (lamp.dimFromC() - airC) / (lamp.dimFromC() - lamp.dimmestC())));
        double share = 1 - cold * (1 - lamp.dimmestShare());
        return Math.max(1, (int) Math.round(lamp.light() * share));
    }

    public static boolean dark(Level level, BlockPos head) {
        return level.getMaxLocalRawBrightness(head) < Balance.get().headlamp().darkBelow();
    }

    public static void shine(ServerPlayer player, ItemStack stack, long ticks) {
        BlockPos head = BlockPos.containing(player.getEyePosition());
        double before = charge(stack);
        shine(stack, ticks, dark(player.level(), head), Climate.airC(player.level(), head, Calendar.day(player.level())));
        double after = charge(stack);
        double warn = Balance.get().headlamp().warnHours();
        if (before > 0 && after <= 0) {
            player.displayClientMessage(Component.translatable("message.backcountry.headlamp_out"), true);
        } else if (before > warn && after <= warn) {
            player.displayClientMessage(Component.translatable("message.backcountry.headlamp_low", Math.round(warn)), true);
        }
    }

    public static void shine(ItemStack stack, long ticks, boolean dark, double airC) {
        double charge = dark ? Math.max(0, charge(stack) - ticks / TICKS_AN_HOUR) : charge(stack);
        stack.set(Things.CHARGE.get(), (float) charge);
        int light = dark ? light(charge, airC) : 0;
        if (stack.getOrDefault(Things.LIGHT.get(), 0) != light) {
            stack.set(Things.LIGHT.get(), light);
        }
    }

    @Override
    public void curioTick(SlotContext slot, ItemStack stack) {
        if (slot.entity() instanceof ServerPlayer player && player.tickCount % TICKS_A_SECOND == 0) {
            if (Metabolism.lives(player)) {
                shine(player, stack, TICKS_A_SECOND);
            } else {
                darken(stack);
            }
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide && entity.tickCount % TICKS_A_SECOND == 0) {
            darken(stack);
        }
    }

    private static void darken(ItemStack stack) {
        if (stack.getOrDefault(Things.LIGHT.get(), 0) != 0) {
            stack.set(Things.LIGHT.get(), 0);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (charge(stack) >= Balance.get().headlamp().chargeHours()) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return WINDING;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (level.isClientSide || (WINDING - remaining) % TICKS_A_SECOND != 0 || !(entity instanceof Player player)) {
            return;
        }
        Balance.Headlamp lamp = Balance.get().headlamp();
        double wound = Math.min(lamp.chargeHours(), charge(stack) + lamp.crankHoursPerSecond());
        stack.set(Things.CHARGE.get(), (float) wound);
        Metabolism.effort(player, Activity.CRANK, TICKS_A_SECOND / Exertion.TICKS_AN_HOUR);
        level.playSound(null, player, SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), SoundSource.PLAYERS, 0.5F, 1.4F);
        if (wound >= lamp.chargeHours()) {
            player.stopUsingItem();
        }
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return charge(stack) < Balance.get().headlamp().chargeHours();
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(BAR_WIDTH * (float) share(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb((float) share(stack) / 3, 1, 1);
    }

    private static double share(ItemStack stack) {
        return Math.max(0, Math.min(1, charge(stack) / Balance.get().headlamp().chargeHours()));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.backcountry.headlamp_charge", Words.duration((int) Math.round(charge(stack) * MINUTES_AN_HOUR))).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.backcountry.headlamp_wind").withStyle(ChatFormatting.GRAY));
    }
}
