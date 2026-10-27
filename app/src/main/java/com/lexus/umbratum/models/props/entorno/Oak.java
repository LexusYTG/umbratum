package com.lexus.umbratum.models.props.entorno;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;

import com.lexus.umbratum.models.MeshBuilder;


public final class Oak {
    private Oak() {}
    private static final float[] BARK = MeshBuilder.BARK;
    private static final float[] LEAF = {0.20f, 0.49f, 0.17f};

    
    
    
    public static void build(MeshBuilder mb, int ci, int cj, float[] o) {
        float H = o[4], r = o[5];
        mb.setT(o[0], o[2], o[1], mb.rnd(ci, cj, 40) * 6.2832f);
        float s = H / 11f;
        float tH = H * 0.5f;

        float[] ys = {-1.5f, 0f, Math.min(0.7f, tH * 0.3f), tH * 0.45f, tH * 0.8f, tH};   
        float[] rs = {r * 1.3f, r * 1.3f, r, r * 0.8f, r * 0.62f, r * 0.5f};
        float bend = 0.3f + mb.rnd(ci, cj, 41) * 0.4f, bAng = mb.rnd(ci, cj, 42) * 6.2832f;
        float[] xs = new float[6], zs = new float[6];
        for (int k = 0; k < 6; k++) {
            float t = MeshBuilder.clamp01(ys[k] / tH);
            xs[k] = (float) Math.cos(bAng) * bend * t * t;
            zs[k] = (float) Math.sin(bAng) * bend * t * t;
        }
        mb.mossAmt = 0f;
        mb.emitTube(xs, ys, zs, rs, 6, 7, mb.rnd(ci, cj, 43) * 6f, 100, BARK, 0.15f, 0.50f, 1.0f, 3.0f, true);

        float a0 = mb.rnd(ci, cj, 44) * 6.2832f;
        float[] ex = new float[4], ey = new float[4], ez = new float[4];
        for (int b = 0; b < 3; b++) {
            float fy = 0.55f + 0.125f * b;
            float yb = tH * fy;
            float tt = MeshBuilder.clamp01(yb / tH);
            float bx0 = (float) Math.cos(bAng) * bend * tt * tt;
            float bz0 = (float) Math.sin(bAng) * bend * tt * tt;
            float ang = a0 + b * 2.094f + (mb.rnd(ci, cj, 45 + b) - 0.5f) * 0.6f;
            float len = (2.4f + mb.rnd(ci, cj, 48 + b) * 1.0f) * s;
            float dx = (float) Math.cos(ang), dz = (float) Math.sin(ang);
            float[] bpx = {bx0, bx0 + dx * len * 0.5f, bx0 + dx * len};
            float[] bpy = {yb, yb + 0.7f * s, yb + 1.4f * s};
            float[] bpz = {bz0, bz0 + dz * len * 0.5f, bz0 + dz * len};
            float rb = r * 0.42f;
            float[] bpr = {rb, rb * 0.7f, rb * 0.38f};
            mb.emitTube(bpx, bpy, bpz, bpr, 3, 5, 0.3f, 120 + b * 7, BARK, 0.15f, 0.8f, 1.0f, 1f, true);
            ex[b] = bpx[2]; ey[b] = bpy[2]; ez[b] = bpz[2];
        }

        float lt = 0.92f + mb.rnd(ci, cj, 52) * 0.2f;
        float[] lc = {LEAF[0] * lt, LEAF[1] * (0.95f + mb.rnd(ci, cj, 53) * 0.2f), LEAF[2] * lt};
        
        for (int b = 0; b < 3; b++) {
            float rr = (2.2f + mb.rnd(ci, cj, 54 + b) * 0.6f) * s;
            float[] c = {lc[0] * (0.9f + 0.2f * mb.hf(b, 5)), lc[1] * (0.92f + 0.16f * mb.hf(b, 6)), lc[2]};
            mb.leafMode = true; mb.emitBlobLeaf(ex[b], ey[b] + 0.9f * s, ez[b], rr, rr * 0.85f, rr, 0.16f, 1, 200 + b * 11, c, 0.10f, 0.72f, 1.0f); mb.leafMode = false;
        }
        
        mb.leafMode = true; mb.emitBlobLeaf(xs[5], tH + 1.5f * s, zs[5], 3.1f * s, 2.4f * s, 3.1f * s, 0.14f, 1, 230, lc, 0.10f, 0.72f, 1.0f); mb.leafMode = false;
        
        float oa = a0 + 1.047f;
        mb.leafMode = true; mb.emitBlobLeaf(xs[5] + (float) Math.cos(oa) * 2.2f * s, tH + 0.6f * s, zs[5] + (float) Math.sin(oa) * 2.2f * s,
                 2.2f * s, 1.9f * s, 2.2f * s, 0.16f, 1, 240, lc, 0.10f, 0.72f, 1.0f); mb.leafMode = false;
        
        float[] top = {lc[0] * 1.08f, lc[1] * 1.1f, lc[2] * 1.05f};
        mb.leafMode = true; mb.emitBlobLeaf(xs[5], tH + 3.3f * s, zs[5], 1.9f * s, 1.5f * s, 1.9f * s, 0.15f, 1, 250, top, 0.08f, 0.7f, 1.05f); mb.leafMode = false;
    }

}
