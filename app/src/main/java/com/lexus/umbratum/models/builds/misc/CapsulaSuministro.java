package com.lexus.umbratum.models.builds.misc;
import com.lexus.umbratum.models.MeshBuf;


public final class CapsulaSuministro {
    private static final float R = 0.42f, H = 1.10f;
    private static final int SEGS = 14, RINGS = 10;

    private static final float[] SHELL  = {0.68f, 0.68f, 0.72f};
    private static final float[] RING   = {0.42f, 0.44f, 0.48f};
    private static final float[] HATCH  = {0.30f, 0.32f, 0.38f};
    private static final float[] BLUE   = {0.32f, 0.62f, 0.98f};
    private static final float[] ANT    = {0.55f, 0.56f, 0.60f};
    private static final float[] BEACON = {0.95f, 0.25f, 0.15f};

    private final MeshBuf mb;
    public CapsulaSuministro(MeshBuf mb) { this.mb = mb; }

    private static float ovoidR(float t) { return R * (float) Math.sqrt(Math.max(0f, 1f - t * t)) * (1f + 0.28f * t); }

    
    public void draw(float x, float y, float z, float yaw, float open, float time) {
        float fx = (float) Math.sin(yaw), fz = (float) Math.cos(yaw);
        float px = fz, pz = -fx;

        
        float[][] P = new float[(RINGS + 1) * SEGS][3];
        for (int i = 0; i <= RINGS; i++) {
            float t = i / (float) RINGS;
            float r = ovoidR(t);
            for (int j = 0; j < SEGS; j++) {
                float a = (float) (j * 6.2831853 / SEGS);
                int k = i * SEGS + j;
                P[k][0] = x + (float) Math.cos(a) * r;
                P[k][1] = y + t * H;
                P[k][2] = z + (float) Math.sin(a) * r;
            }
        }
        float cyH = y + 0.5f * H;
        float R_HOLE = 0.20f;
        for (int i = 0; i < RINGS; i++) {
            for (int j = 0; j < SEGS; j++) {
                int jn = (j + 1) % SEGS;
                int a = i * SEGS + j, b = i * SEGS + jn, c = (i + 1) * SEGS + jn, d = (i + 1) * SEGS + j;
                float mx = (P[a][0] + P[b][0] + P[c][0] + P[d][0]) * 0.25f;
                float my = (P[a][1] + P[b][1] + P[c][1] + P[d][1]) * 0.25f;
                float mz = (P[a][2] + P[b][2] + P[c][2] + P[d][2]) * 0.25f;
                float rx = mx - x, rz = mz - z;
                float dotF = rx * fx + rz * fz, lat = rx * px + rz * pz;
                
                if (dotF > 0f && Math.hypot(lat - 0.24f, my - cyH + 0.06f) < R_HOLE + 0.08f) continue;
                float nl = (float) Math.sqrt(rx * rx + rz * rz);
                float nx = rx, nz = rz;
                if (nl > 1e-6f) { nx /= nl; nz /= nl; }
                float pv = 0.92f + 0.16f * MeshBuf.rnd((i / 3) * 16 + (j / 4), 5);
                float c0 = SHELL[0] * pv, c1 = SHELL[1] * pv, c2 = SHELL[2] * pv;
                
                float tm = (my - y) / H;
                if (tm < 0.12f) { c0 *= 0.55f; c1 *= 0.55f; c2 *= 0.55f; }
                mb.quad(P[a][0], P[a][1], P[a][2], P[b][0], P[b][1], P[b][2],
                        P[c][0], P[c][1], P[c][2], P[d][0], P[d][1], P[d][2],
                        nx, 0f, nz, c0, c1, c2, false);
            }
        }

        
        ringBand(x, y, z, 0.30f, 0.05f, RING, fx, fz, cyH);
        ringBand(x, y, z, 0.72f, 0.05f, RING, fx, fz, cyH);

        
        hatch(x + fx * 0.06f, cyH - 0.06f, z + fz * 0.06f, fx, fz, px, pz, open, time);

        
        float tipY = y + H + 0.30f;
        mb.box(x, y + H + 0.12f, z, 0.014f, 0.14f, 0.014f, 0f, ANT[0], ANT[1], ANT[2], false);
        float blink = 0.55f + 0.45f * (float) Math.sin(time * 6f);
        mb.blob(x, tipY, z, 0.045f, 0.045f, 0.045f, 0.05f, 0, 61,
                BEACON[0] * blink, BEACON[1] * blink, BEACON[2] * blink, 0.8f, 1f, true);
    }

