package com.lexus.umbratum.models.entitys;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.models.Prims;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.mundo.Ground;
import java.util.ArrayList;
import java.util.Random;
import com.lexus.umbratum.entitys.passive.Critters;
import com.lexus.umbratum.entitys.passive.Critters.Bug;
import static com.lexus.umbratum.entitys.passive.Critters.*;


public final class CrittersModel {
    public final MeshBuf mb;
    private final Prims P;
    public CrittersModel(MeshBuf mb) { this.mb = mb; this.P = new Prims(mb); }

    
    public void build(java.util.List<Critters.Bug> list, float px, float py, float pz) {
        mb.clear();
        for (Bug b : list) {
            float rx = World.wrapD(b.x - px);
            float ry = b.y - py;
            float rz = World.wrapD(b.z - pz);
            if (rx*rx + rz*rz > DRAW_DIST2) continue;
            if (!com.lexus.umbratum.models.MeshBuf.sphereVisible(rx, ry, rz, 2f)) continue;   // fuera del frustum
            switch (b.type) {
                case ROACH:     drawRoach(rx, ry, rz, b.yaw, b.fase); break;
                case LADYBUG:   drawLadybug(rx, ry, rz, b.yaw, b.seed, b.fase); break;
                case CENTIPEDE: drawCentipede(rx, ry, rz, b.yaw, b.fase); break;
                case FIREFLY:   drawFirefly(rx, ry, rz, b.yaw, b.fase); break;
                case BUTTERFLY: drawButterfly(rx, ry, rz, b.yaw, b.fase, b.seed); break;
                case LIZARD:    drawLizard(rx, ry, rz, b.yaw, b.fase, b.timer > 0f); break;
            }
        }
    }

    
    static final float[] R_SHELL = {0.22f, 0.14f, 0.12f};
    static final float[] R_BACK  = {0.34f, 0.20f, 0.12f};
    static final float[] R_LEG   = {0.10f, 0.07f, 0.05f};
    static final float[] BLACK   = {0.04f, 0.04f, 0.05f};
    static final float[] WHITE   = {0.90f, 0.92f, 0.86f};
    static final float[] L_RED   = {0.42f, 0.10f, 0.30f};   
    static final float[] L_DK    = {0.26f, 0.06f, 0.18f};
    static final float[] C_A     = {0.40f, 0.20f, 0.10f};
    static final float[] C_B     = {0.28f, 0.12f, 0.08f};
    static final float[] C_LEG   = {0.58f, 0.46f, 0.26f};
    static final float[] LZ_BODY = {0.24f, 0.46f, 0.30f};
    static final float[] LZ_DARK = {0.12f, 0.26f, 0.20f};
    static final float[] LZ_BELL = {0.62f, 0.72f, 0.52f};
    static final float[] FF_DARK = {0.10f, 0.09f, 0.08f};
    static final float[] FF_WING = {0.62f, 0.66f, 0.56f};
    static final float[] GLOW_T  = {0.35f, 1.00f, 0.78f};   
    static final float[] GLOW_A  = {1.00f, 0.62f, 0.15f};   
    static final float[] GOLD    = {1.00f, 0.82f, 0.28f};
    static final float[] PAD     = {0.80f, 0.86f, 0.66f};

    
    
    
    private void face(float ax, float ay, float az, float bx, float by, float bz,
                      float cx, float cy, float cz, float ox, float oy, float oz, float[] col) {
        float ux = bx - ax, uy = by - ay, uz = bz - az;
        float vx = cx - ax, vy = cy - ay, vz = cz - az;
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-12f) return;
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
        if (l < 1e-12f) return;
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
        if (len < 1e-7f) return;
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

    
    
    
    
    private static final float[][] ROACH_SECS = {
        {-0.095f, 0.026f, 0.010f, 0.010f, 0.010f},
        {-0.070f, 0.030f, 0.040f, 0.020f, 0.012f},
        { 0.000f, 0.032f, 0.050f, 0.024f, 0.012f},
        { 0.050f, 0.030f, 0.040f, 0.020f, 0.011f},
        { 0.075f, 0.028f, 0.012f, 0.012f, 0.010f}
    };

