package com.lexus.umbratum.logica.mundo;
import java.util.concurrent.ConcurrentHashMap;
import com.lexus.umbratum.*;
import com.lexus.umbratum.models.*;
import com.lexus.umbratum.models.builds.free.*;
import com.lexus.umbratum.logica.mundo.*;
import com.lexus.umbratum.logica.jugador.*;
import com.lexus.umbratum.logica.builds.*;
import com.lexus.umbratum.logica.capsulas.*;
import com.lexus.umbratum.logica.entorno.*;
import com.lexus.umbratum.logica.intro.*;
import com.lexus.umbratum.entitys.*;
import com.lexus.umbratum.entitys.aggressive.*;
import com.lexus.umbratum.entitys.passive.*;
import java.util.*;

public class Trees {
    public static final int MAX_VERTS = 30000;
    public static final float FALL_TIME = 2.4f;          
    static final float END_ANGLE = 1.5708f;              
    static final float LIFT = 0.6f;                      
    static final float DRAW_DIST = 45f;
    static final int MAX_NOTCHES = 12;
    public static final float HIDDEN = 1e9f;                    

    
    static class Marks {
        float x, z, baseY, r;
        int n;
        final float[] ang = new float[MAX_NOTCHES], y = new float[MAX_NOTCHES];
    }
    private final HashMap<Long, Marks> marks = new HashMap<Long, Marks>();

    
    public void mark(long key, World.TreeHit t, float ang, float hitY) {
        Marks m = marks.get(key);
        if (m == null) {
            m = new Marks();
            m.x = t.x; m.z = t.z; m.baseY = t.baseY; m.r = t.r;
            marks.put(key, m);
        }
        int i = m.n % MAX_NOTCHES;
        m.ang[i] = ang;
        m.y[i] = hitY + 0.12f * ((m.n * 7) % 5 - 2) * 0.5f;      
        m.n++;
    }

    public void unmark(long key) { marks.remove(key); }

    
    
    public final ConcurrentHashMap<Long, float[]> meshes = new ConcurrentHashMap<Long, float[]>();
    public final Set<Long> requested = new HashSet<Long>();

    static class Falling {
        float[] v;                    
        float x, y, z, dx, dz, t;
    }
    static class Pending {
        long key; float x, y, z, dx, dz;
        List<Logs.Log> logs;
    }
    private final ArrayList<Falling> falling = new ArrayList<Falling>();
    private final ArrayList<Pending> pending = new ArrayList<Pending>();

    
    public void queueFall(World.TreeHit t, float dx, float dz, List<Logs.Log> logs) {
        Pending p = new Pending();
        p.key = t.key(); p.x = t.x; p.y = t.baseY; p.z = t.z; p.dx = dx; p.dz = dz; p.logs = logs;
        pending.add(p);
    }

    public boolean active() { return !marks.isEmpty() || !falling.isEmpty(); }

    public void update(float dt) {
        for (int i = pending.size() - 1; i >= 0; i--) {
            Pending p = pending.get(i);
            float[] m = meshes.remove(p.key);
            if (m == null) continue;                                  
            pending.remove(i);
            requested.remove(p.key);
            if (m.length == 0) {                                      
                for (Logs.Log l : p.logs) l.delay = 0.1f;
                continue;
            }
            Falling f = new Falling();
            f.x = p.x; f.y = p.y; f.z = p.z; f.dx = p.dx; f.dz = p.dz;
            f.v = new float[m.length];
            System.arraycopy(m, 0, f.v, 0, m.length);
            for (int k = 0; k < f.v.length; k += MeshBuf.VF) { f.v[k] -= p.x; f.v[k + 1] -= p.y; f.v[k + 2] -= p.z; }
            falling.add(f);
            for (Logs.Log l : p.logs) l.delay = FALL_TIME + 0.1f;
        }
        for (int i = falling.size() - 1; i >= 0; i--) {
            Falling f = falling.get(i);
            f.t += dt;
            if (f.t >= FALL_TIME + 0.1f) falling.remove(i);
        }
    }

    private static float angleAt(float t) {
        float x = Math.min(1f, t / FALL_TIME);
        return END_ANGLE * x * x;                                     
    }

    
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);

    public void build(float px, float py, float pz) {
        mb.clear();
        for (Marks m : marks.values()) {
            float dx = World.wrapD(m.x - px), dz = World.wrapD(m.z - pz);
            if (dx * dx + dz * dz > DRAW_DIST * DRAW_DIST) continue;
            int cnt = Math.min(m.n, MAX_NOTCHES);
            for (int i = 0; i < cnt; i++) {
                float a = m.ang[i];
                float sn = (float) Math.sin(a), cs = (float) Math.cos(a);
                float rad = m.r * 0.93f;
                float cx = dx + sn * rad, cz = dz + cs * rad, cy = m.y[i] - py;
                
                mb.box(cx, cy, cz, 0.21f, 0.085f, 0.030f, -a, 0.18f, 0.11f, 0.06f, false);
                mb.box(cx + sn * 0.012f, cy, cz + cs * 0.012f, 0.15f, 0.045f, 0.045f, -a, 0.74f, 0.58f, 0.36f, false);
            }
        }
        for (Falling f : falling) buildFalling(f, px, py, pz);
    }

    private void buildFalling(Falling f, float px, float py, float pz) {
        float th = angleAt(f.t);
        float c = (float) Math.cos(th), s = (float) Math.sin(th);
        float dx = f.dx, dz = f.dz;
        float cx = World.wrapD(f.x - px), cz = World.wrapD(f.z - pz), cy = f.y - py + LIFT * s;
        float[] v = f.v, o = mb.v;
        for (int k = 0; k + MeshBuf.VF <= v.length; k += MeshBuf.VF) {
            if (mb.n + MeshBuf.VF > o.length) return;
            float vx = v[k], vy = v[k + 1], vz = v[k + 2];
            float u = vx * dx + vz * dz, w = -vx * dz + vz * dx;       
            float u2 = u * c + vy * s, y2 = -u * s + vy * c;
            int n = mb.n;
            o[n]     = cx + u2 * dx - w * dz;
            o[n + 1] = cy + y2;
            o[n + 2] = cz + u2 * dz + w * dx;
            o[n + 3] = v[k + 3]; o[n + 4] = v[k + 4]; o[n + 5] = v[k + 5]; o[n + 6] = v[k + 6];
            float nx = v[k + 7], ny = v[k + 8], nz = v[k + 9];
            float nu = nx * dx + nz * dz, nw = -nx * dz + nz * dx;
            float nu2 = nu * c + ny * s, ny2 = -nu * s + ny * c;
            o[n + 7] = nu2 * dx - nw * dz;
            o[n + 8] = ny2;
            o[n + 9] = nu2 * dz + nw * dx;
            mb.n = n + MeshBuf.VF;
        }
    }
}
