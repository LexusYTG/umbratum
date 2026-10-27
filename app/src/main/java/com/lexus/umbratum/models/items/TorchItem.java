package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.models.HandBuilder;


public final class TorchItem {
    private TorchItem() {}

    public static void inHand(HandBuilder hb, float gx, float gy, float gz, boolean lit, float time, float[] tipOut) {
        float tx = -0.08f, ty = 1f, tz = 0.80f;
        float l = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
        tx /= l; ty /= l; tz /= l;
        float hx = 0f, hy = -tz, hz = ty;

        float bx = gx - tx * 0.07f, by = gy - ty * 0.07f, bz = gz - tz * 0.07f;      
        float mx = gx + tx * 0.15f, my = gy + ty * 0.15f, mz = gz + tz * 0.15f;      
        float ex = mx + tx * 0.065f, ey = my + ty * 0.065f, ez = mz + tz * 0.065f;      
        hb.limb(bx, by, bz, mx, my, mz, hx, hy, hz, 0.050f, 0.050f, 0.050f, 0.050f, ItemKit.BARK, ItemKit.BARK_D, false);
        
        hb.limb(bx - tx * 0.012f, by - ty * 0.012f, bz - tz * 0.012f, bx + tx * 0.004f, by + ty * 0.004f, bz + tz * 0.004f,
                hx, hy, hz, 0.050f, 0.050f, 0.050f, 0.050f, ItemKit.WOOD_CUT, ItemKit.WOOD_CUT, false);
        
        hb.limb(mx, my, mz, ex, ey, ez, hx, hy, hz, 0.064f, 0.064f, 0.072f, 0.072f, HandBuilder.CHAR, HandBuilder.CHAR, false);
        hb.limb(mx + tx * 0.008f, my + ty * 0.008f, mz + tz * 0.008f, mx + tx * 0.018f, my + ty * 0.018f, mz + tz * 0.018f,
                hx, hy, hz, 0.068f, 0.068f, 0.068f, 0.068f, ItemKit.TWINE_D, ItemKit.TWINE_D, false);
        hb.limb(mx + tx * 0.040f, my + ty * 0.040f, mz + tz * 0.040f, mx + tx * 0.050f, my + ty * 0.050f, mz + tz * 0.050f,
                hx, hy, hz, 0.074f, 0.074f, 0.074f, 0.074f, ItemKit.TWINE_D, ItemKit.TWINE_D, false);

        if (!lit) return;
        float tm = (float) Math.sin(time * 17f) * 0.5f + (float) Math.sin(time * 29.3f + 1.3f) * 0.5f;
        float h1 = 0.065f, h2 = 0.200f + 0.030f * tm;
        float sway = 0.012f * (float) Math.sin(time * 11f);
        float m1x = ex + tx * h1, m1y = ey + ty * h1, m1z = ez + tz * h1;
        float m2x = ex + tx * h2 + sway, m2y = ey + ty * h2, m2z = ez + tz * h2;
        hb.limb(ex, ey, ez, m1x, m1y, m1z, hx, hy, hz, 0.070f, 0.070f, 0.088f, 0.088f, HandBuilder.F0, HandBuilder.F1, true);
        hb.limb(m1x, m1y, m1z, m2x, m2y, m2z, hx, hy, hz, 0.088f, 0.088f, 0.0f, 0.0f, HandBuilder.F1, HandBuilder.F2, true);
        
        float h3 = h2 * 0.62f;
        hb.limb(ex, ey, ez, ex + tx * h3 + sway * 0.5f, ey + ty * h3, ez + tz * h3, hx, hy, hz,
                0.045f, 0.045f, 0.0f, 0.0f, HandBuilder.F2, HandBuilder.F2, true);

        tipOut[0] = ex + tx * 0.05f; tipOut[1] = ey + ty * 0.05f; tipOut[2] = ez + tz * 0.05f;
    }

    public static void onGround(MeshBuf mb, float x, float y, float z, float sc, boolean lit, float time) {
        float a = 0.7f;
        ItemKit.rod(mb, x, y, z, a, 0.11f * sc, 0.016f * sc, 0.016f * sc, 3, 0.01f * sc, 81, ItemKit.BARK, 1f);
        float hx = ItemKit.px(x, a, 0.12f * sc), hz = ItemKit.pz(z, a, 0.12f * sc);
        mb.blob(hx, y + 0.024f * sc, hz, 0.034f * sc, 0.026f * sc, 0.028f * sc, 0.12f, 0, 83, 0.10f, 0.07f, 0.05f, 0.7f, 1f, false);
        mb.box(ItemKit.px(x, a, 0.105f * sc), y + 0.024f * sc, ItemKit.pz(z, a, 0.105f * sc),
               0.006f * sc, 0.027f * sc, 0.027f * sc, a, ItemKit.TWINE_D[0], ItemKit.TWINE_D[1], ItemKit.TWINE_D[2], false);
        if (lit) {
            float fl = 1f + 0.12f * (float) Math.sin(time * 17f);
            mb.blob(hx, y + 0.07f * sc, hz, 0.030f * sc, 0.055f * sc * fl, 0.030f * sc, 0.10f, 0, 3, 1f, 0.50f, 0.10f, 1f, 1f, true);
            mb.blob(hx, y + 0.06f * sc, hz, 0.016f * sc, 0.030f * sc, 0.016f * sc, 0.05f, 0, 5, 1f, 0.90f, 0.50f, 1f, 1f, true);
        }
    }
}
