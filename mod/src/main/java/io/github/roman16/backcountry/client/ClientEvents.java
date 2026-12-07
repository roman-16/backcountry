package io.github.roman16.backcountry.client;

import io.github.roman16.backcountry.Backcountry;
import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.body.BodyView;
import io.github.roman16.backcountry.body.Load;
import io.github.roman16.backcountry.body.Metabolism;
import io.github.roman16.backcountry.body.Nutrition;
import io.github.roman16.backcountry.fire.Lights;
import io.github.roman16.backcountry.food.CacheEntity;
import io.github.roman16.backcountry.food.CacheMenu;
import io.github.roman16.backcountry.food.Fish;
import io.github.roman16.backcountry.food.Spoilage;
import io.github.roman16.backcountry.gear.Hotbar;
import io.github.roman16.backcountry.guide.FieldNotes;
import io.github.roman16.backcountry.net.Messages;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = Backcountry.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private static final String ADVANCEMENTS = "gui.advancements";
    private static final List<String> FEEDBACK = List.of("menu.feedback", "menu.sendFeedback");
    private static final int ITEM = 16;
    private static final String MODS = "fml.menu.mods";
    private static final int PAUSE_GAP = 8;
    private static final int ROW = 24;
    private static final String STATISTICS = "gui.stats";
    private static final int TITLE_GAP = 4;
    private static final double WATER_SHOWN = 0.005;
    private static boolean sprintRefused;

    private ClientEvents() {}

    @SubscribeEvent
    static void opening(ScreenEvent.Opening event) {
        if (event.getNewScreen() instanceof DeathScreen && ClientState.ended != null) {
            event.setNewScreen(new SummaryScreen(ClientState.ended));
        }
    }

    @SubscribeEvent
    static void stopsWork(ScreenEvent.Opening event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && !(event.getNewScreen() instanceof ChatScreen) && minecraft.player.getMainHandItem().has(Things.UNFINISHED.get())) {
            PacketDistributor.sendToServer(new Messages.StopWork());
        }
    }

    private static void tooTiredToSprint(Minecraft minecraft) {
        boolean trying = minecraft.screen == null && minecraft.options.keySprint.isDown() && minecraft.player.input.hasForwardImpulse() && !minecraft.player.isSprinting();
        if (trying && !sprintRefused && ClientState.view != BodyView.NONE && ClientState.view.energy() < Balance.get().energy().sprintBelow()) {
            minecraft.gui.setOverlayMessage(Component.translatable("message.backcountry.too_tired_to_sprint"), false);
        }
        sprintRefused = trying;
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        if (ClientState.blackout > 0) {
            ClientState.blackout--;
        }
        tooTiredToSprint(minecraft);
        if (minecraft.screen instanceof SummaryScreen summary && summary.arriving() && minecraft.player.isAlive() && !minecraft.player.isSpectator()) {
            minecraft.setScreen(null);
        }
        if (ClientState.year != null && minecraft.screen == null) {
            minecraft.setScreen(new SummaryScreen(ClientState.year));
            ClientState.year = null;
        }
    }

    @SubscribeEvent
    static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientState.clear();
    }

    @SubscribeEvent
    static void messenger(PlayerInteractEvent.RightClickItem event) {
        if (event.getLevel().isClientSide && event.getItemStack().is(Things.SATELLITE_MESSENGER.get())) {
            Minecraft.getInstance().setScreen(new MessengerScreen());
        }
    }

    @SubscribeEvent
    static void menus(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof TitleScreen) {
            button(event, MODS).ifPresent(mods -> BugReport.beside(event, mods, TITLE_GAP));
        }
        if (!(event.getScreen() instanceof PauseScreen)) {
            return;
        }
        button(event, ADVANCEMENTS).ifPresent(advancements -> button(event, STATISTICS).ifPresent(statistics -> {
            event.removeListener(advancements);
            statistics.setWidth(statistics.getRight() - advancements.getX());
            statistics.setX(advancements.getX());
        }));
        FEEDBACK.stream().map(key -> button(event, key)).flatMap(Optional::stream).findFirst().ifPresent(row -> {
            for (GuiEventListener listener : List.copyOf(event.getListenersList())) {
                if (listener instanceof AbstractWidget widget && widget.getY() == row.getY()) {
                    event.removeListener(widget);
                } else if (listener instanceof AbstractWidget widget && widget.getY() > row.getY()) {
                    widget.setY(widget.getY() - ROW);
                }
            }
        });
        button(event, MODS).ifPresent(mods -> BugReport.beside(event, mods, PAUSE_GAP));
    }

    private static Optional<Button> button(ScreenEvent.Init.Post event, String key) {
        return event.getListenersList().stream()
                .filter(listener -> listener instanceof Button button && button.getMessage().getContents() instanceof TranslatableContents contents && contents.getKey().equals(key))
                .map(Button.class::cast)
                .findFirst();
    }

    @SubscribeEvent
    static void burning(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.has(Things.BURN.get())) {
            event.getToolTip().add(Math.min(1, event.getToolTip().size()),
                    Component.translatable("tooltip.backcountry.burning", (int) Math.ceil(Lights.left(stack))).withStyle(ChatFormatting.GRAY));
        }
    }

    @SubscribeEvent
    static void hint(ItemTooltipEvent event) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem());
        String key = hintKey(id);
        if (I18n.exists(key)) {
            event.getToolTip().add(Math.min(1, event.getToolTip().size()), Component.translatable(key).withStyle(ChatFormatting.GRAY));
        }
    }

    static String hintKey(ResourceLocation id) {
        return "tooltip.backcountry.hint." + (id.getNamespace().equals(Backcountry.MODID) ? id.getPath() : id.getNamespace() + "." + id.getPath());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void weight(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty()) {
            return;
        }
        List<Component> lines = event.getToolTip();
        String mod = ModList.get().getModContainerById(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace()).map(container -> container.getModInfo().getDisplayName())
                .orElse("");
        int at = lines.size() > 1 && lines.getLast().getString().equals(mod) ? lines.size() - 1 : lines.size();
        double total = Load.kg(stack);
        if (stack.getCount() == 1) {
            lines.add(at, Component.translatable("tooltip.backcountry.weight", Words.weight(total)).withStyle(ChatFormatting.GRAY));
            return;
        }
        lines.add(at, Component.translatable("tooltip.backcountry.weight_total", Words.weight(total)).withStyle(ChatFormatting.GRAY));
        lines.add(at, Component.translatable("tooltip.backcountry.weight_each", stack.getCount(), Words.weight(Load.kg(stack.copyWithCount(1)))).withStyle(ChatFormatting.GRAY));
    }

    @SubscribeEvent
    static void tooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        Nutrition.of(stack).ifPresent(food -> {
            List<Component> lines = new ArrayList<>();
            lines.add((food.water() >= WATER_SHOWN ? Component.translatable("tooltip.backcountry.food_water", Words.kcal(food.kcal()), Words.grams(food.fat()), Words.litres(food.water()))
                    : Component.translatable("tooltip.backcountry.food", Words.kcal(food.kcal()), Words.grams(food.fat()))).withStyle(ChatFormatting.GRAY));
            if (food.raw()) {
                lines.add(Component.translatable("tooltip.backcountry.raw").withStyle(ChatFormatting.GRAY));
            }
            if (food.poisoning() > 0 && FieldNotes.plant(stack).filter(ClientState.notes::containsKey).isPresent()) {
                lines.add(Component.translatable("tooltip.backcountry.poisonous").withStyle(ChatFormatting.RED));
            } else if (ClientState.sickening.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString())) {
                lines.add(Component.translatable("tooltip.backcountry.sickened").withStyle(ChatFormatting.RED));
            }
            if (stack.is(Things.ANIMAL_FAT.get())) {
                lines.add(Component.translatable("tooltip.backcountry.render_fat").withStyle(ChatFormatting.GRAY));
            }
            spoilage(stack).ifPresent(lines::add);
            if (stack.has(Things.SMOKED.get())) {
                lines.add(Component.translatable("tooltip.backcountry.smoked").withStyle(ChatFormatting.GRAY));
            }
            if (stack.has(Things.DRIED.get())) {
                lines.add(Component.translatable("tooltip.backcountry.dried").withStyle(ChatFormatting.GRAY));
            }
            if (stack.has(Things.SALTED.get())) {
                lines.add(Component.translatable("tooltip.backcountry.salted").withStyle(ChatFormatting.GRAY));
            }
            if (stack.has(Things.CONTAMINATED.get())) {
                lines.add(Component.translatable("tooltip.backcountry.contaminated").withStyle(ChatFormatting.RED));
            }
            if (stack.has(Things.FOULED.get())) {
                lines.add(Component.translatable("tooltip.backcountry.fouled").withStyle(ChatFormatting.RED));
            }
            if (stack.has(Things.SPAWNED_OUT.get())) {
                lines.add(Component.translatable("tooltip.backcountry.spawned_out").withStyle(ChatFormatting.RED));
            }
            if (stack.has(Things.POISONED.get())) {
                lines.add(Component.translatable("tooltip.backcountry.poisoned").withStyle(ChatFormatting.RED));
            }
            if (Fish.frozenThrough(stack)) {
                lines.add(Component.translatable("tooltip.backcountry.frozen_through").withStyle(ChatFormatting.AQUA));
            }
            event.getToolTip().addAll(Math.min(1, event.getToolTip().size()), lines);
        });
        if (Nutrition.of(stack).isEmpty()) {
            spoilage(stack).ifPresent(line -> event.getToolTip().add(Math.min(1, event.getToolTip().size()), line));
        }
    }

    private static Optional<Component> spoilage(ItemStack stack) {
        if (Spoilage.spoiled(stack)) {
            return Optional.of(Component.translatable("tooltip.backcountry.spoiled").withStyle(ChatFormatting.RED));
        }
        double air = airWhereItLies();
        return Spoilage.daysLeft(stack, air).map(days -> (days > Balance.get().year().days()
                ? Component.translatable("tooltip.backcountry.keeps", Words.degrees(air))
                : Component.translatable("tooltip.backcountry.spoils", Words.days(days), Words.degrees(air))).withStyle(ChatFormatting.GRAY));
    }

    private static double airWhereItLies() {
        if (Minecraft.getInstance().screen instanceof AbstractContainerScreen<?> screen && screen.getMenu() instanceof CacheMenu cache) {
            Slot hovered = screen.getSlotUnderMouse();
            if (hovered != null && hovered.index < CacheEntity.SLOTS) {
                return cache.airC();
            }
        }
        return ClientState.view == BodyView.NONE ? ClientState.weather.airC() : ClientState.view.roomC();
    }

    @SubscribeEvent
    static void tooFull(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() == Minecraft.getInstance().player && !Minecraft.getInstance().player.isCreative() && !Minecraft.getInstance().player.isSpectator()
                && Metabolism.tooFull(ClientState.stomachKcal(), event.getItem())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void locked(ContainerScreenEvent.Render.Foreground event) {
        for (Slot slot : event.getContainerScreen().getMenu().slots) {
            if (slot instanceof Hotbar.BodySlot body && body.locked()) {
                event.getGuiGraphics().fill(slot.x, slot.y, slot.x + ITEM, slot.y + ITEM, Look.LOCKED);
            }
        }
    }

    @SubscribeEvent
    static void lockedTooltip(ScreenEvent.Render.Post event) {
        if (event.getScreen() instanceof AbstractContainerScreen<?> screen && screen.getSlotUnderMouse() instanceof Hotbar.BodySlot body
                && screen.getMenu().getCarried().isEmpty()) {
            body.needs().ifPresent(needs -> event.getGuiGraphics().renderTooltip(Minecraft.getInstance().font, needs, event.getMouseX(), event.getMouseY()));
        }
    }
}
