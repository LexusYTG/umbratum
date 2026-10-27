package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.models.HandBuilder;


public final class LaminaPiedra {
    private LaminaPiedra() {}

    private static final float[] TOP  = {0.68f, 0.68f, 0.70f, 1f};
    private static final float[] SIDE = {0.50f, 0.50f, 0.53f, 1f};
    private static final float[] DK   = {0.30f, 0.30f, 0.34f, 1f};

    public static void onGround(MeshBuf mb, float x, float y, float z, float ang, float var, float sc) {
        float s = 0.14f * var * sc;
        mb.box(x, y + 0.010f, z, s * 1.03f, 0.010f * sc, s * 0.78f, ang + 0.05f, DK[0], DK[1], DK[2], false);
        mb.box(x, y + 0.028f, z, s, 0.010f * sc, s * 0.75f, ang, SIDE[0], SIDE[1], SIDE[2], false);
        mb.box(x, y + 0.042f, z, s * 0.97f, 0.004f, s * 0.72f, ang, TOP[0], TOP[1], TOP[2], false);
        float c = (float) Math.cos(ang), n = (float) Math.sin(ang);
        
        mb.box(x + c * s * 0.82f - n * s * 0.56f, y + 0.046f, z + n * s * 0.82f + c * s * 0.56f,
               s * 0.16f, 0.003f, s * 0.14f, ang + 0.6f, DK[0], DK[1], DK[2], false);
        
        mb.box(x - c * s * 0.1f, y + 0.0465f, z - n * s * 0.1f, s * 0.45f, 0.0015f, 0.004f, ang + 0.35f,
               DK[0], DK[1], DK[2], false);
    }

    public static void inHand(HandBuilder hb, float x, float y, float z) {
        hb.limb(x - 0.10f, y - 0.004f, z, x + 0.10f, y - 0.004f, z, 0f, 0f, 1f, 0.104f, 0.010f, 0.104f, 0.010f, DK, DK, false);
        hb.limb(x - 0.10f, y + 0.008f, z, x + 0.10f, y + 0.008f, z, 0f, 0f, 1f, 0.100f, 0.012f, 0.100f, 0.012f, SIDE, SIDE, false);
        hb.limb(x - 0.09f, y + 0.021f, z, x + 0.09f, y + 0.021f, z, 0f, 0f, 1f, 0.092f, 0.004f, 0.092f, 0.004f, TOP, TOP, false);
        hb.limb(x - 0.04f, y + 0.026f, z - 0.02f, x + 0.05f, y + 0.026f, z + 0.03f, 0f, 1f, 0f,
                0.003f, 0.002f, 0.003f, 0.002f, DK, DK, false);
    }
}
