package com.qumara.mod.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.qumara.mod.Qumara;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

/** Carga los modelos de Blockbench convertidos a JSON y los dibuja con sus animaciones. */
public class GeoModel {
    private static final Map<String, GeoModel> CACHE = new HashMap<>();

    private record Key(float t, float x, float y, float z, boolean smooth) { }
    private record Anim(float length, boolean loop, Map<Integer, Map<String, List<Key>>> bones) { }
    private record Quad(float[][] pos, float[][] uv, float nx, float ny, float nz) { }
    private record Cube(float[] origin, float[] rot, List<Quad> quads) { }

    private static final class Bone {
        String name;
        float[] pivot, rot;
        final List<Cube> cubes = new ArrayList<>();
        final List<Integer> children = new ArrayList<>();
    }

    private final List<Bone> bones = new ArrayList<>();
    private final Map<String, Anim> anims = new HashMap<>();

    public static GeoModel get(String name) {
        return CACHE.computeIfAbsent(name, GeoModel::load);
    }

    private static float[] vec(JsonElement e) {
        JsonArray a = e.getAsJsonArray();
        float[] out = new float[a.size()];
        for (int i = 0; i < out.length; i++) out[i] = a.get(i).getAsFloat();
        return out;
    }

    private static GeoModel load(String name) {
        try (Reader reader = Minecraft.getInstance().getResourceManager()
                .openAsReader(Qumara.id("geo/" + name + ".json"))) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            float tw = root.get("tw").getAsFloat();
            float th = root.get("th").getAsFloat();
            GeoModel model = new GeoModel();
            for (JsonElement element : root.getAsJsonArray("bones")) {
                JsonObject b = element.getAsJsonObject();
                Bone bone = new Bone();
                bone.name = b.get("n").getAsString();
                bone.pivot = vec(b.get("o"));
                bone.rot = vec(b.get("r"));
                for (JsonElement c : b.getAsJsonArray("c")) bone.cubes.add(cube(c.getAsJsonObject(), tw, th));
                int parent = b.get("p").getAsInt();
                if (parent >= 0) model.bones.get(parent).children.add(model.bones.size());
                model.bones.add(bone);
            }
            for (var entry : root.getAsJsonObject("anims").entrySet()) {
                JsonObject a = entry.getValue().getAsJsonObject();
                Map<Integer, Map<String, List<Key>>> tracks = new HashMap<>();
                for (var bone : a.getAsJsonObject("bones").entrySet()) {
                    Map<String, List<Key>> channels = new HashMap<>();
                    for (var channel : bone.getValue().getAsJsonObject().entrySet()) {
                        List<Key> keys = new ArrayList<>();
                        for (JsonElement k : channel.getValue().getAsJsonArray()) {
                            float[] v = vec(k);
                            keys.add(new Key(v[0], v[1], v[2], v[3], v[4] > 0));
                        }
                        channels.put(channel.getKey(), keys);
                    }
                    tracks.put(Integer.parseInt(bone.getKey()), channels);
                }
                model.anims.put(entry.getKey(),
                        new Anim(a.get("len").getAsFloat(), a.get("loop").getAsBoolean(), tracks));
            }
            return model;
        } catch (Exception e) {
            System.err.println("[qumara] No se pudo cargar el modelo " + name + ": " + e);
            return new GeoModel();
        }
    }

    private static Cube cube(JsonObject c, float tw, float th) {
        float[] f = vec(c.get("f")), t = vec(c.get("t"));
        float x0 = f[0], y0 = f[1], z0 = f[2], x1 = t[0], y1 = t[1], z1 = t[2];
        // Esquinas de cada cara: arriba-izq, arriba-der, abajo-der, abajo-izq (vistas desde fuera)
        float[][][] corners = {
            {{x1, y1, z0}, {x0, y1, z0}, {x0, y0, z0}, {x1, y0, z0}},
            {{x1, y1, z1}, {x1, y1, z0}, {x1, y0, z0}, {x1, y0, z1}},
            {{x0, y1, z1}, {x1, y1, z1}, {x1, y0, z1}, {x0, y0, z1}},
            {{x0, y1, z0}, {x0, y1, z1}, {x0, y0, z1}, {x0, y0, z0}},
            {{x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}},
            {{x0, y0, z1}, {x1, y0, z1}, {x1, y0, z0}, {x0, y0, z0}}
        };
        float[][] normals = {{0, 0, -1}, {1, 0, 0}, {0, 0, 1}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}};
        List<Quad> quads = new ArrayList<>();
        JsonArray faces = c.getAsJsonArray("uv");
        for (int i = 0; i < 6; i++) {
            if (faces.get(i).isJsonNull()) continue;
            float[] u = vec(faces.get(i));
            float[][] uv = {{u[0] / tw, u[1] / th}, {u[2] / tw, u[1] / th}, {u[2] / tw, u[3] / th}, {u[0] / tw, u[3] / th}};
            int turns = ((int) u[4] / 90) & 3;
            float[][] turned = new float[4][];
            for (int k = 0; k < 4; k++) turned[k] = uv[(k - turns + 4) % 4];
            quads.add(new Quad(corners[i], turned, normals[i][0], normals[i][1], normals[i][2]));
        }
        return new Cube(vec(c.get("o")), vec(c.get("r")), quads);
    }

    private static float spline(float p0, float p1, float p2, float p3, float a) {
        return 0.5f * (2 * p1 + (p2 - p0) * a + (2 * p0 - 5 * p1 + 4 * p2 - p3) * a * a
                + (3 * p1 - p0 - 3 * p2 + p3) * a * a * a);
    }

    private static float[] sample(List<Key> keys, float time) {
        int n = keys.size();
        int i = 0;
        while (i < n - 1 && keys.get(i + 1).t <= time) i++;
        Key a = keys.get(i);
        if (i == n - 1 || time <= a.t) return new float[] {a.x, a.y, a.z};
        Key b = keys.get(i + 1);
        float f = (time - a.t) / (b.t - a.t);
        if (!a.smooth && !b.smooth) {
            return new float[] {Mth.lerp(f, a.x, b.x), Mth.lerp(f, a.y, b.y), Mth.lerp(f, a.z, b.z)};
        }
        Key p = keys.get(Math.max(0, i - 1));
        Key q = keys.get(Math.min(n - 1, i + 2));
        return new float[] {spline(p.x, a.x, b.x, q.x, f), spline(p.y, a.y, b.y, q.y, f), spline(p.z, a.z, b.z, q.z, f)};
    }

    private static Quaternionf rotation(float x, float y, float z) {
        return new Quaternionf().rotationZYX(z * Mth.DEG_TO_RAD, y * Mth.DEG_TO_RAD, x * Mth.DEG_TO_RAD);
    }

    /** extra: rotaciones anadidas por nombre de hueso (brazos, piernas, cabeza). */
    public void render(PoseStack pose, VertexConsumer out, int light, int overlay,
                       String animName, float seconds, Map<String, float[]> extra) {
        if (bones.isEmpty()) return;
        Anim anim = anims.get(animName);
        if (anim != null && anim.length > 0) {
            seconds = anim.loop ? seconds % anim.length : Math.min(seconds, anim.length);
        }
        bone(0, pose, out, light, overlay, anim, seconds, extra);
    }

    private void bone(int index, PoseStack pose, VertexConsumer out, int light, int overlay,
                      Anim anim, float time, Map<String, float[]> extra) {
        Bone b = bones.get(index);
        float rx = b.rot[0], ry = b.rot[1], rz = b.rot[2];
        float px = 0, py = 0, pz = 0, sx = 1, sy = 1, sz = 1;
        Map<String, List<Key>> tracks = anim == null ? null : anim.bones.get(index);
        if (tracks != null) {
            if (tracks.containsKey("rotation")) {
                float[] v = sample(tracks.get("rotation"), time);
                rx += v[0]; ry += v[1]; rz += v[2];
            }
            if (tracks.containsKey("position")) {
                float[] v = sample(tracks.get("position"), time);
                px = v[0]; py = v[1]; pz = v[2];
            }
            if (tracks.containsKey("scale")) {
                float[] v = sample(tracks.get("scale"), time);
                sx = Math.max(0.001f, v[0]); sy = Math.max(0.001f, v[1]); sz = Math.max(0.001f, v[2]);
            }
        }
        float[] add = extra.get(b.name);
        if (add != null) {
            rx += add[0]; ry += add[1]; rz += add[2];
        }
        pose.pushPose();
        pose.translate(b.pivot[0] + px, b.pivot[1] + py, b.pivot[2] + pz);
        pose.mulPose(rotation(rx, ry, rz));
        pose.scale(sx, sy, sz);
        pose.translate(-b.pivot[0], -b.pivot[1], -b.pivot[2]);
        for (Cube cube : b.cubes) {
            pose.pushPose();
            pose.translate(cube.origin[0], cube.origin[1], cube.origin[2]);
            pose.mulPose(rotation(cube.rot[0], cube.rot[1], cube.rot[2]));
            pose.translate(-cube.origin[0], -cube.origin[1], -cube.origin[2]);
            PoseStack.Pose last = pose.last();
            for (Quad q : cube.quads) {
                for (int i = 0; i < 4; i++) {
                    out.addVertex(last, q.pos[i][0], q.pos[i][1], q.pos[i][2])
                            .setColor(255, 255, 255, 255)
                            .setUv(q.uv[i][0], q.uv[i][1])
                            .setOverlay(overlay)
                            .setLight(light)
                            .setNormal(last, q.nx, q.ny, q.nz);
                }
            }
            pose.popPose();
        }
        for (int child : b.children) bone(child, pose, out, light, overlay, anim, time, extra);
        pose.popPose();
    }
}
