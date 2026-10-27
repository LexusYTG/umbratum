package com.lexus.umbratum.logica.builds;
import com.lexus.umbratum.*;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;

import java.util.ArrayList;


public class Brochetas {
    public static final int MAX = 32;
    public static final int MAX_VERTS = 30000;
    public static final float AIM_R = 0.7f;
    public static final float COOK_TIME = 120f;
    public static final float BURN_TIME = 240f;
    public static final float DRAW_DIST = 45f;
    public static final int STATE_RAW = 0, STATE_COOKED = 1, STATE_BURNT = 2;

    public static class Brocheta {
        public float x, y, z, rot;
        public int state = STATE_RAW;
        public float cookT = 0f;
        public int kind = 0;
        public boolean enCocina = false;
        public Cocinas.Cocina cocinaHost = null;
    }

    public final ArrayList<Brocheta> list = new ArrayList<Brocheta>();
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);
    public float hitT;

    public Brocheta add(float x, float y, float z, float rot, int kind) {
        Brocheta b = new Brocheta();
        b.x = x; b.y = y; b.z = z; b.rot = rot; b.kind = kind;
        list.add(b);
        return b;
    }
    public void removeAt(Brocheta b) { list.remove(b); }
    public boolean isEmpty() { return list.isEmpty(); }

    public void update(float dt) {
        for (int i = 0; i < list.size(); i++) {
            Brocheta b = list.get(i);
            b.cookT += dt;
            if (b.state == STATE_RAW && b.cookT >= COOK_TIME) b.state = STATE_COOKED;
            if (b.state == STATE_COOKED && b.cookT >= BURN_TIME) b.state = STATE_BURNT;
        }
    }

    public Brocheta raycast(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
        Brocheta best = null;
        float bestT = maxD;
        for (Brocheta b : list) {
            float cx = World.wrapD(b.x - ox);
            float cy = b.y + 0.5f - oy;
            float cz = World.wrapD(b.z - oz);
            float tc = cx*dx + cy*dy + cz*dz;
            if (tc < -AIM_R) continue;
            float d2 = cx*cx + cy*cy + cz*cz - tc*tc;
            if (d2 > AIM_R*AIM_R) continue;
            float t = Math.max(0f, tc - (float)Math.sqrt(AIM_R*AIM_R - d2));
            if (t < bestT) { bestT = t; best = b; }
        }
        hitT = best != null ? bestT : 1e9f;
        return best;
    }

    public void build(float px, float py, float pz, float time) {
        mb.clear();
        for (Brocheta b : list) {
            float rx = World.wrapD(b.x - px);
            float rz = World.wrapD(b.z - pz);
            float ry = b.y - py;
            if (rx*rx + rz*rz > DRAW_DIST*DRAW_DIST) continue;
            com.lexus.umbratum.models.items.Brocheta.draw(mb, rx, ry, rz, b.rot, b.state, time, b.kind, b.enCocina);
        }
    }
}
