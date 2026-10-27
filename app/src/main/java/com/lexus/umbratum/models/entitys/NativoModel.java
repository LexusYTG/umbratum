package com.lexus.umbratum.models.entitys;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.models.Skin;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;
import com.lexus.umbratum.entitys.aggressive.Nativos;
import com.lexus.umbratum.entitys.aggressive.Nativos.N;

/**
 * Netec, el nativo de Umbratum.
 *
 * Diseno (pensado para un mundo saturado de agua y de atmosfera gaseosa, no para una selva):
 *  - Piel LISA, sin pelo y siempre mojada (el pelo empapado no sirve de nada aqui). Gris pizarra, verde musgo
 *    o ciruela segun el individuo, vientre palido.
 *  - Branquias externas en la nuca (tres frondas por lado): respiran la bruma densa y delatan su humor
 *    (se abren y se encienden al llamar, al enfadarse o al asustarse).
 *  - Cabeza ancha y baja de anfibio, hocico romo con dos rendijas por nariz, boca ancha, ojos GRANDES
 *    adaptados a la penumbra (brillan; el color sigue siendo el estado de animo).
 *  - Hendiduras branquiales en los costados del torax y una cresta dorsal membranosa con puntos
 *    bioluminiscentes, como el resto de la fauna.
 *  - Manos y pies palmeados (agarre en superficies mojadas).
 *  - Capa de hojas superpuestas sobre hombros y espalda: es un pueblo con cultura, se protege de la lluvia.
 *    El cacique lleva ademas un collar de colmillos.
 *
 * Se mantiene el esqueleto y la IK de siempre, asi que la IA, las animaciones y las cajas de colision
 * no cambian: solo cambia lo que se dibuja.
 */
public final class NativoModel {
    public final MeshBuf mb;
    private final Skin S;
    public NativoModel(MeshBuf mb) { this.mb = mb; this.S = new Skin(mb); }

    // ---------------------------------------------------------------- paleta
    static final float[] SK_SLATE = {0.30f, 0.38f, 0.46f};
    static final float[] SK_MOSS  = {0.35f, 0.43f, 0.33f};
    static final float[] SK_PLUM  = {0.42f, 0.34f, 0.46f};
    static final float[] BELLY_LT = {0.70f, 0.74f, 0.68f};
    static final float[] FRILL_M  = {0.92f, 0.36f, 0.60f};
    static final float[] FRILL_F  = {0.80f, 0.52f, 0.70f};
    static final float[] CREST_R  = {0.14f, 0.34f, 0.40f};
    static final float[] CREST_T  = {0.46f, 0.82f, 0.80f};
    static final float[] LEAF_A   = {0.20f, 0.34f, 0.17f};
    static final float[] LEAF_B   = {0.27f, 0.38f, 0.18f};
    static final float[] LEAF_T   = {0.46f, 0.52f, 0.24f};
    static final float[] SLIT     = {0.05f, 0.07f, 0.09f};
    static final float[] MOUTH    = {0.07f, 0.03f, 0.05f};
    static final float[] DOT      = {0.45f, 0.78f, 1.00f};
    static final float[] BONE     = {0.86f, 0.83f, 0.72f};
    static final float[] HIT  = {0.95f, 0.30f, 0.22f};
    static final float[] EYE_CALM  = {0.95f, 0.75f, 0.30f};
    static final float[] EYE_CURIO = {1.00f, 0.95f, 0.50f};
    static final float[] EYE_WARY  = {1.00f, 0.98f, 0.80f};
    static final float[] EYE_FEAR  = {0.70f, 0.85f, 1.00f};
    static final float[] EYE_ANGER = {1.00f, 0.15f, 0.06f};
    static final float[] PUPIL = {0.02f, 0.02f, 0.03f};
    static final float[] FLUID = {0.10f, 0.14f, 0.18f};
    static final float[] ROCK  = {0.46f, 0.45f, 0.43f};
    static final float[] ROCK2 = {0.38f, 0.37f, 0.36f};
    static final float[] WOOD  = {0.38f, 0.27f, 0.16f};
    static final float[] OTHER = {0.55f, 0.50f, 0.38f};

    private final float[] skin = new float[3], skinLt = new float[3], skinDk = new float[3], belly = new float[3];
    private final float[] frill = new float[3], crest = new float[3], crestT = new float[3], eye = new float[3];
    private final float[] tmp = new float[3], tmp2 = new float[3];
    private int lod;           // 0 cerca, 1 media, 2 lejos
    private boolean far;       // lod >= 1

    // cabeza: origen y ejes (derecha, arriba, adelante)
    private float hX, hY, hZ, rX, rY, rZ, uX, uY, uZ, fX, fY, fZ, hsc = 1f;
    private float t0, t1, t2;
    // IK
    private float jX, jY, jZ, eX, eY, eZ;
    // mano libre (para el objeto sostenido)
    private float wX, wY, wZ, fdX, fdY, fdZ;

