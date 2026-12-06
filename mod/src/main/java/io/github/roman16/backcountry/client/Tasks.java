package io.github.roman16.backcountry.client;

import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.guide.Chapter;
import io.github.roman16.backcountry.guide.GuideView;
import io.github.roman16.backcountry.guide.Task;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

final class Tasks {
    private static final float CLICK_PITCH = 1.6F;
    private static final float CLICK_VOLUME = 0.25F;
    private static final Component DONE = Component.translatable("toast.backcountry.task_done");
    private static final Component WHAT_WAS_THAT = Component.translatable("toast.backcountry.what_was_that");
    private static final Component SEE_TASKS = Component.translatable("toast.backcountry.see_tasks");

    private Tasks() {}

    static void compare(GuideView before, GuideView after) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean ticked = false;
        for (Task task : Task.values()) {
            int gained = after.steps().get(task.ordinal()) & ~before.steps().get(task.ordinal());
            if (gained == 0) {
                continue;
            }
            if (after.done(task)) {
                minecraft.getToasts().addToast(new MessengerToast(DONE, task.title(), task.icon()));
            } else {
                ticked = true;
            }
        }
        if (!before.started(Chapter.ARULAAQ) && after.started(Chapter.ARULAAQ)) {
            minecraft.getToasts().addToast(new MessengerToast(WHAT_WAS_THAT, SEE_TASKS, new ItemStack(Things.SATELLITE_MESSENGER.get())));
        }
        if (ticked) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), CLICK_PITCH, CLICK_VOLUME));
        }
    }
}
