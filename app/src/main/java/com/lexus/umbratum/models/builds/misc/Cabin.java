package com.lexus.umbratum.models.builds.misc;
import com.lexus.umbratum.models.MeshBuf;


public final class Cabin {
    
    private static final boolean CRACKED_GLASS = true;

    private final MeshBuf mb;
    private float ox, oy, oz;
    public Cabin(MeshBuf mb) { this.mb = mb; }
    public void begin(float px, float py, float pz) { ox = px; oy = py; oz = pz; }

    
    private static final float[] HULL    = {0.12f, 0.13f, 0.15f};
    private static final float[] HULL_L  = {0.18f, 0.19f, 0.23f};
    private static final float[] HULL_D  = {0.08f, 0.09f, 0.11f};
    private static final float[] FRAME   = {0.22f, 0.23f, 0.27f};
    private static final float[] FLOOR   = {0.10f, 0.11f, 0.13f};
    private static final float[] CEIL    = {0.06f, 0.07f, 0.09f};
    private static final float[] CONSOLE = {0.18f, 0.19f, 0.22f};
    private static final float[] CONS_TOP= {0.13f, 0.14f, 0.17f};
    private static final float[] SEAT    = {0.15f, 0.12f, 0.11f};
    private static final float[] DARK    = {0.04f, 0.04f, 0.05f};
    private static final float[] OCHRE   = {0.42f, 0.32f, 0.06f};
    private static final float[] METAL   = {0.62f, 0.63f, 0.68f};

    
    private void box(float cx, float cy, float cz, float hx, float hy, float hz, float[] c) {
        mb.box(cx, cy, cz, hx, hy, hz, 0f, c[0], c[1], c[2], false);
    }

    private void glow(float cx, float cy, float cz, float hx, float hy, float hz, float r, float g, float b) {
        mb.box(cx, cy, cz, hx, hy, hz, 0f, r, g, b, true);
    }

    
    private void flat(float cx, float y, float cz, float hx, float hz, float r, float g, float b, boolean em) {
        mb.quad(cx - hx, y, cz - hz, cx + hx, y, cz - hz, cx + hx, y, cz + hz, cx - hx, y, cz + hz,
                0f, 1f, 0f, r, g, b, em);
    }

    
    private void sideQuad(float x, float cy, float cz, float hy, float hz, float nx, float r, float g, float b, boolean em) {
        mb.quad(x, cy - hy, cz - hz, x, cy - hy, cz + hz, x, cy + hy, cz + hz, x, cy + hy, cz - hz,
                nx, 0f, 0f, r, g, b, em);
    }

    
    private void plate(float cx, float cy, float z, float hx, float hy, float[] c) {
        mb.quad(cx - hx, cy - hy, z, cx + hx, cy - hy, z, cx + hx, cy + hy, z, cx - hx, cy + hy, z,
                0f, 0f, -1f, c[0], c[1], c[2], false);
    }

    
    private void panel(float cx, float cy, float z, float hx, float hy, float r, float g, float b) {
        mb.quad(cx - hx, cy - hy, z, cx + hx, cy - hy, z, cx + hx, cy + hy, z, cx - hx, cy + hy, z,
                0f, 0f, -1f, r, g, b, true);
    }

    
    private void seg(float x0, float y0, float x1, float y1, float z, float w, float r, float g, float b) {
        float dx = x1 - x0, dy = y1 - y0;
        float l = (float) Math.sqrt(dx * dx + dy * dy);
        if (l < 1e-6f) return;
        float nx = -dy / l * w, ny = dx / l * w;
        mb.quad(x0 - nx, y0 - ny, z, x1 - nx, y1 - ny, z, x1 + nx, y1 + ny, z, x0 + nx, y0 + ny, z,
                0f, 0f, -1f, r, g, b, true);
    }

    private static float len(float x, float y, float z) { return (float) Math.sqrt(x * x + y * y + z * z); }

    

