package com.lexus.umbratum.models.builds.vehicles;
import com.lexus.umbratum.logica.mundo.PlatformGround;
import com.lexus.umbratum.logica.mundo.Logs;
import com.lexus.umbratum.logica.jugador.Inventory;
import com.lexus.umbratum.logica.builds.Campfires;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.builds.Shelters;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;

import com.lexus.umbratum.logica.mundo.Ground;
import java.util.ArrayList;
import com.lexus.umbratum.models.weapons.Lanzas;


public class Carts {
    public static final int STICKS = 6, STONES = 4;
    public static final int SITE = 0, BUILT = 1;
    public static final int MAX_VERTS = 30000;
    public static final float AIM_R = 1.15f;
    public static final int MAX_CARGO = 16;
    public static final float DRAW_DIST = 60f;

    
    public static final float CART_HW = 0.75f;    
    public static final float CART_HL = 1.10f;    
    public static final float CART_H  = 1.00f;    

    public static class Cart {
        public float x, y, z, rot;
        public int state = SITE, sticks, stones;
        public float pop;
        public float vx = 0f, vz = 0f;
        public boolean grabbed = false;
        public final ArrayList<Integer> cargo = new ArrayList<Integer>();
    }

    public final ArrayList<Cart> list = new ArrayList<Cart>();
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);
    public float hitT;

    private final PlatformGround pg = new PlatformGround();

    public Cart add(float x, float y, float z, float rot) {
        Cart c = new Cart();
        c.x = x; c.y = y; c.z = z; c.rot = rot;
        c.pop = 1f;
        list.add(c);
        return c;
    }

    public void update(float dt) {
        for (Cart c : list) c.pop = Math.max(0f, c.pop - dt * 3f);
    }

    
    public void update(float dt, Ground terr) {
        for (Cart c : list) {
            c.pop = Math.max(0f, c.pop - dt * 3f);
            if (c.state != BUILT || c.grabbed) continue;
            float sp2 = c.vx * c.vx + c.vz * c.vz;
            if (sp2 < 0.0001f) { c.vx = 0f; c.vz = 0f; continue; }
            float nx = World.wrapP(c.x + c.vx * dt);
            float nz = World.wrapP(c.z + c.vz * dt);
            c.x = nx; c.z = nz;
            c.y = terr.at(nx, nz);
            float fr = Math.max(0f, 1f - 3.5f * dt);
            c.vx *= fr; c.vz *= fr;
            if (c.vx * c.vx + c.vz * c.vz < 0.01f) { c.vx = 0f; c.vz = 0f; }
        }
    }

    
    public void push(float px, float pz, float mvx, float mvz, float dt, float feetY) {
        float sp = (float) Math.sqrt(mvx * mvx + mvz * mvz) / Math.max(dt, 1e-3f);
        if (sp < 0.5f) return;
        float dxn = mvx / (sp * dt), dzn = mvz / (sp * dt);
        float dl = (float) Math.sqrt(dxn * dxn + dzn * dzn);
        if (dl < 1e-4f) return;
        dxn /= dl; dzn /= dl;
        final float PR = 0.30f;
        for (int i = 0, n = list.size(); i < n; i++) {
            Cart c = list.get(i);
            if (c.state != BUILT || c.grabbed) continue;
            if (feetY > c.y + CART_H) continue;
            if (feetY + 1.8f < c.y) continue;
            float rx = World.wrapD(px - c.x), rz = World.wrapD(pz - c.z);
            float cs = (float) Math.cos(c.rot), sn = (float) Math.sin(c.rot);
            float u = rx * cs + rz * sn;
            float v = -rx * sn + rz * cs;
            float qu = Math.max(-CART_HW, Math.min(CART_HW, u));
            float qv = Math.max(-CART_HL, Math.min(CART_HL, v));
            float du = u - qu, dv = v - qv;
            float dist = (float) Math.sqrt(du * du + dv * dv);
            if (dist > PR + 0.10f) continue;
            float nx, nz;
            if (dist > 1e-4f) {
                nx = -(du * cs + dv * (-sn));
                nz = -(du * sn + dv * cs);
                float nl = (float) Math.sqrt(nx * nx + nz * nz);
                if (nl < 1e-4f) { nx = dxn; nz = dzn; } else { nx /= nl; nz /= nl; }
            } else { nx = dxn; nz = dzn; }
            float along = dxn * nx + dzn * nz;
            if (along < 0.3f) continue;
            float target = sp * along * 0.85f;
            c.vx += (nx * target - c.vx) * Math.min(1f, 8f * dt);
            c.vz += (nz * target - c.vz) * Math.min(1f, 8f * dt);
        }
    }

    public Cart raycast(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
        Cart best = null;
        float bt = maxD;
        float R2 = AIM_R * AIM_R;
        for (Cart c : list) {
            float cx = World.wrapD(c.x - ox), cy = c.y + 0.45f - oy, cz = World.wrapD(c.z - oz);
            float tc = cx * dx + cy * dy + cz * dz;
            if (tc < -AIM_R) continue;
            float d2 = cx * cx + cy * cy + cz * cz - tc * tc;
            if (d2 > R2) continue;
            float t = Math.max(0f, tc - (float) Math.sqrt(R2 - d2));
            if (t > maxD) continue;
            if (t < bt) { bt = t; best = c; }
        }
        hitT = bt;
        return best;
    }

    public boolean deposit(Cart c, Inventory inv) {
        if (c.state != SITE) return false;
        if (c.sticks < STICKS && inv.count[Inventory.STICK] > 0) {
            inv.count[Inventory.STICK]--; c.sticks++; c.pop = 1f;
        } else if (c.stones < STONES && inv.count[Inventory.STONE] > 0) {
            inv.count[Inventory.STONE]--; c.stones++; c.pop = 1f;
        } else return false;
        if (c.sticks >= STICKS && c.stones >= STONES) c.state = BUILT;
        return true;
    }

    public boolean addLog(Cart c, int kind) {
        if (c.state != BUILT || c.cargo.size() >= MAX_CARGO) return false;
        c.cargo.add(kind);
        c.pop = 1f;
        return true;
    }

    public int takeLog(Cart c) {
        if (c.state != BUILT || c.cargo.isEmpty()) return -1;
        int k = c.cargo.remove(c.cargo.size() - 1);
        c.pop = 1f;
        return k;
    }

    
    public float supportTop(float px, float pz, float feet, float tol, float headY) {
        float best = -1f;
        for (int i = 0, n = list.size(); i < n; i++) {
            Cart c = list.get(i);
            if (c.state != BUILT || c.grabbed) continue;
            float top = c.y + CART_H;
            if (top <= best) continue;
            if (top > feet + tol) continue;
            float dx = World.wrapD(px - c.x), dz = World.wrapD(pz - c.z);
            float cs = (float) Math.cos(c.rot), sn = (float) Math.sin(c.rot);
            float u = dx * cs + dz * sn;
            float v = -dx * sn + dz * cs;
            if (Math.abs(u) <= CART_HW + 0.05f && Math.abs(v) <= CART_HL + 0.05f) best = top;
        }
        return best;
    }

    public float blockExcess(float px, float pz, float r, float feet, float tol, float headY) {
        float best = 0f;
        for (int i = 0, n = list.size(); i < n; i++) {
            Cart c = list.get(i);
            if (c.state != BUILT || c.grabbed) continue;
            float cTop = c.y + CART_H;
            if (c.y >= headY) continue;
            if (cTop <= feet + tol) continue;
            float dx = World.wrapD(px - c.x), dz = World.wrapD(pz - c.z);
            float cs = (float) Math.cos(c.rot), sn = (float) Math.sin(c.rot);
            float u = dx * cs + dz * sn;
            float v = -dx * sn + dz * cs;
            float qu = Math.max(-CART_HW, Math.min(CART_HW, u));
            float qv = Math.max(-CART_HL, Math.min(CART_HL, v));
            float du = u - qu, dv = v - qv;
            float d2 = du * du + dv * dv;
            if (d2 >= r * r) continue;
            float depth = r - (float) Math.sqrt(d2);
            float e = cTop - feet - tol + Math.max(depth, 0f);
            if (e > best) best = e;
        }
        return best;
    }

    public boolean blocksBody(float px, float pz, float r, float feet, float headY) {
        return blockExcess(px, pz, r, feet, 0f, headY) > 0f;
    }

    public float ceilingAt(float px, float pz, float headOld, float headNew) { return Float.POSITIVE_INFINITY; }

    
    public void build(float px, float py, float pz, Ground ground, float time,
                      boolean ghostOn, float gx, float gy, float gz, float grot, boolean gValid) {
        mb.clear();
        for (Cart c : list) {
            float dx = World.wrapD(c.x - px), dz = World.wrapD(c.z - pz);
            if (dx * dx + dz * dz > DRAW_DIST * DRAW_DIST) continue;
            drawCart(dx, c.y - py, dz, c.rot, c.state, c.sticks, c.stones, c.cargo, c.pop, false, true);
        }
        if (ghostOn) drawCart(World.wrapD(gx - px), gy - py, World.wrapD(gz - pz), grot, BUILT, STICKS, STONES, null, 0f, true, gValid);
    }

    private void part(float cx, float cy, float cz, float rot, float lx, float ly, float lz,
                      float hx, float hy, float hz, float cr, float cg, float cb) {
        float cs = (float) Math.cos(rot), sn = (float) Math.sin(rot);
        float wx = cx + lx * cs - lz * sn;
        float wz = cz + lx * sn + lz * cs;
        mb.box(wx, cy + ly, wz, hx, hy, hz, rot, cr, cg, cb, false);
    }

    private void drawCart(float cx, float cy, float cz, float rot, int state,
                          int sticks, int stones, ArrayList<Integer> cargo, float pop,
                          boolean ghost, boolean gValid) {
        float g = 1f + pop * 0.06f;
        float pulse = ghost ? (0.5f + 0.5f * (float) Math.sin(System.nanoTime() * 5e-9)) : 0f;
        float gr, gg, gb;
        if (ghost) {
            if (gValid) { gr = 0.35f + 0.15f * pulse; gg = 0.90f; gb = 1.00f; }
            else        { gr = 1.00f; gg = 0.25f + 0.1f * pulse; gb = 0.25f; }
        } else { gr = 0.42f; gg = 0.28f; gb = 0.15f; }

        final float CH_Y = 0.45f;
        final float PL_Y = 0.55f;
        final float WL_Y = 0.85f;
        final float WH_Y = 0.30f;

        part(cx, cy, cz, rot,  0.65f, CH_Y * g, 0f, 0.030f, 0.030f, 0.95f, gr, gg, gb);
        part(cx, cy, cz, rot, -0.65f, CH_Y * g, 0f, 0.030f, 0.030f, 0.95f, gr, gg, gb);
        part(cx, cy, cz, rot, 0f, CH_Y * g,  0.95f, 0.65f, 0.030f, 0.030f, gr, gg, gb);
        part(cx, cy, cz, rot, 0f, CH_Y * g, -0.95f, 0.65f, 0.030f, 0.030f, gr, gg, gb);
        part(cx, cy, cz, rot, 0f, PL_Y, 0f, 0.75f, 0.025f, 1.05f, 0.50f, 0.34f, 0.18f);
        part(cx, cy, cz, rot,  0.74f, (PL_Y + WL_Y) * 0.5f, 0f, 0.030f, (WL_Y - PL_Y) * 0.5f, 1.05f, gr, gg, gb);
        part(cx, cy, cz, rot, -0.74f, (PL_Y + WL_Y) * 0.5f, 0f, 0.030f, (WL_Y - PL_Y) * 0.5f, 1.05f, gr, gg, gb);
        part(cx, cy, cz, rot, 0f, (PL_Y + WL_Y) * 0.5f, 1.05f, 0.75f, (WL_Y - PL_Y) * 0.5f, 0.030f, gr, gg, gb);

        int wheels = Math.min(stones, 4);
        float[] wxs = {  0.72f, -0.72f,  0.72f, -0.72f };
        float[] wzs = {  0.75f,  0.75f, -0.75f, -0.75f };
        for (int i = 0; i < wheels; i++) {
            float lx = wxs[i], lz = wzs[i];
            part(cx, cy, cz, rot, lx, WH_Y * g, lz, 0.045f, 0.28f, 0.28f, 0.30f, 0.30f, 0.32f);
            part(cx, cy, cz, rot, lx, WH_Y * g, lz, 0.055f, 0.075f, 0.075f, 0.24f, 0.16f, 0.10f);
        }

        int handles = sticks >= STICKS ? 2 : (sticks * 2 / Math.max(1, STICKS));
        for (int i = 0; i < handles; i++) {
            float hx = (i == 0) ? -0.40f : 0.40f;
            part(cx, cy, cz, rot, hx, 0.95f, -1.05f, 0.028f, 0.48f, 0.028f, gr, gg, gb);
            part(cx, cy, cz, rot, hx, 1.38f, -1.15f, 0.028f, 0.028f, 0.14f, gr, gg, gb);
        }

        if (cargo != null && state == BUILT) {
            
            
            
            final int PER_LAYER = 6;
            for (int i = 0; i < cargo.size(); i++) {
                int layer = i / PER_LAYER;
                int slot  = i % PER_LAYER;
                float lx = -0.60f + 0.24f * slot;             
                float ly = PL_Y + 0.14f + 0.14f * layer;      
                int kind = cargo.get(i);
                float rad = Logs.radOf(kind);
                boolean plank = Logs.isPlank(kind);
                float hy = plank ? 0.06f : rad * 0.9f;
                float hz = Logs.lenOf(kind) * 0.42f;  
                float cr = plank ? 0.72f : 0.36f;
                float cg2 = plank ? 0.57f : 0.23f;
                float cb = plank ? 0.36f : 0.12f;
                part(cx, cy, cz, rot, lx, ly, 0f, 0.09f, hy, hz, cr, cg2, cb);
            }
        }
    }
}
