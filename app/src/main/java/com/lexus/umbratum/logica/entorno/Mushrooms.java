package com.lexus.umbratum.logica.entorno;
import com.lexus.umbratum.logica.mundo.Logs;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.builds.Campfires;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.builds.Shelters;
import com.lexus.umbratum.logica.mundo.World;

import com.lexus.umbratum.models.props.decoration.Mushroom;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;


public class Mushrooms {
    public static final int MAX_VERTS = 30000;

    
    
    public static final float RAIN_MIN        = 0.35f;     
    public static final float SOAK_RISE_SECS  = 200f;      
    public static final float SOAK_FALL_SECS  = 500f;      
    public static final float SOAK_DRY        = 0.12f;     
    
    public static final float NEED_WHITE  = 0.40f;
    public static final float NEED_YELLOW = 0.55f;
    public static final float NEED_GRAY   = 0.35f;
    
    
    public static final int WHITE_PER_CHUNK = 3;
    public static final int BLACK_PER_CHUNK = 3;
    public static final int YELLOW_PER_TREE = 2;
    public static final int GRAY_PER_HOST   = 3;           
    public static final int MAX_TOTAL       = 320;
    
    public static final float SPAWN_PERIOD = 1.0f;
    public static final float P_WHITE = 0.55f, P_BLACK = 0.22f, P_YELLOW = 0.45f, P_GRAY = 0.40f;
    public static final int   RING = 3;                    
    public static final float MIN_PLAYER_DIST = 3.5f;      
    public static final float FIRE_R = 9f;                 
    public static final float WITHER_SECS = 60f;           
    
    public static final float[] GROW_MIN = {100f, 180f, 240f, 150f};
    public static final float[] GROW_MAX = {180f, 300f, 400f, 260f};
    public static final float[] LIFE_MIN = { 700f, 1500f, 2000f, 1500f};
    public static final float[] LIFE_MAX = {1300f, 2400f, 3200f, 2600f};

    public static final int H_GROUND = 0, H_TREE = 1, H_STUMP = 2, H_LOG = 3;
    public static final float DRAW_DIST = 36f;

    public static class Mush {
        public int sp, host, seed;
        public boolean side;
        
        public float x, y, z;
        public float ang;                 
        public int ri, rj;                
        public float r;                   
        public Logs.Log log;   
        public float age, growDur, life, wither;
        public boolean nearFire;
    }

