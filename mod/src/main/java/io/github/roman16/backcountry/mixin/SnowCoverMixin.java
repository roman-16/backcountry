package io.github.roman16.backcountry.mixin;

import io.github.roman16.backcountry.weather.Snow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
abstract class SnowCoverMixin {
    @Inject(method = "tickChunk", at = @At("HEAD"))
    private void backcountry$snowFollowsTheWeather(LevelChunk chunk, int randomTickSpeed, CallbackInfo info) {
        Snow.tick((ServerLevel) (Object) this, chunk);
    }
}
