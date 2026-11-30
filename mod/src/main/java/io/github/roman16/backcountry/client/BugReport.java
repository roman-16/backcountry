package io.github.roman16.backcountry.client;

import io.github.roman16.backcountry.Backcountry;
import io.github.roman16.backcountry.body.Calendar;
import io.github.roman16.backcountry.guide.GuideView;
import io.github.roman16.backcountry.guide.Task;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ScreenEvent;

final class BugReport extends Screen {
    private static final int BUTTON_GAP = 5;
    private static final int BUTTON_HEIGHT = 20;
    private static final int BUTTON_WIDTH = 100;
    private static final String FORM = "/new?template=bug.yml";
    private static final String ISSUES = "issueTrackerURL";
    private static final String LOGS = "logs";
    private static final int MARGIN = 50;
    private static final String NEOFORGE = "neoforge";
    private static final int SPACING = 12;
    private final Screen parent;

    private BugReport(Screen parent) {
        super(Component.translatable("bug.backcountry.report"));
        this.parent = parent;
    }

    static void beside(ScreenEvent.Init.Post event, Button mods, int gap) {
        int half = (mods.getWidth() - gap) / 2;
        mods.setWidth(half);
        event.addListener(Button.builder(Component.translatable("bug.backcountry.report"), pressed -> Minecraft.getInstance().setScreen(new BugReport(event.getScreen())))
                .bounds(mods.getX() + half + gap, mods.getY(), half, mods.getHeight()).build());
    }

    @Override
    protected void init() {
        LinearLayout layout = LinearLayout.vertical().spacing(SPACING);
        layout.defaultCellSetting().alignHorizontallyCenter();
        layout.addChild(new StringWidget(title, font));
        layout.addChild(new MultiLineTextWidget(Component.translatable("bug.backcountry.message"), font).setMaxWidth(width - MARGIN).setCentered(true));
        LinearLayout buttons = layout.addChild(LinearLayout.horizontal().spacing(BUTTON_GAP));
        buttons.addChild(Button.builder(Component.translatable("bug.backcountry.form"), pressed -> Util.getPlatform().openUri(form()))
                .size(BUTTON_WIDTH, BUTTON_HEIGHT).build());
        buttons.addChild(Button.builder(Component.translatable("bug.backcountry.logs"),
                pressed -> Util.getPlatform().openPath(minecraft.gameDirectory.toPath().resolve(LOGS))).size(BUTTON_WIDTH, BUTTON_HEIGHT).build());
        buttons.addChild(Button.builder(CommonComponents.GUI_BACK, pressed -> onClose()).size(BUTTON_WIDTH, BUTTON_HEIGHT).build());
        layout.arrangeElements();
        FrameLayout.centerInRectangle(layout, getRectangle());
        layout.visitWidgets(this::addRenderableWidget);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    private URI form() {
        String issues = ModList.get().getModFileById(Backcountry.MODID).getConfig().<String>getConfigElement(ISSUES).orElseThrow();
        String fields = facts().entrySet().stream()
                .map(field -> field.getKey() + "=" + URLEncoder.encode(field.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
        return URI.create(issues + FORM + "&" + fields);
    }

    private Map<String, String> facts() {
        Map<String, String> facts = new TreeMap<>();
        facts.put("version", "Backcountry " + version(Backcountry.MODID) + ", Minecraft " + SharedConstants.getCurrentVersion().getName() + ", NeoForge "
                + version(NEOFORGE));
        LocalPlayer player = minecraft.player;
        if (player == null) {
            return facts;
        }
        IntegratedServer singleplayer = minecraft.getSingleplayerServer();
        facts.put("game", singleplayer == null ? "Server" : singleplayer.isPublished() ? "Singleplayer open to LAN" : "Singleplayer");
        int day = ClientState.view.day();
        facts.put("day", Calendar.label(day).getString());
        GuideView guide = ClientState.guide;
        guide.following(Calendar.date(Math.max(1, day)).getMonthValue()).ifPresent(task -> facts.put("task", task(guide, task)));
        BlockPos at = player.blockPosition();
        facts.put("place", at.getX() + ", " + at.getY() + ", " + at.getZ());
        return facts;
    }

    private static String task(GuideView guide, Task task) {
        String title = task.title().getString();
        return guide.next(task).map(step -> title + " - " + task.step(step).getString()).orElse(title);
    }

    private static String version(String mod) {
        return ModList.get().getModContainerById(mod).orElseThrow().getModInfo().getVersion().toString();
    }
}
