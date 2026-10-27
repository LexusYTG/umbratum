package com.lexus.umbratum.models.entitys;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.models.Skin;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.mundo.Ground;
import java.util.ArrayList;
import java.util.Random;
import com.lexus.umbratum.entitys.passive.Deer;
import com.lexus.umbratum.entitys.passive.Deer.D;
import static com.lexus.umbratum.entitys.passive.Deer.*;

/**
 * Ciervo de Umbratum: pastor anfibio de patas largas.
 *
 *  - Piel lisa verde-azulada y siempre humeda; vientre claro.
 *  - Saco de gas dorsal: una vejiga palida que se hincha y deshincha con la respiracion (flota en la bruma, le da
 *    ese porte ligero) con venas y nodulos luminosos.
 *  - Aletas laterales de membrana que se abren al alertarse o huir.
 *  - Cuello largo en S, cabeza pequena con pico, ojos grandes y oscuros, branquias-frondas tras la cabeza
 *    (los machos adultos llevan ademas una cresta en abanico con puntas luminosas).
 *  - Patas largas y finas con pies palmeados para el barro; cola ondulante con aleta.
 *
 * Esqueleto y animaciones intactos; solo cambia la geometria.
 */
public final class DeerModel {
    public final MeshBuf mb;
    private final Skin S;
    public DeerModel(MeshBuf mb) { this.mb = mb; this.S = new Skin(mb); }

    // ---------------------------------------------------------------- paleta
    static final float[] SKIN     = {0.16f, 0.36f, 0.40f};
    static final float[] SKIN_DK  = {0.09f, 0.22f, 0.27f};
    static final float[] BELLY    = {0.50f, 0.68f, 0.60f};
    static final float[] SAC      = {0.66f, 0.86f, 0.80f};
    static final float[] SAC_SIDE = {0.54f, 0.78f, 0.74f};
    static final float[] SAC_VEIN = {0.30f, 0.54f, 0.56f};
    static final float[] FIN      = {0.20f, 0.50f, 0.48f};
    static final float[] FIN_EDGE = {0.52f, 0.88f, 0.72f};
    static final float[] FRILL    = {0.46f, 0.82f, 0.64f};
    static final float[] GLOW     = {0.35f, 1.00f, 0.75f};
    static final float[] EYE      = {0.85f, 1.00f, 0.72f};
    static final float[] EYE_DK   = {0.03f, 0.08f, 0.08f};
    static final float[] BEAK     = {0.26f, 0.24f, 0.19f};
    static final float[] PAD      = {0.10f, 0.15f, 0.13f};
    static final float[] FLUID    = {0.08f, 0.30f, 0.24f};
    static final float[] LIMP     = {0.34f, 0.42f, 0.40f};

    private int lod;
    private final float[] tmp = new float[3];
    private int sgm(int s) { return lod == 0 ? s : (lod == 1 ? Math.max(4, s - 2) : Math.max(4, s - 3)); }

    // ---------------------------------------------------------------- construccion

    public void build(java.util.List<Deer.D> list, float px, float py, float pz) {
        mb.clear();
        for (D d : list) {
            float rx = World.wrapD(d.x - px);
            float ry = d.y - py;
            float rz = World.wrapD(d.z - pz);
            float d2 = rx * rx + rz * rz;
            if (d2 > DRAW_DIST2) continue;
            if (!MeshBuf.sphereVisible(rx, ry + 1f, rz, 3.2f)) continue;   // fuera del frustum
            lod = d2 > 48f * 48f ? 2 : (d2 > 24f * 24f ? 1 : 0);
            float m = Math.max(0f, Math.min(1f, d.maturity));
            if (d.dead) {
                drawCorpse(d, rx, ry, rz, d.yaw, 0.42f + 0.40f * m, d.deadT);
                continue;
            }
            S.begin(rx, ry, rz, d.yaw, 0.42f + 0.40f * m);
            S.salt = d.seed;
            d.bodyBob = (float) Math.sin(d.walkPhase * 2f) * 0.022f * d.moveAmt;
            float br = 1f + 0.05f * (float) Math.sin(d.breathe * 1.6f);
            drawBody(d, br);
            if (m < 0.6f && lod < 2) drawSpots(d);
            drawFins(d);
            drawTail(d);
            drawNeckHead(d, m);
            float stride = 0.30f * d.moveAmt * (d.state == FLEE ? 1.7f : 1f);
            float phA = d.walkPhase;
            float phB = d.walkPhase + (float) Math.PI;
            drawFrontLeg(d, true,  phA, stride);
            drawFrontLeg(d, false, phB, stride);
            drawBackLeg(d, true,  phB, stride);
            drawBackLeg(d, false, phA, stride);
        }
    }