    public final ArrayList<Mush> list = new ArrayList<Mush>();
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);
    public float soak = 0f;               

    private final Random rng = new Random();
    private float spawnT = 0f, checkT = 0f;
    private final float[] pos = new float[3];
    private final float[] pos2 = new float[3];
    private final ArrayList<float[]> treeTmp = new ArrayList<float[]>();
    private final ArrayList<float[]> pick = new ArrayList<float[]>();

    
    private void resolve(Mush m, float[] out) {
        if (m.host == H_LOG && m.log != null) {
            Logs.Log l = m.log;
            if (m.side) {
                float rr = l.rad * 0.88f;
                out[0] = l.x + (float) Math.sin(m.ang) * rr;
                out[1] = l.y + m.y;
                out[2] = l.z + (float) Math.cos(m.ang) * rr;
            } else {
                out[0] = l.x + m.x; out[1] = l.y + l.len * 0.5f - 0.01f; out[2] = l.z + m.z;
            }
        } else { out[0] = m.x; out[1] = m.y; out[2] = m.z; }
    }

    
    public void update(float dt, float px, float py, float pz, float rainIntensity,
                       World w, Logs logs, Campfires fires, World.SpotFilter filter) {
        
        float eff = (rainIntensity - RAIN_MIN) / (1f - RAIN_MIN);
        if (eff > 0f) soak = Math.min(1f, soak + dt * eff / SOAK_RISE_SECS);
        else          soak = Math.max(0f, soak - dt / SOAK_FALL_SECS);

        
        boolean dry = soak < SOAK_DRY;
        for (int i = list.size() - 1; i >= 0; i--) {
            Mush m = list.get(i);
            m.age += dt;
            if (m.life > 0f) {
                float drain = 1f;
                if (dry && (m.sp == Mushroom.WHITE)) drain = 2.5f;
                else if (dry && (m.sp == Mushroom.YELLOW)) drain = 1.4f;
                else if (dry && (m.sp == Mushroom.GRAY)) drain = 1.3f;
                if (m.sp == Mushroom.GRAY && m.nearFire) drain = 12f;
                m.life -= dt * drain;
            } else {
                m.wither += dt / WITHER_SECS;
                if (m.wither >= 1f) { list.remove(i); }
            }
        }

        
        checkT -= dt;
        if (checkT <= 0f) {
            checkT = 2.5f;
            for (int i = list.size() - 1; i >= 0; i--) {
                Mush m = list.get(i);
                if (!hostAlive(m, w, logs)) { list.remove(i); continue; }
                if (m.sp == Mushroom.GRAY) {
                    resolve(m, pos);
                    m.nearFire = fires.nearestLit(pos[0], pos[2], FIRE_R) != null;
                }
            }
        }

        
        spawnT -= dt;
        if (spawnT <= 0f) {
            spawnT = SPAWN_PERIOD;
            if (list.size() < MAX_TOTAL) spawnTick(px, pz, w, logs, fires, filter);
        }
    }

    private boolean hostAlive(Mush m, World w, Logs logs) {
        switch (m.host) {
            case H_GROUND: {
                int wx = (int) Math.floor(m.x), wz = (int) Math.floor(m.z);
                int by = Math.round(m.y) - 1;
                return w.blockAt(wx, by, wz) == World.GRASS && w.blockAt(wx, by + 1, wz) == 0;
            }
            case H_TREE:  return w.treeStanding(m.ri, m.rj);
            case H_STUMP: return w.treeStump(m.ri, m.rj);
            case H_LOG:   return m.log != null && m.log.upright && m.log.delay <= 0f && logs.list.contains(m.log);
        }
        return false;
    }

    
    private void spawnTick(float px, float pz, World w, Logs logs, Campfires fires, World.SpotFilter filter) {
        if (soak >= NEED_WHITE  && rng.nextFloat() < P_WHITE)  tryGround(Mushroom.WHITE, px, pz, w, filter);
        if (                       rng.nextFloat() < P_BLACK)  tryGround(Mushroom.BLACK, px, pz, w, filter);
        if (soak >= NEED_YELLOW && rng.nextFloat() < P_YELLOW) tryTree(px, pz, w);
        if (soak >= NEED_GRAY   && rng.nextFloat() < P_GRAY)   tryWood(px, pz, w, logs, fires);
    }

    private Mush make(int sp, int host) {
        Mush m = new Mush();
        m.sp = sp; m.host = host;
        m.seed = rng.nextInt(1 << 20);
        m.growDur = GROW_MIN[sp] + rng.nextFloat() * (GROW_MAX[sp] - GROW_MIN[sp]);
        m.life = LIFE_MIN[sp] + rng.nextFloat() * (LIFE_MAX[sp] - LIFE_MIN[sp]);
        return m;
    }

    private static int chunkOf(float v) { return Math.floorMod(Math.floorDiv((int) Math.floor(v), World.CSX), World.CHUNKS); }

    private int randChunk(float p) {
        int pc = Math.floorDiv((int) Math.floor(p), World.CSX);
        return Math.floorMod(pc + rng.nextInt(2 * RING + 1) - RING, World.CHUNKS);
    }

    private boolean farFromPlayer(float x, float z, float px, float pz) {
        float dx = World.wrapD(x - px), dz = World.wrapD(z - pz);
        return dx * dx + dz * dz >= MIN_PLAYER_DIST * MIN_PLAYER_DIST;
    }

    
    private boolean crowded(float x, float y, float z, float d) {
        float d2 = d * d;
        for (Mush o : list) {
            resolve(o, pos2);
            float dx = World.wrapD(pos2[0] - x), dy = pos2[1] - y, dz = World.wrapD(pos2[2] - z);
            if (dx * dx + dy * dy + dz * dz < d2) return true;
        }
        return false;
    }

    private int countGround(int sp, int cx, int cz) {
        int n = 0;
        for (Mush m : list)
            if (m.host == H_GROUND && m.sp == sp && chunkOf(m.x) == cx && chunkOf(m.z) == cz) n++;
        return n;
    }
    private int countHost(int host, int ri, int rj) {
        int n = 0;
        for (Mush m : list) if (m.host == host && m.ri == ri && m.rj == rj) n++;
        return n;
    }
    private int countOnLog(Logs.Log l) {
        int n = 0;
        for (Mush m : list) if (m.host == H_LOG && m.log == l) n++;
        return n;
    }

    
    private void tryGround(int sp, float px, float pz, World w, World.SpotFilter filter) {
        int cx = randChunk(px), cz = randChunk(pz);
        int wx = cx * World.CSX + rng.nextInt(World.CSX), wz = cz * World.CSZ + rng.nextInt(World.CSZ);
        float x = wx + 0.15f + rng.nextFloat() * 0.7f, z = wz + 0.15f + rng.nextFloat() * 0.7f;
        if (!farFromPlayer(x, z, px, pz)) return;
        int cap = sp == Mushroom.WHITE ? WHITE_PER_CHUNK : BLACK_PER_CHUNK;
        if (countGround(sp, cx, cz) >= cap) return;
        int y = w.mushroomGround(wx, wz);
        if (y < 0) return;
        if (sp == Mushroom.WHITE) {
            if (!w.isMeadow(wx, wz)) return;                       
            if (w.nearestTreeDist(x, z, 4.5f) >= 0f) return;       
        } else {
            if (w.nearestTreeDist(x, z, 3.4f) < 1.0f) return;      
        }
        if (filter != null && !filter.ok(x, z)) return;
        if (crowded(x, y, z, 0.9f)) return;
        Mush m = make(sp, H_GROUND);
        m.x = x; m.y = y; m.z = z;
        list.add(m);
    }

    
    private void tryTree(float px, float pz, World w) {
        int cx = randChunk(px), cz = randChunk(pz);
        treeTmp.clear(); pick.clear();
        w.treesInChunk(cx, cz, treeTmp);
        for (float[] t : treeTmp) if (t[5] < 0.5f && t[9] > 0.5f && t[3] >= 0.25f) pick.add(t);
        if (pick.isEmpty()) return;
        float[] t = pick.get(rng.nextInt(pick.size()));
        int ri = (int) t[7], rj = (int) t[8];
        if (countHost(H_TREE, ri, rj) >= YELLOW_PER_TREE) return;
        float ang = rng.nextFloat() * 6.2832f;
        float hh = 0.55f + rng.nextFloat() * 1.45f;
        float tr = t[3] * (1f - 0.06f * hh) * 0.84f;
        float x = t[0] + (float) Math.sin(ang) * tr, z = t[1] + (float) Math.cos(ang) * tr, y = t[2] + hh;
        if (!farFromPlayer(x, z, px, pz)) return;
        if (crowded(x, y, z, 0.55f)) return;
        Mush m = make(Mushroom.YELLOW, H_TREE);
        m.side = true; m.ang = ang; m.x = x; m.y = y; m.z = z; m.ri = ri; m.rj = rj; m.r = t[3];
        list.add(m);
    }

    
    private void tryWood(float px, float pz, World w, Logs logs, Campfires fires) {
        boolean useLog = rng.nextFloat() < 0.5f;
        if (useLog) {
            ArrayList<Logs.Log> cand = new ArrayList<Logs.Log>();
            for (Logs.Log l : logs.list) {
                if (!l.upright || l.delay > 0f) continue;
                float dx = World.wrapD(l.x - px), dz = World.wrapD(l.z - pz);
                if (dx * dx + dz * dz > (RING * World.CSX) * (RING * World.CSX)) continue;
                cand.add(l);
            }
            if (!cand.isEmpty()) {
                Logs.Log l = cand.get(rng.nextInt(cand.size()));
                if (fires.nearestLit(l.x, l.z, FIRE_R) != null) return;
                if (countOnLog(l) >= GRAY_PER_HOST) return;
                Mush m = make(Mushroom.GRAY, H_LOG);
                m.log = l; m.r = l.rad;
                if (rng.nextFloat() < 0.55f) {                      
                    float a = rng.nextFloat() * 6.2832f, d = rng.nextFloat() * l.rad * 0.55f;
                    m.x = (float) Math.cos(a) * d; m.z = (float) Math.sin(a) * d;
                } else {                                            
                    m.side = true;
                    m.ang = rng.nextFloat() * 6.2832f;
                    m.y = (rng.nextFloat() - 0.5f) * l.len * 0.7f;
                }
                resolve(m, pos);
                if (!farFromPlayer(pos[0], pos[2], px, pz)) return;
                if (crowded(pos[0], pos[1], pos[2], 0.30f)) return;
                list.add(m);
                return;
            }
        }
        int cx = randChunk(px), cz = randChunk(pz);
        treeTmp.clear(); pick.clear();
        w.treesInChunk(cx, cz, treeTmp);
        for (float[] t : treeTmp) if (t[5] > 0.5f) pick.add(t);          
        if (pick.isEmpty()) return;
        float[] t = pick.get(rng.nextInt(pick.size()));
        int ri = (int) t[7], rj = (int) t[8];
        if (fires.nearestLit(t[0], t[1], FIRE_R) != null) return;
        if (countHost(H_STUMP, ri, rj) >= GRAY_PER_HOST) return;
        float r = t[3];
        Mush m = make(Mushroom.GRAY, H_STUMP);
        m.ri = ri; m.rj = rj; m.r = r;
        float a = rng.nextFloat() * 6.2832f;
        if (rng.nextFloat() < 0.6f) {                               
            float d = rng.nextFloat() * r * 0.55f;
            m.x = t[0] + (float) Math.sin(a) * d; m.z = t[1] + (float) Math.cos(a) * d; m.y = t[2] + 0.49f;
        } else {                                                    
            m.side = true; m.ang = a;
            m.x = t[0] + (float) Math.sin(a) * r * 1.06f; m.z = t[1] + (float) Math.cos(a) * r * 1.06f;
            m.y = t[2] + 0.10f + rng.nextFloat() * 0.30f;
        }
        if (!farFromPlayer(m.x, m.z, px, pz)) return;
        if (crowded(m.x, m.y, m.z, 0.30f)) return;
        list.add(m);
    }

    
    public void build(float px, float py, float pz) {
        mb.clear();
        for (Mush m : list) {
            resolve(m, pos);
            float dx = World.wrapD(pos[0] - px), dz = World.wrapD(pos[2] - pz), dy = pos[1] - py;
            if (dx * dx + dz * dz > DRAW_DIST * DRAW_DIST) continue;
            float grow = Math.min(1f, m.age / m.growDur);
            if (m.side) Mushroom.drawSide(mb, m.sp, dx, dy, dz, m.ang, grow, m.wither, m.seed);
            else        Mushroom.drawUp(mb, m.sp, dx, dy, dz, grow, m.wither, m.seed);
        }
    }

    
    public static final int SAVE_N = 16;

    public ArrayList<float[]> export(List<Logs.Log> logs) {
        ArrayList<float[]> out = new ArrayList<float[]>(list.size());
        for (Mush m : list) {
            int li = m.log != null ? logs.indexOf(m.log) : -1;
            if (m.host == H_LOG && li < 0) continue;
            out.add(new float[]{ m.sp, m.host, m.x, m.y, m.z, m.ang, m.side ? 1f : 0f, m.seed,
                                 m.ri, m.rj, m.r, li, m.age, m.growDur, m.life, m.wither });
        }
        return out;
    }

    public void restore(List<float[]> saved, List<Logs.Log> logs, float soakSaved) {
        soak = Math.max(0f, Math.min(1f, soakSaved));
        list.clear();
        for (float[] f : saved) {
            int sp = (int) f[0], host = (int) f[1];
            if (sp < 0 || sp > 3 || host < 0 || host > 3) continue;
            Mush m = new Mush();
            m.sp = sp; m.host = host; m.x = f[2]; m.y = f[3]; m.z = f[4]; m.ang = f[5]; m.side = f[6] > 0.5f;
            m.seed = (int) f[7]; m.ri = (int) f[8]; m.rj = (int) f[9]; m.r = f[10];
            int li = (int) f[11];
            if (host == H_LOG) {
                if (li < 0 || li >= logs.size()) continue;
                m.log = logs.get(li);
            }
            m.age = f[12]; m.growDur = Math.max(1f, f[13]); m.life = f[14]; m.wither = f[15];
            list.add(m);
        }
    }
}
