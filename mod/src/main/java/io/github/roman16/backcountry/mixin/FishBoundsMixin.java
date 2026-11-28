package io.github.roman16.backcountry.mixin;

import io.github.roman16.backcountry.food.Fish;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.riverfishing.client.FishBounds", remap = false)
abstract class FishBoundsMixin {
    private static final int FIRST_FRAME = 0;

    @Inject(method = "of", at = @At("HEAD"), cancellable = true)
    private static void backcountry$asDrawn(String species, CallbackInfoReturnable<float[]> result) {
        SpriteContents sprite = Minecraft.getInstance().getModelManager().getAtlas(InventoryMenu.BLOCK_ATLAS)
                .getSprite(ResourceLocation.fromNamespaceAndPath(Fish.MOD, "item/fish/" + species)).contents();
        int left = sprite.width();
        int right = -1;
        int top = sprite.height();
        int bottom = -1;
        for (int y = 0; y < sprite.height(); y++) {
            for (int x = 0; x < sprite.width(); x++) {
                if (!sprite.isTransparent(FIRST_FRAME, x, y)) {
                    left = Math.min(left, x);
                    right = Math.max(right, x);
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        if (right >= left) {
            result.setReturnValue(new float[] {(right - left + 1F) / sprite.width(), (bottom - top + 1F) / sprite.height()});
        }
    }
}