    private void drawRoach(float x, float y, float z, float yaw, float fase) {
        P.begin(x, y, z, yaw, 1f);
        loft(ROACH_SECS, 0f, R_SHELL, R_BACK, R_LEG);
        
        gem(0f, 0.036f, 0.062f, 0.034f, 0.014f, 0.026f, R_BACK);
        prism(0f, 0.0505f, -0.070f, 0f, 0.0565f, 0.000f, 0.0030f, 0.0030f, 3, BLACK);
        prism(0f, 0.0565f, 0.000f, 0f, 0.0505f, 0.050f, 0.0030f, 0.0030f, 3, BLACK);
        
        for (int sd = -1; sd <= 1; sd += 2) {
            for (int k = 0; k < 3; k++) {
                float z0 = -0.065f + k * 0.045f, z1 = z0 + 0.045f;
                fin(sd * 0.040f, 0.022f, z0, sd * 0.040f, 0.022f, z1, sd * 0.058f, 0.014f, z1 - 0.004f, R_BACK);
                fin(sd * 0.040f, 0.022f, z0, sd * 0.058f, 0.014f, z1 - 0.004f, sd * 0.058f, 0.014f, z0 - 0.004f, R_BACK);
            }
        }
        
        P.glow = true;
        for (int sd = -1; sd <= 1; sd += 2) {
            gem(sd * 0.018f, 0.050f, -0.040f, 0.005f, 0.003f, 0.007f, GLOW_T);
            gem(sd * 0.020f, 0.048f, 0.010f, 0.005f, 0.003f, 0.007f, GLOW_T);
        }
        P.glow = false;
        
        gem(0f, 0.022f, 0.097f, 0.017f, 0.011f, 0.019f, BLACK);
        for (int sd = -1; sd <= 1; sd += 2) {
            float w = (float) Math.sin(fase * 0.9f + sd) * 0.02f;
            prism(sd * 0.010f, 0.028f, 0.108f, sd * 0.030f + w, 0.050f, 0.150f, 0.0035f, 0.0028f, 3, R_LEG);
            prism(sd * 0.030f + w, 0.050f, 0.150f, sd * 0.055f + w * 2f, 0.040f, 0.205f, 0.0028f, 0.0015f, 3, R_LEG);
            P.glow = true;
            gem(sd * 0.055f + w * 2f, 0.040f, 0.205f, 0.004f, 0.004f, 0.004f, GLOW_T);
            P.glow = false;
        }
        
        for (int i = 0; i < 3; i++) {
            float zo = 0.040f - i * 0.045f;
            for (int sd = -1; sd <= 1; sd += 2) {
                float ph = fase + i * 2.1f + (sd > 0 ? 3.14f : 0f);
                float sw = (float) Math.sin(ph) * 0.022f;
                float lift = Math.max(0f, (float) Math.cos(ph)) * 0.012f;
                float kx = sd * 0.085f, ky = 0.050f, kz = zo + (i - 1) * -0.020f;
                float fx = sd * 0.105f, fz = zo + (i - 1) * -0.030f + sw;
                prism(sd * 0.035f, 0.024f, zo, kx, ky, kz, 0.005f, 0.0035f, 3, R_LEG);
                prism(kx, ky, kz, fx, lift, fz, 0.0035f, 0.0025f, 3, R_LEG);
            }
        }
    }

    
    
    
    private static final float[][] LADY_SECS = {
        {-0.070f, 0.030f, 0.010f, 0.010f, 0.010f},
        {-0.050f, 0.036f, 0.050f, 0.040f, 0.012f},
        { 0.000f, 0.036f, 0.062f, 0.048f, 0.012f},
        { 0.050f, 0.034f, 0.048f, 0.040f, 0.012f},
        { 0.072f, 0.030f, 0.010f, 0.010f, 0.010f}
    };

