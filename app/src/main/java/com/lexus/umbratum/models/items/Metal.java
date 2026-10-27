package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.*;
import com.lexus.umbratum.models.HandBuilder;


public final class Metal {
    private Metal() {}
    private static final float[] GRIS   = {0.62f, 0.65f, 0.70f, 1f};
    private static final float[] GRIS_D = {0.40f, 0.42f, 0.46f, 1f};
    private static final float[] OXIDO  = {0.55f, 0.35f, 0.20f, 1f};

    public static void onGround(MeshBuf mb, float x, float y, float z, float ang, float var, float sc) {
        mb.blob(x, y + 0.04f * sc, z, 0.075f * sc, 0.045f * sc, 0.065f * sc, 0.15f, 1, 33,
                GRIS[0]*var, GRIS[1]*var, GRIS[2]*var, 0.6f, 1.1f, false);
        mb.blob(x, y + 0.075f * sc, z, 0.040f * sc, 0.025f * sc, 0.040f * sc, 0.20f, 0, 44,
                OXIDO[0]*var, OXIDO[1]*var, OXIDO[2]*var, 0.7f, 1f, false);
    }
    public static void inHand(HandBuilder hb, float x, float y, float z) {
        hb.limb(x - 0.045f, y, z - 0.02f, x + 0.045f, y + 0.05f, z + 0.04f, 0f, 1f, 0f,
                0.070f, 0.045f, 0.060f, 0.035f, GRIS_D, GRIS, false);
        hb.limb(x - 0.02f, y + 0.03f, z + 0.01f, x + 0.02f, y + 0.05f, z + 0.02f, 0f, 1f, 0f,
                0.030f, 0.020f, 0.025f, 0.018f, OXIDO, OXIDO, false);
    }
}
