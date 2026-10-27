package com.lexus.umbratum.models;

/**
 * Superficies organicas para la fauna de Umbratum.
 *
 * Sustituye a las primitivas facetadas (Prims: prismas de 3-6 lados + gemas) por:
 *   - tubos barridos de seccion eliptica con extremos redondeados (cuerpos, cuellos, patas, colas, dedos)
 *   - elipsoides orientables (cabezas, ojos, articulaciones)
 *   - laminas dobles (aletas, membranas, hojas de capa, orejas)
 * Todo con normales SUAVES por vertice: el shader del juego ya calcula un especular Blinn-Phong,
 * asi que una superficie continua se ve "mojada" sin tocar el shader.
 *
 * Sin asignaciones por frame: los buffers de anillos y la ruta actual se reutilizan.
 * Las coordenadas son locales a la entidad (begin() fija posicion, yaw y escala).
 */
public final class Skin {
    private final MeshBuf mb;
    private float ox, oy, oz, cyw = 1f, syw = 0f, sc = 1f;

    /** Emisivo (brillo propio, sin iluminacion). begin() lo apaga. */
    public boolean glow = false;
    /** Variacion de brillo por vertice (moteado de la piel). */
    public float jitter = 0.05f;
    public int salt = 0;

    private static final int MAXR = 40, MAXS = 16;
    private final float[] RP = new float[MAXR * MAXS * 3];
    private final float[] RN = new float[MAXR * MAXS * 3];
    private final float[] RC = new float[MAXR * MAXS * 3];

    // ruta actual del tubo
    private final float[] qx = new float[MAXR], qy = new float[MAXR], qz = new float[MAXR];
    private final float[] qa = new float[MAXR], qb = new float[MAXR];
    private int qn = 0;

    // marco de cada anillo
    private final float[] cx_ = new float[MAXR], cy_ = new float[MAXR], cz_ = new float[MAXR];
    private final float[] Rx = new float[MAXR], Ry = new float[MAXR], Rz = new float[MAXR];
    private final float[] Ux = new float[MAXR], Uy = new float[MAXR], Uz = new float[MAXR];
    private final float[] Tx = new float[MAXR], Ty = new float[MAXR], Tz = new float[MAXR];
    private final float[] ra = new float[MAXR], rb = new float[MAXR], rs = new float[MAXR];
    private final float[] ph = new float[MAXR], sg = new float[MAXR], tt = new float[MAXR];

    private static final float[][] COS = new float[MAXS + 1][], SIN = new float[MAXS + 1][];
    static {
        for (int s = 3; s <= MAXS; s++) {
            COS[s] = new float[s]; SIN[s] = new float[s];
            for (int i = 0; i < s; i++) {
                COS[s][i] = (float) Math.cos(2.0 * Math.PI * i / s);
                SIN[s][i] = (float) Math.sin(2.0 * Math.PI * i / s);
            }
        }
    }

    public Skin(MeshBuf mb) { this.mb = mb; }

    public void begin(float x, float y, float z, float yaw, float scale) {
        ox = x; oy = y; oz = z;
        cyw = (float) Math.cos(yaw);
        syw = (float) Math.sin(yaw);
        sc = scale;
        glow = false;
        jitter = 0.05f;
        salt = 0;
    }

    // ------------------------------------------------------------ utilidades

    private float wx(float lx, float lz) { return ox + (lx * cyw + lz * syw) * sc; }
    private float wz(float lx, float lz) { return oz + (-lx * syw + lz * cyw) * sc; }
    private float wy(float ly) { return oy + ly * sc; }

    private static float sstep(float a, float b, float x) {
        float t = (x - a) / (b - a);
        t = t < 0f ? 0f : (t > 1f ? 1f : t);
        return t * t * (3f - 2f * t);
    }

    public static void mix(float[] dst, float[] a, float[] b, float t) {
        dst[0] = a[0] + (b[0] - a[0]) * t;
        dst[1] = a[1] + (b[1] - a[1]) * t;
        dst[2] = a[2] + (b[2] - a[2]) * t;
    }

