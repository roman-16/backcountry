package io.github.roman16.backcountry.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.riverfishing.fish.CatchCard;
import io.github.roman16.backcountry.body.Calendar;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CatchCard.class)
abstract class CatchCardMixin {
    private static final String DATE = "Date";
    private static final String DAY = "Day";

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/CompoundTag;putString(Ljava/lang/String;Ljava/lang/String;)V"))
    private static void backcountry$islandDate(CompoundTag card, String key, String value, Operation<Void> original) {
        original.call(card, key, key.equals(DATE) ? Calendar.dateText(day()) : value);
    }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/CompoundTag;putLong(Ljava/lang/String;J)V"))
    private static void backcountry$islandDay(CompoundTag card, String key, long value, Operation<Void> original) {
        original.call(card, key, key.equals(DAY) ? Calendar.dayOfYear(day()) : value);
    }

    private static int day() {
        return Calendar.day(ServerLifecycleHooks.getCurrentServer().overworld());
    }
}
