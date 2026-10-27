package com.lexus.umbratum.models.props.entorno;
import com.lexus.umbratum.*;

import com.lexus.umbratum.models.MeshBuilder;


public final class Willow {
    private Willow() {}
    private static final float[] BARK = {0.27f, 0.22f, 0.16f};
    private static final float[] LEAF = {0.46f, 0.63f, 0.23f};
    private static final float[] DROOP = {0.52f, 0.68f, 0.27f};

    public static void build(MeshBuilder mb, int ci, int cj, float[] o) {
        float H = o[4], r = o[5];
        mb.setT(o[0], o[2], o[1], mb.rnd(ci, cj, 40) * 6.2832f);
        float s = H / 9.5f;
        float kk = Math.min(1f, H / 8f);

        float tH = H * 0.45f;
        float[] ys = {-1.5f, 0f, tH * 0.3f, tH * 0.65f, tH};
        float[] rs = {r * 1.5f, r * 1.45f, r * 1.1f, r * 0.9f, r * 0.78f};
        float bendTronco = 0.5f + mb.rnd(ci, cj, 41) * 0.6f, bAng = mb.rnd(ci, cj, 42) * 6.2832f;
        float[] xs = new float[5], zs = new float[5];
        for (int k = 0; k < 5; k++) {
            float t = MeshBuilder.clamp01(ys[k] / tH);
            xs[k] = (float) Math.cos(bAng) * bendTronco * s * t * t;
            zs[k] = (float) Math.sin(bAng) * bendTronco * s * t * t;
        }
        mb.mossAmt = 0f;
        mb.emitTube(xs, ys, zs, rs, 5, 7, mb.rnd(ci, cj, 43) * 6f, 700, BARK, 0.15f, 0.50f, 1.0f, H, true);

        
        int NB = 4;
        float a0 = mb.rnd(ci, cj, 44) * 6.2832f;
        float[] ex = new float[NB], ey = new float[NB], ez = new float[NB];
        for (int b = 0; b < NB; b++) {
            float ang = a0 + b * 1.5708f + (mb.rnd(ci, cj, 45 + b) - 0.5f) * 0.7f;
            float len = (2.5f + mb.rnd(ci, cj, 50 + b) * 0.9f) * s;
            float dx = (float) Math.cos(ang), dz = (float) Math.sin(ang);
            float x0 = xs[4], z0 = zs[4];
            float[] bpx = {x0, x0 + dx * len * 0.35f, x0 + dx * len * 0.7f, x0 + dx * len};
            float[] bpy = {tH, tH + 1.0f * s, tH + 1.7f * s, tH + 1.8f * s};
            float[] bpz = {z0, z0 + dz * len * 0.35f, z0 + dz * len * 0.7f, z0 + dz * len};
            float rb = r * 0.62f;
            float[] bpr = {rb, rb * 0.8f, rb * 0.55f, rb * 0.32f};
            mb.emitTube(bpx, bpy, bpz, bpr, 4, 5, 0.3f, 720 + b * 7, BARK, 0.15f, 0.8f, 1.0f, H, true);
            ex[b] = bpx[3]; ey[b] = bpy[3]; ez[b] = bpz[3];
        }

        
        
        float RD = 2.8f * s, RV = 1.4f * s;
        float cyDome = 2.1f * s;
        float lt = 0.93f + mb.rnd(ci, cj, 52) * 0.18f;
        float[] lc = {LEAF[0] * lt, LEAF[1] * (0.95f + mb.rnd(ci, cj, 53) * 0.12f), LEAF[2] * lt};
        
        float cx = xs[4], cz = zs[4];
        mb.leafMode = true;
        for (int b = 0; b < NB; b++) {
            float rr = (1.9f + mb.rnd(ci, cj, 54 + b) * 0.5f) * s;
            mb.emitBlobLeaf(ex[b], ey[b] + 0.3f * s, ez[b], rr, rr * 0.6f, rr, 0.16f, 1, 760 + b * 11, lc, 0.10f, 0.72f, 1.0f);
        }
        mb.emitBlobLeaf(cx, tH + cyDome, cz, RD, RV, RD, 0.14f, 1, 800, lc, 0.10f, 0.72f, 1.0f);
        mb.leafMode = false;

        
        int M = Math.max(10, Math.round(26 * kk));
        float rotS = mb.rnd(ci, cj, 70) * 6.2832f;
        for (int i = 0; i < M; i++) {
            float ang = rotS + i * 6.2832f / M + (mb.hf(i, 71 + ci) - 0.5f) * 0.45f;
            
            float rad = (0.8f + mb.hf(i, 72 + cj) * 1.6f) * s;
            float ux = (float) Math.cos(ang), uz = (float) Math.sin(ang);
            
            
            float t2 = rad / RD;
            float hRel = (float) Math.sqrt(Math.max(0f, 1f - t2 * t2));
            float yTop = tH + cyDome - RV * hRel;
            
            float clear = Math.min(1.2f, tH * 0.30f) + mb.hf(i, 73) * 0.5f * kk;
            float L = yTop - clear;
            if (L < 0.5f) continue;

            float x0 = cx + ux * rad;
            float z0 = cz + uz * rad;

            
            
            
            
            final int N = 7;
            float[] px = new float[N], py = new float[N], pz = new float[N], pr2 = new float[N];
            for (int k = 0; k < N; k++) {
                float t = k / (float)(N - 1);
                px[k] = x0; pz[k] = z0;
                py[k] = (yTop - L) + L * t;   
                pr2[k] = (0.015f + 0.070f * t) * s;   
            }
            float g = 0.88f + 0.24f * mb.hf(i, 76);
            float[] col = {DROOP[0] * g, DROOP[1] * g, DROOP[2] * g};

            boolean prevBio = mb.biolum;
            boolean prevSauce = mb.sauceCortina;
            float prevTop = mb.sauceTop;
            float prevLen = mb.sauceLen;
            float prevCustom = mb.customAlpha;
            mb.biolum = true;
            mb.customAlpha = -1f;
            mb.sauceCortina = true;
            mb.sauceTop = mb.ty + yTop;
            mb.sauceLen = L;
            mb.emitTube(px, py, pz, pr2, N, 3, mb.hf(i, 77) * 6f, 820 + i * 5, col, 0.12f, 0.62f, 1.0f, H, true);
            mb.biolum = prevBio;
            mb.sauceCortina = prevSauce;
            mb.sauceTop = prevTop;
            mb.sauceLen = prevLen;
            mb.customAlpha = prevCustom;
        }
    }
}
