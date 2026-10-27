package com.lexus.umbratum.models.builds.vehicles;
import com.lexus.umbratum.logica.jugador.Inventory;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;

import java.util.ArrayList;


public class Aladelta {
    public static final int STICKS = 6, LEAVES = 6;
    public static final int SITE = 0, BUILT = 1;
    public static final int MAX_VERTS = 30000;
    public static final float AIM_R = 2.0f;
    public static final float DRAW_DIST = 60f;
    public static final float LOD_DIST = 20f;      

    
    public static final float SPAN = 4.0f;         
    public static final float LEN  = 3.0f;         
    public static final float LIFT_Y = 1.05f;      
    public static final float HARNESS_Y = -1.15f;  

    private static final float ZOFF = 0.10f;       
    private static final float TWO_PI = 6.2831853f;

    
    private static final int R = 6, K = 4;                       
    private static final float NX = 0f, NY = 0.14f, NZ = LEN * 0.5f;            
    private static final float TX = SPAN * 0.5f, TY = -0.12f, TZ = -LEN * 0.40f; 
    private static final float CY = 0.0f, CZ = -LEN * 0.25f;                     
    private static final float KTY = -0.08f, KTZ = -LEN * 0.45f;                 
    private static final float BILLOW = 0.18f;                                   
    private static final float ATT_X = 0.667f, ATT_Y = 0.0f, ATT_Z = 0.60f;      

    private static final float[] C_IN  = { 0.94f, 0.86f, 0.68f };   
    private static final float[] C_MID = { 0.82f, 0.24f, 0.17f };   
    private static final float[] C_OUT = { 0.90f, 0.46f, 0.14f };   

    public static class Glider {
        public float x, y, z, rot;
        public int state = SITE, sticks, leaves;
        public float pop;
        public boolean grabbed = false;
    }

