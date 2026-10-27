package com.lexus.umbratum.models.entitys;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.models.Skin;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.mundo.Ground;
import java.util.ArrayList;
import java.util.Random;
import com.lexus.umbratum.entitys.aggressive.Lobos;
import com.lexus.umbratum.entitys.aggressive.Lobos.L;
import static com.lexus.umbratum.entitys.aggressive.Lobos.*;

/**
 * Lobo de Umbratum: cazador esbelto (tipo galgo) de pelaje empapado.
 *
 *  - La lluvia constante le apelmaza el pelo: cuerpo liso y brillante + mechones puntiagudos colgando de los
 *    flancos, la nuca y el pecho (en vez de pelo suave).
 *  - Rayas bioluminiscentes naranjas siguiendo las costillas y una cresta de espinas en el lomo (como siempre).
 *  - Mandibula articulada con colmillos, orejas aplastadas hacia atras, ojos ambar que se encienden al cazar.
 *  - Patas digitigradas con articulaciones continuas y patas con garras; cola larga que termina en aleta.
 *
 * El esqueleto y las animaciones son los de siempre; solo cambia la geometria dibujada.
 */
public final class LoboModel {
    public final MeshBuf mb;
    private final Skin S;
    public LoboModel(MeshBuf mb) { this.mb = mb; this.S = new Skin(mb); }

    // ---------------------------------------------------------------- paleta
    static final float[] FUR_MID    = {0.29f, 0.33f, 0.43f};
    static final float[] FUR_DARK   = {0.17f, 0.20f, 0.29f};
    static final float[] FUR_LIGHT  = {0.52f, 0.53f, 0.62f};
    static final float[] FUR_BLACK  = {0.07f, 0.08f, 0.12f};
    static final float[] NOSE       = {0.04f, 0.03f, 0.05f};
    static final float[] EYE        = {1.00f, 0.55f, 0.10f};
    static final float[] EYE_HOT    = {1.00f, 0.25f, 0.06f};
    static final float[] PUPIL      = {0.03f, 0.02f, 0.02f};
    static final float[] SOCKET     = {0.04f, 0.04f, 0.05f};
    static final float[] MOUTH      = {0.30f, 0.07f, 0.12f};
    static final float[] TONGUE     = {0.62f, 0.22f, 0.30f};
    static final float[] CLAW       = {0.78f, 0.74f, 0.64f};
    static final float[] BONE       = {0.88f, 0.85f, 0.75f};
    static final float[] STRIPE     = {1.00f, 0.50f, 0.12f};
    static final float[] FLUID      = {0.22f, 0.05f, 0.10f};

    private int lod;
    private final float[] tmp = new float[3];

    private int sgm(int s) { return lod == 0 ? s : (lod == 1 ? Math.max(4, s - 2) : Math.max(4, s - 3)); }

    // ---------------------------------------------------------------- columna: estaciones del cuerpo
    // z (adelante +), centro y, semieje lateral, semieje vertical
    private static final float[] BZ  = {-0.60f, -0.42f, -0.18f, 0.06f, 0.26f, 0.46f, 0.62f};
    private static final float[] BY  = { 0.60f,  0.62f,  0.60f, 0.585f, 0.60f, 0.61f, 0.64f};
    private static final float[] BRA = { 0.100f, 0.150f, 0.140f, 0.140f, 0.170f, 0.185f, 0.135f};
    private static final float[] BRB = { 0.110f, 0.150f, 0.125f, 0.125f, 0.185f, 0.200f, 0.150f};
    private final float[] bz = new float[7], by = new float[7], bra = new float[7], brb = new float[7];
    private float bcy, bra_, brb_;     // resultado de bodyAt()

    private void buildBody(float y, float zk, float hk, float wk) {
        for (int i = 0; i < 7; i++) {
            bz[i] = BZ[i] * zk; by[i] = BY[i] + y;
            bra[i] = BRA[i] * wk; brb[i] = BRB[i] * hk;
        }
    }

    private void bodyAt(float z) {
        int i = 0;
        while (i < 5 && z > bz[i + 1]) i++;
        float t = (z - bz[i]) / (bz[i + 1] - bz[i]);
        t = t < 0f ? 0f : (t > 1f ? 1f : t);
        bcy = by[i] + (by[i + 1] - by[i]) * t;
        bra_ = bra[i] + (bra[i + 1] - bra[i]) * t;
        brb_ = brb[i] + (brb[i + 1] - brb[i]) * t;
    }

    // ---------------------------------------------------------------- construccion

