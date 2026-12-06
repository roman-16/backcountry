package io.github.roman16.backcountry.client;

import io.github.roman16.backcountry.guide.Build;
import io.github.roman16.backcountry.guide.Topic;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

final class GuidePage {
    private static final int INDENT = 8;
    private static final int BESIDE = 288;
    private static final float STEPS_SHARE = 0.375F;
    private static final float SCENE_SHARE = 0.5F;
    private static final int SCENE_LEAST = 48;
    private static final float DEGREES_A_PIXEL = 1;
    private static final float ZOOM_A_NOTCH = 1.25F;
    private static final long DOUBLE_CLICK_MILLIS = 250;
    private static final int DOT = 4;
    private static final int DOT_GAP = 3;
    private static final String BACK = "◀";
    private static final String NEXT = "▶";
    private static Topic topic = Topic.RATIONS;
    private static Optional<String> chosen = Optional.empty();
    private static int step;
    private static Scene.View view = new Scene.View(0, Scene.PITCH, 1, false);
    private static boolean marked;
    private static long steppedAt;
    private static boolean following;
    private static int textScroll;
    private static int stepsScroll;
    private final MessengerScreen screen;
    private final Font font = Minecraft.getInstance().font;
    private MessengerScreen.Hit sceneArea;
    private MessengerScreen.Hit stepsArea;
    private long clickedAt;
    private boolean turning;

    private record Entry(Topic topic, Optional<String> build) {}

    GuidePage(MessengerScreen screen) {
        this.screen = screen;
    }

    static void open(String name) {
        Topic.of(name).ifPresent(found -> choose(found, Optional.of(name)));
    }

    private static Optional<Build> build() {
        return chosen.flatMap(Build::named);
    }

    private static void choose(Topic shown, Optional<String> name) {
        topic = shown;
        chosen = name;
        textScroll = 0;
        stepsScroll = 0;
        marked = false;
        following = true;
        build().ifPresent(found -> {
            step = found.steps().size() - 1;
            view = new Scene.View(found.yaw(), Scene.PITCH, 1, inside(found, step));
        });
    }

    private static boolean inside(Build found, int index) {
        return found.inside().isPresent() && found.steps().get(index).inside();
    }

    private static void go(int index) {
        build().ifPresent(found -> {
            int next = Mth.clamp(index, 0, found.steps().size() - 1);
            if (next == step) {
                return;
            }
            step = next;
            marked = true;
            steppedAt = Util.getMillis();
            following = true;
            view = new Scene.View(view.yaw(), view.pitch(), view.zoom(), inside(found, step));
        });
    }

    private static void reset() {
        build().ifPresent(found -> view = new Scene.View(found.yaw(), Scene.PITCH, 1, view.inside()));
    }

    private static List<Entry> entries() {
        List<Entry> entries = new ArrayList<>();
        for (Topic item : Topic.values()) {
            if (!item.chapter().map(MessengerScreen::shown).orElse(true)) {
                continue;
            }
            entries.add(new Entry(item, Optional.empty()));
            if (item == topic) {
                item.builds().stream().filter(name -> Build.named(name).isPresent()).forEach(name -> entries.add(new Entry(item, Optional.of(name))));
            }
        }
        return entries;
    }

