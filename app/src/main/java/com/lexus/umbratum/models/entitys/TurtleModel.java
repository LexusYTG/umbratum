package com.lexus.umbratum.models.entitys;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.models.Prims;
import com.lexus.umbratum.logica.mundo.World;

import com.lexus.umbratum.entitys.passive.Tortugas;
import java.util.List;


public final class TurtleModel {
    private final MeshBuf mb;
    private final Prims P;
    public TurtleModel(MeshBuf mb) { this.mb = mb; this.P = new Prims(mb); }

    
    static final float[] SHELL      = {0.26f, 0.30f, 0.19f};
    static final float[] SHELL_SIDE = {0.34f, 0.34f, 0.22f};
    static final float[] SHELL_EDGE = {0.52f, 0.46f, 0.29f};
    static final float[] PLASTRON   = {0.64f, 0.60f, 0.44f};
    static final float[] RIDGE      = {0.16f, 0.19f, 0.12f};
    static final float[] SEAM       = {0.30f, 0.95f, 0.78f};
    static final float[] SKIN       = {0.28f, 0.38f, 0.34f};
    static final float[] SKIN_DK    = {0.17f, 0.25f, 0.23f};
    static final float[] BEAK       = {0.30f, 0.26f, 0.18f};
    static final float[] CLAW       = {0.72f, 0.68f, 0.56f};
    static final float[] EYE        = {0.55f, 1.00f, 0.85f};
    static final float[] EYE_DK     = {0.03f, 0.07f, 0.06f};
    static final float[] FROND      = {0.18f, 0.50f, 0.22f};
    static final float[] FROND_LT   = {0.36f, 0.72f, 0.32f};
    static final float[] FROND_DEAD = {0.30f, 0.30f, 0.16f};

    
    private static final float[][] SECS = {
        {-0.50f, 0.16f, 0.030f, 0.030f, 0.030f},
        {-0.40f, 0.19f, 0.270f, 0.150f, 0.090f},
        {-0.14f, 0.20f, 0.410f, 0.220f, 0.100f},
        { 0.14f, 0.20f, 0.410f, 0.220f, 0.100f},
        { 0.38f, 0.19f, 0.300f, 0.160f, 0.090f},
        { 0.52f, 0.17f, 0.030f, 0.030f, 0.030f}
    };
    
    private static final float[][] SECS_FLIP = flip(SECS, 0.22f);

    private static float[][] flip(float[][] s, float yc) {
        float[][] o = new float[s.length][5];
        for (int i = 0; i < s.length; i++) {
            o[i][0] = s[i][0]; o[i][1] = yc; o[i][2] = s[i][2];
            o[i][3] = s[i][4] * 0.8f; o[i][4] = s[i][3];
        }
        return o;
    }

    
    
    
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

    
    private float domeY(float u, float z) {
        for (int k = 0; k < SECS.length - 1; k++) {
            if (z <= SECS[k + 1][0]) {
                float t = (z - SECS[k][0]) / (SECS[k + 1][0] - SECS[k][0]);
                float yc = SECS[k][1] + (SECS[k + 1][1] - SECS[k][1]) * t;
                float top = SECS[k][3] + (SECS[k + 1][3] - SECS[k][3]) * t;
                float w = SECS[k][2] + (SECS[k + 1][2] - SECS[k][2]) * t;
                float q = Math.min(1f, Math.abs(u) / Math.max(0.05f, w));
                return yc + top * (1f - 0.65f * q * q);
            }
        }
        return 0.30f;
    }

    
    
    
    public void build(List<Tortugas.T> list, float px, float py, float pz) {
        float tm = (System.currentTimeMillis() % 1000000L) / 1000f;
        for (Tortugas.T t : list) {
            float rx = World.wrapD(t.x - px);
            float ry = t.y - py;
            float rz = World.wrapD(t.z - pz);
            if (rx * rx + rz * rz > Tortugas.DRAW_DIST2) continue;
            if (!com.lexus.umbratum.models.MeshBuf.sphereVisible(rx, ry + 0.5f, rz, 2.5f)) continue;   // fuera del frustum
            if (t.dead) drawDead(rx, ry, rz, t.yaw);
            else        drawTurtle(rx, ry, rz, t.yaw, t.fase, t.moveAmt, t.hitFlash, tm);
        }
    }

