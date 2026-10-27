package com.lexus.umbratum.models.props.entorno;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;

import com.lexus.umbratum.models.MeshBuilder;


public final class Pine {
    private Pine() {}
    private static final float[] BARK = MeshBuilder.BARK;
    private static final float[] PINE = {0.09f, 0.31f, 0.15f};

    
    
    public static void build(MeshBuilder mb, int ci, int cj, float[] o) {
        float H = o[4], r = o[5];
        mb.setT(o[0], o[2], o[1], mb.rnd(ci, cj, 40) * 6.2832f);
        float s = H / 13f;
        float k0 = Math.min(1f, H / 11f);          

        float[] ys = {-1.5f, 0f, 2f * k0, H * 0.5f, H * 0.93f};
        float[] rs = {r * 1.25f, r * 1.2f, r * 0.9f, r * 0.6f, r * 0.22f};
        float[] xs = new float[5], zs = new float[5];
        float lean = (mb.rnd(ci, cj, 41) - 0.5f) * 0.5f;
        for (int k = 0; k < 5; k++) { xs[k] = lean * MeshBuilder.clamp01(ys[k] / H); zs[k] = lean * 0.5f * MeshBuilder.clamp01(ys[k] / H); }
        mb.mossAmt = 0f;
        mb.emitTube(xs, ys, zs, rs, 5, 6, mb.rnd(ci, cj, 43) * 6f, 300, BARK, 0.15f, 0.50f, 1.0f, 3.0f, true);

        int tiers = H < 12.5f ? 5 : 6;
        int M = 9;
        for (int i = 0; i < tiers; i++) {
            float t = i / (tiers - 1f);
            float baseY = 2.7f * k0 + t * (H - 2.7f * k0 - 3.3f * k0);
            float R = (2.5f - 1.8f * t) * s;
            float hT = (3.2f - 0.6f * t) * k0;
            float rot = mb.hf(i, 77 + ci * 3 + cj) * 6.2832f;
            float cxo = lean * MeshBuilder.clamp01(baseY / H);
            float czo = lean * 0.5f * MeshBuilder.clamp01(baseY / H);
            float[] PX = new float[M], PY = new float[M], PZ = new float[M];
            for (int k = 0; k < M; k++) {
                float ang = rot + k * 6.2831853f / M;
                boolean tip = (k & 1) == 0;
                float rad = R * (tip ? 1f : 0.68f) * (1f + (mb.hf(k, i * 7 + 3) - 0.5f) * 0.22f);
                PX[k] = cxo + (float) Math.cos(ang) * rad;
                PZ[k] = czo + (float) Math.sin(ang) * rad;
                PY[k] = baseY + (tip ? -0.25f : 0.22f);
            }
            float tone = 0.85f + 0.3f * t;
            float apx = cxo, apy = baseY + hT, apz = czo;
            mb.leafMode = true;   
            for (int k = 0; k < M; k++) {
                int k2 = (k + 1) % M;
                mb.setColV(PINE, tone, 0.12f, mb.hf(k + i * 11, 401));
                mb.ptri(PX[k], PY[k], PZ[k], PX[k2], PY[k2], PZ[k2], apx, apy, apz,
                     cxo, baseY + hT * 0.35f, czo, 0.78f + 0.22f * t);
                mb.setColV(PINE, tone * 0.75f, 0.10f, mb.hf(k + i * 11, 402));
                mb.ptri(PX[k], PY[k], PZ[k], PX[k2], PY[k2], PZ[k2], cxo, baseY + 0.5f, czo,
                     cxo, baseY + hT * 0.6f, czo, 0.6f);
            }
            mb.leafMode = false;
        }
    }

}