    // ---------------------------------------------------------------- cuerpo

    private void torso(float y, float br, float deflate) {
        S.jitter = 0.06f;
        S.pathBegin();
        S.pt(0f, 0.98f + y, -0.80f, 0.075f, 0.075f);
        S.pt(0f, 0.99f + y, -0.58f, 0.135f, 0.135f);
        S.pt(0f, 0.96f + y, -0.28f, 0.150f, 0.150f);
        S.pt(0f, 0.95f + y,  0.02f, 0.155f, 0.155f);
        S.pt(0f, 0.97f + y,  0.34f, 0.180f * br, 0.185f * br);
        S.pt(0f, 1.01f + y,  0.58f, 0.130f, 0.140f);
        S.pt(0f, 1.06f + y,  0.72f, 0.075f, 0.080f);
        S.tubeEnd(sgm(10), 0f, 1f, 0f, SKIN, BELLY, null, 0f, 2, 1);
        S.jitter = 0.05f;
    }

    private void drawBody(D d, float br) {
        float y = d.bodyBob;
        torso(y, br, 0f);

        // saco de gas dorsal
        S.jitter = 0.03f;
        S.pathBegin();
        S.pt(0f, 1.15f + y, -0.50f, 0.060f, 0.060f);
        S.pt(0f, 1.18f + y, -0.32f, 0.150f * br, 0.150f * br);
        S.pt(0f, 1.22f + y, -0.05f, 0.215f * br, 0.200f * br);
        S.pt(0f, 1.21f + y,  0.22f, 0.195f * br, 0.180f * br);
        S.pt(0f, 1.16f + y,  0.44f, 0.100f * br, 0.090f * br);
        S.tubeEnd(sgm(10), 0f, 1f, 0f, SAC, SAC_SIDE, null, 0f, 2, 2);
        S.jitter = 0.05f;

        if (lod < 2) {
            // venas en arco sobre el saco y nodulos luminosos
            int veins = lod == 0 ? 5 : 3;
            for (int k = 0; k < veins; k++) {
                float z = -0.30f + k * (lod == 0 ? 0.16f : 0.28f);
                float rr = 0.20f * br - 0.01f * Math.abs(k - 2);
                float cy = 1.21f + y;
                for (int sd = -1; sd <= 1; sd += 2) {
                    S.sheetBegin();
                    for (int j = 0; j <= 4; j++) {
                        float th = 0.15f + j * 0.30f;
                        float zz = z - th * 0.04f;
                        float rad = 1.012f;
                        S.sp(sd * rr * (float) Math.sin(th) * rad, cy + rr * 0.92f * (float) Math.cos(th) * rad, zz - 0.007f,
                             sd * rr * (float) Math.sin(th) * rad, cy + rr * 0.92f * (float) Math.cos(th) * rad, zz + 0.007f);
                    }
                    S.sheetEnd(SAC_VEIN, SAC_VEIN);
                }
            }
            S.glow = true;
            float pulse = 0.75f + 0.25f * (float) Math.sin(d.breathe * 1.6f);
            tmp[0] = GLOW[0] * pulse; tmp[1] = GLOW[1] * pulse; tmp[2] = GLOW[2] * pulse;
            S.gem(0f, 1.21f + y + 0.200f * br + 0.012f, -0.32f, 0.020f, tmp);
            S.gem(0f, 1.22f + y + 0.205f * br + 0.012f, -0.05f, 0.024f, tmp);
            S.gem(0f, 1.21f + y + 0.185f * br + 0.012f, 0.22f, 0.020f, tmp);
            S.glow = false;
        }
    }

