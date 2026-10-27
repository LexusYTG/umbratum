package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.models.HandBuilder;


public final class Pala {
    static final float[] HANDLE   = {0.42f, 0.28f, 0.14f, 1f};
    static final float[] HANDLE_D = {0.30f, 0.20f, 0.10f, 1f};
    static final float[] BLADE    = {0.55f, 0.55f, 0.58f, 1f};
    static final float[] BLADE_DK = {0.36f, 0.36f, 0.40f, 1f};
    static final float[] BLADE_L  = {0.70f, 0.70f, 0.72f, 1f};

    public static void inHand(HandBuilder hb, float gx, float gy, float gz, float dx, float dy, float dz) {
        float l = (float) Math.sqrt(dx*dx + dy*dy + dz*dz);
        if (l < 1e-6f) { dx = 0f; dy = 0f; dz = 1f; l = 1f; }
        dx /= l; dy /= l; dz /= l;
        float hx = 0f, hy = -dz, hz = dy;
        float bx = gx - dx * 0.28f, by = gy - dy * 0.28f, bz = gz - dz * 0.28f;
        float mx = gx + dx * 0.55f, my = gy + dy * 0.55f, mz = gz + dz * 0.55f;
        hb.limb(bx, by, bz, mx, my, mz, hx, hy, hz, 0.028f, 0.028f, 0.032f, 0.032f, HANDLE, HANDLE_D, false);
        
        hb.limb(bx - dx * 0.03f, by - dy * 0.03f, bz - dz * 0.03f, bx + dx * 0.02f, by + dy * 0.02f, bz + dz * 0.02f,
                hx, hy, hz, 0.040f, 0.040f, 0.040f, 0.040f, HANDLE_D, HANDLE_D, false);
        
        hb.limb(gx - dx * 0.08f, gy - dy * 0.08f, gz - dz * 0.08f, gx + dx * 0.08f, gy + dy * 0.08f, gz + dz * 0.08f,
                hx, hy, hz, 0.034f, 0.034f, 0.034f, 0.034f, ItemKit.TWINE_D, ItemKit.TWINE_D, false);
        
        hb.limb(mx - dx * 0.07f, my - dy * 0.07f, mz - dz * 0.07f, mx + dx * 0.03f, my + dy * 0.03f, mz + dz * 0.03f,
                hx, hy, hz, 0.038f, 0.038f, 0.038f, 0.038f, ItemKit.TWINE, ItemKit.TWINE_D, false);
        
        float nx = mx + dx * 0.05f, ny = my + dy * 0.05f, nz = mz + dz * 0.05f;
        float ex = mx + dx * 0.16f, ey = my + dy * 0.16f, ez = mz + dz * 0.16f;
        hb.limb(mx, my, mz, nx, ny, nz, hx, hy, hz, 0.035f, 0.025f, 0.060f, 0.050f, BLADE_DK, BLADE, false);
        hb.limb(nx, ny, nz, ex, ey, ez, hx, hy, hz, 0.060f, 0.050f, 0.150f, 0.090f, BLADE, BLADE_DK, false);
        
        hb.limb(ex, ey, ez, ex + dx * 0.012f, ey + dy * 0.012f, ez + dz * 0.012f, hx, hy, hz,
                0.150f, 0.090f, 0.140f, 0.085f, BLADE_L, BLADE_L, false);
    }

    public static void onGround(MeshBuf mb, float x, float y, float z, float ang, float var, float sc) {
        float l = 0.34f * sc;
        ItemKit.rod(mb, x, y, z, ang, l, 0.019f * sc, 0.016f * sc, 4, 0.01f * sc, 71, HANDLE, 1f);
        ItemKit.cut(mb, x, y, z, ang, -l - 0.002f, 0.019f * sc, 1f);
        float jx = ItemKit.px(x, ang, l), jz = ItemKit.pz(z, ang, l);
        mb.box(jx, y + 0.020f, jz, 0.035f * sc, 0.022f, 0.022f, ang, ItemKit.TWINE[0], ItemKit.TWINE[1], ItemKit.TWINE[2], false);
        float bx = ItemKit.px(x, ang, l + 0.10f * sc), bz = ItemKit.pz(z, ang, l + 0.10f * sc);
        mb.box(bx, y + 0.018f, bz, 0.075f * sc, 0.012f, 0.07f * sc, ang, BLADE[0] * var, BLADE[1] * var, BLADE[2] * var, false);
        mb.box(ItemKit.px(x, ang, l + 0.19f * sc), y + 0.016f, ItemKit.pz(z, ang, l + 0.19f * sc),
               0.035f * sc, 0.010f, 0.045f * sc, ang, BLADE_L[0] * var, BLADE_L[1] * var, BLADE_L[2] * var, false);
        mb.box(bx, y + 0.0315f, bz, 0.05f * sc, 0.002f, 0.045f * sc, ang, BLADE_DK[0] * var, BLADE_DK[1] * var, BLADE_DK[2] * var, false);
    }
}
