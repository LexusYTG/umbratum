package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.models.HandBuilder;


public final class StickItem {
    private StickItem() {}

    public static void inHand(HandBuilder hb, float x, float y, float z) {
        float[] b = ItemKit.BARK, d = ItemKit.BARK_D, c = ItemKit.WOOD_CUT;
        hb.limb(x, y, z - 0.11f, x, y, z + 0.02f, 0, 1, 0, 0.034f, 0.034f, 0.029f, 0.029f, b, d, false);
        hb.limb(x, y, z + 0.02f, x, y, z + 0.12f, 0, 1, 0, 0.029f, 0.029f, 0.016f, 0.016f, d, b, false);
        hb.limb(x, y, z - 0.116f, x, y, z - 0.108f, 0, 1, 0, 0.030f, 0.030f, 0.030f, 0.030f, c, c, false);
        hb.limb(x + 0.01f, y + 0.012f, z - 0.01f, x + 0.055f, y + 0.05f, z + 0.03f, 0, 0, 1,
                0.012f, 0.012f, 0.006f, 0.006f, d, b, false);
    }

    public static void onGround(MeshBuf mb, float x, float y, float z, float ang, float var, float sc) {
        float a = ang * 1.7f;
        float h = 0.10f * sc;
        ItemKit.rod(mb, x, y, z, a, h, 0.013f * sc, 0.008f * sc, 3, 0.012f * sc, 11, ItemKit.BARK, var);
        ItemKit.cut(mb, x, y, z, a, -h - 0.002f, 0.013f * sc, var);
        
        float ta = a + 0.9f, th = 0.032f * sc;
        float sx = ItemKit.px(x, a, -0.01f * sc), sz = ItemKit.pz(z, a, -0.01f * sc);
        ItemKit.rod(mb, ItemKit.px(sx, ta, th), y + 0.006f * sc, ItemKit.pz(sz, ta, th), ta, th,
                    0.006f * sc, 0.004f * sc, 2, 0f, 23, ItemKit.BARK_D, var);
    }
}