    private void drawFins(D d) {
        if (lod == 2) return;
        float y = d.bodyBob;
        float flare = d.state == FLEE ? 0.30f : (d.state == ALERT ? 0.12f : 0f);
        float flap = (float) Math.sin(d.breathe * 2.2f + d.seed) * 0.06f
                   + (float) Math.sin(d.walkPhase * 2f) * 0.05f * d.moveAmt;
        for (int sd = -1; sd <= 1; sd += 2) {
            // borde de ataque (b1->t1) y de salida (b2->t2) con curvatura de membrana
            float b1x = sd * 0.16f, b1y = 1.10f + y, b1z = 0.32f;
            float b2x = sd * 0.15f, b2y = 1.06f + y, b2z = -0.32f;
            float t1x = sd * (0.66f + flare), t1y = 1.12f + y + flap + flare * 0.3f, t1z = 0.04f;
            float t2x = sd * (0.54f + flare), t2y = 1.00f + y + flap * 1.4f, t2z = -0.50f;
            int cols = lod == 0 ? 5 : 3;
            S.sheetBegin();
            for (int i = 0; i <= cols; i++) {
                float t = i / (float) cols;
                // raiz a lo largo del cuerpo
                float ax = b1x + (b2x - b1x) * t, ay = b1y + (b2y - b1y) * t, az = b1z + (b2z - b1z) * t;
                // borde libre: curva festoneada
                float bx = t1x + (t2x - t1x) * t, by = t1y + (t2y - t1y) * t + (float) Math.sin(t * Math.PI) * 0.03f,
                      bz = t1z + (t2z - t1z) * t;
                float sag = (float) Math.sin(t * Math.PI) * -0.05f;
                S.sp(ax, ay, az, bx, by + sag, bz);
            }
            S.sheetEnd(FIN, FRILL);
            // costillas de la aleta
            if (lod == 0) {
                for (int i = 0; i <= 2; i++) {
                    float t = i / 2f;
                    float ax = b1x + (b2x - b1x) * t, ay = b1y + (b2y - b1y) * t, az = b1z + (b2z - b1z) * t;
                    float bx = t1x + (t2x - t1x) * t, by = t1y + (t2y - t1y) * t, bz = t1z + (t2z - t1z) * t;
                    S.cone(ax, ay + 0.01f, az, bx, by + 0.01f, bz, 0.012f, 3, FIN_EDGE, FIN_EDGE);
                }
            }
        }
    }

    private void drawSpots(D d) {
        float[] zs = {-0.40f, -0.22f, -0.04f, 0.14f, 0.32f, 0.50f};
        S.glow = true;
        for (int i = 0; i < zs.length; i++) {
            float z = zs[i];
            for (int sd = -1; sd <= 1; sd += 2) {
                S.gem(sd * (0.16f + 0.01f * (i % 2)), 0.98f + d.bodyBob + 0.03f * (i % 2), z, 0.013f, GLOW);
            }
        }
        S.glow = false;
    }

