package io.github.roman16.backcountry.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.roman16.backcountry.body.Metabolism;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
abstract class PlayerMixin {
    @ModifyReturnValue(method = "getFlyingSpeed", at = @At("RETURN"))
    private float backcountry$hopsNoFasterThanTheLoadWalks(float speed) {
        Player player = (Player) (Object) this;
        return player.getAbilities().flying ? speed : speed * (float) Metabolism.loadedShare(player);
    }
}
