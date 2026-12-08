package io.github.roman16.backcountry.body;

import com.teamtea.eclipticseasons.api.EclipticSeasonsApi;
import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.fire.Fire;
import io.github.roman16.backcountry.fire.FireBlock;
import io.github.roman16.backcountry.gear.Hotbar;
import io.github.roman16.backcountry.gear.Worn;
import io.github.roman16.backcountry.weather.Weather;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.common.NeoForgeMod;

public final class Warmth {
    private static final int VERTICAL_REACH = 2;

    private Warmth() {}

    public static void sense(ServerPlayer player, Body body, int day) {
        Balance.Warmth warmth = Balance.get().warmth();
        Level level = player.level();
        BlockPos feet = player.blockPosition();
        Rooms.Room room = Rooms.at(level, feet);
        body.room = room.sealed() ? room.kind() : Rooms.Kind.OPEN;
        body.openRoom = room.open() ? room.kind() : Rooms.Kind.OPEN;
        body.smoky = room.smoky();
        body.sheltered = room.sealed() || roofed(level, feet, warmth.roofBlocks());
        double heat = heat(level, feet, warmth.heatReachBlocks());
        body.fire = heat > 0;
        double outside = Climate.airC(level, feet, day);
        double wind = Weather.day(level, day).windKmh();
        body.windKmh = wind;
        body.windy = !body.sheltered && wind > Climate.CALM_KMH;
        if (room.sealed()) {
            body.roomC = Rooms.airC(level, room, outside);
            body.effectiveC = body.roomC + heat * Balance.get().rooms().radiantShare();
        } else if (room.open()) {
            body.roomC = Rooms.airC(level, room, outside);
            body.effectiveC = Math.max(body.roomC, outside + warmth.shelterC()) + heat;
        } else {
            body.roomC = outside;
            body.effectiveC = (body.sheltered ? outside + warmth.shelterC() : Climate.feelsC(outside, wind)) + heat;
        }
        body.asleep = player.isSleeping();
        body.waterC = Climate.waterC(day);
        boolean swimming = player.getFluidTypeHeight(NeoForgeMod.WATER_TYPE.value()) >= player.getBbHeight() / 2;
        if (swimming && !body.swimming && body.waterC <= warmth.icyWaterC()) {
            player.displayClientMessage(Component.translatable("message.backcountry.icy_water"), true);
        }
        body.swimming = swimming;
        body.clo = clo(player, body, body.asleep);
    }