    private void drawTail(D d) {
        float yb = d.bodyBob;
        float up = d.state == FLEE ? 0.05f : 0f;
        float x = 0f, y = 0.98f + yb, z = -0.78f;
        S.pathBegin();
        S.pt(x, y, z, 0.060f, 0.058f);
        for (int i = 0; i < 5; i++) {
            float wave = (float) Math.sin(d.breathe * 1.3f - i * 0.9f) * 0.05f * (i + 1)
                       + (float) Math.sin(d.walkPhase - i * 0.7f) * 0.04f * d.moveAmt * (i + 1);
            x = x + wave * 0.5f;
            y = y - 0.01f + up;
            z = z - 0.16f;
            float r = Math.max(0.012f, 0.052f - 0.0085f * (i + 1));
            S.pt(x, y, z, r, r * 0.9f);
        }
        S.tubeEnd(sgm(7), 0f, 1f, 0f, SKIN, SKIN_DK, FRILL, 1f, 0, 2);
        S.blade(x - 0.13f, y, z + 0.04f, x + 0.13f, y, z + 0.04f, x, y + 0.01f, z - 0.32f, FIN, FIN, FRILL);
        S.blade(x, y - 0.10f, z + 0.04f, x, y + 0.15f, z + 0.04f, x, y + 0.02f, z - 0.27f, FIN, FIN, FRILL);
        S.glow = true;
        S.gem(x, y + 0.01f, z - 0.31f, 0.017f, GLOW);
        S.glow = false;
    }

    // ---------------------------------------------------------------- cuello y cabeza

    private float hX, hY, hZ, hAng;

    private void drawNeckHead(D d, float m) {
        float y = d.bodyBob;
        float np = d.neckPitch;
        float px = 0f, py = 1.08f + y, pz = 0.58f;
        float base = (np > 0f ? np * 1.0f : np * 1.8f) + 0.45f;
        float segLen = 0.17f;
        float[] rad = {0.105f, 0.082f, 0.068f, 0.058f, 0.050f};
        float ang = base;
        S.pathBegin();
        S.pt(0f, 1.02f + y, 0.46f, 0.14f, 0.15f);
        S.pt(px, py, pz, rad[0], rad[0]);
        for (int i = 0; i < 4; i++) {
            ang = base + (1.2f - i * 0.9f) * 0.22f;
            float yawN = d.headYaw * 0.35f * (i + 1) / 4f
                       + (float) Math.sin(d.breathe * 0.9f + i * 0.8f) * 0.04f;
            float cs = (float) Math.cos(ang), sn = (float) Math.sin(ang);
            px = px + (float) Math.sin(yawN) * cs * segLen;
            py = py + sn * segLen;
            pz = pz + (float) Math.cos(yawN) * cs * segLen;
            S.pt(px, py, pz, rad[i + 1], rad[i + 1] * 0.95f);
        }
        S.jitter = 0.06f;
        S.tubeEnd(sgm(9), 0f, 1f, 0f, SKIN, BELLY, null, 0f, 0, 0);
        S.jitter = 0.05f;
        d._headBaseX = px; d._headBaseY = py; d._headBaseZ = pz;
        d._ang = ang;
        drawHead(d, m);
    }