    private void drawTurtle(float x, float y, float z, float yaw, float fase, float moveAmt, float flash, float tm) {
        P.begin(x, y, z, yaw, 1f);
        float red = flash * 0.6f;
        float[] shell = {SHELL[0] + red, SHELL[1], SHELL[2]};
        float ph0 = x * 7f + z * 3f;

        
        loft(SECS, 0f, shell, SHELL_SIDE, PLASTRON);

        
        float[] a = new float[3], b = new float[3];
        for (int sd = -1; sd <= 1; sd += 2) {
            for (int k = 1; k < SECS.length - 2; k++) {
                ring(SECS[k], 2, 0f, a); ring(SECS[k + 1], 2, 0f, b);
                float ax = sd * a[0], bx = sd * b[0];
                fin(ax, a[1], a[2], bx, b[1], b[2], bx * 1.14f, b[1] - 0.035f, b[2], SHELL_EDGE);
                fin(ax, a[1], a[2], bx * 1.14f, b[1] - 0.035f, b[2], ax * 1.14f, a[1] - 0.035f, a[2], SHELL_EDGE);
            }
        }

        
        for (int k = 1; k < SECS.length - 2; k++) {
            ring(SECS[k], 0, 0f, a); ring(SECS[k + 1], 0, 0f, b);
            prism(0f, a[1] + 0.006f, a[2], 0f, b[1] + 0.006f, b[2], 0.020f, 0.020f, 3, RIDGE);
        }
        P.glow = true;
        for (int sd = -1; sd <= 1; sd += 2) {
            for (int k = 1; k < SECS.length - 2; k++) {
                ring(SECS[k], 1, 0f, a); ring(SECS[k + 1], 1, 0f, b);
                prism(sd * a[0], a[1] + 0.006f, a[2], sd * b[0], b[1] + 0.006f, b[2], 0.009f, 0.009f, 3, SEAM);
            }
        }
        P.glow = false;
        
        for (int k = 2; k < SECS.length - 2; k++) {
            float zz = (SECS[k][0] + SECS[k - 1][0]) * 0.5f;
            float yy = domeY(0f, zz);
            prism(-0.17f, domeY(0.17f, zz) + 0.004f, zz, 0f, yy + 0.006f, zz, 0.008f, 0.008f, 3, RIDGE);
            prism(0.17f, domeY(0.17f, zz) + 0.004f, zz, 0f, yy + 0.006f, zz, 0.008f, 0.008f, 3, RIDGE);
        }

        
        float[][] fp = {{-0.12f, -0.26f}, {0.14f, -0.10f}, {-0.10f, 0.08f}, {0.08f, 0.24f}, {0.00f, -0.04f}, {-0.16f, 0.30f}};
        for (int i = 0; i < fp.length; i++) {
            float bx = fp[i][0], bz = fp[i][1], by = domeY(bx, bz) - 0.01f;
            float sw = (float) Math.sin(tm * 1.8f + i * 1.3f + ph0) * 0.04f;
            for (int kk = 0; kk < 3; kk++) {
                float ang = (kk - 1) * 0.65f + i * 0.9f;
                float tx = bx + (float) Math.sin(ang) * 0.10f + sw;
                float tz = bz + (float) Math.cos(ang) * 0.08f;
                float ty = by + 0.11f + 0.04f * (kk == 1 ? 1f : 0f);
                fin(bx - 0.025f, by, bz, bx + 0.025f, by, bz, tx, ty, tz, ((i + kk) % 2 == 0) ? FROND : FROND_LT);
            }
        }

        
        float ext = 0.04f * moveAmt * (float) Math.sin(fase * 2f);
        float hz = 0.56f + ext;
        float hy = 0.14f;
        prism(0f, 0.11f, 0.34f, 0f, hy, hz - 0.06f, 0.065f, 0.045f, 4, SKIN);
        
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                for (int sz = -1; sz <= 1; sz += 2) {
                    face(0f, hy, hz + 0.10f * sz * 0.0f + (sz > 0 ? 0.10f : -0.07f), 0f, hy + 0.07f * sy, hz, 0.07f * sx, hy, hz, 0f, hy, hz, SKIN);
                }
            }
        }
        prism(0f, hy - 0.01f, hz + 0.05f, 0f, hy - 0.03f, hz + 0.17f, 0.050f, 0.010f, 4, BEAK);
        
        for (int k = 0; k < 3; k++) {
            float cz = hz - 0.01f - k * 0.045f;
            prism(0f, hy + 0.06f, cz, 0f, hy + 0.12f - 0.015f * k, cz - 0.04f, 0.016f, 0.003f, 3, FROND_LT);
        }
        
        for (int sd = -1; sd <= 1; sd += 2) {
            gem(sd * 0.062f, hy + 0.035f, hz + 0.035f, 0.022f, 0.026f, 0.020f, EYE_DK);
            P.glow = true;
            gem(sd * 0.068f, hy + 0.035f, hz + 0.045f, 0.012f, 0.015f, 0.011f, EYE);
            P.glow = false;
        }

        
        float stride = 0.10f * moveAmt;
        for (int sd = -1; sd <= 1; sd += 2) {
            float ph = fase + (sd > 0 ? 0f : 3.1416f);
            leg(sd, 0.28f, (float) Math.sin(ph) * stride, Math.max(0f, (float) Math.cos(ph)) * 0.04f * moveAmt, 1f);
            leg(sd, -0.28f, (float) Math.sin(ph + 3.1416f) * stride, Math.max(0f, (float) Math.cos(ph + 3.1416f)) * 0.04f * moveAmt, 1.1f);
        }

        
        prism(0f, 0.13f, -0.46f, 0f, 0.09f, -0.62f, 0.040f, 0.008f, 3, SKIN_DK);
    }

    private void leg(float sd, float zr, float sw, float lift, float sz) {
        float rx = sd * 0.30f, ry = 0.12f;
        float fx = sd * 0.38f, fy = 0.03f + lift, fz = zr + sw;
        prism(rx, ry, zr, fx, fy, fz, 0.060f * sz, 0.040f * sz, 3, SKIN);
        gem(rx, ry, zr, 0.050f * sz, 0.050f * sz, 0.050f * sz, SKIN_DK);
        
        float gy = Math.max(0.012f, fy - 0.015f);
        fin(fx, fy, fz, fx + sd * 0.09f * sz, gy, fz + 0.03f, fx + sd * 0.03f, gy, fz + 0.11f * sz, SKIN_DK);
        fin(fx, fy, fz, fx - sd * 0.01f, gy, fz - 0.05f, fx + sd * 0.09f * sz, gy, fz + 0.03f, SKIN_DK);
        
        prism(fx + sd * 0.09f * sz, gy, fz + 0.03f, fx + sd * 0.11f * sz, gy, fz + 0.07f, 0.010f, 0.002f, 3, CLAW);
        prism(fx + sd * 0.06f * sz, gy, fz + 0.07f, fx + sd * 0.075f * sz, gy, fz + 0.12f, 0.010f, 0.002f, 3, CLAW);
        prism(fx + sd * 0.03f, gy, fz + 0.11f * sz, fx + sd * 0.03f, gy, fz + 0.16f * sz, 0.010f, 0.002f, 3, CLAW);
    }

    
    private void drawDead(float x, float y, float z, float yaw) {
        P.begin(x, y, z, yaw, 1f);

        
        loft(SECS_FLIP, 0f, PLASTRON, SHELL_EDGE, SHELL);
        float[] a = new float[3], b = new float[3];
        
        for (int k = 1; k < SECS_FLIP.length - 2; k++) {
            ring(SECS_FLIP[k], 0, 0f, a); ring(SECS_FLIP[k + 1], 0, 0f, b);
            prism(0f, a[1] + 0.005f, a[2], 0f, b[1] + 0.005f, b[2], 0.012f, 0.012f, 3, RIDGE);
        }

        
        float up = SECS_FLIP[2][1] + SECS_FLIP[2][3];
        for (int sd = -1; sd <= 1; sd += 2) {
            for (int fz = -1; fz <= 1; fz += 2) {
                float rz = fz * 0.27f;
                prism(sd * 0.26f, up - 0.01f, rz, sd * 0.36f, up + 0.15f, rz + fz * 0.05f, 0.055f, 0.034f, 3, SKIN);
                fin(sd * 0.36f, up + 0.15f, rz + fz * 0.05f, sd * 0.46f, up + 0.13f, rz + fz * 0.10f, sd * 0.40f, up + 0.12f, rz + fz * 0.16f, SKIN_DK);
            }
        }

        
        float hy = up + 0.01f;
        prism(0f, up, 0.40f, 0.10f, hy + 0.02f, 0.60f, 0.06f, 0.045f, 4, SKIN);
        gem(0.12f, hy + 0.02f, 0.66f, 0.06f, 0.05f, 0.07f, SKIN);
        prism(0.12f, hy + 0.01f, 0.70f, 0.12f, hy - 0.01f, 0.82f, 0.045f, 0.010f, 4, BEAK);
        gem(0.07f, hy + 0.04f, 0.68f, 0.020f, 0.022f, 0.018f, EYE_DK);
        gem(0.17f, hy + 0.04f, 0.68f, 0.020f, 0.022f, 0.018f, EYE_DK);

        
        prism(0f, up - 0.02f, -0.46f, 0.04f, up, -0.64f, 0.040f, 0.008f, 3, SKIN_DK);

        
        float[][] dp = {{-0.55f, -0.20f}, {0.52f, 0.12f}, {-0.50f, 0.30f}};
        for (int i = 0; i < dp.length; i++) {
            float bx = dp[i][0], bz = dp[i][1];
            fin(bx - 0.05f, 0.012f, bz, bx + 0.05f, 0.012f, bz, bx + 0.02f, 0.012f, bz + 0.14f, FROND_DEAD);
            fin(bx - 0.05f, 0.012f, bz, bx + 0.05f, 0.012f, bz, bx - 0.10f, 0.012f, bz - 0.09f, FROND_DEAD);
        }
    }
}
