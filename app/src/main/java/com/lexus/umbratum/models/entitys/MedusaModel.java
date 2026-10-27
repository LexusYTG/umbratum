package com.lexus.umbratum.models.entitys;
import com.lexus.umbratum.models.MeshBuf;


public final class MedusaModel {
    public static final float RADIO_BASE = 0.45f;
    public static final float ALTO_CAMPANA = 0.80f;
    public static final float LARGO_TENTACULO = 1.80f;
    private static final float VUELTAS = 2.4f;

    private MedusaModel() {}

    
    private static MeshBuf M;
    private static float fx, fy, fz, fc, fs;

    private static float wx(float lx, float lz) { return fx + lx * fc - lz * fs; }
    private static float wz(float lx, float lz) { return fz + lx * fs + lz * fc; }

    private static void lq(float ax, float ay, float az, float bx, float by, float bz,
                           float cx, float cy, float cz, float dx, float dy, float dz,
                           float r, float g, float b) {
        M.quad(wx(ax, az), fy + ay, wz(ax, az),
               wx(bx, bz), fy + by, wz(bx, bz),
               wx(cx, cz), fy + cy, wz(cx, cz),
               wx(dx, dz), fy + dy, wz(dx, dz),
               0f, 0f, -1f, r, g, b, true);
    }

    private static void lt(float ax, float ay, float az, float bx, float by, float bz,
                           float cx, float cy, float cz, float r, float g, float b) {
        lq(ax, ay, az, bx, by, bz, cx, cy, cz, cx, cy, cz, r, g, b);
    }

    private static float wf(int an, float wav) {
        return an == 0 ? wav : (an == 1 ? 1f + (wav - 1f) * 0.5f : 1f);
    }

