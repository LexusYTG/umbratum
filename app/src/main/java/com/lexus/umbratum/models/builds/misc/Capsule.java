package com.lexus.umbratum.models.builds.misc;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.models.Prims;


public final class Capsule {
    private static final float R = 0.85f, H = 2.2f;
    private static final int SEGS = 28, RINGS = 18;
    
    private static final float R_HOLE = 0.46f, HOLE_T = 0.45f;

    private static final float[] METAL_D = {0.20f, 0.20f, 0.22f};
    private static final float[] METAL_M = {0.30f, 0.31f, 0.34f};
    private static final float[] METAL_L = {0.40f, 0.42f, 0.47f};
    private static final float[] BLUE    = {0.32f, 0.62f, 0.98f};
    private static final float[] SOOT    = {0.10f, 0.095f, 0.09f};

    private final MeshBuf mb;
    private final Prims pr;
    private float cx0, cy0, cz0;          
    private float fx0, fz0;               

    public Capsule(MeshBuf mb) { this.mb = mb; this.pr = new Prims(mb); }

        


    public void drawHeat(MeshBuf target, float heat) {
        target.clear();
        if (heat <= 0.01f) return;

        final float rMax = R_HOLE;
        final float baseY = -rMax * 0.98f;
        float t = (System.currentTimeMillis() % 100000L) / 1000f;

        
        target.alphaMul = 0.50f;

        final int NF = 9;
        float[] lx  = new float[NF];
        float[] lh  = new float[NF];
        float[] lv  = new float[NF];
        float[] lp  = new float[NF];
        float[] lwb = new float[NF];
        float[] lwp = new float[NF];
        float[] lg  = new float[NF];
        float[] la  = new float[NF];
        float[] lz  = new float[NF];

        for (int i = 0; i < NF; i++) {
            float s1 = MeshBuf.rnd(i, 41);
            float s2 = MeshBuf.rnd(i, 42);
            float s3 = MeshBuf.rnd(i, 43);
            float s4 = MeshBuf.rnd(i, 44);
            float s5 = MeshBuf.rnd(i, 45);
            float s6 = MeshBuf.rnd(i, 46);

            int capa = i % 3;                       
            lz[i] = 0.58f + capa * 0.05f;

            float f = (i + 0.5f) / NF;              
            lx[i] = -rMax * 0.85f + (rMax * 1.7f) * f;
            lx[i] += (s1 - 0.5f) * 0.10f;

            lh[i]  = rMax * (0.9f + s2 * 0.7f);
            lv[i]  = 0.45f + s3 * 0.40f;
            lp[i]  = s4;
            lwb[i] = 0.008f + s5 * 0.010f;
            lwp[i] = t * (1.4f + s1 * 1.0f) + i * 1.9f;
            lg[i]  = 0.020f + s6 * 0.010f;
            la[i]  = (s3 - 0.5f) * 0.9f;            
        }

        
        for (int capa = 0; capa < 3; capa++) {
            for (int i = 0; i < NF; i++) {
                if ((i % 3) != capa) continue;
                float phase = (t * lv[i] + lp[i]) % 1f;
                float life = (float) Math.sin(phase * Math.PI);
                if (life < 0.25f) continue;
                float I = heat * life * 0.9f;
                flameStrip(target, lx[i], baseY, lh[i], lwb[i], lwp[i], lg[i], la[i], lz[i], I);
            }
        }

        target.alphaMul = 1f;
    }

    

