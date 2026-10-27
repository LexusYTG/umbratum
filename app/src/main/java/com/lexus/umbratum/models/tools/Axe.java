package com.lexus.umbratum.models.tools;
import com.lexus.umbratum.*;

import com.lexus.umbratum.models.HandBuilder;


public final class Axe {
    private Axe() {}

    
    public static void inHand(HandBuilder hb, float gx, float gy, float gz, float dx, float dy, float dz) {
        float kx = dx, ky = dy + 0.85f, kz = dz;
        float kl = (float) Math.sqrt(kx * kx + ky * ky + kz * kz);
        kx /= kl; ky /= kl; kz /= kl;
        float tx = gx + kx * 0.40f, ty = gy + ky * 0.40f, tz = gz + kz * 0.40f;           
        hb.limb(gx - kx * 0.08f, gy - ky * 0.08f, gz - kz * 0.08f, tx, ty, tz, 0f, 1f, 0f,
             0.040f, 0.040f, 0.036f, 0.036f, HandBuilder.WOOD, HandBuilder.WOOD, false);
        
        float fx = -kx * kz, fy = -ky * kz, fz = 1f - kz * kz;
        float fl = (float) Math.sqrt(fx * fx + fy * fy + fz * fz);
        if (fl < 1e-4f) { fx = 0f; fy = 0f; fz = 1f; fl = 1f; }
        fx /= fl; fy /= fl; fz /= fl;
        
        hb.limb(tx - fx * 0.02f, ty - fy * 0.02f, tz - fz * 0.02f,
             tx + fx * 0.15f, ty + fy * 0.15f, tz + fz * 0.15f,
             kx, ky, kz,
             0.050f, 0.110f, 0.050f, 0.110f, HandBuilder.FLINT_C, HandBuilder.FLINT_C, false);
        
        hb.limb(tx + fx * 0.15f, ty + fy * 0.15f, tz + fz * 0.15f,
             tx + fx * 0.21f, ty + fy * 0.21f, tz + fz * 0.21f,
             kx, ky, kz,
             0.050f, 0.110f, 0.020f, 0.110f, HandBuilder.STEEL, HandBuilder.STEEL, false);
    }
}
