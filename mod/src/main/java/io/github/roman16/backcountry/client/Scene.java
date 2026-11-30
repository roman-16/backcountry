package io.github.roman16.backcountry.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.roman16.backcountry.guide.Build;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.RenderTypeHelper;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11;

final class Scene {
    static final float PITCH = 30;
    static final float LEAST_PITCH = 5;
    static final float MOST_PITCH = 90;
    static final float MOST_ZOOM = 4;
    private static final float DEPTH = 512;
    private static final float EYE_LEAST = 1 / 16F;
    private static final float DROP_MILLIS = 250;
    private static final float DROP_BLOCKS = 1;
    private static final int LIGHT = 15;
    private static final Direction[] SIDES = {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null};
    private static final Direction.Axis[] AXES = Direction.Axis.values();

    record View(float yaw, float pitch, float zoom, boolean inside) {}

    private Scene() {}

    static void draw(GuiGraphics graphics, Build build, int index, View view, boolean marked, long steppedAt, int x, int y, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        Build.Step step = build.steps().get(index);
        BlockPos size = build.size();
        float across = (float) Math.sqrt(size.getX() * size.getX() + size.getZ() * size.getZ());
        float pitch = (float) Math.toRadians(view.pitch());
        float tall = size.getY() * Mth.cos(pitch) + across * Mth.sin(pitch);
        float scale = Math.min(width / across, height / tall) * view.zoom();
        Map<BlockPos, BlockState> shown = view.inside() && build.inside().isPresent() ? cut(step.blocks(), build.inside().get(), view) : step.blocks();
        Holder<Biome> biome = minecraft.level.getBiome(minecraft.player.blockPosition());
        Level level = new Level(shown, biome);
        float settled = marked ? Mth.clamp((Util.getMillis() - steppedAt) / DROP_MILLIS, 0, 1) : 1;
        float drop = DROP_BLOCKS * (1 - settled) * (1 - settled);
        boolean dropping = drop > 0;
        Level standing = dropping ? new Level(part(shown, step.added(), false), biome) : level;
        Level falling = dropping ? new Level(part(shown, step.added(), true), biome) : level;
        graphics.flush();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        graphics.enableScissor(x, y, x + width, y + height);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(x + width / 2F, y + height / 2F, DEPTH);
        pose.scale(scale, -scale, scale);
        pose.mulPose(Axis.XP.rotationDegrees(view.pitch()));
        pose.mulPose(Axis.YP.rotationDegrees(view.yaw()));
        pose.translate(-size.getX() / 2F, -size.getY() / 2F, -size.getZ() / 2F);
        MultiBufferSource buffers = graphics.bufferSource();
        RandomSource random = RandomSource.create();
        shown.forEach((cell, state) -> {
            boolean added = marked && step.added().contains(cell);
            pose.pushPose();
            if (added) {
                pose.translate(0, drop, 0);
            }
            block(pose, buffers, added ? falling : standing, cell, state, random);
            pose.popPose();
        });
        step.survivor().ifPresent(survivor -> survivor(pose, buffers, survivor));
        graphics.flush();
        if (marked) {
            pose.pushPose();
            pose.translate(0, drop, 0);
            outline(pose, buffers.getBuffer(RenderType.lines()), level, step.added());
            pose.popPose();
            graphics.flush();
        }
        pose.popPose();
        graphics.disableScissor();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }

    private static Map<BlockPos, BlockState> cut(Map<BlockPos, BlockState> blocks, BoundingBox room, View view) {
        Vector3f eye = new Vector3f(0, 0, 1).rotateX((float) -Math.toRadians(view.pitch())).rotateY((float) -Math.toRadians(view.yaw()));
        Map<BlockPos, BlockState> kept = new HashMap<>();
        blocks.forEach((cell, state) -> {
            boolean between = cell.getY() > room.maxY() || cell.getY() >= room.minY() && !room.isInside(cell)
                    && (near(eye.x(), cell.getX(), room.minX(), room.maxX()) || near(eye.z(), cell.getZ(), room.minZ(), room.maxZ()));
            if (!between) {
                kept.put(cell, state);
            }
        });
        return kept;
    }