    public void build(java.util.List<Lobos.L> list, float px, float py, float pz) {
        mb.clear();
        for (L l : list) {
            float rx = World.wrapD(l.x - px);
            float ry = l.y - py;
            float rz = World.wrapD(l.z - pz);
            float d2 = rx * rx + rz * rz;
            if (d2 > DRAW_DIST2) continue;
            if (!com.lexus.umbratum.models.MeshBuf.sphereVisible(rx, ry + 1f, rz, 3.2f)) continue;   // fuera del frustum
            lod = d2 > 48f * 48f ? 2 : (d2 > 24f * 24f ? 1 : 0);

            if (l.dead) {
                float scD = (l.maturity < 0.5f) ? (0.35f + 0.60f * l.maturity)
                          : (l.maturity < 1f) ? (0.65f + 0.35f * ((l.maturity - 0.5f) / 0.5f))
                          : (l.male ? 1.0f : 0.90f);
                drawCorpseLobo(l, rx, ry, rz, scD);
                continue;
            }
            int variant;
            float sc;
            if (l.maturity < 0.5f) {
                variant = VAR_CHILD;
                sc = 0.35f + 0.60f * l.maturity;
            } else if (l.maturity < 1f) {
                variant = VAR_CHILD;
                sc = 0.65f + 0.35f * ((l.maturity - 0.5f) / 0.5f);
            } else {
                variant = l.male ? VAR_MALE : VAR_FEMALE;
                sc = l.male ? 1.0f : 0.90f;
            }

            S.begin(rx, ry, rz, l.yaw, sc);
            S.salt = l.seed;
            l.bodyBob = (float) Math.sin(l.walkPhase * 2f) * 0.012f * l.moveAmt;
            float br = 1f + 0.03f * (float) Math.sin(l.breathe * 1.6f);
            boolean child = variant == VAR_CHILD;
            buildBody(l.bodyBob, child ? 0.90f : 1f, (child ? 1.12f : 1f) * br, child ? 1.15f : (variant == VAR_MALE ? 1.05f : 1f));

            drawBody(l, variant);
            drawTail(l, variant);
            drawNeckHead(l, variant);

            float stride = 0.32f * l.moveAmt * (l.state == FLEE ? 1.6f : (l.state == HUNT ? 1.4f : 1f));
            float phA = l.walkPhase;
            float phB = l.walkPhase + (float) Math.PI;
            drawFrontLeg(l, true,  phA, stride, variant);
            drawFrontLeg(l, false, phB, stride, variant);
            drawBackLeg(l,  true,  phB, stride, variant);
            drawBackLeg(l,  false, phA, stride, variant);
        }
    }

    // ---------------------------------------------------------------- cuerpo

    private void emitTorso(int seg, int capB) {
        S.pathBegin();
        for (int i = 0; i < 7; i++) S.pt(0f, by[i], bz[i], bra[i], brb[i]);
        S.tubeEnd(seg, 0f, 1f, 0f, FUR_DARK, FUR_LIGHT, null, 0f, 2, capB);
    }

    private void drawBody(L l, int variant) {
        boolean child = variant == VAR_CHILD;
        S.jitter = 0.07f;
        emitTorso(sgm(10), 0);
        S.jitter = 0.05f;

        // rayas bioluminiscentes: cintas curvas siguiendo las costillas
        boolean hot = l.state == HUNT || l.attackAnim > 0f;
        float gk = hot ? 1.0f : 0.78f;
        tmp[0] = STRIPE[0] * gk; tmp[1] = STRIPE[1] * gk; tmp[2] = STRIPE[2] * gk;
        S.glow = true;
        int rows = lod == 0 ? 5 : 3;
        for (int sd = -1; sd <= 1; sd += 2) {
            for (int k = 0; k < rows; k++) {
                float z0 = (lod == 0 ? -0.30f + k * 0.145f : -0.25f + k * 0.28f) * (child ? 0.9f : 1f);
                S.sheetBegin();
                for (int j = 0; j <= 4; j++) {
                    float th = 0.30f + j * 0.28f;                  // desde el lomo hacia el flanco
                    float zz = z0 - th * 0.10f;
                    bodyAt(zz);
                    float sA = (float) Math.sin(th), cA = (float) Math.cos(th);
                    float o = 1.012f;
                    float w = 0.019f * (1f - 0.12f * j);
                    S.sp(sd * bra_ * sA * o, bcy + brb_ * cA * o, zz - w,
                         sd * bra_ * sA * o, bcy + brb_ * cA * o, zz + w);
                }
                S.sheetEnd(tmp, tmp);
            }
        }
        S.glow = false;

        // espinas del lomo
        float ph = child ? 0.60f : (variant == VAR_MALE ? 1.25f : 1f);
        int n = lod == 0 ? 9 : 6;
        for (int i = 0; i < n; i++) {
            float t = i / (float) (n - 1);
            float z = (-0.40f + t * 0.88f) * (child ? 0.9f : 1f);
            bodyAt(z);
            float h = (0.06f + 0.06f * (float) Math.sin(Math.PI * t)) * ph;
            float wob = (float) Math.sin(l.breathe * 1.6f + i * 0.5f) * 0.005f;
            float topY = bcy + brb_ * 0.97f;
            S.cone(0f, topY, z, 0f, topY + h + wob, z - 0.07f, 0.034f, 3, FUR_BLACK, i % 3 == 1 ? STRIPE : FUR_DARK);
        }

        // mechones apelmazados por la lluvia, colgando de los flancos
        if (lod < 2) {
            int m = lod == 0 ? 7 : 4;
            for (int sd = -1; sd <= 1; sd += 2) {
                for (int i = 0; i < m; i++) {
                    float t = i / (float) (m - 1);
                    float z = (-0.38f + t * 0.80f) * (child ? 0.9f : 1f);
                    bodyAt(z);
                    float th = 1.35f + 0.22f * (i % 2);
                    float sA = (float) Math.sin(th), cA = (float) Math.cos(th);
                    float bx = sd * bra_ * sA * 1.0f, byy = bcy + brb_ * cA * 1.0f;
                    float len = 0.15f + 0.06f * ((i * 7 + sd) & 1) + (i == 3 || i == 4 ? 0.04f : 0f);
                    float hw = 0.052f;
                    S.blade(bx, byy, z - hw, bx, byy, z + hw, bx + sd * 0.012f, byy - len, z - 0.045f - len * 0.25f,
                            FUR_DARK, FUR_DARK, FUR_LIGHT);
                }
            }
        }
    }