    public static double clo(Player player, Body body, boolean asleep) {
        Balance.Warmth warmth = Balance.get().warmth();
        double clothing = 0;
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            clothing += Balance.get().insulation().getOrDefault(BuiltInRegistries.ITEM.getKey(player.getItemBySlot(slot).getItem()).toString(), 0.0);
        }
        clothing += Balance.get().insulation().getOrDefault(BuiltInRegistries.ITEM.getKey(Worn.HANDS.get(player).getItem()).toString(), 0.0);
        if (asleep) {
            clothing += bedding(player);
        }
        return (warmth.baseClo() + clothing) * (1 - body.wetness * warmth.wetInsulationLoss());
    }

    public static double bedding(Player player) {
        Balance.Kit kit = Balance.get().kit();
        List<ItemStack> carried = Hotbar.carried(player);
        boolean padded = carried.stream().anyMatch(stack -> stack.is(Things.SLEEPING_PAD.get()));
        double bag = carried.stream().anyMatch(Sleep::bag) ? kit.sleepingBagClo() * (padded ? 1 : kit.bareGroundBagShare()) : 0;
        return bag + (padded ? kit.sleepingPadClo() : 0);
    }

    public static boolean tooColdToSleep(Player player, Body body) {
        Balance.Warmth warmth = Balance.get().warmth();
        return body.effectiveC < warmth.comfortC() - clo(player, body, true) * warmth.warmCPerClo();
    }

    public static boolean bareHead(ServerPlayer player) {
        return !player.getItemBySlot(EquipmentSlot.CHEST).is(Things.FUR_PARKA.get())
                && Balance.get().insulation().getOrDefault(BuiltInRegistries.ITEM.getKey(player.getItemBySlot(EquipmentSlot.HEAD).getItem()).toString(), 0.0) <= 0;
    }

    public static double comfortLowC(Body body) {
        Balance.Warmth warmth = Balance.get().warmth();
        return warmth.comfortC() - body.clo * warmth.warmCPerClo() * (body.asleep ? sleepHeatShare() : 1);
    }

    public static double sleepHeatShare() {
        return Balance.get().body().sleepKcalPerKgHour() / Exertion.standingKcalPerKgHour();
    }

    public static int comfort(Body body) {
        Balance.Warmth warmth = Balance.get().warmth();
        double low = comfortLowC(body);
        if (body.effectiveC < low - warmth.comfortSpanC()) {
            return -2;
        }
        if (body.effectiveC < low) {
            return -1;
        }
        if (body.effectiveC > low + 2 * warmth.comfortSpanC()) {
            return 2;
        }
        return body.effectiveC > low + warmth.comfortSpanC() ? 1 : 0;
    }

    public static void core(Body body, double hours) {
        Balance.Warmth warmth = Balance.get().warmth();
        body.lastCoreC = body.coreC;
        if (body.swimming) {
            double chill = Math.max(0, Math.min(1, (warmth.immersionNeutralC() - body.waterC) / warmth.immersionNeutralC()));
            body.coreC = Math.max(body.waterC, body.coreC - warmth.immersionCPerHour() * chill * hours);
            return;
        }
        double low = comfortLowC(body);
        double high = low + warmth.comfortSpanC();
        double target = warmth.coreC();
        if (body.effectiveC < low) {
            target -= (low - body.effectiveC) * warmth.coolingShare();
        } else if (body.effectiveC > high) {
            target += (body.effectiveC - high) * warmth.coolingShare() / 4;
        }
        double step = warmth.coreCPerHour() * hours;
        body.coreC += Math.max(-step, Math.min(step, target - body.coreC));
    }

    public static void wet(ServerPlayer player, Body body, double hours) {
        Balance.Warmth warmth = Balance.get().warmth();
        BlockPos head = BlockPos.containing(player.getEyePosition());
        if (player.isInWater()) {
            body.wetness = 1;
            return;
        }
        boolean frozen = !body.fire && body.roomC <= 0;
        double change = frozen ? 0 : -warmth.dryPerHour();
        if (EclipticSeasonsApi.getInstance().isRainOrSnowAt(player.level(), head) && player.level().canSeeSky(head)) {
            change = warmth.rainWetPerHour() * Weather.wetShare(Weather.day(player.level(), Calendar.day(player.level())));
        } else {
            if (body.fire) {
                change -= warmth.fireDryPerHour();
            }
            if (body.sheltered && !frozen) {
                change -= warmth.shelterDryPerHour();
            }
        }
        if (body.coreC > warmth.sweatCoreC()) {
            change += warmth.sweatWetPerHour();
        }
        body.wetness = Math.max(0, Math.min(1, body.wetness + change * hours));
    }

    private static boolean roofed(Level level, BlockPos feet, int reach) {
        for (int up = 2; up <= reach + 1; up++) {
            BlockPos above = feet.above(up);
            if (!level.getBlockState(above).getCollisionShape(level, above).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static double heat(Level level, BlockPos feet, int reach) {
        double best = 0;
        for (BlockPos at : BlockPos.betweenClosed(feet.offset(-reach, -VERTICAL_REACH, -reach), feet.offset(reach, VERTICAL_REACH, reach))) {
            BlockState state = level.getBlockState(at);
            Double heat = state.getBlock() instanceof FireBlock && level.getBlockEntity(at) instanceof CampfireBlockEntity campfire ? Fire.of(campfire).heatC()
                    : Balance.get().heat().get(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString());
            if (heat == null || heat <= 0 || !(state.getBlock() instanceof FireBlock) && state.hasProperty(BlockStateProperties.LIT) && !state.getValue(BlockStateProperties.LIT)) {
                continue;
            }
            double distance = Math.sqrt(at.distSqr(feet));
            best = Math.max(best, heat * Math.max(0, 1 - distance / (reach + 1)));
        }
        return best;
    }
}
