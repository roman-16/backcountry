package io.github.roman16.backcountry.client;

import io.github.roman16.backcountry.Backcountry;
import io.github.roman16.backcountry.Balance;
import io.github.roman16.backcountry.Things;
import io.github.roman16.backcountry.body.Calendar;
import io.github.roman16.backcountry.fire.Lights;
import io.github.roman16.backcountry.gear.Unfinished;
import io.github.roman16.backcountry.hunt.Hunting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.entity.ChickenRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GrassColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;

@EventBusSubscriber(modid = Backcountry.MODID, value = Dist.CLIENT)
public final class ClientSetup {
    private static final float DRAW_TICKS = 20;
    private static final int BAR_WIDTH = 13;
    private static final int BAR_X = 2;
    private static final int BAR_Y = 13;
    private static final String INVMOVE = "invmove";
    private static final List<ResourceLocation> WILDFLOWERS_VIBRANT_JOURNEYS_LEAVES_UNTINTED = List.of(
            ResourceLocation.fromNamespaceAndPath("projectvibrantjourneys", "mixed_wildflowers"),
            ResourceLocation.fromNamespaceAndPath("projectvibrantjourneys", "white_wildflowers"));

    private ClientSetup() {}

    @SubscribeEvent
    static void screens(RegisterMenuScreensEvent event) {
        event.register(Things.FIRE_MENU.get(), FireScreen::new);
        event.register(Things.FOOD_CACHE_MENU.get(), CacheScreen::new);
        event.register(Things.SMOKER_MENU.get(), SmokerScreen::new);
        event.register(Things.COOKING_POT_MENU.get(), CookingPotScreen::new);
        event.register(Things.DRYING_RACK_MENU.get(), DryingRackScreen::new);
        event.register(Things.WOODPILE_MENU.get(), WoodpileScreen::new);
    }

    @SubscribeEvent
    static void colours(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> level == null || pos == null ? Look.WATER : BiomeColors.getAverageWaterColor(level, pos), Things.CAMP_POT_BLOCK.get());
        for (ResourceLocation wildflowers : WILDFLOWERS_VIBRANT_JOURNEYS_LEAVES_UNTINTED) {
            BuiltInRegistries.BLOCK.getOptional(wildflowers).ifPresent(block -> event.register(
                    (state, level, pos, tint) -> level == null || pos == null ? GrassColor.getDefaultColor() : BiomeColors.getAverageGrassColor(level, pos), block));
        }
    }

    @SubscribeEvent
    static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Things.GROUSE.get(), BirdRenderer::new);
        event.registerEntityRenderer(Things.LOON.get(), BirdRenderer::new);
        event.registerEntityRenderer(Things.PTARMIGAN.get(), BirdRenderer::new);
        event.registerEntityRenderer(Things.SLED_ENTITY.get(), SledRenderer::new);
        event.registerEntityRenderer(Things.CANOE_ENTITY.get(), CanoeRenderer::new);
        event.registerBlockEntityRenderer(Things.DRYING_RACK_ENTITY.get(), DryingRackRenderer::new);
    }

    @SubscribeEvent
    static void layers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer player) {
                player.addLayer(new HoodLayer(player, event.getEntityModels()));
            }
        }
    }

    @SubscribeEvent
    static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            CuriosRendererRegistry.register(Things.CANVAS_PACK.get(), () -> new WornRenderer(WornRenderer.Place.BACK));
            CuriosRendererRegistry.register(Things.HIDE_PACK.get(), () -> new WornRenderer(WornRenderer.Place.BACK));
            CuriosRendererRegistry.register(Things.BINOCULARS.get(), () -> new WornRenderer(WornRenderer.Place.CHEST));
            CuriosRendererRegistry.register(Things.HIDE_MITTENS.get(), () -> new WornRenderer(WornRenderer.Place.HANDS));
            CuriosRendererRegistry.register(Things.FUR_MITTENS.get(), () -> new WornRenderer(WornRenderer.Place.HANDS));
            CuriosRendererRegistry.register(Things.HEADLAMP.get(), () -> new WornRenderer(WornRenderer.Place.HEAD));
            for (Item bow : new Item[] {Things.LIGHT_HUNTING_BOW.get(), Things.HEAVY_HUNTING_BOW.get()}) {
                ItemProperties.register(bow, ResourceLocation.withDefaultNamespace("pull"), (stack, level, entity, seed) -> entity == null || entity.getUseItem() != stack ? 0
                        : (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / DRAW_TICKS);
                ItemProperties.register(bow, ResourceLocation.withDefaultNamespace("pulling"), (stack, level, entity, seed) -> entity != null && entity.isUsingItem()
                        && entity.getUseItem() == stack ? 1 : 0);
            }
            if (ModList.get().isLoaded(INVMOVE)) {
                InvMoveLink.register();
            }
        });
    }

    @SubscribeEvent
    static void rackLegs(ModelEvent.RegisterAdditional event) {
        event.register(DryingRackRenderer.LEGS);
    }

    @SubscribeEvent
    static void snowFills(ModelEvent.ModifyBakingResult event) {
        event.getModels().computeIfPresent(BlockModelShaper.stateToModelLocation(Things.SNOW_FILLED.get().defaultBlockState()), (location, model) -> new SnowFilledModel(model));
    }

    @SubscribeEvent
    static void unfinishedLooksMade(ModelEvent.ModifyBakingResult event) {
        event.getModels().computeIfPresent(ModelResourceLocation.inventory(Backcountry.id("unfinished")), (location, model) -> new BakedModelWrapper<>(model) {
            private final ItemOverrides made = new ItemOverrides() {
                @Override
                public BakedModel resolve(BakedModel unfinished, ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
                    Unfinished work = stack.get(Things.UNFINISHED.get());
                    return work == null ? unfinished : Minecraft.getInstance().getItemRenderer().getModel(work.made(), level, entity, seed);
                }
            };

            @Override
            public ItemOverrides getOverrides() {
                return made;
            }
        });
    }

    @SubscribeEvent
    static void decorations(RegisterItemDecorationsEvent event) {
        for (Item light : new Item[] {Items.TORCH, Items.LANTERN}) {
            event.register(light, (graphics, font, stack, x, y) -> {
                if (!stack.has(Things.BURN.get())) {
                    return false;
                }
                int width = Math.round(BAR_WIDTH * (float) (Lights.left(stack) / Lights.Kind.of(stack).orElseThrow().fullHours()));
                graphics.fill(RenderType.guiOverlay(), x + BAR_X, y + BAR_Y, x + BAR_X + BAR_WIDTH, y + BAR_Y + 2, Look.BAR_BACK);
                graphics.fill(RenderType.guiOverlay(), x + BAR_X, y + BAR_Y, x + BAR_X + width, y + BAR_Y + 1, Look.BURNING);
                return true;
            });
        }
    }

    static final class BirdRenderer extends ChickenRenderer {
        BirdRenderer(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(Chicken bird) {
            String name = bird.getType() == Things.LOON.get() ? "loon" : bird.getType() == Things.GROUSE.get() ? "grouse" : winter() ? "ptarmigan_winter" : "ptarmigan";
            return Backcountry.id("textures/entity/" + name + ".png");
        }

        private static boolean winter() {
            return Hunting.months(Calendar.date(ClientState.view.day()).getMonthValue(), Balance.get().director().whiteMonths());
        }
    }
}
