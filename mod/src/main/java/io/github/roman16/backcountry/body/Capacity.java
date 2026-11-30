package io.github.roman16.backcountry.body;

import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.gear.Worn;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class Capacity {
    private static final double SLACK_KG = 1e-6;
    private static final int OFFHAND_BUTTON = 40;
    private static final int TICKS_A_SECOND = 20;

    private Capacity() {}

    public static boolean limited(Player player) {
        return !player.isCreative() && !player.isSpectator();
    }

    public static double roomKg(Player player) {
        return Balance.get().load().capacityKg() - Load.kg(player);
    }

    public static int fits(Player player, ItemStack stack) {
        if (stack.isEmpty() || !limited(player) || carried(player, stack)) {
            return stack.getCount();
        }
        double each = Load.kg(stack.copyWithCount(1));
        if (each <= 0) {
            return stack.getCount();
        }
        return (int) Math.max(0, Math.min(stack.getCount(), Math.floor((roomKg(player) + SLACK_KG) / each)));
    }

    public static boolean refusesSwap(Player player, Slot from, int button) {
        if (!limited(player) || from.container instanceof Inventory || !from.hasItem()) {
            return false;
        }
        Inventory inventory = player.getInventory();
        ItemStack out = button == OFFHAND_BUTTON ? player.getOffhandItem() : inventory.getItem(button);
        return Load.kg(from.getItem()) - Load.kg(out) > roomKg(player) + SLACK_KG;
    }

    public static void refuse(Player player) {
        if (!(player instanceof ServerPlayer server)) {
            return;
        }
        Body body = Metabolism.body(server);
        Balance.Load load = Balance.get().load();
        if (server.tickCount - body.loadWarnedAt >= load.warnSeconds() * TICKS_A_SECOND || server.tickCount < body.loadWarnedAt) {
            body.loadWarnedAt = server.tickCount;
            server.displayClientMessage(Component.translatable("message.backcountry.pack_full", Math.round(load.capacityKg())), true);
        }
    }

    private static boolean carried(Player player, ItemStack stack) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot) == stack) {
                return true;
            }
        }
        for (Worn worn : Worn.values()) {
            if (worn.get(player) == stack) {
                return true;
            }
        }
        for (Slot slot : player.containerMenu.slots) {
            if (slot.container instanceof Inventory && slot.getItem() == stack) {
                return true;
            }
        }
        return false;
    }
}
