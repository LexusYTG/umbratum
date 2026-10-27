package com.lexus.umbratum.logica.builds;
import com.lexus.umbratum.logica.mundo.PlatformGround;
import com.lexus.umbratum.*;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.logica.GameLogics;

import com.lexus.umbratum.logica.mundo.Ground;
import com.lexus.umbratum.logica.jugador.Inventory;
import com.lexus.umbratum.models.builds.shelters.HunterShelter;

import java.util.ArrayList;


public class Shelters {
    public static final int STICKS = 9, STONES = 4, LEAVES = 12;   
    public static final int SITE = 0, BUILT = 1;
    public static final int MAX_VERTS = 30000;
    public static final float HALF_W = 0.95f, HALF_L = 1.25f, HEIGHT = 1.25f;
    public static final float CHECK_R = 1.4f;                 
    public static final float AIM_R = 1.35f;                  
    public static final float DRAW_DIST = 60f;

    public static class Shelter {
        public float x, y, z, rot;
        public int state = SITE, sticks, stones, leaves;
        public float pop;                                      
    }

    public final ArrayList<Shelter> list = new ArrayList<Shelter>();
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);
    public float hitT;                                         

    private final HunterShelter model = new HunterShelter(mb);
    private final PlatformGround pg = new PlatformGround();   

    
    public Shelter add(float x, float y, float z, float rot) {
        Shelter s = new Shelter();
        s.x = x; s.y = y; s.z = z; s.rot = rot;
        s.pop = 1f;
        list.add(s);
        return s;
    }

    public void update(float dt) {
        for (Shelter s : list) s.pop = Math.max(0f, s.pop - dt * 3f);
    }

    
    public Shelter raycast(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
        Shelter best = null;
        float bt = maxD;
        float R2 = AIM_R * AIM_R;
        for (Shelter s : list) {
            float cx = World.wrapD(s.x - ox), cy = s.y + 0.6f - oy, cz = World.wrapD(s.z - oz);
            float tc = cx * dx + cy * dy + cz * dz;
            if (tc < -AIM_R) continue;
            float d2 = cx * cx + cy * cy + cz * cz - tc * tc;
            if (d2 > R2) continue;
            float t = Math.max(0f, tc - (float) Math.sqrt(R2 - d2));
            if (t > maxD) continue;
            if (t < bt) { bt = t; best = s; }
        }
        hitT = bt;
        return best;
    }

    
    public boolean deposit(Shelter s, Inventory inv) {
        if (s.state != SITE) return false;
        if (s.sticks < STICKS && inv.count[Inventory.STICK] > 0) {
            inv.count[Inventory.STICK]--; s.sticks++;
        } else if (s.stones < STONES && inv.count[Inventory.STONE] > 0) {
            inv.count[Inventory.STONE]--; s.stones++;
        } else if (s.leaves < LEAVES && inv.count[Inventory.BIG_LEAF] > 0) {
            inv.count[Inventory.BIG_LEAF]--; s.leaves++;
        } else return false;
        s.pop = 1f;
        if (s.sticks >= STICKS && s.stones >= STONES && s.leaves >= LEAVES) s.state = BUILT;
        return true;
    }

    
    
    public void build(float px, float py, float pz, Ground ground, float time,
                      boolean ghostOn, float gx, float gy, float gz, float grot, boolean gValid) {
        mb.clear();
        model.view(px, py, pz, ground);
        for (Shelter s : list) {
            float dx = World.wrapD(s.x - px), dz = World.wrapD(s.z - pz);
            if (dx * dx + dz * dz > DRAW_DIST * DRAW_DIST) continue;
            model.view(px, py, pz, pg.set(ground, s.x, s.y, s.z));
            model.drawShelter(s.x, s.y, s.z, s.rot, s.pop, s.state == SITE, s.sticks, s.stones, s.leaves, time);
        }
        if (ghostOn) { model.view(px, py, pz, pg.set(ground, gx, gy, gz)); model.drawGhost(gx, gy, gz, grot, gValid, time); }
    }

    
    
    public static final float COL_R = 1.1f;
    public static final float COL_H = 1.3f;

    public float supportTop(float px, float pz, float feet, float tol, float headY) {
        return -1f;
    }

    public float blockExcess(float px, float pz, float pr, float feet, float tol, float headY) {
        float best = 0f;
        for (int i = 0, n = list.size(); i < n; i++) {
            Shelter o = list.get(i);
            float ox = o.x, oy = o.y, oz = o.z;
            float dx = World.wrapD(px - ox), dz = World.wrapD(pz - oz);
            float d2 = dx * dx + dz * dz;
            float rr = COL_R + pr;
            if (d2 >= rr * rr) continue;
            float d = (float) Math.sqrt(d2);
            if (d < COL_R) continue;
            float top = oy + COL_H;
            if (oy >= headY) continue;
            float e = top - feet - tol;
            if (e <= 0f) continue;
            float depth = rr - d;
            e += Math.max(depth, 0f);
            if (e > best) best = e;
        }
        return best;
    }

    public float ceilingAt(float px, float pz, float headOld, float headNew) {
        return Float.POSITIVE_INFINITY;
    }
}
