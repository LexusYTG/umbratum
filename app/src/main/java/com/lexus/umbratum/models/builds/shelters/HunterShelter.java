package com.lexus.umbratum.models.builds.shelters;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.builds.Shelters;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.GameLogics;

import static com.lexus.umbratum.logica.builds.Shelters.HALF_L;
import static com.lexus.umbratum.logica.builds.Shelters.HALF_W;
import static com.lexus.umbratum.logica.builds.Shelters.HEIGHT;
import static com.lexus.umbratum.logica.builds.Shelters.LEAVES;
import static com.lexus.umbratum.logica.builds.Shelters.STICKS;
import static com.lexus.umbratum.logica.builds.Shelters.STONES;

import com.lexus.umbratum.logica.mundo.Ground;
import com.lexus.umbratum.entitys.aggressive.Slimes;


public class HunterShelter {
    private final MeshBuf mb;
    public HunterShelter(MeshBuf mb) { this.mb = mb; }

    private static final float[] RAFTER_Z = {-1.05f, -0.35f, 0.35f, 1.05f};
    private static final float[] LEAF_Z = {-1.3f, -0.45f, 0.45f, 1.3f};
    private static final float STONE_X = HALF_W + 0.08f, STONE_Z = HALF_L - 0.10f;
    private static final float[] STONE_LX = {STONE_X, -STONE_X, STONE_X, -STONE_X};
    private static final float[] STONE_LZ = {STONE_Z, STONE_Z, -STONE_Z, -STONE_Z};
    private static final float SLOPE_LEN = (float) Math.sqrt(HEIGHT * HEIGHT + HALF_W * HALF_W);

    private float ox, oy, oz;                 
    private Ground g;
    private float wx0, wz0, cs, sn, cx, cy, cz;   

    
    public void view(float px, float py, float pz, Ground ground) { ox = px; oy = py; oz = pz; g = ground; }

    private void begin(float x, float y, float z, float rot, float jump) {
        wx0 = x; wz0 = z;
        cs = (float) Math.cos(rot); sn = (float) Math.sin(rot);
        cx = World.wrapD(x - ox); cz = World.wrapD(z - oz); cy = y - oy + jump;
    }
    private float PX(float lx, float lz) { return cx + lx * cs + lz * sn; }
    private float PZ(float lx, float lz) { return cz - lx * sn + lz * cs; }
    private float PY(float ly) { return cy + ly; }
    
