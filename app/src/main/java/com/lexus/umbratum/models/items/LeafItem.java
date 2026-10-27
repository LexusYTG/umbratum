package com.lexus.umbratum.models.items;
import com.lexus.umbratum.logica.jugador.Inventory;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.logica.GameLogics;
import com.lexus.umbratum.models.HandBuilder;


public final class LeafItem {
    private LeafItem() {}

    public static void inHand(HandBuilder hb, float x, float y, float z) {
        float[] g = ItemKit.LEAF_G, d = ItemKit.LEAF_D;
        hb.limb(x, y - 0.010f, z - 0.065f, x, y + 0.010f, z - 0.065f, 0, 0, 1, 0.030f, 0.030f, 0.022f, 0.024f, g, g, false);
        hb.limb(x, y - 0.012f, z,           x, y + 0.012f, z,          0, 0, 1, 0.055f, 0.068f, 0.045f, 0.056f, g, g, false);
        hb.limb(x, y - 0.010f, z + 0.070f, x, y + 0.010f, z + 0.070f, 0, 0, 1, 0.040f, 0.034f, 0.006f, 0.005f, g, g, false);
        hb.limb(x, y + 0.012f, z - 0.095f, x, y + 0.012f, z + 0.100f, 0, 1, 0, 0.004f, 0.004f, 0.003f, 0.003f, d, d, false);
    }

    public static void onGround(MeshBuf mb, float x, float y, float z, int k, float var, float sc) {
        boolean wide = (k & 1) == 0;
        ItemKit.leaf(mb, x, y, z, wide, 0.09f * sc, 0.042f * sc, 0.010f * sc,
                     k + Inventory.LEAF * 13, 0.20f * var, 0.55f * var, 0.18f * var, true);
    }
}
