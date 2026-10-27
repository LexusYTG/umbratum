package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.models.HandBuilder;


public final class Cantimplora {
    private Cantimplora() {}
    private static final float[] BODY  = {0.42f, 0.30f, 0.20f, 1f};
    private static final float[] BODY_D= {0.28f, 0.20f, 0.13f, 1f};
    private static final float[] CAP   = {0.66f, 0.52f, 0.34f, 1f};
    private static final float[] STRAP = {0.30f, 0.22f, 0.14f, 1f};
    private static final float[] WATER = {0.28f, 0.52f, 0.82f, 1f};

    public static void onGround(MeshBuf mb, float x, float y, float z, float ang, float var, float sc, boolean llena) {
        float s = 0.09f * var * sc;
        mb.blob(x, y + s * 0.6f, z, s * 0.70f, s * 0.60f, s * 0.50f, 0.03f, 1, 601,
                BODY[0], BODY[1], BODY[2], 0.70f, 1.0f, false);
        
        mb.box(x, y + s * 1.30f, z, s * 0.16f, s * 0.20f, s * 0.16f, 0f, BODY_D[0], BODY_D[1], BODY_D[2], false);
        mb.box(x, y + s * 1.62f, z, s * 0.22f, s * 0.14f, s * 0.22f, 0f, CAP[0], CAP[1], CAP[2], false);
        
        mb.box(x - s * 0.62f, y + s * 1.0f, z, s * 0.06f, s * 0.40f, s * 0.07f, 0f, STRAP[0], STRAP[1], STRAP[2], false);
        mb.box(x + s * 0.62f, y + s * 1.0f, z, s * 0.06f, s * 0.40f, s * 0.07f, 0f, STRAP[0], STRAP[1], STRAP[2], false);
        mb.box(x, y + s * 1.42f, z + s * 0.10f, s * 0.68f, s * 0.05f, s * 0.07f, 0f, STRAP[0], STRAP[1], STRAP[2], false);
        if (llena) {
            mb.box(x, y + s * 0.5f, z + s * 0.545f, s * 0.43f, s * 0.27f, 0.006f, 0f, BODY_D[0], BODY_D[1], BODY_D[2], false);
            mb.box(x, y + s * 0.5f, z + s * 0.555f, s * 0.35f, s * 0.20f, 0.008f, 0f, WATER[0], WATER[1], WATER[2], true);
        }
    }

    public static void inHand(HandBuilder hb, float x, float y, float z, boolean llena) {
        hb.limb(x, y - 0.05f, z, x, y + 0.05f, z, 0f, 0f, 1f, 0.045f, 0.040f, 0.040f, 0.036f, BODY_D, BODY, false);
        hb.limb(x, y + 0.05f, z, x, y + 0.072f, z, 0f, 0f, 1f, 0.018f, 0.018f, 0.016f, 0.016f, BODY_D, BODY_D, false);
        hb.limb(x, y + 0.072f, z, x, y + 0.092f, z, 0f, 0f, 1f, 0.024f, 0.024f, 0.020f, 0.020f, CAP, CAP, false);
        hb.limb(x - 0.043f, y - 0.03f, z, x - 0.043f, y + 0.07f, z, 0f, 0f, 1f, 0.006f, 0.008f, 0.006f, 0.008f, STRAP, STRAP, false);
        hb.limb(x + 0.043f, y - 0.03f, z, x + 0.043f, y + 0.07f, z, 0f, 0f, 1f, 0.006f, 0.008f, 0.006f, 0.008f, STRAP, STRAP, false);
        if (llena) {
            hb.limb(x, y - 0.01f, z + 0.036f, x, y + 0.01f, z + 0.046f, 0f, 1f, 0f, 0.020f, 0.022f, 0.020f, 0.022f, WATER, WATER, true);
        }
    }
}