    private float GY(float lx, float lz) {
        float wx = World.wrapP(wx0 + lx * cs + lz * sn), wz = World.wrapP(wz0 - lx * sn + lz * cs);
        return g.at(wx, wz) - oy;
    }

    
    private void log(float ax, float ay, float az, float bx, float by, float bz, float r,
                     float cr, float cg, float cb, boolean em) {
        float ux = bx - ax, uy = by - ay, uz = bz - az;
        float l = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        if (l < 1e-5f) return;
        ux /= l; uy /= l; uz /= l;
        float sx = -uz, sy = 0f, sz = ux;                          
        float sl = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (sl < 1e-4f) { sx = 1f; sy = 0f; sz = 0f; sl = 1f; }
        sx /= sl; sy /= sl; sz /= sl;
        float tx = uy * sz - uz * sy, ty = uz * sx - ux * sz, tz = ux * sy - uy * sx;
        float[] c = { 1f, 1f, 1f, -1f, -1f, -1f, -1f, 1f };
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) & 3;
            float s0 = c[i * 2], t0 = c[i * 2 + 1], s1 = c[j * 2], t1 = c[j * 2 + 1];
            float nx = (s0 + s1) * sx + (t0 + t1) * tx, ny = (s0 + s1) * sy + (t0 + t1) * ty, nz = (s0 + s1) * sz + (t0 + t1) * tz;
            float k = 0.9f + 0.1f * (i & 1);
            mb.quad(ax + (s0 * sx + t0 * tx) * r, ay + (s0 * sy + t0 * ty) * r, az + (s0 * sz + t0 * tz) * r,
                    ax + (s1 * sx + t1 * tx) * r, ay + (s1 * sy + t1 * ty) * r, az + (s1 * sz + t1 * tz) * r,
                    bx + (s1 * sx + t1 * tx) * r, by + (s1 * sy + t1 * ty) * r, bz + (s1 * sz + t1 * tz) * r,
                    bx + (s0 * sx + t0 * tx) * r, by + (s0 * sy + t0 * ty) * r, bz + (s0 * sz + t0 * tz) * r,
                    nx, ny, nz, cr * k, cg * k, cb * k, em);
        }
    }

    private void stone(int i, float cr, float cg, float cb, boolean em) {
        float lx = STONE_LX[i], lz = STONE_LZ[i];
        float var = 0.88f + 0.24f * MeshBuf.rnd(i, 71);
        mb.blob(PX(lx, lz), GY(lx, lz) + 0.12f, PZ(lx, lz), 0.22f, 0.15f, 0.19f, 0.20f, 0, i + 5,
                cr * var, cg * var, cb * var, 0.75f, 1f, em);
    }

    
    private void groundLine(float lx0, float lz0, float lx1, float lz1, float w,
                            float cr, float cg, float cb, boolean em) {
        float dxl = lx1 - lx0, dzl = lz1 - lz0;
        float len = (float) Math.sqrt(dxl * dxl + dzl * dzl);
        if (len < 1e-5f) return;
        float pxl = -dzl / len * w * 0.5f, pzl = dxl / len * w * 0.5f;
        final int SEG = 6;
        for (int i = 0; i < SEG; i++) {
            float t0 = i / (float) SEG, t1 = (i + 1) / (float) SEG;
            float ax = lx0 + dxl * t0, az = lz0 + dzl * t0, bx = lx0 + dxl * t1, bz = lz0 + dzl * t1;
            float a1x = ax - pxl, a1z = az - pzl, a2x = ax + pxl, a2z = az + pzl;
            float b1x = bx - pxl, b1z = bz - pzl, b2x = bx + pxl, b2z = bz + pzl;
            mb.quad(PX(a1x, a1z), GY(a1x, a1z) + 0.06f, PZ(a1x, a1z),
                    PX(a2x, a2z), GY(a2x, a2z) + 0.06f, PZ(a2x, a2z),
                    PX(b2x, b2z), GY(b2x, b2z) + 0.06f, PZ(b2x, b2z),
                    PX(b1x, b1z), GY(b1x, b1z) + 0.06f, PZ(b1x, b1z),
                    0f, 1f, 0f, cr, cg, cb, em);
        }
    }

    private void groundRect(float hw, float hl, float w, float cr, float cg, float cb, boolean em) {
        groundLine(-hw, -hl, hw, -hl, w, cr, cg, cb, em);
        groundLine(hw, -hl, hw, hl, w, cr, cg, cb, em);
        groundLine(hw, hl, -hw, hl, w, cr, cg, cb, em);
        groundLine(-hw, hl, -hw, -hl, w, cr, cg, cb, em);
    }

    
    private void rafter(int i, float cr, float cg, float cb, boolean em) {
        int p = i >> 1;
        float lz = RAFTER_Z[p];
        float bl = (i & 1) == 0 ? -HALF_W : HALF_W;
        float k = 0.9f + 0.2f * MeshBuf.rnd(i, 5);
        log(PX(bl, lz), GY(bl, lz) - 0.03f, PZ(bl, lz), PX(0f, lz), PY(HEIGHT), PZ(0f, lz), 0.045f,
            cr * k, cg * k, cb * k, em);
    }

    private void ridge(float cr, float cg, float cb, boolean em) {
        log(PX(0f, -HALF_L), PY(HEIGHT + 0.05f), PZ(0f, -HALF_L),
            PX(0f, HALF_L), PY(HEIGHT + 0.05f), PZ(0f, HALF_L), 0.055f, cr, cg, cb, em);
    }

    
    private void leafPatch(int i) {
        int side = i & 1, k = i >> 1, col = k % 3, row = k / 3;
        float z0 = LEAF_Z[col], z1 = LEAF_Z[col + 1];
        float t0 = row == 0 ? 0f : 0.5f, t1 = row == 0 ? 0.52f : 1f;
        float sgn = side == 0 ? -1f : 1f;
        float off = 0.055f;
        float nlx = sgn * HEIGHT / SLOPE_LEN, ny = HALF_W / SLOPE_LEN;
        float ol = nlx * off, oy_ = ny * off;
        float lx0 = sgn * HALF_W * (1f - t0) + ol, lx1 = sgn * HALF_W * (1f - t1) + ol;
        float y0 = HEIGHT * t0 + oy_, y1 = HEIGHT * t1 + oy_;
        float ay = row == 0 ? GY(lx0, z0) - 0.02f : PY(y0);
        float by = row == 0 ? GY(lx0, z1) - 0.02f : PY(y0);
        float v = 0.82f + 0.36f * MeshBuf.rnd(i, 13);
        float tone = row == 0 ? 0.92f : 1f;
        float cr = 0.20f * v * tone, cg = 0.50f * v * tone, cb = 0.17f * v * tone;
        float nx = nlx * cs, nz = -nlx * sn;
        for (int pass = 0; pass < 2; pass++) {
            float f = pass == 0 ? 1f : -1f;
            mb.quad(PX(lx0, z0), ay, PZ(lx0, z0),
                    PX(lx0, z1), by, PZ(lx0, z1),
                    PX(lx1, z1), PY(y1), PZ(lx1, z1),
                    PX(lx1, z0), PY(y1), PZ(lx1, z0),
                    nx * f, ny * f, nz * f, cr, cg, cb, false);
        }
    }

    public void drawShelter(float sX, float sY, float sZ, float sRot, float sPop, boolean site,
                            int sSticks, int sStones, int sLeaves, float time) {
        float jump = sPop > 0f ? 0.05f * (float) Math.sin(sPop * 3.1416f) : 0f;
        begin(sX, sY, sZ, sRot, jump);
        int nSticks = site ? sSticks : STICKS, nStones = site ? sStones : STONES, nLeaves = site ? sLeaves : LEAVES;

        if (site) {                                  
            float p = 0.5f + 0.5f * (float) Math.sin(time * 4f);
            groundRect(HALF_W + 0.12f, HALF_L + 0.12f, 0.07f, 0.25f + 0.2f * p, 0.85f, 0.95f, true);
            for (int i = nStones; i < STONES; i++) {
                float lx = STONE_LX[i], lz = STONE_LZ[i];
                mb.box(PX(lx, lz), GY(lx, lz) + 0.03f, PZ(lx, lz), 0.08f, 0.02f, 0.08f, sRot + i,
                       0.25f, 0.8f + 0.15f * p, 0.9f, true);
            }
        }
        for (int i = 0; i < nStones; i++) stone(i, 0.50f, 0.50f, 0.52f, false);
        for (int i = 0; i < nSticks && i < 8; i++) rafter(i, 0.36f, 0.23f, 0.12f, false);
        if (nSticks >= STICKS) ridge(0.33f, 0.21f, 0.11f, false);
        for (int i = 0; i < nLeaves; i++) leafPatch(i);
    }

    
    public void drawGhost(float gx, float gy, float gz, float rot, boolean valid, float time) {
        float p = 0.5f + 0.5f * (float) Math.sin(time * 5f);
        float cr = valid ? 0.35f + 0.15f * p : 1.0f, cg = valid ? 0.90f : 0.25f + 0.1f * p, cb = valid ? 1.0f : 0.25f;
        begin(gx, gy, gz, rot, 0f);
        groundRect(HALF_W + 0.12f, HALF_L + 0.12f, 0.08f, cr, cg, cb, true);
        for (int i = 0; i < STONES; i++) stone(i, cr * 0.75f, cg * 0.75f, cb * 0.75f, true);
        for (int i = 0; i < 8; i++) rafter(i, cr * 0.8f, cg * 0.8f, cb * 0.8f, true);
        ridge(cr * 0.8f, cg * 0.8f, cb * 0.8f, true);
        
        for (int side = 0; side < 2; side++) {
            float sgn = side == 0 ? -1f : 1f;
            float nlx = sgn * HEIGHT / SLOPE_LEN, ny = HALF_W / SLOPE_LEN;
            float nx = nlx * cs, nz = -nlx * sn;
            for (int pass = 0; pass < 2; pass++) {
                float f = pass == 0 ? 1f : -1f;
                mb.quad(PX(sgn * HALF_W, -1.3f), GY(sgn * HALF_W, -1.3f), PZ(sgn * HALF_W, -1.3f),
                        PX(0f, -1.3f), PY(HEIGHT), PZ(0f, -1.3f),
                        PX(0f, 1.3f), PY(HEIGHT), PZ(0f, 1.3f),
                        PX(sgn * HALF_W, 1.3f), GY(sgn * HALF_W, 1.3f), PZ(sgn * HALF_W, 1.3f),
                        nx * f, ny * f, nz * f, cr * 0.35f, cg * 0.35f, cb * 0.35f, true);
            }
        }
        
        mb.box(PX(0f, HALF_L + 0.45f), cy + 0.06f, PZ(0f, HALF_L + 0.45f), 0.05f, 0.015f, 0.12f, -rot, cr, cg, cb, true);
    }
}
