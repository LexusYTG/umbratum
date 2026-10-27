package com.lexus.umbratum.models.tools;
import com.lexus.umbratum.*;

import com.lexus.umbratum.models.HandBuilder;


public final class Hammer {
    private Hammer() {}

    public static void inHand(HandBuilder hb, float gx, float gy, float gz, float dx, float dy, float dz) {
        float kx = dx, ky = dy + 0.85f, kz = dz;
        float kl = (float) Math.sqrt(kx * kx + ky * ky + kz * kz);
        kx /= kl; ky /= kl; kz /= kl;
        float tx = gx + kx * 0.34f, ty = gy + ky * 0.34f, tz = gz + kz * 0.34f;
        hb.limb(gx - kx * 0.08f, gy - ky * 0.08f, gz - kz * 0.08f, tx, ty, tz, 0f, 1f, 0f,
             0.042f, 0.042f, 0.038f, 0.038f, HandBuilder.WOOD, HandBuilder.WOOD, false);
        float sx = -kz, sz = kx;
        float sl = (float) Math.sqrt(sx * sx + sz * sz);
        if (sl < 1e-4f) { sx = 1f; sz = 0f; sl = 1f; }
        sx /= sl; sz /= sl;
        float cx = tx + sx * 0.10f, cz = tz + sz * 0.10f;
        float cx2 = tx - sx * 0.10f, cz2 = tz - sz * 0.10f;
        hb.limb(cx, ty, cz, cx2, ty, cz2, kx, ky, kz,
             0.10f, 0.09f, 0.10f, 0.09f, HandBuilder.ROCK, HandBuilder.ROCK, false);
    }
}
