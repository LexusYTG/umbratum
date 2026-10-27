package com.lexus.umbratum.models.sky;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.*;
import com.lexus.umbratum.models.effects.Wind;


public final class Clouds {
    public static final float BASE_HEIGHT = 148f;   
    public static final float CELL = 110f;           
    public static final int GRID = 9;                
    public static final float SCROLL = 2.5f;         
    private static final int MAX_PUFFS_PER_CELL = 12;
    public static final int MAX_VERTS = 30000;

    public final MeshBuf mb = new MeshBuf(MAX_VERTS);

    private boolean built = false;
    private int builtBucket = -1;
    private int ci0, cj0;

    private static float hash(int x, int y) {
        int h = x * 374761393 + y * 668265263;
        h = (h ^ (h >>> 16)) * 0x45d9f3b;
        h = (h ^ (h >>> 16)) * 0x45d9f3b;
        h = h ^ (h >>> 16);
        return (h & 0xffffff) / 16777216f;
    }
    private static float h(int ci, int cj, int salt) { return hash(ci * 31 + salt * 7919, cj * 17 + salt * 104729); }
    private static float vnoise(float x, float y) {
        int xi = (int) Math.floor(x), yi = (int) Math.floor(y);
        float xf = x - xi, yf = y - yi;
        float a = hash(xi, yi), b = hash(xi + 1, yi);
        float c = hash(xi, yi + 1), d = hash(xi + 1, yi + 1);
        float u = xf * xf * (3 - 2 * xf), v = yf * yf * (3 - 2 * yf);
        return a * (1 - u) * (1 - v) + b * u * (1 - v) + c * (1 - u) * v + d * u * v;
    }
    private static float fbm(float x, float y) {
        float s = 0f, amp = 0.5f, f = 1f, tot = 0f;
        for (int i = 0; i < 4; i++) { s += vnoise(x * f, y * f) * amp; tot += amp; amp *= 0.5f; f *= 2f; }
        return s / tot;
    }

    


    public boolean update(float px, float pz, double offX, double offZ, float intensity) {
        int ci = (int) Math.floor((px + offX) / CELL) - GRID / 2;
        int cj = (int) Math.floor((pz + offZ) / CELL) - GRID / 2;
        int bucket = (int)(intensity * 4.99f);
        if (built && ci == ci0 && cj == cj0 && bucket == builtBucket) return false;
        built = true; builtBucket = bucket; ci0 = ci; cj0 = cj;
        rebuild(intensity);
        return true;
    }

    

    public float originX(float px, double offX) { return (float) (ci0 * (double) CELL - offX - px); }
    public float originY(float py) { return BASE_HEIGHT - py; }
    public float originZ(float pz, double offZ) { return (float) (cj0 * (double) CELL - offZ - pz); }

    private void rebuild(float intensity) {
        mb.clear();
        float thr = 0.40f - intensity * 0.26f;                    
        float cr = 1.00f - intensity * 0.38f;
        float cg = 1.00f - intensity * 0.35f;
        float cb = 1.03f - intensity * 0.30f;
        float shLo = 0.58f - intensity * 0.16f;                   
        for (int i = 0; i < GRID; i++)
        for (int j = 0; j < GRID; j++) {
            int ci = ci0 + i, cj = cj0 + j;
            float d = fbm((ci + 0.5f) * 0.4f, (cj + 0.5f) * 0.4f);
            if (d < thr) continue;
            float t = Math.min(1f, (d - thr) / (0.80f - thr));
            float ang = h(ci, cj, 1) * 6.2832f;
            float ca = (float) Math.cos(ang), sa = (float) Math.sin(ang);
            float half = CELL * 0.36f * (0.7f + 0.5f * t);        
            float R = 30f + 26f * t + intensity * 8f;             
            float cx0 = (i + 0.5f) * CELL + (h(ci, cj, 2) - 0.5f) * CELL * 0.35f;
            float cz0 = (j + 0.5f) * CELL + (h(ci, cj, 3) - 0.5f) * CELL * 0.35f;
            int n = 5 + (int) (t * 3.99f);                        
            for (int k = 0; k < n; k++) {
                float u = n > 1 ? (k / (float) (n - 1)) * 2f - 1f : 0f;
                float prof = 1f - u * u * 0.7f;                   
                float r = R * (0.45f + 0.55f * prof) * (0.85f + 0.30f * h(ci, cj, 10 + k));
                float lat = (h(ci, cj, 30 + k) - 0.5f) * 0.5f * R;
                float x = cx0 + ca * u * half - sa * lat;
                float z = cz0 + sa * u * half + ca * lat;
                float cy = r * 0.30f;
                int salt = ci * 7 + cj * 13 + k * 3;
                mb.blob(x, cy, z, r, r * 0.60f, r * 0.95f, 0.20f, 0, salt, cr, cg, cb, shLo, 1.0f, false);
                if ((k & 1) == 0) {                               
                    float ox = (h(ci, cj, 50 + k) - 0.5f) * r * 0.5f, oz = (h(ci, cj, 70 + k) - 0.5f) * r * 0.5f;
                    mb.blob(x + ox, cy + r * 0.55f, z + oz, r * 0.62f, r * 0.40f, r * 0.62f, 0.20f, 0, salt + 1,
                            cr, cg, cb, shLo + 0.10f, 1.0f, false);
                }
            }
        }
    }
}
