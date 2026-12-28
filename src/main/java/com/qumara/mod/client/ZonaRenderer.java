package com.qumara.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.qumara.mod.Qumara;
import com.qumara.mod.entity.ZonaEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class ZonaRenderer extends EntityRenderer<ZonaEntity> {
    public ZonaRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public ResourceLocation getTextureLocation(ZonaEntity entity) { return Qumara.id("textures/entity/red.png"); }

    @Override
    public boolean shouldRender(ZonaEntity entity, Frustum frustum, double x, double y, double z) { return true; }

    @Override
    public void render(ZonaEntity zone, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float progress = Math.min(1f, (zone.tickCount + partialTick) / zone.life());
        GeoRenderer.drawDanger(pose, buffers, zone.radius(), progress);
    }
}