    private void flameStrip(MeshBuf target, float baseX, float baseY, float altura,
                            float wobbleAmp, float wobblePhase, float grosor,
                            float tiltY, float z, float I) {
        final int SEGS = 12;
        float cosA = (float) Math.cos(tiltY);
        float sinA = (float) Math.sin(tiltY);

        float prevX = 0f, prevY = 0f, prevW = 0f;
        for (int i = 0; i <= SEGS; i++) {
            float u = i / (float) SEGS;
            float y = baseY + altura * u;

            float fade = (float) Math.sin(u * Math.PI);
            float wob = (float) Math.sin(u * 4.5f + wobblePhase) * 0.7f
                      + (float) Math.sin(u * 8.0f + wobblePhase * 1.4f + 1.3f) * 0.3f;
            float x = baseX + wob * wobbleAmp * fade;

            float ww;
            if (u < 0.20f)      ww = 0.35f + (u / 0.20f) * 0.65f;
            else if (u < 0.50f) ww = 1.0f;
            else                ww = (float) Math.pow(1f - (u - 0.50f) / 0.50f, 0.7f);
            if (ww < 0f) ww = 0f;
            float w = grosor * ww;

            if (i > 0 && prevW > 0f && w > 0f) {
                float uMid = (u + (i - 1) / (float) SEGS) * 0.5f;
                float fadeArriba = (float) Math.pow(1f - uMid, 0.65f);
                float fadeBase   = (float) Math.min(1f, uMid * 6f);
                float a = I * fadeArriba * fadeBase;

                
                float cr, cg, cb;
                if (uMid < 0.30f) {
                    float k = uMid / 0.30f;
                    cr = 1.00f;
                    cg = 0.85f - 0.40f * k;
                    cb = 0.55f - 0.35f * k;
                } else if (uMid < 0.65f) {
                    float k = (uMid - 0.30f) / 0.35f;
                    cr = 1.00f;
                    cg = 0.45f - 0.25f * k;
                    cb = 0.20f + 0.10f * k;
                } else {
                    float k = (uMid - 0.65f) / 0.35f;
                    cr = 1.00f - 0.45f * k;
                    cg = 0.20f - 0.05f * k;
                    cb = 0.30f + 0.55f * k;
                }

                float rf = cr * a, gf = cg * a, bf = cb * a;

                float ax0 = prevX - prevW * cosA;
                float az0 = z - prevW * sinA;
                float ax1 = prevX + prevW * cosA;
                float az1 = z + prevW * sinA;
                float bx0 = x - w * cosA;
                float bz0 = z - w * sinA;
                float bx1 = x + w * cosA;
                float bz1 = z + w * sinA;

                target.quad(ax0, prevY, az0,
                            ax1, prevY, az1,
                            bx1, y,     bz1,
                            bx0, y,     bz0,
                            0f, 0f, -1f, rf, gf, bf, true);
            }
            prevX = x; prevY = y; prevW = w;
        }
    }

    
    
    

    
    public void drawInterior(float time, float shake) {
        float zFront = 0.55f;
        final int N = 16;
        float[] zs = {-0.60f, -0.32f, -0.04f, 0.23f, 0.50f};
        float[] rs = {1.00f, 0.97f, 0.94f, 0.92f, 0.90f};

        
        for (int s = 0; s < 4; s++) {
            for (int j = 0; j < N; j++) {
                float a0 = (float) (j * 6.2831853 / N), a1 = (float) ((j + 1) * 6.2831853 / N);
                float am = (a0 + a1) * 0.5f;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                float k = ((s + j) & 1) == 0 ? 1f : 0.82f;
                mb.quad(c0 * rs[s], s0 * rs[s], zs[s], c1 * rs[s], s1 * rs[s], zs[s],
                        c1 * rs[s + 1], s1 * rs[s + 1], zs[s + 1], c0 * rs[s + 1], s0 * rs[s + 1], zs[s + 1],
                        -(float) Math.cos(am), -(float) Math.sin(am), 0f,
                        0.12f * k, 0.13f * k, 0.15f * k, false);
            }
        }
        
        for (int s = 0; s < 5; s++) {
            float z0 = zs[s] - 0.03f, z1 = zs[s] + 0.03f, rr = rs[s] - 0.05f;
            for (int j = 0; j < N; j++) {
                float a0 = (float) (j * 6.2831853 / N), a1 = (float) ((j + 1) * 6.2831853 / N);
                float am = (a0 + a1) * 0.5f;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                mb.quad(c0 * rr, s0 * rr, z0, c1 * rr, s1 * rr, z0, c1 * rr, s1 * rr, z1, c0 * rr, s0 * rr, z1,
                        -(float) Math.cos(am), -(float) Math.sin(am), 0f, 0.21f, 0.22f, 0.26f, false);
                mb.quad(c0 * rr, s0 * rr, z0, c1 * rr, s1 * rr, z0, c1 * rs[s], s1 * rs[s], z0, c0 * rs[s], s0 * rs[s], z0,
                        0f, 0f, -1f, 0.17f, 0.18f, 0.21f, false);
            }
        }

        
        
        
        final int M = 28;
        float rInt = R_HOLE;
        float rExt = rs[4];                     
        float t = (System.currentTimeMillis() % 100000L) / 1000f;

        
        for (int i = 0; i < M; i++) {
            float a0 = (float) (i * 6.2831853 / M), a1 = (float) ((i + 1) * 6.2831853 / M);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float k = (i & 1) == 0 ? 1f : 0.94f;
            mb.quad(c0 * rInt, s0 * rInt, zFront,
                    c0 * rExt, s0 * rExt, zFront,
                    c1 * rExt, s1 * rExt, zFront,
                    c1 * rInt, s1 * rInt, zFront,
                    0f, 0f, -1f, 0.28f * k, 0.30f * k, 0.33f * k, false);
        }

        
        for (int i = 0; i < M; i++) {
            float a0 = (float) (i * 6.2831853 / M), a1 = (float) ((i + 1) * 6.2831853 / M);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            mb.quad(c0 * (rInt + 0.05f), s0 * (rInt + 0.05f), zFront,
                    c0 * rInt, s0 * rInt, zFront,
                    c1 * rInt, s1 * rInt, zFront,
                    c1 * (rInt + 0.05f), s1 * (rInt + 0.05f), zFront,
                    0f, 0f, -1f, 0.40f, 0.42f, 0.46f, false);
        }

        
        float zCollar = zFront + 0.10f;
        for (int i = 0; i < M; i++) {
            float a0 = (float) (i * 6.2831853 / M), a1 = (float) ((i + 1) * 6.2831853 / M);
            float am = (a0 + a1) * 0.5f;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float nx = -(float) Math.cos(am), nz = -(float) Math.sin(am);
            mb.quad(c0 * rInt, s0 * rInt, zFront,
                    c1 * rInt, s1 * rInt, zFront,
                    c1 * rInt, s1 * rInt, zCollar,
                    c0 * rInt, s0 * rInt, zCollar,
                    nx, 0f, nz, 0.22f, 0.23f, 0.26f, false);
        }

        
        for (int i = 0; i < M; i++) {
            float a0 = (float) (i * 6.2831853 / M), a1 = (float) ((i + 1) * 6.2831853 / M);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float zin = zFront - 0.004f;
            mb.quad(c0 * (rInt + 0.008f), s0 * (rInt + 0.008f), zin,
                    c0 * (rInt + 0.028f), s0 * (rInt + 0.028f), zin,
                    c1 * (rInt + 0.028f), s1 * (rInt + 0.028f), zin,
                    c1 * (rInt + 0.008f), s1 * (rInt + 0.008f), zin,
                    0f, 0f, -1f, BLUE[0], BLUE[1], BLUE[2], true);
        }

        
        for (int i = 0; i < 8; i++) {
            float a = (float) (i * 0.7853982 + 0.3927);
            float rb = rInt + 0.075f;
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            float hw = 0.024f;
            mb.quad(ca * rb - hw, sa * rb - hw, zFront - 0.006f,
                    ca * rb + hw, sa * rb - hw, zFront - 0.006f,
                    ca * rb + hw, sa * rb + hw, zFront - 0.006f,
                    ca * rb - hw, sa * rb + hw, zFront - 0.006f,
                    0f, 0f, -1f, 0.52f, 0.54f, 0.58f, false);
        }

        
        float lr = 0.30f + 0.4f * (0.55f * (0.5f + 0.5f * (float) Math.sin(t * 5f)) + 0.35f);
        float lg = 0.60f, lb = 0.95f;

        
        mb.box(0, -0.60f, 0.30f, 0.55f, 0.09f, 0.17f, 0, 0.18f, 0.19f, 0.22f, false);
        mb.box(0, -0.505f, 0.30f, 0.50f, 0.004f, 0.14f, 0, 0.12f, 0.13f, 0.16f, false);
        for (int i = 0; i < 3; i++) {
            float x0 = -0.32f + i * 0.32f;
            hud(x0, -0.585f, 0.12f, 0.050f, 0.128f, 0.02f, 0.05f, 0.07f);
            for (int b = 0; b < 2; b++) {
                float l = 0.03f + 0.08f * (0.5f + 0.5f * (float) Math.sin(time * (1.4f + b * 0.9f) + i * 1.7f));
                hud(x0 - 0.11f + l, -0.575f - b * 0.03f, l, 0.008f, 0.126f, lr, lg, lb);
            }
        }
        for (int i = 0; i < 6; i++) {
            float x = -0.40f + i * 0.16f;
            float on = (float) Math.sin(time * (1.2f + i * 0.5f) + i) > -0.3f ? 1f : 0.2f;
            float cr = (i & 1) == 0 ? 0.20f : 0.95f, cg = (i & 1) == 0 ? 0.90f : 0.55f, cb = (i & 1) == 0 ? 0.30f : 0.10f;
            mb.quad(x - 0.02f, -0.5f, 0.38f, x + 0.02f, -0.5f, 0.38f, x + 0.02f, -0.5f, 0.42f, x - 0.02f, -0.5f, 0.42f,
                    0f, 1f, 0f, cr * on, cg * on, cb * on, true);
        }

        
        mb.box(0, 0.87f, 0.15f, 0.12f, 0.03f, 0.08f, 0, 0.14f, 0.14f, 0.16f, false);
        float lp = 0.35f + 0.65f * (0.5f + 0.5f * (float) Math.sin(time * 6f));
        mb.blob(0, 0.80f, 0.15f, 0.06f, 0.05f, 0.06f, 0.08f, 0, 91, 0.9f * lp, 0.12f * lp, 0.10f * lp, 0.8f, 1f, true);
        for (int sd = -1; sd <= 1; sd += 2) {
            for (int k = 0; k < 4; k++) {
                float sway = (float) Math.sin(time * 2.3f + k * 0.6f + sd) * (0.008f + 0.05f * shake) * (k + 1);
                mb.box(sd * 0.55f + sway, 0.74f - k * 0.10f, 0.25f + sway * 0.5f, 0.012f, 0.05f, 0.012f, 0,
                       0.10f, 0.10f, 0.12f, false);
            }
        }
    }

    
    private void hud(float cx, float cy, float hx, float hy, float z, float r, float g, float b) {
        mb.quad(cx - hx, cy - hy, z, cx + hx, cy - hy, z, cx + hx, cy + hy, z, cx - hx, cy + hy, z,
                0f, 0f, -1f, r, g, b, true);
    }

    
    
    

    
    public static float ovoidRadius(float R, float t) {
        if (t >= 1f) return 0f;
        return R * (float) Math.sqrt(1f - t * t) * (1f + 0.25f * t);
    }

    
    private void surf(float lat, float h, float off, float[] o) {
        float t = (h - cy0) / H;
        float r = ovoidRadius(R, t);
        float l = Math.max(-r * 0.98f, Math.min(r * 0.98f, lat));
        float f = (float) Math.sqrt(Math.max(0f, r * r - l * l));
        float px = fz0, pz = -fx0;
        float ex = fx0 * f + px * l, ez = fz0 * f + pz * l;
        float rr = (float) Math.sqrt(ex * ex + ez * ez);
        float k = rr > 1e-5f ? (rr + off) / rr : 1f;
        o[0] = cx0 + ex * k; o[1] = h; o[2] = cz0 + ez * k;
    }

    
    public void drawCapsule(float x, float y, float z, float yaw) {
        cx0 = x; cy0 = y; cz0 = z;
        fx0 = (float) Math.sin(yaw); fz0 = (float) Math.cos(yaw);

        shell(x, y, z);
        
        float[] cs = new float[SEGS], sn = new float[SEGS];
        for (int j = 0; j < SEGS; j++) { float a = (float) (j * 6.2831853 / SEGS); cs[j] = (float) Math.cos(a); sn[j] = (float) Math.sin(a); }
        for (int j = 0; j < SEGS; j++) {
            int jn = (j + 1) % SEGS;
            mb.tri(x, y, z, x + cs[jn] * R, y, z + sn[jn] * R, x + cs[j] * R, y, z + sn[j] * R,
                   0f, -1f, 0f, 0.14f, 0.14f, 0.15f, false);
        }
        
        ringBand(x, y, z, 0.02f, 0.05f, SOOT[0] * 1.6f, SOOT[1] * 1.6f, SOOT[2] * 1.6f);
        ringBand(x, y, z, 0.30f, 0.045f, 0.34f, 0.35f, 0.39f);
        ringBand(x, y, z, 0.65f, 0.045f, 0.34f, 0.35f, 0.39f);

        hatch();
        panels(yaw);
        antennas(x, y, z);
        legs(x, y, z, yaw);
    }

    
    private void shell(float x, float y, float z) {
        float cyH = y + HOLE_T * H, carve = R_HOLE + 0.15f;
        float px = fz0, pz = -fx0;
        float[] pxs = new float[(RINGS + 1) * SEGS], pys = new float[(RINGS + 1) * SEGS], pzs = new float[(RINGS + 1) * SEGS];
        for (int i = 0; i <= RINGS; i++) {
            float t = i / (float) RINGS;
            float r = ovoidRadius(R, t);
            for (int j = 0; j < SEGS; j++) {
                float a = (float) (j * 6.2831853 / SEGS);
                pxs[i * SEGS + j] = x + (float) Math.cos(a) * r;
                pys[i * SEGS + j] = y + t * H;
                pzs[i * SEGS + j] = z + (float) Math.sin(a) * r;
            }
        }
        for (int i = 0; i < RINGS; i++) {
            for (int j = 0; j < SEGS; j++) {
                int jn = (j + 1) % SEGS;
                int a = i * SEGS + j, b = i * SEGS + jn, c = (i + 1) * SEGS + jn, d = (i + 1) * SEGS + j;
                float mx = (pxs[a] + pxs[b] + pxs[c] + pxs[d]) * 0.25f;
                float my = (pys[a] + pys[b] + pys[c] + pys[d]) * 0.25f;
                float mz = (pzs[a] + pzs[b] + pzs[c] + pzs[d]) * 0.25f;
                float rx = mx - x, rz = mz - z;
                
                float dotF = rx * fx0 + rz * fz0, lat = rx * px + rz * pz;
                if (dotF > 0f && Math.hypot(lat, my - cyH) < carve) continue;
                float nl = (float) Math.sqrt(rx * rx + rz * rz);
                float nx = rx, nz = rz;
                if (nl > 1e-6f) { nx /= nl; nz /= nl; }
                float tm = (my - y) / H;
                float sh = 0.72f + 0.28f * tm;
                float pv = 0.93f + 0.14f * MeshBuf.rnd((i / 3) * 16 + (j / 4), 5);
                float cr = 0.55f, cg = 0.57f, cb = 0.62f;
                if (i == 13) { cr = 0.78f; cg = 0.34f; cb = 0.10f; }
                float burn = Math.max(0f, 1f - tm * 2.2f) * 0.55f;
                if (MeshBuf.rnd(j, 9) > 0.6f) burn += 0.15f * Math.max(0f, 1f - tm);
                burn = Math.min(0.8f, burn + 0.05f * MeshBuf.rnd(i * 31 + j, 3));
                float k = sh * pv;
                mb.quad(pxs[a], pys[a], pzs[a], pxs[b], pys[b], pzs[b], pxs[c], pys[c], pzs[c], pxs[d], pys[d], pzs[d],
                        nx, 0f, nz,
                        (cr * (1f - burn) + SOOT[0] * burn) * k,
                        (cg * (1f - burn) + SOOT[1] * burn) * k,
                        (cb * (1f - burn) + SOOT[2] * burn) * k, false);
            }
        }
    }

    
    private void ringBand(float x, float y, float z, float t, float halfH, float cr, float cg, float cb) {
        float r = ovoidRadius(R, t) * 1.03f;
        float cy = y + t * H;
        float cyH = y + HOLE_T * H, px = fz0, pz = -fx0;
        float rIn = ovoidRadius(R, t) * 0.98f;
        for (int i = 0; i < SEGS; i++) {
            float a0 = (float) (i * 6.2831853 / SEGS);
            float a1 = (float) ((i + 1) * 6.2831853 / SEGS);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float cxm = (c0 + c1) * 0.5f, szm = (s0 + s1) * 0.5f;
            float dotF = cxm * fx0 + szm * fz0, lat = (cxm * px + szm * pz) * r;
            if (dotF > 0f && Math.hypot(lat, cy - cyH) < R_HOLE + 0.34f) continue;
            float x0 = x + c0 * r, z0 = z + s0 * r;
            float x1 = x + c1 * r, z1 = z + s1 * r;
            mb.quad(x0, cy - halfH, z0, x1, cy - halfH, z1, x1, cy + halfH, z1, x0, cy + halfH, z0,
                    cxm, 0f, szm, cr, cg, cb, false);
            float x0i = x + c0 * rIn, z0i = z + s0 * rIn;
            float x1i = x + c1 * rIn, z1i = z + s1 * rIn;
            mb.quad(x0i, cy + halfH, z0i, x0, cy + halfH, z0, x1, cy + halfH, z1, x1i, cy + halfH, z1i,
                    0f, 1f, 0f, cr * 1.15f, cg * 1.15f, cb * 1.15f, false);
        }
    }

    
    private void hatch() {
        final int N = 32;
        float cyH = cy0 + HOLE_T * H;
        float px = fz0, pz = -fx0;
        float[] rho = {R_HOLE, R_HOLE + 0.06f, R_HOLE + 0.17f, R_HOLE + 0.30f};
        float[] off = {0.045f, 0.045f, 0.026f, 0.012f};
        float[][][] P = new float[4][N + 1][3];
        float[][] rim = new float[N + 1][3], skirt = new float[N + 1][3];
        float[][] blA = new float[N + 1][3], blB = new float[N + 1][3];
        float[] ca = new float[N + 1], sa = new float[N + 1];
        for (int k = 0; k <= N; k++) {
            float a = (float) (k * 6.2831853 / N);
            ca[k] = (float) Math.cos(a); sa[k] = (float) Math.sin(a);
            for (int m = 0; m < 4; m++) surf(rho[m] * ca[k], cyH + rho[m] * sa[k], off[m], P[m][k]);
            surf(R_HOLE * ca[k], cyH + R_HOLE * sa[k], 0f, rim[k]);
            surf(rho[3] * ca[k], cyH + rho[3] * sa[k], -0.03f, skirt[k]);
            surf((R_HOLE + 0.006f) * ca[k], cyH + (R_HOLE + 0.006f) * sa[k], 0.050f, blA[k]);
            surf((R_HOLE + 0.054f) * ca[k], cyH + (R_HOLE + 0.054f) * sa[k], 0.050f, blB[k]);
        }
        float[][] cols = {METAL_L, {0.35f, 0.37f, 0.41f}, METAL_M};
        for (int k = 0; k < N; k++) {
            float cm = 0.5f * (ca[k] + ca[k + 1]), sm = 0.5f * (sa[k] + sa[k + 1]);
            
            float ox = cm * px, oy = sm, oz = cm * pz;
            
            for (int m = 0; m < 3; m++) {
                float[] c = cols[m];
                float rx = (P[m][k][0] + P[m + 1][k + 1][0]) * 0.5f - cx0, rz = (P[m][k][2] + P[m + 1][k + 1][2]) * 0.5f - cz0;
                float rl = (float) Math.sqrt(rx * rx + rz * rz);
                mb.quad(P[m][k][0], P[m][k][1], P[m][k][2], P[m][k + 1][0], P[m][k + 1][1], P[m][k + 1][2],
                        P[m + 1][k + 1][0], P[m + 1][k + 1][1], P[m + 1][k + 1][2], P[m + 1][k][0], P[m + 1][k][1], P[m + 1][k][2],
                        rx / rl, 0.15f, rz / rl, c[0], c[1], c[2], false);
            }
            
            mb.quad(rim[k][0], rim[k][1], rim[k][2], rim[k + 1][0], rim[k + 1][1], rim[k + 1][2],
                    P[0][k + 1][0], P[0][k + 1][1], P[0][k + 1][2], P[0][k][0], P[0][k][1], P[0][k][2],
                    -ox, -oy, -oz, 0.22f, 0.23f, 0.26f, false);
            
            mb.quad(P[3][k][0], P[3][k][1], P[3][k][2], P[3][k + 1][0], P[3][k + 1][1], P[3][k + 1][2],
                    skirt[k + 1][0], skirt[k + 1][1], skirt[k + 1][2], skirt[k][0], skirt[k][1], skirt[k][2],
                    ox, oy, oz, 0.20f, 0.21f, 0.24f, false);
            
            float bx = (blA[k][0] + blB[k + 1][0]) * 0.5f - cx0, bz = (blA[k][2] + blB[k + 1][2]) * 0.5f - cz0;
            float bl = (float) Math.sqrt(bx * bx + bz * bz);
            mb.quad(blA[k][0], blA[k][1], blA[k][2], blB[k][0], blB[k][1], blB[k][2],
                    blB[k + 1][0], blB[k + 1][1], blB[k + 1][2], blA[k + 1][0], blA[k + 1][1], blA[k + 1][2],
                    bx / bl, 0.15f, bz / bl, BLUE[0], BLUE[1], BLUE[2], true);
        }

        
        float depth = 0.38f;
        float[][] mid = new float[N + 1][3], back = new float[N + 1][3];
        for (int k = 0; k <= N; k++) {
            mid[k][0] = rim[k][0] - fx0 * depth * 0.5f; mid[k][1] = rim[k][1]; mid[k][2] = rim[k][2] - fz0 * depth * 0.5f;
            back[k][0] = rim[k][0] - fx0 * depth;       back[k][1] = rim[k][1]; back[k][2] = rim[k][2] - fz0 * depth;
        }
        for (int k = 0; k < N; k++) {
            float cm = 0.5f * (ca[k] + ca[k + 1]), sm = 0.5f * (sa[k] + sa[k + 1]);
            float ix = -cm * px, iy = -sm, iz = -cm * pz;
            mb.quad(rim[k][0], rim[k][1], rim[k][2], rim[k + 1][0], rim[k + 1][1], rim[k + 1][2],
                    mid[k + 1][0], mid[k + 1][1], mid[k + 1][2], mid[k][0], mid[k][1], mid[k][2],
                    ix, iy, iz, 0.19f, 0.20f, 0.23f, false);
            mb.quad(mid[k][0], mid[k][1], mid[k][2], mid[k + 1][0], mid[k + 1][1], mid[k + 1][2],
                    back[k + 1][0], back[k + 1][1], back[k + 1][2], back[k][0], back[k][1], back[k][2],
                    ix, iy, iz, 0.10f, 0.11f, 0.13f, false);
        }
        float[] cen = new float[3];
        surf(0f, cyH, 0f, cen);
        float bcx = cen[0] - fx0 * depth, bcz = cen[2] - fz0 * depth;
        for (int k = 0; k < N; k++) {
            mb.tri(bcx, cyH, bcz, back[k][0], back[k][1], back[k][2], back[k + 1][0], back[k + 1][1], back[k + 1][2],
                   fx0, 0f, fz0, 0.05f, 0.06f, 0.08f, false);
        }
        
        float yb = -yawBox();
        float sx = bcx + fx0 * 0.05f, sz = bcz + fz0 * 0.05f;
        mb.box(sx, cyH - 0.06f, sz, 0.22f, 0.30f, 0.04f, yb, 0.11f, 0.12f, 0.14f, false);
        mb.box(sx + fx0 * 0.01f, cyH + 0.34f, sz + fz0 * 0.01f, 0.12f, 0.10f, 0.05f, yb, 0.11f, 0.12f, 0.14f, false);
        float[][] lc = {{0.95f, 0.15f, 0.10f}, {0.95f, 0.60f, 0.10f}, {0.30f, 0.70f, 1.00f}};
        for (int i = 0; i < 3; i++) {
            float lat = -0.30f + i * 0.30f;
            mb.box(bcx + fx0 * 0.012f + px * lat, cyH - 0.34f, bcz + fz0 * 0.012f + pz * lat, 0.025f, 0.015f, 0.01f, yb,
                   lc[i][0], lc[i][1], lc[i][2], true);
        }
        
        for (int i = 0; i < 8; i++) {
            float a = (float) (i * 0.7853982 + 0.3927);
            float rb = R_HOLE + 0.14f;
            float[] q = new float[3];
            surf(rb * (float) Math.cos(a), cyH + rb * (float) Math.sin(a), 0.036f, q);
            mb.box(q[0], q[1], q[2], 0.02f, 0.02f, 0.02f, yb, 0.52f, 0.54f, 0.58f, false);
        }
    }

    
    private float yawBox() { return (float) Math.atan2(fx0, fz0); }

    
    private void panels(float yaw) {
        
        float yw = yaw + 2.4f;
        float save0 = fx0, save1 = fz0;
        fx0 = (float) Math.sin(yw); fz0 = (float) Math.cos(yw);
        float h = cy0 + 1.30f;
        patch(-0.23f, 0.23f, h - 0.20f, h + 0.20f, 0.014f, 0.18f, 0.19f, 0.22f);
        patch(-0.20f, 0.20f, h - 0.17f, h + 0.17f, 0.020f, 0.40f, 0.41f, 0.45f);
        patch(-0.09f, 0.09f, h - 0.02f, h + 0.02f, 0.028f, 0.70f, 0.70f, 0.74f);
        
        yw = yaw + 3.1416f;
        fx0 = (float) Math.sin(yw); fz0 = (float) Math.cos(yw);
        patch(-0.26f, 0.26f, cy0 + 0.98f, cy0 + 1.50f, 0.014f, 0.17f, 0.18f, 0.20f);
        for (int k = 0; k < 5; k++) {
            float hh = cy0 + 1.04f + k * 0.10f;
            patch(-0.22f, 0.22f, hh - 0.025f, hh + 0.025f, 0.021f, 0.05f, 0.05f, 0.06f);
        }
        fx0 = save0; fz0 = save1;
    }

    
    private void patch(float lat0, float lat1, float h0, float h1, float off, float r, float g, float b) {
        float[] a = new float[3], bb = new float[3], c = new float[3], d = new float[3];
        surf(lat0, h0, off, a); surf(lat1, h0, off, bb); surf(lat1, h1, off, c); surf(lat0, h1, off, d);
        float mx = (a[0] + c[0]) * 0.5f - cx0, mz = (a[2] + c[2]) * 0.5f - cz0;
        float ml = (float) Math.sqrt(mx * mx + mz * mz);
        mb.quad(a[0], a[1], a[2], bb[0], bb[1], bb[2], c[0], c[1], c[2], d[0], d[1], d[2],
                mx / ml, 0f, mz / ml, r, g, b, false);
    }

    
    private void antennas(float x, float y, float z) {
        float px = fz0, pz = -fx0;
        pr.begin(0f, 0f, 0f, 0f, 1f);
        for (int i = 0; i < 2; i++) {
            float s = (i == 0) ? -1f : 1f;
            float bx = x + px * 0.14f * s, bz = z + pz * 0.14f * s;
            float tx = x + px * 0.26f * s, tz = z + pz * 0.26f * s;
            pr.limb(bx, y + H - 0.06f, bz, tx, y + H + 0.55f, tz, 0.024f, 0.012f, 6, true, METAL_M);
            mb.blob(tx, y + H + 0.57f, tz, 0.040f, 0.040f, 0.040f, 0.10f, 0, 41 + i, 0.95f, 0.25f, 0.20f, 0.8f, 1f, true);
        }
        pr.limb(x, y + H - 0.04f, z, x, y + H + 0.12f, z, 0.065f, 0.045f, 8, true, METAL_L);
        mb.blob(x, y + H + 0.15f, z, 0.040f, 0.030f, 0.040f, 0.08f, 0, 45, 0.95f, 0.65f, 0.15f, 0.8f, 1f, true);
    }

    
    private void legs(float x, float y, float z, float yaw) {
        pr.begin(0f, 0f, 0f, 0f, 1f);
        for (int i = 0; i < 3; i++) {
            float a = yaw + 1.0472f + i * 2.0944f;
            float dx = (float) Math.sin(a), dz = (float) Math.cos(a);
            float ax = x + dx * 0.80f, ay = y + 0.46f, az = z + dz * 0.80f;       
            float fx = x + dx * 1.32f, fy = y + 0.05f, fz = z + dz * 1.32f;       
            pr.limb(ax, ay, az, fx, fy, fz, 0.050f, 0.036f, 6, true, METAL_M);
            float cx = ax + (fx - ax) * 0.62f, cy = ay + (fy - ay) * 0.62f, cz = az + (fz - az) * 0.62f;
            pr.limb(x + dx * 0.83f, y + 0.16f, z + dz * 0.83f, cx, cy, cz, 0.026f, 0.022f, 6, true, METAL_D);
            mb.box(ax, ay, az, 0.065f, 0.065f, 0.065f, a, 0.38f, 0.39f, 0.43f, false);
            pr.ellipsoid(fx, fy - 0.01f, fz, 0.17f, 0.035f, 0.17f, 8, 4, METAL_D);
        }
    }

    
    
    
    private float dox, doy, doz, dux, duy, duz, dvx, dvy, dvz, dnx, dny, dnz;
    private static final int DN = 28;

