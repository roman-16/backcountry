package io.github.roman16.backcountry.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.riverfishing.fish.FishProfile;
import io.github.roman16.backcountry.food.Fish;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FishProfile.class)
abstract class FishProfileMixin {
    @Shadow
    @Final
    public ResourceLocation id;

    @ModifyReturnValue(method = "baitScore", at = @At("RETURN"))
    private double backcountry$islandBaits(double score, String bait) {
        return Math.max(score, Fish.bait(id, bait));
    }
}
