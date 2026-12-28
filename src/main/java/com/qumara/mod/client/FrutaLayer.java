package com.qumara.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.qumara.mod.Qumara;
import java.util.Map;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** El Pimpollo Floral se ve encima de la cabeza de quien lo lleva. */
public class FrutaLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public FrutaLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) { super(parent); }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float swing,
                       float amount, float partialTick, float age, float headYaw, float headPitch) {
        if (!player.getMainHandItem().is(Qumara.PIMPOLLO_FLORAL) && !player.getOffhandItem().is(Qumara.PIMPOLLO_FLORAL)) return;
        pose.pushPose();
        pose.translate(0f, -0.55f, 0f);
        pose.mulPose(Axis.XP.rotationDegrees(180f));
        pose.scale(0.7f / 16f, 0.7f / 16f, 0.7f / 16f);
        GeoModel.get("floral").render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(Qumara.id("textures/entity/floral.png"))),
                light, OverlayTexture.NO_OVERLAY, "", 0f, Map.of());
        pose.popPose();
    }
}
