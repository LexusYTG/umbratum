package com.lexus.umbratum.logica.builds;
import com.lexus.umbratum.logica.jugador.Inventory;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;

import java.util.ArrayList;

/**
 * Construcciones nuevas del libro: mesa, banco, valla, estacas defensivas, farol y secadero de carne.
 * Se fabrican de una sola vez (los materiales se descuentan al confirmar la colocacion).
 * El secadero es funcional: seca carne cruda sin necesidad de fuego.
 */
public class Estructuras {
    public static final int MESA = 0, BANCO = 1, VALLA = 2, ESTACAS = 3, FAROL = 4, SECADERO = 5, KINDS = 6;
    public static final int SITE = 0, BUILT = 1;
    public static final int MAX_VERTS = 40000;
    public static final float DRAW_DIST = 60f;
    public static final float AIM_R = 1.5f;
    public static final int SLOTS = 4;
    public static final float DRY_TIME = 150f;

    /** Materiales por tipo: { id de inventario, cantidad } x hasta 3. */
    public static final int[][][] COSTO = {
        /* MESA     */ { { Inventory.LONG_STICK, 4 }, { Inventory.FIBERS, 2 } },
        /* BANCO    */ { { Inventory.LONG_STICK, 2 }, { Inventory.STICK, 4 } },
        /* VALLA    */ { { Inventory.LONG_STICK, 4 }, { Inventory.FIBERS, 2 } },
        /* ESTACAS  */ { { Inventory.LONG_STICK, 3 }, { Inventory.FLINT, 2 } },
        /* FAROL    */ { { Inventory.LONG_STICK, 1 }, { Inventory.STONE, 3 }, { Inventory.TORCH, 1 } },
        /* SECADERO */ { { Inventory.LONG_STICK, 3 }, { Inventory.FIBERS, 3 } },
    };

    public static final String[] NOMBRE = { "Mesa", "Banco", "Valla", "Estacas", "Farol", "Secadero" };

    public static class Est {
        public float x, y, z, rot;
        public int kind;
        public float pop;
        public int state = SITE;                          // obra: se completa dejando los materiales
        public final int[] have = new int[3];             // materiales ya depositados (mismo orden que COSTO)
        public final int[] slotKind = new int[SLOTS];   // 0 vacio, 1 carne chica, 2 carne grande, 3 anca de rana
        public final float[] slotT = new float[SLOTS];  // segundos de secado
    }

