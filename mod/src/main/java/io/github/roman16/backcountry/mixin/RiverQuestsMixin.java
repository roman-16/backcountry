package io.github.roman16.backcountry.mixin;

import com.riverfishing.quest.Quests;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Quests.class)
abstract class RiverQuestsMixin {
    @Inject(method = "onProgress", at = @At("HEAD"), cancellable = true)
    private static void backcountry$noQuestReady(ServerPlayer player, ServerLevel level, CallbackInfo info) {
        info.cancel();
    }

    @Inject(method = "claim", at = @At("HEAD"), cancellable = true)
    private static void backcountry$noReward(ServerPlayer player, ServerLevel level, String quest, CallbackInfo info) {
        info.cancel();
    }
}
