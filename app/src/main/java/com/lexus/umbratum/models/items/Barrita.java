package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.*;
import com.lexus.umbratum.models.HandBuilder;


public final class Barrita {
    private Barrita() {}
    private static final float[] WRAP = {0.55f, 0.35f, 0.18f, 1f};
    private static final float[] WRAP_D = {0.38f, 0.22f, 0.10f, 1f};
    private static final float[] PAPEL = {0.82f, 0.72f, 0.50f, 1f};

    public static void onGround(MeshBuf mb, float x, float y, float z, float ang, float var, float sc) {
        float w = 0.10f * sc, h = 0.020f * sc, d = 0.035f * sc;
        mb.box(x, y + h, z, w, h, d, ang, WRAP[0]*var, WRAP[1]*var, WRAP[2]*var, false);
        
        mb.box(x, y + h * 1.05f, z, w * 0.35f, h * 0.35f, d * 1.02f, ang, PAPEL[0], PAPEL[1], PAPEL[2], false);
    }
    public static void inHand(HandBuilder hb, float x, float y, float z) {
        hb.limb(x - 0.055f, y, z, x + 0.055f, y + 0.02f, z + 0.05f, 0f, 1f, 0f,
                0.030f, 0.012f, 0.028f, 0.010f, WRAP, WRAP_D, false);
        hb.limb(x - 0.02f, y + 0.01f, z + 0.017f, x + 0.02f, y + 0.012f, z + 0.02f, 0f, 1f, 0f,
                0.032f, 0.016f, 0.030f, 0.014f, PAPEL, PAPEL, false);
    }
}