    private void drawHead(D d, float m) {
        float hx = d._headBaseX, hy = d._headBaseY, hz = d._headBaseZ;
        float hyaw = d.headYaw;
        float ph = d._ang - 0.65f + d.headPitch;
        if (ph < -1.45f) ph = -1.45f;
        float cp = (float) Math.cos(ph), sp = (float) Math.sin(ph);
        float sY = (float) Math.sin(hyaw), cY = (float) Math.cos(hyaw);
        float fx = sY * cp, fy = sp, fz = cY * cp;
        float ux = -sY * sp, uy = cp, uz = -cY * sp;
        float sdx = cY, sdy = 0f, sdz = -sY;

        // craneo
        S.jitter = 0.06f;
        S.ball(hx + fx * 0.04f, hy + fy * 0.04f, hz + fz * 0.04f, fx, fy, fz, ux, uy, uz,
               0.125f, 0.082f, 0.082f, sgm(9), lod == 0 ? 6 : 4, SKIN, BELLY);
        // hocico/pico
        S.pathBegin();
        S.pt(hx + fx * 0.10f, hy + fy * 0.10f - 0.005f, hz + fz * 0.10f, 0.056f, 0.044f);
        S.pt(hx + fx * 0.20f - ux * 0.01f, hy + fy * 0.20f - uy * 0.01f - 0.005f, hz + fz * 0.20f - uz * 0.01f, 0.040f, 0.032f);
        S.pt(hx + fx * 0.30f - ux * 0.015f, hy + fy * 0.30f - uy * 0.015f, hz + fz * 0.30f - uz * 0.015f, 0.018f, 0.020f);
        S.tubeEnd(sgm(7), ux, uy, uz, BEAK, SKIN_DK, null, 0f, 0, 2);
        S.jitter = 0.05f;

        // ojos grandes y oscuros con brillo
        boolean stare = d.state == ALERT || d.state == FLEE;
        for (int sd = -1; sd <= 1; sd += 2) {
            float ex = hx + fx * 0.07f + ux * 0.030f + sdx * sd * 0.070f;
            float ey = hy + fy * 0.07f + uy * 0.030f + sdy * sd * 0.070f;
            float ez = hz + fz * 0.07f + uz * 0.030f + sdz * sd * 0.070f;
            S.ball(ex, ey, ez, fx, fy, fz, ux, uy, uz, 0.034f, 0.040f, 0.026f, sgm(7), 4, EYE_DK, EYE_DK);
            S.glow = true;
            float r = stare ? 0.026f : 0.017f;
            float[] c = stare ? EYE : GLOW;
            S.ball(ex + sdx * sd * 0.016f + fx * 0.014f, ey + sdy * sd * 0.016f + fy * 0.014f, ez + sdz * sd * 0.016f + fz * 0.014f,
                   fx, fy, fz, ux, uy, uz, r, r, r * 0.8f, 6, 3, c, c);
            S.glow = false;
        }

        // frondas tras la cabeza
        for (int sd = -1; sd <= 1; sd += 2) {
            for (int k = 0; k < (lod == 0 ? 3 : 2); k++) {
                float tw = (float) Math.sin(d.breathe * 4f + d.seed + sd + k) * 0.03f * (d.state == ALERT ? 2f : 1f);
                float bx = hx - fx * 0.02f + sdx * sd * 0.065f + ux * (0.03f + 0.02f * k);
                float by = hy - fy * 0.02f + sdy * sd * 0.065f + uy * (0.03f + 0.02f * k);
                float bz = hz - fz * 0.02f + sdz * sd * 0.065f + uz * (0.03f + 0.02f * k);
                float len = 0.17f + 0.06f * k;
                float tx = bx + sdx * sd * (0.09f + 0.03f * k + tw) - fx * len + ux * (0.05f + tw);
                float ty = by + sdy * sd * (0.09f + 0.03f * k + tw) - fy * len + uy * (0.05f + tw);
                float tz = bz + sdz * sd * (0.09f + 0.03f * k + tw) - fz * len + uz * (0.05f + tw);
                S.blade(bx - ux * 0.016f, by - uy * 0.016f, bz - uz * 0.016f, bx + ux * 0.016f, by + uy * 0.016f, bz + uz * 0.016f,
                        tx, ty, tz, SKIN, SKIN, FRILL);
                if (lod == 0) {
                    S.glow = true;
                    S.gem(tx, ty, tz, 0.011f, GLOW);
                    S.glow = false;
                }
            }
        }

        // cresta del macho adulto
        if (d.male && m >= 0.85f && lod < 2) {
            int n = 5;
            float cbx = hx + ux * 0.07f - fx * 0.02f;
            float cby = hy + uy * 0.07f - fy * 0.02f;
            float cbz = hz + uz * 0.07f - fz * 0.02f;
            float ptx = 0, pty = 0, ptz = 0;
            for (int i = 0; i < n; i++) {
                float s = (i - 2) * 0.080f;
                float h = 0.32f - Math.abs(i - 2) * 0.05f;
                float sway = (float) Math.sin(d.breathe * 1.5f + i) * 0.015f;
                float tx = cbx + ux * h + sdx * s - fx * (0.08f + sway);
                float ty = cby + uy * h + sdy * s - fy * (0.08f + sway);
                float tz = cbz + uz * h + sdz * s - fz * (0.08f + sway);
                S.cone(cbx + sdx * s * 0.4f, cby + sdy * s * 0.4f, cbz + sdz * s * 0.4f, tx, ty, tz, 0.016f, 4, FRILL, FRILL);
                if (i > 0) S.blade(cbx, cby, cbz, ptx, pty, ptz, tx, ty, tz, FIN, FIN, FIN_EDGE);
                S.glow = true;
                S.gem(tx, ty, tz, 0.016f, GLOW);
                S.glow = false;
                ptx = tx; pty = ty; ptz = tz;
            }
        }
    }

