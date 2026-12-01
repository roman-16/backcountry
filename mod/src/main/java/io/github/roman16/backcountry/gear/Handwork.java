package io.github.roman16.backcountry.gear;

import io.github.roman16.backcountry.Backcountry;
import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.body.Activity;
import io.github.roman16.backcountry.body.Body;
import io.github.roman16.backcountry.body.Condition;
import io.github.roman16.backcountry.body.Exertion;
import io.github.roman16.backcountry.body.Metabolism;
import io.github.roman16.backcountry.body.Skill;
import io.github.roman16.backcountry.body.Spirits;
import io.github.roman16.backcountry.fire.Lights;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = Backcountry.MODID)
public final class Handwork {
    private static final int STEP_TICKS = 20;
    private static final int REPEAT_TICKS = 8;
    private static final int BAR = 10;
    private static final int QUIET_STEPS = 1;
    private static final double NUMB_SLOWDOWN = 2;
    private static final double STILL_BLOCKS = 0.125;
    private static final Map<UUID, Working> WORKING = new HashMap<>();
    private static final Map<UUID, Long> CLICKED = new HashMap<>();

    public enum Kind {
        BUILDING(Activity.BUILD, Balance.Work::building),
        CARVING(Activity.CARVE, Balance.Work::carving),
        KNOTTING(Activity.KNOT, Balance.Work::knotting),
        SEWING(Activity.SEW, Balance.Work::sewing);

        private final Activity activity;
        private final Function<Balance.Work, Map<String, Double>> crafts;

        Kind(Activity activity, Function<Balance.Work, Map<String, Double>> crafts) {
            this.activity = activity;
            this.crafts = crafts;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public Map<String, Double> crafts() {
            return crafts.apply(Balance.get().work());
        }
    }

    private enum Step {
        WORKING,
        LEVELLED,
        FINISHED
    }

    private static final class Working {
        private final ItemStack stack;
        private final Vec3 at;
        private int ticks;
        private int quiet;

        private Working(ItemStack stack, Vec3 at) {
            this.stack = stack;
            this.at = at;
        }
    }

    private Handwork() {}

    public static Optional<Kind> kind(ItemStack made) {
        String id = BuiltInRegistries.ITEM.getKey(made.getItem()).toString();
        return Arrays.stream(Kind.values()).filter(kind -> kind.crafts().containsKey(id)).findFirst();
    }

    public static double hours(ItemStack made) {
        String id = BuiltInRegistries.ITEM.getKey(made.getItem()).toString();
        return kind(made).map(kind -> kind.crafts().get(id)).orElse(0.0);
    }

    public static ItemStack unfinished(ItemStack made) {
        if (made.isEmpty() || kind(made).isEmpty()) {
            return made;
        }
        ItemStack work = new ItemStack(Things.UNFINISHED_ITEM.get());
        work.set(Things.UNFINISHED.get(), new Unfinished(made.copy(), 0));
        return work;
    }

    public static boolean working(ServerPlayer player) {
        return WORKING.containsKey(player.getUUID());
    }

    public static void clicked(ServerPlayer player) {
        long now = player.level().getGameTime();
        Long last = CLICKED.put(player.getUUID(), now);
        if (last != null && now - last <= REPEAT_TICKS) {
            return;
        }
        if (working(player)) {
            stop(player, true);
        } else {
            start(player);
        }
    }

    public static boolean lit(ServerPlayer player) {
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        return !HeadlampItem.dark(player.level(), BlockPos.containing(player.getEyePosition()))
                || head.getItem() instanceof HeadlampItem && HeadlampItem.charge(head) > 0
                || Lights.Kind.of(player.getOffhandItem()).isPresent();
    }

    public static double speed(ServerPlayer player) {
        Body body = Metabolism.body(player);
        return Skill.HANDCRAFT.speed(body) / (body.has(Condition.NUMB_HANDS) ? NUMB_SLOWDOWN : 1)
                * (Spirits.low(body.spirits) ? Balance.get().spirits().lowWorkSpeed() : 1);
    }

    private static void start(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (!held.has(Things.UNFINISHED.get())) {
            return;
        }
        if (!lit(player)) {
            player.displayClientMessage(Component.translatable("message.backcountry.too_dark_to_work"), true);
            return;
        }
        WORKING.put(player.getUUID(), new Working(held, player.position()));
        show(player, held);
    }

