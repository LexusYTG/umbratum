package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.models.HandBuilder;


public final class Fibers {
    static final float[] A = {0.55f, 0.68f, 0.34f, 1f};
    static final float[] B = {0.72f, 0.62f, 0.30f, 1f};

    public static void onGround(MeshBuf mb, float x, float y, float z, float ang, float var, float sc) {
        for (int i = 0; i < 5; i++) {
            float a = ang + (i - 2) * 0.24f;
            float[] c = (i & 1) == 0 ? A : B;
            ItemKit.rod(mb, x, y + i * 0.003f, z, a, 0.095f * sc, 0.007f * sc, 0.005f * sc, 2, 0.01f * sc,
                        31 + i, c, var);
        }
        mb.box(x, y + 0.016f, z, 0.014f * sc, 0.014f, 0.022f * sc, ang,
               ItemKit.TWINE_D[0] * var, ItemKit.TWINE_D[1] * var, ItemKit.TWINE_D[2] * var, false);
    }

    public static void inHand(HandBuilder hb, float x, float y, float z) {
        for (int i = 0; i < 5; i++) {
            float off = (i - 2) * 0.020f;
            float[] c = (i & 1) == 0 ? A : B;
            hb.limb(x + off * 0.5f, y - 0.20f, z, x + off * 1.8f, y + 0.17f, z + (i % 2) * 0.012f, 0, 0, 1,
                    0.010f, 0.010f, 0.013f, 0.013f, c, c, false);
        }
        hb.limb(x, y - 0.06f, z, x, y - 0.025f, z, 0, 0, 1, 0.050f, 0.040f, 0.050f, 0.040f,
                ItemKit.TWINE_D, ItemKit.TWINE_D, false);
    }
}