    // ---------------------------------------------------------------- patas

    private void foot(float fx, float fy, float fz, float lift) {
        float gy = Math.max(0.02f, fy - 0.03f);
        S.ball(fx, gy + 0.018f, fz + 0.045f, 0f, 0f, 1f, 0f, 1f, 0f, 0.090f, 0.026f, 0.075f, sgm(7), 3, PAD, SKIN_DK);
        if (lod > 0) return;
        float spread = 0.08f + 0.03f * lift;
        float tl = 0.155f;
        float pEx = 0, pEz = 0, pBx = 0, pBz = 0;
        for (int i = -1; i <= 1; i++) {
            float bx = fx + i * 0.040f, bz = fz + 0.08f;
            float ex = fx + i * spread, ez = fz + tl + (i == 0 ? 0.04f : 0f);
            S.pathBegin();
            S.pt(bx, gy + 0.020f, bz, 0.017f, 0.014f);
            S.pt(ex, gy + 0.008f, ez, 0.007f, 0.006f);
            S.tubeEnd(4, 0f, 1f, 0f, PAD, PAD, null, 0f, 0, 0);
            if (i > -1) S.panel(pBx, gy + 0.006f, pBz, pEx, gy + 0.006f, pEz, ex, gy + 0.006f, ez, bx, gy + 0.006f, bz, PAD, FIN);
            pBx = bx; pBz = bz; pEx = ex; pEz = ez;
        }
    }

    private void drawFrontLeg(D d, boolean left, float phase, float stride) {
        float s = left ? 1f : -1f;
        float y = d.bodyBob;
        float sx = s * 0.13f, sy = 0.92f + y, sz = 0.38f;
        float sw = (float) Math.sin(phase);
        float lift = Math.max(0f, (float) Math.cos(phase));
        float th = sw * stride * 0.9f;
        float ph = th * 0.4f - lift * stride * 1.4f;
        float kx = sx;
        float ky = sy - (float) Math.cos(th) * 0.45f;
        float kz = sz + (float) Math.sin(th) * 0.45f;
        float fx = kx;
        float fy = ky - (float) Math.cos(ph) * 0.44f;
        float fz = kz + (float) Math.sin(ph) * 0.44f;
        if (fy < 0.06f) fy = 0.06f;
        S.jitter = 0.05f;
        S.pathBegin();
        S.pt(sx, sy, sz, 0.075f, 0.080f);
        S.pt(sx, sy + (ky - sy) * 0.5f, sz + (kz - sz) * 0.5f, 0.056f, 0.058f);
        S.pt(kx, ky, kz, 0.042f, 0.044f);
        S.pt(kx, ky + (fy - ky) * 0.5f, kz + (fz - kz) * 0.5f, 0.032f, 0.034f);
        S.pt(fx, fy, fz, 0.028f, 0.030f);
        S.tubeEnd(sgm(7), 0f, 0f, -1f, SKIN, SKIN_DK, SKIN_DK, 0.6f, 0, 1);
        foot(fx, fy, fz, lift);
    }

