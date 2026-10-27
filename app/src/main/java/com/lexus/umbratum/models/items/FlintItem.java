package com.lexus.umbratum.models.items;
import com.lexus.umbratum.logica.jugador.Inventory;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.logica.GameLogics;
import com.lexus.umbratum.models.HandBuilder;


public final class FlintItem {
    private FlintItem() {}

    private static final float[] DK = {0.16f, 0.18f, 0.25f, 1f};
    private static final float[] MD = {0.24f, 0.27f, 0.35f, 1f};
    private static final float[] ED = {0.55f, 0.58f, 0.67f, 1f};

    public static void inHand(HandBuilder hb, float x, float y, float z) {
        
        hb.limb(x, y - 0.02f, z - 0.05f, x, y + 0.03f, z + 0.06f, 1, 0, 0,
                0.050f, 0.035f, 0.008f, 0.006f, DK, MD, false);
        
        hb.limb(x + 0.03f, y - 0.01f, z - 0.03f, x + 0.012f, y + 0.03f, z + 0.045f, 0, 1, 0,
                0.008f, 0.006f, 0.004f, 0.003f, ED, ED, false);
        
        hb.limb(x - 0.04f, y - 0.02f, z + 0.01f, x - 0.04f, y + 0.015f, z + 0.03f, 1, 0, 0,
                0.025f, 0.02f, 0.006f, 0.005f, MD, DK, false);
    }

    public static void onGround(MeshBuf mb, float x, float y, float z, int k, float var, float sc) {
        mb.blob(x, y + 0.020f * sc, z, 0.060f * sc, 0.020f * sc, 0.032f * sc, 0.30f, 0,
                k + Inventory.FLINT * 13, DK[0] * var, DK[1] * var, DK[2] * var, 0.6f, 1f, false);
        mb.blob(x + 0.010f * sc, y + 0.034f * sc, z, 0.040f * sc, 0.008f * sc, 0.018f * sc, 0.25f, 0,
                k + 3, MD[0] * var, MD[1] * var, MD[2] * var, 0.85f, 1f, false);
        mb.box(x + 0.048f * sc, y + 0.030f * sc, z + 0.006f * sc, 0.016f * sc, 0.004f * sc, 0.004f * sc,
               0.5f + k * 0.4f, ED[0] * var, ED[1] * var, ED[2] * var, false);
        mb.blob(x - 0.07f * sc, y + 0.008f * sc, z - 0.03f * sc, 0.016f * sc, 0.008f * sc, 0.012f * sc,
                0.25f, 0, k + 8, DK[0] * var, DK[1] * var, DK[2] * var, 0.6f, 1f, false);
    }
}
