package com.lexus.umbratum.models;
import com.lexus.umbratum.*;


public class Prims {
    private final MeshBuf mb;
    private float ox, oy, oz, cyw = 1f, syw = 0f, sc = 1f;
    
    public boolean glow = false;
    private final float[] tA = new float[3], tB = new float[3], tC = new float[3];

    public Prims(MeshBuf mb) { this.mb = mb; }

    public void begin(float x, float y, float z, float yaw, float scale) {
        ox = x; oy = y; oz = z;
        cyw = (float) Math.cos(yaw);
        syw = (float) Math.sin(yaw);
        sc = scale;
        glow = false;
    }

    private void toWorld(float lx, float ly, float lz, float[] out) {
        lx *= sc; ly *= sc; lz *= sc;
        out[0] = ox + lx * cyw + lz * syw;
        out[1] = oy + ly;
        out[2] = oz - lx * syw + lz * cyw;
    }

    
    public void tri(float ax, float ay, float az, float bx, float by, float bz,
                    float cx, float cy, float cz,
                    float nx, float ny, float nz, float[] col) {
        float ux = bx - ax, uy = by - ay, uz = bz - az;
        float vx = cx - bx, vy = cy - by, vz = cz - bz;
        float gx = uy * vz - uz * vy, gy = uz * vx - ux * vz, gz = ux * vy - uy * vx;
        if (gx * nx + gy * ny + gz * nz < 0f) {
            float t = bx; bx = cx; cx = t;
            t = by; by = cy; cy = t;
            t = bz; bz = cz; cz = t;
        }
        float nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (nl > 1e-6f) { nx /= nl; ny /= nl; nz /= nl; }
        toWorld(ax, ay, az, tA);
        toWorld(bx, by, bz, tB);
        toWorld(cx, cy, cz, tC);
        float wx = nx * cyw + nz * syw;
        float wz = -nx * syw + nz * cyw;
        mb.tri(tA[0], tA[1], tA[2], tB[0], tB[1], tB[2], tC[0], tC[1], tC[2],
               wx, ny, wz, col[0], col[1], col[2], glow);
    }

    
    public void tri2(float ax, float ay, float az, float bx, float by, float bz,
                     float cx, float cy, float cz,
                     float nx, float ny, float nz, float[] col) {
        tri(ax, ay, az, bx, by, bz, cx, cy, cz, nx, ny, nz, col);
        tri(ax, ay, az, bx, by, bz, cx, cy, cz, -nx, -ny, -nz, col);
    }

    
    public void ellipsoid(float cx, float cy, float cz, float rx, float ry, float rz,
                          int S, int L, float[] col) {
        for (int j = 0; j < L; j++) {
            double p0 = -Math.PI / 2 + Math.PI * j / L;
            double p1 = -Math.PI / 2 + Math.PI * (j + 1) / L;
            float y0 = (float) Math.sin(p0), r0 = (float) Math.cos(p0);
            float y1 = (float) Math.sin(p1), r1 = (float) Math.cos(p1);
            for (int i = 0; i < S; i++) {
                double a0 = 2 * Math.PI * i / S, a1 = 2 * Math.PI * (i + 1) / S;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                
                float aX = c0 * r0, aZ = s0 * r0;
                float bX = c1 * r0, bZ = s1 * r0;
                float cX = c1 * r1, cZ = s1 * r1;
                float dX = c0 * r1, dZ = s0 * r1;
                float mx = (aX + bX + cX + dX) * 0.25f;
                float my = (y0 + y1) * 0.5f;
                float mz = (aZ + bZ + cZ + dZ) * 0.25f;
                float nx = mx / rx, ny = my / ry, nz = mz / rz;
                if (j > 0) {
                    tri(cx + aX * rx, cy + y0 * ry, cz + aZ * rz,
                        cx + bX * rx, cy + y0 * ry, cz + bZ * rz,
                        cx + cX * rx, cy + y1 * ry, cz + cZ * rz, nx, ny, nz, col);
                }
                if (j < L - 1) {
                    tri(cx + aX * rx, cy + y0 * ry, cz + aZ * rz,
                        cx + cX * rx, cy + y1 * ry, cz + cZ * rz,
                        cx + dX * rx, cy + y1 * ry, cz + dZ * rz, nx, ny, nz, col);
                }
            }
        }
    }

    public void ball(float cx, float cy, float cz, float r, int S, int L, float[] col) {
        ellipsoid(cx, cy, cz, r, r, r, S, L, col);
    }

    
    public void limb(float ax, float ay, float az, float bx, float by, float bz,
                     float r0, float r1, int N, boolean caps, float[] col) {
        float ex = bx - ax, ey = by - ay, ez = bz - az;
        float len = (float) Math.sqrt(ex * ex + ey * ey + ez * ez);
        if (len < 1e-6f) return;
        float ux = ex / len, uy = ey / len, uz = ez / len;
        float px, py, pz;
        if (Math.abs(uy) > 0.9f) { px = 1f; py = 0f; pz = 0f; } else { px = 0f; py = 1f; pz = 0f; }
        float qx = uy * pz - uz * py, qy = uz * px - ux * pz, qz = ux * py - uy * px;
        float ql = (float) Math.sqrt(qx * qx + qy * qy + qz * qz);
        qx /= ql; qy /= ql; qz /= ql;
        float rx = uy * qz - uz * qy, ry = uz * qx - ux * qz, rz = ux * qy - uy * qx;
        for (int i = 0; i < N; i++) {
            double a0 = 2 * Math.PI * i / N, a1 = 2 * Math.PI * (i + 1) / N;
            double am = (a0 + a1) * 0.5;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float cm = (float) Math.cos(am), sm = (float) Math.sin(am);
            float d0x = qx * c0 + rx * s0, d0y = qy * c0 + ry * s0, d0z = qz * c0 + rz * s0;
            float d1x = qx * c1 + rx * s1, d1y = qy * c1 + ry * s1, d1z = qz * c1 + rz * s1;
            float nx = qx * cm + rx * sm, ny = qy * cm + ry * sm, nz = qz * cm + rz * sm;
            float vax = ax + d0x * r0, vay = ay + d0y * r0, vaz = az + d0z * r0;
            float vbx = ax + d1x * r0, vby = ay + d1y * r0, vbz = az + d1z * r0;
            float vcx = bx + d1x * r1, vcy = by + d1y * r1, vcz = bz + d1z * r1;
            float vdx = bx + d0x * r1, vdy = by + d0y * r1, vdz = bz + d0z * r1;
            tri(vax, vay, vaz, vbx, vby, vbz, vcx, vcy, vcz, nx, ny, nz, col);
            tri(vax, vay, vaz, vcx, vcy, vcz, vdx, vdy, vdz, nx, ny, nz, col);
            if (caps) {
                tri(bx, by, bz, vdx, vdy, vdz, vcx, vcy, vcz, ux, uy, uz, col);
                tri(ax, ay, az, vax, vay, vaz, vbx, vby, vbz, -ux, -uy, -uz, col);
            }
        }
    }
}
