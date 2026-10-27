package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.models.HandBuilder;


public final class CaparazonTortuga {
    private CaparazonTortuga() {}
    private static final float[] GREEN = {0.42f, 0.52f, 0.28f, 1f};
    private static final float[] DARK  = {0.22f, 0.30f, 0.14f, 1f};
    private static final float[] EDGE  = {0.66f, 0.56f, 0.34f, 1f};

    public static void onGround(MeshBuf mb, float x, float y, float z, float ang, float var, float sc) {
        float s = 0.16f * var * sc;
        mb.blob(x, y + s * 0.45f, z, s * 1.0f, s * 0.55f, s * 1.1f, 0.05f, 1, 501,
                GREEN[0], GREEN[1], GREEN[2], 0.60f, 1.0f, false);
        
        mb.blob(x, y + s * 0.92f, z, s * 0.40f, s * 0.12f, s * 0.44f, 0.05f, 0, 502, DARK[0], DARK[1], DARK[2], 0.80f, 1.0f, false);
        for (int i = 0; i < 6; i++) {
            float a = ang + i * 1.0472f;
            float[] c = (i & 1) == 0 ? DARK : GREEN;
            mb.blob(x + (float) Math.cos(a) * s * 0.58f, y + s * 0.72f, z + (float) Math.sin(a) * s * 0.62f,
                    s * 0.27f, s * 0.10f, s * 0.29f, 0.06f, 0, 510 + i, c[0] * 0.9f, c[1] * 0.9f, c[2] * 0.9f, 0.80f, 1.0f, false);
        }
        
        for (int i = 0; i < 10; i++) {
            float a = ang + i * 0.6283f;
            mb.box(x + (float) Math.cos(a) * s * 1.02f, y + s * 0.26f, z + (float) Math.sin(a) * s * 1.12f,
                   s * 0.20f, s * 0.12f, s * 0.26f, a + 1.5708f, EDGE[0], EDGE[1], EDGE[2], false);
        }
    }

    public static void inHand(HandBuilder hb, float x, float y, float z) {
        hb.limb(x, y - 0.05f, z, x, y + 0.05f, z + 0.03f, 0f, 0f, 1f, 0.100f, 0.055f, 0.100f, 0.055f, GREEN, DARK, false);
        hb.limb(x, y - 0.055f, z, x, y - 0.040f, z, 0f, 0f, 1f, 0.108f, 0.108f, 0.108f, 0.108f, EDGE, EDGE, false);
        hb.limb(x, y + 0.045f, z + 0.03f, x, y + 0.058f, z + 0.03f, 0f, 0f, 1f, 0.040f, 0.040f, 0.032f, 0.032f, DARK, DARK, false);
        hb.limb(x + 0.05f, y, z + 0.02f, x + 0.05f, y + 0.040f, z + 0.03f, 0f, 0f, 1f, 0.026f, 0.026f, 0.020f, 0.020f, DARK, DARK, false);
        hb.limb(x - 0.05f, y, z + 0.02f, x - 0.05f, y + 0.040f, z + 0.03f, 0f, 0f, 1f, 0.026f, 0.026f, 0.020f, 0.020f, DARK, DARK, false);
    }
}