    boolean key(int key, int scan, int modifiers) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean up = key == GLFW.GLFW_KEY_UP || minecraft.options.keyUp.matches(key, scan);
        if (up || key == GLFW.GLFW_KEY_DOWN || minecraft.options.keyDown.matches(key, scan)) {
            List<Entry> entries = entries();
            Entry next = entries.get(Math.floorMod(entries.indexOf(new Entry(topic, chosen)) + (up ? -1 : 1), entries.size()));
            choose(next.topic(), next.build());
            return true;
        }
        if (build().isPresent() && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || minecraft.options.keyJump.matches(key, scan))) {
            go(step + ((modifiers & GLFW.GLFW_MOD_SHIFT) != 0 ? -1 : 1));
            return true;
        }
        if (key == GLFW.GLFW_KEY_I && build().flatMap(Build::inside).isPresent()) {
            view = new Scene.View(view.yaw(), view.pitch(), view.zoom(), !view.inside());
            return true;
        }
        return false;
    }

    boolean clicked(double x, double y) {
        if (sceneArea == null || !sceneArea.inside(x, y)) {
            return false;
        }
        long now = Util.getMillis();
        if (now - clickedAt < DOUBLE_CLICK_MILLIS) {
            reset();
        }
        clickedAt = now;
        turning = true;
        return true;
    }

    void released() {
        turning = false;
    }

    boolean dragged(double dragX, double dragY) {
        if (!turning) {
            return false;
        }
        view = new Scene.View(view.yaw() + (float) dragX * DEGREES_A_PIXEL, Mth.clamp(view.pitch() + (float) dragY * DEGREES_A_PIXEL, Scene.LEAST_PITCH, Scene.MOST_PITCH),
                view.zoom(), view.inside());
        return true;
    }

    boolean scrolled(double x, double y, double scrollY) {
        if (scrollY == 0) {
            return false;
        }
        if (sceneArea != null && sceneArea.inside(x, y)) {
            float zoom = Mth.clamp(view.zoom() * (float) Math.pow(ZOOM_A_NOTCH, Math.signum(scrollY)), 1, Scene.MOST_ZOOM);
            view = new Scene.View(view.yaw(), view.pitch(), zoom, view.inside());
            return true;
        }
        if (stepsArea != null && stepsArea.inside(x, y)) {
            stepsScroll = Math.max(0, stepsScroll - (int) Math.signum(scrollY) * screen.line());
            return true;
        }
        if (build().isEmpty()) {
            textScroll = Math.max(0, textScroll - (int) Math.signum(scrollY));
            return true;
        }
        return false;
    }

    void render(GuiGraphics graphics, int y, int mouseX, int mouseY) {
        sceneArea = null;
        stepsArea = null;
        int split = list(graphics, y, mouseX, mouseY);
        int x = split + MessengerScreen.PAD;
        Optional<Build> found = build();
        if (found.isPresent()) {
            build(graphics, found.get(), x, y, mouseX, mouseY);
        } else {
            topic(graphics, x, y);
        }
    }

    private int list(GuiGraphics graphics, int y, int mouseX, int mouseY) {
        int line = screen.line();
        int left = screen.x0();
        int split = left + screen.listWidth();
        List<Entry> entries = entries();
        int rows = Math.max(1, (screen.contentBottom() - y) / line);
        int at = entries.indexOf(new Entry(topic, chosen));
        int first = Math.max(0, Math.min(at - rows + 1, entries.size() - rows));
        int listY = y;
        for (Entry entry : entries.subList(first, entries.size())) {
            if (listY >= screen.contentBottom()) {
                break;
            }
            boolean hovered = mouseX >= left && mouseX < split && mouseY >= listY && mouseY < listY + line;
            boolean lit = entry.topic() == topic && entry.build().equals(chosen);
            if (lit) {
                graphics.fill(left - 2, listY, split - MessengerScreen.PAD + 2, listY + line - 1, Look.LCD_TRACK);
            }
            int textLeft = left + (entry.build().isPresent() ? INDENT : 0);
            Component title = entry.build().flatMap(Build::named).map(Build::title).orElse(entry.topic().title());
            graphics.drawString(font, font.plainSubstrByWidth(title.getString(), split - MessengerScreen.PAD - textLeft), textLeft, listY + 1,
                    lit || hovered ? Look.LCD_TEXT : Look.LCD_DIM, false);
            screen.hit(left, listY, split - left, line, () -> choose(entry.topic(), entry.build()));
            listY += line;
        }
        graphics.fill(split - 1, y, split, screen.contentBottom(), Look.LCD_TRACK);
        return split;
    }

    private void topic(GuiGraphics graphics, int x, int y) {
        int line = screen.line();
        graphics.drawString(font, topic.title(), x, y + 1, Look.LCD_TEXT, false);
        y += line + MessengerScreen.GAP;
        List<FormattedCharSequence> lines = font.split(topic.text(), screen.x1() - x);
        int rows = Math.max(1, (screen.contentBottom() - y) / line);
        textScroll = Mth.clamp(textScroll, 0, Math.max(0, lines.size() - rows));
        for (FormattedCharSequence wrapped : lines.subList(textScroll, Math.min(lines.size(), textScroll + rows))) {
            graphics.drawString(font, wrapped, x, y + 1, Look.LCD_TEXT, false);
            y += line;
        }
    }

    private void build(GuiGraphics graphics, Build found, int x, int y, int mouseX, int mouseY) {
        int line = screen.line();
        int right = screen.x1();
        int bottom = screen.contentBottom();
        Component count = Component.translatable("messenger.backcountry.tasks.count", step + 1, found.steps().size());
        int countLeft = right - font.width(count);
        graphics.drawString(font, count, countLeft, y + 1, Look.LCD_DIM, false);
        graphics.drawString(font, font.plainSubstrByWidth(found.title().getString(), countLeft - MessengerScreen.GAP - x), x, y + 1, Look.LCD_TEXT, false);
        y += line + MessengerScreen.GAP;
        int pane = right - x;
        boolean beside = pane >= BESIDE;
        int controls = line + 2 * MessengerScreen.GAP;
        int stepsWidth = beside ? Math.round(pane * STEPS_SHARE) : pane;
        int sceneWidth = beside ? pane - stepsWidth - MessengerScreen.PAD : pane;
        int sceneHeight = beside ? bottom - y - controls : Math.max(SCENE_LEAST, Math.round((bottom - y) * SCENE_SHARE) - controls);
        graphics.fill(x, y, x + sceneWidth, y + sceneHeight, Look.LCD_TRACK);
        graphics.fill(x + 1, y + 1, x + sceneWidth - 1, y + sceneHeight - 1, Look.LCD);
        Scene.draw(graphics, found, step, view, marked, steppedAt, x + 1, y + 1, sceneWidth - 2, sceneHeight - 2);
        sceneArea = new MessengerScreen.Hit(x, y, sceneWidth, sceneHeight, () -> {});
        if (sceneArea.inside(mouseX, mouseY) && !turning) {
            screen.hover(Component.translatable("messenger.backcountry.build.turn"));
        }
        controls(graphics, found, x, y + sceneHeight + MessengerScreen.GAP + 1, sceneWidth, mouseX, mouseY);
        if (beside) {
            steps(graphics, found, x + sceneWidth + MessengerScreen.PAD, y, stepsWidth, bottom - y);
        } else {
            int stepsTop = y + sceneHeight + controls;
            steps(graphics, found, x, stepsTop, stepsWidth, bottom - stepsTop);
        }
    }

    private void controls(GuiGraphics graphics, Build found, int x, int y, int width, int mouseX, int mouseY) {
        boolean first = step == 0;
        boolean last = step == found.steps().size() - 1;
        int cx = x + screen.button(graphics, x, y, Component.literal(BACK), first ? Look.LCD_DIM : Look.LCD_TEXT, false, mouseX, mouseY, first ? null : () -> go(step - 1));
        cx += MessengerScreen.GAP;
        int dotY = y + (screen.line() - DOT) / 2;
        for (int index = 0; index < found.steps().size(); index++) {
            graphics.fill(cx, dotY, cx + DOT, dotY + DOT, index <= step ? Look.LCD_TEXT : Look.LCD_TRACK);
            int target = index;
            screen.hit(cx - 1, y - 1, DOT + 2, screen.line() + 1, () -> go(target));
            cx += DOT + DOT_GAP;
        }
        cx += MessengerScreen.GAP - DOT_GAP;
        screen.button(graphics, cx, y, Component.literal(NEXT), last ? Look.LCD_DIM : Look.LCD_TEXT, false, mouseX, mouseY, last ? null : () -> go(step + 1));
        if (found.inside().isPresent()) {
            Component label = Component.translatable("messenger.backcountry.build.inside");
            int labelWidth = screen.buttonWidth(label);
            screen.button(graphics, x + width - labelWidth, y, label, Look.LCD_TEXT, view.inside(), mouseX, mouseY,
                    () -> view = new Scene.View(view.yaw(), view.pitch(), view.zoom(), !view.inside()));
        }
    }

    private void steps(GuiGraphics graphics, Build found, int x, int y, int width, int height) {
        int line = screen.line();
        int number = font.width(found.steps().size() + " ");
        int top = 0;
        int below = 0;
        int total = 0;
        for (int index = 0; index < found.steps().size(); index++) {
            if (index == step) {
                top = total;
            }
            total += font.split(found.step(index), width - number).size() * line;
            if (index == step) {
                total += screen.needsHeight(found.steps().get(index).needs(), x + number, x + width);
                total += found.how(index).map(how -> font.split(how, width - number).size() * line).orElse(0);
                below = total;
            }
        }
        if (following) {
            stepsScroll = Math.min(stepsScroll, top);
            stepsScroll = Math.max(stepsScroll, below - height);
            following = false;
        }
        stepsScroll = Mth.clamp(stepsScroll, 0, Math.max(0, total - height));
        stepsArea = new MessengerScreen.Hit(x, y, width, height, () -> {});
        graphics.enableScissor(x - 2, y, x + width, y + height);
        int cy = y - stepsScroll;
        for (int index = 0; index < found.steps().size(); index++) {
            boolean current = index == step;
            List<FormattedCharSequence> title = font.split(found.step(index), width - number);
            if (current) {
                graphics.fill(x - 2, cy, x + width, cy + title.size() * line - 1, Look.LCD_TRACK);
            }
            int colour = current ? Look.LCD_TEXT : Look.LCD_DIM;
            graphics.drawString(font, String.valueOf(index + 1), x, cy + 1, colour, false);
            int target = index;
            int visibleTop = Math.max(cy, y);
            int visibleBottom = Math.min(cy + title.size() * line, y + height);
            if (visibleBottom > visibleTop) {
                screen.hit(x, visibleTop, width, visibleBottom - visibleTop, () -> go(target));
            }
            for (FormattedCharSequence wrapped : title) {
                graphics.drawString(font, wrapped, x + number, cy + 1, colour, false);
                cy += line;
            }
            if (current) {
                cy = screen.needs(graphics, found.steps().get(index).needs(), x + number, cy, x + width, y, y + height);
                for (FormattedCharSequence wrapped : found.how(index).map(how -> font.split(how, width - number)).orElse(List.of())) {
                    graphics.drawString(font, wrapped, x + number, cy + 1, Look.LCD_DIM, false);
                    cy += line;
                }
            }
        }
        graphics.disableScissor();
    }
}
