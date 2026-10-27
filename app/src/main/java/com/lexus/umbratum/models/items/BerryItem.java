package com.lexus.umbratum.models.items;
import com.lexus.umbratum.logica.jugador.Inventory;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.logica.GameLogics;
import com.lexus.umbratum.models.HandBuilder;


public final class BerryItem {
    private BerryItem() {}

    private static final float[] BA = {0.78f, 0.12f, 0.14f, 1f};
    private static final float[] BB = {0.52f, 0.07f, 0.11f, 1f};
    private static final float[] ST = {0.20f, 0.42f, 0.14f, 1f};

    public static void inHand(HandBuilder hb, float x, float y, float z) {
        hb.limb(x, y - 0.025f, z, x, y + 0.025f, z, 0, 0, 1, 0.045f, 0.045f, 0.038f, 0.038f, BB, BA, false);
        hb.limb(x + 0.050f, y - 0.030f, z + 0.012f, x + 0.050f, y + 0.012f, z + 0.012f, 0, 0, 1, 0.038f, 0.038f, 0.032f, 0.032f, BB, BA, false);
        hb.limb(x - 0.010f, y - 0.030f, z + 0.048f, x - 0.010f, y + 0.008f, z + 0.048f, 0, 0, 1, 0.034f, 0.034f, 0.028f, 0.028f, BB, BA, false);
        hb.limb(x + 0.020f, y + 0.020f, z + 0.015f, x + 0.020f, y + 0.050f, z + 0.015f, 0, 0, 1, 0.006f, 0.006f, 0.004f, 0.004f, ST, ST, false);
    }

    public static void onGround(MeshBuf mb, float x, float y, float z, int k, float var, float sc) {
        int s = k + Inventory.BERRY * 13;
        mb.blob(x, y + 0.024f * sc, z, 0.024f * sc, 0.024f * sc, 0.024f * sc, 0.05f, 0, s,
                BA[0] * var, BA[1] * var, BA[2] * var, 0.7f, 1f, false);
        mb.blob(x + 0.036f * sc, y + 0.020f * sc, z + 0.010f * sc, 0.020f * sc, 0.020f * sc, 0.020f * sc, 0.05f, 0, s + 1,
                BB[0] * var * 1.2f, BB[1] * var * 1.2f, BB[2] * var * 1.2f, 0.7f, 1f, false);
        mb.blob(x - 0.008f * sc, y + 0.017f * sc, z + 0.034f * sc, 0.017f * sc, 0.017f * sc, 0.017f * sc, 0.05f, 0, s + 2,
                BA[0] * var, BA[1] * var, BA[2] * var, 0.7f, 1f, false);
        mb.blob(x - 0.006f * sc, y + 0.040f * sc, z - 0.006f * sc, 0.007f * sc, 0.005f * sc, 0.006f * sc, 0.05f, 0, s + 3,
                1f, 0.55f * var, 0.55f * var, 1f, 1f, false);
        mb.box(x + 0.010f * sc, y + 0.047f * sc, z, 0.014f * sc, 0.003f * sc, 0.008f * sc, 0.6f,
               ST[0] * var, ST[1] * var, ST[2] * var, false);
    }
}
