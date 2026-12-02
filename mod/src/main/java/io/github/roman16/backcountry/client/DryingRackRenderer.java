package io.github.roman16.backcountry.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.roman16.backcountry.Backcountry;
import io.github.roman16.backcountry.food.DryingRackBlock;
import io.github.roman16.backcountry.food.DryingRackEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.model.data.ModelData;

public final class DryingRackRenderer implements BlockEntityRenderer<DryingRackEntity> {
    public static final ModelResourceLocation LEGS = ModelResourceLocation.standalone(Backcountry.id("block/drying_rack_legs"));
    private static final float SCALE = 0.375F;
    private static final float HANG_Y = 0.6875F;
    private static final float SPACING = 0.22F;
    private static final float QUARTER_TURN = 90;
    private static final double POST_REACH = 0.125;

    public DryingRackRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(DryingRackEntity rack, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = rack.getBlockState();
        pose.pushPose();
        if (state.getValue(DryingRackBlock.AXIS) == Direction.Axis.Z) {
            pose.translate(0.5F, 0, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(-QUARTER_TURN));
            pose.translate(-0.5F, 0, -0.5F);
        }
        for (int slot = 0; slot < DryingRackEntity.SLOTS; slot++) {
            ItemStack piece = rack.items().get(slot);
            if (piece.isEmpty()) {
                continue;
            }
            pose.pushPose();
            pose.translate(0.5F - 1.5F * SPACING + slot * SPACING, HANG_Y, 0.5F);
            pose.mulPose(Axis.ZP.rotationDegrees(2 * QUARTER_TURN));
            pose.scale(SCALE, SCALE, SCALE);
            Minecraft.getInstance().getItemRenderer().renderStatic(piece, ItemDisplayContext.FIXED, light, overlay, pose, buffers, rack.getLevel(), slot);
            pose.popPose();
        }
        int legs = state.getValue(DryingRackBlock.LEGS);
        if (legs == DryingRackEntity.FIRE_BELOW && rack.getLevel() != null) {
            pose.translate(0, -legs, 0);
            int below = LevelRenderer.getLightColor(rack.getLevel(), rack.getBlockPos().below(legs));
            Minecraft.getInstance().getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.cutout()), state,
                    Minecraft.getInstance().getModelManager().getModel(LEGS), 1, 1, 1, below, overlay, ModelData.EMPTY, RenderType.cutout());
        }
        pose.popPose();
    }

    @Override
    public AABB getRenderBoundingBox(DryingRackEntity rack) {
        return new AABB(rack.getBlockPos()).expandTowards(0, -DryingRackEntity.FIRE_BELOW, 0).inflate(POST_REACH, 0, POST_REACH);
    }
}
