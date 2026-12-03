package io.github.roman16.backcountry.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.roman16.backcountry.Backcountry;
import io.github.roman16.backcountry.Things;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class HoodLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation HOOD = Backcountry.id("textures/models/armor/fur_parka_hood.png");
    private final HumanoidModel<AbstractClientPlayer> hood;

    public HoodLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent, EntityModelSet models) {
        super(parent);
        hood = new HumanoidModel<>(models.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR));
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partialTick,
            float ageInTicks, float netHeadYaw, float headPitch) {
        if (!hooded(player)) {
            return;
        }
        getParentModel().copyPropertiesTo(hood);
        hood.setAllVisible(false);
        hood.head.visible = true;
        hood.renderToBuffer(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(HOOD)), light, OverlayTexture.NO_OVERLAY);
    }

    private static boolean hooded(AbstractClientPlayer player) {
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        Minecraft minecraft = Minecraft.getInstance();
        boolean seenFromInside = player == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
        return player.getItemBySlot(EquipmentSlot.CHEST).is(Things.FUR_PARKA.get()) && (head.isEmpty() || head.is(Things.HEADLAMP.get())) && !seenFromInside;
    }
}