    private void drawLadybug(float x, float y, float z, float yaw, int seed, float fase) {
        P.begin(x, y, z, yaw, 1f);
        loft(LADY_SECS, 0f, L_RED, L_DK, BLACK);
        
        prism(0f, 0.0775f, -0.060f, 0f, 0.0830f, 0.000f, 0.0025f, 0.0025f, 3, BLACK);
        prism(0f, 0.0830f, 0.000f, 0f, 0.0750f, 0.060f, 0.0025f, 0.0025f, 3, BLACK);
        
        float[] sxs = {0.026f, 0.028f, 0.014f};
        float[] szs = {-0.025f, 0.016f, -0.050f};
        P.glow = true;
        for (int i = 0; i < 3; i++) {
            for (int sd = -1; sd <= 1; sd += 2) {
                float sxp = sd * sxs[i], szp = szs[i];
                float arg = 1f - (szp / 0.072f) * (szp / 0.072f);
                if (arg <= 0.05f) continue;
                float topc = 0.036f + 0.048f * (float) Math.sqrt(arg);
                float sy = topc - 0.034f * (sxs[i] / 0.062f) + 0.002f;
                gem(sxp, sy, szp, 0.008f, 0.005f, 0.008f, GLOW_A);
            }
        }
        P.glow = false;
        
        gem(0f, 0.030f, 0.066f, 0.030f, 0.020f, 0.020f, BLACK);
        for (int sd = -1; sd <= 1; sd += 2) gem(sd * 0.016f, 0.040f, 0.076f, 0.007f, 0.004f, 0.006f, WHITE);
        
        for (int i = 0; i < 3; i++) {
            for (int sd = -1; sd <= 1; sd += 2) {
                float zo = 0.030f - i * 0.030f;
                prism(sd * 0.040f, 0.012f, zo, sd * 0.075f, 0.0f, zo + (i - 1) * -0.012f, 0.004f, 0.0025f, 3, BLACK);
            }
        }
        
        float fl = (float) Math.sin(fase * 3f) * 0.025f;
        for (int sd = -1; sd <= 1; sd += 2) {
            fin(sd * 0.030f, 0.078f, 0.000f, sd * 0.115f, 0.085f + fl, 0.000f, sd * 0.085f, 0.082f + fl, -0.070f, FF_WING);
        }
    }

    
    
    
    private void drawCentipede(float x, float y, float z, float yaw, float fase) {
        P.begin(x, y, z, yaw, 1f);
        for (int i = 0; i < 7; i++) {
            float t = i - 3f;
            float zi = t * 0.052f;
            float xi = (float) Math.sin(fase * 0.8f + i * 0.9f) * 0.012f;
            float[] col = (i % 2 == 0) ? C_A : C_B;
            gem(xi, 0.022f, zi, 0.026f, 0.015f, 0.030f, col);
            
            fin(xi - 0.020f, 0.033f, zi - 0.024f, xi + 0.020f, 0.033f, zi - 0.024f, xi, 0.040f, zi + 0.012f, col);
            for (int sd = -1; sd <= 1; sd += 2) {
                fin(xi + sd * 0.022f, 0.026f, zi - 0.020f, xi + sd * 0.022f, 0.026f, zi + 0.020f, xi + sd * 0.045f, 0.018f, zi, C_LEG);
                float step = (float) Math.sin(fase * 1.6f + i * 0.9f + (sd > 0 ? 3.14f : 0f)) * 0.014f;
                float reach = (i == 0 || i == 6) ? 0.085f : 0.060f;
                float kx = xi + sd * (0.020f + reach) * 0.55f, ky = 0.030f;
                prism(xi + sd * 0.020f, 0.014f, zi, kx, ky, zi + step * 0.5f, 0.0035f, 0.0025f, 3, C_LEG);
                prism(kx, ky, zi + step * 0.5f, xi + sd * reach, 0.0f, zi + step, 0.0025f, 0.0015f, 3, C_LEG);
            }
            if (i % 2 == 0) {
                P.glow = true;
                gem(xi, 0.039f, zi, 0.006f, 0.004f, 0.006f, GLOW_T);
                P.glow = false;
            }
        }
        
        float hx = (float) Math.sin(fase * 0.8f + 7 * 0.9f) * 0.012f;
        gem(hx, 0.022f, 0.205f, 0.023f, 0.015f, 0.022f, C_B);
        for (int sd = -1; sd <= 1; sd += 2) {
            prism(hx + sd * 0.010f, 0.024f, 0.222f, hx + sd * 0.016f, 0.026f, 0.245f, 0.0030f, 0.0020f, 3, C_LEG);
            prism(hx + sd * 0.016f, 0.026f, 0.245f, hx + sd * 0.006f, 0.028f, 0.262f, 0.0020f, 0.0008f, 3, C_LEG);
            prism(hx + sd * 0.012f, 0.032f, 0.210f, hx + sd * 0.036f, 0.044f, 0.250f, 0.0022f, 0.0012f, 3, C_LEG);
            P.glow = true;
            gem(hx + sd * 0.036f, 0.044f, 0.250f, 0.004f, 0.004f, 0.004f, GLOW_T);
            P.glow = false;
        }
    }

    
    
    
    private void drawFirefly(float x, float y, float z, float yaw, float fase) {
        float pulse = 0.6f + 0.4f * (float) Math.sin(fase * 0.7f);
        P.begin(x, y, z, yaw, 1f);
        
        gem(0f, 0.040f, 0.008f, 0.016f, 0.014f, 0.030f, FF_DARK);
        gem(0f, 0.040f, 0.044f, 0.012f, 0.010f, 0.012f, BLACK);
        
        for (int sd = -1; sd <= 1; sd += 2) {
            gem(sd * 0.008f, 0.043f, 0.050f, 0.005f, 0.005f, 0.005f, GOLD);
            prism(sd * 0.005f, 0.044f, 0.052f, sd * 0.020f, 0.058f, 0.082f, 0.0018f, 0.0008f, 3, FF_DARK);
        }
        
        float[] glowCol = {0.65f * pulse, 0.95f * pulse, 0.20f * pulse};
        P.glow = true;
        gem(0f, 0.037f, -0.040f, 0.022f, 0.020f, 0.032f, glowCol);
        gem(0f, 0.037f, -0.062f, 0.014f, 0.013f, 0.014f, glowCol);
        P.glow = false;
        prism(0f, 0.037f, -0.014f, 0f, 0.037f, -0.022f, 0.016f, 0.017f, 4, FF_DARK);
        
        for (int sd = -1; sd <= 1; sd += 2) {
            fin(sd * 0.010f, 0.052f, 0.014f, sd * 0.024f, 0.046f, -0.012f, sd * 0.010f, 0.052f, -0.034f, FF_DARK);
        }
        
        float fl = (float) Math.sin(fase * 6f) * 0.020f;
        for (int sd = -1; sd <= 1; sd += 2) {
            fin(sd * 0.010f, 0.054f, 0.012f, sd * 0.085f, 0.068f + fl, -0.008f, sd * 0.052f, 0.062f + fl, -0.060f, FF_WING);
            fin(sd * 0.010f, 0.054f, 0.012f, sd * 0.060f, 0.064f + fl, 0.030f, sd * 0.085f, 0.068f + fl, -0.008f, FF_WING);
            prism(sd * 0.010f, 0.054f, 0.012f, sd * 0.085f, 0.068f + fl, -0.008f, 0.0020f, 0.0012f, 3, FF_DARK);
        }
    }

    
    
    
    private void drawButterfly(float x, float y, float z, float yaw, float fase, int seed) {
        float r, g, b;
        int c = seed % 3;
        if (c == 0) { r = 0.55f; g = 0.90f; b = 0.92f; }       
        else if (c == 1) { r = 0.90f; g = 0.74f; b = 0.20f; }  
        else { r = 0.90f; g = 0.42f; b = 0.55f; }              
        float[] wing = {r, g, b};
        float[] edge = {r * 0.30f, g * 0.30f, b * 0.30f};
        float flap = (float) Math.sin(fase * 1.5f);
        float phi = 0.15f + flap * 0.85f;
        float cph = (float) Math.cos(phi), sph = (float) Math.sin(phi);
        P.begin(x, y + 0.075f, z, yaw, 1f);

        
        gem(0f, 0f, 0f, 0.008f, 0.008f, 0.040f, FF_DARK);
        gem(0f, 0.002f, 0.046f, 0.010f, 0.010f, 0.010f, BLACK);
        for (int sd = -1; sd <= 1; sd += 2) {
            prism(sd * 0.004f, 0.006f, 0.052f, sd * 0.030f, 0.030f, 0.085f, 0.0020f, 0.0012f, 3, FF_DARK);
            P.glow = true;
            gem(sd * 0.030f, 0.030f, 0.085f, 0.005f, 0.005f, 0.005f, GLOW_T);
            P.glow = false;
        }

        float[][] fw = {{0.012f, 0.012f}, {0.125f, 0.070f}, {0.135f, -0.010f}, {0.085f, -0.060f}, {0.012f, -0.030f}};
        float[][] hw = {{0.012f, -0.020f}, {0.095f, -0.040f}, {0.090f, -0.105f}, {0.030f, -0.115f}};
        for (int sd = -1; sd <= 1; sd += 2) {
            wing(sd, cph, sph, fw, wing, edge, 2);
            wing(sd, cph, sph, hw, wing, edge, -1);
            
            P.glow = true;
            gem(sd * fw[1][0] * 0.88f * cph, fw[1][0] * 0.88f * sph, fw[1][1] * 0.9f, 0.006f, 0.006f, 0.006f, GLOW_T);
            gem(sd * hw[2][0] * 0.88f * cph, hw[2][0] * 0.88f * sph, hw[2][1] * 0.92f, 0.005f, 0.005f, 0.005f, GLOW_T);
            P.glow = false;
        }
    }

    
    private void wing(int sd, float cph, float sph, float[][] poly, float[] col, float[] edge, int edgeIdx) {
        float ax = sd * poly[0][0] * cph, ay = poly[0][0] * sph, az = poly[0][1];
        for (int k = 1; k < poly.length - 1; k++) {
            float bx = sd * poly[k][0] * cph, by = poly[k][0] * sph, bz = poly[k][1];
            float cx = sd * poly[k + 1][0] * cph, cy = poly[k + 1][0] * sph, cz = poly[k + 1][1];
            fin(ax, ay, az, bx, by, bz, cx, cy, cz, (k == edgeIdx) ? edge : col);
        }
        for (int k = 1; k < poly.length; k++) {
            float bx = sd * poly[k][0] * cph, by = poly[k][0] * sph, bz = poly[k][1];
            if (k == 1 || k == poly.length - 2 || k == poly.length / 2) {
                prism(ax, ay, az, bx, by, bz, 0.0022f, 0.0012f, 3, edge);
            }
        }
    }

    
    
    
    private static final float[][] LZ_SECS = {
        {-0.085f, 0.028f, 0.018f, 0.014f, 0.014f},
        {-0.050f, 0.031f, 0.040f, 0.026f, 0.020f},
        { 0.000f, 0.032f, 0.046f, 0.028f, 0.020f},
        { 0.060f, 0.032f, 0.040f, 0.026f, 0.018f},
        { 0.105f, 0.030f, 0.022f, 0.018f, 0.014f}
    };

