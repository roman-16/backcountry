package io.github.roman16.backcountry.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

final class MessengerToast implements Toast {
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("toast/advancement");
    private static final long SHOWN_MS = 5000;
    private static final int TEXT_LEFT = 30;
    private static final int ICON = 8;
    private final Component heading;
    private final Component line;
    private final ItemStack icon;

    MessengerToast(Component heading, Component line, ItemStack icon) {
        this.heading = heading;
        this.line = line;
        this.icon = icon;
    }

    @Override
    public Visibility render(GuiGraphics graphics, ToastComponent toasts, long shownMs) {
        graphics.blitSprite(BACKGROUND, 0, 0, width(), height());
        graphics.drawString(toasts.getMinecraft().font, heading, TEXT_LEFT, 7, Look.TOAST_TITLE, false);
        String text = toasts.getMinecraft().font.plainSubstrByWidth(line.getString(), width() - TEXT_LEFT - ICON);
        graphics.drawString(toasts.getMinecraft().font, text, TEXT_LEFT, 18, Look.TEXT, false);
        graphics.renderFakeItem(icon, ICON, ICON);
        return shownMs >= SHOWN_MS * toasts.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
    }
}