    private void dp(float a, float b, float c, float[] o) {
        o[0] = dox + dux * a + dvx * b + dnx * c;
        o[1] = doy + duy * a + dvy * b + dny * c;
        o[2] = doz + duz * a + dvz * b + dnz * c;
    }

    
    private void dflat(float r0, float r1, float c, float[] col, boolean em, float sign) {
        float[] a = new float[3], b = new float[3], cc = new float[3], d = new float[3];
        for (int i = 0; i < DN; i++) {
            float a0 = (float) (i * 6.2831853 / DN), a1 = (float) ((i + 1) * 6.2831853 / DN);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            dp(r0 * c0, r0 * s0, c, a); dp(r0 * c1, r0 * s1, c, b); dp(r1 * c1, r1 * s1, c, cc); dp(r1 * c0, r1 * s0, c, d);
            mb.quad(a[0], a[1], a[2], b[0], b[1], b[2], cc[0], cc[1], cc[2], d[0], d[1], d[2],
                    dnx * sign, dny * sign, dnz * sign, col[0], col[1], col[2], em);
        }
    }

    
    private void dwall(float r, float c0, float c1, float[] col, float sign) {
        float[] a = new float[3], b = new float[3], cc = new float[3], d = new float[3];
        for (int i = 0; i < DN; i++) {
            float a0 = (float) (i * 6.2831853 / DN), a1 = (float) ((i + 1) * 6.2831853 / DN);
            float am = (a0 + a1) * 0.5f;
            float c0c = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1c = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            dp(r * c0c, r * s0, c0, a); dp(r * c1c, r * s1, c0, b); dp(r * c1c, r * s1, c1, cc); dp(r * c0c, r * s0, c1, d);
            float cm = (float) Math.cos(am), sm = (float) Math.sin(am);
            float nx = (dux * cm + dvx * sm) * sign, ny = (duy * cm + dvy * sm) * sign, nz = (duz * cm + dvz * sm) * sign;
            mb.quad(a[0], a[1], a[2], b[0], b[1], b[2], cc[0], cc[1], cc[2], d[0], d[1], d[2],
                    nx, ny, nz, col[0], col[1], col[2], false);
        }
    }

    
    private void ddisc(float r, float c, float[] col, float sign) {
        float[] cen = new float[3], a = new float[3], b = new float[3];
        dp(0f, 0f, c, cen);
        for (int i = 0; i < DN; i++) {
            float a0 = (float) (i * 6.2831853 / DN), a1 = (float) ((i + 1) * 6.2831853 / DN);
            dp(r * (float) Math.cos(a0), r * (float) Math.sin(a0), c, a);
            dp(r * (float) Math.cos(a1), r * (float) Math.sin(a1), c, b);
            mb.tri(cen[0], cen[1], cen[2], a[0], a[1], a[2], b[0], b[1], b[2],
                   dnx * sign, dny * sign, dnz * sign, col[0], col[1], col[2], false);
        }
    }

    
    private void drect(float a0, float b0, float a1, float b1, float c, float[] col) {
        float[] p = new float[3], q = new float[3], r = new float[3], s = new float[3];
        dp(a0, b0, c, p); dp(a1, b0, c, q); dp(a1, b1, c, r); dp(a0, b1, c, s);
        mb.quad(p[0], p[1], p[2], q[0], q[1], q[2], r[0], r[1], r[2], s[0], s[1], s[2],
                dnx, dny, dnz, col[0], col[1], col[2], false);
    }

    