    private void starfield(float ax, float ay, float az, float bx, float by, float bz,
                           float cx, float cy, float cz, float dx, float dy, float dz,
                           float nx, float ny, float nz, int salt, int count, float time) {
        mb.quad(ax, ay, az, bx, by, bz, cx, cy, cz, dx, dy, dz, nx, ny, nz, 0.03f, 0.04f, 0.08f, true);
        float ux = bx - ax, uy = by - ay, uz = bz - az;
        float vx = dx - ax, vy = dy - ay, vz = dz - az;
        float ul = len(ux, uy, uz), vl = len(vx, vy, vz), nl = len(nx, ny, nz);
        nx /= nl; ny /= nl; nz /= nl;
        for (int k = 0; k < count; k++) {
            float s1 = MeshBuf.rnd(k, salt * 13);
            float s2 = MeshBuf.rnd(k, salt * 13 + 7);
            float s3 = MeshBuf.rnd(k, salt * 13 + 31);
            float u = 0.03f + 0.94f * s1, v = 0.03f + 0.94f * s2;
            float px = ax + ux * u + vx * v + nx * 0.004f;
            float py = ay + uy * u + vy * v + ny * 0.004f;
            float pz = az + uz * u + vz * v + nz * 0.004f;
            float sz = 0.006f + 0.010f * s3 * s3;
            float tw = 0.85f + 0.15f * (float) Math.sin(time * (0.4f + s3 * 1.2f) + k);
            float b = (0.45f + 0.55f * s3) * tw;
            float r = b, g = b, bl = b * 1.1f;
            if (s3 > 0.93f) { g = b * 0.8f; bl = b * 0.7f; }
            float ex = ux / ul * sz, ey = uy / ul * sz, ez = uz / ul * sz;
            float fx = vx / vl * sz, fy = vy / vl * sz, fz = vz / vl * sz;
            mb.quad(px - ex - fx, py - ey - fy, pz - ez - fz, px + ex - fx, py + ey - fy, pz + ez - fz,
                    px + ex + fx, py + ey + fy, pz + ez + fz, px - ex + fx, py - ey + fy, pz - ez + fz,
                    nx, ny, nz, r, g, bl, true);
        }
    }

