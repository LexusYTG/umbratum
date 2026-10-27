package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;


final class ItemKit {
    private ItemKit() {}

    static final float[] BARK     = {0.40f, 0.27f, 0.14f, 1f};
    static final float[] BARK_D   = {0.27f, 0.18f, 0.09f, 1f};
    static final float[] WOOD_CUT = {0.68f, 0.52f, 0.31f, 1f};
    static final float[] STONE    = {0.52f, 0.52f, 0.55f, 1f};
    static final float[] STONE_D  = {0.34f, 0.34f, 0.38f, 1f};
    static final float[] STONE_L  = {0.70f, 0.70f, 0.72f, 1f};
    static final float[] TWINE    = {0.74f, 0.64f, 0.32f, 1f};
    static final float[] TWINE_D  = {0.52f, 0.43f, 0.20f, 1f};
    static final float[] BONE     = {0.93f, 0.91f, 0.83f, 1f};
    static final float[] FAT      = {0.92f, 0.80f, 0.72f, 1f};
    static final float[] RAW      = {0.78f, 0.30f, 0.24f, 1f};
    static final float[] COOKED   = {0.55f, 0.32f, 0.15f, 1f};
    static final float[] BURNT    = {0.10f, 0.08f, 0.06f, 1f};
    static final float[] RAW_D    = {0.52f, 0.17f, 0.14f, 1f};
    static final float[] COOKED_D = {0.38f, 0.22f, 0.10f, 1f};
    static final float[] BURNT_D  = {0.04f, 0.03f, 0.03f, 1f};
    static final float[] LEAF_G   = {0.20f, 0.55f, 0.18f, 1f};
    static final float[] LEAF_D   = {0.10f, 0.34f, 0.11f, 1f};

    static float[] meat(int state)     { return state == 1 ? COOKED   : state == 2 ? BURNT   : RAW; }
    static float[] meatDark(int state) { return state == 1 ? COOKED_D : state == 2 ? BURNT_D : RAW_D; }

    
    static float px(float x, float ang, float u) { return x + (float) Math.cos(ang) * u; }
    static float pz(float z, float ang, float u) { return z + (float) Math.sin(ang) * u; }

    
    static void rod(MeshBuf mb, float x, float y, float z, float ang, float half,
                    float r0, float r1, int seg, float bend, int salt, float[] c, float v) {
        float dx = (float) Math.cos(ang), dz = (float) Math.sin(ang);
        float step = half * 2f / seg;
        for (int i = 0; i < seg; i++) {
            float t = (i + 0.5f) / seg;
            float u = -half + step * (i + 0.5f);
            float r = r0 + (r1 - r0) * t;
            float w = bend * (MeshBuf.rnd(i, salt) - 0.5f);
            float sh = v * (0.90f + 0.20f * MeshBuf.rnd(i, salt + 7));
            float cx = x + dx * u - dz * w, cz = z + dz * u + dx * w;
            float hl = step * 0.56f;
            mb.box(cx, y + r, cz, hl, r, r * 0.72f, ang, c[0] * sh, c[1] * sh, c[2] * sh, false);
            mb.box(cx, y + r, cz, hl * 0.97f, r * 0.72f, r, ang, c[0] * sh, c[1] * sh, c[2] * sh, false);
        }
    }

    
    static void cut(MeshBuf mb, float x, float y, float z, float ang, float u, float r, float v) {
        mb.box(px(x, ang, u), y + r, pz(z, ang, u), 0.005f, r * 0.85f, r * 0.85f, ang,
               WOOD_CUT[0] * v, WOOD_CUT[1] * v, WOOD_CUT[2] * v, false);
    }

    private static final float[] LU  = {-0.52f, -0.08f, 0.50f};
    private static final float[] LL  = {0.30f, 0.52f, 0.34f};
    private static final float[] LWD = {0.45f, 1.00f, 0.50f};

    
    static void leaf(MeshBuf mb, float x, float y, float z, boolean wide, float len, float wid,
                     float th, int salt, float cr, float cg, float cb, boolean rib) {
        for (int i = 0; i < 3; i++) {
            float u = LU[i] * len, hu = LL[i] * len, hv = LWD[i] * wid;
            float bx = wide ? x + u : x, bz = wide ? z : z + u;
            float k = 0.92f + 0.08f * i;
            mb.blob(bx, y + th, bz, wide ? hu : hv, th, wide ? hv : hu, 0.10f, 0, salt + i * 17,
                    cr * k, cg * k, cb * k, 0.8f, 1f, false);
        }
        if (rib) {
            float rl = len * 0.80f;
            mb.box(wide ? x + 0.02f * len : x, y + th * 1.9f, wide ? z : z + 0.02f * len,
                   wide ? rl : 0.005f, th * 0.22f, wide ? 0.005f : rl, 0f,
                   cr * 0.55f, cg * 0.55f, cb * 0.55f, false);
        }
    }

    
    static void veins(MeshBuf mb, float x, float y, float z, boolean wide, float len, float wid,
                      float th, int n, float cr, float cg, float cb) {
        for (int i = 0; i < n; i++) {
            float u = (-0.45f + 0.8f * (i + 0.5f) / n) * len;
            float ax = wide ? x + u : x, az = wide ? z : z + u;
            for (int s = -1; s <= 1; s += 2) {
                float phi = 0.75f * s;
                float yaw = wide ? phi : 1.5708f - phi;
                float vx = (float) Math.cos(yaw), vz = (float) Math.sin(yaw);
                float hv = wid * 0.42f;
                mb.box(ax + vx * hv, y + th * 1.95f, az + vz * hv, hv, th * 0.18f, 0.0035f, yaw,
                       cr, cg, cb, false);
            }
        }
    }

    
    static void chunk(MeshBuf mb, float x, float y, float z, float rx, float ry, float rz,
                      int state, int salt, float v) {
        float[] m = meat(state), d = meatDark(state);
        mb.blob(x, y, z, rx, ry, rz, 0.14f, 0, salt, m[0] * v, m[1] * v, m[2] * v, 0.7f, 1f, false);
        if (state == 0) {
            mb.blob(x - rx * 0.25f, y + ry * 0.65f, z + rz * 0.2f, rx * 0.45f, ry * 0.35f, rz * 0.4f,
                    0.10f, 0, salt + 3, FAT[0], FAT[1], FAT[2], 0.85f, 1f, false);
        } else {
            mb.blob(x, y + ry * 0.62f, z, rx * 0.78f, ry * 0.5f, rz * 0.78f, 0.12f, 0, salt + 5,
                    d[0] * v, d[1] * v, d[2] * v, 0.8f, 1f, false);
        }
    }
}