    // estaciones del cuerpo (pelvis -> hombros -> cuello -> nuca)
    private static final int MS = 12;
    private final float[] sx = new float[MS], sy = new float[MS], sz = new float[MS];
    private final float[] sa = new float[MS], sb = new float[MS];
    private final float[] Tx = new float[MS], Ty = new float[MS], Tz = new float[MS];
    private final float[] Ux = new float[MS], Uy = new float[MS], Uz = new float[MS];
    private final float[] Rx = new float[MS], Ry = new float[MS], Rz = new float[MS];
    private int ns;
    private float dhx, dhy, dhz;   // direccion dorsal de referencia

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }
    private static float clamp(float v, float lo, float hi) { return v < lo ? lo : (v > hi ? hi : v); }
    private static void mix(float[] dst, float[] b, float t) {
        for (int i = 0; i < 3; i++) dst[i] += (b[i] - dst[i]) * t;
    }
    private int sgm(int s) { return lod == 0 ? s : (lod == 1 ? Math.max(4, s - 2) : Math.max(4, s - 3)); }

    /** IK de dos huesos (como siempre): deja el codo/rodilla en j* y el extremo en e*. */
    private void ik(float sx_, float sy_, float sz_, float tx, float ty, float tz,
                    float l1, float l2, float px, float py, float pz) {
        float dx = tx - sx_, dy = ty - sy_, dz = tz - sz_;
        float D = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        float maxD = (l1 + l2) * 0.999f;
        if (D > maxD) { float k = maxD / D; dx *= k; dy *= k; dz *= k; D = maxD; }
        if (D < 0.06f) { D = 0.06f; if (dx == 0f && dy == 0f && dz == 0f) dy = -0.06f; }
        eX = sx_ + dx; eY = sy_ + dy; eZ = sz_ + dz;
        float ux = dx / D, uy = dy / D, uz = dz / D;
        float a = (l1 * l1 - l2 * l2 + D * D) / (2f * D);
        float h = (float) Math.sqrt(Math.max(0f, l1 * l1 - a * a));
        float dot = px * ux + py * uy + pz * uz;
        float qx = px - ux * dot, qy = py - uy * dot, qz = pz - uz * dot;
        float ql = (float) Math.sqrt(qx * qx + qy * qy + qz * qz);
        if (ql < 1e-4f) { qx = uy; qy = -ux; qz = 0f; ql = (float) Math.sqrt(qx * qx + qy * qy); if (ql < 1e-4f) { qx = 1f; qy = 0f; ql = 1f; } }
        qx /= ql; qy /= ql; qz /= ql;
        jX = sx_ + ux * a + qx * h;
        jY = sy_ + uy * a + qy * h;
        jZ = sz_ + uz * a + qz * h;
    }

    /** Punto local de la cabeza -> coordenadas del modelo (en t0,t1,t2). */
    private void hl(float lx, float ly, float lz) {
        t0 = hX + (rX * lx + uX * ly + fX * lz) * hsc;
        t1 = hY + (rY * lx + uY * ly + fY * lz) * hsc;
        t2 = hZ + (rZ * lx + uZ * ly + fZ * lz) * hsc;
    }
    private void hpt(float lx, float ly, float lz, float ra, float rb) {
        hl(lx, ly, lz);
        S.pt(t0, t1, t2, ra * hsc, rb * hsc);
    }

    // ---------------------------------------------------------------- construccion

    public void build(java.util.List<N> list, float px, float py, float pz) {
        mb.clear();
        for (int i = 0; i < list.size(); i++) {
            N n = list.get(i);
            float rx = World.wrapD(n.x - px);
            float ry = n.y - py;
            float rz = World.wrapD(n.z - pz);
            float d2 = rx * rx + rz * rz;
            if (d2 > Nativos.DRAW_DIST2) continue;
            if (!com.lexus.umbratum.models.MeshBuf.sphereVisible(rx, ry + 1f, rz, 3.5f)) continue;   // fuera del frustum
            lod = d2 > 52f * 52f ? 2 : (d2 > 26f * 26f ? 1 : 0);
            far = lod >= 1;
            palette(n);
            if (n.dead) {
                drawCorpse(n, rx, ry, rz);
                continue;
            }
            S.begin(rx, ry, rz, n.yaw, scaleOf(n));
            drawLive(n);
        }
    }

    private float scaleOf(N n) {
        if (n.maturity < 0.5f) return 0.40f + 0.60f * n.maturity;
        if (n.maturity < 1f)   return 0.70f + 0.30f * ((n.maturity - 0.5f) / 0.5f);
        return n.male ? 1.0f : 0.92f;
    }

    /** Colores del individuo: tono de piel segun semilla, estado de animo en los ojos y las branquias. */
    private void palette(N n) {
        float v = MeshBuf.rnd(n.seed, 3);
        float tone = 0.92f + 0.16f * MeshBuf.rnd(n.seed, 5);
        float flash = n.dead ? 0f : n.hitFlash * 0.7f;
        if (v < 0.5f) Skin.mix(skin, SK_SLATE, SK_MOSS, v * 2f); else Skin.mix(skin, SK_MOSS, SK_PLUM, (v - 0.5f) * 2f);
        for (int i = 0; i < 3; i++) {
            skin[i] *= tone;
            skinLt[i] = Math.min(1f, skin[i] * 1.35f);
            skinDk[i] = skin[i] * 0.55f;
            belly[i] = skin[i] + (BELLY_LT[i] * tone - skin[i]) * 0.42f;
            frill[i] = n.male ? FRILL_M[i] : FRILL_F[i];
            crest[i] = CREST_R[i]; crestT[i] = CREST_T[i];
        }
        if (flash > 0f) {
            mix(skin, HIT, flash); mix(skinLt, HIT, flash); mix(skinDk, HIT, flash); mix(belly, HIT, flash);
            mix(frill, HIT, flash);
        }
        eye[0] = EYE_CALM[0]; eye[1] = EYE_CALM[1]; eye[2] = EYE_CALM[2];
        mix(eye, EYE_CURIO, clamp(n.curio * 0.9f, 0f, 1f));
        mix(eye, EYE_WARY,  clamp(n.wary * 0.7f, 0f, 1f));
        mix(eye, EYE_FEAR,  clamp(n.fear, 0f, 1f));
        mix(eye, EYE_ANGER, clamp(n.anger, 0f, 1f));
    }

    // ---------------------------------------------------------------- cuerpo vivo

    private void drawLive(N n) {
        final float up = n.up, cr = n.crouch, mv = n.moveAmt;
        final float bob = (float) Math.sin(n.walkPhase * 2f) * 0.025f * mv * (1f - 0.5f * up);
        final float breath = (float) Math.sin(n.breathe) * 0.012f;
        final float call = n.callAnim;
        final float stride = (0.34f - 0.12f * up) * mv;
        final float ph = n.walkPhase;
        n.bodyBob = bob;

        // esqueleto (identico al de siempre)
        float pelY = lerp(lerp(0.60f, 0.72f, up), 0.38f, cr) + bob;
        float pelZ = lerp(-0.30f, -0.05f, up) - 0.06f * cr;
        float shY  = lerp(lerp(0.80f, 1.40f, up), 0.52f, cr) + bob * 0.6f + breath + 0.04f * call;
        float shZ  = lerp(0.34f, 0.04f, up) + 0.24f * cr * (1f - up);
        float s1y  = (pelY + shY) * 0.5f + 0.07f * (1f - up) + 0.03f;
        float s1z  = (pelZ + shZ) * 0.5f - 0.03f * (1f - up);

        // direccion dorsal: arriba en cuadrupedo, hacia atras erguido
        dhx = 0f; dhy = 1f - up * 0.95f; dhz = -up;
        float dl = (float) Math.sqrt(dhy * dhy + dhz * dhz); dhy /= dl; dhz /= dl;

        float sizeK = n.male ? 1.06f : 0.96f;
        // ---- cabeza y cuello (posicion), antes del cuerpo porque el cuerpo termina en la nuca
        float hs = 1.22f + 0.30f * (1f - Math.min(1f, n.maturity));
        float hyaw = clamp(n.headYaw, -1.3f, 1.3f);
        float pit = clamp(0.04f - 0.8f * n.headPitch + 0.55f * n.examine - 0.25f * cr - 0.3f * call, -0.9f, 0.9f);
        float na = lerp(1.15f, 0.15f, up) + 0.2f * cr * (1f - up);
        float nyaw = hyaw * 0.6f;
        float nl = 0.26f * hs;
        float nbY = shY + 0.07f + 0.05f * up, nbZ = shZ + 0.10f * (1f - up) + 0.02f;
        float shiv = n.fear > 0.5f ? (float) Math.sin(n.breathe * 9f) * 0.012f * n.fear : 0f;
        hX = shiv + (float) Math.sin(na) * (float) Math.sin(nyaw) * nl;
        hY = nbY + (float) Math.cos(na) * nl;
        hZ = nbZ + (float) Math.sin(na) * (float) Math.cos(nyaw) * nl;
        float sny = (float) Math.sin(hyaw), cny = (float) Math.cos(hyaw);
        float sp = (float) Math.sin(pit), cp = (float) Math.cos(pit);
        rX = cny;       rY = 0f;  rZ = -sny;
        fX = sny * cp;  fY = -sp; fZ = cny * cp;
        uX = sny * sp;  uY = cp;  uZ = cny * sp;
        hsc = hs;

        // ---- estaciones del cuerpo
        buildStations(pelY, pelZ, shY, shZ, s1y, s1z, nbY, nbZ, sizeK, breath, n, false);
        emitBody(n);
        if (lod < 2) emitCrest(n);
        if (lod < 2) emitCape(n, false);
        if (lod == 0) { emitSlits(); emitDots(n); }
        if (n.chief) emitCollar();
        drawHead(n, false);

        // ---- extremidades
        wX = wY = wZ = 0f; fdX = 0f; fdY = -1f; fdZ = 0f;
        drawArm(n, +1, shY, shZ, stride, ph);
        drawArm(n, -1, shY, shZ, stride, ph + (float) Math.PI);
        drawLeg(n, +1, pelY, pelZ, stride, ph + (float) Math.PI);
        drawLeg(n, -1, pelY, pelZ, stride, ph);

        drawHeld(n);
    }

    /** Rellena las estaciones del cuerpo: pelvis, vientre, torax, hombros, base del cuello, nuca. */
    private void buildStations(float pelY, float pelZ, float shY, float shZ, float s1y, float s1z,
                               float nbY, float nbZ, float k, float breath, N n, boolean corpse) {
        // curva cuadratica que pasa por (s1) en el punto medio
        float p0y = pelY, p0z = pelZ, p1y = shY, p1z = shZ;
        float cy = 2f * s1y - 0.5f * (p0y + p1y), cz = 2f * s1z - 0.5f * (p0z + p1z);
        final float[] TS = {0f, 0.14f, 0.32f, 0.52f, 0.70f, 0.86f, 1f};
        final float[] RA = {0.150f, 0.160f, 0.172f, 0.205f, 0.228f, 0.232f, 0.195f};   // lateral
        final float[] RB = {0.130f, 0.150f, 0.150f, 0.152f, 0.146f, 0.135f, 0.124f};   // dorso-ventral
        ns = 0;
        for (int i = 0; i < TS.length; i++) {
            float t = TS[i], u = 1f - t;
            sx[ns] = 0f;
            sy[ns] = u * u * p0y + 2f * u * t * cy + t * t * p1y;
            sz[ns] = u * u * p0z + 2f * u * t * cz + t * t * p1z;
            float b = (i >= 3 && i <= 5) ? breath * 1.6f : 0f;
            sa[ns] = RA[i] * k + b;
            sb[ns] = RB[i] * k + b * 0.6f;
            ns++;
        }
        // cuello: base y nuca
        float hbx = hX - fX * 0.075f * hsc, hby = hY - fY * 0.075f * hsc, hbz = hZ - fZ * 0.075f * hsc;
        sx[ns] = 0f; sy[ns] = nbY; sz[ns] = nbZ; sa[ns] = 0.135f * k; sb[ns] = 0.122f * k; ns++;
        sx[ns] = (sx[ns - 1] + hbx) * 0.5f; sy[ns] = (nbY + hby) * 0.5f; sz[ns] = (nbZ + hbz) * 0.5f;
        sa[ns] = 0.112f * k; sb[ns] = 0.106f * k; ns++;
        sx[ns] = hbx; sy[ns] = hby; sz[ns] = hbz; sa[ns] = 0.100f * k; sb[ns] = 0.095f * k; ns++;
        frames();
    }

    private void frames() {
        for (int i = 0; i < ns; i++) {
            int i0 = i > 0 ? i - 1 : 0, i1 = i < ns - 1 ? i + 1 : ns - 1;
            float tx = sx[i1] - sx[i0], ty = sy[i1] - sy[i0], tz = sz[i1] - sz[i0];
            float tl = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
            if (tl < 1e-7f) { tx = 0f; ty = 0f; tz = 1f; tl = 1f; }
            tx /= tl; ty /= tl; tz /= tl;
            float d = dhx * tx + dhy * ty + dhz * tz;
            float ux = dhx - tx * d, uy = dhy - ty * d, uz = dhz - tz * d;
            float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
            if (ul < 1e-3f) { ux = 0f; uy = 1f; uz = 0f; ul = 1f; }
            ux /= ul; uy /= ul; uz /= ul;
            Tx[i] = tx; Ty[i] = ty; Tz[i] = tz;
            Ux[i] = ux; Uy[i] = uy; Uz[i] = uz;
            Rx[i] = uy * tz - uz * ty; Ry[i] = uz * tx - ux * tz; Rz[i] = ux * ty - uy * tx;
        }
    }

    private void emitBody(N n) {
        S.jitter = 0.10f; S.salt = n.seed;
        S.pathBegin();
        for (int i = 0; i < ns; i++) S.pt(sx[i], sy[i], sz[i], sa[i], sb[i]);
        S.tubeEnd(sgm(9), dhx, dhy, dhz, skin, belly, null, 0f, 2, 0);
        S.jitter = 0.05f;
    }

    /** Cresta dorsal: dientes de membrana desde la cabeza hasta la parte baja de la espalda. */
    private void emitCrest(N n) {
        float cs = (0.55f + 0.75f * n.anger + 0.25f * n.fear + 0.25f * n.callAnim)
                 * (n.male ? 1.25f : 0.85f) * (n.maturity < 1f ? 0.7f : 1f) * (n.chief ? 1.25f : 1f);
        // estaciones: 1..ns-1 (torso alto, hombros, cuello, nuca)
        final float[] H = {0f, 0.05f, 0.08f, 0.115f, 0.13f, 0.12f, 0.10f, 0.12f, 0.10f, 0.06f};
        int m = lod == 0 ? 1 : 2;
        float pbx = 0, pby = 0, pbz = 0; boolean has = false;
        for (int i = 1; i < ns; i += m) {
            float h = H[Math.min(i, H.length - 1)] * cs;
            float bx = sx[i] + Ux[i] * sb[i] * 0.96f, by = sy[i] + Uy[i] * sb[i] * 0.96f, bz = sz[i] + Uz[i] * sb[i] * 0.96f;
            if (has) {
                // diente entre la estacion anterior y esta, con la punta sobre la anterior
                float tx = pbx + (bx - pbx) * 0.30f + Ux[i] * h * 0.9f;
                float ty = pby + (by - pby) * 0.30f + Uy[i] * h * 0.9f;
                float tz = pbz + (bz - pbz) * 0.30f + Uz[i] * h * 0.9f;
                S.blade(pbx, pby, pbz, bx, by, bz, tx, ty, tz, crest, crest, crestT);
            }
            pbx = bx; pby = by; pbz = bz; has = true;
        }
    }

    /** Capa de hojas impermeables sobre hombros y espalda. */
    private void emitCape(N n, boolean corpse) {
        final float[] TH = {-1.55f, -0.78f, 0f, 0.78f, 1.55f};
        int rows = lod == 0 ? 3 : 2;
        float sway = (float) Math.sin(n.breathe * 0.9f) * 0.02f;
        for (int r = 0; r < rows; r++) {
            int top = 6 - r * 2;         // 6 hombros, 4 torax
            int bot = top - 2;
            if (bot < 0) bot = 0;
            for (int j = 0; j < TH.length; j++) {
                float th = TH[j];
                float c0 = (float) Math.cos(th - 0.34f), s0 = (float) Math.sin(th - 0.34f);
                float c1 = (float) Math.cos(th + 0.34f), s1 = (float) Math.sin(th + 0.34f);
                float cm = (float) Math.cos(th), smn = (float) Math.sin(th);
                float o = 1.10f + 0.04f * r, fo = 1.34f + 0.10f * r;
                float ax = sx[top] + Rx[top] * s0 * sa[top] * o + Ux[top] * c0 * sb[top] * o;
                float ay = sy[top] + Ry[top] * s0 * sa[top] * o + Uy[top] * c0 * sb[top] * o;
                float az = sz[top] + Rz[top] * s0 * sa[top] * o + Uz[top] * c0 * sb[top] * o;
                float bx = sx[top] + Rx[top] * s1 * sa[top] * o + Ux[top] * c1 * sb[top] * o;
                float by = sy[top] + Ry[top] * s1 * sa[top] * o + Uy[top] * c1 * sb[top] * o;
                float bz = sz[top] + Rz[top] * s1 * sa[top] * o + Uz[top] * c1 * sb[top] * o;
                float cx_ = sx[bot] + Rx[bot] * s1 * sa[bot] * fo + Ux[bot] * c1 * sb[bot] * fo;
                float cy_ = sy[bot] + Ry[bot] * s1 * sa[bot] * fo + Uy[bot] * c1 * sb[bot] * fo;
                float cz_ = sz[bot] + Rz[bot] * s1 * sa[bot] * fo + Uz[bot] * c1 * sb[bot] * fo;
                float dx = sx[bot] + Rx[bot] * s0 * sa[bot] * fo + Ux[bot] * c0 * sb[bot] * fo;
                float dy = sy[bot] + Ry[bot] * s0 * sa[bot] * fo + Uy[bot] * c0 * sb[bot] * fo;
                float dz = sz[bot] + Rz[bot] * s0 * sa[bot] * fo + Uz[bot] * c0 * sb[bot] * fo;
                // punta de la hoja
                int tp = Math.max(0, bot - 1);
                float px = sx[tp] + Rx[tp] * smn * sa[tp] * fo * 1.05f + Ux[tp] * cm * sb[tp] * fo * 1.05f + sway * (j - 2);
                float py = sy[tp] + Ry[tp] * smn * sa[tp] * fo * 1.05f + Uy[tp] * cm * sb[tp] * fo * 1.05f;
                float pz = sz[tp] + Rz[tp] * smn * sa[tp] * fo * 1.05f + Uz[tp] * cm * sb[tp] * fo * 1.05f;
                float[] lc = ((j + r) & 1) == 0 ? LEAF_A : LEAF_B;
                S.panel(ax, ay, az, bx, by, bz, cx_, cy_, cz_, dx, dy, dz, lc, lc);
                S.blade(dx, dy, dz, cx_, cy_, cz_, px, py, pz, lc, lc, LEAF_T);
            }
        }
    }

    /** Hendiduras branquiales en los costados del torax. */
    private void emitSlits() {
        for (int sd = -1; sd <= 1; sd += 2) {
            for (int k = 0; k < 3; k++) {
                int i = 3 + (k == 2 ? 1 : 0);
                float t = 0.25f + 0.25f * k;
                float cx = sx[i] + Tx[i] * (k - 1) * 0.045f, cy = sy[i] + Ty[i] * (k - 1) * 0.045f, cz = sz[i] + Tz[i] * (k - 1) * 0.045f;
                float px = cx + Rx[i] * sd * sa[i] * 1.012f + Ux[i] * sb[i] * (-0.10f);
                float py = cy + Ry[i] * sd * sa[i] * 1.012f + Uy[i] * sb[i] * (-0.10f);
                float pz = cz + Rz[i] * sd * sa[i] * 1.012f + Uz[i] * sb[i] * (-0.10f);
                float hu = 0.040f, ht = 0.007f;
                S.panel(px + Ux[i] * hu - Tx[i] * ht, py + Uy[i] * hu - Ty[i] * ht, pz + Uz[i] * hu - Tz[i] * ht,
                        px + Ux[i] * hu + Tx[i] * ht, py + Uy[i] * hu + Ty[i] * ht, pz + Uz[i] * hu + Tz[i] * ht,
                        px - Ux[i] * hu + Tx[i] * ht, py - Uy[i] * hu + Ty[i] * ht, pz - Uz[i] * hu + Tz[i] * ht,
                        px - Ux[i] * hu - Tx[i] * ht, py - Uy[i] * hu - Ty[i] * ht, pz - Uz[i] * hu - Tz[i] * ht,
                        SLIT, SLIT);
            }
        }
    }

    /** Puntos bioluminiscentes a lo largo del lomo: se avivan con la llamada y la ira. */
    private void emitDots(N n) {
        float k = 0.35f + 0.65f * clamp(n.callAnim + n.anger + 0.4f * n.fear, 0f, 1f);
        tmp[0] = DOT[0] * k; tmp[1] = DOT[1] * k; tmp[2] = DOT[2] * k;
        S.glow = true;
        for (int i = 2; i <= 6; i++) {
            float r = 0.011f + (i == 4 ? 0.003f : 0f);
            S.gem(sx[i] + Ux[i] * sb[i] * 1.01f + Rx[i] * 0.045f, sy[i] + Uy[i] * sb[i] * 1.01f + Ry[i] * 0.045f,
                  sz[i] + Uz[i] * sb[i] * 1.01f + Rz[i] * 0.045f, r, tmp);
            S.gem(sx[i] + Ux[i] * sb[i] * 1.01f - Rx[i] * 0.045f, sy[i] + Uy[i] * sb[i] * 1.01f - Ry[i] * 0.045f,
                  sz[i] + Uz[i] * sb[i] * 1.01f - Rz[i] * 0.045f, r, tmp);
        }
        S.glow = false;
    }

    /** Collar de colmillos del cacique. */
    private void emitCollar() {
        int i = 7;
        for (int j = 0; j < 9; j++) {
            float th = -2.4f + j * 0.60f;
            float c = (float) Math.cos(th), s = (float) Math.sin(th);
            float bx = sx[i] + (Rx[i] * s * sa[i] + Ux[i] * c * sb[i]) * 1.06f;
            float by = sy[i] + (Ry[i] * s * sa[i] + Uy[i] * c * sb[i]) * 1.06f;
            float bz = sz[i] + (Rz[i] * s * sa[i] + Uz[i] * c * sb[i]) * 1.06f;
            float len = 0.055f - 0.012f * Math.abs(j - 4) / 4f * 2f;
            S.cone(bx, by, bz, bx - Tx[i] * len + (Rx[i] * s + Ux[i] * c) * 0.02f,
                   by - Ty[i] * len + (Ry[i] * s + Uy[i] * c) * 0.02f,
                   bz - Tz[i] * len + (Rz[i] * s + Uz[i] * c) * 0.02f, 0.011f, 3, BONE, BONE);
        }
    }

    // ---------------------------------------------------------------- cabeza

    private void drawHead(N n, boolean dead) {
        float anger = n.anger, fear = n.fear;
        float open = dead ? 0.03f : clamp(n.callAnim * 0.14f + anger * 0.02f, 0f, 0.16f);
        S.jitter = 0.08f; S.salt = n.seed + 11;

        // craneo + hocico: un solo volumen ancho, bajo y romo (como un anfibio, no como un primate)
        S.pathBegin();
        hpt(0f, 0.020f, -0.110f, 0.095f, 0.090f);
        hpt(0f, 0.025f, -0.035f, 0.150f, 0.112f);
        hpt(0f, 0.012f,  0.045f, 0.152f, 0.104f);
        hpt(0f, -0.006f, 0.110f, 0.122f, 0.076f);
        hpt(0f, -0.022f, 0.162f, 0.090f, 0.056f);
        hpt(0f, -0.030f, 0.196f, 0.062f, 0.045f);
        S.tubeEnd(sgm(10), uX, uY, uZ, skin, belly, null, 0f, 2, 2);

        // mandibula (se abre al llamar)
        S.pathBegin();
        hpt(0f, -0.078f, -0.010f, 0.082f, 0.026f);
        hpt(0f, -0.082f - open * 0.30f, 0.075f, 0.080f, 0.024f);
        hpt(0f, -0.080f - open * 1.00f, 0.172f, 0.058f, 0.019f);
        S.tubeEnd(sgm(8), uX, uY, uZ, belly, belly, null, 0f, 1, 2);
        // interior de la boca (linea oscura entre los labios)
        S.pathBegin();
        hpt(0f, -0.054f, 0.020f, 0.080f, 0.012f + open * 0.5f);
        hpt(0f, -0.056f, 0.185f, 0.056f, 0.010f + open * 0.5f);
        S.tubeEnd(4, uX, uY, uZ, MOUTH, MOUTH, null, 0f, 0, 0);
        S.jitter = 0.05f;

        if (lod == 0) {
            // rendijas nasales
            hl(0.022f, -0.012f, 0.228f); float nxl = t0, nyl = t1, nzl = t2;
            S.sphere(nxl, nyl, nzl, 0.0085f * hsc, 4, 3, SLIT);
            hl(-0.022f, -0.012f, 0.228f); S.sphere(t0, t1, t2, 0.0085f * hsc, 4, 3, SLIT);
        }

        // ---- ojos grandes: brillan con el estado de animo
        float es = 1f + 0.30f * fear - 0.10f * anger;
        float sq = 1f - 0.40f * anger;
        for (int sd = -1; sd <= 1; sd += 2) {
            hl(sd * 0.108f, 0.066f, 0.050f);
            float ex = t0, ey = t1, ez = t2;
            float er = 0.046f * hsc;
            if (dead) {
                S.ball(ex, ey, ez, fX, fY, fZ, uX, uY, uZ, er * 0.8f, er * 0.25f, er * 0.8f, 6, 4, skinDk, skinDk);
            } else {
                S.glow = true;
                S.ball(ex, ey, ez, fX, fY, fZ, uX, uY, uZ, er * es, er * es * sq, er * es, sgm(8), lod == 0 ? 5 : 3, eye, eye);
                S.glow = false;
                if (lod == 0) {
                    float pr = (0.011f + 0.007f * fear) * hsc;
                    S.ball(ex + fX * er * 0.88f, ey + fY * er * 0.88f, ez + fZ * er * 0.88f, fX, fY, fZ, uX, uY, uZ,
                           pr * 0.5f, pr * 2.4f * sq, pr * 0.9f, 5, 3, PUPIL, PUPIL);
                }
                // parpado: baja con la ira, sube con el miedo
                float lid = 0.020f * hsc - 0.020f * hsc * anger + 0.008f * hsc * fear;
                S.ball(ex - fX * er * 0.12f + uX * lid, ey - fY * er * 0.12f + uY * lid, ez - fZ * er * 0.12f + uZ * lid,
                       fX, fY, fZ, uX, uY, uZ, er * 1.02f, er * 0.86f, er * 1.06f, sgm(7), 3, skin, skin);
            }
        }

        // ---- branquias externas (tres frondas por lado)
        float flare = clamp(0.35f * anger + 0.30f * fear + 0.60f * n.callAnim + 0.20f * n.curio, 0f, 1.2f);
        float gk = (n.male ? 1.2f : 0.95f) * (n.maturity < 1f ? 0.8f : 1f) * (1f + 0.5f * flare);
        if (dead) { flare = -0.5f; gk *= 0.7f; }
        int fr = lod == 0 ? 3 : 2;
        for (int sd = -1; sd <= 1; sd += 2) {
            for (int k = 0; k < fr; k++) {
                float by = 0.040f - 0.030f * k;
                hl(sd * 0.125f, by + 0.01f, -0.060f - 0.014f * k);
                float bx = t0, byy = t1, bz = t2;
                // direccion: hacia atras y afuera; se abre con 'flare'
                float dx = sd * (0.45f + 0.65f * flare) * 1f, dy = 0.28f + 0.10f * (1 - k) + 0.30f * flare, dz = -0.65f + 0.35f * flare;
                float dn = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
                dx /= dn; dy /= dn; dz /= dn;
                float ldx = (rX * dx + uX * dy + fX * dz), ldy = (rY * dx + uY * dy + fY * dz), ldz = (rZ * dx + uZ * dy + fZ * dz);
                float len = (0.18f - 0.026f * k) * gk * hsc;
                float wob = (float) Math.sin(n.breathe * 2.2f + k * 1.3f + sd) * 0.012f;
                int blades = lod == 0 ? 6 : 3;
                for (int b = 0; b < blades; b++) {
                    float w = blades == 1 ? 0f : (b - (blades - 1) * 0.5f) / ((blades - 1) * 0.5f);
                    float tx = bx + ldx * len * (1f - 0.18f * Math.abs(w)) + uX * w * len * 0.40f * (1f + flare) + wob * w;
                    float ty = byy + ldy * len * (1f - 0.18f * Math.abs(w)) + uY * w * len * 0.40f * (1f + flare) + wob;
                    float tz = bz + ldz * len * (1f - 0.18f * Math.abs(w)) + uZ * w * len * 0.40f * (1f + flare) + wob * w;
                    float hw = 0.030f * hsc;
                    S.blade(bx - uX * hw, byy - uY * hw, bz - uZ * hw, bx + uX * hw, byy + uY * hw, bz + uZ * hw,
                            tx, ty, tz, skin, skin, frill);
                }
                if (lod == 0 && flare > 0.35f && k == 1) {
                    tmp[0] = frill[0] * 1.5f; tmp[1] = frill[1] * 1.4f; tmp[2] = frill[2] * 1.5f;
                    S.glow = true;
                    S.gem(bx + ldx * len * 1.02f, byy + ldy * len * 1.02f, bz + ldz * len * 1.02f, 0.011f * hsc, tmp);
                    S.glow = false;
                }
            }
        }
    }

    // ---------------------------------------------------------------- extremidades

    private void drawArm(N n, int side, float shY, float shZ, float stride, float ph) {
        final float up = n.up, cr = n.crouch, mv = n.moveAmt;
        float sx_ = side * 0.27f * (n.male ? 1.05f : 0.95f);
        float sw = (float) Math.sin(ph), lift = Math.max(0f, (float) Math.cos(ph));

        float qx_ = side * 0.30f, qy_ = 0.05f + lift * 0.16f * mv, qz_ = shZ + 0.30f + 0.14f * cr + sw * stride;
        float ex = side * 0.34f, ey = shY - 0.78f + lift * 0.06f * mv, ez = shZ + 0.02f + sw * stride * 0.7f;
        float tx = lerp(qx_, ex, up), ty = lerp(qy_, ey, up), tz = lerp(qz_, ez, up);
        float grip = lerp(0.8f, 0.3f, up);

        if (n.armRaise > 0.01f) {
            float w = n.armRaise;
            float ax = side * 0.62f, ay = shY + 0.34f + (float) Math.sin(n.breathe * 9f) * 0.05f * n.callAnim, az = shZ + 0.12f;
            tx = lerp(tx, ax, w); ty = lerp(ty, ay, w); tz = lerp(tz, az, w);
            grip = lerp(grip, 0.9f, w);
        }
        if (n.attackAnim > 0f) {
            float bx = tx, by = ty, bz = tz;
            float s = 1f - n.attackAnim;
            float hx = side * 0.40f, hy = shY + 0.50f, hz = shZ - 0.10f;
            float fx = side * 0.18f, fy = Math.max(0.10f, shY - 0.55f), fz = shZ + 0.75f;
            if (s < 0.35f) {
                float w = s / 0.35f;
                tx = lerp(bx, hx, w); ty = lerp(by, hy, w); tz = lerp(bz, hz, w);
            } else {
                float p = (s - 0.35f) / 0.65f;
                float a = clamp(p * 4f, 0f, 1f), back = clamp((p - 0.3f) / 0.7f, 0f, 1f);
                float sx2 = lerp(hx, fx, a), sy2 = lerp(hy, fy, a), sz2 = lerp(hz, fz, a);
                tx = lerp(sx2, bx, back); ty = lerp(sy2, by, back); tz = lerp(sz2, bz, back);
            }
            grip = 0.9f;
        }

        boolean free = side == n.handSide;
        boolean curlUp = false;
        if (free) {
            if (n.hold >= 0) {
                tx = side * 0.22f; ty = shY - 0.28f; tz = shZ + 0.34f;
                grip = 1f; curlUp = true;
            }
            if (n.examine > 0f) {
                hl(side * 0.05f, -0.17f, 0.27f);
                tx = lerp(tx, t0, n.examine); ty = lerp(ty, t1, n.examine); tz = lerp(tz, t2, n.examine);
            }
            if (n.reach > 0f) {
                float w = n.reach;
                tx = lerp(tx, side * 0.14f, w); ty = lerp(ty, 0.04f, w); tz = lerp(tz, 0.78f, w);
                grip = lerp(grip, 0.1f, w);
            }
            if (n.throwAnim > 0f) {
                float t = n.throwAnim;
                float bx = tx, by = ty, bz = tz;
                float wx = side * 0.30f, wy = shY + 0.42f, wz = shZ - 0.40f;
                float fx = side * 0.18f, fy = shY + 0.05f, fz = shZ + 0.80f;
                if (t < 0.55f)      { float w = t / 0.55f;          tx = lerp(bx, wx, w); ty = lerp(by, wy, w); tz = lerp(bz, wz, w); }
                else if (t < 0.75f) { float w = (t - 0.55f) / 0.2f; tx = lerp(wx, fx, w); ty = lerp(wy, fy, w); tz = lerp(wz, fz, w); }
                else                { float w = (t - 0.75f) / 0.25f; tx = lerp(fx, bx, w); ty = lerp(fy, by, w); tz = lerp(fz, bz, w); }
            }
        }

        ik(sx_, shY, shZ, tx, ty, tz, 0.42f, 0.46f, side * 0.30f, -0.1f, -1f);
        float elx = jX, ely = jY, elz = jZ, wx = eX, wy = eY, wz = eZ;

        // hombro (deltoides) + brazo en un solo tubo continuo, delgado y largo
        S.jitter = 0.08f; S.salt = n.seed + side * 5;
        float k = n.male ? 1f : 0.92f;
        S.sphere(sx_ * 0.97f, shY - 0.01f, shZ, 0.088f * k, sgm(7), 4, skin);
        S.pathBegin();
        S.pt(sx_, shY, shZ, 0.078f * k, 0.074f * k);
        S.pt(lerp(sx_, elx, 0.45f), lerp(shY, ely, 0.45f), lerp(shZ, elz, 0.45f), 0.072f * k, 0.068f * k);
        S.pt(elx, ely, elz, 0.056f * k, 0.054f * k);
        S.pt(lerp(elx, wx, 0.30f), lerp(ely, wy, 0.30f), lerp(elz, wz, 0.30f), 0.060f * k, 0.056f * k);
        S.pt(wx, wy, wz, 0.036f * k, 0.032f * k);
        S.tubeEnd(sgm(7), side * 0.5f, 0.6f, -0.4f, skin, skinLt, null, 0f, 0, 1);
        S.jitter = 0.05f;

        float fx = wx - elx, fy = wy - ely, fz = wz - elz;
        float fl = (float) Math.sqrt(fx * fx + fy * fy + fz * fz);
        if (fl < 1e-4f) { fx = 0f; fy = -1f; fz = 0f; } else { fx /= fl; fy /= fl; fz /= fl; }
        drawHand(side, wx, wy, wz, fx, fy, fz, grip, curlUp);
        if (free) { wX = wx; wY = wy; wZ = wz; fdX = fx; fdY = fy; fdZ = fz; }
    }

    /** Mano palmeada: palma plana, tres dedos largos y membrana entre ellos. */
    private void drawHand(int side, float wx, float wy, float wz, float fx, float fy, float fz, float grip, boolean curlUp) {
        float px = wx + fx * 0.045f, py = wy + fy * 0.045f, pz = wz + fz * 0.045f;
        S.ball(px, py, pz, fx, fy, fz, -side * 0.9f, 0.3f, 0.1f, 0.068f, 0.024f, 0.060f, sgm(7), 3, skin, skinLt);
        if (far) return;
        // eje lateral de la mano
        float lx = fz, lz = -fx;
        float ll = (float) Math.sqrt(lx * lx + lz * lz);
        if (ll < 1e-3f) { lx = 1f; lz = 0f; } else { lx /= ll; lz /= ll; }
        float cyv = curlUp ? 1f : -1f;
        float ox = px + fx * 0.055f, oy = py + fy * 0.055f, oz = pz + fz * 0.055f;
        float pBx = 0, pBy = 0, pBz = 0, pMx = 0, pMy = 0, pMz = 0;
        for (int i = -1; i <= 1; i++) {
            float bx = ox + lx * 0.044f * i, by = oy, bz = oz + lz * 0.044f * i;
            float d0x = fx + lx * 0.20f * i, d0y = fy, d0z = fz + lz * 0.16f * i;
            float d1x = fx * (1f - 0.8f * grip), d1y = fy * (1f - 0.8f * grip) + cyv * 0.9f * grip, d1z = fz * (1f - 0.8f * grip);
            float mx = bx + d0x * 0.070f, my = by + d0y * 0.070f, mz = bz + d0z * 0.070f;
            float dl = (float) Math.sqrt(d1x * d1x + d1y * d1y + d1z * d1z);
            if (dl < 1e-4f) continue;
            d1x /= dl; d1y /= dl; d1z /= dl;
            float tx = mx + d1x * 0.068f, ty = my + d1y * 0.068f, tz = mz + d1z * 0.068f;
            S.pathBegin();
            S.pt(bx, by, bz, 0.020f, 0.017f);
            S.pt(mx, my, mz, 0.015f, 0.013f);
            S.pt(tx, ty, tz, 0.0070f, 0.0065f);
            S.tubeEnd(4, 0f, 1f, 0f, skin, skinLt, null, 0f, 0, 1);
            if (i > -1) S.panel(pBx, pBy, pBz, pMx, pMy, pMz, mx, my, mz, bx, by, bz, skinDk, skin);
            pBx = bx; pBy = by; pBz = bz; pMx = mx; pMy = my; pMz = mz;
        }
    }

    private void drawLeg(N n, int side, float pelY, float pelZ, float stride, float ph) {
        final float up = n.up, cr = n.crouch, mv = n.moveAmt;
        float sx_ = side * 0.17f;
        float sw = (float) Math.sin(ph), lift = Math.max(0f, (float) Math.cos(ph));
        float fx = sx_ * 1.1f;
        float fz = pelZ + lerp(0.06f, 0.10f, up) + 0.10f * cr + sw * stride * 0.8f;
        float fy = 0.04f + lift * 0.12f * mv;
        ik(sx_, pelY, pelZ, fx, fy, fz, 0.36f, 0.38f, 0f, 0.15f, 1f);
        float kx = jX, ky = jY, kz = jZ;
        float ax = eX, ay = eY, az = eZ;
        float k = n.male ? 1f : 0.94f;
        S.jitter = 0.08f; S.salt = n.seed + side * 9;
        S.pathBegin();
        S.pt(sx_, pelY, pelZ, 0.108f * k, 0.104f * k);
        S.pt(lerp(sx_, kx, 0.45f), lerp(pelY, ky, 0.45f), lerp(pelZ, kz, 0.45f), 0.100f * k, 0.098f * k);
        S.pt(kx, ky, kz, 0.064f * k, 0.066f * k);
        S.pt(lerp(kx, ax, 0.28f), lerp(ky, ay, 0.28f), lerp(kz, az, 0.28f) - 0.01f, 0.066f * k, 0.070f * k);
        S.pt(lerp(kx, ax, 0.70f), lerp(ky, ay, 0.70f), lerp(kz, az, 0.70f), 0.046f * k, 0.046f * k);
        S.pt(ax, ay, az, 0.038f * k, 0.036f * k);
        S.tubeEnd(sgm(7), side * 0.2f, 0.2f, -1f, skin, skinLt, null, 0f, 1, 1);
        S.jitter = 0.05f;
        drawFoot(side, ax, ay, az, fz - pelZ, lift);
    }

    /** Pie palmeado: planta ancha y tres dedos unidos por membrana. */
    private void drawFoot(int side, float ax, float ay, float az, float reach, float lift) {
        float cy = Math.max(0.034f, ay - 0.004f);
        S.ball(ax, cy, az + 0.065f, 0f, 0f, 1f, 0f, 1f, 0f, 0.105f, 0.034f, 0.058f, sgm(7), 4, skinDk, skin);
        if (far) return;
        float pty = Math.max(0.020f, ay - 0.020f);
        float pBx = 0, pBz = 0, pEx = 0, pEz = 0;
        for (int i = -1; i <= 1; i++) {
            float bx = ax + i * 0.042f, bz = az + 0.130f;
            float ex = bx + i * 0.020f, ez = bz + 0.085f - 0.012f * Math.abs(i);
            S.pathBegin();
            S.pt(bx, cy - 0.004f, bz, 0.019f, 0.016f);
            S.pt(ex, pty + 0.004f, ez, 0.0065f, 0.0065f);
            S.tubeEnd(4, 0f, 1f, 0f, skinDk, skinDk, null, 0f, 0, 0);
            if (i > -1) S.panel(pBx, pty + 0.004f, pBz, pEx, pty + 0.004f, pEz, ex, pty + 0.004f, ez, bx, pty + 0.004f, bz, skinDk, skinDk);
            pBx = bx; pBz = bz; pEx = ex; pEz = ez;
        }
    }

    // ---------------------------------------------------------------- objeto en mano

    private void drawHeld(N n) {
        int k = n.hold;
        if (k < 0) return;
        float cx = wX + fdX * 0.10f, cy = wY + fdY * 0.10f + 0.05f, cz = wZ + fdZ * 0.10f;
        float sn = (float) Math.sin(n.examineSpin), cs = (float) Math.cos(n.examineSpin);
        S.jitter = 0.10f;
        if (k == Nativos.PROP_STICK) {
            float dx = sn * 0.9f, dy = 0.4f, dz = cs * 0.9f;
            float dl = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            dx /= dl; dy /= dl; dz /= dl;
            S.pathBegin();
            S.pt(cx - dx * 0.20f, cy - dy * 0.20f, cz - dz * 0.20f, 0.026f, 0.026f);
            S.pt(cx + dx * 0.35f, cy + dy * 0.35f, cz + dz * 0.35f, 0.018f, 0.018f);
            S.tubeEnd(5, 0f, 1f, 0f, WOOD, WOOD, null, 0f, 1, 1);
        } else if (k == Nativos.PROP_ROCK) {
            S.ball(cx, cy, cz, sn, 0f, cs, 0f, 1f, 0f, 0.09f, 0.075f, 0.085f, 7, 4, ROCK, ROCK2);
            S.ball(cx + 0.03f * cs, cy + 0.04f, cz - 0.03f * sn, cs, 0f, -sn, 0f, 1f, 0f, 0.06f, 0.05f, 0.06f, 6, 3, ROCK2, ROCK2);
        } else {
            S.ball(cx, cy, cz, sn, 0f, cs, 0f, 1f, 0f, 0.08f, 0.06f, 0.08f, 6, 4, OTHER, OTHER);
        }
        S.jitter = 0.05f;
    }

    // ---------------------------------------------------------------- cadaver

    private void drawCorpse(N n, float rx, float ry, float rz) {
        S.begin(rx, ry - 0.03f, rz, n.yaw, scaleOf(n));
        // charco
        S.panel(0.10f, 0.012f, -0.10f, 0.40f, 0.012f, -0.05f, 0.24f, 0.012f, 0.42f, -0.10f, 0.012f, 0.20f, FLUID, FLUID);

        dhx = 0f; dhy = 1f; dhz = 0f;
        float k = n.male ? 1.06f : 0.96f;
        float lay = 0.17f;
        // cuerpo tumbado boca abajo, ligeramente girado
        hsc = 1f + 0.30f * (1f - Math.min(1f, n.maturity));
        float a = 0.4f, sny = (float) Math.sin(a), cny = (float) Math.cos(a);
        hX = 0.05f; hY = 0.15f; hZ = 0.66f;
        rX = cny; rY = 0f; rZ = -sny; uX = 0f; uY = 1f; uZ = 0f; fX = sny; fY = 0f; fZ = cny;
        buildStations(lay, -0.40f, lay + 0.01f, 0.40f, lay + 0.03f, 0.0f, 0.15f, 0.47f, k, 0f, n, true);
        // estaciones del cuerpo aplanadas
        for (int i = 0; i < ns; i++) { if (i < 7) { sb[i] *= 0.95f; } }
        emitBody(n);
        emitCrest(n);
        emitCape(n, true);
        drawHead(n, true);

        // extremidades laxas
        for (int s = -1; s <= 1; s += 2) {
            float x0 = s * 0.27f;
            S.pathBegin();
            S.pt(x0, 0.19f, 0.38f, 0.075f, 0.070f);
            S.pt(s * 0.58f, 0.075f, 0.62f - 0.10f * s, 0.058f, 0.056f);
            S.pt(s * 0.84f, 0.050f, 0.48f + 0.20f * s, 0.036f, 0.032f);
            S.tubeEnd(sgm(6), 0f, 1f, 0f, skin, skinLt, null, 0f, 1, 1);
            S.ball(s * 0.90f, 0.045f, 0.50f + 0.20f * s, 0f, 0f, 1f, 0f, 1f, 0f, 0.07f, 0.02f, 0.05f, 6, 3, skinDk, skin);
            float x1 = s * 0.17f;
            S.pathBegin();
            S.pt(x1, 0.17f, -0.40f, 0.105f, 0.10f);
            S.pt(s * 0.42f, 0.075f, -0.72f, 0.064f, 0.066f);
            S.pt(s * 0.36f, 0.05f, -1.04f, 0.038f, 0.036f);
            S.tubeEnd(sgm(6), 0f, 1f, 0f, skin, skinLt, null, 0f, 1, 1);
            S.ball(s * 0.36f, 0.036f, -1.10f, 0f, 0f, 1f, 0f, 1f, 0f, 0.10f, 0.03f, 0.06f, 6, 3, skinDk, skin);
        }
    }
}