    public void draw(float time, float alarmK) {
        
        float alarmaPulse = (0.5f + 0.5f * (float) Math.sin(time * 14f)) * (0.3f + 0.7f * alarmK);
        float halo = (0.5f + 0.5f * (float) Math.sin(time * 14f)) * alarmK;

        hull();
        sideWall(-1f, time, alarmaPulse, halo);
        sideWall( 1f, time, alarmaPulse, halo);
        frontWall(time);
        ceiling(time, alarmK, halo);
        console(time, alarmK);
        seat(time);
        stick(time);
        alarms(time, alarmK, alarmaPulse);
    }

    
    private void hull() {
        
        box(0, -1.15f, 0.9f, 1.4f, 0.10f, 1.5f, FLOOR);
        for (int i = 0; i < 7; i++)
            flat(-0.9f + i * 0.3f, -1.049f, 0.9f, 0.010f, 1.45f, DARK[0], DARK[1], DARK[2], false);
        for (int i = 0; i < 3; i++)
            flat(0, -1.049f, i * 0.9f, 1.34f, 0.012f, DARK[0], DARK[1], DARK[2], false);
        for (int i = 0; i < 10; i++) {
            float[] hc = (i & 1) == 0 ? OCHRE : DARK;
            flat(-0.9f + i * 0.2f, -1.046f, 1.08f, 0.10f, 0.05f, hc[0], hc[1], hc[2], false);
        }
        
        box(0, -0.10f, -0.75f, 1.4f, 1.0f, 0.10f, HULL_D);
        
        box(0, -0.20f, -0.645f, 0.43f, 0.73f, 0.008f, HULL);
        box(-0.46f, -0.20f, -0.642f, 0.03f, 0.76f, 0.012f, FRAME);
        box( 0.46f, -0.20f, -0.642f, 0.03f, 0.76f, 0.012f, FRAME);
        box(0, 0.56f, -0.642f, 0.49f, 0.03f, 0.012f, FRAME);
        box(0, -0.96f, -0.642f, 0.49f, 0.03f, 0.012f, FRAME);
        box(0, -0.20f, -0.630f, 0.16f, 0.022f, 0.012f, METAL);
        box(0, -0.20f, -0.630f, 0.022f, 0.16f, 0.012f, METAL);
        box(0, -0.20f, -0.626f, 0.05f, 0.05f, 0.016f, FRAME);
    }

    
    private void sideWall(float s, float time, float alarmaPulse, float halo) {
        float x = 1.45f * s;
        
        box(x, -0.60f, 0.90f, 0.10f, 0.50f, 1.50f, HULL);
        box(x, 0.725f, 0.90f, 0.10f, 0.175f, 1.50f, HULL);
        box(x, 0.225f, -0.45f, 0.10f, 0.325f, 0.15f, HULL);
        box(x, 0.225f, 2.15f, 0.10f, 0.325f, 0.25f, HULL);
        
        float fx = s * 1.325f;
        box(fx, 0.575f, 0.80f, 0.025f, 0.025f, 1.15f, FRAME);
        box(fx, -0.125f, 0.80f, 0.025f, 0.025f, 1.15f, FRAME);
        box(fx, 0.225f, -0.325f, 0.025f, 0.375f, 0.025f, FRAME);
        box(fx, 0.225f, 1.925f, 0.025f, 0.375f, 0.025f, FRAME);
        box(fx, 0.225f, 0.80f, 0.020f, 0.325f, 0.015f, FRAME);
        
        starfield(s * 1.40f, -0.10f, -0.30f,
                  s * 1.40f, -0.10f,  1.90f,
                  s * 1.40f,  0.55f,  1.90f,
                  s * 1.40f,  0.55f, -0.30f, -s, 0f, 0f, s < 0 ? 22 : 33, 28, time);
        
        box(s * 1.335f, -0.58f, 0.80f, 0.015f, 0.40f, 1.00f, HULL_L);
        for (int i = 0; i < 8; i++) {
            float ph = MeshBuf.rnd(i + (s > 0 ? 20 : 0), 3);
            float on = (float) Math.sin(time * (0.6f + ph * 2f) + ph * 6.28f) > -0.3f ? 1f : 0.2f;
            float r, g, b;
            if (s > 0 && i == 5) { r = 0.25f + 0.65f * alarmaPulse; g = 0.05f; b = 0.05f; on = 1f; }
            else if (ph < 0.5f)  { r = 0.20f; g = 0.90f; b = 0.30f; }
            else if (ph < 0.8f)  { r = 0.95f; g = 0.60f; b = 0.10f; }
            else                 { r = 0.20f; g = 0.70f; b = 0.95f; }
            sideQuad(s * 1.318f, -0.30f, -0.10f + i * 0.24f, 0.012f, 0.035f, -s, r * on, g * on, b * on, true);
        }
        
        for (int i = 0; i < 4; i++) sideQuad(s * 1.3165f, -0.50f - i * 0.07f, 0.80f, 0.012f, 0.55f, -s, DARK[0], DARK[1], DARK[2], false);
        
        glow(s * 1.335f, 0.82f, 0.80f, 0.010f, 0.012f, 1.40f,
             0.12f + 0.85f * halo, 0.03f + 0.07f * halo, 0.03f + 0.07f * halo);
    }

    
    private void frontWall(float time) {
        box(0, -0.80f, 2.35f, 1.4f, 0.35f, 0.10f, HULL);     
        box(0,  0.80f, 2.35f, 1.4f, 0.15f, 0.10f, HULL);     
        box(-1.10f, -0.10f, 2.35f, 0.30f, 1.0f, 0.10f, HULL); 
        box( 1.10f, -0.10f, 2.35f, 0.30f, 1.0f, 0.10f, HULL); 
        
        box(0, -0.425f, 2.225f, 0.85f, 0.025f, 0.025f, FRAME);
        box(0,  0.625f, 2.225f, 0.85f, 0.025f, 0.025f, FRAME);
        box(-0.775f, 0.10f, 2.225f, 0.025f, 0.55f, 0.025f, FRAME);
        box( 0.775f, 0.10f, 2.225f, 0.025f, 0.55f, 0.025f, FRAME);
        starfield(-0.78f, -0.42f, 2.30f,
                   0.78f, -0.42f, 2.30f,
                   0.78f,  0.62f, 2.30f,
                  -0.78f,  0.62f, 2.30f, 0f, 0f, -1f, 11, 46, time);
        if (CRACKED_GLASS) {
            float z = 2.285f, w = 0.0035f, r = 0.26f, g = 0.31f, b = 0.40f;
            seg(0.74f, -0.40f, 0.56f, -0.26f, z, w, r, g, b);
            seg(0.56f, -0.26f, 0.50f, -0.06f, z, w, r, g, b);
            seg(0.50f, -0.06f, 0.58f,  0.10f, z, w * 0.8f, r, g, b);
            seg(0.56f, -0.26f, 0.36f, -0.30f, z, w * 0.8f, r, g, b);
            seg(0.50f, -0.06f, 0.34f,  0.02f, z, w * 0.7f, r, g, b);
        }
    }

    
    private void ceiling(float time, float alarmK, float halo) {
        box(0, 0.95f, 0.9f, 1.4f, 0.08f, 1.5f, CEIL);
        float[] bz = {-0.35f, 0.95f, 2.05f};
        for (float z : bz) {
            box(0, 0.80f, z, 1.35f, 0.07f, 0.05f, HULL_D);
            box(-1.15f, 0.70f, z, 0.055f, 0.055f, 0.03f, FRAME);
            box( 1.15f, 0.70f, z, 0.055f, 0.055f, 0.03f, FRAME);
        }
        box(-1.15f, 0.70f, 0.80f, 0.04f, 0.04f, 1.45f, HULL_L);
        box( 1.15f, 0.70f, 0.80f, 0.04f, 0.04f, 1.45f, HULL_L);
        
        float fl = MeshBuf.rnd((int) (time * 8f), 5) > 0.93f ? 0.15f : 1f;
        float k = fl * (1f - 0.8f * alarmK);
        float lr = 0.40f * k + 0.60f * halo, lg = 0.48f * k, lb = 0.60f * k;
        float[] lz = {0.30f, 1.50f};
        float[] lh = {0.50f, 0.45f};
        for (int i = 0; i < 2; i++) {
            box(-0.15f, 0.85f, lz[i], 0.015f, 0.02f, lh[i], FRAME);
            box( 0.15f, 0.85f, lz[i], 0.015f, 0.02f, lh[i], FRAME);
            glow(0, 0.856f, lz[i], 0.12f, 0.008f, lh[i] - 0.02f, lr, lg, lb);
        }
    }

    
    private void console(float time, float alarmK) {
        box(0, -0.60f, 1.55f, 1.10f, 0.22f, 0.35f, CONSOLE);
        box(0, -0.376f, 1.60f, 1.00f, 0.004f, 0.28f, CONS_TOP);
        
        for (int g = -1; g <= 1; g += 2)
            for (int i = 0; i < 3; i++) plate(g * 0.70f, -0.62f - i * 0.06f, 1.198f, 0.30f, 0.012f, DARK);

        
        for (int i = 0; i < 5; i++) {
            float x0 = -0.85f + i * 0.42f, y0 = -0.44f;
            float pu = 0.5f + 0.5f * (float) Math.sin(time * 3f + i * 1.7f);
            float cr = 0.30f + 0.50f * pu, cg = 0.55f + 0.30f * pu, cb = 0.75f + 0.20f * pu;
            box(x0, y0, 1.205f, 0.19f, 0.10f, 0.012f, DARK);              
            panel(x0, y0, 1.190f, 0.16f, 0.08f, 0.02f, 0.04f, 0.06f);       
            float z = 1.187f;
            if (i == 0) {
                for (int b = 0; b < 3; b++) {
                    float l = 0.05f + 0.09f * (0.5f + 0.5f * (float) Math.sin(time * (1.1f + b * 0.6f) + b));
                    panel(x0 - 0.14f + l, y0 + 0.045f - b * 0.045f, z, l, 0.010f, cr, cg, cb);
                }
            } else if (i == 1) {
                for (int k = 0; k < 6; k++) {
                    float h = 0.01f + 0.05f * (0.5f + 0.5f * (float) Math.sin(time * (0.8f + k * 0.37f) + k * 1.9f));
                    panel(x0 - 0.12f + k * 0.048f, y0 - 0.065f + h, z, 0.014f, h, cr, cg, cb);
                }
            } else if (i == 2) {
                radar(x0, y0, z, time);
            } else if (i == 3) {
                float px = x0 - 0.14f, py = y0;
                for (int k = 1; k <= 10; k++) {
                    float nx = x0 - 0.14f + k * 0.028f;
                    float ny = y0 + 0.030f * (float) Math.sin(time * 2f + k * 0.9f)
                                  + 0.015f * (float) Math.sin(time * 5.3f + k * 2.1f);
                    seg(px, py, nx, ny, z, 0.004f, cr, cg, cb);
                    px = nx; py = ny;
                }
            } else {
                if (alarmK > 0.01f) {
                    float bl = (0.5f + 0.5f * (float) Math.sin(time * 14f)) * alarmK;
                    panel(x0, y0 + 0.01f, z, 0.10f, 0.045f, 0.90f * bl, 0.10f * bl, 0.08f * bl);
                    panel(x0, y0 - 0.06f, z, 0.12f, 0.008f, 0.90f * bl, 0.10f * bl, 0.08f * bl);
                } else {
                    for (int b = 0; b < 3; b++) panel(x0 - 0.14f + 0.06f + b * 0.05f, y0, z, 0.02f, 0.012f + b * 0.012f, 0.2f, 0.8f, 0.3f);
                }
            }
        }

        
        for (int row = 0; row < 2; row++) {
            for (int i = 0; i < 8; i++) {
                float ph = MeshBuf.rnd(i + 8 * row, 17);
                float x = -0.85f + i * 0.24f, z = 1.38f + row * 0.17f;
                if (ph < 0.35f) { flat(x, -0.370f, z, 0.026f, 0.02f, DARK[0], DARK[1], DARK[2], false); continue; }
                float on = (float) Math.sin(time * (0.5f + ph * 3f) + ph * 20f) > -0.4f ? 1f : 0.25f;
                float r, g, b;
                if (ph < 0.55f)      { r = 0.20f; g = 0.90f; b = 0.30f; }
                else if (ph < 0.75f) { r = 0.95f; g = 0.60f; b = 0.10f; }
                else if (ph < 0.90f) { r = 0.20f; g = 0.70f; b = 0.95f; }
                else                 { r = 0.90f; g = 0.15f; b = 0.10f; }
                flat(x, -0.370f, z, 0.026f, 0.02f, r * on, g * on, b * on, true);
            }
        }
        
        for (int j = 0; j < 6; j++) {
            float x = -0.75f + j * 0.30f;
            flat(x, -0.370f, 1.74f, 0.022f, 0.022f, DARK[0], DARK[1], DARK[2], false);
            box(x, -0.345f, 1.74f, 0.008f, 0.026f, 0.008f, METAL);
        }
        
        float sp = 0.5f + 0.5f * (float) Math.sin(time * 1.3f);
        glow(0, -0.372f, 1.84f, 0.70f, 0.003f, 0.012f, 0.05f + 0.10f * sp, 0.30f + 0.25f * sp, 0.40f + 0.25f * sp);
    }

    
    private void radar(float cx, float cy, float z, float time) {
        float R = 0.068f;
        float px = cx + R, py = cy;
        for (int k = 1; k <= 12; k++) {
            float a = k * 6.2832f / 12f;
            float nx = cx + (float) Math.cos(a) * R, ny = cy + (float) Math.sin(a) * R;
            seg(px, py, nx, ny, z, 0.0025f, 0.12f, 0.45f, 0.40f);
            px = nx; py = ny;
        }
        seg(cx - R, cy, cx + R, cy, z, 0.0012f, 0.06f, 0.22f, 0.20f);
        seg(cx, cy - R, cx, cy + R, z, 0.0012f, 0.06f, 0.22f, 0.20f);
        float th = time * 1.6f;
        seg(cx, cy, cx + (float) Math.cos(th) * R, cy + (float) Math.sin(th) * R, z - 0.003f, 0.0030f, 0.30f, 1.00f, 0.80f);
        for (int e = 0; e < 3; e++) {
            float a = 6.2832f * MeshBuf.rnd(e, 77);
            float r = R * (0.25f + 0.65f * MeshBuf.rnd(e, 78));
            float d = ((th - a) % 6.2832f + 6.2832f) % 6.2832f;
            float br = d < 2.5f ? 1f - d / 2.5f : 0f;
            if (br > 0.02f) panel(cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r, z - 0.003f,
                                  0.006f, 0.006f, 0.40f * br, 1.00f * br, 0.80f * br);
        }
    }

    
    private void seat(float time) {
        box(0, -0.72f, -0.05f, 0.42f, 0.08f, 0.44f, SEAT);
        box(0, -0.15f, -0.55f, 0.38f, 0.55f, 0.08f, SEAT);
        box(0, 0.52f, -0.54f, 0.20f, 0.14f, 0.09f, SEAT);
        box(0, -0.93f, -0.05f, 0.10f, 0.13f, 0.10f, HULL_D);
        box(0, -1.03f, -0.05f, 0.30f, 0.02f, 0.30f, HULL_D);
        for (int g = -1; g <= 1; g += 2) {
            float x = g * 0.50f;
            box(x, -0.50f, 0.10f, 0.07f, 0.035f, 0.38f, SEAT);
            box(x, -0.58f, -0.20f, 0.05f, 0.05f, 0.06f, HULL_D);
            for (int i = 0; i < 3; i++) {
                float on = (float) Math.sin(time * (1f + i * 0.7f) + g) > -0.5f ? 1f : 0.3f;
                float r = i == 0 ? 0.20f : (i == 1 ? 0.95f : 0.20f);
                float gg = i == 0 ? 0.90f : (i == 1 ? 0.60f : 0.70f);
                float b = i == 0 ? 0.30f : (i == 1 ? 0.10f : 0.95f);
                flat(x, -0.463f, 0.00f + i * 0.15f, 0.018f, 0.018f, r * on, gg * on, b * on, true);
            }
        }
    }

    
    private void stick(float time) {
        float j = (float) Math.sin(time * 1.3f) * 0.004f;
        box(0, -0.98f, 0.60f, 0.20f, 0.06f, 0.20f, HULL_D);
        box(0, -0.88f, 0.60f, 0.12f, 0.05f, 0.12f, DARK);
        box(0, -0.80f, 0.60f, 0.09f, 0.04f, 0.09f, DARK);
        box(j, -0.62f, 0.60f, 0.035f, 0.18f, 0.035f, METAL);
        mb.blob(j, -0.38f, 0.60f, 0.075f, 0.095f, 0.070f, 0.05f, 0, 61, 0.14f, 0.14f, 0.16f, 0.7f, 1.0f, false);
        box(j, -0.40f, 0.53f, 0.018f, 0.035f, 0.012f, FRAME);
        glow(j, -0.292f, 0.575f, 0.015f, 0.010f, 0.015f, 0.9f, 0.12f, 0.08f);
    }

    
    private void alarms(float time, float alarmK, float alarmaPulse) {
        box(-0.90f, 0.83f, 1.30f, 0.17f, 0.04f, 0.17f, HULL_D);
        box( 0.90f, 0.83f, 1.30f, 0.17f, 0.04f, 0.17f, HULL_D);
        float baseR = 0.25f + 0.75f * alarmaPulse;
        float baseG = 0.10f + 0.20f * alarmaPulse;
        float baseB = 0.10f + 0.20f * alarmaPulse;
        mb.blob(-0.90f, 0.72f, 1.30f, 0.14f, 0.14f, 0.14f, 0.10f, 0, 41, baseR, baseG, baseB, 0.7f, 1.0f, true);
        mb.blob( 0.90f, 0.72f, 1.30f, 0.14f, 0.14f, 0.14f, 0.10f, 0, 42, baseR, baseG, baseB, 0.7f, 1.0f, true);
        if (alarmK > 0.01f) {
            float ap2 = 0.5f + 0.5f * (float) Math.sin(time * 14f);
            float halo = ap2 * alarmK;
            mb.blob(-0.90f, 0.72f, 1.30f, 0.42f, 0.42f, 0.42f, 0.10f, 0, 43,
                    0.9f * halo, 0.10f * halo, 0.10f * halo, 0.4f, 1.0f, true);
            mb.blob( 0.90f, 0.72f, 1.30f, 0.42f, 0.42f, 0.42f, 0.10f, 0, 44,
                    0.9f * halo, 0.10f * halo, 0.10f * halo, 0.4f, 1.0f, true);
        }
    }
}
