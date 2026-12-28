package com.qumara.mod.client;

import com.mojang.math.Axis;
import com.qumara.mod.Qumara;
import com.qumara.mod.Salto;
import com.qumara.mod.entity.QumaraEntity;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Agarre de Qumara (arrastre y barra) y brazos en primera persona al llevar la fruta. */
public class AgarreHud {
    private static QumaraEntity holder;

    public static void tick(Minecraft mc) {
        holder = null;
        if (mc.level == null || mc.player == null) return;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof QumaraEntity q && q.isAlive() && q.state() == QumaraEntity.GRAB && q.held() == mc.player.getId()) holder = q;
        }
        while (mc.options.keyJump.consumeClick()) {
            if (holder != null) ClientPlayNetworking.send(new Salto());
        }
        if (holder == null || mc.isPaused()) return;
        Vec3 to = holder.position().subtract(mc.player.position());
        double distance = Math.sqrt(to.x * to.x + to.z * to.z);
        if (distance > 9) {
            mc.player.setDeltaMovement(to.x / distance * 0.11, mc.player.getDeltaMovement().y, to.z / distance * 0.11);
        }
    }

    public static void render(GuiGraphics gui) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        int w = gui.guiWidth();
        int h = gui.guiHeight();
        if (mc.options.getCameraType().isFirstPerson() && mc.player.getMainHandItem().is(Qumara.PIMPOLLO_FLORAL)) {
            ResourceLocation skin = mc.player.getSkin().texture();
            for (int side = -1; side <= 1; side += 2) {
                gui.pose().pushPose();
                gui.pose().translate(w / 2f + side * w * 0.3f, h + 10f, 0);
                gui.pose().mulPose(Axis.ZP.rotationDegrees(side * 22f));
                int aw = h / 7;
                gui.blit(skin, -aw / 2, -h / 2, aw, h / 2, 44, 20, 4, 12, 64, 64);
                gui.pose().popPose();
            }
        }
        if (holder != null) {
            int done = holder.presses();
            int x = w / 2 - 60;
            int y = h / 2 + 30;
            gui.fill(x - 2, y - 2, x + 122, y + 16, 0xFF777777);
            gui.fill(x, y, x + 120, y + 14, 0xFFE9EEF5);
            gui.fill(x, y, x + 120 * done / QumaraEntity.PRESSES, y + 14, 0xFFFF5FB0);
            for (int side : new int[] {x - 9, x + 126}) {
                gui.fill(side, y, side + 3, y + 5, 0xFFD02020);
                gui.fill(side, y + 9, side + 3, y + 14, 0xFFD02020);
            }
            gui.drawCenteredString(mc.font, Component.translatable("qumara.soltar", done), w / 2, y + 22, 0xFFFFFF);
        }
    }
}
