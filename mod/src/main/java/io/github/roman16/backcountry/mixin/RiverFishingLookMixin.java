package io.github.roman16.backcountry.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.riverfishing.client.ClientHud;
import com.riverfishing.client.FishCardClientTooltip;
import com.riverfishing.client.GuiStyle;
import com.riverfishing.client.JigClient;
import com.riverfishing.client.JournalScreen;
import com.riverfishing.client.KeepnetScreen;
import com.riverfishing.client.RigScreen;
import com.riverfishing.client.RodAssemblyScreen;
import com.riverfishing.client.TackleBoxScreen;
import io.github.roman16.backcountry.client.RiverFishingLook;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = {ClientHud.class, FishCardClientTooltip.class, GuiStyle.class, JigClient.class, JournalScreen.class, KeepnetScreen.class, RigScreen.class,
        RodAssemblyScreen.class, TackleBoxScreen.class}, targets = "com.riverfishing.client.RodAssemblyScreen$DepthSlider")
abstract class RiverFishingLookMixin {
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;fill(IIIII)V"))
    private static void backcountry$fill(GuiGraphics graphics, int x1, int y1, int x2, int y2, int colour, Operation<Void> original) {
        RiverFishingLook.Paint paint = RiverFishingLook.surface(colour);
        if (paint == null) {
            original.call(graphics, x1, y1, x2, y2, colour);
        } else {
            paint.fill(graphics, x1, y1, x2, y2, colour);
        }
    }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;renderOutline(IIIII)V"))
    private static void backcountry$outline(GuiGraphics graphics, int x, int y, int width, int height, int colour, Operation<Void> original) {
        RiverFishingLook.Paint paint = RiverFishingLook.surface(colour);
        if (paint == null) {
            original.call(graphics, x, y, width, height, colour);
        } else {
            paint.outline(graphics, x, y, width, height, colour);
        }
    }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I"))
    private static int backcountry$string(GuiGraphics graphics, Font font, String text, int x, int y, int colour, boolean shadow, Operation<Integer> original) {
        RiverFishingLook.Ink ink = RiverFishingLook.ink(colour, shadow);
        return original.call(graphics, font, text, x, y, ink.colour(), ink.shadow());
    }

    @WrapOperation(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)I"))
    private static int backcountry$component(GuiGraphics graphics, Font font, Component text, int x, int y, int colour, boolean shadow, Operation<Integer> original) {
        RiverFishingLook.Ink ink = RiverFishingLook.ink(colour, shadow);
        return original.call(graphics, font, text, x, y, ink.colour(), ink.shadow());
    }

    @WrapOperation(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)I"))
    private static int backcountry$sequence(GuiGraphics graphics, Font font, FormattedCharSequence text, int x, int y, int colour, boolean shadow,
            Operation<Integer> original) {
        RiverFishingLook.Ink ink = RiverFishingLook.ink(colour, shadow);
        return original.call(graphics, font, text, x, y, ink.colour(), ink.shadow());
    }

    @ModifyArg(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawCenteredString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V"),
            index = 4)
    private static int backcountry$centredString(int colour) {
        return RiverFishingLook.ink(colour, true).colour();
    }

    @ModifyArg(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawCenteredString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"), index = 4)
    private static int backcountry$centredComponent(int colour) {
        return RiverFishingLook.ink(colour, true).colour();
    }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lcom/riverfishing/client/JigClient;lerpRgb(IIF)I"))
    private static int backcountry$jigGradient(int from, int to, float at, Operation<Integer> original) {
        return original.call(RiverFishingLook.gradient(from), RiverFishingLook.gradient(to), at);
    }

    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lcom/riverfishing/client/JournalScreen;lerpColour(IIF)I"))
    private static int backcountry$journalGradient(int from, int to, float at, Operation<Integer> original) {
        return original.call(RiverFishingLook.gradient(from), RiverFishingLook.gradient(to), at);
    }

    @WrapOperation(method = "*", at = @At(value = "FIELD", target = "Lcom/riverfishing/client/FishCardClientTooltip;FRAME:I", opcode = Opcodes.PUTSTATIC))
    private static void backcountry$vanillaTooltipFrame(int frame, Operation<Void> original) {}

    @ModifyArg(method = "renderSkills",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/MutableComponent;withStyle(Lnet/minecraft/ChatFormatting;)Lnet/minecraft/network/chat/MutableComponent;"))
    private static ChatFormatting backcountry$skillOnPanel(ChatFormatting colour) {
        return RiverFishingLook.chatOnPanel(colour);
    }

    @ModifyArg(method = "<init>(Lcom/riverfishing/menu/TackleBoxMenu;Lnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/network/chat/Component;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;<init>(Lnet/minecraft/world/inventory/AbstractContainerMenu;Lnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/network/chat/Component;)V"),
            index = 2)
    private static Component backcountry$untitledTackleBox(Component title) {
        return Component.empty();
    }
}
