package com.qumara.mod.client;

import com.qumara.mod.Qumara;
import com.qumara.mod.entity.AzaleaEntity;
import com.qumara.mod.entity.BombaEntity;
import com.qumara.mod.entity.BulboEntity;
import com.qumara.mod.entity.PimpolloEntity;
import com.qumara.mod.entity.QumaraEntity;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public class QumaraClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(Qumara.BOSS, ctx -> new GeoRenderer<QumaraEntity>(ctx, "qumara", 5.0f));
        EntityRendererRegistry.register(Qumara.BULBO, ctx -> new GeoRenderer<BulboEntity>(ctx, "bulbo", 0.8f));
        EntityRendererRegistry.register(Qumara.AZALEA, ctx -> new GeoRenderer<AzaleaEntity>(ctx, "azalea", 0.9f));
        EntityRendererRegistry.register(Qumara.PIMPOLLO, ctx -> new GeoRenderer<PimpolloEntity>(ctx, "pimpollo", 1.6f));
        EntityRendererRegistry.register(Qumara.BOMBA, ctx -> new GeoRenderer<BombaEntity>(ctx, "bomba", 0.7f));
        EntityRendererRegistry.register(Qumara.BULBA, ctx -> new GeoRenderer<com.qumara.mod.entity.BulbaEntity>(ctx, "bulba", 1.0f));
        EntityRendererRegistry.register(Qumara.FLORAL, ctx -> new GeoRenderer<com.qumara.mod.entity.FloralEntity>(ctx, "floral", 0.7f));
        EntityRendererRegistry.register(Qumara.ZONA, ZonaRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback.EVENT.register(
                (type, renderer, helper, context) -> {
                    if (renderer instanceof net.minecraft.client.renderer.entity.player.PlayerRenderer player) {
                        helper.register(new FrutaLayer(player));
                    }
                });
        ClientTickEvents.END_CLIENT_TICK.register(AgarreHud::tick);
        ClientTickEvents.END_CLIENT_TICK.register(Cinematic::tick);
        HudRenderCallback.EVENT.register((gui, delta) -> {
            BossHud.render(gui);
            AgarreHud.render(gui);
            Cinematic.overlay(gui);
        });
    }
}
