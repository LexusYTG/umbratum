package com.lexus.umbratum.models;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.mundo.World;


public class MeshBuf {
    public static final int VF = 10;
    public final float[] v;
    public int n = 0;
    public float alphaMul = 1f;   

    private final float[] P = new float[42 * 3];
    private final float[] bx = new float[8], by = new float[8], bz = new float[8];
    private static final int[][] BOX_FACES = {
        {0, 4, 6, 2}, {1, 3, 7, 5}, {0, 1, 5, 4}, {2, 6, 7, 3}, {0, 2, 3, 1}, {4, 5, 7, 6}
    };

    // ------------------------------------------------------------------------------------------
    //  Culling en CPU (antes de armar/subir los vertices). El espacio de estos buffers es relativo a
    //  la camara (camara en el origen), igual que el shader. Se activa por buffer con 'cull = true'.
    //  - frustum: se descartan entidades enteras (sphereVisible) y triangulos con los 3 vertices fuera
    //    del mismo plano. Se tiene en cuenta la curvatura del mundo (p.y -= d^2 * K) del vertex shader.
    //  - backface: se descartan los triangulos que miran para el lado contrario a la camara (equivale a
    //    GL_CULL_FACE/GL_BACK, con un margen para no cortar caras rasantes).
    // ------------------------------------------------------------------------------------------
    public static boolean cullEnabled = true;
    private static final float[] CP = new float[24];      // 6 planos: nx, ny, nz, d (dentro: n.p + d >= 0)
    private static boolean cullReady = false;
    private static float cullK = 0f;
    private static final float BACK_COS2 = 0.0025f;       // cos^2(~87 grados): margen de caras rasantes
    public boolean cull = false;
    public int culledTris = 0;     // triangulos descartados por el culling en este frame (para el panel debug)

    /** Llamar una vez por frame, despues de cam.update() y antes de armar los buffers. */
    public static void beginCull(com.badlogic.gdx.math.Frustum f, float curveK) {
        com.badlogic.gdx.math.Plane[] pl = f.planes;
        for (int i = 0; i < 6; i++) {
            CP[i * 4]     = pl[i].normal.x;
            CP[i * 4 + 1] = pl[i].normal.y;
            CP[i * 4 + 2] = pl[i].normal.z;
            CP[i * 4 + 3] = pl[i].d;
        }
        cullK = curveK;
        cullReady = true;
    }

    /** Esfera (centro relativo a la camara) potencialmente visible. true si el culling no esta listo. */
    public static boolean sphereVisible(float x, float y, float z, float r) {
        if (!cullReady || !cullEnabled) return true;
        float yy = y - (x * x + z * z) * cullK;
        for (int i = 0; i < 24; i += 4) {
            if (CP[i] * x + CP[i + 1] * yy + CP[i + 2] * z + CP[i + 3] < -r) return false;
        }
        return true;
    }

    /** nx,ny,nz: normal geometrica del triangulo segun su orden final de vertices (sin normalizar). */
    private static boolean culledTri(float ax, float ay, float az, float bx, float by, float bz,
                                     float cx, float cy, float cz, float nx, float ny, float nz) {
        // backface: la camara esta en el origen, asi que (centroide) es el vector camara->triangulo
        float mx = ax + bx + cx, my = ay + by + cy, mz = az + bz + cz;
        float dn = nx * mx + ny * my + nz * mz;
        if (dn > 0f) {
            float nn = nx * nx + ny * ny + nz * nz, mm = mx * mx + my * my + mz * mz;
            if (dn * dn > BACK_COS2 * nn * mm) return true;
        }
        // frustum (con la caida de la curvatura)
        float ya = ay - (ax * ax + az * az) * cullK;
        float yb = by - (bx * bx + bz * bz) * cullK;
        float yc = cy - (cx * cx + cz * cz) * cullK;
        for (int i = 0; i < 24; i += 4) {
            float a = CP[i], b = CP[i + 1], c = CP[i + 2], d = CP[i + 3];
            if (a * ax + b * ya + c * az + d < 0f
             && a * bx + b * yb + c * bz + d < 0f
             && a * cx + b * yc + c * cz + d < 0f) return true;
        }
        return false;
    }

