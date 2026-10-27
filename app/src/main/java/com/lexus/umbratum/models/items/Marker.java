package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.models.HandBuilder;


public final class Marker {
    static final float[] STICK_C = {0.42f, 0.28f, 0.14f, 1f};
    static final float[] STICK_D = {0.30f, 0.20f, 0.10f, 1f};
    static final float[] FLAG_C  = {0.72f, 0.20f, 0.16f, 1f};
    static final float[] FLAG_D  = {0.52f, 0.12f, 0.10f, 1f};
    private static final float[] HW = {0.075f, 0.055f, 0.035f};

    public static void onGround(MeshBuf mb, float x, float y, float z, float ang, float var, float sc) {
        float l = 0.28f * sc;
        ItemKit.rod(mb, x, y, z, ang, l, 0.014f * sc, 0.010f * sc, 4, 0.01f, 53, STICK_C, var);
        ItemKit.cut(mb, x, y, z, ang, -l - 0.002f, 0.014f * sc, var);
        float nx = -(float) Math.sin(ang), nz = (float) Math.cos(ang);
        
        for (int i = 0; i < 3; i++) {
            float u = (0.10f + i * 0.055f) * sc;
            float hw = HW[i] * sc * 0.62f;
            float off = 0.012f + hw;
            float[] c = i == 1 ? FLAG_D : FLAG_C;
            mb.box(ItemKit.px(x, ang, u) + nx * off, y + 0.030f, ItemKit.pz(z, ang, u) + nz * off,
                   0.028f * sc, 0.004f, hw, ang, c[0] * var, c[1] * var, c[2] * var, false);
        }
    }

    public static void inHand(HandBuilder hb, float x, float y, float z) {
        hb.limb(x, y - 0.34f, z, x, y, z, 0, 0, 1, 0.022f, 0.022f, 0.018f, 0.018f, STICK_C, STICK_D, false);
        hb.limb(x, y, z, x, y + 0.36f, z, 0, 0, 1, 0.018f, 0.018f, 0.011f, 0.011f, STICK_D, STICK_C, false);
        hb.limb(x, y + 0.36f, z, x, y + 0.39f, z, 0, 0, 1, 0.011f, 0.011f, 0.003f, 0.003f, ItemKit.WOOD_CUT, ItemKit.WOOD_CUT, false);
        for (int i = 0; i < 3; i++) {
            float y1 = y + 0.34f - i * 0.045f;
            float cx = x + 0.012f + HW[i];
            float[] c = i == 1 ? FLAG_D : FLAG_C;
            hb.limb(cx, y1 - 0.045f, z, cx, y1, z, 0, 0, 1, 0.006f, HW[i], 0.006f, HW[i], c, c, false);
        }
        hb.limb(x, y + 0.325f, z, x, y + 0.345f, z, 0, 0, 1, 0.024f, 0.024f, 0.024f, 0.024f, FLAG_D, FLAG_D, false);
    }
}
