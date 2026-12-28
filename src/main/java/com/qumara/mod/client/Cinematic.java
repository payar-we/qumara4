package com.qumara.mod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.qumara.mod.Qumara;
import com.qumara.mod.entity.QumaraEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

/** Cinematica de aparicion: una camara falsa gira alrededor del boss. */
public class Cinematic {
    private static QumaraEntity boss;
    private static ArmorStand camera;
    private static int lastSeen = -1;
    private static boolean hidden;

    public static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            if (boss != null) mc.options.hideGui = hidden;
            boss = null;
            camera = null;
            return;
        }
        if (mc.isPaused()) return;
        if (boss == null) {
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e instanceof QumaraEntity q && q.getId() != lastSeen && q.isAlive()
                        && q.state() == QumaraEntity.INTRO && q.stateTicks < 40 && q.distanceTo(mc.player) < 64) {
                    boss = q;
                    lastSeen = q.getId();
                    camera = new ArmorStand(mc.level, q.getX(), q.getY(), q.getZ());
                    move(true);
                    mc.setCameraEntity(camera);
                    hidden = mc.options.hideGui;
                    mc.options.hideGui = true; // sin armas, efectos ni barras
                    break;
                }
            }
            return;
        }
        boolean finished = boss.isRemoved() || boss.state() != QumaraEntity.INTRO
                || !mc.player.isAlive();
        if (finished) {
            mc.setCameraEntity(mc.player);
            mc.options.hideGui = hidden;
            boss = null;
            camera = null;
            return;
        }
        move(false);
    }

    private static void move(boolean first) {
        float p = Mth.clamp(boss.stateTicks / (float) QumaraEntity.INTRO_TICKS, 0f, 1f);
        float front = (boss.getYRot() + 90f) * Mth.DEG_TO_RAD;
        boolean roar = boss.stateTicks >= 200 && boss.stateTicks < 250;
        float angle = roar ? front : front + Mth.sin(p * Mth.PI * 1.5f) * 1.0f;
        float radius = roar ? 9f : Mth.lerp(p, 19f, 15f);
        double height = roar ? 9.0 : Mth.lerp(p, 4.0f, 10.0f);
        Vec3 look = boss.position().add(0, roar ? 9.0 : 8.0, 0);
        Vec3 eye = boss.position().add(Mth.cos(angle) * radius, height, Mth.sin(angle) * radius);
        if (roar) eye = eye.add((boss.level().random.nextFloat() - 0.5f) * 0.3, (boss.level().random.nextFloat() - 0.5f) * 0.3, 0);
        // Si hay una pared en medio, acerca la camara
        var hit = boss.level().clip(new net.minecraft.world.level.ClipContext(look, eye,
                net.minecraft.world.level.ClipContext.Block.VISUAL,
                net.minecraft.world.level.ClipContext.Fluid.NONE, boss));
        eye = look.add(hit.getLocation().subtract(look).scale(0.9));
        Vec3 d = look.subtract(eye);
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90f;
        float pitch = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
        double y = eye.y - camera.getEyeHeight();

        float oldYaw = first ? yaw : camera.getYRot();
        camera.xo = first ? eye.x : camera.getX();
        camera.yo = first ? y : camera.getY();
        camera.zo = first ? eye.z : camera.getZ();
        camera.xOld = camera.xo;
        camera.yOld = camera.yo;
        camera.zOld = camera.zo;
        camera.xRotO = first ? pitch : camera.getXRot();
        yaw = oldYaw + Mth.wrapDegrees(yaw - oldYaw);
        camera.yRotO = oldYaw;
        camera.yHeadRotO = oldYaw;
        camera.setPos(eye.x, y, eye.z);
        camera.setYRot(yaw);
        camera.setXRot(pitch);
        camera.yHeadRot = yaw;
    }

    public static void overlay(GuiGraphics gui) {
        if (boss == null) return;
        Minecraft mc = Minecraft.getInstance();
        int w = gui.guiWidth();
        int h = gui.guiHeight();
        RenderSystem.enableBlend();
        if (boss.stateTicks >= 205 && boss.stateTicks < 270) {
            gui.blit(Qumara.id("textures/gui/baba.png"), 0, 0, w, h, 0f, 0f, 256, 144, 256, 144);
        }
        if (boss.stateTicks >= 245) {
            int lw = h / 2;
            int lh = lw * 115 / 132;
            gui.blit(Qumara.id("textures/gui/logo.png"), (w - lw) / 2, h - lh - 10, lw, lh, 0f, 0f, 132, 115, 132, 115);
        }
        RenderSystem.disableBlend();
    }
}
