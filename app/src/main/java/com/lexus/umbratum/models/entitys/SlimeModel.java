package com.lexus.umbratum.models.entitys;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.models.Prims;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.GameLogics;
import com.lexus.umbratum.logica.mundo.Ground;
import java.util.ArrayList;
import java.util.Random;
import com.lexus.umbratum.entitys.aggressive.Slimes;
import com.lexus.umbratum.entitys.aggressive.Slimes.Slime;


public final class SlimeModel {
    public final MeshBuf mb;
    private final Prims P;
    public SlimeModel(MeshBuf mb) { this.mb = mb; this.P = new Prims(mb); }

    
    static final float[] PSEUDO = {0.14f, 0.52f, 0.46f};
    static final float[] PSEUDO_TIP = {0.30f, 0.78f, 0.66f};
    static final float[] VES    = {0.78f, 1.00f, 0.95f};
    static final float[] VANE   = {0.40f, 0.92f, 0.72f};
    static final float[] VANE_DK = {0.18f, 0.55f, 0.48f};
    static final float[] AMBER  = {1.00f, 0.58f, 0.12f};
    static final float[] EYE_DK = {0.05f, 0.08f, 0.07f};

    
    
    
    private void face(float ax, float ay, float az, float bx, float by, float bz,
                      float cx, float cy, float cz, float ox, float oy, float oz, float[] col) {
        float ux = bx - ax, uy = by - ay, uz = bz - az;
        float vx = cx - ax, vy = cy - ay, vz = cz - az;
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-9f) return;
        nx /= l; ny /= l; nz /= l;
        float mx = (ax + bx + cx) / 3f - ox, my = (ay + by + cy) / 3f - oy, mz = (az + bz + cz) / 3f - oz;
        if (nx * mx + ny * my + nz * mz > 0f) {
            P.tri(ax, ay, az, cx, cy, cz, bx, by, bz, nx, ny, nz, col);
        } else {
            P.tri(ax, ay, az, bx, by, bz, cx, cy, cz, -nx, -ny, -nz, col);
        }
    }

    private void fin(float ax, float ay, float az, float bx, float by, float bz,
                     float cx, float cy, float cz, float[] col) {
        float ux = bx - ax, uy = by - ay, uz = bz - az;
        float vx = cx - ax, vy = cy - ay, vz = cz - az;
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-9f) return;
        nx /= l; ny /= l; nz /= l;
        P.tri(ax, ay, az, bx, by, bz, cx, cy, cz, -nx, -ny, -nz, col);
        P.tri(ax, ay, az, cx, cy, cz, bx, by, bz, nx, ny, nz, col);
    }

    private void gem(float cx, float cy, float cz, float rx, float ry, float rz, float[] col) {
        for (int a = -1; a <= 1; a += 2) {
            for (int b = -1; b <= 1; b += 2) {
                for (int c = -1; c <= 1; c += 2) {
                    face(cx + rx * a, cy, cz,
                         cx, cy + ry * b, cz,
                         cx, cy, cz + rz * c,
                         cx, cy, cz, col);
                }
            }
        }
    }

    private void prism(float x1, float y1, float z1, float x2, float y2, float z2,
                       float r1, float r2, int sides, float[] col) {
        float dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6f) return;
        dx /= len; dy /= len; dz /= len;
        float ax = 0f, ay = 1f, az = 0f;
        if (Math.abs(dy) > 0.92f) { ax = 1f; ay = 0f; az = 0f; }
        float ux = dy * az - dz * ay, uy = dz * ax - dx * az, uz = dx * ay - dy * ax;
        float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= ul; uy /= ul; uz /= ul;
        float vx = dy * uz - dz * uy, vy = dz * ux - dx * uz, vz = dx * uy - dy * ux;
        float ox = (x1 + x2) * 0.5f, oy = (y1 + y2) * 0.5f, oz = (z1 + z2) * 0.5f;
        float step = (float) (2.0 * Math.PI / sides);
        float off = step * 0.5f;
        for (int i = 0; i < sides; i++) {
            float a0 = off + i * step, a1 = off + (i + 1) * step;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float p0x = x1 + (ux * c0 + vx * s0) * r1, p0y = y1 + (uy * c0 + vy * s0) * r1, p0z = z1 + (uz * c0 + vz * s0) * r1;
            float p1x = x1 + (ux * c1 + vx * s1) * r1, p1y = y1 + (uy * c1 + vy * s1) * r1, p1z = z1 + (uz * c1 + vz * s1) * r1;
            float q0x = x2 + (ux * c0 + vx * s0) * r2, q0y = y2 + (uy * c0 + vy * s0) * r2, q0z = z2 + (uz * c0 + vz * s0) * r2;
            float q1x = x2 + (ux * c1 + vx * s1) * r2, q1y = y2 + (uy * c1 + vy * s1) * r2, q1z = z2 + (uz * c1 + vz * s1) * r2;
            face(p0x, p0y, p0z, p1x, p1y, p1z, q1x, q1y, q1z, ox, oy, oz, col);
            face(p0x, p0y, p0z, q1x, q1y, q1z, q0x, q0y, q0z, ox, oy, oz, col);
            face(x2, y2, z2, q0x, q0y, q0z, q1x, q1y, q1z, x1, y1, z1, col);
        }
    }

    
    
    
    

    public void buildHead(MeshBuf mb, float time) {
        mb.clear();
        float t = (System.currentTimeMillis() % 100000L) / 1000f;
        float pulse = 1f + 0.15f * (float) Math.sin(t * 3.0f);
        
        mb.alphaMul = 0.65f;
        mb.blob(0f, 0.30f, 0.40f, 0.55f * pulse, 0.50f * pulse, 0.55f * pulse, 0.10f, 1, 7, 0.15f, 0.90f, 0.35f, 0.7f, 1f, true);
        
        mb.alphaMul = 0.85f;
        mb.blob(0f, 0.30f, 0.40f, 0.25f, 0.22f, 0.25f, 0.05f, 0, 19, 0.85f, 1.00f, 0.55f, 0.9f, 1f, true);
        mb.alphaMul = 1f;
    }

    public void build(java.util.List<Slimes.Slime> list, float px, float py, float pz) {
        mb.clear();
        float t = (System.currentTimeMillis() % 1000000L) / 1000f;
        for (Slime s : list) {
            float rx = World.wrapD(s.x - px), rz = World.wrapD(s.z - pz), ry = s.y - py;
            if (rx * rx + rz * rz > 45f * 45f) continue;
            
            
            
            float S = s.gigante ? 1.8f : 1f;
            float defY = 1f - s.sq;
            float sy = defY * S;
            float sxz = S / (float) Math.sqrt(Math.max(0.5f, defY));
            float cy = ry + 0.42f * defY * S;
            float f = s.flash;
            float ph = s.id * 1.7f;
            float pulse = 1f + 0.12f * (float) Math.sin(t * 2.6f + ph);

            
            mb.alphaMul = 0.72f;
            mb.alphaMul = 0.62f;   
            mb.alphaMul = 0.55f;   
            mb.blob(rx, cy, rz, 0.50f * sxz, 0.45f * sy, 0.50f * sxz, 0.07f, 1, s.id * 7 + 3,
                    0.20f + 0.6f * f, 0.72f + 0.2f * f, 0.58f + 0.4f * f, 0.72f, 1f, false);
            mb.alphaMul = 1f;      
            mb.alphaMul = 1f;      

            
            mb.alphaMul = 0.72f;
            mb.blob(rx, cy + 0.02f * sy, rz, 0.17f * sxz * pulse, 0.16f * sy * pulse, 0.17f * sxz * pulse, 0.05f, 1, s.id * 13 + 5,
                    1.00f, 0.55f + 0.4f * f, 0.12f + 0.5f * f, 0.95f, 1f, false);

            
            P.begin(rx, ry, rz, s.yaw, 1f);

            
            P.glow = true;
            for (int k = 0; k < 4; k++) {
                float a = t * 0.7f + k * 1.6f + ph;
                float vx = (float) Math.cos(a) * 0.23f * sxz;
                float vz = (float) Math.sin(a) * 0.23f * sxz;
                float vy = (0.40f + 0.12f * (float) Math.sin(t * 1.3f + k * 2f + ph) + 0.05f * k) * sy;
                float r = 0.030f + 0.008f * k;
                gem(vx, vy, vz, r * sxz, r * sy, r * sxz, VES);
            }
            P.glow = false;

            
            int n = 6;
            for (int i = 0; i < n; i++) {
                float a = i * (float) (Math.PI * 2.0 / n) + ph * 0.3f;
                float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
                float sw = (float) Math.sin(t * 1.9f + i * 1.3f + ph) * 0.04f;
                float rimR = 0.46f * sxz, outR = (0.60f + 0.08f * s.sq * 4f) * sxz + sw;
                float rimY = 0.14f * sy;
                prism(ca * rimR, rimY, sa * rimR, ca * outR, 0.025f, sa * outR, 0.075f, 0.030f, 3, PSEUDO);
                gem(ca * outR, 0.020f, sa * outR, 0.045f, 0.022f, 0.045f, PSEUDO_TIP);
            }

            
            float[][] vb = {{-0.12f, 0.80f, -0.04f}, {0.12f, 0.80f, -0.04f}, {0f, 0.84f, -0.18f}};
            for (int k = 0; k < 3; k++) {
                float bx = vb[k][0] * sxz, by = vb[k][1] * sy, bz = vb[k][2] * sxz;
                float sw = (float) Math.sin(t * 1.8f + k * 1.4f + ph);
                float tx = bx + sw * 0.07f, ty = by + 0.22f + 0.03f * sw, tz = bz - 0.10f;
                fin(bx - 0.05f, by, bz, bx + 0.05f, by, bz, tx, ty, tz, (k == 2) ? VANE_DK : VANE);
                P.glow = true;
                gem(tx, ty, tz, 0.012f, 0.012f, 0.012f, AMBER);
                P.glow = false;
            }

            
            float[][] ep = {{-0.17f, 0.52f, 0.44f}, {0.17f, 0.52f, 0.44f}, {0f, 0.66f, 0.40f}};
            for (int k = 0; k < 3; k++) {
                float ex = ep[k][0] * sxz, ey = ep[k][1] * sy, ez = ep[k][2] * sxz;
                float er = (k == 2) ? 0.7f : 1f;
                gem(ex, ey, ez, 0.050f * er, 0.070f * er, 0.040f * er, EYE_DK);
                P.glow = true;
                gem(ex, ey, ez + 0.030f * er, 0.026f * er, 0.040f * er, 0.020f * er, AMBER);
                P.glow = false;
            }
        }
    }

}
