package com.lexus.umbratum.models.items;
import com.lexus.umbratum.logica.jugador.Inventory;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.logica.GameLogics;
import com.lexus.umbratum.models.HandBuilder;


public final class BigLeafItem {
    private BigLeafItem() {}
    static final float[] BIG_C  = {0.13f, 0.46f, 0.16f, 1f};
    static final float[] BIG_C2 = {0.09f, 0.34f, 0.12f, 1f};
    private static final float[] STEM = {0.30f, 0.24f, 0.12f, 1f};

    public static void inHand(HandBuilder hb, float x, float y, float z) {
        hb.limb(x, y - 0.012f, z - 0.085f, x, y + 0.012f, z - 0.085f, 0, 0, 1, 0.045f, 0.070f, 0.035f, 0.055f, BIG_C2, BIG_C2, false);
        hb.limb(x, y - 0.014f, z,           x, y + 0.014f, z,          0, 0, 1, 0.085f, 0.125f, 0.075f, 0.105f, BIG_C, BIG_C, false);
        hb.limb(x, y - 0.012f, z + 0.095f, x, y + 0.012f, z + 0.095f, 0, 0, 1, 0.065f, 0.060f, 0.008f, 0.006f, BIG_C, BIG_C2, false);
        hb.limb(x, y + 0.015f, z - 0.10f, x, y + 0.015f, z + 0.16f, 0, 1, 0, 0.006f, 0.006f, 0.003f, 0.003f, BIG_C2, BIG_C2, false);
        hb.limb(x, y - 0.012f, z - 0.12f, x, y - 0.012f, z - 0.22f, 0, 1, 0, 0.012f, 0.012f, 0.010f, 0.010f, STEM, STEM, false);
    }

    public static void onGround(MeshBuf mb, float x, float y, float z, int k, float var, float sc) {
        boolean wide = (k & 1) == 0;
        float len = 0.15f * sc, wid = 0.085f * sc, th = 0.012f * sc;
        ItemKit.leaf(mb, x, y, z, wide, len, wid, th, k + Inventory.BIG_LEAF * 13,
                     0.13f * var, 0.46f * var, 0.16f * var, true);
        ItemKit.veins(mb, x, y, z, wide, len, wid, th, 3, 0.08f * var, 0.31f * var, 0.10f * var);
        float pu = -0.90f * len;
        mb.box(wide ? x + pu : x, y + 0.010f * sc, wide ? z : z + pu,
               wide ? 0.035f * sc : 0.007f * sc, 0.007f * sc, wide ? 0.007f * sc : 0.035f * sc,
               0f, STEM[0] * var, STEM[1] * var, STEM[2] * var, false);
    }
}
