package com.lexus.umbratum.models.items;
import com.lexus.umbratum.logica.jugador.Inventory;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.logica.GameLogics;
import com.lexus.umbratum.models.HandBuilder;


public final class StoneItem {
    private StoneItem() {}

    public static void inHand(HandBuilder hb, float x, float y, float z) {
        hb.limb(x, y - 0.035f, z, x, y + 0.035f, z, 0, 0, 1, 0.085f, 0.07f, 0.060f, 0.05f,
                ItemKit.STONE_D, ItemKit.STONE, false);
        hb.limb(x + 0.012f, y + 0.02f, z + 0.01f, x + 0.012f, y + 0.042f, z + 0.01f, 0, 0, 1,
                0.045f, 0.040f, 0.030f, 0.026f, ItemKit.STONE, ItemKit.STONE_L, false);
        hb.limb(x - 0.03f, y - 0.012f, z + 0.03f, x - 0.03f, y + 0.02f, z + 0.03f, 0, 0, 1,
                0.030f, 0.026f, 0.020f, 0.018f, ItemKit.STONE_D, ItemKit.STONE_D, false);
    }

    public static void onGround(MeshBuf mb, float x, float y, float z, int k, float var, float sc) {
        mb.blob(x, y + 0.030f * sc, z, 0.050f * sc, 0.036f * sc, 0.043f * sc, 0.20f, 1,
                k + Inventory.STONE * 13, 0.50f * var, 0.50f * var, 0.53f * var, 0.55f, 1f, false);
        mb.blob(x + 0.012f * sc, y + 0.052f * sc, z - 0.006f * sc, 0.024f * sc, 0.012f * sc, 0.020f * sc,
                0.15f, 0, k + 5, 0.66f * var, 0.66f * var, 0.68f * var, 0.8f, 1f, false);
        mb.blob(x - 0.062f * sc, y + 0.012f * sc, z + 0.030f * sc, 0.018f * sc, 0.012f * sc, 0.016f * sc,
                0.20f, 0, k + 9, 0.42f * var, 0.42f * var, 0.45f * var, 0.6f, 1f, false);
    }
}