    // ---------------------------------------------------------------- cuello y cabeza

    private void drawNeckHead(L l, int variant) {
        float y = l.bodyBob;
        float np = l.neckPitch;
        float zk = (variant == VAR_CHILD) ? 0.90f : 1f;
        float px = 0f, py = 0.67f + y, pz = 0.52f * zk;
        float segLen = 0.14f;
        float ang = 0.35f + np;
        float[] rad = {0.145f, 0.120f, 0.098f};
        S.pathBegin();
        S.pt(0f, 0.62f + y, 0.38f * zk, 0.17f, 0.18f);
        S.pt(px, py, pz, rad[0], rad[0] * 1.05f);
        float cx = px, cy = py, cz = pz;
        for (int i = 0; i < 2; i++) {
            float cs = (float) Math.cos(ang), sn = (float) Math.sin(ang);
            float yawN = l.headYaw * 0.35f * (i + 1) / 2f;
            cx = cx + (float) Math.sin(yawN) * cs * segLen;
            cy = cy + sn * segLen;
            cz = cz + (float) Math.cos(yawN) * cs * segLen;
            S.pt(cx, cy, cz, rad[i + 1], rad[i + 1] * 1.05f);
            ang += 0.15f;
        }
        S.jitter = 0.07f;
        S.tubeEnd(sgm(9), 0f, 1f, 0f, FUR_DARK, FUR_LIGHT, null, 0f, 0, 0);
        S.jitter = 0.05f;

        // greñas mojadas alrededor del cuello
        if (lod < 2) {
            for (int sd = -1; sd <= 1; sd += 2) {
                for (int k = 0; k < 3; k++) {
                    float bx = sd * (0.135f - 0.012f * k), byy = py - 0.02f + 0.02f * k - 0.03f, bzz = pz - 0.02f + 0.07f * k;
                    S.blade(bx, byy + 0.035f, bzz - 0.03f, bx, byy + 0.035f, bzz + 0.03f,
                            bx + sd * 0.025f, byy - 0.13f - 0.02f * k, bzz - 0.07f, FUR_MID, FUR_MID, FUR_BLACK);
                }
            }
        }
        drawHead(l, variant, cx, cy, cz);
    }

    private void drawHead(L l, int variant, float hxIn, float hyIn, float hz) {
        float biteDown = 0f;
        if (l.attackAnim > 0f) {
            float a = l.attackAnim;
            if (a > 0.5f) biteDown = (1f - a) * 2f;
            else biteDown = a * 2f;
        }
        if (l.state == EAT) biteDown = Math.max(biteDown, l.eatAnim * 0.9f);
        float hx = hxIn;
        float hy = hyIn - biteDown * 0.16f;
        float hyaw = l.headYaw;
        float hp = l.neckPitch * 0.6f + 0.05f - biteDown * 0.70f;
        float cp = (float) Math.cos(hp), sp = (float) Math.sin(hp);
        float sY = (float) Math.sin(hyaw), cY = (float) Math.cos(hyaw);
        float fx = sY * cp, fy = sp, fz = cY * cp;
        float ux = -sY * sp, uy = cp, uz = -cY * sp;
        float sdx = cY, sdy = 0f, sdz = -sY;
        boolean child = variant == VAR_CHILD;
        float sc = child ? 1.25f : 1f;
        boolean hot = l.state == HUNT || l.attackAnim > 0f;
        float open = biteDown * 0.62f + 0.05f + (l.state == HUNT ? 0.06f : 0f);
        headGeom(l.seed, hx, hy, hz, fx, fy, fz, ux, uy, uz, sdx, sdy, sdz, sc, open, hot,
                 clampf(l.earL, 0f, 1f), (l.state == ALERT || l.state == HUNT), l.state == EAT && biteDown > 0.2f,
                 l.breathe, false, child);
    }

