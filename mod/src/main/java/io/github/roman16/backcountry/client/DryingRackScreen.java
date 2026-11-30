package io.github.roman16.backcountry.client;

import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.food.DryingRackEntity;
import io.github.roman16.backcountry.food.DryingRackMenu;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public final class DryingRackScreen extends StoreScreen<DryingRackMenu> {
    private static final int LINES_Y = 42;
    private static final int BAR_X = 2;
    private static final int BAR_Y = 13;
    private static final int BAR_WIDTH = 13;
    private static final int BAR_HEIGHT = 2;
    private static final int OPAQUE = 0xFF000000;

    public DryingRackScreen(DryingRackMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(font, Component.translatable("rack.backcountry.hanging"), PAD, DryingRackMenu.HANGING_Y + LABEL_OFFSET, Look.TEXT, false);
        int spoiling = 0;
        for (int slot = 0; slot < DryingRackEntity.SLOTS; slot++) {
            Slot hanging = menu.slots.get(slot);
            if (!hanging.hasItem()) {
                continue;
            }
            spoiling += menu.spoilsFirst(slot) ? 1 : 0;
            if (!hanging.getItem().has(Things.DRIED.get())) {
                bar(graphics, hanging, slot);
            }
        }
        int y = lines(graphics, Component.translatable(menu.smoked() ? "rack.backcountry.smoked" : "rack.backcountry.open"), LINES_Y, Look.TEXT_QUIET);
        if (menu.rained()) {
            y = lines(graphics, Component.translatable("message.backcountry.rack_rained"), y, Look.TEXT);
        }
        if (spoiling > 0) {
            lines(graphics, Component.translatable(spoiling == 1 ? "rack.backcountry.one_spoils" : "rack.backcountry.some_spoil", spoiling), y, Look.DANGER);
        }
    }

    private void bar(GuiGraphics graphics, Slot hanging, int slot) {
        int x = hanging.x + BAR_X;
        int y = hanging.y + BAR_Y;
        int filled = Math.round((float) menu.driedShare(slot) * BAR_WIDTH);
        graphics.fill(RenderType.guiOverlay(), x, y, x + BAR_WIDTH, y + BAR_HEIGHT, Look.BAR_BACK);
        graphics.fill(RenderType.guiOverlay(), x, y, x + filled, y + 1, menu.spoilsFirst(slot) ? Look.DANGER : OPAQUE | Look.SEASONED);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int x, int y) {
        if (hoveredSlot != null && menu.slots.indexOf(hoveredSlot) < DryingRackEntity.SLOTS && hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
            graphics.renderComponentTooltip(font, List.of(menu.line(menu.slots.indexOf(hoveredSlot))), x, y);
            return;
        }
        super.renderTooltip(graphics, x, y);
    }
}