    public final ArrayList<Est> list = new ArrayList<Est>();
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);
    public float hitT;

    public Est add(float x, float y, float z, float rot, int kind) {
        Est e = new Est();
        e.x = x; e.y = y; e.z = z; e.rot = rot; e.kind = kind; e.pop = 1f;
        list.add(e);
        return e;
    }

    /** Deja de a una unidad de cada material que falte y tengas en la mochila. true si depositó algo. */
    public static boolean deposit(Est e, Inventory inv) {
        if (e.state != SITE) return false;
        boolean any = false;
        int[][] c = COSTO[e.kind];
        for (int i = 0; i < c.length; i++) {
            if (e.have[i] < c[i][1] && inv.count[c[i][0]] > 0) {
                inv.count[c[i][0]]--; e.have[i]++; any = true;
            }
        }
        if (!any) return false;
        e.pop = 1f;
        inv.refreshHotItem();
        if (progreso(e) >= 1f) e.state = BUILT;
        return true;
    }

    public static float progreso(Est e) {
        int need = 0, got = 0;
        int[][] c = COSTO[e.kind];
        for (int i = 0; i < c.length; i++) { need += c[i][1]; got += Math.min(e.have[i], c[i][1]); }
        return need == 0 ? 1f : (float) got / need;
    }

    public void update(float dt) {
        for (Est e : list) {
            e.pop = Math.max(0f, e.pop - dt * 3f);
            if (e.kind != SECADERO || e.state != BUILT) continue;
            for (int i = 0; i < SLOTS; i++) if (e.slotKind[i] != 0) e.slotT[i] += dt;
        }
    }

    public static boolean slotListo(Est e, int i) { return e.slotKind[i] != 0 && e.slotT[i] >= DRY_TIME; }

    /** Responde al toque: toda obra a medio hacer (para dejar materiales) y el secadero terminado. */
    public Est raycast(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
        Est best = null; float bt = maxD; float R2 = AIM_R * AIM_R;
        for (Est e : list) {
            if (e.state == BUILT && e.kind != SECADERO) continue;
            float cx = World.wrapD(e.x - ox), cy = e.y + 0.9f - oy, cz = World.wrapD(e.z - oz);
            float tc = cx * dx + cy * dy + cz * dz;
            if (tc < -AIM_R) continue;
            float d2 = cx * cx + cy * cy + cz * cz - tc * tc;
            if (d2 > R2) continue;
            float t = Math.max(0f, tc - (float) Math.sqrt(R2 - d2));
            if (t < bt) { bt = t; best = e; }
        }
        hitT = bt;
        return best;
    }

    // ------------------------------------------------------------------ colision

    /** Circulos de colision en coordenadas locales: { lx, lz, radio, alto }. */
    private static float[][] circulos(int kind) {
        switch (kind) {
            case MESA:     return new float[][] { { -0.55f, 0f, 0.75f, 0.95f }, { 0.55f, 0f, 0.75f, 0.95f } };
            case BANCO:    return new float[][] { { -0.50f, 0f, 0.42f, 0.55f }, { 0.50f, 0f, 0.42f, 0.55f } };
            case VALLA:    return new float[][] { { -1.0f, 0f, 0.45f, 1.2f }, { 0f, 0f, 0.45f, 1.2f }, { 1.0f, 0f, 0.45f, 1.2f } };
            case ESTACAS:  return new float[][] { { -1.0f, 0f, 0.55f, 1.3f }, { 0f, 0f, 0.55f, 1.3f }, { 1.0f, 0f, 0.55f, 1.3f } };
            case FAROL:    return new float[][] { { 0f, 0f, 0.28f, 2.3f } };
            default:       return new float[][] { { -0.9f, 0f, 0.38f, 1.6f }, { 0.9f, 0f, 0.38f, 1.6f } };
        }
    }

    public float supportTop(float px, float pz, float feet, float tol, float headY) {
        return -1f;
    }

    public float blockExcess(float px, float pz, float pr, float feet, float tol, float headY) {
        float best = 0f;
        for (int i = 0, n = list.size(); i < n; i++) {
            Est o = list.get(i);
            if (o.state != BUILT || o.y >= headY) continue;
            float cs = (float) Math.cos(o.rot), sn = (float) Math.sin(o.rot);
            for (float[] c : circulos(o.kind)) {
                float cx = o.x + c[0] * cs + c[1] * sn;
                float cz = o.z - c[0] * sn + c[1] * cs;
                float dx = World.wrapD(px - cx), dz = World.wrapD(pz - cz);
                float d2 = dx * dx + dz * dz;
                float rr = c[2] + pr;
                if (d2 >= rr * rr) continue;
                float d = (float) Math.sqrt(d2);
                if (d < c[2]) continue;
                float top = o.y + c[3];
                float e = top - feet - tol;
                if (e <= 0f) continue;
                e += Math.max(rr - d, 0f);
                if (e > best) best = e;
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ dibujo

    private static final float[] WOOD    = { 0.55f, 0.37f, 0.20f };
    private static final float[] WOOD_DK = { 0.38f, 0.25f, 0.13f };
    private static final float[] WOOD_LT = { 0.66f, 0.47f, 0.29f };
    private static final float[] FIBRA   = { 0.70f, 0.60f, 0.38f };
    private static final float[] PIEDRA  = { 0.52f, 0.52f, 0.54f };
    private static final float[] GHOST_OK  = { 0.35f, 0.90f, 1.00f };
    private static final float[] GHOST_BAD = { 1.00f, 0.25f, 0.25f };

    private float cx, cy, cz, cs, sn;
    private boolean gh;                 // la pieza actual se dibuja como fantasma (celeste/rojo, sin luz)
    private boolean ghostMode;          // fantasma de colocacion completo
    private boolean siteMode;           // obra: las primeras 'solidCount' piezas ya son solidas, el resto fantasma
    private boolean counting;           // pasada de conteo de piezas (no emite triangulos)
    private int partIdx, solidCount;
    private float[] gcol;
    private final int[] partTotal = new int[KINDS];

    private float PX(float lx, float lz) { return cx + lx * cs + lz * sn; }
    private float PZ(float lx, float lz) { return cz - lx * sn + lz * cs; }

    private float[] col(float[] c, float k) { return new float[] { c[0] * k, c[1] * k, c[2] * k }; }

    /** Cuenta la pieza y decide si se emite; ajusta gh segun sea fantasma, obra o pieza terminada. */
    private boolean pieza() {
        int i = partIdx++;
        if (counting) return false;
        gh = ghostMode || (siteMode && i >= solidCount);
        return true;
    }

    private float[] pc(float[] c) { return gh ? gcol : c; }

    /** Palo/tronco entre dos puntos locales (lx, ly, lz). */
    private void palo(float ax, float ay, float az, float bx, float by, float bz, float r, float[] c0) {
        if (!pieza()) return;
        float[] c = pc(c0);
        float x0 = PX(ax, az), z0 = PZ(ax, az), x1 = PX(bx, bz), z1 = PZ(bx, bz);
        float y0 = cy + ay, y1 = cy + by;
        float ux = x1 - x0, uy = y1 - y0, uz = z1 - z0;
        float l = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        if (l < 1e-5f) return;
        ux /= l; uy /= l; uz /= l;
        float sx = -uz, sy = 0f, sz = ux;
        float sl = (float) Math.sqrt(sx * sx + sz * sz);
        if (sl < 1e-4f) { sx = 1f; sy = 0f; sz = 0f; sl = 1f; }
        sx /= sl; sy /= sl; sz /= sl;
        float tx = uy * sz - uz * sy, ty = uz * sx - ux * sz, tz = ux * sy - uy * sx;
        float[] k = { 1f, 1f, 1f, -1f, -1f, -1f, -1f, 1f };
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) & 3;
            float s0 = k[i * 2], t0 = k[i * 2 + 1], s1 = k[j * 2], t1 = k[j * 2 + 1];
            float nx = (s0 + s1) * sx + (t0 + t1) * tx, ny = (s0 + s1) * sy + (t0 + t1) * ty, nz = (s0 + s1) * sz + (t0 + t1) * tz;
            float sh = 0.90f + 0.10f * (i & 1);
            mb.quad(x0 + (s0 * sx + t0 * tx) * r, y0 + (s0 * sy + t0 * ty) * r, z0 + (s0 * sz + t0 * tz) * r,
                    x0 + (s1 * sx + t1 * tx) * r, y0 + (s1 * sy + t1 * ty) * r, z0 + (s1 * sz + t1 * tz) * r,
                    x1 + (s1 * sx + t1 * tx) * r, y1 + (s1 * sy + t1 * ty) * r, z1 + (s1 * sz + t1 * tz) * r,
                    x1 + (s0 * sx + t0 * tx) * r, y1 + (s0 * sy + t0 * ty) * r, z1 + (s0 * sz + t0 * tz) * r,
                    nx, ny, nz, c[0] * sh, c[1] * sh, c[2] * sh, gh);
        }
    }

    private void caja(float lx, float ly, float lz, float hx, float hy, float hz, float[] c0) {
        if (!pieza()) return;
        float[] c = pc(c0);
        mb.box(PX(lx, lz), cy + ly, PZ(lx, lz), hx, hy, hz, -(float) Math.atan2(sn, cs), c[0], c[1], c[2], gh);
    }

    private void blob(float lx, float ly, float lz, float rx, float ry, float rz, float jit, int sub, int salt,
                      float[] c0, boolean emisivo) {
        if (!pieza()) return;
        float[] c = pc(c0);
        mb.blob(PX(lx, lz), cy + ly, PZ(lx, lz), rx, ry, rz, jit, sub, salt, c[0], c[1], c[2], 0.72f, 1f, gh || emisivo);
    }

    private void punta(float ax, float ay, float az, float bx, float by, float bz, float r, float[] c) {
        palo(ax, ay, az, bx, by, bz, r, c);
        float dx = bx - ax, dy = by - ay, dz = bz - az;
        float l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (l < 1e-5f) return;
        float k = 0.25f / l;
        palo(bx, by, bz, bx + dx * k, by + dy * k, bz + dz * k, r * 0.45f, c);
    }

    private void atadura(float lx, float ly, float lz, float r) {
        caja(lx, ly, lz, r * 1.25f, 0.035f, r * 1.25f, col(FIBRA, 0.9f));
    }

    private void piedra(float lx, float lz, float r, int salt) {
        float[] c = col(PIEDRA, 0.85f + 0.15f * MeshBuf.rnd(salt, 7));
        blob(lx, r * 0.55f, lz, r, r * 0.62f, r * 0.85f, 0.2f, 0, salt + 3, c, false);
    }

    private void dibujarMesa() {
        float L = 1.0f, W = 0.62f, H = 0.92f;
        float[] d = WOOD_DK, m = WOOD;
        for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2)
            palo(a * (L - 0.1f), 0.03f, b * (W - 0.1f), a * (L - 0.13f), H, b * (W - 0.13f), 0.065f, d);
        palo(-L + 0.12f, 0.42f, -W + 0.12f, L - 0.12f, 0.42f, -W + 0.12f, 0.04f, m);
        palo(-L + 0.12f, 0.42f, W - 0.12f, L - 0.12f, 0.42f, W - 0.12f, 0.04f, m);
        palo(-L + 0.12f, 0.60f, -W + 0.12f, -L + 0.12f, 0.60f, W - 0.12f, 0.04f, m);
        palo(L - 0.12f, 0.60f, -W + 0.12f, L - 0.12f, 0.60f, W - 0.12f, 0.04f, m);
        atadura(-L + 0.12f, 0.42f, -W + 0.12f, 0.05f);
        atadura(L - 0.12f, 0.60f, W - 0.12f, 0.05f);
        for (int i = 0; i < 8; i++) {
            float z = -W + (i + 0.5f) * (2f * W / 8f);
            float k = 0.90f + 0.20f * (((i * 37) % 7) / 7f);
            caja(0f, H + 0.04f, z, L + 0.08f, 0.04f, W / 8f - 0.012f, col(WOOD, k));
        }
        blob(-0.5f, H + 0.17f, 0.15f, 0.13f, 0.09f, 0.11f, 0.2f, 0, 41, PIEDRA, false);
        blob(-0.05f, H + 0.14f, -0.25f, 0.10f, 0.08f, 0.10f, 0.15f, 0, 42, new float[] { 0.78f, 0.33f, 0.18f }, false);
    }

    private void dibujarBanco() {
        float L = 0.95f, W = 0.24f, H = 0.52f;
        for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2)
            palo(a * (L - 0.1f) * 1.08f, 0.03f, b * (W + 0.14f), a * (L - 0.14f), H, b * (W - 0.02f), 0.06f, WOOD_DK);
        palo(-L + 0.15f, 0.24f, -W - 0.06f, -L + 0.15f, 0.24f, W + 0.06f, 0.035f, WOOD);
        palo(L - 0.15f, 0.24f, -W - 0.06f, L - 0.15f, 0.24f, W + 0.06f, 0.035f, WOOD);
        atadura(-L + 0.15f, 0.24f, 0f, 0.05f);
        atadura(L - 0.15f, 0.24f, 0f, 0.05f);
        for (int i = 0; i < 3; i++) {
            float z = -W + (i + 0.5f) * (2f * W / 3f);
            caja(0f, H + 0.04f, z, L + 0.05f, 0.04f, W / 3f - 0.01f, col(WOOD, 0.92f + 0.07f * i));
        }
    }

    private void dibujarValla() {
        float[] xs = { -1.5f, -0.5f, 0.5f, 1.5f };
        for (int i = 0; i < 4; i++) {
            float top = 1.15f + 0.06f * ((i * 5) % 3);
            palo(xs[i], 0f, 0f, xs[i], top, 0f, 0.075f, (i & 1) == 1 ? WOOD : WOOD_DK);
            palo(xs[i], top, 0f, xs[i], top + 0.17f, 0f, 0.05f, WOOD_LT);
        }
        palo(-1.55f, 0.85f, 0.09f, 1.55f, 0.85f, 0.09f, 0.045f, WOOD_LT);
        palo(-1.55f, 0.42f, 0.09f, 1.55f, 0.42f, 0.09f, 0.045f, WOOD);
        for (int i = 0; i < 4; i++) { atadura(xs[i], 0.35f, 0f, 0.075f); atadura(xs[i], 0.85f, 0.09f, 0.06f); atadura(xs[i], 0.42f, 0.09f, 0.06f); }
    }

    private void dibujarEstacas() {
        palo(-1.7f, 0.35f, -0.42f, 1.7f, 0.35f, -0.42f, 0.05f, WOOD_LT);
        for (int i = 0; i < 5; i++) atadura(-1.4f + i * 0.7f, 0.35f, -0.42f, 0.06f);
        for (int row = 0; row < 2; row++) {
            float z = row == 0 ? -0.35f : 0.35f;
            for (int i = 0; i < 5; i++) {
                float x = -1.4f + i * 0.7f + (row == 1 ? 0.35f : 0f);
                if (Math.abs(x) > 1.5f) continue;
                float h = 1.25f + 0.15f * MeshBuf.rnd(i + row * 7, 3);
                punta(x, 0f, z - 0.05f, x, h, z + 0.65f, 0.07f, ((i + row) & 1) == 1 ? WOOD : WOOD_DK);
            }
        }
    }

    private void dibujarFarol(float time) {
        for (int i = 0; i < 6; i++) {
            float a = i * 1.0472f;
            piedra((float) Math.cos(a) * 0.42f, (float) Math.sin(a) * 0.42f, 0.17f, i);
        }
        palo(0f, 0.05f, 0f, 0f, 2.25f, 0f, 0.085f, WOOD);
        atadura(0f, 0.5f, 0f, 0.09f);
        atadura(0f, 1.3f, 0f, 0.09f);
        for (int i = 0; i < 4; i++) {
            float a = i * 1.5708f + 0.78f;
            palo(0f, 1.95f, 0f, (float) Math.cos(a) * 0.30f, 2.30f, (float) Math.sin(a) * 0.30f, 0.035f, WOOD_DK);
        }
        blob(0f, 2.30f, 0f, 0.20f, 0.10f, 0.20f, 0.2f, 0, 17, new float[] { 0.35f, 0.22f, 0.13f }, false);
        if (ghostMode || siteMode) return;         // la llama solo aparece con el farol terminado
        float f = 1f + 0.12f * (float) Math.sin(time * 9f) + 0.06f * (float) Math.sin(time * 17f + 1f);
        blob(0f, 2.62f, 0f, 0.20f * f, 0.38f * f, 0.20f * f, 0.12f, 1, 21, new float[] { 1f, 0.50f, 0.10f }, true);
        blob(0f, 2.58f, 0f, 0.13f * f, 0.26f * f, 0.13f * f, 0.10f, 1, 22, new float[] { 1f, 0.78f, 0.22f }, true);
        blob(0f, 2.52f, 0f, 0.07f * f, 0.14f * f, 0.07f * f, 0.08f, 0, 23, new float[] { 1f, 0.96f, 0.70f }, true);
    }

    private void dibujarSecadero(Est e) {
        for (int s = -1; s <= 1; s += 2) {
            float x = s * 0.95f;
            palo(x - 0.38f, 0.03f, 0f, x + 0.10f, 1.55f, 0f, 0.055f, WOOD_DK);
            palo(x + 0.38f, 0.03f, 0f, x - 0.10f, 1.55f, 0f, 0.055f, WOOD);
            atadura(x, 1.48f, 0f, 0.07f);
        }
        palo(-1.25f, 1.52f, 0f, 1.25f, 1.52f, 0f, 0.05f, WOOD_LT);
        palo(-1.15f, 0.82f, 0f, 1.15f, 0.82f, 0f, 0.035f, WOOD);
        if (ghostMode || siteMode || e == null) return;
        for (int i = 0; i < SLOTS; i++) {
            float x = -0.90f + i * 0.60f;
            if (e.slotKind[i] == 0) { caja(x, 1.40f, 0f, 0.012f, 0.11f, 0.012f, FIBRA); continue; }
            boolean listo = slotListo(e, i);
            float largo = e.slotKind[i] == 2 ? 0.34f : (e.slotKind[i] == 3 ? 0.20f : 0.26f);
            float k = Math.min(1f, e.slotT[i] / DRY_TIME);
            float[] c = listo ? new float[] { 0.54f, 0.32f, 0.20f } : new float[] { 0.72f - 0.18f * k, 0.30f, 0.28f };
            blob(x, 1.50f - largo, 0f, 0.07f, largo, 0.11f, 0.12f, 0, 60 + i, c, false);
            caja(x, 1.51f, 0f, 0.012f, 0.03f, 0.012f, FIBRA);
        }
    }

    private void pasada(Est e, int kind, float time) {
        partIdx = 0;
        switch (kind) {
            case MESA: dibujarMesa(); break;
            case BANCO: dibujarBanco(); break;
            case VALLA: dibujarValla(); break;
            case ESTACAS: dibujarEstacas(); break;
            case FAROL: dibujarFarol(time); break;
            default: dibujarSecadero(e); break;
        }
    }

    /** Cantidad de piezas del modelo (se cuenta una vez por tipo con una pasada en seco). */
    private int piezas(int kind) {
        if (partTotal[kind] == 0) {
            counting = true; ghostMode = true; siteMode = false;
            pasada(null, kind, 0f);
            counting = false;
            partTotal[kind] = Math.max(1, partIdx);
        }
        return partTotal[kind];
    }

    private void dibujar(Est e, float x, float y, float z, float rot, int kind, boolean ghost, boolean ok, float time) {
        cx = x; cy = y; cz = z;
        cs = (float) Math.cos(rot); sn = (float) Math.sin(rot);
        gcol = ok ? GHOST_OK : GHOST_BAD;
        ghostMode = ghost;
        siteMode = !ghost && e != null && e.state == SITE;
        if (siteMode) solidCount = (int) (progreso(e) * piezas(kind));
        counting = false;
        pasada(e, kind, time);
        gh = false; ghostMode = false; siteMode = false;
    }

    public void build(float px, float py, float pz, float time, boolean ghostOn, int ghostKind,
                      float gx, float gy, float gz, float grot, boolean gValid) {
        mb.clear();
        for (Est e : list) {
            float dx = World.wrapD(e.x - px), dz = World.wrapD(e.z - pz);
            if (dx * dx + dz * dz > DRAW_DIST * DRAW_DIST) continue;
            float lift = 0.05f * e.pop;
            dibujar(e, dx, e.y - py + lift, dz, e.rot, e.kind, false, true, time);
        }
        if (ghostOn) {
            dibujar(null, World.wrapD(gx - px), gy - py, World.wrapD(gz - pz), grot, ghostKind, true, gValid, time);
        }
    }
}
