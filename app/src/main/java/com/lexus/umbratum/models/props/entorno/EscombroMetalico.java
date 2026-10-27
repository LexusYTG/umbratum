package com.lexus.umbratum.models.props.entorno;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.models.Prims;


public final class EscombroMetalico {
    public static final int TIPOS = 5;

    private static final float[] CHAPA_D = {0.42f, 0.44f, 0.48f};
    private static final float[] CHAPA_M = {0.58f, 0.60f, 0.64f};
    private static final float[] CHAPA_L = {0.72f, 0.74f, 0.78f};
    private static final float[] OXIDO   = {0.48f, 0.32f, 0.20f};
    private static final float[] PANEL   = {0.14f, 0.20f, 0.38f};
    private static final float[] DORADO  = {0.78f, 0.60f, 0.22f};
    private static final float[] OSCURO  = {0.10f, 0.10f, 0.12f};

    private EscombroMetalico() {}

    
    public static void draw(MeshBuf mb, int tipo, float rx, float ry, float rz, float yaw, float sc) {
        switch (tipo % TIPOS) {
            case 0: chapa(mb, rx, ry, rz, yaw, sc); break;
            case 1: panel(mb, rx, ry, rz, yaw, sc); break;
            case 2: cano(mb, rx, ry, rz, yaw, sc); break;
            case 3: cupula(mb, rx, ry, rz, yaw, sc); break;
            default: ala(mb, rx, ry, rz, yaw, sc); break;
        }
    }

    
    private static void chapa(MeshBuf mb, float x, float y, float z, float yaw, float sc) {
        float cs = (float) Math.cos(yaw), sn = (float) Math.sin(yaw);
        float[] col = MeshBuf.rnd(7, 3) > 0.6f ? OXIDO : CHAPA_M;
        float hw = 0.55f * sc, hl = 0.70f * sc, t = 0.05f * sc;
        
        quadYaw(mb, x, y + t * 0.5f, z, yaw, -hw, -hl, 0f, 0f, t, col, false);
        quadYaw(mb, x, y + t * 0.5f, z, yaw, 0f, 0f, hw, -hl, t, col, false);
        
        float tilt = 0.6f;
        float cs2 = (float) Math.cos(tilt), sn2 = (float) Math.sin(tilt);
        float y2 = y + hl * sn2 * 0.6f, z2 = -hl - hl * cs2 * 0.6f;
        quadYaw(mb, x, y2 + t * 0.5f, z + z2, yaw, -hw, 0f, 0f, hl, t, col, false);
        quadYaw(mb, x, y2 + t * 0.5f, z + z2, yaw, 0f, 0f, hw, hl, t, col, false);
        
        quadYaw(mb, x, y + t + 0.002f, z, yaw, -hw, -hl, hw, -hl, 0.008f, CHAPA_L, false);
    }

    
    private static void panel(MeshBuf mb, float x, float y, float z, float yaw, float sc) {
        float hw = 0.65f * sc, hl = 0.45f * sc;
        
        quadYaw(mb, x, y + 0.04f * sc, z, yaw, -hw, -hl, hw, hl, 0.05f * sc, PANEL, false);
        
        float t = 0.03f * sc;
        quadYaw(mb, x, y + 0.05f * sc, z, yaw, -hw, -hl, hw, -hl + t, 0.02f * sc, DORADO, false);
        quadYaw(mb, x, y + 0.05f * sc, z, yaw, -hw, hl - t, hw, hl, 0.02f * sc, DORADO, false);
        quadYaw(mb, x, y + 0.05f * sc, z, yaw, -hw, -hl, -hw + t, hl, 0.02f * sc, DORADO, false);
        quadYaw(mb, x, y + 0.05f * sc, z, yaw, hw - t, -hl, hw, hl, 0.02f * sc, DORADO, false);
        
        float gx = 0.30f * sc, gz = 0.20f * sc;
        
    }

    
    private static void cano(MeshBuf mb, float x, float y, float z, float yaw, float sc) {
        Prims pr = new Prims(mb);
        pr.begin(x, y + 0.12f * sc, z, yaw, sc);
        float L = 0.95f;
        pr.limb(-L * 0.5f, 0f, 0f, L * 0.5f, 0f, 0f, 0.10f, 0.10f, 8, true, CHAPA_M);
        
        pr.limb(-L * 0.5f - 0.04f, 0f, 0f, -L * 0.5f + 0.04f, 0f, 0f, 0.14f, 0.14f, 8, true, CHAPA_D);
        pr.limb( L * 0.5f - 0.04f, 0f, 0f,  L * 0.5f + 0.04f, 0f, 0f, 0.14f, 0.14f, 8, true, CHAPA_D);
        
        for (int i = 0; i < 4; i++) {
            float a = i * 1.5708f;
            pr.ball((float)Math.cos(a) * 0.10f, (float)Math.sin(a) * 0.10f, 0f, 0.025f, 5, 3, CHAPA_L);
        }
    }

    
    private static void cupula(MeshBuf mb, float x, float y, float z, float yaw, float sc) {
        float r = 0.45f * sc;
        
        for (int i = 0; i < 8; i++) {
            float a0 = i * 0.7853982f, a1 = (i + 1) * 0.7853982f;
            for (int j = 0; j < 3; j++) {
                float t0 = j / 3f, t1 = (j + 1) / 3f;
                float r0 = r * (float) Math.cos(t0 * 1.5708f);
                float r1 = r * (float) Math.cos(t1 * 1.5708f);
                float y0 = y + 0.05f + r * 0.5f * (float) Math.sin(t0 * 1.5708f);
                float y1 = y + 0.05f + r * 0.5f * (float) Math.sin(t1 * 1.5708f);
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                boolean vent = (i == 2 || i == 5) && j >= 1;
                float[] col = vent ? OSCURO : CHAPA_M;
                mb.quad(x + c0 * r0, y0, z + s0 * r0,
                        x + c1 * r0, y0, z + s1 * r0,
                        x + c1 * r1, y1, z + s1 * r1,
                        x + c0 * r1, y1, z + s0 * r1,
                        c0, 0.3f, s0, col[0], col[1], col[2], false);
            }
        }
        
        mb.box(x, y + 0.03f, z, r * 1.05f, 0.03f, r * 1.05f, yaw, CHAPA_D[0], CHAPA_D[1], CHAPA_D[2], false);
    }

    
    private static void ala(MeshBuf mb, float x, float y, float z, float yaw, float sc) {
        float cs = (float) Math.cos(yaw), sn = (float) Math.sin(yaw);
        float hw = 0.9f * sc, hl = 0.55f * sc, t = 0.05f * sc;
        
        float[][] v = {{0f, -hl}, {-hw, hl}, {hw, hl}};
        
        for (int i = 0; i < 3; i++) {
            float[] a = v[i], b = v[(i + 1) % 3];
            float ax = x + a[0] * cs - a[1] * sn;
            float az = z + a[0] * sn + a[1] * cs;
            float bx = x + b[0] * cs - b[1] * sn;
            float bz = z + b[0] * sn + b[1] * cs;
            mb.tri(ax, y + t, az, bx, y + t, bz, x, y + t, z, 0f, 1f, 0f, CHAPA_M[0], CHAPA_M[1], CHAPA_M[2], false);
            mb.tri(ax, y, az, bx, y, bz, x, y, z, 0f, -1f, 0f, CHAPA_D[0], CHAPA_D[1], CHAPA_D[2], false);
            
            float mxx = (ax + bx) * 0.5f, mzz = (az + bz) * 0.5f;
            float nx = mxx - x, nz = mzz - z;
            float nl = (float) Math.sqrt(nx * nx + nz * nz);
            if (nl > 1e-4f) { nx /= nl; nz /= nl; }
            mb.quad(ax, y, az, bx, y, bz, bx, y + t, bz, ax, y + t, az,
                    nx, 0f, nz, CHAPA_L[0], CHAPA_L[1], CHAPA_L[2], false);
        }
    }

    
    private static void quadYaw(MeshBuf mb, float cx, float cy, float cz, float yaw,
                                float ax, float az, float bx, float bz, float t, float[] c, boolean em) {
        float cs = (float) Math.cos(yaw), sn = (float) Math.sin(yaw);
        float axw = cx + ax * cs - az * sn, azw = cz + ax * sn + az * cs;
        float bxw = cx + bx * cs - bz * sn, bzw = cz + bx * sn + bz * cs;
        mb.quad(axw, cy, azw, bxw, cy, bzw, bxw, cy + t, bzw, axw, cy + t, azw,
                0f, 0f, 1f, c[0], c[1], c[2], em);
    }
}