    // ------------------------------------------------------------ tubos

    public void pathBegin() { qn = 0; }

    /** Punto de la ruta: centro y semiejes (rx lateral, ry dorso-ventral). */
    public void pt(float x, float y, float z, float rx, float ry) {
        if (qn >= MAXR - 8) return;
        qx[qn] = x; qy[qn] = y; qz[qn] = z; qa[qn] = rx; qb[qn] = ry; qn++;
    }

    /**
     * Cierra la ruta y emite el tubo.
     * (hx,hy,hz): direccion "dorsal" de referencia (hacia donde esta el lomo).
     * back / belly: color del lomo y del vientre. tip: color hacia el final (tipAmt 0..1) o null.
     * capA / capB: anillos de redondeo al inicio / final (0 = abierto, 1-2 = cupula).
     */
    public void tubeEnd(int seg, float hx, float hy, float hz, float[] back, float[] belly,
                        float[] tip, float tipAmt, int capA, int capB) {
        if (qn < 2) { qn = 0; return; }
        if (seg < 3) seg = 3;
        if (seg > MAXS) seg = MAXS;
        int K = 0;
        // ---- marcos de los anillos del cuerpo
        int base = capA > 0 ? capA + 1 : 0;
        float total = 0f;
        for (int i = 1; i < qn; i++) {
            float dx = qx[i] - qx[i - 1], dy = qy[i] - qy[i - 1], dz = qz[i] - qz[i - 1];
            total += (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
        float run = 0f;
        for (int i = 0; i < qn; i++) {
            int i0 = i > 0 ? i - 1 : 0, i1 = i < qn - 1 ? i + 1 : qn - 1;
            float tx = qx[i1] - qx[i0], ty = qy[i1] - qy[i0], tz = qz[i1] - qz[i0];
            float tl = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
            if (tl < 1e-7f) { tx = 0f; ty = 0f; tz = 1f; tl = 1f; }
            tx /= tl; ty /= tl; tz /= tl;
            float d = hx * tx + hy * ty + hz * tz;
            float ux = hx - tx * d, uy = hy - ty * d, uz = hz - tz * d;
            float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
            if (ul < 1e-3f) { // hint paralelo a la tangente: usar un eje cualquiera
                float ax = Math.abs(tx) < 0.9f ? 1f : 0f, ay = ax == 1f ? 0f : 1f;
                float dd = ax * tx + ay * ty;
                ux = ax - tx * dd; uy = ay - ty * dd; uz = -tz * dd;
                ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
            }
            ux /= ul; uy /= ul; uz /= ul;
            float rx = uy * tz - uz * ty, ry = uz * tx - ux * tz, rz = ux * ty - uy * tx;
            int k = base + i;
            cx_[k] = qx[i]; cy_[k] = qy[i]; cz_[k] = qz[i];
            Rx[k] = rx; Ry[k] = ry; Rz[k] = rz;
            Ux[k] = ux; Uy[k] = uy; Uz[k] = uz;
            Tx[k] = tx; Ty[k] = ty; Tz[k] = tz;
            ra[k] = Math.max(qa[i], 1e-4f); rb[k] = Math.max(qb[i], 1e-4f);
            float span = (float) Math.sqrt((qx[i1] - qx[i0]) * (qx[i1] - qx[i0]) + (qy[i1] - qy[i0]) * (qy[i1] - qy[i0])
                                          + (qz[i1] - qz[i0]) * (qz[i1] - qz[i0]));
            float dr = ((qa[i1] + qb[i1]) - (qa[i0] + qb[i0])) * 0.5f;
            rs[k] = span > 1e-6f ? dr / span : 0f;
            ph[k] = 0f; sg[k] = 0f;
            if (i > 0) {
                float dx = qx[i] - qx[i - 1], dy = qy[i] - qy[i - 1], dz = qz[i] - qz[i - 1];
                run += (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            }
            tt[k] = total > 1e-7f ? run / total : 0f;
        }
        K = base + qn;
        // ---- cupula inicial (indices 0..capA, el 0 es el polo)
        if (capA > 0) {
            int b0 = base;
            float rr = (ra[b0] + rb[b0]) * 0.5f;
            for (int j = 0; j <= capA; j++) {
                int k = j; // j=0 polo ... j=capA anillo mas cercano
                float phi = (float) (Math.PI * 0.5 * (capA + 1 - j) / (capA + 1));
                copyFrame(k, b0);
                float sn = (float) Math.sin(phi), cs = (float) Math.cos(phi);
                cx_[k] = cx_[b0] - Tx[b0] * rr * sn;
                cy_[k] = cy_[b0] - Ty[b0] * rr * sn;
                cz_[k] = cz_[b0] - Tz[b0] * rr * sn;
                rs[k] = 0f; ph[k] = cs; sg[k] = -1f; tt[k] = 0f;
                ra[k] = ra[b0]; rb[k] = rb[b0];
                ph[k] = phi;
            }
        }
        // ---- cupula final
        if (capB > 0) {
            int b1 = base + qn - 1;
            float rr = (ra[b1] + rb[b1]) * 0.5f;
            for (int j = 1; j <= capB + 1; j++) {
                int k = K++;
                float phi = (float) (Math.PI * 0.5 * j / (capB + 1));
                copyFrame(k, b1);
                float sn = (float) Math.sin(phi);
                cx_[k] = cx_[b1] + Tx[b1] * rr * sn;
                cy_[k] = cy_[b1] + Ty[b1] * rr * sn;
                cz_[k] = cz_[b1] + Tz[b1] * rr * sn;
                rs[k] = 0f; sg[k] = 1f; tt[k] = 1f;
                ra[k] = ra[b1]; rb[k] = rb[b1];
                ph[k] = phi;
            }
        }
        if (K > MAXR) K = MAXR;
        // ---- vertices
        final float[] CS = COS[seg], SN = SIN[seg];
        for (int k = 0; k < K; k++) {
            float phi = ph[k];
            float cphi = (float) Math.cos(phi), sphi = (float) Math.sin(phi);
            float sgn = sg[k];
            float tm = tt[k];
            for (int s = 0; s < seg; s++) {
                float ca = CS[s], sa = SN[s];
                float px = cx_[k] + Rx[k] * ra[k] * cphi * ca + Ux[k] * rb[k] * cphi * sa;
                float py = cy_[k] + Ry[k] * ra[k] * cphi * ca + Uy[k] * rb[k] * cphi * sa;
                float pz = cz_[k] + Rz[k] * ra[k] * cphi * ca + Uz[k] * rb[k] * cphi * sa;
                // normal de la elipse
                float ex = Rx[k] * ca / ra[k] + Ux[k] * sa / rb[k];
                float ey = Ry[k] * ca / ra[k] + Uy[k] * sa / rb[k];
                float ez = Rz[k] * ca / ra[k] + Uz[k] * sa / rb[k];
                float el = (float) Math.sqrt(ex * ex + ey * ey + ez * ez);
                ex /= el; ey /= el; ez /= el;
                float nx, ny, nz;
                if (sgn == 0f) {
                    nx = ex - Tx[k] * rs[k]; ny = ey - Ty[k] * rs[k]; nz = ez - Tz[k] * rs[k];
                } else {
                    nx = ex * cphi + Tx[k] * sgn * sphi;
                    ny = ey * cphi + Ty[k] * sgn * sphi;
                    nz = ez * cphi + Tz[k] * sgn * sphi;
                }
                float nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                nx /= nl; ny /= nl; nz /= nl;
                float dor = nx * Ux[k] + ny * Uy[k] + nz * Uz[k];
                float kk = sstep(-0.75f, 0.65f, dor);
                float cr = belly[0] + (back[0] - belly[0]) * kk;
                float cg = belly[1] + (back[1] - belly[1]) * kk;
                float cb = belly[2] + (back[2] - belly[2]) * kk;
                if (tip != null && tipAmt > 0f) {
                    float m = tipAmt * sstep(0.45f, 1f, tm);
                    cr += (tip[0] - cr) * m; cg += (tip[1] - cg) * m; cb += (tip[2] - cb) * m;
                }
                if (jitter > 0f) {
                    float j = 1f + (MeshBuf.rnd(k * 31 + s, salt) - 0.5f) * 2f * jitter;
                    cr *= j; cg *= j; cb *= j;
                }
                store(k * seg + s, px, py, pz, nx, ny, nz, cr, cg, cb);
            }
        }
        stitch(K, seg);
        qn = 0;
    }

    private void copyFrame(int k, int from) {
        Rx[k] = Rx[from]; Ry[k] = Ry[from]; Rz[k] = Rz[from];
        Ux[k] = Ux[from]; Uy[k] = Uy[from]; Uz[k] = Uz[from];
        Tx[k] = Tx[from]; Ty[k] = Ty[from]; Tz[k] = Tz[from];
    }

    private void store(int i, float lx, float ly, float lz, float nx, float ny, float nz,
                       float cr, float cg, float cb) {
        int o = i * 3;
        RP[o] = wx(lx, lz); RP[o + 1] = wy(ly); RP[o + 2] = wz(lx, lz);
        RN[o] = nx * cyw + nz * syw; RN[o + 1] = ny; RN[o + 2] = -nx * syw + nz * cyw;
        RC[o] = cr; RC[o + 1] = cg; RC[o + 2] = cb;
    }

    private void vtri(int a, int b, int c) {
        int A = a * 3, B = b * 3, C = c * 3;
        mb.triS(RP[A], RP[A + 1], RP[A + 2], RN[A], RN[A + 1], RN[A + 2], RC[A], RC[A + 1], RC[A + 2],
                RP[B], RP[B + 1], RP[B + 2], RN[B], RN[B + 1], RN[B + 2], RC[B], RC[B + 1], RC[B + 2],
                RP[C], RP[C + 1], RP[C + 2], RN[C], RN[C + 1], RN[C + 2], RC[C], RC[C + 1], RC[C + 2], glow);
    }

    private void stitch(int K, int seg) {
        for (int k = 0; k < K - 1; k++) {
            for (int s = 0; s < seg; s++) {
                int s2 = s + 1 == seg ? 0 : s + 1;
                int a = k * seg + s, b = k * seg + s2, c = (k + 1) * seg + s2, d = (k + 1) * seg + s;
                vtri(a, b, c);
                vtri(a, c, d);
            }
        }
    }

    // ------------------------------------------------------------ elipsoides

    /**
     * Elipsoide orientable. F = eje "adelante", U = eje "arriba" (se ortogonaliza).
     * rf / ru / rr = semiejes a lo largo de F, U y del eje lateral.
     */
    public void ball(float cx, float cy, float cz, float fx, float fy, float fz, float ux, float uy, float uz,
                     float rf, float ru, float rr, int seg, int rings, float[] back, float[] belly) {
        if (seg < 3) seg = 3;
        if (seg > MAXS) seg = MAXS;
        if (rings < 2) rings = 2;
        if (rings + 1 > MAXR) rings = MAXR - 1;
        float fl = (float) Math.sqrt(fx * fx + fy * fy + fz * fz);
        fx /= fl; fy /= fl; fz /= fl;
        float d = ux * fx + uy * fy + uz * fz;
        ux -= fx * d; uy -= fy * d; uz -= fz * d;
        float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        if (ul < 1e-4f) { ux = 0f; uy = 1f; uz = 0f; d = uy * fy; ux -= fx * d; uy -= fy * d; uz -= fz * d; ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz); if (ul < 1e-4f) { ux = 1f; uy = 0f; uz = 0f; ul = 1f; } }
        ux /= ul; uy /= ul; uz /= ul;
        float rx = uy * fz - uz * fy, ry = uz * fx - ux * fz, rz = ux * fy - uy * fx; // R = U x F
        final float[] CS = COS[seg], SN = SIN[seg];
        for (int k = 0; k <= rings; k++) {
            float phi = (float) (Math.PI * k / rings);
            float t = -(float) Math.cos(phi), s = (float) Math.sin(phi);
            float ccx = cx + fx * rf * t, ccy = cy + fy * rf * t, ccz = cz + fz * rf * t;
            for (int i = 0; i < seg; i++) {
                float ca = CS[i], sa = SN[i];
                float px = ccx + rx * rr * s * ca + ux * ru * s * sa;
                float py = ccy + ry * rr * s * ca + uy * ru * s * sa;
                float pz = ccz + rz * rr * s * ca + uz * ru * s * sa;
                float nx = rx * ca * s / rr + ux * sa * s / ru + fx * t / rf;
                float ny = ry * ca * s / rr + uy * sa * s / ru + fy * t / rf;
                float nz = rz * ca * s / rr + uz * sa * s / ru + fz * t / rf;
                float nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (nl < 1e-9f) { nx = fx * (t < 0 ? -1f : 1f); ny = fy * (t < 0 ? -1f : 1f); nz = fz * (t < 0 ? -1f : 1f); nl = 1f; }
                nx /= nl; ny /= nl; nz /= nl;
                float dor = nx * ux + ny * uy + nz * uz;
                float kk = sstep(-0.75f, 0.65f, dor);
                float cr = belly[0] + (back[0] - belly[0]) * kk;
                float cg = belly[1] + (back[1] - belly[1]) * kk;
                float cb = belly[2] + (back[2] - belly[2]) * kk;
                if (jitter > 0f) {
                    float j = 1f + (MeshBuf.rnd(k * 17 + i, salt + 7) - 0.5f) * 2f * jitter;
                    cr *= j; cg *= j; cb *= j;
                }
                store(k * seg + i, px, py, pz, nx, ny, nz, cr, cg, cb);
            }
        }
        stitch(rings + 1, seg);
    }

    /** Elipsoide alineado a los ejes del modelo (F = +Z, U = +Y). */
    public void ballA(float cx, float cy, float cz, float rr, float ru, float rf, int seg, int rings,
                      float[] back, float[] belly) {
        ball(cx, cy, cz, 0f, 0f, 1f, 0f, 1f, 0f, rf, ru, rr, seg, rings, back, belly);
    }

    public void sphere(float cx, float cy, float cz, float r, int seg, int rings, float[] col) {
        float j = jitter; jitter = 0f;
        ball(cx, cy, cz, 0f, 0f, 1f, 0f, 1f, 0f, r, r, r, seg, rings, col, col);
        jitter = j;
    }

    // ------------------------------------------------------------ conos y laminas

    /** Espina / colmillo / garra: cono de base r con punta en (tx,ty,tz). */
    public void cone(float bx, float by, float bz, float tx, float ty, float tz, float r, int seg,
                     float[] colBase, float[] colTip) {
        float j = jitter; jitter = 0f;
        pathBegin();
        pt(bx, by, bz, r, r);
        pt(tx, ty, tz, 0.0005f, 0.0005f);
        tubeEnd(seg, 0f, 1f, 0f, colBase, colBase, colTip, colTip == null ? 0f : 1f, 0, 0);
        jitter = j;
    }

    private void fsurf(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                       float[] ca, float[] cb, float[] cc) {
        float ux = bx - ax, uy = by - ay, uz = bz - az;
        float vx = cx - ax, vy = cy - ay, vz = cz - az;
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        float nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (nl < 1e-9f) return;
        nx /= nl; ny /= nl; nz /= nl;
        float wnx = nx * cyw + nz * syw, wnz = -nx * syw + nz * cyw;
        float Ax = wx(ax, az), Ay = wy(ay), Az = wz(ax, az);
        float Bx = wx(bx, bz), By = wy(by), Bz = wz(bx, bz);
        float Cx = wx(cx, cz), Cy = wy(cy), Cz = wz(cx, cz);
        // doble cara: una con la normal y otra invertida
        mb.triS(Ax, Ay, Az, wnx, ny, wnz, ca[0], ca[1], ca[2],
                Bx, By, Bz, wnx, ny, wnz, cb[0], cb[1], cb[2],
                Cx, Cy, Cz, wnx, ny, wnz, cc[0], cc[1], cc[2], glow);
        mb.triS(Ax, Ay, Az, -wnx, -ny, -wnz, ca[0], ca[1], ca[2],
                Bx, By, Bz, -wnx, -ny, -wnz, cb[0], cb[1], cb[2],
                Cx, Cy, Cz, -wnx, -ny, -wnz, cc[0], cc[1], cc[2], glow);
    }

    /** Triangulo doble cara con color por vertice. */
    public void blade(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                      float[] ca, float[] cb, float[] cc) {
        fsurf(ax, ay, az, bx, by, bz, cx, cy, cz, ca, cb, cc);
    }

    /** Quad doble cara (a,b,c,d en orden). colA en a-b, colB en c-d. */
    public void panel(float ax, float ay, float az, float bx, float by, float bz,
                      float cx, float cy, float cz, float dx, float dy, float dz,
                      float[] colAB, float[] colCD) {
        fsurf(ax, ay, az, bx, by, bz, cx, cy, cz, colAB, colAB, colCD);
        fsurf(ax, ay, az, cx, cy, cz, dx, dy, dz, colAB, colCD, colCD);
    }

    // lamina por pares (borde A = raiz, borde B = borde libre)
    private final float[] sax = new float[MAXR], say = new float[MAXR], saz = new float[MAXR];
    private final float[] sbx = new float[MAXR], sby = new float[MAXR], sbz = new float[MAXR];
    private int sn = 0;
    public void sheetBegin() { sn = 0; }
    public void sp(float ax, float ay, float az, float bx, float by, float bz) {
        if (sn >= MAXR) return;
        sax[sn] = ax; say[sn] = ay; saz[sn] = az; sbx[sn] = bx; sby[sn] = by; sbz[sn] = bz; sn++;
    }
    public void sheetEnd(float[] colRoot, float[] colEdge) {
        for (int i = 0; i < sn - 1; i++) {
            panel(sax[i], say[i], saz[i], sbx[i], sby[i], sbz[i], sbx[i + 1], sby[i + 1], sbz[i + 1],
                  sax[i + 1], say[i + 1], saz[i + 1], colRoot, colEdge);
        }
        sn = 0;
    }

    /** Octaedro pequeno (puntos luminosos, perlas, dientes romos). */
    public void gem(float cx, float cy, float cz, float r, float[] col) {
        for (int sgn = -1; sgn <= 1; sgn += 2) {
            float ty = cy + sgn * r * 1.15f;
            gemFace(cx + r, cy, cz, cx, cy, cz + r, cx, ty, cz, cx, cy, cz, col);
            gemFace(cx, cy, cz + r, cx - r, cy, cz, cx, ty, cz, cx, cy, cz, col);
            gemFace(cx - r, cy, cz, cx, cy, cz - r, cx, ty, cz, cx, cy, cz, col);
            gemFace(cx, cy, cz - r, cx + r, cy, cz, cx, ty, cz, cx, cy, cz, col);
        }
    }
    private void gemFace(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz,
                         float ox_, float oy_, float oz_, float[] col) {
        float nx = (ax + bx + cx) / 3f - ox_, ny = (ay + by + cy) / 3f - oy_, nz = (az + bz + cz) / 3f - oz_;
        float wnx = nx * cyw + nz * syw, wnz = -nx * syw + nz * cyw;
        mb.tri(wx(ax, az), wy(ay), wz(ax, az), wx(bx, bz), wy(by), wz(bx, bz), wx(cx, cz), wy(cy), wz(cx, cz),
               wnx, ny, wnz, col[0], col[1], col[2], glow);
    }
}