    private void drawLizard(float x, float y, float z, float yaw, float fase, boolean moving) {
        P.begin(x, y, z, yaw, 1f);
        float wag = moving ? (float) Math.sin(fase * 1.3f) : 0f;

        loft(LZ_SECS, 0f, LZ_BODY, LZ_DARK, LZ_BELL);
        
        gem(0f, 0.032f, 0.125f, 0.024f, 0.016f, 0.036f, LZ_BODY);
        prism(0f, 0.030f, 0.140f, 0f, 0.028f, 0.172f, 0.017f, 0.006f, 4, LZ_BODY);
        
        for (int sd = -1; sd <= 1; sd += 2) {
            gem(sd * 0.020f, 0.044f, 0.122f, 0.008f, 0.008f, 0.008f, BLACK);
            P.glow = true;
            gem(sd * 0.021f, 0.045f, 0.126f, 0.005f, 0.005f, 0.005f, GOLD);
            P.glow = false;
        }
        
        for (int k = 0; k < 5; k++) {
            float zk = -0.050f + k * 0.032f;
            float top = 0.030f + 0.028f - 0.002f;
            prism(0f, top, zk, 0f, top + 0.018f - 0.002f * k, zk - 0.010f, 0.007f, 0.0015f, 3, LZ_DARK);
            if (k % 2 == 0) {
                P.glow = true;
                gem(0f, top + 0.018f - 0.002f * k, zk - 0.010f, 0.004f, 0.004f, 0.004f, GLOW_T);
                P.glow = false;
            }
        }
        
        for (int sd = -1; sd <= 1; sd += 2) {
            float s1 = (float) Math.sin(fase * 1.3f + sd) * (moving ? 0.004f : 0.001f);
            fin(sd * 0.040f, 0.026f, -0.045f, sd * 0.040f, 0.024f, 0.040f, sd * 0.080f + s1, 0.016f, -0.005f, LZ_DARK);
            fin(sd * 0.040f, 0.026f, -0.045f, sd * 0.080f + s1, 0.016f, -0.005f, sd * 0.068f, 0.018f, -0.060f, LZ_BODY);
        }
        
        float px = 0f, pz = -0.080f, rad = 0.018f;
        for (int k = 0; k < 4; k++) {
            float nx = px + wag * 0.012f * (k + 1) * (k % 2 == 0 ? 1f : -1f);
            float nz = pz - 0.055f;
            float nr = rad * 0.62f;
            float y0 = 0.024f - k * 0.002f, y1 = 0.022f - (k + 1) * 0.002f;
            prism(px, y0, pz, nx, y1, nz, rad, nr, 4, LZ_BODY);
            fin(px, y0, pz, nx, y1, nz, (px + nx) * 0.5f, y0 + 0.012f, (pz + nz) * 0.5f, LZ_DARK);
            px = nx; pz = nz; rad = nr;
        }
        P.glow = true;
        gem(px, 0.016f, pz - 0.006f, 0.005f, 0.005f, 0.006f, GLOW_T);
        P.glow = false;
        
        for (int i = 0; i < 2; i++) {
            float zo = 0.048f - i * 0.090f;
            for (int sd = -1; sd <= 1; sd += 2) {
                float ph = fase * 1.3f + i * 3.14f + (sd > 0 ? 3.14f : 0f);
                float sw = moving ? (float) Math.sin(ph) * 0.020f : 0f;
                float kx = sd * 0.070f, ky = 0.026f;
                float fx = sd * 0.085f, fz = zo + sw;
                prism(sd * 0.032f, 0.020f, zo, kx, ky, zo + sw * 0.5f, 0.007f, 0.005f, 3, LZ_BODY);
                prism(kx, ky, zo + sw * 0.5f, fx, 0.004f, fz, 0.005f, 0.004f, 3, LZ_DARK);
                for (int d = -1; d <= 1; d++) {
                    float tx = fx + sd * 0.012f, tz = fz + d * 0.012f;
                    prism(fx, 0.004f, fz, tx, 0.002f, tz, 0.0025f, 0.0015f, 3, LZ_DARK);
                    gem(tx, 0.002f, tz, 0.003f, 0.002f, 0.003f, PAD);
                }
            }
        }
    }

}
