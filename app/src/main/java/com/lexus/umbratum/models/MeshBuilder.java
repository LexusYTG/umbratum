package com.lexus.umbratum.models;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;


public class MeshBuilder {
    public static final int VERT_FLOATS = 10;

    
    public static final float[] BARK = {0.30f, 0.20f, 0.12f};
    public static final float[] MOSS = {0.28f, 0.42f, 0.20f};

    private final int seed;

    public MeshBuilder(int seed) { this.seed = seed; }

    
    public static final float[][] ICO_V = new float[2][];
    public static final int[][] ICO_F = new int[2][];
    static {
        float t = (1f + (float) Math.sqrt(5.0)) / 2f;
        float[] v0 = {
            -1, t, 0,   1, t, 0,  -1,-t, 0,   1,-t, 0,
             0,-1, t,   0, 1, t,   0,-1,-t,   0, 1,-t,
             t, 0,-1,   t, 0, 1,  -t, 0,-1,  -t, 0, 1 };
        for (int i = 0; i < 12; i++) {
            float x = v0[i*3], y = v0[i*3+1], z = v0[i*3+2];
            float l = (float) Math.sqrt(x*x + y*y + z*z);
            v0[i*3] = x / l; v0[i*3+1] = y / l; v0[i*3+2] = z / l;
        }
        int[] f0 = {
            0,11,5,  0,5,1,  0,1,7,  0,7,10,  0,10,11,
            1,5,9,   5,11,4, 11,10,2, 10,7,6,  7,1,8,
            3,9,4,   3,4,2,  3,2,6,   3,6,8,   3,8,9,
            4,9,5,   2,4,11, 6,2,10,  8,6,7,   9,8,1 };
        ICO_V[0] = v0; ICO_F[0] = f0;

        float[] v1 = java.util.Arrays.copyOf(v0, 42 * 3);
        int[] f1 = new int[80 * 3];
        int[] cnt = {12};
        java.util.HashMap<Long, Integer> mid = new java.util.HashMap<>();
        int nf = 0;
        for (int i = 0; i < 20; i++) {
            int a = f0[i*3], b = f0[i*3+1], c = f0[i*3+2];
            int ab = icoMid(mid, v1, cnt, a, b);
            int bc = icoMid(mid, v1, cnt, b, c);
            int ca = icoMid(mid, v1, cnt, c, a);
            f1[nf++] = a;  f1[nf++] = ab; f1[nf++] = ca;
            f1[nf++] = b;  f1[nf++] = bc; f1[nf++] = ab;
            f1[nf++] = c;  f1[nf++] = ca; f1[nf++] = bc;
            f1[nf++] = ab; f1[nf++] = bc; f1[nf++] = ca;
        }
        ICO_V[1] = v1; ICO_F[1] = f1;
    }
    private static int icoMid(java.util.HashMap<Long, Integer> m, float[] vv, int[] cnt, int a, int b) {
        long key = ((long) Math.min(a, b) << 32) | Math.max(a, b);
        Integer e = m.get(key);
        if (e != null) return e;
        int i = cnt[0]++;
        float x = vv[a*3] + vv[b*3], y = vv[a*3+1] + vv[b*3+1], z = vv[a*3+2] + vv[b*3+2];
        float l = (float) Math.sqrt(x*x + y*y + z*z);
        vv[i*3] = x / l; vv[i*3+1] = y / l; vv[i*3+2] = z / l;
        m.put(key, i);
        return i;
    }


    
    private static int hash(int x) {
        x = ((x >>> 16) ^ x) * 0x45d9f3b;
        x = ((x >>> 16) ^ x) * 0x45d9f3b;
        return (x >>> 16) ^ x;
    }
    public float rnd(int a, int b, int salt) {
        int h = hash(a * 73856093 + b * 19349663 + salt * 83492791 + seed * 977);
        return (h & 0xffffff) / 16777216f;
    }
    public float hf(int a, int b) {
        int h = hash(a * 7919 + b * 104729 + seed * 31 + 12345);
        return (h & 0xffff) / 65535f;
    }
    public static float clamp01(float x) { return x < 0 ? 0 : (x > 1 ? 1 : x); }

    
    public boolean leafMode = false;   
    

    public boolean biolum = false;
    

    public float customAlpha = -1f;
    


    public boolean sauceCortina = false;
    public float sauceTop = 0f;
    public float sauceLen = 1f;
    


    public boolean groundLeaf = false;

    private int v = 0;
    private float[] buf = new float[1 << 16];

