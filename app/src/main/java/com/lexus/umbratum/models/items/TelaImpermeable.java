package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.models.HandBuilder;


public final class TelaImpermeable {
    private TelaImpermeable() {}
    private static final float[] F  = {0.52f, 0.54f, 0.32f, 1f};
    private static final float[] D  = {0.34f, 0.36f, 0.20f, 1f};
    private static final float[] SH = {0.80f, 0.82f, 0.56f, 1f};

    public static void onGround(MeshBuf mb, float x, float y, float z, float ang, float var, float sc) {
        float s = 0.09f * var * sc;
        mb.box(x, y + 0.020f, z, s * 1.3f, 0.020f, s * 1.0f, ang, F[0], F[1], F[2], false);
        mb.box(x, y + 0.045f, z, s * 1.1f, 0.010f, s * 0.85f, ang + 0.2f, D[0], D[1], D[2], false);
        
        float c = (float) Math.cos(ang), n = (float) Math.sin(ang);
        mb.box(x - n * s * 1.0f, y + 0.026f, z + c * s * 1.0f, s * 1.3f, 0.022f, 0.020f, ang,
               D[0] * 1.15f, D[1] * 1.15f, D[2] * 1.15f, false);
        
        mb.box(x + c * s * 0.1f, y + 0.0565f, z + n * s * 0.1f, s * 0.6f, 0.0015f, s * 0.10f, ang + 0.2f,
               SH[0], SH[1], SH[2], false);
    }

    public static void inHand(HandBuilder hb, float x, float y, float z) {
        hb.limb(x, y, z, x + 0.02f, y + 0.05f, z + 0.05f, 0f, 0f, 1f, 0.060f, 0.040f, 0.050f, 0.040f, F, D, false);
        hb.limb(x - 0.06f, y - 0.005f, z - 0.02f, x - 0.06f, y + 0.045f, z + 0.03f, 0f, 0f, 1f,
                0.018f, 0.018f, 0.018f, 0.018f, D, D, false);
        hb.limb(x + 0.01f, y + 0.045f, z + 0.045f, x + 0.03f, y + 0.058f, z + 0.06f, 0f, 0f, 1f,
                0.030f, 0.006f, 0.022f, 0.005f, SH, SH, false);
    }
}
