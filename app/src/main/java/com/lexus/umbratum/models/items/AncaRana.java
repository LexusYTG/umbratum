package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.models.HandBuilder;


public final class AncaRana {
    private AncaRana() {}

    private static final float[] MEAT    = {0.86f, 0.72f, 0.58f, 1f};
    private static final float[] MEAT_DK = {0.62f, 0.48f, 0.36f, 1f};
    private static final float[] BONE    = {0.94f, 0.92f, 0.86f, 1f};
    private static final float[] MEMB    = {0.50f, 0.54f, 0.30f, 1f};
    private static final float[] MEMB_D  = {0.34f, 0.38f, 0.20f, 1f};

    public static void onGround(MeshBuf mb, float x, float y, float z, float ang, float var, float sc) {
        float s = 0.085f * var * sc;
        
        mb.blob(x, y + s * 0.55f, z, s * 1.10f, s * 0.55f, s * 0.80f, 0.08f, 1, 211,
                MEAT[0], MEAT[1], MEAT[2], 0.65f, 1f, false);
        mb.blob(ItemKit.px(x, ang, s * 0.15f), y + s * 0.95f, ItemKit.pz(z, ang, s * 0.15f), s * 0.60f, s * 0.20f, s * 0.45f, 0.08f, 0, 213,
                MEAT_DK[0], MEAT_DK[1], MEAT_DK[2], 0.85f, 1f, false);
        
        mb.box(ItemKit.px(x, ang, s * 1.55f), y + s * 0.28f, ItemKit.pz(z, ang, s * 1.55f), s * 0.55f, s * 0.26f, s * 0.26f, ang,
               MEAT_DK[0], MEAT_DK[1], MEAT_DK[2], false);
        
        float fx = ItemKit.px(x, ang, s * 2.25f), fz = ItemKit.pz(z, ang, s * 2.25f);
        mb.box(fx, y + s * 0.10f, fz, s * 0.55f, s * 0.07f, s * 0.60f, ang, MEMB[0], MEMB[1], MEMB[2], false);
        for (int i = -1; i <= 1; i++) {
            float da = ang + i * 0.45f;
            mb.box(ItemKit.px(fx, da, s * 0.80f), y + s * 0.09f, ItemKit.pz(fz, da, s * 0.80f), s * 0.38f, s * 0.07f, s * 0.07f, da,
                   MEMB_D[0], MEMB_D[1], MEMB_D[2], false);
        }
        
        float bx = ItemKit.px(x, ang, -s * 1.50f), bz = ItemKit.pz(z, ang, -s * 1.50f);
        mb.box(bx, y + s * 0.50f, bz, s * 0.50f, s * 0.10f, s * 0.10f, ang, BONE[0], BONE[1], BONE[2], false);
        float kx = ItemKit.px(x, ang, -s * 2.05f), kz = ItemKit.pz(z, ang, -s * 2.05f);
        float nx = -(float) Math.sin(ang) * s * 0.14f, nz = (float) Math.cos(ang) * s * 0.14f;
        mb.blob(kx + nx, y + s * 0.50f, kz + nz, s * 0.16f, s * 0.14f, s * 0.16f, 0.1f, 0, 217, BONE[0], BONE[1], BONE[2], 0.85f, 1f, false);
        mb.blob(kx - nx, y + s * 0.50f, kz - nz, s * 0.16f, s * 0.14f, s * 0.16f, 0.1f, 0, 219, BONE[0], BONE[1], BONE[2], 0.85f, 1f, false);
    }

    public static void inHand(HandBuilder hb, float x, float y, float z) {
        
        hb.limb(x, y, z, x, y + 0.14f, z + 0.02f, 0f, 0f, 1f, 0.050f, 0.050f, 0.055f, 0.055f, MEAT, MEAT_DK, false);
        hb.limb(x, y + 0.14f, z + 0.02f, x, y + 0.20f, z + 0.03f, 0f, 0f, 1f, 0.014f, 0.014f, 0.008f, 0.008f, BONE, BONE, false);
        hb.limb(x - 0.015f, y + 0.195f, z + 0.03f, x + 0.015f, y + 0.205f, z + 0.03f, 0f, 0f, 1f, 0.016f, 0.016f, 0.016f, 0.016f, BONE, BONE, false);
        
        hb.limb(x, y, z, x + 0.05f, y - 0.05f, z - 0.01f, 0f, 0f, 1f, 0.030f, 0.030f, 0.020f, 0.020f, MEAT_DK, MEAT_DK, false);
        hb.limb(x + 0.05f, y - 0.052f, z - 0.01f, x + 0.05f, y - 0.040f, z - 0.01f, 0f, 0f, 1f, 0.060f, 0.045f, 0.060f, 0.045f, MEMB, MEMB, false);
        hb.limb(x + 0.05f, y - 0.050f, z - 0.05f, x + 0.05f, y - 0.043f, z - 0.075f, 1f, 0f, 0f, 0.008f, 0.008f, 0.006f, 0.006f, MEMB_D, MEMB_D, false);
        hb.limb(x + 0.05f, y - 0.050f, z + 0.03f, x + 0.05f, y - 0.043f, z + 0.055f, 1f, 0f, 0f, 0.008f, 0.008f, 0.006f, 0.006f, MEMB_D, MEMB_D, false);
    }
}
