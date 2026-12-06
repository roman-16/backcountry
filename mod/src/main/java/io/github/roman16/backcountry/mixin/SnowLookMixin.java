package io.github.roman16.backcountry.mixin;

import com.teamtea.eclipticseasons.common.core.biome.WeatherManager;
import io.github.roman16.backcountry.weather.Snow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WeatherManager.class, remap = false)
abstract class SnowLookMixin {
    private static final float SNOWY = 100;

    @Inject(method = "updateSnowOrMelt", at = @At("HEAD"), cancellable = true)
    private static void backcountry$followsTheLowlandSnow(ServerLevel level, WeatherManager.BiomeWeather weather, RandomSource random, int size, boolean rain,
            CallbackInfo info) {
        if (rain) {
            weather.lastRainTime = level.getGameTime();
        }
        weather.setSnowDepth(Snow.open(Snow.depth(level.getSeed(), 0, Snow.hour(level))) > 0 ? SNOWY : 0);
        info.cancel();
    }
}