    private static float clampf(float v, float a, float b) { return v < a ? a : (v > b ? b : v); }

    /**
     * Cabeza completa. Ejes: f adelante, u arriba, sd lateral. Sirve tambien para el cadaver (dead).
     */
    private void headGeom(int seed, float hx, float hy, float hz, float fx, float fy, float fz,
                          float ux, float uy, float uz, float sx, float sy, float sz,
                          float sc, float open, boolean hot, float earUp, boolean earsAlert,
                          boolean tongue, float breathe, boolean dead, boolean child) {
        S.jitter = 0.07f;
        // ---- craneo
        S.ball(hx + fx * 0.02f * sc, hy + fy * 0.02f * sc, hz + fz * 0.02f * sc, fx, fy, fz, ux, uy, uz,
               0.140f * sc, 0.105f * sc, 0.118f * sc, sgm(11), lod == 0 ? 8 : 4, FUR_DARK, FUR_MID);
        // ---- hocico
        float a0 = 0.06f * sc, a1 = 0.17f * sc, a2 = 0.265f * sc;
        S.pathBegin();
        S.pt(hx + fx * a0 - uy * 0f, hy + fy * a0 + uy * 0.004f, hz + fz * a0, 0.092f * sc, 0.072f * sc);
        S.pt(hx + fx * a1 + ux * -0.020f * sc, hy + fy * a1 + uy * -0.020f * sc, hz + fz * a1 + uz * -0.020f * sc, 0.070f * sc, 0.056f * sc);
        S.pt(hx + fx * a2 + ux * -0.034f * sc, hy + fy * a2 + uy * -0.034f * sc, hz + fz * a2 + uz * -0.034f * sc, 0.048f * sc, 0.038f * sc);
        S.tubeEnd(sgm(8), ux, uy, uz, FUR_MID, FUR_LIGHT, null, 0f, 0, 2);
        // nariz
        S.sphere(hx + fx * (a2 + 0.028f * sc) + ux * -0.036f * sc, hy + fy * (a2 + 0.028f * sc) + uy * -0.036f * sc,
                 hz + fz * (a2 + 0.028f * sc) + uz * -0.036f * sc, 0.034f * sc, 6, 4, NOSE);

        // ---- mandibula (articulada)
        float co = (float) Math.cos(open), so = (float) Math.sin(open);
        float jfx = fx * co - ux * so, jfy = fy * co - uy * so, jfz = fz * co - uz * so;
        float jbx = hx + fx * 0.05f * sc - ux * 0.058f * sc;
        float jby = hy + fy * 0.05f * sc - uy * 0.058f * sc;
        float jbz = hz + fz * 0.05f * sc - uz * 0.058f * sc;
        float jl = 0.225f * sc;
        S.pathBegin();
        S.pt(jbx, jby, jbz, 0.068f * sc, 0.030f * sc);
        S.pt(jbx + jfx * jl * 0.5f, jby + jfy * jl * 0.5f, jbz + jfz * jl * 0.5f, 0.056f * sc, 0.024f * sc);
        S.pt(jbx + jfx * jl, jby + jfy * jl, jbz + jfz * jl, 0.034f * sc, 0.018f * sc);
        S.tubeEnd(sgm(7), ux, uy, uz, FUR_MID, FUR_LIGHT, null, 0f, 1, 2);
        // interior de la boca
        if (open > 0.07f && lod == 0) {
            S.pathBegin();
            S.pt(jbx + jfx * jl * 0.2f + ux * 0.02f * sc, jby + jfy * jl * 0.2f + uy * 0.02f * sc, jbz + jfz * jl * 0.2f + uz * 0.02f * sc, 0.040f * sc, 0.010f * sc);
            S.pt(jbx + jfx * jl * 0.9f + ux * 0.02f * sc, jby + jfy * jl * 0.9f + uy * 0.02f * sc, jbz + jfz * jl * 0.9f + uz * 0.02f * sc, 0.022f * sc, 0.008f * sc);
            S.tubeEnd(4, ux, uy, uz, MOUTH, MOUTH, null, 0f, 0, 0);
        }

        // ---- colmillos y dientes
        if (lod == 0) {
            for (int sd = -1; sd <= 1; sd += 2) {
                float bx = hx + fx * 0.19f * sc - ux * 0.030f * sc + sx * sd * 0.030f * sc;
                float by = hy + fy * 0.19f * sc - uy * 0.030f * sc + sy * sd * 0.030f * sc;
                float bz = hz + fz * 0.19f * sc - uz * 0.030f * sc + sz * sd * 0.030f * sc;
                S.cone(bx, by, bz, bx - ux * 0.075f * sc + fx * 0.012f, by - uy * 0.075f * sc + fy * 0.012f, bz - uz * 0.075f * sc + fz * 0.012f, 0.014f * sc, 4, BONE, BONE);
                float cx = jbx + jfx * jl * 0.80f + sx * sd * 0.020f * sc;
                float cy = jby + jfy * jl * 0.80f + sy * sd * 0.020f * sc;
                float cz = jbz + jfz * jl * 0.80f + sz * sd * 0.020f * sc;
                S.cone(cx, cy, cz, cx + ux * 0.058f * sc, cy + uy * 0.058f * sc, cz + uz * 0.058f * sc, 0.011f * sc, 4, BONE, BONE);
                float dx = hx + fx * 0.125f * sc - ux * 0.040f * sc + sx * sd * 0.042f * sc;
                float dy = hy + fy * 0.125f * sc - uy * 0.040f * sc + sy * sd * 0.042f * sc;
                float dz = hz + fz * 0.125f * sc - uz * 0.040f * sc + sz * sd * 0.042f * sc;
                S.cone(dx, dy, dz, dx - ux * 0.035f * sc, dy - uy * 0.035f * sc, dz - uz * 0.035f * sc, 0.009f * sc, 3, BONE, BONE);
            }
        }
        if (tongue) {
            S.pathBegin();
            S.pt(jbx + jfx * jl * 0.4f, jby + jfy * jl * 0.4f, jbz + jfz * jl * 0.4f, 0.016f, 0.007f);
            S.pt(jbx + jfx * jl * 0.98f - ux * 0.02f, jby + jfy * jl * 0.98f - uy * 0.02f, jbz + jfz * jl * 0.98f - uz * 0.02f, 0.012f, 0.005f);
            S.tubeEnd(4, ux, uy, uz, TONGUE, TONGUE, null, 0f, 0, 1);
        }

        // ---- ojos
        float er = hot ? 1.3f : 1f;
        for (int sd = -1; sd <= 1; sd += 2) {
            float ex = hx + fx * 0.075f * sc + ux * 0.034f * sc + sx * sd * 0.074f * sc;
            float ey = hy + fy * 0.075f * sc + uy * 0.034f * sc + sy * sd * 0.074f * sc;
            float ez = hz + fz * 0.075f * sc + uz * 0.034f * sc + sz * sd * 0.074f * sc;
            if (dead) {
                S.ball(ex, ey, ez, fx, fy, fz, ux, uy, uz, 0.020f, 0.022f, 0.016f, 5, 3, SOCKET, SOCKET);
            } else {
                S.glow = true;
                S.ball(ex, ey, ez, fx, fy, fz, ux, uy, uz, 0.026f * er, 0.026f * er, 0.020f * er, sgm(7), lod == 0 ? 4 : 3, hot ? EYE_HOT : EYE, hot ? EYE_HOT : EYE);
                S.glow = false;
                if (lod == 0) {
                    S.ball(ex + sx * sd * 0.012f * er + fx * 0.014f, ey + sy * sd * 0.012f * er + fy * 0.014f, ez + sz * sd * 0.012f * er + fz * 0.014f,
                           fx, fy, fz, ux, uy, uz, 0.006f, 0.028f * er, 0.006f, 4, 3, PUPIL, PUPIL);
                }
            }
            // ceja oscura sobre el ojo: mirada amenazante
            S.ball(ex + ux * 0.024f * sc - fx * 0.004f, ey + uy * 0.024f * sc - fy * 0.004f, ez + uz * 0.024f * sc - fz * 0.004f,
                   fx, fy, fz, ux, uy, uz, 0.034f * sc, 0.010f * sc, 0.022f * sc, 5, 3, FUR_DARK, FUR_DARK);
        }

        // ---- orejas: aplastadas hacia atras por la lluvia, se levantan al alertarse
        float er2 = 0.40f + 0.60f * earUp + (earsAlert ? 0.25f : 0f);
        float es = child ? 1.45f : 1f;
        for (int sd = -1; sd <= 1; sd += 2) {
            float bx = hx + ux * 0.075f * sc - fx * 0.025f + sx * sd * 0.056f * sc;
            float by = hy + uy * 0.075f * sc - fy * 0.025f + sy * sd * 0.056f * sc;
            float bz = hz + uz * 0.075f * sc - fz * 0.025f + sz * sd * 0.056f * sc;
            float tx = bx + ux * 0.23f * es * er2 - fx * 0.14f * es + sx * sd * 0.06f * es;
            float ty = by + uy * 0.23f * es * er2 - fy * 0.14f * es + sy * sd * 0.06f * es;
            float tz = bz + uz * 0.23f * es * er2 - fz * 0.14f * es + sz * sd * 0.06f * es;
            float p1x = bx + fx * 0.065f, p1y = by + fy * 0.065f, p1z = bz + fz * 0.065f;
            float p2x = bx - fx * 0.095f, p2y = by - fy * 0.095f, p2z = bz - fz * 0.095f;
            float p3x = bx + sx * sd * 0.030f - ux * 0.01f, p3y = by + sy * sd * 0.030f - uy * 0.01f, p3z = bz + sz * sd * 0.030f - uz * 0.01f;
            float p4x = bx - sx * sd * 0.015f + ux * 0.01f, p4y = by - sy * sd * 0.015f + uy * 0.01f, p4z = bz - sz * sd * 0.015f + uz * 0.01f;
            S.blade(p1x, p1y, p1z, p2x, p2y, p2z, tx, ty, tz, FUR_MID, FUR_MID, FUR_BLACK);
            S.blade(p1x, p1y, p1z, p3x, p3y, p3z, tx, ty, tz, FUR_MID, FUR_DARK, FUR_BLACK);
            S.blade(p2x, p2y, p2z, p3x, p3y, p3z, tx, ty, tz, FUR_MID, FUR_DARK, FUR_BLACK);
            S.blade(p1x, p1y, p1z, p4x, p4y, p4z, tx, ty, tz, FUR_LIGHT, FUR_LIGHT, FUR_MID);
        }

        // ---- mechones mojados en las mejillas
        if (lod < 2) {
            for (int sd = -1; sd <= 1; sd += 2) {
                for (int k = 0; k < 2; k++) {
                    float bx = hx + sx * sd * 0.100f * sc - fx * (0.01f - 0.05f * k) * sc - ux * 0.02f * sc;
                    float by = hy + sy * sd * 0.100f * sc - fy * (0.01f - 0.05f * k) * sc - uy * 0.02f * sc;
                    float bz = hz + sz * sd * 0.100f * sc - fz * (0.01f - 0.05f * k) * sc - uz * 0.02f * sc;
                    S.blade(bx + fx * 0.035f * sc, by + fy * 0.035f * sc, bz + fz * 0.035f * sc,
                            bx - fx * 0.035f * sc, by - fy * 0.035f * sc, bz - fz * 0.035f * sc,
                            bx + sx * sd * 0.05f - fx * 0.10f * sc - ux * 0.07f, by + sy * sd * 0.05f - fy * 0.10f * sc - uy * 0.07f,
                            bz + sz * sd * 0.05f - fz * 0.10f * sc - uz * 0.07f, FUR_DARK, FUR_DARK, FUR_LIGHT);
                }
            }
        }

        // ---- vibrisas con punta luminosa
        if (lod == 0 && !dead) {
            for (int sd = -1; sd <= 1; sd += 2) {
                for (int k = 0; k < 2; k++) {
                    float sw = (float) Math.sin(breathe * 3f + sd + k * 1.7f) * 0.03f;
                    float bx = hx + fx * (0.17f + 0.05f * k) * sc + sx * sd * 0.040f * sc - ux * 0.03f * sc;
                    float by = hy + fy * (0.17f + 0.05f * k) * sc + sy * sd * 0.040f * sc - uy * 0.03f * sc;
                    float bz = hz + fz * (0.17f + 0.05f * k) * sc + sz * sd * 0.040f * sc - uz * 0.03f * sc;
                    float tx = bx + sx * sd * (0.10f + sw) - fx * 0.05f - ux * 0.05f;
                    float ty = by + sy * sd * (0.10f + sw) - fy * 0.05f - uy * 0.05f;
                    float tz = bz + sz * sd * (0.10f + sw) - fz * 0.05f - uz * 0.05f;
                    S.cone(bx, by, bz, tx, ty, tz, 0.007f, 3, FUR_LIGHT, FUR_LIGHT);
                    S.glow = true;
                    S.gem(tx, ty, tz, 0.008f, STRIPE);
                    S.glow = false;
                }
            }
        }
        S.jitter = 0.05f;
    }