    private void drawBackLeg(D d, boolean left, float phase, float stride) {
        float s = left ? 1f : -1f;
        float y = d.bodyBob;
        float hx = s * 0.13f, hy = 0.98f + y, hz = -0.45f;
        float sw = (float) Math.sin(phase);
        float lift = Math.max(0f, (float) Math.cos(phase));
        float a1 = 0.50f + sw * stride * 0.9f;
        float a2 = -0.45f - lift * stride * 0.8f + sw * stride * 0.3f;
        float a3 = 0.15f + lift * stride * 1.4f;
        float sx = hx;
        float sy = hy - (float) Math.cos(a1) * 0.40f;
        float sz = hz + (float) Math.sin(a1) * 0.40f;
        float kx = hx;
        float ky = sy - (float) Math.cos(a2) * 0.40f;
        float kz = sz + (float) Math.sin(a2) * 0.40f;
        float fx = hx;
        float fy = ky - (float) Math.cos(a3) * 0.34f;
        float fz = kz + (float) Math.sin(a3) * 0.34f;
        if (fy < 0.06f) fy = 0.06f;
        S.pathBegin();
        S.pt(hx, hy, hz, 0.082f, 0.086f);
        S.pt(hx, hy + (sy - hy) * 0.45f, hz + (sz - hz) * 0.45f, 0.074f, 0.076f);
        S.pt(sx, sy, sz, 0.048f, 0.050f);
        S.pt(kx, ky, kz, 0.037f, 0.039f);
        S.pt(kx, ky + (fy - ky) * 0.5f, kz + (fz - kz) * 0.5f, 0.031f, 0.033f);
        S.pt(fx, fy, fz, 0.027f, 0.029f);
        S.tubeEnd(sgm(7), 0f, 0f, -1f, SKIN, SKIN_DK, SKIN_DK, 0.6f, 1, 1);
        foot(fx, fy, fz, lift);
    }

    // ---------------------------------------------------------------- cadaver

