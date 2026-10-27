package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.models.HandBuilder;


public final class Brocheta {
    private Brocheta() {}

    private static final float[] PALO = {0.55f, 0.37f, 0.20f, 1f};

    public static void draw(MeshBuf mb, float x, float y, float z, float rot, int state, float time, int kind) {
        draw(mb, x, y, z, rot, state, time, kind, false);
    }

    public static void draw(MeshBuf mb, float x, float y, float z, float rot, int state, float time, int kind,
                            boolean acostada) {
        int n = (kind == 1) ? 3 : 2;

        if (acostada) {
            ItemKit.rod(mb, x, y, z, rot, 0.22f, 0.020f, 0.016f, 3, 0.01f, 95, PALO, 1f);
            float lx = (float) Math.cos(rot), lz = (float) Math.sin(rot);
            for (int i = 0; i < n; i++) {
                float off = (i - (n - 1) * 0.5f) * 0.075f;
                ItemKit.chunk(mb, x + lx * off, y + 0.046f, z + lz * off, 0.060f, 0.040f, 0.056f, state, 110 + i * 9, 1f);
            }
            if (state == 2) smoke(mb, x, y + 0.20f, z, time, 0.7f);
            return;
        }

        
        mb.box(x, y + 0.31f, z, 0.036f, 0.31f, 0.036f, 0f, PALO[0], PALO[1], PALO[2], false);
        mb.box(x, y + 0.74f, z, 0.027f, 0.12f, 0.027f, 0f, PALO[0] * 1.05f, PALO[1] * 1.05f, PALO[2] * 1.05f, false);
        mb.box(x, y + 0.895f, z, 0.016f, 0.036f, 0.016f, 0f, ItemKit.WOOD_CUT[0], ItemKit.WOOD_CUT[1], ItemKit.WOOD_CUT[2], false);
        for (int i = 0; i < n; i++) {
            float ty = 0.36f + i * 0.15f;
            ItemKit.chunk(mb, x, y + ty, z, 0.085f, 0.062f, 0.085f, state, 120 + i * 13, 1f);
        }
        if (state == 2) smoke(mb, x, y + 0.70f, z, time, 0.9f);
    }

    private static void smoke(MeshBuf mb, float mx, float baseY, float mz, float time, float rise) {
        float a0 = mb.alphaMul;
        mb.alphaMul = 0.35f;
        for (int i = 0; i < 5; i++) {
            float t = (time * 0.4f + i * 0.22f) % 1f;
            float sy = baseY + t * rise;
            float sx = mx + (float) Math.sin(time * 2.1f + i * 1.7f) * 0.05f;
            float sz = mz + (float) Math.cos(time * 1.7f + i * 1.3f) * 0.05f;
            float r = 0.055f + t * 0.075f;
            mb.box(sx, sy, sz, r, r, r, 0f, 0.25f, 0.25f, 0.25f, true);
        }
        mb.alphaMul = a0;
    }

    
    public static void inHand(HandBuilder hb,
                              float x, float y, float z, float dx, float dy, float dz) {
        BrochetaItem.inHand(hb, x, y, z, dx, dy, dz, 0);
    }
}
