package com.lexus.umbratum.models.props.decoration;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.entorno.Mushrooms;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;


public final class Mushroom {
    private Mushroom() {}

    public static final int WHITE = 0, BLACK = 1, YELLOW = 2, GRAY = 3, WILD = 4;
    public static final int COUNT = 5;
    public static final float GROW_SPOT = 0.14f;     

    private static final float[][] CAP = {
        {0.95f, 0.94f, 0.90f},     
        {0.14f, 0.12f, 0.17f},     
        {0.96f, 0.72f, 0.10f},     
        {0.60f, 0.60f, 0.63f},     
        {0.80f, 0.26f, 0.14f},     
    };
    private static final float[][] STEM = {
        {0.90f, 0.88f, 0.80f},
        {0.46f, 0.44f, 0.47f},
        {0.90f, 0.70f, 0.20f},
        {0.52f, 0.52f, 0.54f},
        {0.88f, 0.82f, 0.70f},
    };
    private static final float[][] SPOT = {      
        {0.82f, 0.80f, 0.72f},
        {0.22f, 0.19f, 0.25f},
        {0.90f, 0.64f, 0.12f},
        {0.50f, 0.50f, 0.53f},
        {0.56f, 0.36f, 0.24f},
    };
    private static final float[] SPOT_R   = {0.060f, 0.045f, 0.055f, 0.055f, 0.050f};
    
    private static final float[] STEM_H   = {0.17f, 0.30f, 0.05f, 0.06f, 0.13f};
    private static final float[] STEM_R   = {0.028f, 0.020f, 0.022f, 0.022f, 0.024f};
    private static final float[] CAP_RX   = {0.115f, 0.075f, 0.12f, 0.110f, 0.100f};
    private static final float[] CAP_RY   = {0.075f, 0.105f, 0.04f, 0.032f, 0.060f};

    private static float rnd(int seed, int k) { return MeshBuf.rnd(seed, k * 31 + 7); }

    
    public static float sizeOf(float grow) {
        if (grow < GROW_SPOT) return 0f;
        float t = Math.min(1f, (grow - GROW_SPOT) / (1f - GROW_SPOT));
        float e = 1f - (1f - t) * (1f - t) * (1f - t);
        return 0.12f + 0.88f * e;
    }

    private static int clumpCount(int sp, int seed) {
        float r = rnd(seed, 90);
        switch (sp) {
            case WHITE: return r < 0.40f ? 1 : (r < 0.80f ? 2 : 3);
            case BLACK: return r < 0.55f ? 1 : 2;
            case GRAY:  return r < 0.35f ? 2 : 3;
            case WILD:  return r < 0.45f ? 1 : (r < 0.85f ? 2 : 3);
            default:    return 1;
        }
    }

    private static float[] shade(float[] c, float dk) { return new float[]{c[0] * dk, c[1] * dk, c[2] * dk}; }

    
    
    public static void drawUp(MeshBuf mb, int sp, float x, float y, float z, float grow, float wither, int seed) {
        float dk = 1f - 0.45f * wither;
        float vis = 1f - wither;
        if (vis <= 0.02f) return;
        float sz = sizeOf(grow);
        if (sz <= 0f) {                                           
            float k = 0.5f + 0.5f * (grow / GROW_SPOT);
            float r = SPOT_R[sp] * k * vis;
            float[] c = shade(SPOT[sp], dk);
            mb.blob(x, y + 0.004f, z, r, r * 0.30f, r, 0.18f, 0, seed + 3, c[0], c[1], c[2], 0.8f, 1f, false);
            return;
        }
        int n = clumpCount(sp, seed);
        for (int k = 0; k < n; k++) {
            float a = rnd(seed, k + 1) * 6.2832f;
            float rad = k == 0 ? 0f : (sp == GRAY ? 0.05f : 0.07f) + 0.09f * rnd(seed, k + 11);
            float v = k == 0 ? 1f : 0.60f + 0.35f * rnd(seed, k + 21);
            float px = x + (float) Math.cos(a) * rad, pz = z + (float) Math.sin(a) * rad;
            float lift = sp == GRAY ? k * 0.045f : 0f;            
            one(mb, sp, px, y + lift, pz, sz * v * vis, dk, seed + k * 17, k);
        }
    }

