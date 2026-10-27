package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.*;
import com.lexus.umbratum.models.HandBuilder;


public final class Electronica {
    private Electronica() {}
    private static final float[] PLACA = {0.18f, 0.42f, 0.22f, 1f};
    private static final float[] PLACA_D = {0.12f, 0.30f, 0.16f, 1f};
    private static final float[] CHIP  = {0.10f, 0.10f, 0.12f, 1f};
    private static final float[] DORADO= {0.82f, 0.68f, 0.25f, 1f};

    public static void onGround(MeshBuf mb, float x, float y, float z, float ang, float var, float sc) {
        mb.box(x, y + 0.006f * sc, z, 0.065f * sc, 0.006f * sc, 0.050f * sc, ang,
               PLACA[0]*var, PLACA[1]*var, PLACA[2]*var, false);
        mb.box(x - 0.020f * sc, y + 0.016f * sc, z + 0.005f * sc, 0.020f * sc, 0.005f * sc, 0.014f * sc, ang,
               CHIP[0], CHIP[1], CHIP[2], false);
        mb.box(x + 0.018f * sc, y + 0.016f * sc, z - 0.010f * sc, 0.012f * sc, 0.005f * sc, 0.010f * sc, ang,
               CHIP[0], CHIP[1], CHIP[2], false);
        mb.box(x + 0.005f * sc, y + 0.014f * sc, z - 0.030f * sc, 0.050f * sc, 0.004f * sc, 0.003f * sc, ang,
               DORADO[0], DORADO[1], DORADO[2], false);
    }
    public static void inHand(HandBuilder hb, float x, float y, float z) {
        hb.limb(x - 0.06f, y, z, x + 0.06f, y + 0.015f, z + 0.06f, 0f, 1f, 0f,
                0.055f, 0.004f, 0.048f, 0.004f, PLACA, PLACA_D, false);
        hb.limb(x - 0.02f, y + 0.012f, z + 0.005f, x + 0.005f, y + 0.018f, z + 0.015f, 0f, 1f, 0f,
                0.018f, 0.010f, 0.016f, 0.008f, CHIP, CHIP, false);
    }
}
