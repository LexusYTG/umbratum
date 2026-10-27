package com.lexus.umbratum.models.tools;
import com.lexus.umbratum.*;

import com.lexus.umbratum.models.HandBuilder;


public final class Pickaxe {
    private Pickaxe() {}

    
    public static void inHand(HandBuilder hb, float gx, float gy, float gz, float dx, float dy, float dz) {
        float kx = dx, ky = dy + 0.85f, kz = dz;
        float kl = (float) Math.sqrt(kx * kx + ky * ky + kz * kz);
        kx /= kl; ky /= kl; kz /= kl;
        float tx = gx + kx * 0.40f, ty = gy + ky * 0.40f, tz = gz + kz * 0.40f;
        hb.limb(gx - kx * 0.08f, gy - ky * 0.08f, gz - kz * 0.08f, tx, ty, tz, 0f, 1f, 0f,
             0.040f, 0.040f, 0.036f, 0.036f, HandBuilder.WOOD, HandBuilder.WOOD, false);
        
        float sx = -kz, sy = 0f, sz = kx;
        float sl = (float) Math.sqrt(sx * sx + sz * sz);
        if (sl < 1e-4f) { sx = 1f; sy = 0f; sz = 0f; sl = 1f; }
        sx /= sl; sy /= sl; sz /= sl;
        float c45 = 0f, s45 = 1f;
        float rx = ky * sz - kz * sy;
        float ry = kz * sx - kx * sz;
        float rz = kx * sy - ky * sx;
        float nsx = sx * c45 + rx * s45;
        float nsy = sy * c45 + ry * s45;
        float nsz = sz * c45 + rz * s45;
        float nsl = (float) Math.sqrt(nsx * nsx + nsy * nsy + nsz * nsz);
        if (nsl < 1e-4f) { nsx = 1f; nsy = 0f; nsz = 0f; nsl = 1f; }
        nsx /= nsl; nsy /= nsl; nsz /= nsl;
        float tip = 0.26f;
        hb.limb(tx, ty, tz, tx + nsx * tip, ty + nsy * tip, tz + nsz * tip, kx, ky, kz,
             0.100f, 0.055f, 0.030f, 0.014f, HandBuilder.ROCK, HandBuilder.STEEL, false);
        hb.limb(tx, ty, tz, tx - nsx * tip, ty - nsy * tip, tz - nsz * tip, kx, ky, kz,
             0.100f, 0.055f, 0.030f, 0.014f, HandBuilder.ROCK, HandBuilder.STEEL, false);
    }
}
