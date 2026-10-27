package com.lexus.umbratum.logica.builds;
import com.lexus.umbratum.logica.mundo.PlatformGround;
import com.lexus.umbratum.*;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.logica.GameLogics;

import com.lexus.umbratum.logica.mundo.Ground;
import com.lexus.umbratum.logica.jugador.Inventory;
import com.lexus.umbratum.models.builds.misc.Campfire;

import java.util.ArrayList;
import com.lexus.umbratum.entitys.aggressive.Slimes;


public class Campfires {
    public static final int STICKS = 6, STONES = 5;          
    public static final float MAX_FUEL = 600f;               
    public static final float STICK_FUEL = 30f;              
    public static final float LOG_FUEL = 180f;               
    public static final int SITE = 0, BUILT = 1, LIT = 2;
    public static final int MAX_VERTS = 30000;
    public static final float AIM_R = 0.85f;                 
    public static final float WORLD = World.WORLD_XZ;
    public static final float DRAW_DIST = 60f;

    public static class Fire {
        public float x, y, z, rot;
        public int state = SITE, sticks, stones;
        public float pop;
        public float fuel = 0f;            
        public boolean cocinada = false;   
    }

    public final ArrayList<Fire> list = new ArrayList<Fire>();
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);
    public float hitT;                                       

    private final Campfire model = new Campfire(mb);
    private final PlatformGround pg = new PlatformGround();   

    
    public Fire add(float x, float y, float z, float rot) {
        Fire f = new Fire();
        f.x = x; f.y = y; f.z = z; f.rot = rot;
        f.pop = 1f;
        list.add(f);
        return f;
    }

    public void update(float dt) {
        for (Fire f : list) {
            f.pop = Math.max(0f, f.pop - dt * 3f);
            if (f.state == LIT) {
                f.fuel -= dt;
                if (f.fuel <= 0f) { f.fuel = 0f; f.state = BUILT; f.pop = 1f; }
            }
        }
    }

    
    public boolean addFuelStick(Fire f, Inventory inv) {
        if (f.state != LIT) return false;
        if (inv.count[Inventory.STICK] <= 0) return false;
        if (f.fuel >= MAX_FUEL - 0.5f) return false;
        inv.count[Inventory.STICK]--;
        f.fuel = Math.min(MAX_FUEL, f.fuel + STICK_FUEL);
        f.pop = 1f;
        return true;
    }

    
    public boolean addFuelLog(Fire f) {
        if (f.state != LIT) return false;
        if (f.fuel >= MAX_FUEL - 0.5f) return false;
        f.fuel = Math.min(MAX_FUEL, f.fuel + LOG_FUEL);
        f.pop = 1f;
        return true;
    }

    
    public Fire at(float x, float z, float maxD) {
        Fire best = null; float bd = maxD * maxD;
        for (Fire f : list) {
            float dx = World.wrapD(f.x - x), dz = World.wrapD(f.z - z);
            float d2 = dx * dx + dz * dz;
            if (d2 < bd) { bd = d2; best = f; }
        }
        return best;
    }

    
    public Fire raycast(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
        Fire best = null;
        float bt = maxD;
        for (Fire f : list) {
            float cx = World.wrapD(f.x - ox), cy = f.y + 0.25f - oy, cz = World.wrapD(f.z - oz);
            float t = cx * dx + cy * dy + cz * dz;
            if (t < 0f || t > maxD) continue;
            float qx = cx - dx * t, qy = cy - dy * t, qz = cz - dz * t;
            if (qx * qx + qy * qy + qz * qz > AIM_R * AIM_R) continue;
            if (t < bt) { bt = t; best = f; }
        }
        hitT = bt;
        return best;
    }

    
    public boolean deposit(Fire f, Inventory inv) {
        if (f.state != SITE) return false;
        if (f.sticks < STICKS && inv.count[Inventory.STICK] > 0) {
            inv.count[Inventory.STICK]--; f.sticks++; f.pop = 1f;
        } else if (f.stones < STONES && inv.count[Inventory.STONE] > 0) {
            inv.count[Inventory.STONE]--; f.stones++; f.pop = 1f;
        } else return false;
        if (f.sticks >= STICKS && f.stones >= STONES) f.state = BUILT;
        return true;
    }

    
    public boolean light(Fire f, Inventory inv) {
        if (f.state != BUILT || inv.torchState() != 2) return false;
        inv.count[Inventory.TORCH] = 0;
        inv.torchLit = false;
        f.state = LIT; f.pop = 1f;
        f.fuel = MAX_FUEL;
        return true;
    }

    
    public Fire nearestLit(float px, float pz, float maxD) {
        Fire best = null;
        float bd = maxD * maxD;
        for (Fire f : list) {
            if (f.state != LIT) continue;
            float dx = World.wrapD(f.x - px), dz = World.wrapD(f.z - pz);
            float d2 = dx * dx + dz * dz;
            if (d2 < bd) { bd = d2; best = f; }
        }
        return best;
    }

    
    private float ox, oy, oz;            

    
    public void build(float px, float py, float pz, Ground ground, float time,
                      boolean ghostOn, float gx, float gy, float gz, float grot, boolean gValid) {
        mb.clear();
        ox = px; oy = py; oz = pz;
        model.begin(px, py, pz);
        for (Fire f : list) {
            float dx = World.wrapD(f.x - px), dz = World.wrapD(f.z - pz);
            if (dx * dx + dz * dz > DRAW_DIST * DRAW_DIST) continue;
            model.drawFire(f.x, f.y, f.z, f.rot, f.pop, f.state, f.sticks, f.stones, f.cocinada, pg.set(ground, f.x, f.y, f.z), time);
        }
        if (ghostOn) model.drawGhost(gx, gy, gz, grot, gValid, pg.set(ground, gx, gy, gz), time);
    }

    
    
    public static final float COL_R = 0.65f;
    public static final float COL_H = 0.55f;

    public float supportTop(float px, float pz, float feet, float tol, float headY) {
        return -1f;
    }

    public float blockExcess(float px, float pz, float pr, float feet, float tol, float headY) {
        float best = 0f;
        for (int i = 0, n = list.size(); i < n; i++) {
            Fire o = list.get(i);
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
