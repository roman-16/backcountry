package io.github.roman16.backcountry.weather;

import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.body.Body;
import io.github.roman16.backcountry.body.Climate;
import io.github.roman16.backcountry.coast.Sea;
import io.github.roman16.backcountry.food.Seasons;
import io.github.roman16.backcountry.haul.Sled;
import io.github.roman16.backcountry.hunt.Hunting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class Ice {
    private static final int WATER = -1;
    private static final int SOLID = ThinIceBlock.THICKEST + 1;
    private static final int NOT_WATER = Integer.MIN_VALUE;
    private static final int LIGHT_THAT_KEEPS_WATER_OPEN = 10;

    private Ice() {}

    public static void settle(ServerLevel level, BlockPos surface, long hour, long then) {
        BlockState state = level.getBlockState(surface);
        int current = thickness(state);
        if (current == NOT_WATER || level.getBlockState(surface.above()).is(Things.TIP_UP.get()) || Sea.salt(level, surface)) {
            return;
        }
        double heightC = Climate.heightC(surface);
        double now = Snow.frostDays(level.getSeed(), heightC, hour);
        if (now <= 0) {
            if (current != WATER) {
                level.setBlockAndUpdate(surface, Blocks.WATER.defaultBlockState());
            }
            return;
        }
        Balance.Ice ice = Balance.get().ice();
        double before = then == SnowCover.UNSEEN ? 0 : Snow.frostDays(level.getSeed(), heightC, then);
        boolean frozenSince = before > 0 && now >= before;
        int next = frozenSince ? Math.max(0, current + level(now, ice) - level(before, ice)) : level(now, ice);
        if (Hunting.months(Seasons.month(level), ice.breakupMonths())) {
            next = Math.min(next, Math.max(0, current - 1));
        }
        next = Math.min(next, SOLID);
        if (next == current || current == WATER && (level.getBrightness(LightLayer.BLOCK, surface.above()) >= LIGHT_THAT_KEEPS_WATER_OPEN
                || !level.getEntitiesOfClass(LivingEntity.class, new AABB(surface)).isEmpty())
                || next < current && !level.getEntitiesOfClass(LivingEntity.class, new AABB(surface.above())).isEmpty()) {
            return;
        }
        level.setBlockAndUpdate(surface, next == SOLID ? Blocks.ICE.defaultBlockState() : Things.THIN_ICE.get().defaultBlockState().setValue(ThinIceBlock.THICKNESS, next));
    }

    private static int level(double frostDays, Balance.Ice ice) {
        return (int) Math.min(SOLID, Math.floor(frostDays / ice.thickenDays()));
    }

    private static int thickness(BlockState state) {
        if (state.is(Blocks.ICE)) {
            return SOLID;
        }
        if (state.getBlock() instanceof ThinIceBlock) {
            return state.getValue(ThinIceBlock.THICKNESS);
        }
        return state.is(Blocks.WATER) && state.getFluidState().isSource() ? WATER : NOT_WATER;
    }

    public static void step(ServerPlayer player, Body body) {
        if (!player.onGround() || player.isCreative()) {
            return;
        }
        BlockPos under = player.blockPosition().below();
        BlockState state = player.level().getBlockState(under);
        if (!(state.getBlock() instanceof ThinIceBlock)) {
            return;
        }
        Balance.Ice ice = Balance.get().ice();
        int thickness = state.getValue(ThinIceBlock.THICKNESS);
        double sled = Sled.pulledBy(player).stream().mapToDouble(pulled -> pulled.contentsKg()).sum();
        boolean towing = !Sled.pulledBy(player).isEmpty();
        boolean breaks = switch (thickness) {
            case 0 -> true;
            case 1 -> body.loadKg >= ice.thinLoadKg() || towing;
            default -> towing && sled >= ice.thickSledKg();
        };
        if (breaks) {
            player.level().setBlockAndUpdate(under, Blocks.WATER.defaultBlockState());
            player.level().playSound(null, under, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1, 0.6F);
            player.displayClientMessage(Component.translatable("message.backcountry.ice_broke"), true);
        } else if (player.getRandom().nextDouble() < ice.crackChance()) {
            player.level().playSound(null, under, SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 0.8F, 0.5F);
            player.displayClientMessage(Component.translatable("message.backcountry.ice_cracks"), true);
        }
    }
}