    // ---------------------------------------------------------------- cola

    private void drawTail(L l, int variant) {
        float y = l.bodyBob;
        float zk = (variant == VAR_CHILD) ? 0.90f : 1f;
        float[] z = { -0.46f, -0.64f, -0.84f, -1.02f, -1.18f, -1.32f };
        float[] h = {  0.00f,  0.02f,  0.05f,  0.08f,  0.09f,  0.08f };
        float[] r = {  0.085f, 0.082f, 0.068f, 0.050f, 0.034f, 0.020f };
        float tailUp = (l.state == ALERT) ? 0.30f : (l.state == HUNT ? 0.22f : 0.08f);
        float swayX = l.tailSway * 0.14f;
        float swayY = l.tailWag * 0.10f;
        float by0 = 0.62f + y;
        int n = z.length;
        float ppx = 0f, ppy = 0f, ppz = 0f;
        S.pathBegin();
        for (int i = 0; i < n; i++) {
            float t = i / (float) (n - 1);
            float px = swayX * t * t + (float) Math.sin(l.breathe * 1.1f - i * 0.9f) * 0.015f * i;
            float py = by0 + h[i] + tailUp * t * 0.35f + swayY * t * t;
            float pz = z[i] * zk;
            S.pt(px, py, pz, r[i], r[i] * 0.95f);
            ppx = px; ppy = py; ppz = pz;
        }
        S.tubeEnd(sgm(7), 0f, 1f, 0f, FUR_DARK, FUR_MID, FUR_BLACK, 1f, 0, 2);
        // aleta de la punta
        S.blade(ppx - 0.07f, ppy, ppz + 0.02f, ppx + 0.07f, ppy, ppz + 0.02f, ppx, ppy + 0.01f, ppz - 0.26f, FUR_DARK, FUR_DARK, FUR_BLACK);
        S.blade(ppx, ppy - 0.05f, ppz + 0.02f, ppx, ppy + 0.10f, ppz + 0.02f, ppx, ppy + 0.02f, ppz - 0.22f, FUR_MID, FUR_MID, FUR_BLACK);
        S.glow = true;
        S.gem(ppx, ppy + 0.01f, ppz - 0.26f, 0.014f, STRIPE);
        S.glow = false;
    }

