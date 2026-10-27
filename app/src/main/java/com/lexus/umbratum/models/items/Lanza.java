package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.models.HandBuilder;


public final class Lanza {
    static final float[] HANDLE   = {0.42f, 0.28f, 0.14f, 1f};
    static final float[] HANDLE_D = {0.30f, 0.20f, 0.10f, 1f};
    static final float[] TIP      = {0.55f, 0.57f, 0.65f, 1f};
    static final float[] TIP_DK   = {0.28f, 0.29f, 0.34f, 1f};
    static final float[] TIP_L    = {0.78f, 0.80f, 0.88f, 1f};
    static final float[] BIND     = {0.72f, 0.62f, 0.30f, 1f};
    static final float[] BIND_D   = {0.52f, 0.43f, 0.20f, 1f};

    public static void inHand(HandBuilder hb, float gx, float gy, float gz, float dx, float dy, float dz) {
        float l = (float) Math.sqrt(dx*dx + dy*dy + dz*dz);
        if (l < 1e-6f) { dx = 0f; dy = 0f; dz = 1f; l = 1f; }
        dx /= l; dy /= l; dz /= l;
        float hx = 0f, hy = -dz, hz = dy;
        float bx = gx - dx * 0.55f, by = gy - dy * 0.55f, bz = gz - dz * 0.55f;
        float mx = gx + dx * 0.75f, my = gy + dy * 0.75f, mz = gz + dz * 0.75f;
        
        float cx = gx + dx * 0.10f, cy = gy + dy * 0.10f, cz = gz + dz * 0.10f;
        hb.limb(bx, by, bz, cx, cy, cz, hx, hy, hz, 0.026f, 0.026f, 0.023f, 0.023f, HANDLE, HANDLE_D, false);
        hb.limb(cx, cy, cz, mx, my, mz, hx, hy, hz, 0.023f, 0.023f, 0.018f, 0.018f, HANDLE_D, HANDLE, false);
        
        hb.limb(bx - dx * 0.012f, by - dy * 0.012f, bz - dz * 0.012f, bx + dx * 0.025f, by + dy * 0.025f, bz + dz * 0.025f,
                hx, hy, hz, 0.030f, 0.030f, 0.030f, 0.030f, TIP_DK, TIP_DK, false);
        
        hb.limb(gx - dx * 0.09f, gy - dy * 0.09f, gz - dz * 0.09f, gx + dx * 0.09f, gy + dy * 0.09f, gz + dz * 0.09f,
                hx, hy, hz, 0.029f, 0.029f, 0.029f, 0.029f, BIND_D, BIND_D, false);
        
        hb.limb(mx - dx * 0.10f, my - dy * 0.10f, mz - dz * 0.10f, mx + dx * 0.02f, my + dy * 0.02f, mz + dz * 0.02f,
                hx, hy, hz, 0.030f, 0.030f, 0.028f, 0.028f, BIND, BIND_D, false);
        
        float sx = mx + dx * 0.02f, sy = my + dy * 0.02f, sz = mz + dz * 0.02f;
        float ex = mx + dx * 0.10f, ey = my + dy * 0.10f, ez = mz + dz * 0.10f;
        float tx = mx + dx * 0.25f, ty = my + dy * 0.25f, tz = mz + dz * 0.25f;
        hb.limb(sx, sy, sz, ex, ey, ez, hx, hy, hz, 0.026f, 0.010f, 0.052f, 0.014f, TIP_DK, TIP, false);
        hb.limb(ex, ey, ez, tx, ty, tz, hx, hy, hz, 0.052f, 0.014f, 0.004f, 0.003f, TIP, TIP_L, false);
    }

    public static void onGround(MeshBuf mb, float x, float y, float z, float ang, float var, float sc) {
        float l = 0.58f * sc;
        ItemKit.rod(mb, x, y, z, ang, l, 0.016f * sc, 0.012f * sc, 5, 0.02f * sc, 61, HANDLE, 1f);
        mb.box(ItemKit.px(x, ang, l - 0.01f * sc), y + 0.016f, ItemKit.pz(z, ang, l - 0.01f * sc),
               0.03f * sc, 0.019f, 0.019f, ang, BIND[0], BIND[1], BIND[2], false);
        mb.box(ItemKit.px(x, ang, l + 0.05f * sc), y + 0.016f, ItemKit.pz(z, ang, l + 0.05f * sc),
               0.035f * sc, 0.008f, 0.032f * sc, ang, TIP[0] * var, TIP[1] * var, TIP[2] * var, false);
        mb.box(ItemKit.px(x, ang, l + 0.13f * sc), y + 0.015f, ItemKit.pz(z, ang, l + 0.13f * sc),
               0.045f * sc, 0.006f, 0.015f * sc, ang, TIP_L[0] * var, TIP_L[1] * var, TIP_L[2] * var, false);
        
        mb.box(ItemKit.px(x, ang, -l - 0.01f * sc), y + 0.014f, ItemKit.pz(z, ang, -l - 0.01f * sc),
               0.014f * sc, 0.015f, 0.015f, ang, TIP_DK[0], TIP_DK[1], TIP_DK[2], false);
    }

    

    public static void onWorld(MeshBuf mb, float x, float y, float z, float yaw, float pitch) {
        float cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw);
        float cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch);
        float dx = sy * cp, dy = sp, dz = cy * cp;
        final float R = 0.022f;
        final float by = -yaw;
        
        for (int k = 0; k < 9; k++) {
            float t = -0.80f + k * 0.175f;
            float r = R * (1.15f - 0.25f * k / 8f);
            mb.box(x + dx * t, y + dy * t, z + dz * t, r, r, 0.095f, by,
                   HANDLE[0], HANDLE[1], HANDLE[2], false);
        }
        
        mb.box(x + dx * -0.86f, y + dy * -0.86f, z + dz * -0.86f, R * 1.3f, R * 1.3f, 0.03f, by,
               TIP_DK[0], TIP_DK[1], TIP_DK[2], false);
        
        mb.box(x + dx * 0.68f, y + dy * 0.68f, z + dz * 0.68f, R * 1.5f, R * 1.5f, 0.05f, by,
               BIND[0], BIND[1], BIND[2], false);
        
        for (int k = 0; k < 3; k++) {
            float t = 0.76f + k * 0.085f;
            float w = R * (2.6f - k * 0.9f);
            mb.box(x + dx * t, y + dy * t, z + dz * t, w, R * 0.45f, 0.05f, by,
                   k == 2 ? TIP_L[0] : TIP[0], k == 2 ? TIP_L[1] : TIP[1], k == 2 ? TIP_L[2] : TIP[2], false);
        }
    }
}
