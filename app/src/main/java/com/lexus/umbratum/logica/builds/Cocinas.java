package com.lexus.umbratum.logica.builds;
import com.lexus.umbratum.logica.mundo.Ground;
import com.lexus.umbratum.logica.jugador.Inventory;
import com.lexus.umbratum.*;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;

import java.util.ArrayList;


public class Cocinas {
    public static final int LAMINAS = 2, STONES = 6;
    public static final float CARNE_COOK = 120f, CARNE_BURN = 240f;
    public static final int SITE = 0, BUILT = 1;
    public static final int MAX_VERTS = 30000;
    public static final float AIM_R = 1.1f;
    public static final float DRAW_DIST = 60f;

    public static class Cocina {
        public float x, y, z, rot;
        public int state = SITE, laminas = 0, stones = 0;
        public float pop;
        public Campfires.Fire fire;
        
        public final java.util.ArrayList<float[]> carnes = new java.util.ArrayList<>();
    }

    public final ArrayList<Cocina> list = new ArrayList<Cocina>();
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);
    public float hitT;

    private final com.lexus.umbratum.models.builds.misc.Cocina model =
        new com.lexus.umbratum.models.builds.misc.Cocina(mb);

    public Cocina add(float x, float y, float z, float rot, Campfires.Fire fire) {
        Cocina c = new Cocina();
        c.x = x; c.y = y; c.z = z; c.rot = rot;
        c.fire = fire;
        c.pop = 1f;
        list.add(c);
        return c;
    }

    public void update(float dt) {
        for (Cocina c : list) {
            c.pop = Math.max(0f, c.pop - dt * 3f);
            for (int i = 0; i < c.carnes.size(); i++) {
                float[] m = c.carnes.get(i);
                m[2] += dt;
                if (m[4] == 0f && m[2] >= CARNE_COOK) m[4] = 1f;
                if (m[4] == 1f && m[2] >= CARNE_BURN) m[4] = 2f;
            }
        }
    }

    
    public Cocina raycast(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
        Cocina best = null; float bt = maxD;
        float R2 = AIM_R * AIM_R;
        for (Cocina c : list) {
            float cx = World.wrapD(c.x - ox), cy = c.y + 0.5f - oy, cz = World.wrapD(c.z - oz);
            float tc = cx * dx + cy * dy + cz * dz;
            if (tc < -AIM_R) continue;
            float d2 = cx * cx + cy * cy + cz * cz - tc * tc;
            if (d2 > R2) continue;
            float t = Math.max(0f, tc - (float) Math.sqrt(R2 - d2));
            if (t < bt) { bt = t; best = c; }
        }
        hitT = bt;
        return best;
    }

    
    public boolean deposit(Cocina c, Inventory inv) {
        if (c.state != SITE) return false;
        if (c.laminas < LAMINAS && inv.count[Inventory.LAMINA_PIEDRA] > 0) {
            inv.count[Inventory.LAMINA_PIEDRA]--; c.laminas++; c.pop = 1f;
        } else if (c.stones < STONES && inv.count[Inventory.STONE] > 0) {
            inv.count[Inventory.STONE]--; c.stones++; c.pop = 1f;
        } else return false;
        if (c.laminas >= LAMINAS && c.stones >= STONES) c.state = BUILT;
        return true;
    }

    public void build(float px, float py, float pz, Ground ground, float time,
                      boolean ghostOn, float gx, float gy, float gz, float grot, boolean gValid) {
        mb.clear();
        model.begin(px, py, pz);
        for (Cocina c : list) {
            float dx = World.wrapD(c.x - px), dz = World.wrapD(c.z - pz);
            if (dx * dx + dz * dz > DRAW_DIST * DRAW_DIST) continue;
            model.draw(c.x, c.y, c.z, c.rot, c.state == SITE, c.laminas, c.stones, c.pop, time,
                       c.state == BUILT ? c.carnes : null);
        }
        if (ghostOn) model.drawGhost(gx, gy, gz, grot, gValid, time);
    }

    
    
    public static final float COL_R = 0.85f;
    public static final float COL_H = 1.55f;

    public float supportTop(float px, float pz, float feet, float tol, float headY) {
        return -1f;
    }

    public float blockExcess(float px, float pz, float pr, float feet, float tol, float headY) {
        float best = 0f;
        for (int i = 0, n = list.size(); i < n; i++) {
            Cocina o = list.get(i);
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