    // ---------------------------------------------------------------- patas

    private void paw(float fx, float fy, float fz, float lift, float sz, boolean back) {
        float gy = Math.max(0.02f, fy - 0.03f);
        S.ball(fx, gy + 0.010f * sz, fz + 0.035f * sz, 0f, 0f, 1f, 0f, 1f, 0f, 0.068f * sz, 0.028f * sz, 0.042f * sz, sgm(6), 3, FUR_DARK, FUR_MID);
        if (lod > 0) return;
        float ty = gy + lift * 0.03f;
        float spread = 0.030f * sz, tl = 0.105f * sz;
        for (int i = -1; i <= 1; i++) {
            float tx = fx + i * spread;
            float tz = fz + tl - 0.012f * Math.abs(i);
            S.cone(tx, ty + 0.012f, tz - 0.01f, tx, Math.max(0f, ty - 0.012f), tz + 0.050f * sz, 0.0105f * sz, 3, CLAW, CLAW);
        }
    }

    private void drawFrontLeg(L l, boolean left, float phase, float stride, int variant) {
        float s = left ? 1f : -1f;
        float y = l.bodyBob;
        float zk = (variant == VAR_CHILD) ? 0.90f : 1f;
        float sx = s * 0.15f, sy = 0.60f + y, sz = 0.40f * zk;
        float sw = (float) Math.sin(phase);
        float lift = Math.max(0f, (float) Math.cos(phase));
        float th = sw * stride * 0.9f;
        float ph = th * 0.5f - lift * stride * 1.4f;
        float kx = sx;
        float ky = sy - (float) Math.cos(th) * 0.27f;
        float kz = sz + (float) Math.sin(th) * 0.27f;
        float fx = kx;
        float fy = ky - (float) Math.cos(ph) * 0.25f;
        float fz = kz + (float) Math.sin(ph) * 0.25f;
        if (fy < 0.05f) fy = 0.05f;
        S.jitter = 0.07f;
        S.pathBegin();
        S.pt(sx, sy, sz, 0.085f, 0.092f);
        S.pt(sx, sy + (ky - sy) * 0.5f, sz + (kz - sz) * 0.5f, 0.070f, 0.075f);
        S.pt(kx, ky, kz, 0.052f, 0.054f);
        S.pt(kx, ky + (fy - ky) * 0.5f, kz + (fz - kz) * 0.5f, 0.041f, 0.042f);
        S.pt(fx, fy, fz, 0.036f, 0.037f);
        S.tubeEnd(sgm(7), 0f, 0f, -1f, FUR_MID, FUR_DARK, FUR_BLACK, 0.7f, 0, 1);
        S.jitter = 0.05f;
        paw(fx, fy, fz, lift, 1f, false);
    }

