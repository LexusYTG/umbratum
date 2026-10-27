package com.lexus.umbratum.models.builds.misc;
import com.lexus.umbratum.logica.builds.Cocinas;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;


public final class Cocina {
    private final MeshBuf mb;
    private float ox, oy, oz;

    public Cocina(MeshBuf mb) { this.mb = mb; }
    public void begin(float px, float py, float pz) { ox = px; oy = py; oz = pz; }

    private float rx(float x) { return World.wrapD(x - ox); }
    private float rz(float z) { return World.wrapD(z - oz); }

    private void stone(float x, float y, float z, int k, float sc, float cr, float cg, float cb, boolean em) {
        
        mb.blob(x, y, z, 0.15f * sc, 0.10f * sc, 0.14f * sc, 0.03f, 0, k + 11,
                cr, cg, cb, 0.72f, 1f, em);
    }

    
    private void patas(float cx, float cy, float cz, float rot, float sc, float cr, float cg, float cb, boolean em) {
        
        final float[][] p = {{-0.42f, -0.42f}, {0.42f, -0.42f}, {-0.42f, 0.42f}, {0.42f, 0.42f}};
        float ca = (float) Math.cos(rot), sa = (float) Math.sin(rot);
        for (int i = 0; i < 4; i++) {
            float lx = p[i][0], lz = p[i][1];
            float wx = lx * ca - lz * sa;
            float wz = lx * sa + lz * ca;
            float px = cx + wx * sc, pz = cz + wz * sc;
            stone(px, cy + 0.11f * sc, pz, i * 2,     sc * 0.95f, cr, cg, cb, em);
            stone(px, cy + 0.31f * sc, pz, i * 2 + 1, sc * 1.00f, cr, cg, cb, em);
        }
    }

    
    private void plancha(float cx, float cy, float cz, float rot, float sc, float cr, float cg, float cb, boolean em) {
        float ca = (float) Math.cos(rot), sa = (float) Math.sin(rot);
        
        
        mb.box(cx, cy + 0.48f * sc, cz, 0.60f * sc, 0.06f * sc, 0.60f * sc, -rot,
                cr, cg, cb, em);
        
        mb.box(cx, cy + 0.48f * sc, cz, 0.62f * sc, 0.02f * sc, 0.62f * sc, -rot,
                cr * 0.75f, cg * 0.75f, cb * 0.75f, em);
    }

    
    public void draw(float x, float y, float z, float rot, boolean site, int laminas, int stones, float pop, float time,
                     java.util.List<float[]> carnes) {
        float cx = rx(x), cy = y - oy, cz = rz(z);
        float sc = 1f + 0.05f * pop;
        float[] col = {0.55f, 0.55f, 0.58f};
        if (!site) {
            patas(cx, cy, cz, rot, sc, col[0], col[1], col[2], false);
            plancha(cx, cy, cz, rot, sc, col[0], col[1], col[2], false);
            
            if (carnes != null) {
                float ca = (float) Math.cos(rot), sa = (float) Math.sin(rot);
                for (int i = 0; i < carnes.size(); i++) {
                    float[] m = carnes.get(i);
                    float wx = m[0] * ca - m[1] * sa;
                    float wz = m[0] * sa + m[1] * ca;
                    float px = cx + wx, pz = cz + wz;
                    float py = cy + 0.55f * sc + 0.02f;
                    int kind = (int) m[3];
                    int st = (int) m[4];
                    float cr, cg, cb;
                    if (st == 1)      { cr = 0.55f; cg = 0.32f; cb = 0.15f; }
                    else if (st == 2) { cr = 0.10f; cg = 0.08f; cb = 0.06f; }
                    else              { cr = 0.78f; cg = 0.30f; cb = 0.24f; }
                    float hx = (kind == 1) ? 0.11f : 0.075f;
                    float hz = (kind == 1) ? 0.09f : 0.06f;
                    mb.box(px, py + 0.035f, pz, hx, 0.035f, hz, -rot, cr, cg, cb, false);
                    if (st == 2) {
                        float a0 = mb.alphaMul;
                        mb.alphaMul = 0.35f;
                        for (int k = 0; k < 3; k++) {
                            float t = (time * 0.4f + k * 0.33f) % 1f;
                            mb.box(px + (float) Math.sin(time * 2f + k) * 0.04f,
                                    py + 0.10f + t * 0.6f,
                                    pz + (float) Math.cos(time * 1.7f + k) * 0.04f,
                                    0.04f + t * 0.05f, 0.04f + t * 0.05f, 0.04f + t * 0.05f, 0f,
                                    0.25f, 0.25f, 0.25f, true);
                        }
                        mb.alphaMul = a0;
                    }
                }
            }
        } else {
            
            final float[][] p = {{-0.42f, -0.42f}, {0.42f, -0.42f}, {-0.42f, 0.42f}, {0.42f, 0.42f}};
            int nPatas = Math.min(4, stones / 2);
            float ca2 = (float) Math.cos(rot), sa2 = (float) Math.sin(rot);
            for (int i = 0; i < nPatas; i++) {
                float lx = p[i][0], lz = p[i][1];
                float wx = lx * ca2 - lz * sa2;
                float wz = lx * sa2 + lz * ca2;
                float px = cx + wx * sc, pz = cz + wz * sc;
                stone(px, cy + 0.11f * sc, pz, i * 2,     sc * 0.95f, col[0], col[1], col[2], false);
                if (stones >= i * 2 + 2)
                    stone(px, cy + 0.31f * sc, pz, i * 2 + 1, sc * 1.00f, col[0], col[1], col[2], false);
            }
            
            if (laminas >= 2) {
                plancha(cx, cy, cz, rot, sc, col[0], col[1], col[2], false);
            } else {
                float pu = 0.5f + 0.5f * (float) Math.sin(time * 4f);
                for (int k = 0; k < 2 - laminas; k++) {
                    mb.box(cx + (k - 0.5f) * 0.6f, cy + 0.48f * sc, cz, 0.28f * sc, 0.02f * sc, 0.55f * sc, -rot,
                           0.3f, 0.5f + 0.3f * pu, 0.85f, true);
                }
            }
            
            int faltan = 6 - stones;
            for (int k = 0; k < faltan; k++) {
                float a = k * 1.7f;
                mb.box(cx + (float) Math.cos(a) * 0.9f, cy + 0.06f, cz + (float) Math.sin(a) * 0.9f,
                       0.09f, 0.05f, 0.09f, a, 0.3f, 0.5f + 0.3f * (0.5f + 0.5f * (float) Math.sin(time * 4f)), 0.9f, true);
            }
        }
    }

    
    public void drawGhost(float x, float y, float z, float rot, boolean valid, float time) {
        float pu = 0.5f + 0.5f * (float) Math.sin(time * 5f);
        float cr, cg, cb;
        if (valid) { cr = 0.35f + 0.15f * pu; cg = 0.90f; cb = 1.00f; }
        else       { cr = 1.00f;              cg = 0.20f + 0.10f * pu; cb = 0.20f; }
        float cx = rx(x), cy = y - oy, cz = rz(z);
        patas(cx, cy, cz, rot, 1f, cr, cg, cb, true);
        plancha(cx, cy, cz, rot, 1f, cr, cg, cb, true);
    }
}