    private static Map<BlockPos, BlockState> part(Map<BlockPos, BlockState> blocks, Set<BlockPos> added, boolean wanted) {
        Map<BlockPos, BlockState> part = new HashMap<>();
        blocks.forEach((cell, state) -> {
            if (added.contains(cell) == wanted) {
                part.put(cell, state);
            }
        });
        return part;
    }

    private static boolean near(float eye, int at, int least, int most) {
        return eye < -EYE_LEAST ? at < least : eye > EYE_LEAST && at > most;
    }

    private static void block(PoseStack pose, MultiBufferSource buffers, Level level, BlockPos cell, BlockState state, RandomSource random) {
        Minecraft minecraft = Minecraft.getInstance();
        BlockRenderDispatcher blocks = minecraft.getBlockRenderer();
        if (state.getRenderShape() == RenderShape.MODEL) {
            pose.pushPose();
            pose.translate(cell.getX(), cell.getY(), cell.getZ());
            BakedModel model = blocks.getBlockModel(state);
            long seed = state.getSeed(cell);
            random.setSeed(seed);
            for (RenderType type : model.getRenderTypes(state, random, ModelData.EMPTY)) {
                VertexConsumer consumer = buffers.getBuffer(RenderTypeHelper.getEntityRenderType(type, false));
                for (Direction side : SIDES) {
                    if (side != null && !Block.shouldRenderFace(state, level, cell, side, cell.relative(side))) {
                        continue;
                    }
                    random.setSeed(seed);
                    for (BakedQuad quad : model.getQuads(state, side, random, ModelData.EMPTY, type)) {
                        int tint = quad.isTinted() ? minecraft.getBlockColors().getColor(state, level, cell, quad.getTintIndex()) : -1;
                        consumer.putBulkData(pose.last(), quad, (tint >> 16 & 0xFF) / 255F, (tint >> 8 & 0xFF) / 255F, (tint & 0xFF) / 255F, 1, LightTexture.FULL_BRIGHT,
                                OverlayTexture.NO_OVERLAY);
                    }
                }
            }
            pose.popPose();
        }
        FluidState fluid = state.getFluidState();
        if (!fluid.isEmpty()) {
            blocks.renderLiquid(cell, level, new Posed(buffers.getBuffer(Sheets.translucentCullBlockSheet()), pose.last()), state, fluid);
        }
    }

