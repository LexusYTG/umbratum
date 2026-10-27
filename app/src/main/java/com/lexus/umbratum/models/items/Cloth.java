package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.models.HandBuilder;


public final class Cloth {
    static final float[] C  = {0.78f, 0.68f, 0.48f, 1f};
    static final float[] C2 = {0.62f, 0.52f, 0.34f, 1f};
    static final float[] C3 = {0.48f, 0.40f, 0.26f, 1f};

    public static void onGround(MeshBuf mb, float x, float y, float z, float ang, float var, float sc) {
        mb.box(x, y + 0.012f, z, 0.13f * sc, 0.012f, 0.11f * sc, ang, C[0] * var, C[1] * var, C[2] * var, false);
        mb.box(x, y + 0.030f, z, 0.10f * sc, 0.007f, 0.09f * sc, ang + 0.30f, C2[0] * var, C2[1] * var, C2[2] * var, false);
        float a = ang - 0.20f;
        mb.box(x, y + 0.045f, z, 0.07f * sc, 0.006f, 0.06f * sc, a, C[0] * var, C[1] * var, C[2] * var, false);
        
        mb.box(x, y + 0.0515f, z, 0.066f * sc, 0.0015f, 0.005f, a, C3[0] * var, C3[1] * var, C3[2] * var, false);
        mb.box(x, y + 0.0515f, z, 0.005f, 0.0015f, 0.056f * sc, a, C3[0] * var, C3[1] * var, C3[2] * var, false);
    }

    public static void inHand(HandBuilder hb, float x, float y, float z) {
        hb.limb(x, y - 0.17f, z, x, y + 0.02f, z, 0, 0, 1, 0.16f, 0.012f, 0.14f, 0.012f, C, C2, false);
        hb.limb(x, y - 0.205f, z, x, y - 0.165f, z, 0, 0, 1, 0.165f, 0.022f, 0.162f, 0.020f, C3, C2, false);
        hb.limb(x, y - 0.100f, z, x, y - 0.085f, z, 0, 0, 1, 0.152f, 0.016f, 0.152f, 0.016f, C3, C3, false);
    }
}