    public MeshBuf(int maxVerts) { v = new float[maxVerts * VF]; }
    public void clear() { n = 0; culledTris = 0; }
    public int vertCount() { return n / VF; }

    
    public static float rnd(int i, int salt) {
        double s = Math.sin(i * 12.9898 + salt * 78.233) * 43758.5453;
        return (float) (s - Math.floor(s));
    }

    public void tri(float ax, float ay, float az, float bx_, float by_, float bz_,
                    float cx, float cy, float cz, float dx, float dy, float dz,
                    float cr, float cg, float cb, boolean emissive) {
        if (n + 3 * VF > v.length) return;
        float ux = bx_ - ax, uy = by_ - ay, uz = bz_ - az;
        float wx = cx - ax, wy = cy - ay, wz = cz - az;
        float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx;
        if (nx * dx + ny * dy + nz * dz < 0f) {
            float t;
            t = bx_; bx_ = cx; cx = t;
            t = by_; by_ = cy; cy = t;
            t = bz_; bz_ = cz; cz = t;
            nx = -nx; ny = -ny; nz = -nz;
        }
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-9f) return;
        if (cull && cullReady && cullEnabled && culledTri(ax, ay, az, bx_, by_, bz_, cx, cy, cz, nx, ny, nz)) { culledTris++; return; }
        if (emissive) { nx = ny = nz = 0f; } else { nx /= l; ny /= l; nz /= l; }
        put(ax, ay, az, cr, cg, cb, nx, ny, nz);
        put(bx_, by_, bz_, cr, cg, cb, nx, ny, nz);
        put(cx, cy, cz, cr, cg, cb, nx, ny, nz);
    }

    private void put(float x, float y, float z, float cr, float cg, float cb, float nx, float ny, float nz) {
        v[n++] = x; v[n++] = y; v[n++] = z;
        v[n++] = Math.min(1f, cr); v[n++] = Math.min(1f, cg); v[n++] = Math.min(1f, cb); v[n++] = alphaMul;
        v[n++] = nx; v[n++] = ny; v[n++] = nz;
    }

    

    /** Triangulo con normal, color y emision por vertice (superficies suaves). Cada vertice: x,y,z,nx,ny,nz,r,g,b. */
    public void triS(float ax, float ay, float az, float anx, float any, float anz, float acr, float acg, float acb,
                     float bx_, float by_, float bz_, float bnx, float bny, float bnz, float bcr, float bcg, float bcb,
                     float cx, float cy, float cz, float cnx, float cny, float cnz, float ccr, float ccg, float ccb,
                     boolean emissive) {
        if (n + 3 * VF > v.length) return;
        float ux = bx_ - ax, uy = by_ - ay, uz = bz_ - az;
        float wx = cx - ax, wy = cy - ay, wz = cz - az;
        float gx = uy * wz - uz * wy, gy = uz * wx - ux * wz, gz = ux * wy - uy * wx;
        if (gx * gx + gy * gy + gz * gz < 1e-14f) return;
        float gs = 1f;
        if (gx * (anx + bnx + cnx) + gy * (any + bny + cny) + gz * (anz + bnz + cnz) < 0f) {
            gs = -1f;
            float t;
            t = bx_; bx_ = cx; cx = t;  t = by_; by_ = cy; cy = t;  t = bz_; bz_ = cz; cz = t;
            t = bnx; bnx = cnx; cnx = t; t = bny; bny = cny; cny = t; t = bnz; bnz = cnz; cnz = t;
            t = bcr; bcr = ccr; ccr = t; t = bcg; bcg = ccg; ccg = t; t = bcb; bcb = ccb; ccb = t;
        }
        if (cull && cullReady && cullEnabled && culledTri(ax, ay, az, bx_, by_, bz_, cx, cy, cz, gx * gs, gy * gs, gz * gs)) { culledTris++; return; }
        if (emissive) { anx = any = anz = bnx = bny = bnz = cnx = cny = cnz = 0f; }
        put(ax, ay, az, acr, acg, acb, anx, any, anz);
        put(bx_, by_, bz_, bcr, bcg, bcb, bnx, bny, bnz);
        put(cx, cy, cz, ccr, ccg, ccb, cnx, cny, cnz);
    }

    public void quad(float ax, float ay, float az, float bx_, float by_, float bz_,
                     float cx, float cy, float cz, float dx_, float dy_, float dz_,
                     float nx, float ny, float nz, float cr, float cg, float cb, boolean emissive) {
        tri(ax, ay, az, bx_, by_, bz_, cx, cy, cz, nx, ny, nz, cr, cg, cb, emissive);
        tri(ax, ay, az, cx, cy, cz, dx_, dy_, dz_, nx, ny, nz, cr, cg, cb, emissive);
    }

    
    public void box(float cx, float cy, float cz, float hx, float hy, float hz, float yaw,
                    float cr, float cg, float cb, boolean emissive) {
        float cs = (float) Math.cos(yaw), sn = (float) Math.sin(yaw);
        for (int i = 0; i < 8; i++) {
            float lx = ((i & 1) == 0 ? -hx : hx), lz = ((i & 4) == 0 ? -hz : hz);
            bx[i] = cx + lx * cs - lz * sn;
            by[i] = cy + ((i & 2) == 0 ? -hy : hy);
            bz[i] = cz + lx * sn + lz * cs;
        }
        for (int[] f : BOX_FACES) {
            float qx = (bx[f[0]] + bx[f[1]] + bx[f[2]] + bx[f[3]]) * 0.25f - cx;
            float qy = (by[f[0]] + by[f[1]] + by[f[2]] + by[f[3]]) * 0.25f - cy;
            float qz = (bz[f[0]] + bz[f[1]] + bz[f[2]] + bz[f[3]]) * 0.25f - cz;
            tri(bx[f[0]], by[f[0]], bz[f[0]], bx[f[1]], by[f[1]], bz[f[1]], bx[f[2]], by[f[2]], bz[f[2]],
                qx, qy, qz, cr, cg, cb, emissive);
            tri(bx[f[0]], by[f[0]], bz[f[0]], bx[f[2]], by[f[2]], bz[f[2]], bx[f[3]], by[f[3]], bz[f[3]],
                qx, qy, qz, cr, cg, cb, emissive);
        }
    }

    
    public void blob(float cx, float cy, float cz, float rx, float ry, float rz,
                     float jit, int sub, int salt, float cr, float cg, float cb,
                     float shLo, float shHi, boolean emissive) {
        float[] V = com.lexus.umbratum.models.MeshBuilder.ICO_V[sub];
        int[] F = com.lexus.umbratum.models.MeshBuilder.ICO_F[sub];
        int nv = V.length / 3;
        for (int i = 0; i < nv; i++) {
            float j = 1f + (rnd(i, salt) - 0.5f) * 2f * jit;
            P[i * 3]     = cx + V[i * 3]     * rx * j;
            P[i * 3 + 1] = cy + V[i * 3 + 1] * ry * j;
            P[i * 3 + 2] = cz + V[i * 3 + 2] * rz * j;
        }
        for (int f = 0; f < F.length / 3; f++) {
            int a = F[f * 3], b = F[f * 3 + 1], c = F[f * 3 + 2];
            float k = 0.92f + 0.16f * rnd(f, salt + 991);
            float mx = (P[a * 3] + P[b * 3] + P[c * 3]) / 3f;
            float my = (P[a * 3 + 1] + P[b * 3 + 1] + P[c * 3 + 1]) / 3f;
            float mz = (P[a * 3 + 2] + P[b * 3 + 2] + P[c * 3 + 2]) / 3f;
            float t = ry > 1e-5f ? Math.max(0f, Math.min(1f, (my - (cy - ry)) / (2f * ry))) : 1f;
            float sh = k * (shLo + (shHi - shLo) * t);
            tri(P[a * 3], P[a * 3 + 1], P[a * 3 + 2], P[b * 3], P[b * 3 + 1], P[b * 3 + 2],
                P[c * 3], P[c * 3 + 1], P[c * 3 + 2], mx - cx, my - cy, mz - cz,
                cr * sh, cg * sh, cb * sh, emissive);
        }
    }
}
