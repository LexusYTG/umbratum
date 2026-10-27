package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.*;
import com.lexus.umbratum.models.HandBuilder;


public final class Lata {
    private Lata() {}
    private static final float[] METAL = {0.72f, 0.74f, 0.78f, 1f};
    private static final float[] METAL_D = {0.45f, 0.47f, 0.52f, 1f};
    private static final float[] ETIQ  = {0.78f, 0.20f, 0.16f, 1f};
    private static final float[] ETIQ_D= {0.55f, 0.12f, 0.10f, 1f};

    public static void onGround(MeshBuf mb, float x, float y, float z, float ang, float var, float sc) {
        
        float r = 0.055f * sc, len = 0.055f * sc;
        float cs = (float) Math.cos(ang), sn = (float) Math.sin(ang);
        float dx = cs, dz = sn;
        
        mb.blob(x, y + r, z, r, r, r, 0.02f, 1, 11, METAL[0]*var, METAL[1]*var, METAL[2]*var, 0.85f, 1f, false);
        mb.box(x, y + r, z, r * 0.9f, r, r * 0.9f, ang, METAL_D[0]*var, METAL_D[1]*var, METAL_D[2]*var, false);
        
        mb.box(x, y + r, z, r * 1.02f, r * 0.5f, r * 1.02f, ang, ETIQ[0]*var, ETIQ[1]*var, ETIQ[2]*var, false);
    }
    public static void inHand(HandBuilder hb, float x, float y, float z) {
        hb.limb(x, y, z, x + 0.05f, y + 0.01f, z + 0.10f, 0f, 1f, 0f,
                0.045f, 0.045f, 0.040f, 0.040f, METAL, METAL, false);
        hb.limb(x + 0.022f, y + 0.01f, z + 0.045f, x + 0.028f, y + 0.01f, z + 0.055f, 0f, 1f, 0f,
                0.048f, 0.048f, 0.048f, 0.048f, ETIQ, ETIQ_D, false);
    }
}
