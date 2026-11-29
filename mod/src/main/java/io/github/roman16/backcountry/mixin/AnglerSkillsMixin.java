package io.github.roman16.backcountry.mixin;

import com.riverfishing.fishing.AnglerSkills;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AnglerSkills.class)
abstract class AnglerSkillsMixin {
    @Inject(method = "rank", at = @At("HEAD"), cancellable = true)
    private static void backcountry$noPerks(Player player, AnglerSkills.Perk perk, CallbackInfoReturnable<Integer> rank) {
        rank.setReturnValue(0);
    }
}
