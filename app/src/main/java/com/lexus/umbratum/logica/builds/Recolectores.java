package com.lexus.umbratum.logica.builds;
import com.lexus.umbratum.logica.mundo.Ground;
import com.lexus.umbratum.logica.jugador.Inventory;
import com.lexus.umbratum.*;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;

import java.util.ArrayList;


public class Recolectores {
    public static final int SITE = 0, BUILT = 1;
    public static final int CAPARAZONES = 1, PALOS_LARGOS = 4;
    public static final int MAX_ML = 1000;
    public static final float LLUVIA_ML_SEG = 3.0f;
    public static final float DRENA_ML_SEG = 10f / 60f;
    public static final int MAX_VERTS = 30000;
    public static final float AIM_R = 1.5f;
    public static final float DRAW_DIST = 60f;

    public static class Rec {
        public float x, y, z;
        public int state = SITE;
        public int caparazones = 0, palosLargos = 0;
        public int ml = 0;
        public float pop;
    }

    public final ArrayList<Rec> list = new ArrayList<Rec>();
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);
    public float hitT;
    private final com.lexus.umbratum.models.builds.misc.Recolector model =
        new com.lexus.umbratum.models.builds.misc.Recolector(mb);

    public Rec add(float x, float y, float z) {
        Rec r = new Rec();
        r.x = x; r.y = y; r.z = z; r.pop = 1f;
        list.add(r);
        return r;
    }

    public void update(float dt, float rainIntensity, Ground g) {
        for (Rec r : list) {
            r.pop = Math.max(0f, r.pop - dt * 3f);
            if (r.state != BUILT) continue;
            
            if (rainIntensity > 0.2f) {
                r.ml = Math.min(MAX_ML, r.ml + (int)(LLUVIA_ML_SEG * rainIntensity * dt));
            }
            
            if (r.ml > 0) {
                r.ml = Math.max(0, r.ml - (int)(DRENA_ML_SEG * dt + 0.99f));
            }
        }
    }

    public Rec raycast(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
        Rec best = null; float bt = maxD; float R2 = AIM_R * AIM_R;
        for (Rec r : list) {
            float cx = World.wrapD(r.x - ox), cy = r.y + 0.9f - oy, cz = World.wrapD(r.z - oz);
            float tc = cx*dx + cy*dy + cz*dz;
            if (tc < -AIM_R) continue;
            float d2 = cx*cx + cy*cy + cz*cz - tc*tc;
            if (d2 > R2) continue;
            float t = Math.max(0f, tc - (float)Math.sqrt(R2 - d2));
            if (t < bt) { bt = t; best = r; }
        }
        hitT = bt;
        return best;
    }

    public boolean deposit(Rec r, Inventory inv) {
        if (r.state != SITE) return false;
        if (r.caparazones < CAPARAZONES && inv.count[Inventory.CAPARAZON_TORTUGA] > 0) {
            inv.count[Inventory.CAPARAZON_TORTUGA]--; r.caparazones++; r.pop = 1f;
        } else if (r.palosLargos < PALOS_LARGOS && inv.count[Inventory.LONG_STICK] > 0) {
            inv.count[Inventory.LONG_STICK]--; r.palosLargos++; r.pop = 1f;
        } else return false;
        if (r.caparazones >= CAPARAZONES && r.palosLargos >= PALOS_LARGOS) r.state = BUILT;
        return true;
    }

    public void build(float px, float py, float pz, float time, boolean ghostOn, float gx, float gy, float gz, boolean gValid) {
        mb.clear();
        for (Rec r : list) {
            float dx = World.wrapD(r.x - px), dz = World.wrapD(r.z - pz);
            if (dx*dx + dz*dz > DRAW_DIST*DRAW_DIST) continue;
            model.draw(r.x - px, r.y - py, r.z - pz, r.ml, r.caparazones, r.palosLargos,
                       r.state == SITE, false, true, time);
        }
        if (ghostOn) model.draw(gx - px, gy - py, gz - pz, 0, 0, 0, false, true, gValid, time);
    }

    
    
    public static final float COL_R = 1.0f;
    public static final float COL_H = 1.4f;

    public float supportTop(float px, float pz, float feet, float tol, float headY) {
        return -1f;
    }

    public float blockExcess(float px, float pz, float pr, float feet, float tol, float headY) {
        float best = 0f;
        for (int i = 0, n = list.size(); i < n; i++) {
            Rec o = list.get(i);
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