    public static void draw(MeshBuf mb, float cx, float cy, float cz, float R, float yaw, float time,
                            float glow, float tentPhase) {
        M = mb; fx = cx; fy = cy; fz = cz;
        fc = (float) Math.cos(yaw); fs = (float) Math.sin(yaw);

        float alto = R * ALTO_CAMPANA;
        float tentLen = R * LARGO_TENTACULO;

        
        float pulse = 0.90f + 0.10f * (float) Math.sin(time * 3.2f);
        float Rc = R * pulse;
        float h = alto * (1f + (1f - pulse) * 0.8f);

        
        float baseR = 0.22f, baseG = 0.72f, baseB = 0.95f;
        float PI2 = (float) (Math.PI * 2.0);

        
        
        
        final int SEG = 16;
        final int ANI = 6;
        float[] yF = {0f, 0.28f, 0.55f, 0.78f, 0.93f, 1f};
        float[] rF = {1f, 0.94f, 0.76f, 0.50f, 0.22f, 0f};
        float step = PI2 / SEG;

        mb.alphaMul = 2.85f;   
        for (int i = 0; i < SEG; i++) {
            float a0 = i * step, a1 = a0 + step;
            float wav0 = 1f + 0.08f * (float) Math.sin(a0 * 8f + time * 2.8f);
            float wav1 = 1f + 0.08f * (float) Math.sin(a1 * 8f + time * 2.8f);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float stripe = (i % 2 == 0) ? 1.12f : 0.90f;
            for (int an = 0; an < ANI - 1; an++) {
                float y0 = yF[an] * h, y1 = yF[an + 1] * h;
                float r0 = rF[an] * Rc, r1 = rF[an + 1] * Rc;
                float wa0 = wf(an, wav0), wa1 = wf(an, wav1);
                float wb0 = wf(an + 1, wav0), wb1 = wf(an + 1, wav1);
                float k = (an == 0) ? 1.00f : (an == 1 ? 0.80f : (an == 2 ? 0.66f : 0.55f));
                float br = (baseR * k + 0.10f * glow * k) * stripe;
                float bg = (baseG * k + 0.15f * glow * k) * stripe;
                float bb = (baseB * k + 0.08f * glow * k) * stripe;
                lq(c0 * r0 * wa0, y0, s0 * r0 * wa0,
                   c1 * r0 * wa1, y0, s1 * r0 * wa1,
                   c1 * r1 * wb1, y1, s1 * r1 * wb1,
                   c0 * r1 * wb0, y1, s0 * r1 * wb0,
                   br, bg, bb);
            }
            
            lq(c0 * Rc * wav0, 0f, s0 * Rc * wav0,
               c1 * Rc * wav1, 0f, s1 * Rc * wav1,
               c1 * Rc * wav1 * 0.985f, -0.05f * R, s1 * Rc * wav1 * 0.985f,
               c0 * Rc * wav0 * 0.985f, -0.05f * R, s0 * Rc * wav0 * 0.985f,
               0.55f + 0.2f * glow, 0.95f, 1.00f);

            
            if (i % 2 == 0) {
                float am = a0 + step * 0.5f;
                float ca = (float) Math.cos(am), sa = (float) Math.sin(am);
                float wv = 1f + 0.08f * (float) Math.sin(am * 8f + time * 2.8f);
                float wd = 0.022f * R;
                float tx = -sa * wd, tz = ca * wd;
                for (int an = 0; an < 4; an++) {
                    float ya = yF[an] * h, yb = yF[an + 1] * h;
                    float ra = rF[an] * Rc * wf(an, wv) * 1.012f;
                    float rb = rF[an + 1] * Rc * wf(an + 1, wv) * 1.012f;
                    float cr = 0.50f + 0.40f * glow, cg = 0.95f, cb = 1.00f;
                    lq(ca * ra - tx, ya + 0.004f * R, sa * ra - tz,
                       ca * ra + tx, ya + 0.004f * R, sa * ra + tz,
                       ca * rb + tx, yb + 0.004f * R, sa * rb + tz,
                       ca * rb - tx, yb + 0.004f * R, sa * rb - tz,
                       cr, cg, cb);
                }
            }
        }

        
        mb.alphaMul = 2.70f;
        final int SEG2 = 8;
        float step2 = PI2 / SEG2;
        float[] yI = {0.04f, 0.38f, 0.66f, 0.84f};
        float[] rI = {0.86f, 0.70f, 0.42f, 0.00f};
        for (int i = 0; i < SEG2; i++) {
            float a0 = i * step2, a1 = a0 + step2;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            for (int an = 0; an < 3; an++) {
                float y0 = yI[an] * h, y1 = yI[an + 1] * h;
                float r0 = rI[an] * Rc, r1 = rI[an + 1] * Rc;
                float k = 0.55f + 0.15f * an;
                lq(c0 * r0, y0, s0 * r0, c1 * r0, y0, s1 * r0, c1 * r1, y1, s1 * r1, c0 * r1, y1, s0 * r1,
                   0.70f * k + 0.10f * glow, 0.30f * k, 0.95f * k);
            }
        }

        
        for (int k = 0; k < 4; k++) {
            float a = k * (PI2 / 4f) + 0.4f;
            float gr = 0.46f * Rc;
            float gp = 0.75f + 0.25f * (float) Math.sin(time * 2.2f + k * 1.7f);
            mb.blob(cx + (float) (Math.cos(a) * gr) * fc - (float) (Math.sin(a) * gr) * fs,
                    cy + 0.30f * h,
                    cz + (float) (Math.cos(a) * gr) * fs + (float) (Math.sin(a) * gr) * fc,
                    0.13f * R, 0.05f * R, 0.08f * R, 0.04f, 0, 760 + k,
                    0.95f * gp, 0.40f * gp, 0.85f * gp, 0.8f, 1f, true);
        }

        
        mb.alphaMul = 2.80f;
        for (int k = 0; k < 6; k++) {
            float a = k * (PI2 / 6f) + time * 0.25f;
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            float ra = 0.22f * Rc, ya = 0.94f * h;
            float aw = 0.20f;
            float ax0 = (float) Math.cos(a - aw) * ra, az0 = (float) Math.sin(a - aw) * ra;
            float ax1 = (float) Math.cos(a + aw) * ra, az1 = (float) Math.sin(a + aw) * ra;
            float sw = (float) Math.sin(time * 2f + k * 1.3f) * 0.05f * R;
            float tx = ca * 0.10f * Rc + sw, tz = sa * 0.10f * Rc + sw * 0.6f;
            float ty = h + 0.30f * R;
            lt(ax0, ya, az0, ax1, ya, az1, tx, ty, tz, 0.55f + 0.2f * glow, 0.95f, 1.00f);
        }

        
        
        
        mb.alphaMul = 2.80f;
        for (int k = 0; k < 8; k++) {
            float a = (k + 0.5f) * (PI2 / 8f);
            float aw = PI2 / 8f * 0.38f;
            float sw = (float) Math.sin(time * 3f + k * 0.9f);
            float wv = 1f + 0.08f * (float) Math.sin(a * 8f + time * 2.8f);
            float ra = Rc * wv;
            float tr = ra * 0.97f + sw * 0.03f * R;
            float tang = a + sw * 0.05f;
            lt((float) Math.cos(a - aw) * ra, 0f, (float) Math.sin(a - aw) * ra,
               (float) Math.cos(a + aw) * ra, 0f, (float) Math.sin(a + aw) * ra,
               (float) Math.cos(tang) * tr, -0.22f * R - 0.03f * R * sw, (float) Math.sin(tang) * tr,
               0.30f + 0.15f * glow, 0.78f, 0.98f);
        }

        
        mb.alphaMul = 2.75f;
        final int FR = 16;
        for (int k = 0; k < FR; k++) {
            float a = k * (PI2 / FR) + 0.2f;
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            float wv = 1f + 0.08f * (float) Math.sin(a * 8f + time * 2.8f);
            float lx0 = ca * Rc * wv * 0.97f, lz0 = sa * Rc * wv * 0.97f, ly0 = -0.04f * R;
            float len = 0.55f * R;
            for (int sgi = 0; sgi < 3; sgi++) {
                float u0 = sgi / 3f, u1 = (sgi + 1) / 3f;
                float s0 = (float) Math.sin(time * 2.4f + k * 0.9f + u0 * 3f) * 0.05f * R * u0;
                float s1 = (float) Math.sin(time * 2.4f + k * 0.9f + u1 * 3f) * 0.05f * R * u1;
                float wd0 = 0.012f * R * (1f - 0.6f * u0), wd1 = 0.012f * R * (1f - 0.6f * u1);
                float al = 1f - 0.55f * u1;
                float tx = -sa, tz = ca;
                lq(lx0 + tx * s0 - tx * wd0, ly0 - u0 * len, lz0 + tz * s0 - tz * wd0,
                   lx0 + tx * s0 + tx * wd0, ly0 - u0 * len, lz0 + tz * s0 + tz * wd0,
                   lx0 + tx * s1 + tx * wd1, ly0 - u1 * len, lz0 + tz * s1 + tz * wd1,
                   lx0 + tx * s1 - tx * wd1, ly0 - u1 * len, lz0 + tz * s1 - tz * wd1,
                   (0.40f + 0.2f * glow) * al, 0.88f * al, 1.00f * al);
            }
        }

        
        
        
        mb.alphaMul = 2.85f;
        for (int k = 0; k < 4; k++) {
            float a = k * (PI2 / 4f) + 0.35f;
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            float len = 0.85f * R;
            float bx = ca * 0.06f * Rc, bz = sa * 0.06f * Rc;
            float prevx = bx, prevz = bz;
            for (int sgi = 0; sgi < 5; sgi++) {
                float u0 = sgi / 5f, u1 = (sgi + 1) / 5f;
                float ox0 = (float) Math.sin(time * 2f + u0 * 6f + k) * 0.05f * R * (0.3f + u0);
                float ox1 = (float) Math.sin(time * 2f + u1 * 6f + k) * 0.05f * R * (0.3f + u1);
                float x0 = bx + ca * 0.02f * R * u0 * 3f + ox0, z0 = bz + sa * 0.02f * R * u0 * 3f + ox0 * 0.6f;
                float x1 = bx + ca * 0.02f * R * u1 * 3f + ox1, z1 = bz + sa * 0.02f * R * u1 * 3f + ox1 * 0.6f;
                float y0 = 0.02f * R - u0 * len, y1 = 0.02f * R - u1 * len;
                float wd0 = 0.075f * R * (1f - 0.5f * u0), wd1 = 0.075f * R * (1f - 0.5f * u1);
                float tx = -sa, tz = ca;
                float al = 1f - 0.45f * u1;
                float cr = (0.62f + 0.15f * glow) * al, cg = 0.50f * al, cb = 1.00f * al;
                lq(x0 - tx * wd0, y0, z0 - tz * wd0, x0 + tx * wd0, y0, z0 + tz * wd0,
                   x1 + tx * wd1, y1, z1 + tz * wd1, x1 - tx * wd1, y1, z1 - tz * wd1, cr, cg, cb);
                
                float side = (sgi % 2 == 0) ? 1f : -1f;
                lt(x0 + side * tx * wd0, y0, z0 + side * tz * wd0,
                   x1 + side * tx * wd1, y1, z1 + side * tz * wd1,
                   x1 + side * tx * wd1 * 1.9f, y1 - 0.05f * R, z1 + side * tz * wd1 * 1.9f,
                   cr * 0.9f, cg * 1.1f, cb);
                prevx = x1; prevz = z1;
            }
        }

        
        
        
        final int TS = 16;
        float radioEspiralBase = Rc * 0.30f;
        float anchoBase = Rc * 0.045f;

        float[] px = new float[TS + 1];
        float[] py = new float[TS + 1];
        float[] pz = new float[TS + 1];
        for (int i = 0; i <= TS; i++) {
            float u = i / (float) TS;
            float ang = tentPhase * 1.4f + u * VUELTAS * PI2;
            
            float rEsp = radioEspiralBase * Math.min(1f, u * 5f) * (1f - 0.6f * u);
            float lx = (float) Math.cos(ang) * rEsp;
            float lz = (float) Math.sin(ang) * rEsp;
            float ly = -u * tentLen;
            px[i] = cx + lx * fc - lz * fs;
            py[i] = cy + ly;
            pz[i] = cz + lx * fs + lz * fc;       
        }

        mb.alphaMul = 2.92f;   
        for (int i = 0; i < TS; i++) {
            float u = (i + 0.5f) / (float) TS;

            float tx = px[i + 1] - px[i];
            float ty = py[i + 1] - py[i];
            float tz = pz[i + 1] - pz[i];
            float tl = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
            if (tl < 1e-6f) continue;
            tx /= tl; ty /= tl; tz /= tl;

            float perpX, perpZ;
            float horiz = (float) Math.sqrt(tx * tx + tz * tz);
            if (horiz < 0.05f) { perpX = 1f; perpZ = 0f; }
            else { perpX = -tz / horiz; perpZ = tx / horiz; }

            float ancho  = anchoBase * (1f - 0.75f * u);
            float anchoP = anchoBase * (1f - 0.75f * Math.max(0f, u - 1f / TS));

            float fadeTope  = Math.min(1f, u * 5f);
            float fadePunta = (float) Math.pow(1f - u, 0.55f);
            float a = fadeTope * fadePunta * (0.65f + 0.35f * glow);

            float k = u;
            float rT = 0.30f + 0.50f * k;
            float gT = 0.80f + 0.15f * k;
            float bT = 1.00f - 0.40f * k;

            float a0x = px[i]     - perpX * anchoP, a0z = pz[i]     - perpZ * anchoP;
            float a1x = px[i]     + perpX * anchoP, a1z = pz[i]     + perpZ * anchoP;
            float b0x = px[i + 1] - perpX * ancho,  b0z = pz[i + 1] - perpZ * ancho;
            float b1x = px[i + 1] + perpX * ancho,  b1z = pz[i + 1] + perpZ * ancho;

            mb.quad(a0x, py[i],     a0z,
                    a1x, py[i],     a1z,
                    b1x, py[i + 1], b1z,
                    b0x, py[i + 1], b0z,
                    0f, 0f, -1f, rT * a, gT * a, bT * a, true);
        }

        
        for (int i = 4; i < TS; i += 4) {
            float np = 0.6f + 0.4f * (float) Math.sin(time * 3f + i);
            float nr = Rc * 0.040f;
            mb.blob(px[i], py[i], pz[i], nr, nr, nr, 0.03f, 0, 720 + i,
                    0.50f * np, 0.95f * np, 1.00f * np, 0.8f, 1f, true);
        }

        
        
        
        float perlaY = py[TS];
        float perlaX = px[TS];
        float perlaZ = pz[TS];
        float perlaPulse = 0.7f + 0.3f * (float) Math.sin(tentPhase * 2.4f);
        float pr = Rc * 0.20f;
        float pR = 0.75f * (0.5f + 0.5f * glow) * perlaPulse;
        float pG = 0.95f * (0.5f + 0.5f * glow) * perlaPulse;
        float pB = 1.00f * (0.5f + 0.5f * glow) * perlaPulse;
        mb.blob(perlaX, perlaY, perlaZ, pr, pr, pr, 0.05f, 0,
                700 + (int) (R * 100f), pR, pG, pB, 0.7f, 1f, true);
        mb.blob(perlaX, perlaY, perlaZ, pr * 1.8f, pr * 1.8f, pr * 1.8f, 0.05f, 0,
                740 + (int) (R * 100f), pR * 0.5f, pG * 0.5f, pB * 0.5f, 0.25f, 1f, true);

        mb.alphaMul = 1f;
    }
}
