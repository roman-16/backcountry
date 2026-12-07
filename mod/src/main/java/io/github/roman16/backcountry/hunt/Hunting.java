package io.github.roman16.backcountry.hunt;

import io.github.roman16.backcountry.Backcountry;
import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.body.Activity;
import io.github.roman16.backcountry.body.Body;
import io.github.roman16.backcountry.body.Calendar;
import io.github.roman16.backcountry.body.Metabolism;
import io.github.roman16.backcountry.body.Skill;
import io.github.roman16.backcountry.food.Seasons;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = Backcountry.MODID)
public final class Hunting {
    private static final double TICKS_AN_HOUR = 1000;
    private static final int TICKS_A_SECOND = 20;
    private static final int FULL_DRAW_TICKS = 20;
    private static final int SNAP_PARTICLES = 8;
    private static final int CLIMB = 3;
    private static final int FLEE_HEIGHT = 7;
    private static final ResourceLocation TOUGH = Backcountry.id("tough");

    private Hunting() {}

    public static boolean months(int month, List<Double> range) {
        int first = range.get(0).intValue();
        int last = range.get(1).intValue();
        return first <= last ? month >= first && month <= last : month >= first || month <= last;
    }

    public static boolean season(Level level, Animal.Season season) {
        return months(Seasons.month(level), range(season));
    }

    private static List<Double> range(Animal.Season season) {
        Balance.Seasons seasons = Balance.get().seasons();
        return season == Animal.Season.RUT ? seasons.rutMonths() : seasons.feedingMonths();
    }

    public static boolean begins(int day, Animal.Season season) {
        return months(Calendar.date(day).getMonthValue(), range(season)) && !months(Calendar.date(day - 1).getMonthValue(), range(season));
    }

    public static boolean white(Level level) {
        return months(Seasons.month(level), Balance.get().director().whiteMonths());
    }

    public static double strength(Player player) {
        Balance.Hunting hunting = Balance.get().hunting();
        Body body = Metabolism.body(player);
        double extraction = Balance.get().body().extractionBmi();
        double built = (body.bmi() - extraction) / (hunting.strongBmi() - extraction);
        double rested = body.energy / hunting.strongEnergy();
        return Math.max(0, Math.min(1, built)) * Math.max(0, Math.min(1, rested));
    }

    @SubscribeEvent
    static void scraped(PlayerEvent.ItemCraftedEvent event) {
        if (event.getCrafting().is(Things.SCRAPED_HIDE.get()) && !event.getEntity().level().isClientSide) {
            Metabolism.effortMinutes(event.getEntity(), Activity.SCRAPE, Balance.get().effort().scrapeMinutes() * Skill.BUTCHERING.effort(Metabolism.body(event.getEntity())));
            if (event.getEntity() instanceof ServerPlayer player) {
                Skill.BUTCHERING.use(player, 1);
            }
        }
    }

    @SubscribeEvent
    static void loosed(ArrowLooseEvent event) {
        if (event.getBow().getItem() instanceof HuntingBowItem) {
            Body body = Metabolism.body(event.getEntity());
            int charge = (int) Math.round(event.getCharge() * Skill.ARCHERY.speed(body));
            event.setCharge(charge);
            if (charge >= FULL_DRAW_TICKS && event.getEntity() instanceof ServerPlayer player) {
                Skill.ARCHERY.use(player, 1);
            }
        }
        if (event.getBow().getItem() instanceof HuntingBowItem bow && bow.heavy()) {
            int drawn = Math.max(1, (int) Math.floor(FULL_DRAW_TICKS * strength(event.getEntity())));
            if (event.getCharge() > drawn && event.getEntity() instanceof ServerPlayer player) {
                boolean tired = Metabolism.body(player).energy < Balance.get().hunting().strongEnergy();
                player.displayClientMessage(Component.translatable(tired ? "message.backcountry.bow_tired" : "message.backcountry.bow_thin"), true);
            }
            event.setCharge(Math.min(event.getCharge(), drawn));
        }
    }

    private static double recovered(double chance, AbstractArrow arrow) {
        if (!(arrow.getOwner() instanceof Player archer)) {
            return chance;
        }
        return chance + (1 - chance) * (1 - Skill.ARCHERY.effort(Metabolism.body(archer)));
    }

