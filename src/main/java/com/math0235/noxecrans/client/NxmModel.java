package com.math0235.noxecrans.client;

import com.math0235.noxecrans.NoxEcrans;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.DataInputStream;
import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** Modèle 3D animé (converti depuis un .glb) pour les créatures, le revolver et la tour gamer. */
public final class NxmModel {
    private static final Map<String, NxmModel> CACHE = new HashMap<>();

    private final ResourceLocation[] textures;
    private final int[][] tris;
    private final float[] uv;
    private final Map<String, Anim> anims = new HashMap<>();
    private String firstAnim;

    private record Anim(float fps, int frames, short[] pos, byte[] nor) { }

    private final float q;

    private NxmModel(DataInputStream in) throws Exception {
        byte[] magic = new byte[4];
        in.readFully(magic);
        boolean v2 = magic[3] == '2';
        int np = in.readInt();
        textures = new ResourceLocation[np];
        tris = new int[np][];
        for (int p = 0; p < np; p++) {
            textures[p] = NoxEcrans.id("textures/entity/" + in.readUTF() + ".png");
            int n = in.readInt() * 3;
            int[] t = new int[n];
            for (int i = 0; i < n; i++) t[i] = in.readInt();
            tris[p] = t;
        }
        int v = in.readInt();
        uv = new float[v * 2];
        for (int i = 0; i < uv.length; i++) uv[i] = in.readFloat();
        q = in.readFloat();
        int na = in.readInt();
        for (int a = 0; a < na; a++) {
            String name = in.readUTF();
            float fps = in.readFloat();
            int frames = in.readInt();
            short[] pos = new short[frames * v * 3];
            for (int i = 0; i < pos.length; i++) pos[i] = in.readShort();
            byte[] nor = null;
            if (v2) {
                nor = new byte[frames * v * 3];
                in.readFully(nor);
            }
            anims.put(name, new Anim(fps, frames, pos, nor));
            if (firstAnim == null) firstAnim = name;
        }
    }

    public static NxmModel get(String name) {
        if (CACHE.containsKey(name)) return CACHE.get(name);
        NxmModel m = null;
        try {
            var res = Minecraft.getInstance().getResourceManager().getResource(NoxEcrans.id("nxm/" + name + ".nxm"));
            if (res.isPresent()) {
                try (InputStream is = res.get().open(); DataInputStream in = new DataInputStream(new BufferedInputStream(is, 1 << 16))) {
                    m = new NxmModel(in);
                }
            }
        } catch (Exception e) {
            NoxEcrans.LOGGER.warn("Modèle 3D {} illisible : {}", name, e.toString());
        }
        CACHE.put(name, m);
        return m;
    }

    public ResourceLocation firstTexture() {
        return textures.length > 0 ? textures[0] : NoxEcrans.id("textures/entity/jaguar_0.png");
    }

    public boolean has(String anim) {
        return anims.containsKey(anim);
    }

    /** Dessine le modèle à l'image correspondant au temps (en secondes) de l'animation. */
    public void render(PoseStack ps, MultiBufferSource buffers, int light, int overlay, String anim, float time) {
        Anim a = anims.get(anim);
        if (a == null) a = anims.get("idle");
        if (a == null) a = anims.get(firstAnim);
        if (a == null) return;
        int v = uv.length / 2;
        float f = time * a.fps;
        int f0 = Math.floorMod((int) Math.floor(f), a.frames);
        int f1 = (f0 + 1) % a.frames;
        float k = f - (float) Math.floor(f);
        int o0 = f0 * v * 3, o1 = f1 * v * 3;
        short[] p = a.pos;
        Matrix4f m = ps.last().pose();
        Matrix3f nm = ps.last().normal();
        Vector3f n = new Vector3f();
        float[] x = new float[9];
        byte[] nr = a.nor;
        for (int part = 0; part < tris.length; part++) {
            VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(textures[part]));
            int[] t = tris[part];
            for (int i = 0; i < t.length; i += 3) {
                for (int c = 0; c < 3; c++) {
                    int id = t[i + c] * 3;
                    x[c * 3] = (p[o0 + id] + (p[o1 + id] - p[o0 + id]) * k) * q;
                    x[c * 3 + 1] = (p[o0 + id + 1] + (p[o1 + id + 1] - p[o0 + id + 1]) * k) * q;
                    x[c * 3 + 2] = (p[o0 + id + 2] + (p[o1 + id + 2] - p[o0 + id + 2]) * k) * q;
                }
                float ax = x[3] - x[0], ay = x[4] - x[1], az = x[5] - x[2];
                float bx = x[6] - x[0], by = x[7] - x[1], bz = x[8] - x[2];
                float fx = ay * bz - az * by, fy = az * bx - ax * bz, fz = ax * by - ay * bx;
                for (int c = 0; c < 4; c++) {
                    int cc = Math.min(c, 2);
                    int vi = t[i + cc];
                    if (nr != null) {
                        int id = vi * 3;
                        n.set(nr[o0 + id] + (nr[o1 + id] - nr[o0 + id]) * k,
                                nr[o0 + id + 1] + (nr[o1 + id + 1] - nr[o0 + id + 1]) * k,
                                nr[o0 + id + 2] + (nr[o1 + id + 2] - nr[o0 + id + 2]) * k);
                    } else {
                        n.set(fx, fy, fz);
                    }
                    if (n.lengthSquared() < 1e-12f) n.set(0, 1, 0); else n.normalize();
                    n.mul(nm);
                    vc.addVertex(m, x[cc * 3], x[cc * 3 + 1], x[cc * 3 + 2])
                            .setColor(255, 255, 255, 255)
                            .setUv(uv[vi * 2], uv[vi * 2 + 1])
                            .setOverlay(overlay)
                            .setLight(light)
                            .setNormal(n.x, n.y, n.z);
                }
            }
        }
    }
}
