package io.github.roman16.backcountry.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.riverfishing.client.FishItemRenderer", remap = false)
abstract class FishIconMixin {
    private static final float WHOLE = 1;
    private static final float GROUND = 0.5F;

    @ModifyExpressionValue(method = "renderByItem", at = @At(value = "INVOKE", target = "Lcom/riverfishing/item/FishItem;getIconScale(Lnet/minecraft/world/item/ItemStack;)F"))
    private float backcountry$vanillaSize(float scale, @Local(argsOnly = true) ItemDisplayContext context) {
        return context == ItemDisplayContext.GROUND ? GROUND : WHOLE;
    }

    @ModifyExpressionValue(method = "renderByItem", at = @At(value = "INVOKE", target = "Lcom/riverfishing/client/FishTint;overlay(Lnet/minecraft/world/item/ItemStack;)I"))
    private int backcountry$keepsItsColours(int overlay) {
        return OverlayTexture.NO_OVERLAY;
    }
}
