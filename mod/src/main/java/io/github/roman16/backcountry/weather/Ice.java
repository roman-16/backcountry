package io.github.roman16.backcountry.weather;

import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.body.Body;
import io.github.roman16.backcountry.body.Calendar;
import io.github.roman16.backcountry.body.Climate;
import io.github.roman16.backcountry.body.Rooms;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;

public final class Ice {
    private static final int WATER = -1;
    private static final int SOLID = ThinIceBlock.THICKEST + 1;
    private static final int NOT_WATER = Integer.MIN_VALUE;
    private static final int LIGHT_THAT_KEEPS_WATER_OPEN = 10;

    private Ice() {}

    public static void settle(ServerLevel level, SnowCover cover, int column, BlockPos top, long hour, long then) {
        BlockPos surface = water(level, top);
        if (surface == null || level.getBlockState(surface.above()).is(Things.TIP_UP.get()) || Sea.salt(level, surface)) {
            return;
        }
        BlockState state = level.getBlockState(surface);
        boolean plant = thickness(state) == NOT_WATER;
        int current = plant ? WATER : thickness(state);
        double heightC = Climate.heightC(surface);
        double now = Snow.frostDays(level.getSeed(), heightC, hour);
        if (now <= 0 || inWarmRoom(level, top, surface)) {
            if (snowedOver(level, surface)) {
                return;
            }
            if (!plant && current != WATER) {
                level.setBlockAndUpdate(surface, Blocks.WATER.defaultBlockState());
            }
            if (!plant) {
                thaw(level, cover, column, surface);
            }
            return;
        }
        Balance.Ice ice = Balance.get().ice();
        double before = then == SnowCover.UNSEEN ? 0 : Snow.frostDays(level.getSeed(), heightC, then);
        boolean frozenSince = before > 0 && now >= before;
        int next = frozenSince ? Math.max(0, current + steps(now, ice) - steps(before, ice)) : steps(now, ice);
        if (Hunting.months(Seasons.month(level), ice.breakupMonths())) {
            next = Math.min(next, Math.max(0, current - 1));
        }
        next = Math.min(next, SOLID);
        if (next == current || next < current && snowedOver(level, surface) || current == WATER && (level.getBrightness(LightLayer.BLOCK, surface.above()) >= LIGHT_THAT_KEEPS_WATER_OPEN
                || !level.getEntitiesOfClass(LivingEntity.class, new AABB(surface)).isEmpty())
                || next < current && !level.getEntitiesOfClass(LivingEntity.class, new AABB(surface.above())).isEmpty()) {
            return;
        }
        if (plant) {
            freezeIn(level, cover, column, surface, state);
        }
        level.setBlockAndUpdate(surface, next == SOLID ? Blocks.ICE.defaultBlockState() : Things.THIN_ICE.get().defaultBlockState().setValue(ThinIceBlock.THICKNESS, next));
    }

    private static BlockPos water(ServerLevel level, BlockPos top) {
        BlockPos at = top;
        for (int step = 0; step < Balance.get().ice().underBlocks(); step++) {
            BlockState state = level.getBlockState(at);
            if (thickness(state) != NOT_WATER || freezesIn(state)) {
                return at;
            }
            if (!state.getFluidState().isEmpty() || Rooms.ground(state)) {
                return null;
            }
            at = at.below();
        }
        return null;
    }

    public static boolean freezesIn(BlockState state) {
        return state.getFluidState().is(Fluids.WATER) && state.getFluidState().isSource() && !state.is(Blocks.WATER) && Snow.loose(state);
    }

    private static boolean snowedOver(ServerLevel level, BlockPos surface) {
        BlockState above = level.getBlockState(surface.above());
        return Snow.layers(above) > 0 || above.is(Blocks.SNOW_BLOCK);
    }

    private static boolean inWarmRoom(ServerLevel level, BlockPos top, BlockPos surface) {
        boolean built = false;
        for (BlockPos at = surface.above(); at.getY() <= top.getY(); at = at.above()) {
            BlockState state = level.getBlockState(at);
            built |= !state.isAir() && Snow.layers(state) == 0 && !state.is(Blocks.SNOW_BLOCK);
        }
        if (!built) {
            return false;
        }
        Rooms.Room room = Rooms.at(level, surface.above());
        return room.sealed() && Rooms.airC(level, room, Climate.airC(level, surface, Calendar.day(level))) > Balance.get().ice().freezeAtC();
    }

    private static void freezeIn(ServerLevel level, SnowCover cover, int column, BlockPos cell, BlockState state) {
        boolean upper = state.getBlock() instanceof DoublePlantBlock && state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER;
        BlockPos root = upper ? cell.below() : cell;
        BlockState plant = upper ? level.getBlockState(root) : state;
        cover.frozen.put(column, new SnowCover.Buried(root.getY(), plant));
        if (plant.getBlock() instanceof DoublePlantBlock) {
            BlockPos other = upper ? root : cell.above();
            BlockState rest = level.getBlockState(other).getFluidState().isEmpty() ? Blocks.AIR.defaultBlockState() : Blocks.WATER.defaultBlockState();
            level.setBlock(other, rest, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
        }
    }

    private static void thaw(ServerLevel level, SnowCover cover, int column, BlockPos surface) {
        SnowCover.Buried frozen = cover.frozen.remove(column);
        if (frozen == null) {
            return;
        }
        BlockPos root = new BlockPos(surface.getX(), frozen.y(), surface.getZ());
        BlockState plant = frozen.block();
        if (!level.getBlockState(root).is(Blocks.WATER) || !plant.canSurvive(level, root)) {
            return;
        }
        if (!(plant.getBlock() instanceof DoublePlantBlock)) {
            level.setBlockAndUpdate(root, plant);
        } else if (level.getBlockState(root.above()).is(Blocks.WATER) || level.isEmptyBlock(root.above())) {
            DoublePlantBlock.placeAt(level, plant, root, Block.UPDATE_ALL);
        }
    }

    private static int steps(double frostDays, Balance.Ice ice) {
        return (int) Math.floor(frostDays / ice.thickenDays());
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
