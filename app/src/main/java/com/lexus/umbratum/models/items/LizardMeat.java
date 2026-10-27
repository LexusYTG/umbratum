package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.models.HandBuilder;


public final class LizardMeat {
    static final float[] C1   = {0.62f, 0.28f, 0.18f, 1f};
    static final float[] C2   = {0.42f, 0.16f, 0.10f, 1f};
    static final float[] SKIN = {0.34f, 0.40f, 0.20f, 1f};
    static final float[] BONE = {0.92f, 0.90f, 0.82f, 1f};

    public static void onGround(MeshBuf mb, float x, float y, float z, int k, float var, float sc) {
        float a = k * 0.9f;
        float[] us = {-0.040f, 0.012f, 0.058f};
        float[] rs = {0.036f, 0.030f, 0.022f};
        for (int i = 0; i < 3; i++) {
            float u = us[i] * sc, r = rs[i] * sc;
            float[] c = i == 2 ? C2 : C1;
            mb.blob(ItemKit.px(x, a, u), y + r * 0.8f, ItemKit.pz(z, a, u), r * 1.1f, r * 0.8f, r * 0.9f, 0.10f, 0,
                    k + 13 + i * 7, c[0] * var, c[1] * var, c[2] * var, 0.70f, 1f, false);
            mb.blob(ItemKit.px(x, a, u), y + r * 1.4f, ItemKit.pz(z, a, u), r * 0.8f, r * 0.30f, r * 0.45f, 0.08f, 0,
                    k + 29 + i, SKIN[0] * var, SKIN[1] * var, SKIN[2] * var, 0.85f, 1f, false);
        }
        mb.box(ItemKit.px(x, a, 0.078f * sc), y + 0.016f * sc, ItemKit.pz(z, a, 0.078f * sc),
               0.014f * sc, 0.006f * sc, 0.006f * sc, a, BONE[0] * var, BONE[1] * var, BONE[2] * var, false);
    }

    public static void inHand(HandBuilder hb, float x, float y, float z) {
        hb.limb(x, y, z - 0.07f, x, y, z + 0.01f, 0, 1, 0, 0.050f, 0.040f, 0.042f, 0.036f, C1, C1, false);
        hb.limb(x, y, z + 0.01f, x, y, z + 0.075f, 0, 1, 0, 0.042f, 0.036f, 0.028f, 0.024f, C1, C2, false);
        hb.limb(x, y + 0.030f, z - 0.06f, x, y + 0.030f, z + 0.05f, 0, 1, 0, 0.012f, 0.020f, 0.008f, 0.014f, SKIN, SKIN, false);
        hb.limb(x, y, z + 0.075f, x, y, z + 0.098f, 0, 1, 0, 0.012f, 0.012f, 0.008f, 0.008f, BONE, BONE, false);
    }
}
