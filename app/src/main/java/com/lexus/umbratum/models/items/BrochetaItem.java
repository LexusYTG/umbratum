package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.models.HandBuilder;


public final class BrochetaItem {
    private BrochetaItem() {}

    private static final float[] PALO = {0.55f, 0.37f, 0.20f, 1f};

    public static void onGround(MeshBuf mb, float x, float y, float z, float ang, float var, float sc, int state) {
        float len = 0.42f * sc;
        ItemKit.rod(mb, x, y, z, ang, len, 0.016f * sc, 0.012f * sc, 3, 0.01f * sc, 91, PALO, 1f);
        
        mb.box(ItemKit.px(x, ang, len + 0.02f * sc), y + 0.014f * sc, ItemKit.pz(z, ang, len + 0.02f * sc),
               0.025f * sc, 0.008f * sc, 0.008f * sc, ang, ItemKit.WOOD_CUT[0], ItemKit.WOOD_CUT[1], ItemKit.WOOD_CUT[2], false);
        float[] us = {-0.30f, 0.0f, 0.30f};
        float[] rs = {0.075f, 0.085f, 0.070f};
        for (int i = 0; i < 3; i++) {
            ItemKit.chunk(mb, ItemKit.px(x, ang, us[i] * sc), y + 0.050f * sc, ItemKit.pz(z, ang, us[i] * sc),
                          rs[i] * sc, 0.046f * sc, 0.060f * sc, state, 100 + i * 11, var);
        }
    }

    public static void inHand(HandBuilder hb, float x, float y, float z, float dx, float dy, float dz, int state) {
        float[] m = ItemKit.meat(state), d = ItemKit.meatDark(state);
        float len = 0.32f;
        hb.limb(x, y, z, x + dx * len, y + dy * len, z + dz * len,
                0f, 0f, 1f, 0.022f, 0.022f, 0.022f, 0.022f, PALO, PALO, false);
        
        hb.limb(x + dx * len, y + dy * len, z + dz * len, x + dx * (len + 0.05f), y + dy * (len + 0.05f), z + dz * (len + 0.05f),
                0f, 0f, 1f, 0.022f, 0.022f, 0.004f, 0.004f, PALO, ItemKit.WOOD_CUT, false);
        float[] ts = {0.13f, 0.20f, 0.27f};
        for (int i = 0; i < 3; i++) {
            float t = ts[i], w = 0.056f + (i == 1 ? 0.010f : 0f);
            hb.limb(x + dx * t, y + dy * t, z + dz * t,
                    x + dx * (t + 0.055f), y + dy * (t + 0.055f), z + dz * (t + 0.055f),
                    0f, 0f, 1f, w, w, w * 0.92f, w * 0.92f, (i & 1) == 0 ? m : d, m, false);
        }
    }
}
