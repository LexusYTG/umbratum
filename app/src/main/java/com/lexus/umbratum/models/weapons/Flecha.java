package com.lexus.umbratum.models.weapons;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.*;
import com.lexus.umbratum.models.HandBuilder;


public final class Flecha {
    private Flecha() {}
    private static final float[] ASTA  = {0.42f, 0.28f, 0.14f, 1f};
    private static final float[] PUNTA = {0.22f, 0.24f, 0.30f, 1f};
    private static final float[] PLUMA = {0.85f, 0.85f, 0.82f, 1f};

    public static void onGround(MeshBuf mb, float x, float y, float z, float ang, float var, float sc) {
        
        float cs = (float) Math.cos(ang), sn = (float) Math.sin(ang);
        float dx = cs, dz = sn;
        
        mb.box(x, y + 0.012f * sc, z, 0.20f * sc, 0.008f * sc, 0.008f * sc, ang,
               ASTA[0]*var, ASTA[1]*var, ASTA[2]*var, false);
        
        mb.box(x + dx * 0.22f * sc, y + 0.012f * sc, z + dz * 0.22f * sc,
               0.028f * sc, 0.014f * sc, 0.014f * sc, ang,
               PUNTA[0], PUNTA[1], PUNTA[2], false);
        
        mb.box(x - dx * 0.16f * sc, y + 0.026f * sc, z - dz * 0.16f * sc,
               0.035f * sc, 0.004f * sc, 0.006f * sc, ang,
               PLUMA[0], PLUMA[1], PLUMA[2], false);
        mb.box(x - dx * 0.16f * sc, y + 0.004f * sc, z - dz * 0.16f * sc,
               0.035f * sc, 0.004f * sc, 0.006f * sc, ang,
               PLUMA[0], PLUMA[1], PLUMA[2], false);
    }

    public static void inHand(HandBuilder hb, float x, float y, float z) {
        
        hb.limb(x, y - 0.10f, z, x, y + 0.10f, z + 0.05f,
                1f, 0f, 0f, 0.006f, 0.006f, 0.006f, 0.006f, ASTA, ASTA, false);
        hb.limb(x, y + 0.10f, z + 0.05f, x, y + 0.145f, z + 0.075f,
                1f, 0f, 0f, 0.014f, 0.014f, 0.006f, 0.006f, PUNTA, PUNTA, false);
        hb.limb(x, y - 0.10f, z, x, y - 0.055f, z - 0.02f,
                1f, 0f, 0f, 0.014f, 0.006f, 0.012f, 0.004f, PLUMA, PLUMA, false);
    }
}
