package com.lexus.umbratum.models.props.decoration;
import com.lexus.umbratum.*;

import com.lexus.umbratum.models.MeshBuilder;


public final class Veg {
    private Veg() {}

    
    private static float wx(MeshBuilder mb, float lx, float lz) { return mb.wX(lx, lz); }
    private static float wz(MeshBuilder mb, float lx, float lz) { return mb.wZ(lx, lz); }

    
    private static void tri2(MeshBuilder mb, float[] col, float br,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz) {
        float Ax = wx(mb, ax, az), Az = wz(mb, ax, az), Ay = mb.ty + ay;
        float Bx = wx(mb, bx, bz), Bz = wz(mb, bx, bz), By = mb.ty + by;
        float Cx = wx(mb, cx, cz), Cz = wz(mb, cx, cz), Cy = mb.ty + cy;
        boolean prevLeaf = mb.leafMode;
        mb.leafMode = true;                                              
        mb.tri(Ax, Ay, Az, Bx, By, Bz, Cx, Cy, Cz, col, br);
        mb.tri(Ax, Ay, Az, Cx, Cy, Cz, Bx, By, Bz, col, br * 0.72f);   
        mb.leafMode = prevLeaf;
    }

    
    private static void biolumStrip(MeshBuilder mb, float[] col,
                                     float ax, float ay, float az, float bx, float by, float bz,
                                     float hw, float br) {
        boolean prevLeaf = mb.leafMode;
        boolean prevBio  = mb.biolum;
        boolean prevGround = mb.groundLeaf;
        float prevCustom = mb.customAlpha;
        mb.leafMode = true;
        mb.groundLeaf = true;
        mb.biolum = true;
        mb.customAlpha = 1.045f;   
        
        float dx = bx - ax, dz = bz - az;
        float dl = (float) Math.sqrt(dx*dx + dz*dz);
        if (dl < 1e-5f) { dl = 1f; dx = 0f; dz = 1f; }
        float px = -dz / dl, pz = dx / dl;
        float Ax0 = ax - px*hw, Az0 = az - pz*hw;
        float Ax1 = ax + px*hw, Az1 = az + pz*hw;
        float Bx0 = bx - px*hw, Bz0 = bz - pz*hw;
        float Bx1 = bx + px*hw, Bz1 = bz + pz*hw;
        float[] c = {col[0], col[1], col[2], 1f};
        mb.quad(Ax0, ay, Az0, Ax1, ay, Az1, Bx1, by, Bz1, Bx0, by, Bz0, c, br);
        mb.quad(Ax1, ay, Az1, Ax0, ay, Az0, Bx0, by, Bz0, Bx1, by, Bz1, c, br * 0.85f);
        mb.biolum = prevBio;
        mb.leafMode = prevLeaf;
        mb.groundLeaf = prevGround;
        mb.customAlpha = prevCustom;
    }

    private static final float[] NERVIO_A = {0.55f, 0.45f, 1.00f, 1f};   
    private static final float[] NERVIO_B = {0.75f, 0.65f, 1.00f, 1f};   

    private static void quad2(MeshBuilder mb, float[] col, float br,
                              float ax, float ay, float az, float bx, float by, float bz,
                              float cx, float cy, float cz, float dx, float dy, float dz) {
        tri2(mb, col, br, ax, ay, az, bx, by, bz, cx, cy, cz);
        tri2(mb, col, br, ax, ay, az, cx, cy, cz, dx, dy, dz);
    }