    private void ensure(int extra) {
        if (v + extra > buf.length)
            buf = java.util.Arrays.copyOf(buf, Math.max(buf.length * 2, v + extra));
    }
    private void vert(float x, float y, float z, float[] col, float b, float nx, float ny, float nz) {
        buf[v++] = x; buf[v++] = y; buf[v++] = z;
        float _a = col[3];
        if (leafMode) {
            if (groundLeaf) { float hh = (y - ty) / 1.6f; _a = 1.05f + 0.03f * (hh < 0f ? 0f : (hh > 1f ? 1f : hh)); }
            else _a = 1.10f;
        }
        if (customAlpha > 0f) _a = customAlpha;
        if (sauceCortina) {
            float rel = (sauceTop - y) / sauceLen;
            if (rel < 0f) rel = 0f; if (rel > 1f) rel = 1f;
            _a = 1.030f + 0.010f * rel;
        }
        buf[v++] = col[0] * b; buf[v++] = col[1] * b; buf[v++] = col[2] * b; buf[v++] = _a;
        buf[v++] = nx; buf[v++] = ny; buf[v++] = nz;
    }
    


    public void tri(float ax, float ay, float az, float bx, float by, float bz,
                     float cx, float cy, float cz, float[] col, float br) {
        ensure(3 * VERT_FLOATS);
        float nx, ny, nz;
        if (biolum) {
            nx = 0f; ny = 0f; nz = 0f;
        } else {
            float ux = bx - ax, uy = by - ay, uz = bz - az;
            float vx = cx - ax, vy = cy - ay, vz = cz - az;
            nx = uy * vz - uz * vy; ny = uz * vx - ux * vz; nz = ux * vy - uy * vx;
            float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (l < 1e-12f) { nx = 0; ny = 1; nz = 0; } else { nx /= l; ny /= l; nz /= l; }
        }
        vert(ax, ay, az, col, br, nx, ny, nz);
        vert(bx, by, bz, col, br, nx, ny, nz);
        vert(cx, cy, cz, col, br, nx, ny, nz);
    }
    public void quad(float ax, float ay, float az, float bx, float by, float bz,
                      float cx, float cy, float cz, float dx, float dy, float dz,
                      float[] col, float br) {
        tri(ax, ay, az, bx, by, bz, cx, cy, cz, col, br);
        tri(ax, ay, az, cx, cy, cz, dx, dy, dz, col, br);
    }


    public void reset() { v = 0; }
    public float[] result() { return java.util.Arrays.copyOf(buf, v); }

    
    public float tx, ty, tz, tcs = 1, tsn = 0;
    public void setT(float x, float y, float z, float yaw) {
        groundLeaf = false; tx = x; ty = y; tz = z; tcs = (float) Math.cos(yaw); tsn = (float) Math.sin(yaw);
    }
    public float wX(float lx, float lz) { return tx + lx * tcs - lz * tsn; }
    public float wZ(float lx, float lz) { return tz + lx * tsn + lz * tcs; }

    
    public final float[] pc = {1, 1, 1, 1};
    public float mossAmt = 0f;
    public void setColV(float[] base, float tone, float var, float rv) {
        float f = tone * (1f + (rv - 0.5f) * 2f * var);
        pc[0] = Math.min(1f, base[0] * f);
        pc[1] = Math.min(1f, base[1] * f);
        pc[2] = Math.min(1f, base[2] * f);
        pc[3] = 1f;
    }

    

    public void ptri(float ax, float ay, float az, float bx, float by, float bz,
                      float cx, float cy, float cz,
                      float rx, float ry, float rz, float shade) {
        float Ax = wX(ax, az), Ay = ty + ay, Az = wZ(ax, az);
        float Bx = wX(bx, bz), By = ty + by, Bz = wZ(bx, bz);
        float Cx = wX(cx, cz), Cy = ty + cy, Cz = wZ(cx, cz);
        float Rx = wX(rx, rz), Ry = ty + ry, Rz = wZ(rx, rz);

        float ux = Bx - Ax, uy = By - Ay, uz = Bz - Az;
        float vx = Cx - Ax, vy = Cy - Ay, vz = Cz - Az;
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        float mx = (Ax + Bx + Cx) / 3f - Rx, my = (Ay + By + Cy) / 3f - Ry, mz = (Az + Bz + Cz) / 3f - Rz;
        if (nx * mx + ny * my + nz * mz < 0) {
            float t;
            t = Bx; Bx = Cx; Cx = t;
            t = By; By = Cy; Cy = t;
            t = Bz; Bz = Cz; Cz = t;
            nx = -nx; ny = -ny; nz = -nz;
        }
        float br = shade;
        if (br < 0.25f) br = 0.25f;
        if (br > 1.0f) br = 1.0f;
        tri(Ax, Ay, Az, Bx, By, Bz, Cx, Cy, Cz, pc, br);
    }

    
        
