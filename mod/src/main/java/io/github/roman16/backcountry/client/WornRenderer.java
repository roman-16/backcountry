package io.github.roman16.backcountry.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.roman16.backcountry.Backcountry;
import io.github.roman16.backcountry.mixin.PlayerModelAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

public final class WornRenderer implements ICurioRenderer {
    private static final float BACK_SCALE = 0.625F;
    private static final float CHEST_SCALE = 0.375F;
    private static final float STRAP_BULK = 1.25F;
    private static final ModelPart STRAP = strap();
    private final Place place;

    public enum Place {
        BACK,
        CHEST,
        HANDS,
        HEAD
    }

    public WornRenderer(Place place) {
        this.place = place;
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack stack, SlotContext slot, PoseStack pose, RenderLayerParent<T, M> parent,
            MultiBufferSource buffers, int light, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!(parent.getModel() instanceof HumanoidModel<?> humanoid)) {
            return;
        }
        LivingEntity entity = slot.entity();
        switch (place) {
            case BACK -> draw(stack, entity, pose, buffers, light, humanoid.body, 0, 0.375F, 0.25F, BACK_SCALE);
            case CHEST -> draw(stack, entity, pose, buffers, light, humanoid.body, 0, 0.3125F, -0.1875F, CHEST_SCALE);
            case HEAD -> {
                VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(worn(stack)));
                pose.pushPose();
                ICurioRenderer.translateIfSneaking(pose, entity);
                ICurioRenderer.rotateIfSneaking(pose, entity);
                humanoid.head.translateAndRotate(pose);
                STRAP.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
            case HANDS -> {
                boolean slim = humanoid instanceof PlayerModel<?> player && ((PlayerModelAccessor) player).backcountry$slim();
                VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(worn(stack)));
                Mittens fit = entity.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? Mittens.BARE : Mittens.OVER_SLEEVES;
                mitten(pose, entity, humanoid.rightArm, slim ? fit.rightSlim : fit.right, buffer, light);
                mitten(pose, entity, humanoid.leftArm, slim ? fit.leftSlim : fit.left, buffer, light);
            }
        }
    }

    private static ResourceLocation worn(ItemStack stack) {
        return Backcountry.id("textures/entity/worn/" + BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath() + ".png");
    }

    private static void mitten(PoseStack pose, LivingEntity entity, ModelPart arm, ModelPart mitten, VertexConsumer buffer, int light) {
        pose.pushPose();
        ICurioRenderer.translateIfSneaking(pose, entity);
        ICurioRenderer.rotateIfSneaking(pose, entity);
        arm.translateAndRotate(pose);
        mitten.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    private static ModelPart strap() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("strap", CubeListBuilder.create().addBox(-4, -8, -4, 8, 8, 8, new CubeDeformation(STRAP_BULK)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32).bakeRoot().getChild("strap");
    }

    private enum Mittens {
        BARE(0.375F),
        OVER_SLEEVES(1.25F);

        private static final float HAND_TOP = 6;
        private static final float HAND_LENGTH = 4;
        private static final float DEPTH = 4;
        private final ModelPart right;
        private final ModelPart rightSlim;
        private final ModelPart left;
        private final ModelPart leftSlim;

        Mittens(float bulk) {
            right = bake(-3, 4, bulk);
            rightSlim = bake(-2, 3, bulk);
            left = bake(-1, 4, bulk);
            leftSlim = bake(-1, 3, bulk);
        }

        private static ModelPart bake(float left, float width, float bulk) {
            MeshDefinition mesh = new MeshDefinition();
            mesh.getRoot().addOrReplaceChild("mitten", CubeListBuilder.create().addBox(left, HAND_TOP, -DEPTH / 2, width, HAND_LENGTH, DEPTH, new CubeDeformation(bulk)),
                    PartPose.ZERO);
            return LayerDefinition.create(mesh, 16, 8).bakeRoot().getChild("mitten");
        }
    }

    private static void draw(ItemStack stack, LivingEntity entity, PoseStack pose, MultiBufferSource buffers, int light, ModelPart part, float x, float y, float z, float scale) {
        pose.pushPose();
        ICurioRenderer.translateIfSneaking(pose, entity);
        ICurioRenderer.rotateIfSneaking(pose, entity);
        part.translateAndRotate(pose);
        pose.translate(x, y, z);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        pose.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, entity.level(), entity.getId());
        pose.popPose();
    }
}
