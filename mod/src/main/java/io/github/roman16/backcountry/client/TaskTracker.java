package io.github.roman16.backcountry.client;

import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.body.Calendar;
import io.github.roman16.backcountry.gear.Hotbar;
import io.github.roman16.backcountry.guide.Check;
import io.github.roman16.backcountry.guide.GuideView;
import io.github.roman16.backcountry.guide.Need;
import io.github.roman16.backcountry.guide.Step;
import io.github.roman16.backcountry.guide.Task;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

final class TaskTracker {
    private static final int EDGE = 4;
    private static final int PAD = 3;
    private static final int LINE = 10;
    private static final int ITEM = 16;
    private static final int ITEM_ROW = 17;
    private static final int NEED_GAP = 6;
    private static final int MOST_WIDTH = 192;
    private static final int INDENT = 8;
    private static int right;
    private static int bottom;

    private TaskTracker() {}

    static int right() {
        return right;
    }

    static int bottom() {
        return bottom;
    }

    static void render(GuiGraphics graphics, DeltaTracker delta) {
        right = 0;
        bottom = 0;
        Minecraft minecraft = Minecraft.getInstance();
        if (!Hud.shows() || minecraft.getDebugOverlay().showDebugScreen()) {
            return;
        }
        GuideView guide = ClientState.guide;
        Optional<Task> following = guide.following(Calendar.date(Math.max(1, ClientState.view.day())).getMonthValue());
        if (following.isEmpty()) {
            return;
        }
        Task task = following.get();
        Optional<Step> next = guide.next(task);
        if (next.isEmpty()) {
            return;
        }
        Font font = minecraft.font;
        Step step = next.get();
        Component heading = Component.translatable("hud.backcountry.task", task.title(), Component.translatable("messenger.backcountry.tasks.count", guide.stepsDone(task),
                task.steps().size()));
        List<FormattedCharSequence> stepLines = font.split(Component.literal("▸ ").append(task.step(step)), MOST_WIDTH - INDENT);
        List<ItemStack> carried = Hotbar.carried(minecraft.player);
        Optional<Component> progress = MessengerScreen.progress(task, guide).or(() -> unfinished(step, carried));
        List<Need> needs = progress.isPresent() ? List.of() : step.shown();
        int needsWidth = needs.stream().mapToInt(need -> ITEM + 2 + font.width(count(need, carried)) + NEED_GAP).sum() - NEED_GAP;
        int width = Math.min(MOST_WIDTH, Math.max(font.width(heading), Math.max(stepLines.stream().mapToInt(font::width).max().orElse(0),
                INDENT + Math.max(needsWidth, progress.map(font::width).orElse(0)))));
        int height = LINE + stepLines.size() * LINE + (progress.isPresent() ? LINE : 0) + (needs.isEmpty() ? 0 : ITEM_ROW);
        graphics.fill(EDGE - PAD, EDGE - PAD, EDGE + width + PAD, EDGE + height + PAD - 1, Look.PLATE);
        right = EDGE + width + PAD;
        bottom = EDGE + height + PAD - 1;
        int y = EDGE;
        graphics.drawString(font, font.plainSubstrByWidth(heading.getString(), MOST_WIDTH), EDGE, y, Look.TEXT);
        y += LINE;
        for (FormattedCharSequence line : stepLines) {
            graphics.drawString(font, line, EDGE + INDENT / 2, y, Look.TRACKED);
            y += LINE;
        }
        if (progress.isPresent()) {
            graphics.drawString(font, progress.get(), EDGE + INDENT, y, Look.TEXT_QUIET);
            return;
        }
        int x = EDGE + INDENT;
        for (Need need : needs) {
            graphics.renderItem(need.thing().stack(), x, y);
            String count = count(need, carried);
            graphics.drawString(font, count, x + ITEM + 2, y + 4, need.have(carried) >= need.count() ? Look.GOOD : Look.TEXT_QUIET);
            x += ITEM + 2 + font.width(count) + NEED_GAP;
        }
    }

    private static Optional<Component> unfinished(Step step, List<ItemStack> carried) {
        if (!(step.check() instanceof Check.Made made)) {
            return Optional.empty();
        }
        return carried.stream().map(stack -> stack.get(Things.UNFINISHED.get())).filter(work -> work != null && work.made().is(made.item().get())).findFirst()
                .map(work -> Component.translatable("hud.backcountry.task.unfinished", Words.percent(work.share())));
    }

    private static String count(Need need, List<ItemStack> carried) {
        return Math.min(need.have(carried), need.count()) + "/" + need.count();
    }
}
