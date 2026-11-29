package io.github.roman16.backcountry.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.riverfishing.client.JournalScreen;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(JournalScreen.class)
abstract class JournalTabsMixin {
    @Unique
    private static final int QUESTS = 4;
    @Unique
    private static final int GAP = 4;

    @Inject(method = "tabW", at = @At("HEAD"), cancellable = true)
    private void backcountry$noQuestsWidth(int tab, CallbackInfoReturnable<Integer> width) {
        if (tab == QUESTS) {
            width.setReturnValue(-GAP);
        }
    }

    @WrapOperation(method = "renderTabs", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V"), require = 5)
    private void backcountry$noQuestsFill(GuiGraphics graphics, int x1, int y1, int x2, int y2, int colour, Operation<Void> original, @Local(name = "i") int tab) {
        if (tab != QUESTS) {
            original.call(graphics, x1, y1, x2, y2, colour);
        }
    }

    @WrapOperation(method = "renderTabs", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)I"), require = 1)
    private int backcountry$noQuestsLabel(GuiGraphics graphics, Font font, Component text, int x, int y, int colour, boolean shadow, Operation<Integer> original,
            @Local(name = "i") int tab) {
        return tab == QUESTS ? x : original.call(graphics, font, text, x, y, colour, shadow);
    }
}
