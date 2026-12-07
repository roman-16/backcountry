package io.github.roman16.backcountry.mixin;

import com.mojang.datafixers.util.Pair;
import dev.worldgen.lithostitched.api.registry.LithostitchedRegistries;
import dev.worldgen.lithostitched.impl.LithostitchedInternalHooks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.dimension.LevelStem;
import net.werdei.biome_replacer.BiomeReplacer;
import net.werdei.biome_replacer.replacer.MultiNoiseBiomeSourceExtension;
import net.werdei.biome_replacer.replacer.VanillaReplacer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "mobius.seedrenderer.dh.WorldBasis", remap = false)
abstract class SeedGenSeedMixin {
    @Inject(method = "fromSeed", at = @At("HEAD"))
    private static void backcountry$seedAsTheServerDoes(ResourceKey<Level> dimension, long seed, ResourceLocation worldType, CallbackInfoReturnable<?> info) {
        RegistryAccess copy = backcountry$copy();
        if (copy == null) {
            return;
        }
        LithostitchedInternalHooks.WORLD_SEED = seed;
        copy.lookupOrThrow(LithostitchedRegistries.FAST_NOISE_CONFIG).listElements().forEach(config -> config.value().bind(seed));
    }

    @Inject(method = "biomeSourceFor", at = @At("RETURN"))
    private static void backcountry$biomesAsTheServerSwapsThem(ResourceKey<Level> dimension, HolderLookup.Provider own, CallbackInfoReturnable<BiomeSource> info) {
        RegistryAccess copy = backcountry$copy();
        Registry<LevelStem> stems = backcountry$stems();
        if (copy == null || stems == null || stems.containsKey(dimension.location()) || !(info.getReturnValue() instanceof MultiNoiseBiomeSourceExtension source)) {
            return;
        }
        BiomeReplacer.doReplacement(copy.registryOrThrow(Registries.BIOME), stems);
        List<Pair<Climate.ParameterPoint, Holder<Biome>>> swapped = new ArrayList<>();
        for (Pair<Climate.ParameterPoint, Holder<Biome>> point : source.biome_replacer$getParameters().values()) {
            Holder<Biome> biome = VanillaReplacer.replaceIfNeeded(point.getSecond(), dimension.location().toString());
            if (biome != null) {
                swapped.add(Pair.of(point.getFirst(), biome));
            }
        }
        if (!swapped.isEmpty()) {
            source.biome_replacer$setParameters(new Climate.ParameterList<>(swapped));
        }
    }

    private static RegistryAccess backcountry$copy() {
        return (RegistryAccess) backcountry$seedGen("get");
    }

    @SuppressWarnings("unchecked")
    private static Registry<LevelStem> backcountry$stems() {
        return (Registry<LevelStem>) backcountry$seedGen("dimensions");
    }

    private static Object backcountry$seedGen(String method) {
        try {
            return Class.forName("mobius.seedrenderer.dh.ClientWorldgen").getMethod(method).invoke(null);
        } catch (ReflectiveOperationException missing) {
            throw new IllegalStateException("SeedGen's worldgen failed: " + missing, missing);
        }
    }
}