    private static float[] tint(float[] base, float f) {
        return new float[]{Math.min(1f, base[0] * f), Math.min(1f, base[1] * f), Math.min(1f, base[2] * f), 1f};
    }

    
    private static final float[] FERN_A = {0.16f, 0.44f, 0.15f, 1f};
    private static final float[] FERN_B = {0.26f, 0.58f, 0.20f, 1f};

    
    public static void fern(MeshBuilder mb, int ci, int cj, float x, float z, float baseY, float scale, float yaw) {
        mb.setT(x, baseY - 0.05f * scale, z, yaw);
        mb.groundLeaf = true;
        float tall = 0.70f + mb.rnd(ci, cj, 413) * 0.30f;           
        int fronds = 9 + (int) (mb.rnd(ci, cj, 410) * 5f);
        float tone = 0.85f + mb.rnd(ci, cj, 411) * 0.3f;
        float mix = mb.rnd(ci, cj, 412);
        float[] base = {FERN_A[0] + (FERN_B[0] - FERN_A[0]) * mix, FERN_A[1] + (FERN_B[1] - FERN_A[1]) * mix,
                        FERN_A[2] + (FERN_B[2] - FERN_A[2]) * mix, 1f};
        final int SEG = 8;
        for (int f = 0; f < fronds; f++) {
            float a = (f + mb.rnd(ci, cj, 1420 + f) * 0.8f) * 6.2832f / fronds;
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            float L = (1.7f + mb.rnd(ci, cj, 111500 + f) * 1.0f) * scale;
            float e0 = 1.2f + mb.rnd(ci, cj, 11500 + f) * 0.8f;           
            float k = 1.0f + mb.rnd(ci, cj, 1480 + f) * 0.5f;            
            float W = L * (0.24f + mb.rnd(ci, cj, 1500 + f) * 0.07f);    
            float[] col = tint(base, tone * (0.88f + mb.rnd(ci, cj, 1520 + f) * 0.24f));
            float px = ca, pz = sa;                                      
            float qx = -sa, qz = ca;                                     
            float[] rx = new float[SEG + 1], ry = new float[SEG + 1], rz = new float[SEG + 1];
            for (int i = 0; i <= SEG; i++) {
                float s = i / (float) SEG;
                float d = L * s * 0.85f;
                rx[i] = px * d; rz[i] = pz * d;
                ry[i] = Math.max(0.04f * scale, (0.10f * scale) + L * (e0 * s - k * s * s) * tall);
            }
            for (int i = 0; i < SEG; i++) {
                float s = (i + 0.5f) / SEG;
                float w = W * (float) Math.pow(Math.sin(Math.PI * Math.min(1f, s * 0.9f + 0.08f)), 0.7);
                float mx = (rx[i] + rx[i + 1]) * 0.5f, my = (ry[i] + ry[i + 1]) * 0.5f, mz = (rz[i] + rz[i + 1]) * 0.5f;
                float tx = rx[i + 1] - rx[i], ty = ry[i + 1] - ry[i], tz = rz[i + 1] - rz[i];
                float br = 0.62f + 0.38f * s;
                for (int side = -1; side <= 1; side += 2) {
                    float ex = mx + qx * w * side + tx * 0.55f;
                    float ey = my - w * 0.28f + ty * 0.55f;                
                    float ez = mz + qz * w * side + tz * 0.55f;
                    tri2(mb, col, br, rx[i], ry[i], rz[i], rx[i + 1], ry[i + 1], rz[i + 1], ex, ey, ez);
                }
            }
            
            {
                float hwN = 0.012f * scale;
                for (int i = 0; i < SEG; i++) {
                    float s = (i + 0.5f) / SEG;
                    float[] nc = (s < 0.5f) ? NERVIO_A : NERVIO_B;
                    float ax_ = wx(mb, rx[i], rz[i]);
                    float az_ = wz(mb, rx[i], rz[i]);
                    float bx_ = wx(mb, rx[i + 1], rz[i + 1]);
                    float bz_ = wz(mb, rx[i + 1], rz[i + 1]);
                    biolumStrip(mb, nc, ax_, mb.ty + ry[i], az_, bx_, mb.ty + ry[i + 1], bz_, hwN, 0.9f);
                }
            }
            
            float tipx = rx[SEG] + px * L * 0.10f, tipz = rz[SEG] + pz * L * 0.10f, tipy = ry[SEG] - L * 0.04f;
            float hw = W * 0.12f;
            tri2(mb, col, 0.95f, rx[SEG] + qx * hw, ry[SEG], rz[SEG] + qz * hw,
                 rx[SEG] - qx * hw, ry[SEG], rz[SEG] - qz * hw, tipx, tipy, tipz);
        }
    }

    
    private static final float[] LEAF_A = {0.12f, 0.40f, 0.13f, 1f};
    private static final float[] LEAF_B = {0.22f, 0.55f, 0.16f, 1f};

    
    public static void broadleaf(MeshBuilder mb, int ci, int cj, float x, float z, float baseY, float scale, float yaw) {
        mb.setT(x, baseY - 0.05f * scale, z, yaw);
        mb.groundLeaf = true;
        float tall = 0.70f + mb.rnd(ci, cj, 513) * 0.30f;
        int leaves = 3 + (int) (mb.rnd(ci, cj, 510) * 3f);              
        float tone = 0.85f + mb.rnd(ci, cj, 511) * 0.3f;
        float mix = mb.rnd(ci, cj, 512);
        float[] base = {LEAF_A[0] + (LEAF_B[0] - LEAF_A[0]) * mix, LEAF_A[1] + (LEAF_B[1] - LEAF_A[1]) * mix,
                        LEAF_A[2] + (LEAF_B[2] - LEAF_A[2]) * mix, 1f};
        float[] stem = {0.30f, 0.42f, 0.16f, 1f};
        final int SEG = 6;
        for (int l = 0; l < leaves; l++) {
            float a = (l + mb.rnd(ci, cj, 1620 + l) * 0.7f) * 6.2832f / leaves;
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            float L = (2.0f + mb.rnd(ci, cj, 1640 + l) * 1.0f) * scale;
            float e0 = 1.5f + mb.rnd(ci, cj, 1660 + l) * 0.9f;
            float k = 1.1f + mb.rnd(ci, cj, 1680 + l) * 0.5f;
            float Wmax = L * (0.24f + mb.rnd(ci, cj, 1700 + l) * 0.08f);
            float[] col = tint(base, tone * (0.88f + mb.rnd(ci, cj, 1720 + l) * 0.24f));
            float qx = -sa, qz = ca;
            float[] cx = new float[SEG + 1], cy = new float[SEG + 1], cz = new float[SEG + 1];
            for (int i = 0; i <= SEG; i++) {
                float s = i / (float) SEG;
                float d = L * s * 0.80f;
                cx[i] = ca * d; cz[i] = sa * d;
                cy[i] = Math.max(0.05f * scale, (0.08f * scale) + L * (e0 * s - k * s * s) * 0.9f * tall);
            }
            int b0 = 2;                                                   
            
            for (int i = 0; i < b0; i++) {
                float hw = 0.028f * scale;
                quad2(mb, stem, 0.7f, cx[i] + qx * hw, cy[i], cz[i] + qz * hw, cx[i] - qx * hw, cy[i], cz[i] - qz * hw,
                      cx[i + 1] - qx * hw, cy[i + 1], cz[i + 1] - qz * hw, cx[i + 1] + qx * hw, cy[i + 1], cz[i + 1] + qz * hw);
            }
            
            for (int i = b0; i < SEG; i++) {
                float s0 = (i - b0) / (float) (SEG - b0), s1 = (i + 1 - b0) / (float) (SEG - b0);
                float w0 = Wmax * (float) Math.pow(Math.sin(Math.PI * (0.10f + 0.82f * s0)), 0.75);
                float w1 = Wmax * (float) Math.pow(Math.sin(Math.PI * (0.10f + 0.82f * s1)), 0.75);
                if (i == SEG - 1) w1 = 0f;                                
                float br = 0.60f + 0.40f * s1;
                for (int side = -1; side <= 1; side += 2) {
                    float ax = cx[i], ay = cy[i], az = cz[i];
                    float bx = cx[i + 1], by = cy[i + 1], bz = cz[i + 1];
                    float dx = bx + qx * w1 * side, dy = by - w1 * 0.20f, dz = bz + qz * w1 * side;
                    float ex = ax + qx * w0 * side, ey = ay - w0 * 0.20f, ez = az + qz * w0 * side;
                    quad2(mb, col, br, ax, ay, az, bx, by, bz, dx, dy, dz, ex, ey, ez);
                }
            }
            
            {
                float hwN = 0.016f * scale;
                for (int i = 0; i < SEG; i++) {
                    float s = i / (float) SEG;
                    float[] nc = (s < 0.5f) ? NERVIO_A : NERVIO_B;
                    float ax_ = wx(mb, cx[i], cz[i]);
                    float az_ = wz(mb, cx[i], cz[i]);
                    float bx_ = wx(mb, cx[i + 1], cz[i + 1]);
                    float bz_ = wz(mb, cx[i + 1], cz[i + 1]);
                    biolumStrip(mb, nc, ax_, mb.ty + cy[i], az_, bx_, mb.ty + cy[i + 1], bz_, hwN, 0.95f);
                }
                
                for (int i = b0; i < SEG - 1; i++) {
                    float s = (i - b0) / (float) (SEG - b0);
                    float w = Wmax * (float) Math.pow(Math.sin(Math.PI * (0.10f + 0.82f * s)), 0.75);
                    float cxr = wx(mb, cx[i], cz[i]);
                    float czr = wz(mb, cx[i], cz[i]);
                    float rr = 0.5f * w;
                    for (int side = -1; side <= 1; side += 2) {
                        float ex = cx[i] + qx * rr * side, ez = cz[i] + qz * rr * side;
                        float ey = cy[i] - rr * 0.20f;
                        float exw = wx(mb, ex, ez), ezw = wz(mb, ex, ez);
                        biolumStrip(mb, NERVIO_A, cxr, mb.ty + cy[i], czr, exw, mb.ty + ey, ezw, 0.008f * scale, 0.8f);
                    }
                }
            }
        }
    }

    
    private static final float[] CANOPY = {0.20f, 0.50f, 0.18f};

    
    public static void sapling(MeshBuilder mb, int ci, int cj, float x, float z, float baseY, float scale, float yaw) {
        mb.setT(x, baseY - 0.1f * scale, z, yaw);
        mb.groundLeaf = true;
        float H = (2.0f + mb.rnd(ci, cj, 611) * 1.5f) * scale;
        float lean = (mb.rnd(ci, cj, 612) - 0.5f) * 0.5f * H * 0.3f;
        float[] px = {0f, lean * 0.3f, lean * 0.7f, lean};
        float[] py = {0f, H * 0.35f, H * 0.7f, H};
        float[] pz = {0f, 0f, 0f, 0f};
        float[] pr = {0.11f * scale, 0.09f * scale, 0.065f * scale, 0.04f * scale};
        mb.mossAmt = 0f;
        mb.emitTube(px, py, pz, pr, 4, 5, 0.3f, 650 + ci, MeshBuilder.BARK, 0.12f, 0.55f, 1.0f, H, true);
        float g = 0.9f + mb.rnd(ci, cj, 613) * 0.3f;
        float[] base = {CANOPY[0] * g, CANOPY[1] * g, CANOPY[2] * g};
        int blobs = 2 + (mb.rnd(ci, cj, 614) < 0.5f ? 1 : 0);
        for (int b = 0; b < blobs; b++) {
            float r = (0.75f + mb.rnd(ci, cj, 1820 + b) * 0.45f) * scale;
            float ang = b * 2.1f + mb.rnd(ci, cj, 1840 + b) * 3f;
            float off = b == 0 ? 0f : 0.45f * scale;
            mb.leafMode = true; mb.emitBlobLeaf(lean + (float) Math.cos(ang) * off, H * 0.92f + (b == 0 ? 0.25f : -0.1f * b), (float) Math.sin(ang) * off,
                        r, r * 0.8f, r, 0.18f, 0, 700 + b * 11 + ci, base, 0.12f, 0.6f, 1.0f); mb.leafMode = false;
        }
    }

    
    private static final float[] PINE_TINT = {0.09f, 0.31f, 0.15f, 1f};

    
    public static void pineSapling(MeshBuilder mb, int ci, int cj, float x, float z, float baseY, float scale, float yaw) {
        mb.setT(x, baseY - 0.1f * scale, z, yaw);
        mb.groundLeaf = true;
        float H = (1.9f + mb.rnd(ci, cj, 621) * 1.2f) * scale;
        float lean = (mb.rnd(ci, cj, 622) - 0.5f) * 0.12f * H;
        float[] px = {0f, lean * 0.5f, lean};
        float[] py = {0f, H * 0.5f, H * 0.95f};
        float[] pz = {0f, 0f, 0f};
        float[] pr = {0.09f * scale, 0.06f * scale, 0.025f * scale};
        mb.mossAmt = 0f;
        mb.emitTube(px, py, pz, pr, 3, 5, 0.3f, 660 + ci, MeshBuilder.BARK, 0.12f, 0.55f, 1.0f, H, true);
        float g = 0.9f + mb.rnd(ci, cj, 623) * 0.25f;
        final int tiers = 4, M = 8;
        for (int i = 0; i < tiers; i++) {
            float t = i / (tiers - 1f);
            float y0 = H * (0.18f + 0.17f * i);
            float R = H * (0.26f - 0.055f * i);
            float hT = H * 0.34f;
            float cx = lean * (y0 / H);
            float rot = mb.hf(i, 91 + ci * 3 + cj) * 6.2832f;
            float[] col = tint(PINE_TINT, g * (0.85f + 0.3f * t));
            for (int k = 0; k < M; k++) {
                float a0 = rot + k * 6.2832f / M, a1 = rot + (k + 1) * 6.2832f / M;
                float r0 = R * ((k & 1) == 0 ? 1f : 0.72f), r1 = R * (((k + 1) & 1) == 0 ? 1f : 0.72f);
                tri2(mb, col, 0.78f + 0.22f * t,
                     cx + (float) Math.cos(a0) * r0, y0, (float) Math.sin(a0) * r0,
                     cx + (float) Math.cos(a1) * r1, y0, (float) Math.sin(a1) * r1,
                     cx, y0 + hT, 0f);
            }
        }
    }

    
    private static final float[] BIRCH_BARK = {0.86f, 0.84f, 0.78f};
    private static final float[] BIRCH_DARK = {0.13f, 0.12f, 0.11f};
    private static final float[] BIRCH_LEAF = {0.43f, 0.62f, 0.19f};

    
    public static void birchSapling(MeshBuilder mb, int ci, int cj, float x, float z, float baseY, float scale, float yaw) {
        mb.setT(x, baseY - 0.1f * scale, z, yaw);
        mb.groundLeaf = true;
        float H = (2.3f + mb.rnd(ci, cj, 631) * 1.3f) * scale;
        float lean = (mb.rnd(ci, cj, 632) - 0.5f) * 0.10f * H;
        float[] px = {0f, lean * 0.3f, lean * 0.7f, lean};
        float[] py = {0f, H * 0.35f, H * 0.7f, H};
        float[] pz = {0f, 0f, 0f, 0f};
        float[] pr = {0.075f * scale, 0.062f * scale, 0.045f * scale, 0.028f * scale};
        mb.mossAmt = 0f;
        mb.emitTube(px, py, pz, pr, 4, 5, 0.3f, 670 + ci, BIRCH_BARK, 0.06f, 0.6f, 1.0f, H, true);
        
        float[] by = {-0.05f * scale, 0.14f * scale * 2f};
        mb.emitTube(new float[]{0f, 0f}, by, new float[]{0f, 0f}, new float[]{pr[0] * 1.12f, pr[0] * 1.02f},
                    2, 5, 0.3f, 680 + ci, BIRCH_DARK, 0.15f, 0.55f, 0.9f, H, false);
        for (int m = 0; m < 2; m++) {
            float yy = H * (0.35f + 0.22f * m);
            float rr = pr[1 + m] * 1.1f;
            float cxm = lean * (yy / H);
            mb.emitTube(new float[]{cxm, cxm}, new float[]{yy, yy + 0.05f * scale}, new float[]{0f, 0f},
                        new float[]{rr, rr}, 2, 4, 0.5f * m, 690 + m + ci, BIRCH_DARK, 0.12f, 0.55f, 0.9f, H, false);
        }
        float g = 0.92f + mb.rnd(ci, cj, 633) * 0.25f;
        float[] base = {BIRCH_LEAF[0] * g, BIRCH_LEAF[1] * g, BIRCH_LEAF[2] * g};
        int blobs = 2 + (mb.rnd(ci, cj, 634) < 0.5f ? 1 : 0);
        for (int b = 0; b < blobs; b++) {
            float r = (0.50f + mb.rnd(ci, cj, 1860 + b) * 0.25f) * scale;
            float ang = b * 2.3f + mb.rnd(ci, cj, 1880 + b) * 3f;
            float off = b == 0 ? 0f : 0.30f * scale;
            mb.leafMode = true; mb.emitBlobLeaf(lean + (float) Math.cos(ang) * off, H * 0.86f + (b == 0 ? 0.35f : -0.10f * b) * scale, (float) Math.sin(ang) * off,
                        r, r * 1.4f, r, 0.18f, 0, 740 + b * 11 + ci, base, 0.12f, 0.6f, 1.0f); mb.leafMode = false;
        }
    }

    
    private static final float[] WILLOW_BARK = {0.27f, 0.22f, 0.16f};
    private static final float[] WILLOW_LEAF = {0.46f, 0.63f, 0.23f};
    private static final float[] WILLOW_DROOP = {0.52f, 0.68f, 0.27f};

    
    public static void willowSapling(MeshBuilder mb, int ci, int cj, float x, float z, float baseY, float scale, float yaw) {
        mb.setT(x, baseY - 0.1f * scale, z, yaw);
        mb.groundLeaf = true;
        float H = (1.8f + mb.rnd(ci, cj, 641) * 1.0f) * scale;
        float lean = (mb.rnd(ci, cj, 642) - 0.5f) * 0.45f * H * 0.3f;
        float[] px = {0f, lean * 0.4f, lean};
        float[] py = {0f, H * 0.5f, H * 0.82f};
        float[] pz = {0f, 0f, 0f};
        float[] pr = {0.12f * scale, 0.085f * scale, 0.05f * scale};
        mb.mossAmt = 0f;
        mb.emitTube(px, py, pz, pr, 3, 5, 0.3f, 750 + ci, WILLOW_BARK, 0.12f, 0.55f, 1.0f, H, true);
        float g = 0.92f + mb.rnd(ci, cj, 643) * 0.2f;
        float[] base = {WILLOW_LEAF[0] * g, WILLOW_LEAF[1] * g, WILLOW_LEAF[2] * g};
        float cy = H * 0.9f;
        mb.leafMode = true; mb.emitBlobLeaf(lean, cy, 0f, 0.85f * scale, 0.45f * scale, 0.85f * scale, 0.18f, 0, 790 + ci, base, 0.12f, 0.6f, 1.0f); mb.leafMode = false;
        int M = 7;
        float rot = mb.rnd(ci, cj, 644) * 6.2832f;
        for (int i = 0; i < M; i++) {
            float ang = rot + i * 6.2832f / M;
            float rad = (0.40f + mb.hf(i, 645 + ci) * 0.40f) * scale;
            float ux = (float) Math.cos(ang), uz = (float) Math.sin(ang);
            float top = cy - 0.05f * scale;
            float L = Math.max(0.35f, (H * 0.6f) * (0.7f + 0.5f * mb.hf(i, 646)));
            float[] sx = new float[3], sy = new float[3], sz = new float[3], sr = new float[3];
            for (int k = 0; k < 3; k++) {
                float t = k / 2f;
                sx[k] = lean + ux * (rad + 0.12f * scale * t);
                sz[k] = uz * (rad + 0.12f * scale * t);
                sy[k] = top - L * t;
                sr[k] = (0.10f - 0.07f * t) * scale;
            }
            float gg = 0.88f + 0.24f * mb.hf(i, 647);
            float[] col = {WILLOW_DROOP[0] * gg, WILLOW_DROOP[1] * gg, WILLOW_DROOP[2] * gg};
            mb.emitTube(sx, sy, sz, sr, 3, 3, mb.hf(i, 648) * 6f, 800 + i * 5 + ci, col, 0.12f, 0.62f, 1.0f, H, true);
        }
    }
}
