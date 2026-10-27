package com.lexus.umbratum.models.tools;
import com.lexus.umbratum.*;

import com.lexus.umbratum.models.HandBuilder;


public final class Manipulador {
    private Manipulador() {}

    private static final float[] METAL   = {0.30f, 0.32f, 0.36f, 1f};
    private static final float[] METAL_D = {0.18f, 0.20f, 0.24f, 1f};
    private static final float[] GLASS   = {0.10f, 0.14f, 0.22f, 1f};
    private static final float[] EMIS_B  = {0.35f, 0.75f, 1.00f, 1f};
    private static final float[] EMIS_W  = {0.75f, 0.92f, 1.00f, 1f};

    public static void inHand(HandBuilder hb, float gx, float gy, float gz, float dx, float dy, float dz) {
        float l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (l < 1e-4f) { dx = 0; dy = 0; dz = 1; l = 1f; }
        float ux = dx / l, uy = dy / l, uz = dz / l;

        
        float hbx = gx - ux * 0.08f, hby = gy - uy * 0.08f - 0.14f, hbz = gz - uz * 0.08f;
        hb.limb(gx, gy - 0.02f, gz, hbx, hby, hbz, ux, uy, uz,
                0.045f, 0.055f, 0.052f, 0.062f, METAL_D, METAL_D, false);
        
        hb.limb(gx, gy - 0.02f, gz, gx + ux * 0.03f, gy + 0.07f, gz + uz * 0.03f,
                ux, uy, uz, 0.070f, 0.070f, 0.070f, 0.070f, METAL_D, METAL_D, false);

        
        float cx0 = gx + ux * 0.04f, cy0 = gy + uy * 0.04f, cz0 = gz + uz * 0.04f;
        float cx1 = gx + ux * 0.55f, cy1 = gy + uy * 0.55f, cz1 = gz + uz * 0.55f;
        hb.limb(cx0, cy0, cz0, cx1, cy1, cz1, ux, uy, uz,
                0.075f, 0.075f, 0.062f, 0.062f, METAL, METAL, false);

        
        float mx = (cx0 + cx1) * 0.5f, my = (cy0 + cy1) * 0.5f, mz = (cz0 + cz1) * 0.5f;
        hb.limb(mx, my + 0.070f, mz, mx + ux * 0.16f, my + 0.070f + uy * 0.16f, mz + uz * 0.16f,
                ux, uy, uz, 0.026f, 0.026f, 0.026f, 0.026f, GLASS, GLASS, false);
        
        hb.limb(mx, my + 0.090f, mz, mx + ux * 0.10f, my + 0.090f + uy * 0.10f, mz + uz * 0.10f,
                ux, uy, uz, 0.016f, 0.016f, 0.014f, 0.014f, EMIS_B, EMIS_W, true);

        
        float tx = gx + ux * 0.75f, ty = gy + uy * 0.75f, tz = gz + uz * 0.75f;
        hb.limb(cx1, cy1, cz1, tx, ty, tz, ux, uy, uz,
                0.062f, 0.062f, 0.038f, 0.038f, METAL, METAL_D, false);

        
        hb.limb(tx, ty, tz, tx + ux * 0.055f, ty + uy * 0.055f, tz + uz * 0.055f,
                ux, uy, uz, 0.046f, 0.046f, 0.026f, 0.026f, EMIS_B, EMIS_W, true);

        
        for (int k = 1; k <= 4; k++) {
            float t = 0.08f + k * 0.10f;
            float rx0 = gx + ux * t, ry0 = gy + uy * t, rz0 = gz + uz * t;
            hb.limb(rx0, ry0, rz0, rx0 + ux * 0.018f, ry0 + uy * 0.018f, rz0 + uz * 0.018f,
                    ux, uy, uz, 0.090f, 0.090f, 0.090f, 0.090f, METAL_D, METAL_D, false);
        }
    }
}
