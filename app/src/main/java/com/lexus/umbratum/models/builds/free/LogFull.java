package com.lexus.umbratum.models.builds.free;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.GameLogics;

import com.lexus.umbratum.logica.mundo.Logs;
public final class LogFull {
    private LogFull() {}

    private static final float[] COS = new float[8], SIN = new float[8];
    static {
        for (int i = 0; i < 8; i++) {
            float a = 0.3927f + i * 0.7853982f;               
            COS[i] = (float) Math.cos(a); SIN[i] = (float) Math.sin(a);
        }
    }

    
    public static void draw(MeshBuf mb, float cx, float cy, float cz, float yaw, boolean upright,
                            float rad, float len, int seed, boolean ghost, float gr, float gg, float gb) {
        draw(mb, cx, cy, cz, yaw, upright, rad, len, seed, ghost, gr, gg, gb, false);
    }

    
    public static void draw(MeshBuf mb, float cx, float cy, float cz, float yaw, boolean upright,
                            float rad, float len, int seed, boolean ghost, float gr, float gg, float gb,
                            boolean semi) {
        draw(mb, cx, cy, cz, yaw, upright, rad, len, seed, ghost, gr, gg, gb, semi, 0f);
    }

    private static final float[] RC = new float[8], RS = new float[8];   

    
    public static void draw(MeshBuf mb, float cx, float cy, float cz, float yaw, boolean upright,
                            float rad, float len, int seed, boolean ghost, float gr, float gg, float gb,
                            boolean semi, float roll) {
        if (semi) { drawSemi(mb, cx, cy, cz, yaw, upright, rad, len, seed, ghost, gr, gg, gb); return; }
        final float[] CS, SN;
        if (roll != 0f && !upright) {
            roll = roll % 6.2831855f;
            float cr = (float) Math.cos(roll), sr = (float) Math.sin(roll);
            for (int i = 0; i < 8; i++) { RC[i] = COS[i] * cr - SIN[i] * sr; RS[i] = SIN[i] * cr + COS[i] * sr; }
            CS = RC; SN = RS;
        } else { CS = COS; SN = SIN; }
        float ex, ey, ez, ux, uy, uz;
        if (upright) {
            
            float cy_ = (float) Math.cos(yaw), sy_ = (float) Math.sin(yaw);
            ex = 0f; ey = 1f; ez = 0f;
            ux = cy_; uy = 0f; uz = sy_;
        } else {
            float dx = (float) Math.sin(yaw), dz = (float) Math.cos(yaw);
            ex = dx; ey = 0f; ez = dz;
            ux = -dz; uy = 0f; uz = dx;
        }
        float vx = ey * uz - ez * uy;
        float vy = ez * ux - ex * uz;
        float vz = ex * uy - ey * ux;
        float h = len * 0.5f;
        float ax = cx - ex * h, ay = cy - ey * h, az = cz - ez * h;
        float bx = cx + ex * h, by = cy + ey * h, bz = cz + ez * h;
        float v = 0.86f + 0.28f * MeshBuf.rnd(seed, 3);
        for (int i = 0; i < 8; i++) {
            int j = (i + 1) & 7;
            float ci = CS[i], si = SN[i], cj = CS[j], sj = SN[j];
            float k = 0.9f + 0.1f * (i & 1);
            float r = ghost ? gr : 0.30f * v * k, g = ghost ? gg : 0.20f * v * k, b = ghost ? gb : 0.12f * v * k;
            float px0 = ux * ci + vx * si, py0 = uy * ci + vy * si, pz0 = uz * ci + vz * si;
            float px1 = ux * cj + vx * sj, py1 = uy * cj + vy * sj, pz1 = uz * cj + vz * sj;
            mb.quad(ax + px0 * rad, ay + py0 * rad, az + pz0 * rad,
                    ax + px1 * rad, ay + py1 * rad, az + pz1 * rad,
                    bx + px1 * rad, by + py1 * rad, bz + pz1 * rad,
                    bx + px0 * rad, by + py0 * rad, bz + pz0 * rad,
                    px0 + px1, py0 + py1, pz0 + pz1, r, g, b, ghost);
        }
        for (int e = 0; e < 2; e++) {                          
            float fx0 = e == 0 ? ax : bx, fy0 = e == 0 ? ay : by, fz0 = e == 0 ? az : bz;
            float sg = e == 0 ? -1f : 1f;
            for (int i = 0; i < 8; i++) {
                int j = (i + 1) & 7;
                float r = ghost ? gr * 0.8f : 0.72f * v, g = ghost ? gg * 0.8f : 0.57f * v, b = ghost ? gb * 0.8f : 0.36f * v;
                float px0 = ux * CS[i] + vx * SN[i], py0 = uy * CS[i] + vy * SN[i], pz0 = uz * CS[i] + vz * SN[i];
                float px1 = ux * CS[j] + vx * SN[j], py1 = uy * CS[j] + vy * SN[j], pz1 = uz * CS[j] + vz * SN[j];
                mb.tri(fx0, fy0, fz0,
                       fx0 + px0 * rad, fy0 + py0 * rad, fz0 + pz0 * rad,
                       fx0 + px1 * rad, fy0 + py1 * rad, fz0 + pz1 * rad,
                       ex * sg, ey * sg, ez * sg, r, g, b, ghost);
            }
        }
    }

    
    private static void drawSemi(MeshBuf mb, float cx, float cy, float cz, float yaw, boolean upright,
                                 float rad, float len, int seed, boolean ghost, float gr, float gg, float gb) {
        float ex, ey, ez, ux, uy, uz;
        if (upright) {
            
            float cy_ = (float) Math.cos(yaw), sy_ = (float) Math.sin(yaw);
            ex = 0f; ey = 1f; ez = 0f;
            ux = cy_; uy = 0f; uz = sy_;
        } else {
            float dx = (float) Math.sin(yaw), dz = (float) Math.cos(yaw);
            ex = dx; ey = 0f; ez = dz;
            ux = -dz; uy = 0f; uz = dx;
        }
        float vx = ey * uz - ez * uy;
        float vy = ez * ux - ex * uz;
        float vz = ex * uy - ey * ux;
        float h = len * 0.5f;
        float ax = cx - ex * h, ay = cy - ey * h, az = cz - ez * h;
        float bx = cx + ex * h, by = cy + ey * h, bz = cz + ez * h;
        float v = 0.86f + 0.28f * MeshBuf.rnd(seed, 3);
        float[] ang = {0f, 0.7853982f, 1.5707963f, 2.3561945f, 3.1415927f};
        for (int i = 0; i < 4; i++) {
            float a0 = ang[i], a1 = ang[i + 1];
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float px0 = ux * c0 + vx * s0, py0 = uy * c0 + vy * s0, pz0 = uz * c0 + vz * s0;
            float px1 = ux * c1 + vx * s1, py1 = uy * c1 + vy * s1, pz1 = uz * c1 + vz * s1;
            float k = 0.9f + 0.1f * (i & 1);
            float r = ghost ? gr : 0.30f * v * k, g = ghost ? gg : 0.20f * v * k, b = ghost ? gb : 0.12f * v * k;
            mb.quad(ax + px0 * rad, ay + py0 * rad, az + pz0 * rad,
                    ax + px1 * rad, ay + py1 * rad, az + pz1 * rad,
                    bx + px1 * rad, by + py1 * rad, bz + pz1 * rad,
                    bx + px0 * rad, by + py0 * rad, bz + pz0 * rad,
                    px0 + px1, py0 + py1, pz0 + pz1, r, g, b, ghost);
        }
        {   
            float p0x = ax + ux * rad, p0y = ay + uy * rad, p0z = az + uz * rad;
            float p1x = ax - ux * rad, p1y = ay - uy * rad, p1z = az - uz * rad;
            float p2x = bx - ux * rad, p2y = by - uy * rad, p2z = bz - uz * rad;
            float p3x = bx + ux * rad, p3y = by + uy * rad, p3z = bz + uz * rad;
            float r = ghost ? gr : 0.72f * v, g = ghost ? gg : 0.57f * v, b = ghost ? gb : 0.36f * v;
            mb.quad(p0x, p0y, p0z, p3x, p3y, p3z, p2x, p2y, p2z, p1x, p1y, p1z,
                    -vx, -vy, -vz, r, g, b, ghost);
        }
        for (int e = 0; e < 2; e++) {   
            float fx0 = e == 0 ? ax : bx, fy0 = e == 0 ? ay : by, fz0 = e == 0 ? az : bz;
            float sg = e == 0 ? -1f : 1f;
            for (int i = 0; i < 4; i++) {
                float a0 = ang[i], a1 = ang[i + 1];
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                float px0 = ux * c0 + vx * s0, py0 = uy * c0 + vy * s0, pz0 = uz * c0 + vz * s0;
                float px1 = ux * c1 + vx * s1, py1 = uy * c1 + vy * s1, pz1 = uz * c1 + vz * s1;
                float r = ghost ? gr * 0.8f : 0.72f * v, g = ghost ? gg * 0.8f : 0.57f * v, b = ghost ? gb * 0.8f : 0.36f * v;
                mb.tri(fx0, fy0, fz0,
                       fx0 + px0 * rad, fy0 + py0 * rad, fz0 + pz0 * rad,
                       fx0 + px1 * rad, fy0 + py1 * rad, fz0 + pz1 * rad,
                       ex * sg, ey * sg, ez * sg, r, g, b, ghost);
            }
        }
    }
}
