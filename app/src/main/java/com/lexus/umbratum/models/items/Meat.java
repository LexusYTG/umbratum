package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.models.HandBuilder;


public final class Meat {
    private Meat() {}

    private static final float[] RED  = {0.68f, 0.22f, 0.18f, 1f};
    private static final float[] DARK = {0.42f, 0.10f, 0.08f, 1f};
    private static final float[] BONE = {0.92f, 0.90f, 0.82f, 1f};
    private static final float[] FAT  = {0.93f, 0.80f, 0.72f, 1f};

    private static void chunk(MeshBuf mb, float x, float y, float z, float s, boolean big) {
        int salt = big ? 71 : 31;
        mb.blob(x, y + s * 0.95f, z, s * 1.30f, s * 0.95f, s * 1.05f, 0.12f, 1, salt,
                RED[0], RED[1], RED[2], 0.60f, 1f, false);
        mb.blob(x + s * 0.40f, y + s * 1.55f, z - s * 0.10f, s * 0.70f, s * 0.45f, s * 0.62f, 0.15f, 0, salt + 2,
                DARK[0], DARK[1], DARK[2], 0.8f, 1f, false);
        mb.blob(x - s * 0.35f, y + s * 1.50f, z + s * 0.45f, s * 0.55f, s * 0.26f, s * 0.40f, 0.12f, 0, salt + 4,
                FAT[0], FAT[1], FAT[2], 0.85f, 1f, false);
        
        float ba = 0.55f, half = big ? 1.05f * s : 0.85f * s;
        float bcx = x - 0.80f * s, bcz = z, by = y + 0.85f * s;
        mb.box(bcx, by, bcz, half, 0.17f * s, 0.17f * s, ba, BONE[0], BONE[1], BONE[2], false);
        float ex = bcx - (float) Math.cos(ba) * half, ez = bcz - (float) Math.sin(ba) * half;
        float nx = -(float) Math.sin(ba) * 0.20f * s, nz = (float) Math.cos(ba) * 0.20f * s;
        mb.blob(ex + nx, by, ez + nz, 0.24f * s, 0.22f * s, 0.24f * s, 0.10f, 0, salt + 6, BONE[0], BONE[1], BONE[2], 0.85f, 1f, false);
        mb.blob(ex - nx, by, ez - nz, 0.24f * s, 0.22f * s, 0.24f * s, 0.10f, 0, salt + 7, BONE[0], BONE[1], BONE[2], 0.85f, 1f, false);
    }

    public static void small(MeshBuf mb, float x, float y, float z, int k, float var, float sc) {
        chunk(mb, x, y, z, 0.050f * var * sc, false);
    }

    public static void big(MeshBuf mb, float x, float y, float z, int k, float var, float sc) {
        chunk(mb, x, y, z, 0.075f * var * sc, true);
    }

    public static void smallInHand(HandBuilder hb, float x, float y, float z) {
        hb.limb(x, y, z, x, y + 0.10f, z, 0f, 0f, 1f, 0.060f, 0.060f, 0.050f, 0.050f, RED, RED, false);
        hb.limb(x + 0.02f, y + 0.09f, z, x + 0.02f, y + 0.12f, z, 0f, 0f, 1f, 0.040f, 0.040f, 0.030f, 0.030f, DARK, DARK, false);
        hb.limb(x - 0.03f, y + 0.07f, z + 0.03f, x - 0.03f, y + 0.115f, z + 0.03f, 0f, 0f, 1f, 0.026f, 0.020f, 0.022f, 0.018f, FAT, FAT, false);
        hb.limb(x - 0.07f, y + 0.10f, z, x + 0.07f, y + 0.13f, z, 0f, 0f, 1f, 0.014f, 0.014f, 0.014f, 0.014f, BONE, BONE, false);
        hb.limb(x - 0.082f, y + 0.098f, z, x - 0.068f, y + 0.102f, z, 0f, 0f, 1f, 0.024f, 0.024f, 0.024f, 0.024f, BONE, BONE, false);
    }

    public static void bigInHand(HandBuilder hb, float x, float y, float z) {
        hb.limb(x, y, z, x, y + 0.14f, z, 0f, 0f, 1f, 0.080f, 0.080f, 0.070f, 0.070f, RED, RED, false);
        hb.limb(x + 0.03f, y + 0.12f, z, x + 0.03f, y + 0.165f, z, 0f, 0f, 1f, 0.055f, 0.055f, 0.040f, 0.040f, DARK, DARK, false);
        hb.limb(x - 0.04f, y + 0.09f, z + 0.04f, x - 0.04f, y + 0.155f, z + 0.04f, 0f, 0f, 1f, 0.036f, 0.028f, 0.030f, 0.024f, FAT, FAT, false);
        hb.limb(x - 0.09f, y + 0.14f, z, x + 0.09f, y + 0.18f, z, 0f, 0f, 1f, 0.018f, 0.018f, 0.018f, 0.018f, BONE, BONE, false);
        hb.limb(x - 0.105f, y + 0.137f, z, x - 0.088f, y + 0.142f, z, 0f, 0f, 1f, 0.030f, 0.030f, 0.030f, 0.030f, BONE, BONE, false);
    }
}
