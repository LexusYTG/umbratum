package com.lexus.umbratum.models.weapons;
import com.lexus.umbratum.*;

import com.lexus.umbratum.models.HandBuilder;


public final class Knife {
    private Knife() {}

    public static void inHand(HandBuilder hb, float gx, float gy, float gz, float dx, float dy, float dz) {
        float kx = dx, ky = dy + 0.6f, kz = dz;
        float l = (float) Math.sqrt(kx * kx + ky * ky + kz * kz);
        kx /= l; ky /= l; kz /= l;
        float mx = gx + kx * 0.07f, my = gy + ky * 0.07f, mz = gz + kz * 0.07f;      
        float ex = mx + kx * 0.17f, ey = my + ky * 0.17f, ez = mz + kz * 0.17f;      
        hb.limb(gx - kx * 0.04f, gy - ky * 0.04f, gz - kz * 0.04f, mx, my, mz, 0f, 1f, 0f,
             0.034f, 0.034f, 0.034f, 0.034f, HandBuilder.WOOD, HandBuilder.WOOD, false);
        hb.limb(mx, my, mz, ex, ey, ez, 0f, 1f, 0f, 0.012f, 0.055f, 0.006f, 0.020f, HandBuilder.STEEL, HandBuilder.STEEL, false);
    }
}