    public static void stop(ServerPlayer player, boolean told) {
        Working working = WORKING.remove(player.getUUID());
        if (working == null || !working.stack.has(Things.UNFINISHED.get())
                || working.ticks > 0 && advance(player, working.stack, working.ticks) == Step.FINISHED) {
            return;
        }
        if (told) {
            Unfinished work = working.stack.get(Things.UNFINISHED.get());
            player.displayClientMessage(Component.translatable("message.backcountry.work_stopped", work.made().getHoverName(), Math.round(work.share() * 100)), true);
        }
    }

    public static boolean work(ServerPlayer player, ItemStack stack, int ticks) {
        return advance(player, stack, ticks) == Step.FINISHED;
    }

    private static Step advance(ServerPlayer player, ItemStack stack, int ticks) {
        Unfinished work = stack.get(Things.UNFINISHED.get());
        double hours = ticks / Exertion.TICKS_AN_HOUR;
        kind(work.made()).ifPresent(kind -> Metabolism.effort(player, kind.activity, hours));
        int practised = practise(player, hours);
        double done = work.done() + hours * speed(player);
        if (done >= hours(work.made())) {
            finish(player, stack, work.made());
            Skill.HANDCRAFT.use(player, practised);
            return Step.FINISHED;
        }
        stack.set(Things.UNFINISHED.get(), new Unfinished(work.made(), (float) done));
        int before = Skill.HANDCRAFT.level(Metabolism.body(player));
        Skill.HANDCRAFT.use(player, practised);
        return Skill.HANDCRAFT.level(Metabolism.body(player)) > before ? Step.LEVELLED : Step.WORKING;
    }

    private static int practise(ServerPlayer player, double hours) {
        if (!Metabolism.lives(player)) {
            return 0;
        }
        Body body = Metabolism.body(player);
        double before = body.handworkHours;
        body.handworkHours += hours;
        return (int) body.handworkHours - (int) before;
    }

    private static void finish(ServerPlayer player, ItemStack stack, ItemStack made) {
        WORKING.remove(player.getUUID());
        Inventory inventory = player.getInventory();
        ItemStack result = made.copy();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            if (inventory.getItem(slot) == stack) {
                inventory.setItem(slot, result);
                break;
            }
        }
        result.onCraftedBy(player.level(), player, result.getCount());
        NeoForge.EVENT_BUS.post(new PlayerEvent.ItemCraftedEvent(player, result, new SimpleContainer(0)));
        player.displayClientMessage(Component.translatable("message.backcountry.work_finished", result.getHoverName()), true);
    }

    private static void show(ServerPlayer player, ItemStack stack) {
        Unfinished work = stack.get(Things.UNFINISHED.get());
        if (work == null) {
            return;
        }
        int filled = (int) Math.min(BAR, Math.floor(work.share() * BAR));
        kind(work.made()).ifPresent(kind -> player.displayClientMessage(Component.translatable("message.backcountry.work." + kind.id(), work.made().getHoverName(),
                "▮".repeat(filled) + "▯".repeat(BAR - filled)), true));
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            step(player);
        }
    }

    public static void step(ServerPlayer player) {
        Working working = WORKING.get(player.getUUID());
        if (working == null) {
            return;
        }
        Vec3 here = player.position();
        double movedX = here.x - working.at.x;
        double movedZ = here.z - working.at.z;
        if (player.getMainHandItem() != working.stack || player.isSleeping() || Metabolism.body(player).blackoutTicks > 0
                || movedX * movedX + movedZ * movedZ > STILL_BLOCKS * STILL_BLOCKS) {
            stop(player, true);
            return;
        }
        if (!lit(player)) {
            stop(player, false);
            player.displayClientMessage(Component.translatable("message.backcountry.too_dark_to_work"), true);
            return;
        }
        if (++working.ticks < STEP_TICKS) {
            return;
        }
        int ticks = working.ticks;
        working.ticks = 0;
        Step step = advance(player, working.stack, ticks);
        if (step == Step.LEVELLED) {
            working.quiet = QUIET_STEPS;
        } else if (step == Step.WORKING && working.quiet > 0) {
            working.quiet--;
        } else if (step == Step.WORKING) {
            show(player, working.stack);
        }
    }

    @SubscribeEvent
    static void hurt(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getNewDamage() > 0) {
            stop(player, true);
        }
    }

    @SubscribeEvent
    static void died(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            WORKING.remove(player.getUUID());
            CLICKED.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    static void left(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            stop(player, false);
            CLICKED.remove(player.getUUID());
        }
    }
}