    private void drawBackLeg(L l, boolean left, float phase, float stride, int variant) {
        float s = left ? 1f : -1f;
        float y = l.bodyBob;
        float zk = (variant == VAR_CHILD) ? 0.90f : 1f;
        float hx = s * 0.15f, hy = 0.62f + y, hz = -0.36f * zk;
        float sw = (float) Math.sin(phase);
        float lift = Math.max(0f, (float) Math.cos(phase));
        float a1 = 0.40f + sw * stride * 0.85f;
        float a2 = -0.50f - lift * stride * 0.75f + sw * stride * 0.3f;
        float a3 = 0.10f + lift * stride * 1.3f;
        float sx = hx;
        float sy = hy - (float) Math.cos(a1) * 0.23f;
        float sz = hz + (float) Math.sin(a1) * 0.23f;
        float kx = hx;
        float ky = sy - (float) Math.cos(a2) * 0.25f;
        float kz = sz + (float) Math.sin(a2) * 0.25f;
        float fx = hx;
        float fy = ky - (float) Math.cos(a3) * 0.23f;
        float fz = kz + (float) Math.sin(a3) * 0.23f;
        if (fy < 0.05f) fy = 0.05f;
        S.jitter = 0.07f;
        S.pathBegin();
        S.pt(hx, hy, hz, 0.098f, 0.100f);
        S.pt(hx, hy + (sy - hy) * 0.45f, hz + (sz - hz) * 0.45f - 0.01f, 0.100f, 0.098f);
        S.pt(sx, sy, sz, 0.058f, 0.060f);
        S.pt(kx, ky, kz, 0.047f, 0.049f);
        S.pt(kx, ky + (fy - ky) * 0.5f, kz + (fz - kz) * 0.5f, 0.036f, 0.037f);
        S.pt(fx, fy, fz, 0.033f, 0.034f);
        S.tubeEnd(sgm(7), 0f, 0f, -1f, FUR_MID, FUR_DARK, FUR_BLACK, 0.7f, 1, 1);
        S.jitter = 0.05f;
        paw(fx, fy, fz, lift, 1.12f, true);
    }

