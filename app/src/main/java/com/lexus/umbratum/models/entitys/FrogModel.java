package com.lexus.umbratum.models.entitys;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.models.Prims;
import com.lexus.umbratum.logica.mundo.World;

import com.lexus.umbratum.entitys.passive.Frogs;
import java.util.List;


public final class FrogModel {
    private final MeshBuf mb;
    private final Prims P;
    public FrogModel(MeshBuf mb) { this.mb = mb; this.P = new Prims(mb); }

    
    static final float[] GREEN    = {0.22f, 0.58f, 0.42f};
    static final float[] GREEN_DK = {0.12f, 0.36f, 0.30f};
    static final float[] BELLY    = {0.78f, 0.90f, 0.70f};
    static final float[] EYE_W    = {1.00f, 0.80f, 0.25f};   
    static final float[] PUPIL    = {0.04f, 0.05f, 0.05f};
    static final float[] WEB      = {0.50f, 0.85f, 0.62f};
    static final float[] WEB_EDGE = {0.70f, 1.00f, 0.80f};
    static final float[] SPOT     = {0.45f, 1.00f, 0.75f};
    static final float[] SAC      = {0.98f, 0.72f, 0.48f};
    static final float[] TONGUE   = {0.88f, 0.38f, 0.48f};
    static final float[] DEAD_G   = {0.30f, 0.42f, 0.34f};
    static final float[] DEAD_DK  = {0.20f, 0.28f, 0.24f};
    static final float[] DEAD_WEB = {0.36f, 0.50f, 0.40f};

    
    
    
    private void face(float ax, float ay, float az, float bx, float by, float bz,
                      float cx, float cy, float cz, float ox, float oy, float oz, float[] col) {
        float ux = bx - ax, uy = by - ay, uz = bz - az;
        float vx = cx - ax, vy = cy - ay, vz = cz - az;
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-9f) return;
        nx /= l; ny /= l; nz /= l;
        float mx = (ax + bx + cx) / 3f - ox, my = (ay + by + cy) / 3f - oy, mz = (az + bz + cz) / 3f - oz;
        if (nx * mx + ny * my + nz * mz > 0f) {
            P.tri(ax, ay, az, cx, cy, cz, bx, by, bz, nx, ny, nz, col);
        } else {
            P.tri(ax, ay, az, bx, by, bz, cx, cy, cz, -nx, -ny, -nz, col);
        }
    }

    private void fin(float ax, float ay, float az, float bx, float by, float bz,
                     float cx, float cy, float cz, float[] col) {
        float ux = bx - ax, uy = by - ay, uz = bz - az;
        float vx = cx - ax, vy = cy - ay, vz = cz - az;
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-9f) return;
        nx /= l; ny /= l; nz /= l;
        P.tri(ax, ay, az, bx, by, bz, cx, cy, cz, -nx, -ny, -nz, col);
        P.tri(ax, ay, az, cx, cy, cz, bx, by, bz, nx, ny, nz, col);
    }

    
    private void gem(float cx, float cy, float cz, float rx, float ry, float rz, float[] col) {
        for (int a = -1; a <= 1; a += 2) {
            for (int b = -1; b <= 1; b += 2) {
                for (int c = -1; c <= 1; c += 2) {
                    face(cx + rx * a, cy, cz, cx, cy + ry * b, cz, cx, cy, cz + rz * c, cx, cy, cz, col);
                }
            }
        }
    }

    private void prism(float x1, float y1, float z1, float x2, float y2, float z2,
                       float r1, float r2, int sides, float[] col) {
        float dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6f) return;
        dx /= len; dy /= len; dz /= len;
        float ax = 0f, ay = 1f, az = 0f;
        if (Math.abs(dy) > 0.92f) { ax = 1f; ay = 0f; az = 0f; }
        float ux = dy * az - dz * ay, uy = dz * ax - dx * az, uz = dx * ay - dy * ax;
        float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= ul; uy /= ul; uz /= ul;
        float vx = dy * uz - dz * uy, vy = dz * ux - dx * uz, vz = dx * uy - dy * ux;
        float ox = (x1 + x2) * 0.5f, oy = (y1 + y2) * 0.5f, oz = (z1 + z2) * 0.5f;
        float step = (float) (2.0 * Math.PI / sides);
        float off = step * 0.5f;
        for (int i = 0; i < sides; i++) {
            float a0 = off + i * step, a1 = off + (i + 1) * step;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float p0x = x1 + (ux * c0 + vx * s0) * r1, p0y = y1 + (uy * c0 + vy * s0) * r1, p0z = z1 + (uz * c0 + vz * s0) * r1;
            float p1x = x1 + (ux * c1 + vx * s1) * r1, p1y = y1 + (uy * c1 + vy * s1) * r1, p1z = z1 + (uz * c1 + vz * s1) * r1;
            float q0x = x2 + (ux * c0 + vx * s0) * r2, q0y = y2 + (uy * c0 + vy * s0) * r2, q0z = z2 + (uz * c0 + vz * s0) * r2;
            float q1x = x2 + (ux * c1 + vx * s1) * r2, q1y = y2 + (uy * c1 + vy * s1) * r2, q1z = z2 + (uz * c1 + vz * s1) * r2;
            face(p0x, p0y, p0z, p1x, p1y, p1z, q1x, q1y, q1z, ox, oy, oz, col);
            face(p0x, p0y, p0z, q1x, q1y, q1z, q0x, q0y, q0z, ox, oy, oz, col);
            face(x2, y2, z2, q0x, q0y, q0z, q1x, q1y, q1z, x1, y1, z1, col);
        }
    }

    private void ring(float[] s, int j, float yo, float[] o) {
        float yc = s[1] + yo, w = s[2], t = s[3], bt = s[4];
        switch (j) {
            case 0:  o[0] = 0f;           o[1] = yc + t;          break;
            case 1:  o[0] = w * 0.85f;    o[1] = yc + t * 0.30f;  break;
            case 2:  o[0] = w * 0.80f;    o[1] = yc - bt * 0.55f; break;
            case 3:  o[0] = 0f;           o[1] = yc - bt;         break;
            case 4:  o[0] = -w * 0.80f;   o[1] = yc - bt * 0.55f; break;
            default: o[0] = -w * 0.85f;   o[1] = yc + t * 0.30f;  break;
        }
        o[2] = s[0];
    }

    private void loft(float[][] s, float yo, float[] cT, float[] cS, float[] cB) {
        float[] a = new float[3], b = new float[3], c = new float[3], d = new float[3];
        for (int k = 0; k < s.length - 1; k++) {
            float oy = (s[k][1] + s[k + 1][1]) * 0.5f + yo, oz = (s[k][0] + s[k + 1][0]) * 0.5f;
            for (int j = 0; j < 6; j++) {
                int j2 = (j + 1) % 6;
                ring(s[k], j, yo, a); ring(s[k], j2, yo, b);
                ring(s[k + 1], j2, yo, c); ring(s[k + 1], j, yo, d);
                float[] col = (j == 0 || j == 5) ? cT : ((j == 2 || j == 3) ? cB : cS);
                face(a[0], a[1], a[2], b[0], b[1], b[2], c[0], c[1], c[2], 0f, oy, oz, col);
                face(a[0], a[1], a[2], c[0], c[1], c[2], d[0], d[1], d[2], 0f, oy, oz, col);
            }
        }
        int n = s.length;
        float[][] ends = {s[0], s[n - 1]};
        float[][] nexts = {s[1], s[n - 2]};
        for (int e = 0; e < 2; e++) {
            float cy = ends[e][1] + yo, cz = ends[e][0];
            for (int j = 0; j < 6; j++) {
                ring(ends[e], j, yo, a); ring(ends[e], (j + 1) % 6, yo, b);
                face(0f, cy, cz, a[0], a[1], a[2], b[0], b[1], b[2], 0f, nexts[e][1] + yo, nexts[e][0], cS);
            }
        }
    }

    
    private static final float[][] BODY = {
        {-0.17f, 0.058f, 0.020f, 0.020f, 0.020f},
        {-0.10f, 0.064f, 0.090f, 0.062f, 0.042f},
        { 0.00f, 0.062f, 0.118f, 0.072f, 0.046f},
        { 0.08f, 0.064f, 0.100f, 0.066f, 0.042f},
        { 0.15f, 0.062f, 0.030f, 0.030f, 0.030f}
    };
    
    private static final float[][] BODY_FLIP = {
        {-0.17f, 0.050f, 0.020f, 0.020f, 0.020f},
        {-0.10f, 0.050f, 0.090f, 0.042f, 0.050f},
        { 0.00f, 0.050f, 0.118f, 0.046f, 0.050f},
        { 0.08f, 0.050f, 0.100f, 0.042f, 0.050f},
        { 0.15f, 0.050f, 0.030f, 0.030f, 0.030f}
    };

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    
    
    
    public void build(List<Frogs.Frog> list, float px, float py, float pz) {
        float tm = (System.currentTimeMillis() % 1000000L) / 1000f;
        for (Frogs.Frog f : list) {
            float rx = World.wrapD(f.x - px);
            float ry = f.y - py;
            float rz = World.wrapD(f.z - pz);
            if (rx * rx + rz * rz > Frogs.DRAW_DIST2) continue;
            if (!com.lexus.umbratum.models.MeshBuf.sphereVisible(rx, ry, rz, 1.5f)) continue;   // fuera del frustum
            if (f.dead) drawDead(rx, ry, rz, f.yaw);
            else        drawFrog(rx, ry, rz, f.yaw, f.fase, f.state, f.jumpT, f.eatT, tm);
        }
    }

    private void drawFrog(float x, float y, float z, float yaw, float fase, int state, float jumpT, float eatT, float tm) {
        P.begin(x, y, z, yaw, 1f);
        boolean jumping = state == Frogs.STATE_JUMP;
        boolean walking = state == Frogs.STATE_WALK;
        float j = jumping ? 1f : 0f;
        float dip = eatT > 0f ? -0.02f : 0f;
        float ph0 = x * 5f + z * 3f;

        
        loft(BODY, 0f, GREEN, GREEN, BELLY);

        
        gem(0f, 0.068f + dip, 0.125f, 0.088f, 0.050f, 0.088f, GREEN);
        prism(-0.060f, 0.052f + dip, 0.190f, 0.060f, 0.052f + dip, 0.190f, 0.006f, 0.006f, 3, GREEN_DK);

        
        for (int sd = -1; sd <= 1; sd += 2) {
            gem(sd * 0.052f, 0.108f + dip, 0.105f, 0.032f, 0.030f, 0.032f, GREEN);
            P.glow = true;
            gem(sd * 0.056f, 0.116f + dip, 0.122f, 0.022f, 0.022f, 0.016f, EYE_W);
            P.glow = false;
            gem(sd * 0.057f, 0.116f + dip, 0.136f, 0.015f, 0.006f, 0.006f, PUPIL);
        }

        
        float sac = 1f + 0.35f * (float) Math.sin(tm * 3.2f + ph0) + (eatT > 0f ? 0.3f : 0f);
        P.glow = true;
        gem(0f, 0.042f + dip, 0.170f, 0.030f * sac, 0.024f * sac, 0.030f * sac, SAC);
        P.glow = false;

        
        float[][] sp = {{0f, -0.08f}, {-0.05f, -0.03f}, {0.05f, -0.03f}, {0f, 0.02f}, {-0.04f, 0.06f}, {0.04f, 0.06f}};
        P.glow = true;
        for (int i = 0; i < sp.length; i++) {
            float u = sp[i][0], zz = sp[i][1];
            float yy = 0.062f + 0.072f * (1f - 0.55f * (u / 0.118f) * (u / 0.118f)) - 0.004f;
            gem(u, yy, zz, 0.011f, 0.007f, 0.011f, SPOT);
        }
        P.glow = false;

        
        if (eatT > 0f) {
            float len = 0.16f * Math.abs((float) Math.sin(eatT * 5f));
            if (len > 0.01f) {
                prism(0f, 0.052f + dip, 0.19f, 0f, 0.056f + dip, 0.19f + len, 0.012f, 0.008f, 3, TONGUE);
                gem(0f, 0.056f + dip, 0.19f + len, 0.016f, 0.016f, 0.016f, TONGUE);
            }
        }

        
        float open = jumping ? 1f : 0.15f;
        for (int sd = -1; sd <= 1; sd += 2) {
            float b1x = sd * 0.098f, b1y = 0.072f, b1z = 0.06f;
            float b2x = sd * 0.098f, b2y = 0.060f, b2z = -0.08f;
            float t1x = sd * (0.115f + 0.20f * open), t1y = 0.068f + 0.02f * open, t1z = 0.07f + 0.06f * open;
            float t2x = sd * (0.115f + 0.18f * open), t2y = 0.058f, t2z = -0.10f - 0.08f * open;
            fin(b1x, b1y, b1z, b2x, b2y, b2z, t1x, t1y, t1z, WEB);
            fin(b2x, b2y, b2z, t2x, t2y, t2z, t1x, t1y, t1z, WEB);
            prism(b1x, b1y, b1z, t1x, t1y, t1z, 0.006f, 0.004f, 3, WEB_EDGE);
            prism(b2x, b2y, b2z, t2x, t2y, t2z, 0.006f, 0.004f, 3, WEB_EDGE);
        }

        
        for (int sd = -1; sd <= 1; sd += 2) {
            float hx = sd * 0.085f, hy = 0.056f, hz = -0.07f;
            float kx = sd * lerp(0.135f, 0.100f, j), ky = lerp(0.090f, 0.080f, j), kz = lerp(0.015f, -0.150f, j);
            float ax = sd * lerp(0.115f, 0.070f, j), ay = lerp(0.024f, 0.070f - jumpT * 0.015f, j), az = lerp(-0.115f, -0.270f, j);
            prism(hx, hy, hz, kx, ky, kz, 0.046f, 0.030f, 3, GREEN);
            gem(kx, ky, kz, 0.030f, 0.030f, 0.030f, GREEN_DK);
            prism(kx, ky, kz, ax, ay, az, 0.030f, 0.020f, 3, GREEN_DK);
            
            float gy = Math.max(0.010f, ay - 0.012f);
            float[] tx = {ax - 0.032f, ax + 0.032f, ax};
            float[] tz = {az - 0.085f, az - 0.085f, az - 0.105f};
            for (int i = 0; i < 3; i++) {
                float tyy = jumping ? ay : gy;
                prism(ax, ay, az, tx[i], tyy, tz[i], 0.014f, 0.008f, 3, GREEN_DK);
                gem(tx[i], tyy, tz[i], 0.011f, 0.007f, 0.011f, BELLY);
            }
            fin(tx[0], jumping ? ay : gy, tz[0], tx[2], jumping ? ay : gy, tz[2], ax, ay, az, WEB);
            fin(tx[1], jumping ? ay : gy, tz[1], tx[2], jumping ? ay : gy, tz[2], ax, ay, az, WEB);
        }

        
        for (int sd = -1; sd <= 1; sd += 2) {
            float sx = sd * 0.068f, sy = 0.056f, sz = 0.072f;
            float hx = sd * 0.072f, hy = 0.012f, hz = 0.170f;
            if (walking) {
                float phase = fase + (sd > 0 ? 0f : 3.1416f);
                hz += (float) Math.sin(phase) * 0.035f;
                hy += Math.max(0f, (float) Math.cos(phase)) * 0.015f;
            } else if (jumping) {
                hz += 0.045f;
                hy = 0.040f;
            }
            float ex = sd * 0.088f, ey = 0.040f, ez = (sz + hz) * 0.5f;
            prism(sx, sy, sz, ex, ey, ez, 0.026f, 0.018f, 3, GREEN);
            prism(ex, ey, ez, hx, hy, hz, 0.018f, 0.014f, 3, GREEN_DK);
            
            for (int i = -1; i <= 1; i++) {
                float tx = hx + i * 0.016f, tz = hz + 0.035f - 0.008f * Math.abs(i);
                prism(hx, hy, hz, tx, Math.max(0.006f, hy - 0.004f), tz, 0.009f, 0.005f, 3, GREEN_DK);
                P.glow = true;
                gem(tx, Math.max(0.006f, hy - 0.004f), tz, 0.007f, 0.005f, 0.007f, SPOT);
                P.glow = false;
            }
        }
    }

    
    private void drawDead(float x, float y, float z, float yaw) {
        P.begin(x, y, z, yaw, 1f);
        loft(BODY_FLIP, 0f, BELLY, DEAD_G, DEAD_G);

        
        gem(0.02f, 0.050f, 0.135f, 0.088f, 0.040f, 0.088f, DEAD_G);
        for (int sd = -1; sd <= 1; sd += 2) {
            gem(sd * 0.052f, 0.068f, 0.115f, 0.026f, 0.020f, 0.026f, DEAD_DK);
            prism(sd * 0.052f - 0.012f, 0.082f, 0.108f, sd * 0.052f + 0.012f, 0.082f, 0.128f, 0.004f, 0.004f, 3, PUPIL);
            prism(sd * 0.052f - 0.012f, 0.082f, 0.128f, sd * 0.052f + 0.012f, 0.082f, 0.108f, 0.004f, 0.004f, 3, PUPIL);
        }
        prism(0.02f, 0.044f, 0.19f, 0.07f, 0.012f, 0.24f, 0.011f, 0.007f, 3, TONGUE);

        
        for (int sd = -1; sd <= 1; sd += 2) {
            prism(sd * 0.085f, 0.060f, -0.07f, sd * 0.13f, 0.14f, -0.10f, 0.040f, 0.026f, 3, DEAD_G);
            prism(sd * 0.13f, 0.14f, -0.10f, sd * 0.10f, 0.19f, -0.17f, 0.026f, 0.016f, 3, DEAD_DK);
            fin(sd * 0.10f, 0.19f, -0.17f, sd * 0.07f, 0.19f, -0.24f, sd * 0.14f, 0.18f, -0.22f, DEAD_WEB);
            prism(sd * 0.068f, 0.060f, 0.072f, sd * 0.09f, 0.12f, 0.12f, 0.022f, 0.014f, 3, DEAD_G);
            fin(sd * 0.098f, 0.016f, 0.05f, sd * 0.098f, 0.016f, -0.08f, sd * 0.24f, 0.014f, -0.02f, DEAD_WEB);
        }
    }
}
