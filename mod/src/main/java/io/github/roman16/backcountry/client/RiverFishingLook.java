package io.github.roman16.backcountry.client;

import com.riverfishing.client.GuiStyle;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

public final class RiverFishingLook {
    private static final int ALPHA = 0xFF000000;
    private static final int RGB = 0x00FFFFFF;
    private static final Paint NONE = (graphics, x1, y1, x2, y2, colour) -> {};
    private static final Paint PANEL = (graphics, x1, y1, x2, y2, colour) -> GuiStyle.panel(graphics, x1, y1, x2 - x1, y2 - y1);
    private static final Paint SLOT = RiverFishingLook::slot;
    private static final Paint SLOT_AROUND = (graphics, x1, y1, x2, y2, colour) -> slot(graphics, x1 - 1, y1 - 1, x2 + 1, y2 + 1, colour);
    private static final Paint BUTTON = sprite(ResourceLocation.withDefaultNamespace("widget/button"));
    private static final Paint BUTTON_HIGHLIGHTED = sprite(ResourceLocation.withDefaultNamespace("widget/button_highlighted"));
    private static final Map<Integer, Paint> SURFACES = Map.ofEntries(
            Map.entry(0x003A2A18, solid(Look.LABEL)),
            Map.entry(0x28FFFFFF, NONE),
            Map.entry(0x30FFFFFF, NONE),
            Map.entry(0x33000000, NONE),
            Map.entry(0x38E8B430, tint(Look.GOLD)),
            Map.entry(0x50FFFFFF, NONE),
            Map.entry(0x55B08D3C, tint(Look.SELECTED)),
            Map.entry(0x8040C040, tint(Look.GOOD)),
            Map.entry(0x80C04040, tint(Look.DANGER)),
            Map.entry(0x80FF3030, tint(Look.DANGER)),
            Map.entry(0xC0231A10, tint(Look.OUTLINE)),
            Map.entry(0xE0301010, tint(Look.TOOLTIP)),
            Map.entry(0xFF16323C, SLOT),
            Map.entry(0xFF1E1610, tint(Look.TRACK)),
            Map.entry(0xFF20180F, SLOT),
            Map.entry(0xFF223038, tint(Look.INSET)),
            Map.entry(0xFF23505E, tint(Look.INSET)),
            Map.entry(0xFF241A10, tint(Look.OUTLINE)),
            Map.entry(0xFF2A1E12, tint(Look.OUTLINE)),
            Map.entry(0xFF2B2016, NONE),
            Map.entry(0xFF2B2118, NONE),
            Map.entry(0xFF2E2519, SLOT_AROUND),
            Map.entry(0xFF2E7D32, tint(Look.GOOD)),
            Map.entry(0xFF34271A, SLOT),
            Map.entry(0xFF3A2A16, tint(Look.PANEL_SHADE)),
            Map.entry(0xFF3A2A18, tint(Look.INSET_SHADE)),
            Map.entry(0xFF3A2D1F, NONE),
            Map.entry(0xFF3A6A20, tint(Look.DARK_GREEN)),
            Map.entry(0xFF3C6E9A, tint(Look.AQUA)),
            Map.entry(0xFF3FA34A, tint(Look.DARK_GREEN)),
            Map.entry(0xFF473726, PANEL),
            Map.entry(0xFF4A3A28, PANEL),
            Map.entry(0xFF4FB459, tint(Look.DARK_GREEN)),
            Map.entry(0xFF505860, tint(Look.DARK_GRAY)),
            Map.entry(0xFF52422D, BUTTON),
            Map.entry(0xFF57C063, tint(Look.GREEN)),
            Map.entry(0xFF5A2AA0, tint(Look.DARK_PURPLE)),
            Map.entry(0xFF5AA078, NONE),
            Map.entry(0xFF5AB0C8, NONE),
            Map.entry(0xFF63512F, tint(Look.INSET)),
            Map.entry(0xFF6B573B, BUTTON_HIGHLIGHTED),
            Map.entry(0xFF6B6B6B, SLOT),
            Map.entry(0xFF6E5A3C, SLOT),
            Map.entry(0xFF6E86A8, NONE),
            Map.entry(0xFF6E8A3A, NONE),
            Map.entry(0xFF6E8A3C, tint(Look.GOOD)),
            Map.entry(0xFF6FD07B, tint(Look.GREEN)),
            Map.entry(0xFF7A9A4A, tint(Look.WHITE)),
            Map.entry(0xFF8088A0, NONE),
            Map.entry(0xFF888888, NONE),
            Map.entry(0xFF8A2020, tint(Look.DARK_RED)),
            Map.entry(0xFF8A5A00, tint(Look.GOLD)),
            Map.entry(0xFF8A6A10, tint(Look.GOLD)),
            Map.entry(0xFF8A6A42, NONE),
            Map.entry(0xFF8A6E3C, tint(Look.WHITE)),
            Map.entry(0xFF8A7038, tint(Look.HOVER)),
            Map.entry(0xFF9A4A3C, tint(Look.DANGER)),
            Map.entry(0xFF9A7A50, NONE),
            Map.entry(0xFF9A8048, tint(Look.PANEL)),
            Map.entry(0xFF9AA3AD, NONE),
            Map.entry(0xFFB0209A, tint(Look.LIGHT_PURPLE)),
            Map.entry(0xFFB08D3C, NONE),
            Map.entry(0xFFB0935A, NONE),
            Map.entry(0xFFB28A52, NONE),
            Map.entry(0xFFB8B8C0, NONE),
            Map.entry(0xFFC0392B, NONE),
            Map.entry(0xFFC89C4A, tint(Look.GOLD)),
            Map.entry(0xFFCB5050, NONE),
            Map.entry(0xFFE0503A, NONE),
            Map.entry(0xFFE05A4A, tint(Look.DANGER)),
            Map.entry(0xFFE3D6B8, tint(Look.PANEL)),
            Map.entry(0xFFE8B430, tint(Look.GOLD)),
            Map.entry(0xFFE8DCC0, tint(Look.INSET)),
            Map.entry(0xFFE8E6DF, NONE),
            Map.entry(0xFFF0E6CD, tint(Look.BEVEL_LIGHT)),
            Map.entry(0xFFF3EBD6, tint(Look.INSET)),
            Map.entry(0xFFFFDE70, tint(Look.YELLOW)),
            Map.entry(0xFFFFE8A8, tint(Look.WHITE)));
    private static final Map<Ink, Ink> TEXTS = Map.ofEntries(
            Map.entry(new Ink(0x003A2A18, false), new Ink(Look.LABEL, false)),
            Map.entry(new Ink(0xFF1C1814, true), new Ink(Look.LABEL, true)),
            Map.entry(new Ink(0xFF2E7D32, false), new Ink(Look.GOOD, true)),
            Map.entry(new Ink(0xFF3A2A18, false), new Ink(Look.TEXT, true)),
            Map.entry(new Ink(0xFF3FA34A, false), new Ink(Look.GOOD, true)),
            Map.entry(new Ink(0xFF5599FF, false), new Ink(Look.BLUE, true)),
            Map.entry(new Ink(0xFF55FF55, false), new Ink(Look.GREEN, true)),
            Map.entry(new Ink(0xFF55FFFF, false), new Ink(Look.AQUA, true)),
            Map.entry(new Ink(0xFF6A5A3A, false), new Ink(Look.LABEL_QUIET, false)),
            Map.entry(new Ink(0xFF6E5A3C, false), new Ink(Look.LABEL_QUIET, false)),
            Map.entry(new Ink(0xFF707070, false), new Ink(Look.DARK_GRAY, true)),
            Map.entry(new Ink(0xFF7CE07C, true), new Ink(Look.GOOD, true)),
            Map.entry(new Ink(0xFF8A5A00, false), new Ink(Look.LABEL, false)),
            Map.entry(new Ink(0xFF9A6E10, false), new Ink(Look.LABEL, false)),
            Map.entry(new Ink(0xFF9C8968, false), new Ink(Look.LABEL_QUIET, false)),
            Map.entry(new Ink(0xFF9C8F76, false), new Ink(Look.LABEL, false)),
            Map.entry(new Ink(0xFFA0A0A0, false), new Ink(Look.GRAY, true)),
            Map.entry(new Ink(0xFFB03020, false), new Ink(Look.DANGER, true)),
            Map.entry(new Ink(0xFFB05A00, false), new Ink(Look.GOLD, true)),
            Map.entry(new Ink(0xFFB0842C, false), new Ink(Look.LABEL, false)),
            Map.entry(new Ink(0xFFB08D3C, true), new Ink(Look.TEXT_QUIET, true)),
            Map.entry(new Ink(0xFFB8860B, false), new Ink(Look.LABEL, false)),
            Map.entry(new Ink(0xFFC89C4A, false), new Ink(Look.GOLD, true)),
            Map.entry(new Ink(0xFFD8A93C, false), new Ink(Look.LABEL, false)),
            Map.entry(new Ink(0xFFD8C88C, false), new Ink(Look.LABEL, false)),
            Map.entry(new Ink(0xFFE040D0, false), new Ink(Look.LIGHT_PURPLE, true)),
            Map.entry(new Ink(0xFFEDE2C6, true), new Ink(Look.TEXT, true)),
            Map.entry(new Ink(0xFFEDE3C8, false), new Ink(Look.LABEL, false)),
            Map.entry(new Ink(0xFFEDE3C8, true), new Ink(Look.TEXT, true)),
            Map.entry(new Ink(0xFFEFEFE0, true), new Ink(Look.WHITE, true)),
            Map.entry(new Ink(0xFFF0C0B0, false), new Ink(Look.DANGER, true)),
            Map.entry(new Ink(0xFFF0F0F0, false), new Ink(Look.WHITE, true)),
            Map.entry(new Ink(0xFFFF5040, true), new Ink(Look.DANGER, true)),
            Map.entry(new Ink(0xFFFF5555, false), new Ink(Look.RED, true)),
            Map.entry(new Ink(0xFFFF55FF, false), new Ink(Look.LIGHT_PURPLE, true)),
            Map.entry(new Ink(0xFFFFA040, false), new Ink(Look.GOLD, true)),
            Map.entry(new Ink(0xFFFFAA00, false), new Ink(Look.GOLD, true)),
            Map.entry(new Ink(0xFFFFC850, true), new Ink(Look.YELLOW, true)),
            Map.entry(new Ink(0xFFFFD447, true), new Ink(Look.YELLOW, true)),
            Map.entry(new Ink(0xFFFFFF55, false), new Ink(Look.YELLOW, true)));
    private static final Map<Integer, Integer> GRADIENTS = Map.ofEntries(
            Map.entry(0x005FA84E, Look.GOOD),
            Map.entry(0x00603020, Look.DARK_RED),
            Map.entry(0x00FF3B30, Look.RED),
            Map.entry(0x00FF4FD8, Look.LIGHT_PURPLE),
            Map.entry(0x00FF5040, Look.DANGER),
            Map.entry(0x00FF9A16, Look.GOLD),
            Map.entry(0x00FFF4C0, Look.WHITE),
            Map.entry(0xFF2A3550, Look.DARK_BLUE),
            Map.entry(0xFF3F7E2E, Look.GOOD),
            Map.entry(0xFF6E8A3C, Look.GOOD),
            Map.entry(0xFF9A3C2E, Look.DANGER),
            Map.entry(0xFF9A4A3C, Look.DANGER),
            Map.entry(0xFFE8D89A, Look.YELLOW));
    private static final Map<ChatFormatting, ChatFormatting> CHAT_ON_PANEL = Map.of(ChatFormatting.GREEN, ChatFormatting.DARK_GREEN);