    public final ArrayList<Glider> list = new ArrayList<Glider>();
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);
    public float hitT;
    private double time = 0.0;

    public Glider add(float x, float y, float z, float rot) {
        Glider g = new Glider();
        g.x = x; g.y = y; g.z = z; g.rot = rot;
        g.pop = 1f;
        list.add(g);
        return g;
    }

    public void update(float dt) {
        time = (time + dt) % 6283.185;
        for (Glider g : list) g.pop = Math.max(0f, g.pop - dt * 3f);
    }

    public Glider raycast(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
        Glider best = null;
        float bt = maxD;
        float R2 = AIM_R * AIM_R;
        for (Glider g : list) {
            if (g.grabbed) continue;
            float cx = World.wrapD(g.x - ox), cy = g.y + 0.8f - oy, cz = World.wrapD(g.z - oz);
            float tc = cx * dx + cy * dy + cz * dz;
            if (tc < -AIM_R) continue;
            float d2 = cx * cx + cy * cy + cz * cz - tc * tc;
            if (d2 > R2) continue;
            float t = Math.max(0f, tc - (float) Math.sqrt(R2 - d2));
            if (t > maxD) continue;
            if (t < bt) { bt = t; best = g; }
        }
        hitT = bt;
        return best;
    }

    public boolean deposit(Glider g, Inventory inv) {
        if (g.state != SITE) return false;
        if (g.sticks < STICKS && inv.count[Inventory.STICK] > 0) {
            inv.count[Inventory.STICK]--; g.sticks++; g.pop = 1f;
        } else if (g.leaves < LEAVES && inv.count[Inventory.BIG_LEAF] > 0) {
            inv.count[Inventory.BIG_LEAF]--; g.leaves++; g.pop = 1f;
        } else return false;
        if (g.sticks >= STICKS && g.leaves >= LEAVES) g.state = BUILT;
        return true;
    }

    
    


    public void build(float px, float py, float pz, boolean carried, boolean flying,
                      float yaw, float pitch, float roll) {
        mb.clear();
        if (carried) {
            float p, bank, flutter;
            if (flying) {
                p = clamp(pitch, -1.2f, 1.2f);
                bank = clamp(roll, -1f, 1f) * 0.5f;
                flutter = 1f;
            } else {
                p = clamp(pitch * 0.35f, -0.5f, 0.5f);   
                bank = 0f;
                flutter = 0.25f;
            }
            pose(yaw, p, bank, 1f, 0f, 0f, 0f);
            
            ox = ux * LIFT_Y + fx * ZOFF;
            oy = uy * LIFT_Y + fy * ZOFF;
            oz = uz * LIFT_Y + fz * ZOFF;
            drawGlider(STICKS, LEAVES, false, false, true, false, flutter);
        }
        for (Glider g : list) {
            if (g.grabbed) continue;
            if (mb.vertCount() + 1400 > MAX_VERTS) break;
            float dx = World.wrapD(g.x - px), dz = World.wrapD(g.z - pz);
            float d2 = dx * dx + dz * dz;
            if (d2 > DRAW_DIST * DRAW_DIST) continue;
            boolean site = g.state == SITE;
            float sc = 1f + 0.10f * g.pop;
            float ground = g.y - py + 0.02f;
            
            pose(g.rot, 0f, 0f, sc, dx, ground + 0.62f * sc, dz);
            drawGlider(site ? g.sticks : STICKS, site ? g.leaves : LEAVES, true, site, true, d2 > LOD_DIST * LOD_DIST, 0.15f);
        }
    }

    
    public void buildGhost(float px, float py, float pz, float gx, float gy, float gz, float grot, boolean ok) {
        float dx = World.wrapD(gx - px), dz = World.wrapD(gz - pz);
        float d2 = dx * dx + dz * dz;
        if (d2 > DRAW_DIST * DRAW_DIST) return;
        float ground = gy - py + 0.02f;
        pose(grot, 0f, 0f, 1f, dx, ground + 0.62f, dz);
        drawGlider(STICKS, LEAVES, true, true, ok, false, 0.15f);
    }

    private static float clamp(float v, float lo, float hi) { return v < lo ? lo : (v > hi ? hi : v); }

    
    private float ox, oy, oz;           
    private float rx, ry, rz;           
    private float ux, uy, uz;           
    private float fx, fy, fz;           
    private float tx, ty, tz;           

    private void pose(float yaw, float pitch, float roll, float scale, float ox0, float oy0, float oz0) {
        float cp = (float) Math.cos(pitch), sp = (float) Math.sin(pitch);
        float cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw);
        float f0x = sy * cp, f0y = sp, f0z = cy * cp;           
        float r0x = -cy, r0z = sy;                              
        float u0x = -r0z * f0y, u0y = r0z * f0x - r0x * f0z, u0z = r0x * f0y;   
        float cb = (float) Math.cos(roll), sb = (float) Math.sin(roll);
        
        rx = (r0x * cb - u0x * sb) * scale; ry = (-u0y * sb) * scale;        rz = (r0z * cb - u0z * sb) * scale;
        ux = (u0x * cb + r0x * sb) * scale; uy = (u0y * cb) * scale;         uz = (u0z * cb + r0z * sb) * scale;
        fx = f0x * scale; fy = f0y * scale; fz = f0z * scale;
        ox = ox0; oy = oy0; oz = oz0;
    }

    
    private void w(float x, float y, float z) {
        tx = ox + rx * x + ux * y + fx * z;
        ty = oy + ry * x + uy * y + fy * z;
        tz = oz + rz * x + uz * y + fz * z;
    }

    
    private final float[] G = new float[2 * (R + 1) * (K + 1) * 3];

    private int gi(int s, int i, int j) { return ((s * (R + 1) + i) * (K + 1) + j) * 3; }

    private void fillGrid(float flutter) {
        float t0 = (float) time;
        for (int s = 0; s < 2; s++) {
            float sx = s == 0 ? -1f : 1f;
            for (int i = 0; i <= R; i++) {
                float t = i / (float) R;
                float lx = sx * TX * t, ly = NY + (TY - NY) * t, lz = NZ + (TZ - NZ) * t;   
                float ex = lx,          ey = CY + (TY - CY) * t, ez = CZ + (TZ - CZ) * t;   
                for (int j = 0; j <= K; j++) {
                    float v = j / (float) K;
                    float x = lx + (ex - lx) * v, y = ly + (ey - ly) * v, z = lz + (ez - lz) * v;
                    float bil = BILLOW * (float) Math.sin(Math.PI * v) * (1f - 0.55f * t);
                    bil *= 1f + flutter * 0.22f * (float) Math.sin(t0 * 10f + i * 1.3f + j * 0.8f + s * 1.9f);
                    w(x, y + bil, z);
                    int o = gi(s, i, j);
                    G[o] = tx; G[o + 1] = ty; G[o + 2] = tz;
                }
            }
        }
    }

    private void drawGlider(int sticks, int leaves, boolean parked, boolean ghost, boolean ghostOk, boolean lod, float flutter) {
        float pulse = ghost ? 0.5f + 0.5f * (float) Math.sin(time * 5.0) : 0f;
        float gr, gg, gb;
        if (!ghost)        { gr = 0.35f; gg = 0.90f; gb = 1.00f; }
        else if (ghostOk)  { gr = 0.35f + 0.15f * pulse; gg = 0.90f; gb = 1.00f; }
        else               { gr = 1.00f; gg = 0.25f + 0.10f * pulse; gb = 0.25f; }

        fillGrid(flutter);
        drawSail(leaves, ghost, lod, pulse);

        final float mr = 0.66f, mg = 0.68f, mb2 = 0.72f;     
        final float dr = 0.13f, dg = 0.13f, db = 0.15f;      
        int sd = lod ? 4 : 6;

        
        if (sticks >= 1) beam(NX, NY - 0.06f, NZ, 0f, KTY, KTZ, 0.035f, sd, mr, mg, mb2);
        else if (ghost) beam(NX, NY - 0.06f, NZ, 0f, KTY, KTZ, 0.035f, 4, gr, gg, gb);
        
        if (sticks >= 2) beam(NX, NY, NZ, -TX, TY, TZ, 0.040f, sd, mr, mg, mb2);
        else if (ghost) beam(NX, NY, NZ, -TX, TY, TZ, 0.040f, 4, gr, gg, gb);
        if (sticks >= 3) beam(NX, NY, NZ, TX, TY, TZ, 0.040f, sd, mr, mg, mb2);
        else if (ghost) beam(NX, NY, NZ, TX, TY, TZ, 0.040f, 4, gr, gg, gb);
        
        if (sticks >= 4) beam(-TX * 0.5f, -0.035f, 0.15f, TX * 0.5f, -0.035f, 0.15f, 0.028f, sd, mr, mg, mb2);
        else if (ghost) beam(-TX * 0.5f, -0.035f, 0.15f, TX * 0.5f, -0.035f, 0.15f, 0.028f, 4, gr, gg, gb);
        
        if (sticks >= 5) {
            beam(0f, -0.02f, 0.10f, 0f, 0.60f, 0.10f, 0.028f, sd, mr, mg, mb2);
            if (!lod) {
                beam(0f, 0.60f, 0.10f, NX, NY, NZ, 0.009f, 4, 0.92f, 0.92f, 0.94f);
                beam(0f, 0.60f, 0.10f, 0f, KTY, KTZ, 0.009f, 4, 0.92f, 0.92f, 0.94f);
                beam(0f, 0.60f, 0.10f, -TX, TY, TZ, 0.009f, 4, 0.92f, 0.92f, 0.94f);
                beam(0f, 0.60f, 0.10f, TX, TY, TZ, 0.009f, 4, 0.92f, 0.92f, 0.94f);
            }
        } else if (ghost) {
            beam(0f, -0.02f, 0.10f, 0f, 0.60f, 0.10f, 0.028f, 4, gr, gg, gb);
        }
        
        float bbY, bbZ, bbX;
        if (parked) { bbY = -0.60f; bbZ = 1.75f; bbX = 0.55f; }                
        else        { bbY = -LIFT_Y - 0.36f; bbZ = 0.52f; bbX = 0.62f; }       
        if (sticks >= 6) {
            beam(-ATT_X, ATT_Y, ATT_Z, -bbX, bbY, bbZ, 0.032f, sd, dr, dg, db);
            beam( ATT_X, ATT_Y, ATT_Z,  bbX, bbY, bbZ, 0.032f, sd, dr, dg, db);
            beam(-bbX, bbY, bbZ, bbX, bbY, bbZ, 0.034f, sd, dr, dg, db);
            if (!lod) beam(-ATT_X, ATT_Y, ATT_Z, ATT_X, ATT_Y, ATT_Z, 0.026f, 4, mr, mg, mb2);
        } else if (ghost) {
            beam(-ATT_X, ATT_Y, ATT_Z, -bbX, bbY, bbZ, 0.032f, 4, gr, gg, gb);
            beam( ATT_X, ATT_Y, ATT_Z,  bbX, bbY, bbZ, 0.032f, 4, gr, gg, gb);
            beam(-bbX, bbY, bbZ, bbX, bbY, bbZ, 0.034f, 4, gr, gg, gb);
        }
    }

    private void drawSail(int leaves, boolean ghost, boolean lod, float pulse) {
        int rs = lod ? 2 : 1, ks = lod ? 2 : 1;
        for (int s = 0; s < 2; s++) {
            for (int i = 0; i < R; i += rs) {
                int grp = i / 2;
                boolean have = !ghost || leaves > grp * 2 + s;
                float cr, cg, cb;
                if (have) {
                    float[] c = grp == 0 ? C_IN : (grp == 1 ? C_MID : C_OUT);
                    float st = ((i & 1) == 1) ? 0.93f : 1f;        
                    cr = c[0] * st; cg = c[1] * st; cb = c[2] * st;
                } else {
                    cr = 0.35f + 0.15f * pulse; cg = 0.90f; cb = 1.00f;
                }
                for (int j = 0; j < K; j += ks) {
                    float sl = (j == 0 && have) ? 0.82f : 1f;     
                    int a = gi(s, i, j), b = gi(s, i, j + ks), c2 = gi(s, i + rs, j + ks), d = gi(s, i + rs, j);
                    surf(G[a], G[a + 1], G[a + 2], G[b], G[b + 1], G[b + 2],
                         G[c2], G[c2 + 1], G[c2 + 2], G[d], G[d + 1], G[d + 2],
                         cr * sl, cg * sl, cb * sl, 0.62f);
                }
            }
        }
    }

    
    private void surf(float ax, float ay, float az, float bx, float by, float bz,
                      float cx, float cy, float cz, float dx, float dy, float dz,
                      float r, float g, float b, float under) {
        float ex = bx - ax, ey = by - ay, ez = bz - az;
        float qx = cx - ax, qy = cy - ay, qz = cz - az;
        float nx = ey * qz - ez * qy, ny = ez * qx - ex * qz, nz = ex * qy - ey * qx;
        float nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (nl < 1e-8f) {                       
            ex = cx - ax; ey = cy - ay; ez = cz - az;
            qx = dx - ax; qy = dy - ay; qz = dz - az;
            nx = ey * qz - ez * qy; ny = ez * qx - ex * qz; nz = ex * qy - ey * qx;
            nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (nl < 1e-8f) return;
        }
        nx /= nl; ny /= nl; nz /= nl;
        if (nx * ux + ny * uy + nz * uz < 0f) {  
            float t;
            t = bx; bx = dx; dx = t;
            t = by; by = dy; dy = t;
            t = bz; bz = dz; dz = t;
            nx = -nx; ny = -ny; nz = -nz;
        }
        mb.tri(ax, ay, az, bx, by, bz, cx, cy, cz, nx, ny, nz, r, g, b, false);
        mb.tri(ax, ay, az, cx, cy, cz, dx, dy, dz, nx, ny, nz, r, g, b, false);
        float ur = r * under, ug = g * under, ub = b * under;
        mb.tri(ax, ay, az, cx, cy, cz, bx, by, bz, -nx, -ny, -nz, ur, ug, ub, false);
        mb.tri(ax, ay, az, dx, dy, dz, cx, cy, cz, -nx, -ny, -nz, ur, ug, ub, false);
    }

    
    private void beam(float x1, float y1, float z1, float x2, float y2, float z2,
                      float rad, int sides, float cr, float cg, float cb) {
        w(x1, y1, z1); float ax = tx, ay = ty, az = tz;
        w(x2, y2, z2); float bx = tx, by = ty, bz = tz;
        float dx = bx - ax, dy = by - ay, dz = bz - az;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-5f) return;
        dx /= len; dy /= len; dz /= len;
        float hx = 0f, hy = 1f, hz = 0f;
        if (Math.abs(dy) > 0.9f) { hx = 1f; hy = 0f; hz = 0f; }
        float px = dy * hz - dz * hy, py = dz * hx - dx * hz, pz = dx * hy - dy * hx;
        float pl = (float) Math.sqrt(px * px + py * py + pz * pz);
        px /= pl; py /= pl; pz /= pl;
        float qx = dy * pz - dz * py, qy = dz * px - dx * pz, qz = dx * py - dy * px;
        
        float sc = (float) Math.sqrt(rx * rx + ry * ry + rz * rz);
        float rr = rad * sc;
        float c0 = 1f, s0 = 0f;
        for (int k = 0; k < sides; k++) {
            float a1 = (k + 1) * TWO_PI / sides;
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float o0x = (px * c0 + qx * s0) * rr, o0y = (py * c0 + qy * s0) * rr, o0z = (pz * c0 + qz * s0) * rr;
            float o1x = (px * c1 + qx * s1) * rr, o1y = (py * c1 + qy * s1) * rr, o1z = (pz * c1 + qz * s1) * rr;
            float fnx = o0x + o1x, fny = o0y + o1y, fnz = o0z + o1z;      
            float fl = (float) Math.sqrt(fnx * fnx + fny * fny + fnz * fnz);
            if (fl > 1e-9f) {
                fnx /= fl; fny /= fl; fnz /= fl;
                
                float a0x = ax + o0x, a0y = ay + o0y, a0z = az + o0z;
                float a1x = ax + o1x, a1y = ay + o1y, a1z = az + o1z;
                float b1x = bx + o1x, b1y = by + o1y, b1z = bz + o1z;
                float b0x = bx + o0x, b0y = by + o0y, b0z = bz + o0z;
                float ex = a1x - a0x, ey = a1y - a0y, ez = a1z - a0z;
                float qx2 = b1x - a0x, qy2 = b1y - a0y, qz2 = b1z - a0z;
                float nx = ey * qz2 - ez * qy2, ny = ez * qx2 - ex * qz2, nz = ex * qy2 - ey * qx2;
                if (nx * fnx + ny * fny + nz * fnz >= 0f) {
                    mb.tri(a0x, a0y, a0z, a1x, a1y, a1z, b1x, b1y, b1z, fnx, fny, fnz, cr, cg, cb, false);
                    mb.tri(a0x, a0y, a0z, b1x, b1y, b1z, b0x, b0y, b0z, fnx, fny, fnz, cr, cg, cb, false);
                } else {
                    mb.tri(a0x, a0y, a0z, b1x, b1y, b1z, a1x, a1y, a1z, fnx, fny, fnz, cr, cg, cb, false);
                    mb.tri(a0x, a0y, a0z, b0x, b0y, b0z, b1x, b1y, b1z, fnx, fny, fnz, cr, cg, cb, false);
                }
            }
            c0 = c1; s0 = s1;
        }
    }
}