    @SubscribeEvent
    static void struck(ProjectileImpactEvent event) {
        if (event.getProjectile() instanceof AbstractArrow arrow && arrow.level() instanceof ServerLevel level && event.getRayTraceResult().getType() == HitResult.Type.BLOCK
                && arrow.getPickupItemStackOrigin().getItem() instanceof HuntArrowItem kind && level.random.nextDouble() >= recovered(kind.fromBlocks(), arrow)) {
            level.playSound(null, arrow.getX(), arrow.getY(), arrow.getZ(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1, 1);
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, arrow.getPickupItemStackOrigin()), arrow.getX(), arrow.getY(), arrow.getZ(), SNAP_PARTICLES, 0.1, 0.1, 0.1, 0.05);
            arrow.discard();
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void hit(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        Optional<Animal> animal = Animal.of(target.getType());
        if (animal.isEmpty() || target.level().isClientSide) {
            return;
        }
        DamageSource source = event.getSource();
        Entity direct = source.getDirectEntity();
        Optional<UUID> hunter = source.getEntity() instanceof Player player ? Optional.of(player.getUUID()) : Optional.empty();
        Balance.Hunting hunting = Balance.get().hunting();
        if (direct instanceof AbstractArrow arrow) {
            ItemStack shot = arrow.getPickupItemStackOrigin();
            if (shot.getItem() instanceof HuntArrowItem kind && target.getRandom().nextDouble() < recovered(kind.fromAnimals(), arrow)) {
                target.setData(Things.WOUND, target.getData(Things.WOUND).pierced(shot));
            }
        }
        if (animal.get().kg() < hunting.organKg() || !(source.getEntity() instanceof Player)) {
            return;
        }
        boolean vital = false;
        if (direct instanceof AbstractArrow arrow && !(arrow.getPickupItemStackOrigin().getItem() instanceof HuntArrowItem kind && kind.blunt())) {
            double height = (arrow.getY() - target.getY()) / target.getBbHeight();
            vital = height >= animal.get().vital().get(0) && height <= animal.get().vital().get(1);
        }
        Optional<Animal.Tough> tough = animal.get().tough();
        if (vital && tough.isPresent()) {
            boolean heavy = direct instanceof AbstractArrow arrow && arrow.getData(Things.HEAVY_ARROW);
            Wound struck = target.getData(Things.WOUND).struckChest(heavy ? hunting.heavyChestHit() : 1);
            if (struck.chestHits() >= tough.get().chestHits()) {
                event.setAmount(Math.max(event.getAmount(), target.getHealth() + target.getAbsorptionAmount() + 1));
                return;
            }
            target.setData(Things.WOUND, struck.bleed(target.level().getGameTime() + (long) (hunting.fatalHours() * TICKS_AN_HOUR), hunter));
            provoke(target, source);
            return;
        }
        if (vital) {
            event.setAmount(Math.max(event.getAmount(), target.getHealth() + target.getAbsorptionAmount() + 1));
            return;
        }
        if (tough.isPresent()) {
            provoke(target, source);
            return;
        }
        event.setAmount(event.getAmount() * (float) hunting.woundShare());
        long until = target.level().getGameTime() + (long) (hunting.bleedHours() * TICKS_AN_HOUR);
        target.setData(Things.WOUND, target.getData(Things.WOUND).bleed(until, hunter));
        if (source.getEntity() instanceof ServerPlayer player) {
            boolean runs = target instanceof PathfinderMob runner && runs(runner) && player.distanceTo(target) <= hunting.fleeBlocks();
            player.displayClientMessage(Component.translatable(runs ? "message.backcountry.wounded" : "message.backcountry.wounded_far"), true);
        }
    }

    private static void provoke(LivingEntity target, DamageSource source) {
        if (target instanceof Mob bear && source.getEntity() instanceof Player player) {
            Bears.provoke(bear, player);
        }
    }

    @SubscribeEvent
    static void toughened(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity living)) {
            return;
        }
        Animal.of(living.getType()).flatMap(Animal::tough).ifPresent(tough -> {
            AttributeInstance health = living.getAttribute(Attributes.MAX_HEALTH);
            if (health != null && !health.hasModifier(TOUGH)) {
                health.addPermanentModifier(new AttributeModifier(TOUGH, tough.health() - 1, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
                living.setHealth(living.getMaxHealth());
            }
            AttributeInstance attack = living.getAttribute(Attributes.ATTACK_DAMAGE);
            if (attack != null) {
                attack.addOrReplacePermanentModifier(new AttributeModifier(TOUGH, tough.attack() - 1, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        });
    }

    @SubscribeEvent
    static void bleed(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity animal) || animal.level().isClientSide || !animal.hasData(Things.WOUND) || animal.tickCount % TICKS_A_SECOND != 0) {
            return;
        }
        Wound wound = animal.getData(Things.WOUND);
        if (!wound.bleeding() || !animal.isAlive()) {
            return;
        }
        ServerLevel level = (ServerLevel) animal.level();
        if (animal instanceof PathfinderMob fleeing && runs(fleeing)) {
            wound.hunter().map(level::getEntity).ifPresent(hunter -> flee(fleeing, hunter));
        }
        if (level.random.nextDouble() < Balance.get().hunting().bloodChance()) {
            BlockPos feet = animal.blockPosition();
            if (level.getBlockState(feet).canBeReplaced() && level.getFluidState(feet).isEmpty() && level.getBlockState(feet.below()).isFaceSturdy(level, feet.below(), Direction.UP)
                    && !level.getBlockState(feet).is(Things.BLOOD.get())) {
                level.setBlockAndUpdate(feet, Things.BLOOD.get().defaultBlockState());
            }
        }
        if (level.getGameTime() >= wound.bleedsOutAt()) {
            Entity hunter = wound.hunter().map(level::getEntity).orElse(null);
            DamageSource bledOut = hunter instanceof Player player ? level.damageSources().playerAttack(player) : level.damageSources().generic();
            animal.hurt(bledOut, Float.MAX_VALUE);
        }
    }

    private static boolean runs(PathfinderMob animal) {
        return Animal.of(animal.getType()).flatMap(Animal::tough).isEmpty() && (animal.getTarget() == null || !Wolves.fightBack(animal));
    }

    private static void flee(PathfinderMob animal, Entity hunter) {
        Balance.Hunting hunting = Balance.get().hunting();
        double reach = hunting.fleeBlocks();
        if (animal.distanceToSqr(hunter) > reach * reach) {
            return;
        }
        animal.setTarget(null);
        BlockPos heading = animal.getNavigation().getTargetPos();
        if (!animal.getNavigation().isDone() && heading != null && heading.distToCenterSqr(hunter.position()) > animal.distanceToSqr(hunter)) {
            return;
        }
        Vec3 away = DefaultRandomPos.getPosAway(animal, hunting.fleeBlocks() / 2, FLEE_HEIGHT, hunter.position());
        if (away != null) {
            animal.getNavigation().moveTo(away.x, away.y, away.z, hunting.fleeSpeed());
        }
    }

    private static BlockPos resting(ServerLevel level, BlockPos death) {
        BlockPos at = death;
        for (int climb = 0; climb < CLIMB && !(level.getBlockState(at).canBeReplaced()); climb++) {
            at = at.above();
        }
        while (level.getFluidState(at).is(FluidTags.WATER) && level.getFluidState(at.above()).is(FluidTags.WATER)) {
            at = at.above();
        }
        while (!level.getFluidState(at).is(FluidTags.WATER) && at.getY() > level.getMinBuildHeight() && level.getBlockState(at).canBeReplaced()
                && level.getBlockState(at.below()).canBeReplaced()) {
            at = at.below();
        }
        return at;
    }

    @SubscribeEvent
    static void died(LivingDropsEvent event) {
        LivingEntity dead = event.getEntity();
        if (Animal.of(dead.getType()).isEmpty() || !(dead.level() instanceof ServerLevel level)) {
            return;
        }
        event.setCanceled(true);
        if (Animal.of(dead.getType()).get().cuts().isEmpty()) {
            if (event.getSource().getEntity() instanceof ServerPlayer hunter) {
                hunter.displayClientMessage(Component.translatable("message.backcountry.nothing_to_take", dead.getType().getDescription()), true);
            }
            return;
        }
        BlockPos at = resting(level, dead.blockPosition());
        BlockState carcass = Things.CARCASS.get().defaultBlockState();
        if (level.getBlockState(at).canBeReplaced() && level.setBlockAndUpdate(at, carcass) && level.getBlockEntity(at) instanceof CarcassEntity entity) {
            entity.hold(dead.getType(), dead.getData(Things.WOUND).arrows(), 0);
        }
    }
}