    public void emitBlobLeaf(float cx, float cy, float cz, float rx, float ry, float rz,
                              float jit, int sub, int salt, float[] base, float cvar,
                              float shLo, float shHi) {
        boolean prev = leafMode;
        leafMode = true;
        emitBlob(cx, cy, cz, rx, ry, rz, jit, sub, salt, base, cvar, shLo, shHi);
        leafMode = prev;
    }

public void emitBlob(float cx, float cy, float cz, float rx, float ry, float rz,
                          float jit, int sub, int salt, float[] base, float cvar,
                          float shLo, float shHi) {
        float[] V = ICO_V[sub];
        int[] F = ICO_F[sub];
        int nv = V.length / 3;
        float[] P = new float[nv * 3];
        for (int i = 0; i < nv; i++) {
            float j = 1f + (hf(i, salt) - 0.5f) * 2f * jit;
            P[i*3]     = cx + V[i*3]     * rx * j;
            P[i*3 + 1] = cy + V[i*3 + 1] * ry * j;
            P[i*3 + 2] = cz + V[i*3 + 2] * rz * j;
        }
        for (int f = 0; f < F.length / 3; f++) {
            int a = F[f*3], b = F[f*3+1], c = F[f*3+2];
            float rv = hf(f, salt + 991);
            setColV(base, 1f, cvar, rv);
            if (mossAmt > 0f) {
                float ay = (V[a*3+1] + V[b*3+1] + V[c*3+1]) / 3f;
                if (ay > 0.45f) {
                    float m = Math.min(1f, (ay - 0.45f) * 3f) * mossAmt;
                    float k = 0.9f + 0.2f * rv;
                    pc[0] = pc[0] * (1 - m) + MOSS[0] * k * m;
                    pc[1] = pc[1] * (1 - m) + MOSS[1] * k * m;
                    pc[2] = pc[2] * (1 - m) + MOSS[2] * k * m;
                }
            }
            float cyc = (P[a*3+1] + P[b*3+1] + P[c*3+1]) / 3f;
            float t = clamp01((cyc - (cy - ry)) / (2f * ry));
            ptri(P[a*3], P[a*3+1], P[a*3+2], P[b*3], P[b*3+1], P[b*3+2], P[c*3], P[c*3+1], P[c*3+2],
                 cx, cy, cz, shLo + (shHi - shLo) * t);
        }
    }

    
        
    public void emitTubeLeaf(float[] px, float[] py, float[] pz, float[] pr, int rings, int N,
                              float rot, int salt, float[] base, float cvar,
                              float shLo, float shHi, float shY, boolean capTop) {
        boolean prev = leafMode;
        leafMode = true;
        emitTube(px, py, pz, pr, rings, N, rot, salt, base, cvar, shLo, shHi, shY, capTop);
        leafMode = prev;
    }

public void emitTube(float[] px, float[] py, float[] pz, float[] pr, int rings, int N,
                          float rot, int salt, float[] base, float cvar,
                          float shLo, float shHi, float shY, boolean capTop) {
        float[] RX = new float[rings * N], RY = new float[rings * N], RZ = new float[rings * N];
        for (int k = 0; k < rings; k++)
            for (int i = 0; i < N; i++) {
                float ang = rot + i * 6.2831853f / N;
                float rad = pr[k] * (1f + (hf(k * N + i, salt) - 0.5f) * 0.14f);
                RX[k*N + i] = px[k] + (float) Math.cos(ang) * rad;
                RY[k*N + i] = py[k];
                RZ[k*N + i] = pz[k] + (float) Math.sin(ang) * rad;
            }
        for (int k = 0; k < rings - 1; k++) {
            float mx = (px[k] + px[k+1]) * 0.5f, my = (py[k] + py[k+1]) * 0.5f, mz = (pz[k] + pz[k+1]) * 0.5f;
            float sh = shLo + (shHi - shLo) * clamp01(my / shY);
            for (int i = 0; i < N; i++) {
                int i2 = (i + 1) % N;
                int a = k*N + i, b = k*N + i2, c = (k+1)*N + i2, d = (k+1)*N + i;
                setColV(base, 1f, cvar, hf(a, salt + 17));
                ptri(RX[a], RY[a], RZ[a], RX[b], RY[b], RZ[b], RX[c], RY[c], RZ[c], mx, my, mz, sh);
                setColV(base, 1f, cvar, hf(a, salt + 29));
                ptri(RX[a], RY[a], RZ[a], RX[c], RY[c], RZ[c], RX[d], RY[d], RZ[d], mx, my, mz, sh);
            }
        }
        if (capTop) {
            int k = rings - 1;
            for (int i = 0; i < N; i++) {
                int i2 = (i + 1) % N;
                setColV(base, 0.9f, cvar, hf(i, salt + 41));
                ptri(RX[k*N + i], RY[k*N + i], RZ[k*N + i], RX[k*N + i2], RY[k*N + i2], RZ[k*N + i2],
                     px[k], py[k] + 0.05f, pz[k], px[k], py[k] - 1f, pz[k], 1f);
            }
        }
    }

}