    private void ringBand(float x, float y, float z, float t, float halfH, float[] c, float fx, float fz, float cyH) {
        float r = ovoidR(t) * 1.03f;
        float rIn = ovoidR(t) * 0.98f;
        float cy = y + t * H;
        float px = fz, pz = -fx;
        float R_HOLE = 0.20f;
        for (int i = 0; i < SEGS; i++) {
            float a0 = (float) (i * 6.2831853 / SEGS);
            float a1 = (float) ((i + 1) * 6.2831853 / SEGS);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float cxm = (c0 + c1) * 0.5f, szm = (s0 + s1) * 0.5f;
            float dotF = cxm * fx + szm * fz, lat = (cxm * px + szm * pz) * r;
            if (dotF > 0f && Math.hypot(lat - 0.24f, cy - cyH + 0.06f) < R_HOLE + 0.12f) continue;
            float x0 = x + c0 * r, z0 = z + s0 * r;
            float x1 = x + c1 * r, z1 = z + s1 * r;
            mb.quad(x0, cy - halfH, z0, x1, cy - halfH, z1, x1, cy + halfH, z1, x0, cy + halfH, z0,
                    cxm, 0f, szm, c[0], c[1], c[2], false);
            mb.quad(x + c0 * rIn, cy + halfH, z + s0 * rIn, x0, cy + halfH, z0,
                    x1, cy + halfH, z1, x + c1 * rIn, cy + halfH, z + s1 * rIn,
                    0f, 1f, 0f, c[0] * 1.15f, c[1] * 1.15f, c[2] * 1.15f, false);
        }
    }

    private void hatch(float cx, float cy, float cz, float fx, float fz, float px, float pz, float open, float time) {
        
        final int N = 14;
        float R_HOLE = 0.20f;
        float Rc = R_HOLE + 0.10f;
        
        float ox = cx + fx * 0.20f, oz = cz + fz * 0.20f;
        float[] r0 = new float[N + 1], r1 = new float[N + 1];
        float[] rx0 = new float[N + 1], rx1 = new float[N + 1];
        float[] rz0 = new float[N + 1], rz1 = new float[N + 1];
        for (int i = 0; i <= N; i++) {
            float a = (float) (i * 6.2831853 / N);
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            
            float u = ca, v = sa;
            float dx1 = fx * u + px * v, dz1 = fz * u + pz * v;
            r0[i] = R_HOLE; r1[i] = Rc;
            rx0[i] = ox + dx1 * R_HOLE; rz0[i] = oz + dz1 * R_HOLE;
            rx1[i] = ox + dx1 * Rc;     rz1[i] = oz + dz1 * Rc;
        }
        float ny = (float) Math.sin((open - 0.5f) * 0.6f);
        for (int i = 0; i < N; i++) {
            
            mb.quad(rx0[i], cy, rz0[i], rx0[i + 1], cy, rz0[i + 1],
                    rx1[i + 1], cy, rz1[i + 1], rx1[i], cy, rz1[i],
                    fx, 0.15f, fz, BLUE[0], BLUE[1], BLUE[2], true);
            
            float push = open * 0.08f;
            mb.quad(rx0[i], cy + 0.01f, rz0[i], rx0[i + 1], cy + 0.01f, rz0[i + 1],
                    rx0[i + 1] - fx * push, cy + 0.01f + push * 0.4f, rz0[i + 1] - fz * push,
                    rx0[i] - fx * push, cy + 0.01f + push * 0.4f, rz0[i] - fz * push,
                    -fx, 0.3f, -fz, HATCH[0], HATCH[1], HATCH[2], false);
        }
    }
}
