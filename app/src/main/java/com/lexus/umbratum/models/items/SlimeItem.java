package com.lexus.umbratum.models.items;
import com.lexus.umbratum.logica.jugador.Inventory;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.logica.GameLogics;
import com.lexus.umbratum.models.HandBuilder;


public final class SlimeItem {
    private SlimeItem() {}

    private static final float[] G1 = {0.24f, 0.66f, 0.28f, 1f};
    private static final float[] G2 = {0.36f, 0.86f, 0.40f, 1f};
    private static final float[] GH = {0.72f, 1.00f, 0.74f, 1f};

    public static void inHand(HandBuilder hb, float x, float y, float z) {
        hb.limb(x, y - 0.045f, z, x, y + 0.005f, z, 0, 0, 1, 0.090f, 0.090f, 0.075f, 0.075f, G1, G1, false);
        hb.limb(x, y + 0.005f, z, x, y + 0.040f, z, 0, 0, 1, 0.070f, 0.070f, 0.040f, 0.040f, G1, G2, false);
        hb.limb(x - 0.015f, y + 0.030f, z + 0.015f, x - 0.015f, y + 0.046f, z + 0.015f, 0, 0, 1, 0.022f, 0.022f, 0.012f, 0.012f, GH, GH, false);
    }

    public static void onGround(MeshBuf mb, float x, float y, float z, int k, float var, float sc) {
        int s = k + Inventory.SLIME * 13;
        mb.blob(x, y + 0.028f * sc, z, 0.062f * sc, 0.030f * sc, 0.056f * sc, 0.06f, 1, s,
                G1[0] * var, G1[1] * var, G1[2] * var, 0.80f, 1f, false);
        mb.blob(x - 0.006f * sc, y + 0.050f * sc, z + 0.004f * sc, 0.034f * sc, 0.026f * sc, 0.030f * sc, 0.08f, 0, s + 1,
                G2[0] * var, G2[1] * var, G2[2] * var, 0.90f, 1f, false);
        mb.blob(x + 0.066f * sc, y + 0.012f * sc, z + 0.020f * sc, 0.016f * sc, 0.012f * sc, 0.016f * sc, 0.08f, 0, s + 2,
                G1[0] * var, G1[1] * var, G1[2] * var, 0.80f, 1f, false);
        mb.blob(x - 0.014f * sc, y + 0.072f * sc, z + 0.006f * sc, 0.010f * sc, 0.006f * sc, 0.008f * sc, 0.05f, 0, s + 3,
                GH[0], GH[1], GH[2], 1f, 1f, false);
    }
}
