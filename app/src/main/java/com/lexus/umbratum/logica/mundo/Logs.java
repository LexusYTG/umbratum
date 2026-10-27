package com.lexus.umbratum.logica.mundo;
import com.lexus.umbratum.models.player.PlayerBody;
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

public class Logs implements PlayerBody.Solids {
    public static final float LEN = 2.6f, RAD = 0.25f, HALF = LEN * 0.5f;
    public static final float STACK = 2f * RAD * 0.92f;      
    public static final int MAX_VERTS = 48000;                
    static final float DRAW_DIST = 55f, DRAW_NEAR = 28f;      
    static final float AIM_PAD = 0.04f;                       
    static final float HEAD_H = 1.8f;                         
    static final float STEP_SURF = 0.31f;                     
    static final float PLANK_PAD = 0.08f;                     
    static final float WALK_PAD = 0.12f;                      
    public static final float APO = 0.9239f;                         
    static final float G = 18f;                               
    static final float SIDE_V = 0.10f;                        
    static final float SNAP_YAW = 0.16f;                      

    
    
    public static final int KIND_FULL = 0, KIND_HALF = 1, KIND_QUARTER = 2,
                            KIND_PLANK_FULL = 3, KIND_PLANK_HALF = 4, KIND_PLANK_QUARTER = 5;

    public static class Log {
        public float x, y, z, yaw;
        public float delay;                                   
        public float rad = RAD;                               
        public float len = LEN;                               
        public boolean upright = false;                       
        public int kind = KIND_FULL;                          
        public boolean fixed = false;                         
        public float rv = 0f;                                 
        public float vy = 0f;                                 
        public float roll = 0f;                               
        public boolean airborne = false;                      
        public boolean asleep = false;                        
        public float restT = 0f;                              
        public int seed = 0;                                  
    }

    
    public static float radOf(int kind) {
        return RAD;
    }
    
    public static float lenOf(int kind) {
        switch (kind) {
            case KIND_HALF: case KIND_PLANK_HALF: return LEN * 0.5f;
            case KIND_QUARTER: case KIND_PLANK_QUARTER: return LEN * 0.25f;
            default: return LEN;
        }
    }
    public static boolean isPlank(int kind) { return kind >= KIND_PLANK_FULL; }
    
    public static int transversalResult(int kind) {
        switch (kind) {
            case KIND_FULL: return KIND_HALF;
            case KIND_HALF: return KIND_QUARTER;
            case KIND_PLANK_FULL: return KIND_PLANK_HALF;
            case KIND_PLANK_HALF: return KIND_PLANK_QUARTER;
            default: return -1;
        }
    }
    
    public static int longitudinalResult(int kind) {
        switch (kind) {
            case KIND_FULL: return KIND_PLANK_FULL;
            case KIND_HALF: return KIND_PLANK_HALF;
            case KIND_QUARTER: return KIND_PLANK_QUARTER;
            default: return -1;
        }
    }
    public static boolean canCutTransversal(int kind) { return transversalResult(kind) >= 0; }
    public static boolean canCutLongitudinal(int kind) { return longitudinalResult(kind) >= 0; }