    private RiverFishingLook() {}

    public static Paint surface(int colour) {
        return SURFACES.get(colour);
    }

    public static Ink ink(int colour, boolean shadow) {
        Ink drawn = new Ink(colour, shadow);
        return TEXTS.getOrDefault(drawn, drawn);
    }

    public static int gradient(int colour) {
        Integer vanilla = GRADIENTS.get(colour);
        return vanilla == null ? colour : colour & ALPHA | vanilla & RGB;
    }

    public static ChatFormatting chatOnPanel(ChatFormatting colour) {
        return CHAT_ON_PANEL.getOrDefault(colour, colour);
    }

    private static Paint solid(int vanilla) {
        return (graphics, x1, y1, x2, y2, colour) -> graphics.fill(x1, y1, x2, y2, vanilla);
    }

    private static Paint tint(int vanilla) {
        return (graphics, x1, y1, x2, y2, colour) -> graphics.fill(x1, y1, x2, y2, colour & ALPHA | vanilla & RGB);
    }

    private static Paint sprite(ResourceLocation sprite) {
        return (graphics, x1, y1, x2, y2, colour) -> graphics.blitSprite(sprite, x1, y1, x2 - x1, y2 - y1);
    }

    private static void slot(GuiGraphics graphics, int x1, int y1, int x2, int y2, int colour) {
        graphics.fill(x1, y1, x2, y2, Look.INSET);
        graphics.fill(x1, y1, x2 - 1, y1 + 1, Look.INSET_SHADE);
        graphics.fill(x1, y1, x1 + 1, y2 - 1, Look.INSET_SHADE);
        graphics.fill(x1 + 1, y2 - 1, x2, y2, Look.BEVEL_LIGHT);
        graphics.fill(x2 - 1, y1 + 1, x2, y2, Look.BEVEL_LIGHT);
    }

    public record Ink(int colour, boolean shadow) {}

    @FunctionalInterface
    public interface Paint {
        void fill(GuiGraphics graphics, int x1, int y1, int x2, int y2, int colour);

        default void outline(GuiGraphics graphics, int x, int y, int width, int height, int colour) {
            fill(graphics, x, y, x + width, y + 1, colour);
            fill(graphics, x, y + height - 1, x + width, y + height, colour);
            fill(graphics, x, y + 1, x + 1, y + height - 1, colour);
            fill(graphics, x + width - 1, y + 1, x + width, y + height - 1, colour);
        }
    }
}
