package com.lexus.umbratum.models.props.entorno;
import com.lexus.umbratum.*;

import com.lexus.umbratum.models.MeshBuilder;


public final class Birch {
    private Birch() {}
    private static final float[] BARK  = {0.86f, 0.84f, 0.78f};   
    private static final float[] DARK  = {0.13f, 0.12f, 0.11f};   
    private static final float[] LEAF  = {0.43f, 0.62f, 0.19f};   

    
    
    
    public static void build(MeshBuilder mb, int ci, int cj, float[] o) {
        float H = o[4], r = o[5];
        mb.setT(o[0], o[2], o[1], mb.rnd(ci, cj, 40) * 6.2832f);
        float s = H / 12f;

        float[] ys = {-1.5f, 0f, H * 0.16f, H * 0.38f, H * 0.62f, H * 0.82f, H * 0.95f};
        float[] rs = {r * 1.3f, r * 1.15f, r * 0.95f, r * 0.74f, r * 0.55f, r * 0.36f, r * 0.2f};
        int n = ys.length;
        float bend = 0.25f + mb.rnd(ci, cj, 41) * 0.35f, bAng = mb.rnd(ci, cj, 42) * 6.2832f;
        float[] xs = new float[n], zs = new float[n];
        for (int k = 0; k < n; k++) {
            float t = MeshBuilder.clamp01(ys[k] / H);
            float w = (float) Math.sin(t * 3.1416f * 1.5f) * bend * 0.5f + t * t * bend * 0.5f;   
            xs[k] = (float) Math.cos(bAng) * w * s;
            zs[k] = (float) Math.sin(bAng) * w * s;
        }
        mb.mossAmt = 0f;
        mb.emitTube(xs, ys, zs, rs, n, 6, mb.rnd(ci, cj, 43) * 6f, 500, BARK, 0.07f, 0.62f, 1.0f, H, true);

        
        float bh = Math.min(0.9f, H * 0.12f);
        float[] by = {-0.2f, bh * 0.5f, bh};
        float[] br = {r * 1.36f, r * 1.22f, r * 1.04f};
        float[] bx = {xs[0], xs[1], xs[1]}, bz = {zs[0], zs[1], zs[1]};
        mb.emitTube(bx, by, bz, br, 3, 6, mb.rnd(ci, cj, 43) * 6f, 510, DARK, 0.18f, 0.55f, 0.9f, H, false);

        
        int marks = H < 6f ? 3 : 6;
        for (int m = 0; m < marks; m++) {
            float t = 0.16f + 0.62f * (m + mb.rnd(ci, cj, 520 + m) * 0.6f) / marks;
            float y = H * t;
            float rr = trunkR(ys, rs, y) * 1.07f;
            float cx = lerp(ys, xs, y), cz = lerp(ys, zs, y);
            float hh = (0.10f + mb.rnd(ci, cj, 530 + m) * 0.10f) * Math.max(0.4f, s);
            float[] my = {y, y + hh};
            float[] mx = {cx, cx}, mz = {cz, cz};
            float[] mr = {rr, rr * 0.99f};
            mb.emitTube(mx, my, mz, mr, 2, 5, mb.rnd(ci, cj, 540 + m) * 6f, 550 + m * 3, DARK, 0.15f, 0.55f, 0.9f, H, false);
        }

        
        float a0 = mb.rnd(ci, cj, 44) * 6.2832f;
        int NB = 5;
        float[] ex = new float[NB], ey = new float[NB], ez = new float[NB];
        for (int b = 0; b < NB; b++) {
            float fy = 0.40f + 0.09f * b;
            float yb = H * fy;
            float bx0 = lerp(ys, xs, yb), bz0 = lerp(ys, zs, yb);
            float ang = a0 + b * 2.4f + (mb.rnd(ci, cj, 45 + b) - 0.5f) * 0.6f;
            float len = (1.5f - 0.15f * b + mb.rnd(ci, cj, 50 + b) * 0.5f) * s;
            float dx = (float) Math.cos(ang), dz = (float) Math.sin(ang);
            float[] bpx = {bx0, bx0 + dx * len * 0.55f, bx0 + dx * len};
            float[] bpy = {yb, yb + 0.9f * s, yb + 1.9f * s};
            float[] bpz = {bz0, bz0 + dz * len * 0.55f, bz0 + dz * len};
            float rb = r * 0.30f;
            float[] bpr = {rb, rb * 0.65f, rb * 0.35f};
            mb.emitTube(bpx, bpy, bpz, bpr, 3, 4, 0.3f, 560 + b * 7, BARK, 0.08f, 0.7f, 1.0f, H, true);
            ex[b] = bpx[2]; ey[b] = bpy[2]; ez[b] = bpz[2];
        }

        
        float lt = 0.94f + mb.rnd(ci, cj, 60) * 0.18f;
        float yel = mb.rnd(ci, cj, 61) * 0.25f;                       
        float[] lc = {Math.min(1f, LEAF[0] * lt + yel * 0.25f), LEAF[1] * lt, LEAF[2] * lt};
        for (int b = 0; b < NB; b++) {
            float rr = (0.95f + mb.rnd(ci, cj, 62 + b) * 0.30f) * s;
            float[] c = {lc[0] * (0.92f + 0.16f * mb.hf(b, 7)), lc[1] * (0.93f + 0.14f * mb.hf(b, 8)), lc[2]};
            mb.leafMode = true; mb.emitBlobLeaf(ex[b], ey[b] + 0.3f * s, ez[b], rr, rr * 1.35f, rr, 0.16f, 1, 600 + b * 11, c, 0.10f, 0.70f, 1.0f); mb.leafMode = false;
        }
        float tx = xs[n - 1], tz = zs[n - 1];
        mb.leafMode = true; mb.emitBlobLeaf(tx, H * 0.88f, tz, 1.5f * s, 2.1f * s, 1.5f * s, 0.14f, 1, 660, lc, 0.10f, 0.72f, 1.0f); mb.leafMode = false;
        float[] top = {lc[0] * 1.07f, lc[1] * 1.08f, lc[2] * 1.04f};
        mb.leafMode = true; mb.emitBlobLeaf(tx, H * 0.99f, tz, 0.95f * s, 1.3f * s, 0.95f * s, 0.14f, 1, 670, top, 0.08f, 0.7f, 1.05f); mb.leafMode = false;
    }

    private static float trunkR(float[] ys, float[] rs, float y) { return lerp(ys, rs, y); }

    
    private static float lerp(float[] ys, float[] v, float y) {
        if (y <= ys[0]) return v[0];
        for (int k = 0; k < ys.length - 1; k++) {
            if (y <= ys[k + 1]) {
                float t = (y - ys[k]) / Math.max(1e-4f, ys[k + 1] - ys[k]);
                return v[k] + (v[k + 1] - v[k]) * t;
            }
        }
        return v[ys.length - 1];
    }
}
