package com.qumara.mod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.qumara.mod.Qumara;
import com.qumara.mod.entity.QumaraEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/** Barra de vida de Qumara con sus tres nudos. */
public class BossHud {
    private static final ResourceLocation FULL = Qumara.id("textures/gui/boss_full.png");
    private static final ResourceLocation EMPTY = Qumara.id("textures/gui/boss_empty.png");
    // Posiciones en la textura de 512x128: vida 0, 25, 50, 75 y 100 %
    private static final int[] FILL = {116, 207, 307, 406, 502};
    private static final int[][] KNOTS = {{189, 229}, {289, 328}, {388, 428}};

    public static void render(GuiGraphics gui) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.options.hideGui) return;
        QumaraEntity boss = null;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof QumaraEntity q && q.isAlive() && q.distanceTo(mc.player) < 80) boss = q;
        }
        if (boss == null || mc.getCameraEntity() != mc.player) return;
        float health = Math.max(0f, Math.min(1f, boss.getHealth() / boss.getMaxHealth()));
        int part = Math.min(3, (int) (health * 4));
        int cut = Math.round(FILL[part] + (FILL[part + 1] - FILL[part]) * (health * 4 - part));

        float scale = Math.min(0.5f, gui.guiWidth() * 0.6f / 512f);
        gui.pose().pushPose();
        gui.pose().translate(gui.guiWidth() / 2f - 256 * scale, 4, 0);
        gui.pose().scale(scale, scale, 1f);
        RenderSystem.enableBlend();
        draw(gui, EMPTY, 0, 0, 512, 128);
        draw(gui, FULL, 0, 0, cut, 128);
        for (int i = 0; i < 3; i++) {
            boolean passed = health <= (i + 1) * 0.25f + 0.002f;
            draw(gui, passed ? EMPTY : FULL, KNOTS[i][0], 40, KNOTS[i][1] - KNOTS[i][0], 62);
        }
        RenderSystem.disableBlend();
        gui.pose().popPose();
    }

    private static void draw(GuiGraphics gui, ResourceLocation texture, int x, int y, int w, int h) {
        gui.blit(texture, x, y, w, h, x, y, w, h, 512, 128);
    }
}
