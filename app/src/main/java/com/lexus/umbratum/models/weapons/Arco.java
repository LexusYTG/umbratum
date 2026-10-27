package com.lexus.umbratum.models.weapons;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.*;
import com.lexus.umbratum.models.HandBuilder;


public final class Arco {
    private Arco() {}
    private static final float[] MADERA = {0.42f, 0.28f, 0.14f, 1f};
    private static final float[] MADERA_D = {0.28f, 0.18f, 0.09f, 1f};
    private static final float[] CUERDA = {0.85f, 0.82f, 0.72f, 1f};

    public static void onGround(MeshBuf mb, float x, float y, float z, float ang, float var, float sc) {
        float r = 0.20f * sc;
        float cs = (float) Math.cos(ang), sn = (float) Math.sin(ang);
        float px = -sn, pz = cs;
        for (int i = 0; i <= 6; i++) {
            float a = -1.4f + 2.8f * i / 6f;
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            float lx = px * ca * r, lz = pz * ca * r;
            if (i > 0) {
                float ax = x + px * (float) Math.cos(-1.4f + 2.8f * (i - 1) / 6f) * r;
                float az = z + pz * (float) Math.cos(-1.4f + 2.8f * (i - 1) / 6f) * r;
                float bx = x + lx, bz = z + lz;
                float mx = (ax + bx) * 0.5f, mz = (az + bz) * 0.5f;
                float segL = (float) Math.sqrt((bx-ax)*(bx-ax) + (bz-az)*(bz-az));
                float segA = (float) Math.atan2(bz-az, bx-ax);
                mb.box(mx, y + 0.012f * sc, mz, segL * 0.55f, 0.014f * sc, 0.014f * sc, segA,
                       MADERA[0] * var, MADERA[1] * var, MADERA[2] * var, false);
            }
        }
        
        float p1ca = (float) Math.cos(-1.4f), p2ca = (float) Math.cos(1.4f);
        mb.box(x, y + 0.012f * sc, z, Math.abs(p2ca - p1ca) * r * 0.55f, 0.004f, 0.004f, ang,
               CUERDA[0], CUERDA[1], CUERDA[2], false);
    }

    public static void inHand(HandBuilder hb, float gx, float gy, float gz, float dx, float dy, float dz) {
        
        float fx = dx, fz = dz;
        float fl = (float) Math.sqrt(fx * fx + fz * fz);
        if (fl < 1e-4f) { fx = 0f; fz = 1f; fl = 1f; }
        fx /= fl; fz /= fl;
        
        
        
        float radio = 0.42f;
        float cx = gx - fx * radio;
        float cy = gy;
        float cz = gz - fz * radio;
        final int N = 8;
        float a0 = -1.45f, a1 = 1.45f;
        float antX = 0f, antY = 0f, antZ = 0f;
        for (int i = 0; i <= N; i++) {
            float ang = a0 + (a1 - a0) * i / N;
            float ca = (float) Math.cos(ang);
            float sa = (float) Math.sin(ang);
            float lx = cx + fx * ca * radio;
            float ly = cy + sa * radio;
            float lz = cz + fz * ca * radio;
            if (i > 0) {
                hb.limb(antX, antY, antZ, lx, ly, lz, 0f, 0f, 1f,
                        0.016f, 0.016f, 0.016f, 0.016f, MADERA, MADERA_D, false);
            }
            antX = lx; antY = ly; antZ = lz;
        }
        
        float p1x = cx + fx * (float) Math.cos(a0) * radio;
        float p1y = cy + (float) Math.sin(a0) * radio;
        float p1z = cz + fz * (float) Math.cos(a0) * radio;
        float p2x = cx + fx * (float) Math.cos(a1) * radio;
        float p2y = cy + (float) Math.sin(a1) * radio;
        float p2z = cz + fz * (float) Math.cos(a1) * radio;
        hb.limb(p1x, p1y, p1z, p2x, p2y, p2z, 0f, 0f, 1f,
                0.005f, 0.005f, 0.005f, 0.005f, CUERDA, CUERDA, false);
    }
}