    public void drawDoor(float x, float y, float z, float yaw, float spin, float tilt, boolean landed) {
        float nx, ny, nz;
        if (landed) { nx = 0f; ny = 1f; nz = 0f; }
        else {
            float ct = (float) Math.cos(tilt), st = (float) Math.sin(tilt);
            nx = (float) Math.sin(yaw) * st;
            ny = ct;
            nz = (float) Math.cos(yaw) * st;
        }
        float ux, uy, uz;
        if (Math.abs(ny) > 0.9f) { ux = 1f; uy = 0f; uz = 0f; }
        else { ux = 0f; uy = 1f; uz = 0f; }
        float dot = ux * nx + uy * ny + uz * nz;
        ux -= nx * dot; uy -= ny * dot; uz -= nz * dot;
        float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        if (ul > 1e-6f) { ux /= ul; uy /= ul; uz /= ul; }
        float vx = ny * uz - nz * uy, vy = nz * ux - nx * uz, vz = nx * uy - ny * ux;
        float cs = (float) Math.cos(spin), sn = (float) Math.sin(spin);
        dux = ux * cs + vx * sn; duy = uy * cs + vy * sn; duz = uz * cs + vz * sn;
        dvx = -ux * sn + vx * cs; dvy = -uy * sn + vy * cs; dvz = -uz * sn + vz * cs;
        dnx = nx; dny = ny; dnz = nz;
        dox = x; doy = y; doz = z;

        float halfT = 0.06f;
        
        dwall(0.55f, -halfT, halfT, new float[]{0.35f, 0.37f, 0.40f}, 1f);
        dflat(0.46f, 0.55f, halfT, new float[]{0.58f, 0.60f, 0.65f}, false, 1f);
        
        dwall(0.46f, 0.035f, halfT, new float[]{0.22f, 0.23f, 0.26f}, -1f);
        ddisc(0.46f, 0.035f, new float[]{0.42f, 0.44f, 0.48f}, 1f);
        
        dflat(0.385f, 0.440f, 0.0365f, BLUE, true, 1f);
        
        dwall(0.17f, 0.035f, 0.052f, new float[]{0.28f, 0.30f, 0.34f}, 1f);
        dflat(0.12f, 0.17f, 0.052f, new float[]{0.30f, 0.32f, 0.36f}, false, 1f);
        ddisc(0.12f, 0.048f, new float[]{0.05f, 0.07f, 0.10f}, 1f);
        drect(-0.07f, 0.02f, -0.02f, 0.06f, 0.0485f, new float[]{0.20f, 0.28f, 0.40f});
        
        drect(-0.15f, -0.31f, 0.15f, -0.25f, 0.050f, new float[]{0.60f, 0.62f, 0.66f});
        drect(-0.15f, -0.31f, -0.12f, -0.25f, 0.042f, new float[]{0.25f, 0.26f, 0.29f});
        drect( 0.12f, -0.31f,  0.15f, -0.25f, 0.042f, new float[]{0.25f, 0.26f, 0.29f});
        
        for (int i = 0; i < 8; i++) {
            float a = (float) (i * 0.7853982);
            float ca = 0.505f * (float) Math.cos(a), sa = 0.505f * (float) Math.sin(a);
            drect(ca - 0.018f, sa - 0.018f, ca + 0.018f, sa + 0.018f, halfT + 0.003f, new float[]{0.25f, 0.26f, 0.29f});
        }
        
        ddisc(0.55f, -halfT, new float[]{0.42f, 0.44f, 0.48f}, -1f);
    }
}