    private void drawCorpse(D dd, float rx, float ry, float rz, float yaw, float scale, float deadT) {
        float sink = Math.min(0.12f, deadT * 0.04f) + Math.min(0.08f, Math.max(0f, deadT - 3f) * 0.002f);
        S.begin(rx, ry - sink, rz, yaw, scale);
        S.salt = dd.seed;
        lod = 0;
        int side = (((int) (rx * 10) ^ (int) (rz * 10)) & 1) == 0 ? 1 : -1;
        float deflate = Math.min(0.85f, deadT * 0.15f);

        float bx = 0.25f * side;
        S.panel(-0.10f + bx, 0.012f, -0.30f, 0.60f + bx, 0.012f, -0.05f, 0.25f + bx, 0.012f, 0.50f, -0.20f + bx, 0.012f, 0.20f, FLUID, FLUID);

        // cuerpo tendido
        S.jitter = 0.06f;
        S.pathBegin();
        S.pt(0f, 0.17f, -0.75f, 0.06f, 0.06f);
        S.pt(0f, 0.18f, -0.50f, 0.12f, 0.10f);
        S.pt(0f, 0.18f, -0.20f, 0.17f, 0.11f);
        S.pt(0f, 0.19f, 0.10f, 0.18f, 0.12f);
        S.pt(0f, 0.19f, 0.40f, 0.19f, 0.13f);
        S.pt(0f, 0.18f, 0.62f, 0.09f, 0.08f);
        S.tubeEnd(9, 0f, 1f, 0f, SKIN, BELLY, null, 0f, 2, 2);
        S.jitter = 0.05f;
        // saco desinflado
        float h = 0.09f * (1f - deflate) + 0.03f;
        S.pathBegin();
        S.pt(0f, 0.28f, -0.45f, 0.03f, 0.02f);
        S.pt(0f, 0.30f, -0.20f, 0.15f, h);
        S.pt(0f, 0.30f, 0.10f, 0.17f, h);
        S.pt(0f, 0.29f, 0.38f, 0.06f, 0.03f);
        S.tubeEnd(8, 0f, 1f, 0f, SAC, SAC_SIDE, null, 0f, 1, 1);
        // aletas caidas
        for (int sd = -1; sd <= 1; sd += 2) {
            S.panel(sd * 0.19f, 0.05f, 0.25f, sd * 0.21f, 0.05f, -0.30f, sd * 0.75f, 0.02f, -0.05f, sd * 0.45f, 0.02f, 0.2f, FIN, FRILL);
        }
        // patas
        for (int sdi = 0; sdi < 2; sdi++) {
            float sd = sdi == 0 ? 1f : -1f;
            S.pathBegin();
            S.pt(0.12f * side * sd, 0.18f, 0.40f, 0.055f, 0.055f);
            S.pt(0.30f * side * sd + 0.03f, 0.05f, 0.80f, 0.030f, 0.030f);
            S.pt(0.34f * side * sd + 0.04f, 0.035f, 0.98f, 0.020f, 0.020f);
            S.tubeEnd(6, 0f, 1f, 0f, SKIN, SKIN_DK, null, 0f, 1, 1);
            S.pathBegin();
            S.pt(0.12f * side * sd, 0.18f, -0.45f, 0.075f, 0.075f);
            S.pt(0.34f * side * sd + 0.05f, 0.05f, -0.95f, 0.034f, 0.034f);
            S.pt(0.40f * side * sd + 0.06f, 0.035f, -1.12f, 0.020f, 0.020f);
            S.tubeEnd(6, 0f, 1f, 0f, SKIN, SKIN_DK, null, 0f, 1, 1);
        }
        // cola
        S.pathBegin();
        S.pt(0f, 0.17f, -0.72f, 0.05f, 0.05f);
        S.pt(-0.20f * side, 0.05f, -1.15f, 0.02f, 0.02f);
        S.tubeEnd(6, 0f, 1f, 0f, SKIN, SKIN_DK, FRILL, 1f, 0, 2);
        // cuello y cabeza en el suelo
        float hx = 0.20f * side, hy = 0.075f, hz = 1.00f;
        S.pathBegin();
        S.pt(0f, 0.19f, 0.55f, 0.11f, 0.11f);
        S.pt(0.15f * side, 0.08f, 0.85f, 0.06f, 0.06f);
        S.pt(hx, hy, hz - 0.04f, 0.052f, 0.052f);
        S.tubeEnd(7, 0f, 1f, 0f, SKIN, BELLY, null, 0f, 0, 0);
        S.ball(hx, hy, hz, 0f, 0f, 1f, 0f, 1f, 0f, 0.10f, 0.06f, 0.06f, 8, 5, SKIN, BELLY);
        S.pathBegin();
        S.pt(hx, hy - 0.005f, hz + 0.05f, 0.045f, 0.038f);
        S.pt(hx + 0.03f * side, hy - 0.01f, hz + 0.24f, 0.012f, 0.014f);
        S.tubeEnd(6, 0f, 1f, 0f, BEAK, SKIN_DK, null, 0f, 0, 2);
        S.ball(hx - 0.055f, hy + 0.02f, hz + 0.03f, 0f, 0f, 1f, 0f, 1f, 0f, 0.022f, 0.024f, 0.018f, 5, 3, EYE_DK, EYE_DK);
        S.ball(hx + 0.055f, hy + 0.02f, hz + 0.03f, 0f, 0f, 1f, 0f, 1f, 0f, 0.022f, 0.024f, 0.018f, 5, 3, EYE_DK, EYE_DK);
        S.blade(hx - 0.04f, hy + 0.03f, hz - 0.03f, hx - 0.05f, hy + 0.02f, hz - 0.05f, hx - 0.10f * side, 0.02f, hz - 0.20f, SKIN, SKIN, LIMP);
        S.blade(hx + 0.04f, hy + 0.03f, hz - 0.03f, hx + 0.05f, hy + 0.02f, hz - 0.05f, hx + 0.10f * side, 0.02f, hz - 0.22f, SKIN, SKIN, LIMP);
    }
}