    // ---------------------------------------------------------------- cadaver

    private void drawCorpseLobo(L l, float rx, float ry, float rz, float scale) {
        S.begin(rx, ry - 0.03f, rz, l.yaw, scale);
        S.salt = l.seed;
        lod = 0;
        int side = (((int) (rx * 10) ^ (int) (rz * 10)) & 1) == 0 ? 1 : -1;
        // charco
        float bx = 0.10f * side;
        S.panel(0.05f + bx, 0.012f, -0.05f, 0.40f + bx, 0.012f, -0.10f, 0.20f + bx, 0.012f, 0.40f, -0.05f + bx, 0.012f, 0.20f, FLUID, FLUID);

        // cuerpo tendido
        float low = 0.17f - 0.60f;
        buildBody(low, 0.97f, 0.82f, 1.15f);
        emitTorso(9, 2);
        // espinas caidas y mechones se omiten; rayas apagadas

        // patas laxas
        for (int sdi = 0; sdi < 2; sdi++) {
            float sd = sdi == 0 ? 1f : -1f;
            S.pathBegin();
            S.pt(0.12f * side * sd, 0.17f, 0.45f, 0.070f, 0.068f);
            S.pt((0.20f * side) * sd + 0.02f, 0.07f, 0.70f, 0.045f, 0.044f);
            S.pt((0.28f * side) * sd + 0.04f, 0.04f, 0.90f, 0.030f, 0.030f);
            S.tubeEnd(6, 0f, 1f, 0f, FUR_MID, FUR_DARK, null, 0f, 1, 1);
            S.pathBegin();
            S.pt(0.12f * side * sd, 0.17f, -0.40f, 0.090f, 0.090f);
            S.pt((0.22f * side) * sd + 0.04f, 0.07f, -0.72f, 0.050f, 0.050f);
            S.pt((0.30f * side) * sd + 0.06f, 0.04f, -0.92f, 0.030f, 0.030f);
            S.tubeEnd(6, 0f, 1f, 0f, FUR_MID, FUR_DARK, null, 0f, 1, 1);
        }
        // cola caida
        S.pathBegin();
        S.pt(0f, 0.17f, -0.58f, 0.075f, 0.07f);
        S.pt(-0.18f * side, 0.06f, -0.95f, 0.045f, 0.04f);
        S.pt(-0.36f * side, 0.04f, -1.30f, 0.022f, 0.02f);
        S.tubeEnd(6, 0f, 1f, 0f, FUR_DARK, FUR_MID, FUR_BLACK, 1f, 0, 2);

        // cabeza apoyada en el suelo
        float hx = 0.22f * side, hy = 0.09f, hz = 0.88f;
        S.pathBegin();
        S.pt(0f, 0.20f, 0.45f, 0.15f, 0.16f);
        S.pt(0.10f * side, 0.11f, 0.68f, 0.115f, 0.115f);
        S.pt(hx - 0.02f * side, hy, hz - 0.08f, 0.095f, 0.095f);
        S.tubeEnd(8, 0f, 1f, 0f, FUR_DARK, FUR_LIGHT, null, 0f, 0, 0);
        float yawH = 0.25f * side;
        float sY = (float) Math.sin(yawH), cY = (float) Math.cos(yawH);
        headGeom(l.seed, hx, hy, hz, sY * 0.98f, -0.14f, cY * 0.98f, 0f, 1f, 0f, cY, 0f, -sY,
                 1f, 0.12f, false, 0f, false, false, 0f, true, false);
    }
}