    public final ArrayList<Log> list = new ArrayList<Log>();
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);
    public float hitT;

    
    public float impact, impactX, impactY, impactZ;

    private final Log probe = new Log();                      
    private final float[] mtv = new float[3];                 
    private float wakeT = 0f;
    private int wakeSlice = 0;

    
    public Log add(float x, float y, float z, float yaw) {
        return add(x, y, z, yaw, RAD, LEN, false, KIND_FULL);
    }
    public Log add(float x, float y, float z, float yaw, int kind) {
        return add(x, y, z, yaw, radOf(kind), lenOf(kind), false, kind);
    }
    public Log add(float x, float y, float z, float yaw, float rad, float len, boolean upright) {
        return add(x, y, z, yaw, rad, len, upright, KIND_FULL);
    }
    public Log add(float x, float y, float z, float yaw, float rad, float len, boolean upright, int kind) {
        return add(x, y, z, yaw, rad, len, upright, kind, false);
    }
    public Log add(float x, float y, float z, float yaw, float rad, float len, boolean upright, int kind, boolean fixed) {
        Log l = make(x, y, z, yaw, rad, len, upright, kind, fixed);
        list.add(l);
        return l;
    }

    
    private Log make(float x, float y, float z, float yaw, float rad, float len, boolean upright, int kind, boolean fixed) {
        Log l = new Log();
        l.x = x; l.y = y; l.z = z; l.yaw = yaw;
        l.rad = rad; l.len = len; l.upright = upright;
        l.kind = kind; l.fixed = fixed;
        l.seed = (int) (x * 10f) + (int) (z * 10f) * 131;
        return l;
    }

    
    public void remove(Log l) {
        list.remove(l);
        wake();
    }

    
    public void wake() {
        for (int i = 0, n = list.size(); i < n; i++) { Log l = list.get(i); l.asleep = false; l.restT = 0f; }
    }
    private static void wake(Log l) { l.asleep = false; l.restT = 0f; }

    
    public void settle(Ground terr) { wake(); }

    
    

    public Log[] splitTransversal(Log l) {
        int nk = transversalResult(l.kind);
        if (nk < 0) return null;
        float rad = radOf(nk), len = lenOf(nk);
        float off = l.len * 0.5f - len * 0.5f;
        Log a = make(l.x, l.y, l.z, l.yaw, rad, len, l.upright, nk, l.fixed);
        Log b = make(l.x, l.y, l.z, l.yaw, rad, len, l.upright, nk, l.fixed);
        a.roll = b.roll = l.roll;
        if (l.upright) {
            a.y += off; b.y -= off;
        } else {
            float dx = (float) Math.sin(l.yaw), dz = (float) Math.cos(l.yaw);
            a.x = World.wrapP(a.x + dx * off); a.z = World.wrapP(a.z + dz * off);
            b.x = World.wrapP(b.x - dx * off); b.z = World.wrapP(b.z - dz * off);
        }
        return new Log[]{ a, b };
    }

    

    public Log[] splitLongitudinal(Log l) {
        int nk = longitudinalResult(l.kind);
        if (nk < 0) return null;
        float rad = radOf(nk), len = lenOf(nk);
        float ux, uz;
        if (l.upright) { ux = (float) Math.cos(l.yaw); uz = (float) Math.sin(l.yaw); }
        else { ux = -(float) Math.cos(l.yaw); uz = (float) Math.sin(l.yaw); }
        float off = rad * 1.02f;
        float dy = 0f;                                             
        Log a = make(World.wrapP(l.x + ux * off), l.y + dy, World.wrapP(l.z + uz * off), l.yaw, rad, len, l.upright, nk, l.fixed);
        Log b = make(World.wrapP(l.x - ux * off), l.y + dy, World.wrapP(l.z - uz * off), l.yaw, rad, len, l.upright, nk, l.fixed);
        return new Log[]{ a, b };
    }

    

    public boolean cutTransversal(Log l, Ground terr) {
        Log[] parts = splitTransversal(l);
        if (parts == null) return false;
        list.remove(l);
        list.add(parts[0]);
        list.add(parts[1]);
        wake();
        return true;
    }

    
    public boolean cutLongitudinal(Log l, Ground terr) {
        Log[] parts = splitLongitudinal(l);
        if (parts == null) return false;
        list.remove(l);
        list.add(parts[0]);
        list.add(parts[1]);
        wake();
        return true;
    }

    public void update(float dt) {
        for (Log l : list) if (l.delay > 0f) l.delay = Math.max(0f, l.delay - dt);
    }

    
    
    private static float topOf(Log l) {
        if (l.upright) return l.y + l.len * 0.5f;
        return isPlank(l.kind) ? l.y : l.y + l.rad * APO;
    }
    
    private static float bottomOf(Log l) {
        if (l.upright) return l.y - l.len * 0.5f;
        return isPlank(l.kind) ? l.y - l.rad : l.y - l.rad * APO;
    }
    
    private static float restOffset(Log l) {
        if (l.upright) return l.len * 0.5f;
        return isPlank(l.kind) ? l.rad : l.rad * APO;
    }
    private static float vOverlap(Log a, Log b) {
        return Math.min(topOf(a), topOf(b)) - Math.max(bottomOf(a), bottomOf(b));
    }
    
    private static float ext(Log l) { return l.upright ? l.rad : l.len * 0.5f; }
    private static boolean near(Log a, Log b) {
        float r = ext(a) + ext(b) + a.rad + b.rad + 0.05f;
        return Math.abs(World.wrapD(b.x - a.x)) <= r && Math.abs(World.wrapD(b.z - a.z)) <= r;
    }

    


    private boolean footprint(Log a, Log b, float shrink) {
        float dx = World.wrapD(b.x - a.x), dz = World.wrapD(b.z - a.z);
        float ra = a.rad * shrink, rb = b.rad * shrink;
        if (a.upright && b.upright) {
            float r = ra + rb, d2 = dx * dx + dz * dz;
            if (d2 >= r * r) return false;
            float d = (float) Math.sqrt(d2);
            if (r - d <= 0.002f) return false;
            if (d < 1e-5f) { mtv[0] = 1f; mtv[1] = 0f; } else { mtv[0] = dx / d; mtv[1] = dz / d; }
            mtv[2] = r - d;
            return true;
        }
        if (a.upright || b.upright) {
            Log c = a.upright ? a : b, q = a.upright ? b : a;      
            float cx = World.wrapD(c.x - q.x), cz = World.wrapD(c.z - q.z);
            float ex = (float) Math.sin(q.yaw), ez = (float) Math.cos(q.yaw);
            float lu = cx * ex + cz * ez, lv = -cx * ez + cz * ex;
            float hl = q.len * 0.5f * shrink, hw = q.rad * shrink, rc = c.rad * shrink;
            float qu = Math.max(-hl, Math.min(hl, lu)), qv = Math.max(-hw, Math.min(hw, lv));
            float du = lu - qu, dv = lv - qv;
            float d2 = du * du + dv * dv;
            float nu, nv, depth;
            if (d2 > 1e-8f) {
                if (d2 >= rc * rc) return false;
                float d = (float) Math.sqrt(d2);
                nu = du / d; nv = dv / d; depth = rc - d;
            } else {                                               
                float penU = hl - Math.abs(lu) + rc, penV = hw - Math.abs(lv) + rc;
                if (penU < penV) { nu = lu >= 0f ? 1f : -1f; nv = 0f; depth = penU; }
                else { nu = 0f; nv = lv >= 0f ? 1f : -1f; depth = penV; }
            }
            if (depth <= 0.002f) return false;
            float wx = nu * ex + nv * (-ez), wz = nu * ez + nv * ex;     
            if (a.upright) { wx = -wx; wz = -wz; }                        
            mtv[0] = wx; mtv[1] = wz; mtv[2] = depth;
            return true;
        }
        
        float ea_x = (float) Math.sin(a.yaw), ea_z = (float) Math.cos(a.yaw);
        float eb_x = (float) Math.sin(b.yaw), eb_z = (float) Math.cos(b.yaw);
        float hla = a.len * 0.5f * shrink, hlb = b.len * 0.5f * shrink;
        float best = 1e9f, bnx = 1f, bnz = 0f;
        for (int k = 0; k < 4; k++) {
            float nx, nz;
            switch (k) {
                case 0: nx = ea_x; nz = ea_z; break;
                case 1: nx = -ea_z; nz = ea_x; break;
                case 2: nx = eb_x; nz = eb_z; break;
                default: nx = -eb_z; nz = eb_x; break;
            }
            float pa = hla * Math.abs(ea_x * nx + ea_z * nz) + ra * Math.abs(-ea_z * nx + ea_x * nz);
            float pb = hlb * Math.abs(eb_x * nx + eb_z * nz) + rb * Math.abs(-eb_z * nx + eb_x * nz);
            float dist = dx * nx + dz * nz;
            float ov = pa + pb - Math.abs(dist);
            if (ov <= 0.002f) return false;                        
            if (ov < best) { best = ov; if (dist >= 0f) { bnx = nx; bnz = nz; } else { bnx = -nx; bnz = -nz; } }
        }
        mtv[0] = bnx; mtv[1] = bnz; mtv[2] = best;
        return true;
    }

    
    private float terrainUnder(Log p, Ground terr) {
        float t = -1e9f;
        if (p.upright) {
            float r = p.rad * 0.8f;
            t = Math.max(t, terr.at(World.wrapP(p.x), World.wrapP(p.z), gref));
            t = Math.max(t, terr.at(World.wrapP(p.x + r), World.wrapP(p.z), gref));
            t = Math.max(t, terr.at(World.wrapP(p.x - r), World.wrapP(p.z), gref));
            t = Math.max(t, terr.at(World.wrapP(p.x), World.wrapP(p.z + r), gref));
            t = Math.max(t, terr.at(World.wrapP(p.x), World.wrapP(p.z - r), gref));
            return t;
        }
        float ex = (float) Math.sin(p.yaw), ez = (float) Math.cos(p.yaw);
        float hh = p.len * 0.5f * 0.92f, w = p.rad * 0.8f;
        for (int k = -2; k <= 2; k++) {
            float s = k * 0.5f * hh;
            for (int j = -1; j <= 1; j++) {
                float o = j * w;
                float h = terr.at(World.wrapP(p.x + ex * s - ez * o), World.wrapP(p.z + ez * s + ex * o), gref);
                if (h > t) t = h;
            }
        }
        return t;
    }

    

    private float supportOverLogs(Log p, float base, List<Log> others, float maxTop) {
        float off = restOffset(p);
        float y = base;
        for (int i = 0, n = others.size(); i < n; i++) {
            Log o = others.get(i);
            if (o == p || o.delay > 0f) continue;
            float top = topOf(o);
            if (top > maxTop || top + off <= y) continue;
            if (!near(p, o)) continue;
            if (footprint(p, o, 0.88f)) y = top + off;
        }
        return y;
    }

    private Log fill(float x, float z, float yaw, int kind, boolean upright) {
        Log p = probe;
        p.x = x; p.z = z; p.yaw = yaw; p.kind = kind; p.upright = upright;
        p.rad = radOf(kind); p.len = lenOf(kind); p.delay = 0f; p.y = 0f;
        return p;
    }

    
    public float supportY(float x, float z, float yaw, int kind, boolean upright, Ground terr, List<Log> others) {
        Log p = fill(x, z, yaw, kind, upright);
        float base = terrainUnder(p, terr) + restOffset(p);
        return supportOverLogs(p, base, others, capTop);
    }

    


    public float capTop = Float.POSITIVE_INFINITY;
    
    public float supportY(float x, float z, float yaw, Ground terr, List<Log> others) {
        return supportY(x, z, yaw, KIND_FULL, false, terr, others);
    }

    
    public float terrainSupportY(float x, float z, float yaw, int kind, boolean upright, Ground terr) {
        Log p = fill(x, z, yaw, kind, upright);
        return terrainUnder(p, terr) + restOffset(p);
    }

    
    public float terrainSpan(float x, float z, float yaw, int kind, boolean upright, Ground terr) {
        Log p = fill(x, z, yaw, kind, upright);
        float mn = 1e9f, mx = -1e9f;
        if (upright) {
            float r = p.rad * 0.8f;
            float[] xs = {0f, r, -r, 0f, 0f}, zs = {0f, 0f, 0f, r, -r};
            for (int i = 0; i < 5; i++) {
                float h = terr.at(World.wrapP(x + xs[i]), World.wrapP(z + zs[i]), gref);
                mn = Math.min(mn, h); mx = Math.max(mx, h);
            }
            return mx - mn;
        }
        float ex = (float) Math.sin(yaw), ez = (float) Math.cos(yaw);
        float hh = p.len * 0.5f * 0.92f, w = p.rad * 0.8f;
        for (int k = -2; k <= 2; k++) {
            float s = k * 0.5f * hh;
            for (int j = -1; j <= 1; j++) {
                float o = j * w;
                float h = terr.at(World.wrapP(x + ex * s - ez * o), World.wrapP(z + ez * s + ex * o), gref);
                mn = Math.min(mn, h); mx = Math.max(mx, h);
            }
        }
        return mx - mn;
    }

    
    public boolean blocked(float x, float y, float z, float yaw, int kind, boolean upright) {
        return blockedBy(x, y, z, yaw, kind, upright) != null;
    }

    public float lastBlockDepth = 0f;                          

    


    public float gref = Float.NaN;

    
    public Log blockedBy(float x, float y, float z, float yaw, int kind, boolean upright) {
        Log p = fill(x, z, yaw, kind, upright);
        p.y = y;
        for (int i = 0, n = list.size(); i < n; i++) {
            Log o = list.get(i);
            if (o.delay > 0f || !near(p, o)) continue;
            if (vOverlap(p, o) <= SIDE_V) continue;
            if (footprint(p, o, 0.97f)) { lastBlockDepth = mtv[2]; return o; }
        }
        return null;
    }

    
    public static float footprintDist(float x, float z, float yaw, float rad, float len, boolean upright, float px, float pz) {
        float rx = World.wrapD(px - x), rz = World.wrapD(pz - z);
        if (upright) return Math.max(0f, (float) Math.sqrt(rx * rx + rz * rz) - rad);
        float ex = (float) Math.sin(yaw), ez = (float) Math.cos(yaw);
        float lu = rx * ex + rz * ez, lv = -rx * ez + rz * ex;
        float du = Math.abs(lu) - len * 0.5f, dv = Math.abs(lv) - rad;
        du = Math.max(0f, du); dv = Math.max(0f, dv);
        return (float) Math.sqrt(du * du + dv * dv);
    }

    
    


    public boolean snapPose(float[] pose, int kind, boolean upright, Ground terr) {
        if (upright) return snapUpright(pose, kind);
        float rad = radOf(kind), len = lenOf(kind);
        
        float gy = supportY(pose[0], pose[1], pose[2], kind, false, terr, list);
        float gBot = gy - (isPlank(kind) ? rad : rad * APO), gTop = gy + (isPlank(kind) ? 0f : rad * APO);
        Log best = null, bestOther = null; float bd = 1e9f, bdo = 1e9f;
        for (int i = 0, n = list.size(); i < n; i++) {
            Log o = list.get(i);
            if (o.delay > 0f || o.upright) continue;
            float dx = World.wrapD(o.x - pose[0]), dz = World.wrapD(o.z - pose[1]);
            float d = (float) Math.sqrt(dx * dx + dz * dz);
            if (d > (len + o.len) * 0.5f + 1.2f) continue;
            boolean sameLevel = Math.min(gTop, topOf(o)) - Math.max(gBot, bottomOf(o)) > SIDE_V;
            if (sameLevel) { if (d < bd) { bd = d; best = o; } }
            else if (d < bdo) { bdo = d; bestOther = o; }
        }
        boolean stackedOnly = false;
        if (best == null) { best = bestOther; stackedOnly = true; }       
        if (best == null) return false;
        Log o = best;
        float half = 1.5707964f;
        float dy = pose[2] - o.yaw;
        dy = dy - 6.2831855f * (float) Math.floor((dy + 3.1415927f) / 6.2831855f);     
        float q = Math.round(dy / half);
        float rem = dy - q * half;
        if (Math.abs(rem) > SNAP_YAW) return false;
        float yaw = o.yaw + q * half;
        if (stackedOnly) { pose[2] = yaw; return true; }
        boolean parallel = (((int) Math.abs(q)) & 1) == 0;
        float ex = (float) Math.sin(o.yaw), ez = (float) Math.cos(o.yaw);
        float rx = World.wrapD(pose[0] - o.x), rz = World.wrapD(pose[1] - o.z);
        float au = rx * ex + rz * ez, av = -rx * ez + rz * ex;                
        float w = rad + o.rad;
        float sav = av >= 0f ? 1f : -1f, sau = au >= 0f ? 1f : -1f;
        float gap = 0.004f;                                                    
        if (parallel) {
            float endU = (o.len + len) * 0.5f;
            if (Math.abs(av) < 0.30f && Math.abs(Math.abs(au) - endU) < 0.30f) {      
                au = sau * (endU + gap); av = 0f;
            } else if (Math.abs(av) >= w * 0.55f && Math.abs(av) < w + 0.30f) {      
                av = sav * (w + gap);
                if (Math.abs(au) < 0.28f) au = 0f;                                    
                else if (Math.abs(Math.abs(au) - Math.abs(o.len - len) * 0.5f) < 0.2f) 
                    au = sau * Math.abs(o.len - len) * 0.5f;
            } else {
                pose[2] = yaw; return true;                                           
            }
        } else {
            float endV = len * 0.5f + o.rad;
            if (Math.abs(au) < o.len * 0.5f && Math.abs(Math.abs(av) - endV) < 0.30f) {
                av = sav * (endV + gap);                                              
            } else { pose[2] = yaw; return true; }
        }
        pose[0] = World.wrapP(o.x + au * ex - av * ez);
        pose[1] = World.wrapP(o.z + au * ez + av * ex);
        pose[2] = yaw;
        return true;
    }

    
    private boolean snapUpright(float[] pose, int kind) {
        float rad = radOf(kind);
        Log best = null; float bd = 1e9f;
        for (int i = 0, n = list.size(); i < n; i++) {
            Log o = list.get(i);
            if (o.delay > 0f || !o.upright) continue;
            float dx = World.wrapD(o.x - pose[0]), dz = World.wrapD(o.z - pose[1]);
            float d = (float) Math.sqrt(dx * dx + dz * dz);
            if (d < bd) { bd = d; best = o; }
        }
        if (best == null) return false;
        float tang = rad + best.rad + 0.004f;
        if (bd > tang + 0.25f || bd < tang * 0.6f) return false;
        float dx = World.wrapD(pose[0] - best.x), dz = World.wrapD(pose[1] - best.z);
        float d = (float) Math.sqrt(dx * dx + dz * dz);
        if (d < 1e-4f) return false;
        pose[0] = World.wrapP(best.x + dx / d * tang);
        pose[1] = World.wrapP(best.z + dz / d * tang);
        return true;
    }

    
    private void hit(Log l, float speed) {
        if (speed > impact) { impact = speed; impactX = l.x; impactY = l.y; impactZ = l.z; }
    }

    public void updatePhysics(float dt, Ground terr) {
        impact = 0f;
        
        wakeT += dt;
        if (wakeT > 1.5f) {
            wakeT = 0f; wakeSlice = (wakeSlice + 1) & 7;
            for (int i = wakeSlice; i < list.size(); i += 8) wake(list.get(i));
        }
        for (int i = 0; i < list.size(); i++) {
            Log l = list.get(i);
            if (l.delay > 0f || l.fixed || l.asleep) continue;
            stepLog(l, dt, terr);
        }
    }

    private void stepLog(Log l, float dt, Ground terr) {
        float prev = gref;
        gref = l.y - restOffset(l);                                      
        try { stepLog0(l, dt, terr); } finally { gref = prev; }
    }

    private void stepLog0(Log l, float dt, Ground terr) {
        
        float tY = terrainUnder(l, terr) + restOffset(l);
        float sy = supportOverLogs(l, tY, list, bottomOf(l) + 0.12f);
        boolean onLog = sy > tY + 0.02f;
        if (l.vy > 0f || l.y > sy + 0.004f) {
            if (!l.airborne && l.vy <= 0f && l.y - sy < 0.10f + 1.6f * Math.abs(l.rv) * dt) {   
                l.y = sy; l.vy = 0f;
            } else {
                l.vy -= G * dt;
                float ny = l.y + l.vy * dt;
                l.airborne = true;
                l.restT = 0f;
                if (l.vy <= 0f && ny <= sy) {
                    float imp = -l.vy;
                    l.y = sy;
                    if (imp > 4f) { l.vy = imp * 0.20f; hit(l, imp); }  
                    else { l.vy = 0f; l.airborne = false; }
                    l.rv *= 0.6f;
                } else l.y = ny;
                return;                                                  
            }
        } else if (l.y < sy - 0.004f) {
            l.y = Math.min(sy, l.y + 5f * dt);                           
            l.vy = 0f; l.airborne = false;
        } else { l.y = sy; l.vy = 0f; l.airborne = false; }

        
        if (l.upright || isPlank(l.kind)) { l.rv = 0f; rest(l, dt); return; }
        if (onLog) { l.rv = 0f; rest(l, dt); return; }                   
        float ux = (float) Math.cos(l.yaw), uz = -(float) Math.sin(l.yaw);
        float s = slopeAlong(l, ux, uz, terr);
        if (Math.abs(l.rv) < 0.03f && Math.abs(s) < 0.16f) { l.rv = 0f; rest(l, dt); return; }
        float sn = s / (float) Math.sqrt(1f + s * s);
        l.rv += -sn * 9.8f * 0.66f * dt;                                 
        float res = Math.min(Math.abs(l.rv), 0.8f * dt);                 
        l.rv -= Math.signum(l.rv) * res;
        l.rv *= Math.max(0f, 1f - 0.15f * dt);
        if (l.rv > 7f) l.rv = 7f; else if (l.rv < -7f) l.rv = -7f;
        wakeAbove(l);
        float dist = l.rv * dt;
        int n = Math.max(1, Math.min(4, (int) Math.ceil(Math.abs(dist) / 0.12f)));
        float sd = dist / n;
        boolean moved = true;
        for (int k = 0; k < n; k++) {
            if (!moveRoll(l, ux, uz, sd, terr)) { moved = false; break; }
            followGround(l, Math.abs(sd), terr);                          
        }
        if (!moved && Math.abs(l.rv) < 0.05f) rest(l, dt); else l.restT = 0f;   
    }

    

    private void followGround(Log l, float dist, Ground terr) {
        if (l.airborne) return;
        float prev = gref;
        gref = l.y - restOffset(l);
        float tY = terrainUnder(l, terr) + restOffset(l);
        float sy = supportOverLogs(l, tY, list, bottomOf(l) + 0.12f);
        gref = prev;
        float stick = 0.06f + 1.6f * dist;
        if (sy >= l.y) { if (sy - l.y <= 0.45f) l.y = sy; }                
        else if (l.y - sy <= stick) l.y = sy;                              
    }

    private void rest(Log l, float dt) {
        l.restT += dt;
        if (l.restT > 0.35f) l.asleep = true;
    }

    
    private float slopeAlong(Log l, float ux, float uz, Ground terr) {
        float ex = (float) Math.sin(l.yaw), ez = (float) Math.cos(l.yaw);
        float hh = l.len * 0.5f * 0.7f, d = l.rad * 0.8f;          
        float sum = 0f;
        for (int k = -1; k <= 1; k++) {
            float cx = l.x + ex * k * hh, cz = l.z + ez * k * hh;
            float hp = terr.at(World.wrapP(cx + ux * d), World.wrapP(cz + uz * d), gref);
            float hn = terr.at(World.wrapP(cx - ux * d), World.wrapP(cz - uz * d), gref);
            sum += hp - hn;
        }
        return sum / (3f * 2f * d);
    }

    
    private void wakeAbove(Log l) {
        float top = topOf(l);
        for (int i = 0, n = list.size(); i < n; i++) {
            Log o = list.get(i);
            if (o == l || !o.asleep || o.fixed) continue;
            if (bottomOf(o) < top - 0.06f || !near(l, o)) continue;
            wake(o);
        }
    }

    
    private boolean moveRoll(Log l, float ux, float uz, float d, Ground terr) {
        float sg = d >= 0f ? 1f : -1f;
        float ex = (float) Math.sin(l.yaw), ez = (float) Math.cos(l.yaw);
        float hh = l.len * 0.5f * 0.85f;
        float botY = l.y - l.rad * APO;
        float front = l.rad + 0.03f + Math.abs(d);
        for (int k = -1; k <= 1; k++) {                                   
            float fx = World.wrapP(l.x + ex * k * hh + ux * sg * front);
            float fz = World.wrapP(l.z + ez * k * hh + uz * sg * front);
            if (terr.at(fx, fz, gref) > botY + 0.28f) {
                if (Math.abs(l.rv) > 1.5f) hit(l, Math.abs(l.rv));
                l.rv = Math.abs(l.rv) > 1.2f ? -l.rv * 0.2f : 0f;
                return false;
            }
        }
        l.x = World.wrapP(l.x + ux * d);
        l.z = World.wrapP(l.z + uz * d);
        l.roll -= d / l.rad;                                              
        for (int i = 0, n = list.size(); i < n; i++) {
            Log o = list.get(i);
            if (o == l || o.delay > 0f || !near(l, o)) continue;
            if (vOverlap(l, o) <= SIDE_V) continue;                       
            if (!footprint(l, o, 1f)) continue;
            float nx = mtv[0], nz = mtv[1], dp = mtv[2];
            l.x = World.wrapP(l.x - nx * dp);                            
            l.z = World.wrapP(l.z - nz * dp);
            collideImpulse(l, o, nx, nz, ux, uz);
            return false;
        }
        return true;
    }

    
    private void collideImpulse(Log l, Log o, float nx, float nz, float ux, float uz) {
        boolean oMov = !o.fixed && !o.upright && !isPlank(o.kind);
        float oux = (float) Math.cos(o.yaw), ouz = -(float) Math.sin(o.yaw);
        float vlx = l.rv * ux, vlz = l.rv * uz;
        float vox = oMov ? o.rv * oux : 0f, voz = oMov ? o.rv * ouz : 0f;
        float vn = (vlx - vox) * nx + (vlz - voz) * nz;                   
        if (vn <= 0f) return;
        float j = (1f + 0.25f) * vn / (oMov ? 2f : 1f);
        float cl = nx * ux + nz * uz;                                     
        if (Math.abs(cl) > 0.2f) l.rv -= j * cl; else l.rv *= 0.6f;      
        if (oMov) {
            float co = nx * oux + nz * ouz;
            if (Math.abs(co) > 0.2f) { o.rv += j * co; wake(o); }
        }
        if (vn > 1.5f) hit(l, vn);
    }

    

    public void push(float px, float pz, float mvx, float mvz, float dt, float feetY) {
        float sp = (float) Math.sqrt(mvx * mvx + mvz * mvz) / Math.max(dt, 1e-3f);
        if (sp < 0.5f) return;
        float dx = mvx / (sp * dt), dz = mvz / (sp * dt);
        final float PR = 0.30f;
        for (int i = 0, n = list.size(); i < n; i++) {
            Log l = list.get(i);
            if (l.delay > 0f || l.fixed || l.upright || isPlank(l.kind)) continue;
            if (feetY > topOf(l) - 0.15f) continue;                       
            if (feetY + 1.7f < bottomOf(l)) continue;                     
            float rx = World.wrapD(px - l.x), rz = World.wrapD(pz - l.z);
            if (Math.abs(rx) > l.len * 0.5f + 1f || Math.abs(rz) > l.len * 0.5f + 1f) continue;
            float ex = (float) Math.sin(l.yaw), ez = (float) Math.cos(l.yaw);
            float lu = rx * ex + rz * ez, lv = -rx * ez + rz * ex;
            float qu = Math.max(-l.len * 0.5f, Math.min(l.len * 0.5f, lu));
            float qv = Math.max(-l.rad, Math.min(l.rad, lv));
            float du = lu - qu, dv = lv - qv;
            float dist = (float) Math.sqrt(du * du + dv * dv);
            if (dist > PR + 0.10f) continue;                              
            float nx, nz;                                                 
            if (dist > 1e-4f) { nx = -(du * ex + dv * (-ez)) / dist; nz = -(du * ez + dv * ex) / dist; }
            else { nx = dx; nz = dz; }
            float along = dx * nx + dz * nz;
            if (along < 0.3f) continue;                                   
            float ux = (float) Math.cos(l.yaw), uz = -(float) Math.sin(l.yaw);
            float c = nx * ux + nz * uz;                                  
            if (Math.abs(c) < 0.45f) continue;                            
            float target = c * sp * along * 0.9f;
            if (Math.abs(target) > Math.abs(l.rv) || target * l.rv < 0f)
                l.rv += (target - l.rv) * Math.min(1f, 8f * dt);
            wake(l);
        }
    }

    
    public static float axisDist(float cx, float cz, float yaw, float px, float pz) {
        return axisDist(cx, cz, yaw, RAD, LEN, px, pz);
    }
    public static float axisDist(float cx, float cz, float yaw, float rad, float len, float px, float pz) {
        float rx = World.wrapD(px - cx), rz = World.wrapD(pz - cz);
        float dx = (float) Math.sin(yaw), dz = (float) Math.cos(yaw);
        float a = rx * dx + rz * dz;
        float h = len * 0.5f;
        if (a > h) a = h; else if (a < -h) a = -h;
        float qx = rx - dx * a, qz = rz - dz * a;
        return (float) Math.sqrt(qx * qx + qz * qz);
    }
    
    public static float axisDist(Log l, float px, float pz) {
        if (l.upright) {
            float dx = World.wrapD(px - l.x), dz = World.wrapD(pz - l.z);
            return (float) Math.sqrt(dx * dx + dz * dz);
        }
        return axisDist(l.x, l.z, l.yaw, l.rad, l.len, px, pz);
    }

    
    public Log nearest(float x, float z, float maxD) {
        Log best = null;
        float bd = maxD * maxD;
        for (Log l : list) {
            if (l.delay > 0f) continue;
            float dx = World.wrapD(l.x - x), dz = World.wrapD(l.z - z);
            float d2 = dx * dx + dz * dz;
            if (d2 < bd) { bd = d2; best = l; }
        }
        return best;
    }

    
    
    public Log raycast(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
        return raycast(ox, oy, oz, dx, dy, dz, maxD, null);
    }
    public Log raycast(float ox, float oy, float oz, float dx, float dy, float dz, float maxD, Ground terr) {
        Log best = null;
        float bt = maxD;
        for (int i = 0, n = list.size(); i < n; i++) {
            Log l = list.get(i);
            if (l.delay > 0f) continue;
            float cx = World.wrapD(l.x - ox), cy = l.y - oy, cz = World.wrapD(l.z - oz);
            float reach = l.len * 0.5f + l.rad + maxD;
            if (Math.abs(cx) > reach || Math.abs(cz) > reach) continue;
            float t = rayCylinder(l, cx, cy, cz, dx, dy, dz);
            if (t >= 0f && t <= bt) { bt = t; best = l; }
        }
        if (best != null && terr != null) {
            for (float s = 0.3f; s < bt; s += 0.25f) {
                float x = ox + dx * s, y = oy + dy * s, z = oz + dz * s;
                if (terr.solidAt(World.wrapP(x), y, World.wrapP(z))) { best = null; bt = maxD; break; }   
            }
        }
        hitT = bt;
        return best;
    }

    
    private static float rayCylinder(Log l, float cx, float cy, float cz, float dx, float dy, float dz) {
        float ex, ey, ez;
        if (l.upright) { ex = 0f; ey = 1f; ez = 0f; }
        else { ex = (float) Math.sin(l.yaw); ey = 0f; ez = (float) Math.cos(l.yaw); }
        float R = l.rad + AIM_PAD, h = l.len * 0.5f + AIM_PAD * 0.5f;
        float wx = -cx, wy = -cy, wz = -cz;                                
        float de = dx * ex + dy * ey + dz * ez, we = wx * ex + wy * ey + wz * ez;
        float d1x = dx - de * ex, d1y = dy - de * ey, d1z = dz - de * ez;
        float w1x = wx - we * ex, w1y = wy - we * ey, w1z = wz - we * ez;
        float a = d1x * d1x + d1y * d1y + d1z * d1z;
        float b = d1x * w1x + d1y * w1y + d1z * w1z;
        float c = w1x * w1x + w1y * w1y + w1z * w1z - R * R;
        float best = Float.MAX_VALUE;
        if (a > 1e-8f) {
            float disc = b * b - a * c;
            if (disc >= 0f) {
                float t0 = (-b - (float) Math.sqrt(disc)) / a;
                if (t0 >= 0f) { if (Math.abs(we + t0 * de) <= h) best = t0; }
                else if (c < 0f && Math.abs(we) <= h) best = 0f;           
            }
        }
        if (Math.abs(de) > 1e-6f) {
            for (int s = -1; s <= 1; s += 2) {                             
                float t = (s * h - we) / de;
                if (t < 0f || t >= best) continue;
                float rx = w1x + t * d1x, ry = w1y + t * d1y, rz = w1z + t * d1z;
                if (rx * rx + ry * ry + rz * rz <= R * R) best = t;
            }
        }
        return best == Float.MAX_VALUE ? -1f : best;
    }

    
    


    public float surfaceAt(float px, float pz) { return surfaceAt(px, pz, Float.NaN); }

    

    public float surfaceAt(float px, float pz, float feetY) {
        boolean filt = !Float.isNaN(feetY);
        float best = -1f;
        for (int i = 0, n = list.size(); i < n; i++) {
            Log l = list.get(i);
            if (l.delay > 0f) continue;
            if (filt && (bottomOf(l) >= feetY + HEAD_H || topOf(l) > feetY + STEP_SURF)) continue;
            float h = ext(l);
            float rx = World.wrapD(px - l.x), rz = World.wrapD(pz - l.z);
            if (Math.abs(rx) > h + l.rad + 0.15f || Math.abs(rz) > h + l.rad + 0.15f) continue;
            float mg = (filt && isPlank(l.kind)) ? PLANK_PAD : 0.02f;
            float top;
            if (l.upright) {
                if (rx * rx + rz * rz > (l.rad + 0.02f) * (l.rad + 0.02f)) continue;
                top = l.y + l.len * 0.5f;
            } else {
                float ex = (float) Math.sin(l.yaw), ez = (float) Math.cos(l.yaw);
                float lu = rx * ex + rz * ez, lv = Math.abs(-rx * ez + rz * ex);
                if (Math.abs(lu) > h + mg || lv > l.rad + mg) continue;
                if (isPlank(l.kind)) top = l.y;
                else {
                    float k = Math.min(1f, lv / l.rad);
                    top = l.y + l.rad * APO * (float) Math.sqrt(1f - k * k);
                }
            }
            if (top > best) best = top;
        }
        return best;
    }

    

    public boolean solidAt(float px, float py, float pz) { return solidTopAt(px, py, pz) >= 0f; }

    
    public float solidTopAt(float px, float py, float pz) {
        float res = -1f;
        for (int i = 0, n = list.size(); i < n; i++) {
            Log l = list.get(i);
            if (l.delay > 0f) continue;
            float h = ext(l);
            float rx = World.wrapD(px - l.x), rz = World.wrapD(pz - l.z);
            if (Math.abs(rx) > h + l.rad + 0.1f || Math.abs(rz) > h + l.rad + 0.1f) continue;
            float top;
            if (l.upright) {
                if (rx * rx + rz * rz > (l.rad + 0.02f) * (l.rad + 0.02f)) continue;
                top = l.y + l.len * 0.5f;
            } else {
                float ex = (float) Math.sin(l.yaw), ez = (float) Math.cos(l.yaw);
                float lu = rx * ex + rz * ez, lv = Math.abs(-rx * ez + rz * ex);
                if (Math.abs(lu) > h + 0.02f || lv > l.rad + 0.02f) continue;
                if (isPlank(l.kind)) top = l.y;
                else { float k = Math.min(1f, lv / l.rad); top = l.y + l.rad * APO * (float) Math.sqrt(1f - k * k); }
            }
            if (py <= top && py >= bottomOf(l) && top > res) res = top;
        }
        return res;
    }

    
    public float solidBotAt(float px, float py, float pz) {
        float bestTop = -1f, bot = -1e9f;
        for (int i = 0, n = list.size(); i < n; i++) {
            Log l = list.get(i);
            if (l.delay > 0f) continue;
            float h = ext(l);
            if (Math.abs(World.wrapD(px - l.x)) > h + l.rad + 0.1f || Math.abs(World.wrapD(pz - l.z)) > h + l.rad + 0.1f) continue;
            if (!profile(l, px, pz)) continue;
            if (py <= pt && py >= pb && pt > bestTop) { bestTop = pt; bot = pb; }
        }
        return bot;
    }

    

    public boolean obstructedAt(float px, float pz, float y0, float y1) {
        for (int i = 0, n = list.size(); i < n; i++) {
            Log l = list.get(i);
            if (l.delay > 0f) continue;
            float h = ext(l);
            float rx = World.wrapD(px - l.x), rz = World.wrapD(pz - l.z);
            if (Math.abs(rx) > h + l.rad + 0.1f || Math.abs(rz) > h + l.rad + 0.1f) continue;
            float top;
            if (l.upright) {
                if (rx * rx + rz * rz > (l.rad + 0.02f) * (l.rad + 0.02f)) continue;
                top = l.y + l.len * 0.5f;
            } else {
                float ex = (float) Math.sin(l.yaw), ez = (float) Math.cos(l.yaw);
                float lu = rx * ex + rz * ez, lv = Math.abs(-rx * ez + rz * ex);
                if (Math.abs(lu) > h + 0.02f || lv > l.rad + 0.02f) continue;
                if (isPlank(l.kind)) top = l.y;
                else { float k = Math.min(1f, lv / l.rad); top = l.y + l.rad * APO * (float) Math.sqrt(1f - k * k); }
            }
            if (top > y0 + 0.3f && bottomOf(l) < y1) return true;
        }
        return false;
    }

    

    public float flatFloorBelow(float px, float pz, float maxY) {
        float best = -1f;
        for (int i = 0, n = list.size(); i < n; i++) {
            Log l = list.get(i);
            if (l.delay > 0f || l.upright || !isPlank(l.kind) || l.y > maxY + 0.05f) continue;
            float h = ext(l);
            float rx = World.wrapD(px - l.x), rz = World.wrapD(pz - l.z);
            if (Math.abs(rx) > h + l.rad + 0.1f || Math.abs(rz) > h + l.rad + 0.1f) continue;
            float ex = (float) Math.sin(l.yaw), ez = (float) Math.cos(l.yaw);
            float lu = rx * ex + rz * ez, lv = Math.abs(-rx * ez + rz * ex);
            if (Math.abs(lu) <= h + 0.02f && lv <= l.rad + 0.02f && l.y > best) best = l.y;
        }
        return best;
    }

    
    public boolean flatTopAt(float px, float pz, float level) {
        for (int i = 0, n = list.size(); i < n; i++) {
            Log l = list.get(i);
            if (l.delay > 0f || l.upright || !isPlank(l.kind)) continue;
            if (Math.abs(l.y - level) > 0.08f) continue;
            float h = ext(l);
            float rx = World.wrapD(px - l.x), rz = World.wrapD(pz - l.z);
            if (Math.abs(rx) > h + l.rad + 0.1f || Math.abs(rz) > h + l.rad + 0.1f) continue;
            float ex = (float) Math.sin(l.yaw), ez = (float) Math.cos(l.yaw);
            float lu = rx * ex + rz * ez, lv = Math.abs(-rx * ez + rz * ex);
            if (Math.abs(lu) <= h + 0.02f && lv <= l.rad + 0.02f) return true;
        }
        return false;
    }

    


    public float ceilingAt(float px, float pz, float headOld, float headNew) {
        float best = Float.POSITIVE_INFINITY;
        for (int i = 0, n = list.size(); i < n; i++) {
            Log l = list.get(i);
            if (l.delay > 0f) continue;
            float h = ext(l);
            float rx = World.wrapD(px - l.x), rz = World.wrapD(pz - l.z);
            if (Math.abs(rx) > h + l.rad + 0.1f || Math.abs(rz) > h + l.rad + 0.1f) continue;
            float b;
            if (l.upright) {
                if (rx * rx + rz * rz > (l.rad + 0.02f) * (l.rad + 0.02f)) continue;
                b = l.y - l.len * 0.5f;
            } else {
                float ex = (float) Math.sin(l.yaw), ez = (float) Math.cos(l.yaw);
                float lu = rx * ex + rz * ez, lv = Math.abs(-rx * ez + rz * ex);
                if (Math.abs(lu) > h + 0.02f || lv > l.rad + 0.02f) continue;
                float k = Math.min(1f, lv / l.rad);
                float depth = (isPlank(l.kind) ? l.rad : l.rad * APO) * (float) Math.sqrt(1f - k * k);
                b = l.y - depth;
            }
            if (b >= headOld - 0.02f && b <= headNew && b < best) best = b;
        }
        return best;
    }

    


    public float blockAt(float px, float pz) { return blockAt(px, pz, Float.NaN); }

    
    public float blockAt(float px, float pz, float feetY) {
        boolean filt = !Float.isNaN(feetY);
        float best = -1f;
        for (int i = 0, n = list.size(); i < n; i++) {
            Log l = list.get(i);
            if (l.delay > 0f) continue;
            if (filt && bottomOf(l) >= feetY + HEAD_H) continue;
            float h = ext(l);
            float rx = World.wrapD(px - l.x), rz = World.wrapD(pz - l.z);
            if (Math.abs(rx) > h + l.rad + WALK_PAD + 0.05f || Math.abs(rz) > h + l.rad + WALK_PAD + 0.05f) continue;
            if (l.upright) {
                float rr = l.rad + WALK_PAD;
                if (rx * rx + rz * rz > rr * rr) continue;
            } else {
                float ex = (float) Math.sin(l.yaw), ez = (float) Math.cos(l.yaw);
                float lu = Math.abs(rx * ex + rz * ez), lv = Math.abs(-rx * ez + rz * ex);
                if (lu > h + WALK_PAD || lv > l.rad + WALK_PAD) continue;
            }
            float top = topOf(l);
            if (top > best) best = top;
        }
        return best;
    }

    
    private final ArrayList<Log> pcs = new ArrayList<Log>(24);
    private float pt, pb;                                     

    

    private boolean profile(Log l, float px, float pz) {
        float rx = World.wrapD(px - l.x), rz = World.wrapD(pz - l.z);
        if (l.upright) {
            if (rx * rx + rz * rz > l.rad * l.rad) return false;
            pt = l.y + l.len * 0.5f; pb = l.y - l.len * 0.5f;
            return true;
        }
        float ex = (float) Math.sin(l.yaw), ez = (float) Math.cos(l.yaw);
        float lu = Math.abs(rx * ex + rz * ez), lv = Math.abs(-rx * ez + rz * ex);
        if (lu > l.len * 0.5f || lv > l.rad) return false;
        float k = lv / l.rad;
        float sq = (float) Math.sqrt(Math.max(0f, 1f - k * k));
        if (isPlank(l.kind)) { pt = l.y; pb = l.y - l.rad * sq; }
        else { float a = l.rad * APO * sq; pt = l.y + a; pb = l.y - a; }
        return true;
    }

    @Override public void gather(float x, float z, float r) {
        pcs.clear();
        for (int i = 0, n = list.size(); i < n; i++) {
            Log l = list.get(i);
            if (l.delay > 0f) continue;
            float h = ext(l) + l.rad + r;
            if (Math.abs(World.wrapD(l.x - x)) > h || Math.abs(World.wrapD(l.z - z)) > h) continue;
            pcs.add(l);
        }
    }

    @Override public float supportTop(float px, float pz, float feet, float tol, float headY) {
        float best = -1f;
        for (int i = 0, n = pcs.size(); i < n; i++) {
            if (!profile(pcs.get(i), px, pz) || pb >= headY) continue;
            if (pt <= feet + tol && pt > best) best = pt;
        }
        return best;
    }

    @Override public float blockExcess(float px, float pz, float r, float feet, float tol, float headY) {
        float best = 0f;
        for (int i = 0, n = pcs.size(); i < n; i++) {
            Log l = pcs.get(i);
            float rx = World.wrapD(px - l.x), rz = World.wrapD(pz - l.z);
            float top, bot, depth;
            if (l.upright) {
                float rr = r + l.rad, d2 = rx * rx + rz * rz;
                if (d2 >= rr * rr) continue;
                top = l.y + l.len * 0.5f; bot = l.y - l.len * 0.5f;
                depth = rr - (float) Math.sqrt(d2);
            } else {
                float ex = (float) Math.sin(l.yaw), ez = (float) Math.cos(l.yaw);
                float cu = rx * ex + rz * ez, cv = -rx * ez + rz * ex;          
                float du = Math.max(0f, Math.abs(cu) - l.len * 0.5f);
                if (du >= r) continue;
                float w = (float) Math.sqrt(r * r - du * du);
                float vlo = Math.max(cv - w, -l.rad), vhi = Math.min(cv + w, l.rad);
                if (vlo >= vhi - 1e-4f) continue;                                
                float dv = Math.max(0f, Math.abs(cv) - l.rad);
                depth = r - (float) Math.sqrt(du * du + dv * dv);                 
                float lv = (vlo <= 0f && vhi >= 0f) ? 0f : Math.min(Math.abs(vlo), Math.abs(vhi));   
                float k = lv / l.rad, sq = (float) Math.sqrt(Math.max(0f, 1f - k * k));
                if (isPlank(l.kind)) { top = l.y; bot = l.y - l.rad * sq; }
                else { float a2 = l.rad * APO * sq; top = l.y + a2; bot = l.y - a2; }
            }
            if (bot >= headY) continue;
            float e = top - feet - tol;
            if (e <= 0f) continue;
            e += Math.max(depth, 0f);                                              
            if (e > best) best = e;
        }
        return best;
    }

    
    private float ox, oy, oz;

    
    public void build(float px, float py, float pz, boolean ghostOn, float gx, float gy, float gz, float gyaw,
                      boolean gValid, float time) {
        build(px, py, pz, ghostOn, gx, gy, gz, gyaw, RAD, LEN, false, gValid, time);
    }
    public void build(float px, float py, float pz, boolean ghostOn, float gx, float gy, float gz, float gyaw,
                      float grad, float glen, boolean gupright, boolean gValid, float time) {
        build(px, py, pz, ghostOn, gx, gy, gz, gyaw, grad, glen, gupright, false, gValid, time);
    }
    public void build(float px, float py, float pz, boolean ghostOn, float gx, float gy, float gz, float gyaw,
                      float grad, float glen, boolean gupright, boolean gsemi, boolean gValid, float time) {
        mb.clear();
        ox = px; oy = py; oz = pz;
        
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0, n = list.size(); i < n; i++) {
                Log l = list.get(i);
                if (l.delay > 0f) continue;
                float dx = World.wrapD(l.x - px), dz = World.wrapD(l.z - pz);
                float d2 = dx * dx + dz * dz;
                if (d2 > DRAW_DIST * DRAW_DIST) continue;
                boolean isNear = d2 <= DRAW_NEAR * DRAW_NEAR;
                if (isNear != (pass == 0)) continue;
                drawLog(l.x, l.y, l.z, l.yaw, l.upright, l.rad, l.len, l.seed, false, 0f, 0f, 0f, isPlank(l.kind), l.roll);
            }
        }
        if (ghostOn) {
            float p = 0.5f + 0.5f * (float) Math.sin(time * 5f);
            float cr = gValid ? 0.35f + 0.15f * p : 1.0f, cg = gValid ? 0.90f : 0.25f + 0.1f * p, cb = gValid ? 1.0f : 0.25f;
            drawLog(gx, gy, gz, gyaw, gupright, grad, glen, 1, true, cr, cg, cb, gsemi, 0f);
        }
    }

    private void drawLog(float x, float y, float z, float yaw, boolean upright, float rad, float len,
                         int seed, boolean ghost, float gr, float gg, float gb, boolean semi, float roll) {
        float cx = World.wrapD(x - ox), cy = y - oy, cz = World.wrapD(z - oz);
        LogFull.draw(mb, cx, cy, cz, yaw, upright, rad, len, seed, ghost, gr, gg, gb, semi, roll);
    }

    


    public void buildCutMark(MeshBuf mb, Log l, float wx, float wy, float wz, boolean longitudinal, float time) {
        float hx = World.wrapD(wx - ox);
        float hy = wy - oy;
        float hz = World.wrapD(wz - oz);
        float ex, ey, ez;
        if (l.upright) { ex = 0f; ey = 1f; ez = 0f; }
        else { ex = (float) Math.sin(l.yaw); ey = 0f; ez = (float) Math.cos(l.yaw); }
        float nx, ny, nz;
        if (longitudinal) {
            nx = -ez; ny = 0f; nz = ex;         
        } else {
            nx = ex; ny = ey; nz = ez;          
        }
        float pulse = 0.6f + 0.4f * (float) Math.sin(time * 9f);
        ring(mb, hx, hy, hz, nx, ny, nz, l.rad + 0.015f, 1f, 0.85f * pulse, 0.25f);
        ring(mb, hx, hy, hz, nx, ny, nz, l.rad + 0.055f, 1f, 0.45f * pulse, 0.10f);
    }

    private static void ring(MeshBuf mb, float cx, float cy, float cz,
                             float nx, float ny, float nz, float rad,
                             float cr, float cg, float cb) {
        float ax, ay, az;
        if (Math.abs(ny) < 0.9f) { ax = 0f; ay = 1f; az = 0f; }
        else { ax = 1f; ay = 0f; az = 0f; }
        float ux = ny * az - nz * ay;
        float uy = nz * ax - nx * az;
        float uz = nx * ay - ny * ax;
        float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        if (ul < 1e-5f) return;
        ux /= ul; uy /= ul; uz /= ul;
        float vx = ny * uz - nz * uy;
        float vy = nz * ux - nx * uz;
        float vz = nx * uy - ny * ux;
        final int SEG = 14;
        float r0 = rad, r1 = rad + 0.035f;
        for (int i = 0; i < SEG; i++) {
            float a0 = 6.2831853f * i / SEG, a1 = 6.2831853f * (i + 1) / SEG;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            mb.quad(cx + (ux * c0 + vx * s0) * r0, cy + (uy * c0 + vy * s0) * r0, cz + (uz * c0 + vz * s0) * r0,
                    cx + (ux * c0 + vx * s0) * r1, cy + (uy * c0 + vy * s0) * r1, cz + (uz * c0 + vz * s0) * r1,
                    cx + (ux * c1 + vx * s1) * r1, cy + (uy * c1 + vy * s1) * r1, cz + (uz * c1 + vz * s1) * r1,
                    cx + (ux * c1 + vx * s1) * r0, cy + (uy * c1 + vy * s1) * r0, cz + (uz * c1 + vz * s1) * r0,
                    nx, ny, nz, cr, cg, cb, true);
        }
    }
}