    private static void survivor(PoseStack pose, MultiBufferSource buffers, Build.Survivor survivor) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        float bodyRot = player.yBodyRot;
        float bodyRotO = player.yBodyRotO;
        float headRot = player.yHeadRot;
        float headRotO = player.yHeadRotO;
        float yRot = player.getYRot();
        float yRotO = player.yRotO;
        float xRot = player.getXRot();
        float xRotO = player.xRotO;
        player.yBodyRot = player.yBodyRotO = player.yHeadRot = player.yHeadRotO = player.yRotO = survivor.facing();
        player.setYRot(survivor.facing());
        player.setXRot(0);
        player.xRotO = 0;
        EntityRenderDispatcher entities = minecraft.getEntityRenderDispatcher();
        entities.setRenderShadow(false);
        entities.render(player, survivor.at().x(), survivor.at().y(), survivor.at().z(), 0, 1, pose, buffers, LightTexture.FULL_BRIGHT);
        entities.setRenderShadow(true);
        player.yBodyRot = bodyRot;
        player.yBodyRotO = bodyRotO;
        player.yHeadRot = headRot;
        player.yHeadRotO = headRotO;
        player.setYRot(yRot);
        player.yRotO = yRotO;
        player.setXRot(xRot);
        player.xRotO = xRotO;
    }

    private static void outline(PoseStack pose, VertexConsumer lines, Level level, Set<BlockPos> added) {
        Set<BlockPos> whole = new HashSet<>();
        for (BlockPos cell : added) {
            BlockState state = level.getBlockState(cell);
            if (state.isAir()) {
                continue;
            }
            VoxelShape shape = state.getShape(level, cell);
            if (Block.isShapeFullBlock(shape)) {
                whole.add(cell);
            } else {
                box(pose, lines, (shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds()).move(cell));
            }
        }
        for (Direction.Axis axis : AXES) {
            Direction.Axis u = AXES[(axis.ordinal() + 1) % AXES.length];
            Direction.Axis v = AXES[(axis.ordinal() + 2) % AXES.length];
            Set<BlockPos> corners = new HashSet<>();
            for (BlockPos cell : whole) {
                for (int i = 0; i < 2; i++) {
                    for (int j = 0; j < 2; j++) {
                        corners.add(cell.relative(u, i).relative(v, j));
                    }
                }
            }
            for (BlockPos corner : corners) {
                boolean behind = whole.contains(corner.relative(u, -1).relative(v, -1));
                boolean alongU = whole.contains(corner.relative(v, -1));
                boolean alongV = whole.contains(corner.relative(u, -1));
                boolean ahead = whole.contains(corner);
                int count = (behind ? 1 : 0) + (alongU ? 1 : 0) + (alongV ? 1 : 0) + (ahead ? 1 : 0);
                if (count == 1 || count == 3 || count == 2 && behind == ahead) {
                    BlockPos end = corner.relative(axis, 1);
                    line(pose, lines, corner.getX(), corner.getY(), corner.getZ(), end.getX(), end.getY(), end.getZ());
                }
            }
        }
    }

    private static void box(PoseStack pose, VertexConsumer lines, AABB box) {
        double[] xs = {box.minX, box.maxX};
        double[] ys = {box.minY, box.maxY};
        double[] zs = {box.minZ, box.maxZ};
        for (double y : ys) {
            for (double z : zs) {
                line(pose, lines, xs[0], y, z, xs[1], y, z);
            }
        }
        for (double x : xs) {
            for (double z : zs) {
                line(pose, lines, x, ys[0], z, x, ys[1], z);
            }
            for (double y : ys) {
                line(pose, lines, x, y, zs[0], x, y, zs[1]);
            }
        }
    }

    private static void line(PoseStack pose, VertexConsumer lines, double fromX, double fromY, double fromZ, double toX, double toY, double toZ) {
        float dx = (float) (toX - fromX);
        float dy = (float) (toY - fromY);
        float dz = (float) (toZ - fromZ);
        float length = Mth.sqrt(dx * dx + dy * dy + dz * dz);
        lines.addVertex(pose.last(), (float) fromX, (float) fromY, (float) fromZ).setColor(Look.LCD_TEXT).setNormal(pose.last(), dx / length, dy / length, dz / length);
        lines.addVertex(pose.last(), (float) toX, (float) toY, (float) toZ).setColor(Look.LCD_TEXT).setNormal(pose.last(), dx / length, dy / length, dz / length);
    }

    private record Posed(VertexConsumer consumer, PoseStack.Pose pose) implements VertexConsumer {
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            Vector3f at = pose.pose().transformPosition(x, y, z, new Vector3f());
            consumer.addVertex(at.x(), at.y(), at.z()).setOverlay(OverlayTexture.NO_OVERLAY);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            consumer.setColor(red, green, blue, alpha);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            consumer.setUv(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            consumer.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            consumer.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            Vector3f normal = pose.normal().transform(x, y, z, new Vector3f());
            consumer.setNormal(normal.x(), normal.y(), normal.z());
            return this;
        }
    }

    private record Level(Map<BlockPos, BlockState> blocks, Holder<Biome> biome) implements BlockAndTintGetter {
        @Override
        public BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return blocks.getOrDefault(pos, Blocks.AIR.defaultBlockState());
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }

        @Override
        public int getHeight() {
            return Build.MOST_BLOCKS;
        }

        @Override
        public int getMinBuildHeight() {
            return 0;
        }

        @Override
        public float getShade(Direction direction, boolean shade) {
            return Minecraft.getInstance().level.getShade(direction, shade);
        }

        @Override
        public LevelLightEngine getLightEngine() {
            throw new UnsupportedOperationException("a build has no light engine");
        }

        @Override
        public int getBrightness(LightLayer layer, BlockPos pos) {
            return LIGHT;
        }

        @Override
        public int getRawBrightness(BlockPos pos, int darkening) {
            return LIGHT;
        }

        @Override
        public int getBlockTint(BlockPos pos, ColorResolver resolver) {
            return resolver.getColor(biome.value(), pos.getX(), pos.getZ());
        }
    }
}