    private static void one(MeshBuf mb, int sp, float x, float y, float z, float sc, float dk, int seed, int k) {
        float sh = STEM_H[sp] * sc;
        float sr = STEM_R[sp] * (0.55f + 0.45f * sc);
        float yaw = rnd(seed, 5) * 6.2832f;
        float[] st = shade(STEM[sp], dk), cp = shade(CAP[sp], dk);
        mb.box(x, y + sh * 0.5f - 0.004f, z, sr, sh * 0.5f + 0.004f, sr, yaw, st[0], st[1], st[2], false);
        float rx = CAP_RX[sp] * sc, ry = CAP_RY[sp] * sc;
        float cy = y + sh + ry * 0.15f;
        if (sp == GRAY) rx *= 0.85f + 0.30f * rnd(seed, 6);
        
        
        float prevA = mb.alphaMul;
        mb.alphaMul = 1.025f;
        mb.blob(x, cy, z, rx, ry, rx, 0.10f, 0, seed + 9, cp[0], cp[1], cp[2], 0.55f, 1.08f, true);
        mb.alphaMul = prevA;
        if (sp == WILD) {                                         
            int dots = 3;
            for (int d = 0; d < dots; d++) {
                float a = rnd(seed, 40 + d) * 6.2832f;
                float f = 0.25f + 0.45f * rnd(seed, 50 + d);
                float dx = (float) Math.cos(a) * rx * f, dz = (float) Math.sin(a) * rx * f;
                float top = cy + ry * (float) Math.sqrt(Math.max(0.05f, 1f - f * f)) * 0.95f;
                float dr = 0.016f * sc + 0.004f;
                mb.blob(x + dx, top, z + dz, dr, dr * 0.7f, dr, 0.05f, 0, seed + 60 + d, 0.96f * dk, 0.94f * dk, 0.88f * dk, 0.9f, 1f, false);
            }
        }
    }

    
    


    public static void drawSide(MeshBuf mb, int sp, float x, float y, float z, float ang, float grow, float wither, int seed) {
        float dk = 1f - 0.45f * wither;
        float vis = 1f - wither;
        if (vis <= 0.02f) return;
        float dx = (float) Math.sin(ang), dz = (float) Math.cos(ang);
        float tx = dz, tz = -dx;                                  
        float sz = sizeOf(grow);
        if (sz <= 0f) {                                           
            float k = 0.5f + 0.5f * (grow / GROW_SPOT);
            float r = SPOT_R[sp] * k * vis;
            float[] c = shade(SPOT[sp], dk);
            mb.blob(x + dx * 0.01f, y, z + dz * 0.01f, r, r * 0.85f, r, 0.18f, 0, seed + 3, c[0], c[1], c[2], 0.8f, 1f, false);
            return;
        }
        float[] cp = shade(CAP[sp], dk);
        float s = sz * vis;
        int plates = sp == YELLOW ? (rnd(seed, 70) < 0.5f ? 2 : 3) : (rnd(seed, 70) < 0.4f ? 2 : 3);
        float R0 = sp == YELLOW ? 0.26f : 0.15f;
        float th = sp == YELLOW ? 0.055f : 0.035f;
        for (int p = 0; p < plates; p++) {
            float R = R0 * (1f - 0.24f * p) * s;
            float t = th * s * (1f - 0.1f * p);
            float side = (p == 0 ? 0f : (p == 1 ? 1f : -1f)) * (sp == YELLOW ? 0.07f : 0.10f) * s;
            float up = (p == 0 ? 0f : (p == 1 ? 1f : -1f)) * (sp == YELLOW ? 0.10f : 0.09f) * s;
            if (sp == GRAY) up = p * 0.075f * s - 0.04f * s;
            float out = R * (sp == YELLOW ? 0.55f : 0.50f);
            float v = 0.94f + 0.12f * rnd(seed, 80 + p);
            float prevA2 = mb.alphaMul;
            mb.alphaMul = 1.025f;
            mb.blob(x + dx * out + tx * side, y + up, z + dz * out + tz * side, R, t, R, 0.10f, 0, seed + 100 + p * 13,
                    cp[0] * v, cp[1] * v, cp[2] * v, 0.62f, 1.10f, true);
            mb.alphaMul = prevA2;
        }
    }
}
