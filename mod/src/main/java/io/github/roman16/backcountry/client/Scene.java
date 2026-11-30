package io.github.roman16.backcountry.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import io.github.roman16.backcountry.Backcountry;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.slf4j.Logger;

record Scene(String name, List<Step> steps, BlockPos size) {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<String, Optional<Scene>> LOADED = new HashMap<>();
    private static final float PITCH = 30;
    private static final float DEPTH = 400;
    private static final float FIT = 0.9F;

    record Step(Component caption, Map<BlockPos, BlockState> blocks) {}

    Component title() {
        return Component.translatable("scene.backcountry." + name);
    }

    static Optional<Scene> named(String name) {
        return LOADED.computeIfAbsent(name, Scene::load);
    }

    private static Optional<Scene> load(String name) {
        ResourceLocation at = Backcountry.id("scenes/" + name + ".json");
        try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(at)) {
            JsonArray steps = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("steps");
            Map<BlockPos, BlockState> built = new LinkedHashMap<>();
            List<Step> parsed = new ArrayList<>();
            int sizeX = 0;
            int sizeY = 0;
            int sizeZ = 0;
            for (int index = 0; index < steps.size(); index++) {
                for (JsonElement placed : steps.get(index).getAsJsonObject().getAsJsonArray("place")) {
                    JsonObject box = placed.getAsJsonObject();
                    BlockPos from = pos(box.getAsJsonArray("from"));
                    BlockPos to = box.has("to") ? pos(box.getAsJsonArray("to")) : from;
                    BlockState state = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), box.get("block").getAsString(), false).blockState();
                    for (BlockPos cell : BlockPos.betweenClosed(from, to)) {
                        if (state.isAir()) {
                            built.remove(cell);
                        } else {
                            built.put(cell.immutable(), state);
                        }
                        sizeX = Math.max(sizeX, cell.getX() + 1);
                        sizeY = Math.max(sizeY, cell.getY() + 1);
                        sizeZ = Math.max(sizeZ, cell.getZ() + 1);
                    }
                }
                parsed.add(new Step(Component.translatable("scene.backcountry." + name + "." + (index + 1)), Map.copyOf(built)));
            }
            return Optional.of(new Scene(name, List.copyOf(parsed), new BlockPos(sizeX, sizeY, sizeZ)));
        } catch (IOException | CommandSyntaxException | RuntimeException failed) {
            LOGGER.error("Scene {} failed: {}", name, failed.getMessage());
            return Optional.empty();
        }
    }

    private static BlockPos pos(JsonArray xyz) {
        return new BlockPos(xyz.get(0).getAsInt(), xyz.get(1).getAsInt(), xyz.get(2).getAsInt());
    }

    void draw(GuiGraphics graphics, int step, int x, int y, int width, int height, float yaw) {
        float across = (float) Math.sqrt(size.getX() * size.getX() + size.getZ() * size.getZ());
        float pitch = (float) Math.toRadians(PITCH);
        float tall = size.getY() * Mth.cos(pitch) + across * Mth.sin(pitch);
        float scale = Math.min(width / across, height / tall) * FIT;
        graphics.enableScissor(x, y, x + width, y + height);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x + width / 2F, y + height / 2F, DEPTH);
        pose.scale(scale, -scale, scale);
        pose.mulPose(Axis.XP.rotationDegrees(PITCH));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.translate(-size.getX() / 2F, -size.getY() / 2F, -size.getZ() / 2F);
        var blocks = Minecraft.getInstance().getBlockRenderer();
        steps.get(step).blocks().forEach((cell, state) -> {
            pose.pushPose();
            pose.translate(cell.getX(), cell.getY(), cell.getZ());
            blocks.renderSingleBlock(state, pose, graphics.bufferSource(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
            pose.popPose();
        });
        graphics.flush();
        pose.popPose();
        graphics.disableScissor();
    }
}
