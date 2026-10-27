package com.lexus.umbratum.models.player;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.mundo.World;


public final class PlayerBody {
    public static final float R = 0.30f, H = 1.8f, EYE = 1.7f;
    public static final float STEP = 0.6f;            
    public static final float STEP_LOG = 0.30f;       
    public static final float AIR_TERR = 0.16f;       
    public static final float AIR_LOG = 0.05f;
    public static final float SUB = 0.10f;            
    public static final float SNAP_DOWN = 0.30f;      
    public static final float JUMP_H = 2.1f, JUMP_V = 9.0f;
    public static final float GRAV = JUMP_V * JUMP_V / (2f * JUMP_H);
    public static final float TERMINAL = 78f;
    public static final float WORLD = World.WORLD_XZ;

    
    public interface Solids {
        
        void gather(float x, float z, float r);
        

        float supportTop(float px, float pz, float feet, float tol, float headY);
        


        float blockExcess(float px, float pz, float r, float feet, float tol, float headY);
        
        float ceilingAt(float px, float pz, float headOld, float headNew);
    }

    
    public static final int N = 19;
    public static final float[] SX = new float[N], SZ = new float[N], SD = new float[N];
    static {
        int n = 1;                                              
        for (int k = 0; k < 6; k++) {                           
            double a = Math.toRadians(30 + 60 * k);
            float d = R * 0.5f;
            SX[n] = (float) Math.sin(a) * d; SZ[n] = (float) Math.cos(a) * d;
            SD[n] = R - (float) Math.sqrt(R * R - d * d);
            n++;
        }
        for (int k = 0; k < 12; k++) {                          
            double a = Math.toRadians(30 * k);
            SX[n] = (float) Math.sin(a) * R; SZ[n] = (float) Math.cos(a) * R;
            SD[n] = R;
            n++;
        }
    }

    
    public final World world;
    public final Solids solids;
    public float x, z, feet, vy, hvx, hvz;
    public boolean grounded;

    public PlayerBody(World world, Solids solids) { this.world = world; this.solids = solids; }

    private static float wrapW(float v) { float r = v % WORLD; return r < 0 ? r + WORLD : r; }

    
    

    public static float terrainSurface(World w, float px, float pz, float feetY) {
        int ix = (int) Math.floor(px), iz = (int) Math.floor(pz);
        float fx = px - ix, fz = pz - iz;
        int wx = ix & World.WORLD_MASK, wz = iz & World.WORLD_MASK;
        int maxY = Float.isNaN(feetY) || Float.isInfinite(feetY) ? 255 : (int) Math.floor(feetY + STEP + 0.02f);
        int h = w.topSolidBelow(wx, wz, maxY);
        int b = w.blockAt(wx, h, wz);
        if (World.isRamp(b)) {
            int mask = b - World.RAMP_BASE;
            if (fx < 0) fx = 0; if (fx > 1) fx = 1;
            if (fz < 0) fz = 0; if (fz > 1) fz = 1;
            float yA = (mask & 1) != 0 ? 1 : 0, yD = (mask & 2) != 0 ? 1 : 0;
            float yB = (mask & 4) != 0 ? 1 : 0, yC = (mask & 8) != 0 ? 1 : 0;
            float y;
            if (yA + yC <= yB + yD) {
                if (fx <= fz) y = (1 - fz) * yA + (fz - fx) * yB + fx * yC;       
                else          y = (1 - fx) * yA + fz * yC + (fx - fz) * yD;       
            } else {
                if (fx + fz <= 1) y = (1 - fx - fz) * yA + fz * yB + fx * yD;     
                else              y = (1 - fx) * yB + (fx + fz - 1) * yC + (1 - fz) * yD; 
            }
            return h + y;
        }
        return h + 1;
    }

    

    public static float propSurface(World w, float px, float pz, float feetY) {
        float p = w.propSurface(px, pz);
        if (p < 0f || Float.isNaN(feetY)) return p;
        int natTop = w.height((int) Math.floor(px), (int) Math.floor(pz)) + 1;
        return feetY >= natTop - 1.5f ? p : -1f;
    }

    

    public static boolean bodyFits(World w, float px, float pz, float feetY, float headY) {
        int y0 = (int) Math.floor(feetY + STEP + 0.02f), y1 = (int) Math.floor(headY);
        int xa = (int) Math.floor(px - R), xb = (int) Math.floor(px + R);
        int za = (int) Math.floor(pz - R), zb = (int) Math.floor(pz + R);
        for (int wx = xa; wx <= xb; wx++)
            for (int wz = za; wz <= zb; wz++) {
                float cx = Math.max(wx, Math.min(px, wx + 1)), cz = Math.max(wz, Math.min(pz, wz + 1));
                float dx = px - cx, dz = pz - cz;
                if (dx * dx + dz * dz > R * R) continue;
                int mx = wx & World.WORLD_MASK, mz = wz & World.WORLD_MASK;
                for (int y = y0; y <= y1; y++) {
                    int b = w.blockAt(mx, y, mz);
                    if (b != 0 && !World.isRamp(b)) return false;
                }
            }
        return true;
    }

    
    public static float blockCeiling(World w, float px, float pz, float headOld, float headNew) {
        float best = Float.POSITIVE_INFINITY;
        int ya = (int) Math.floor(headOld), yb = (int) Math.floor(headNew);
        for (int i = 0; i < 9; i++) {
            float dx = 0f, dz = 0f;
            if (i > 0) { double a = Math.toRadians(45 * (i - 1)); dx = (float) Math.sin(a) * R; dz = (float) Math.cos(a) * R; }
            int wx = (int) Math.floor(px + dx) & World.WORLD_MASK, wz = (int) Math.floor(pz + dz) & World.WORLD_MASK;
            for (int y = ya; y <= yb; y++) {
                if (y < headOld - 0.0005f) continue;
                int b = w.blockAt(wx, y, wz);
                if (b != 0 && !World.isRamp(b)) { if (y < best) best = y; break; }
            }
        }
        return best;
    }

    
    private float evViol, evSup;

    

    private void eval(float px, float pz, float f, boolean g) {
        final float tolT = g ? STEP - R : AIR_TERR;
        final float tolL = g ? STEP_LOG : AIR_LOG;
        final float tolP = g ? STEP : 0.05f;
        final float head = f + H;
        float viol = 0f, sup = -1e9f;
        float p = propSurface(world, wrapW(px), wrapW(pz), f);
        if (p >= 0f) {
            if (p - f > tolP) viol = Math.max(viol, p - f - tolP); else if (p > sup) sup = p;
        }
        solids.gather(px, pz, R + 0.05f);
        for (int k = 0; k < N; k++) {
            float sx = wrapW(px + SX[k]), sz = wrapW(pz + SZ[k]), d = SD[k];
            float t = terrainSurface(world, sx, sz, f);
            float r = t - d - f;
            if (r > tolT) viol = Math.max(viol, r - tolT); else if (t - d > sup) sup = t - d;
            float lt = solids.supportTop(sx, sz, f, tolL, head);
            if (lt >= 0f && lt - d > sup) sup = lt - d;
        }
        float ex = solids.blockExcess(px, pz, R, f, tolL, head);
        if (ex > viol) viol = ex;
        if (!bodyFits(world, px, pz, f, head)) viol = Math.max(viol, 1f);
        evViol = viol; evSup = sup;
    }

    
    public float supportAt(float px, float pz, float f) { eval(px, pz, f, true); return evSup; }

    
    
    private static final float[] ANG_C, ANG_S;
    static {
        float[] deg = {15f, -15f, 30f, -30f, 45f, -45f, 60f, -60f, 72f, -72f, 82f, -82f, 88f, -88f};
        ANG_C = new float[deg.length]; ANG_S = new float[deg.length];
        for (int i = 0; i < deg.length; i++) { double a = Math.toRadians(deg[i]); ANG_C[i] = (float) Math.cos(a); ANG_S[i] = (float) Math.sin(a); }
    }

    private float curViol;
    private boolean curKnown;

    private float currentViol() {
        if (!curKnown) { eval(x, z, feet, grounded); curViol = evViol; curKnown = true; }
        return curViol;
    }

    
    private boolean tryStep(float dx, float dz) {
        if (dx == 0f && dz == 0f) return false;
        if (accept(dx, dz)) return true;
        {   
            float f = 0.5f; boolean any = false;
            for (int k = 0; k < 5; k++, f *= 0.5f) if (accept(dx * f, dz * f)) { any = true; break; }
            if (any) return true;
        }
        if (dx != 0f && dz != 0f) {                               
            boolean xFirst = Math.abs(dx) >= Math.abs(dz);
            if (xFirst ? (accept(dx, 0f) || accept(0f, dz)) : (accept(0f, dz) || accept(dx, 0f))) return true;
        }
        for (int i = 0; i < ANG_C.length; i++) {                  
            float rx = (dx * ANG_C[i] - dz * ANG_S[i]) * ANG_C[i];
            float rz = (dx * ANG_S[i] + dz * ANG_C[i]) * ANG_C[i];
            if (accept(rx, rz)) return true;
        }
        return false;
    }

    private boolean accept(float dx, float dz) {
        float nx = x + dx, nz = z + dz;
        eval(nx, nz, feet, grounded);
        if (evViol > 1e-5f) {
            if (evViol > currentViol() + 1e-5f) return false;     
            if (curViol <= 1e-5f) return false;
        }
        float v = evViol, sup = evSup;
        float nf = feet;
        if (grounded && sup > -1e8f) {
            if (sup >= feet) nf = sup;
            else if (feet - sup <= SNAP_DOWN) nf = sup;
        }
        if (nf > feet + 1e-5f) {                                  
            eval(nx, nz, nf, grounded);
            if (evViol > 1e-5f && evViol > v + 1e-5f) return false;
        }
        x = nx; z = nz; feet = nf;
        if (grounded && sup > -1e8f && feet - sup > SNAP_DOWN && nf == feet) grounded = false; 
        curKnown = false;
        return true;
    }

    

    public void walk(float dt, float mvx, float mvz) {
        curKnown = false;
        float m = Math.max(Math.abs(mvx), Math.abs(mvz));
        int n = Math.max(1, (int) Math.ceil(m / SUB));
        float sx = mvx / n, sz = mvz / n;
        for (int i = 0; i < n; i++) {
            if (!tryStep(sx, sz)) break;
        }
    }

    
    
    public void unstick() {
        eval(x, z, feet, true);
        if (evViol <= 0.05f) return;
        for (float up = 0.1f; up <= 1.5f; up += 0.1f) {
            eval(x, z, feet + up, true);
            if (evViol <= 1e-5f) { feet += up; vy = Math.max(vy, 0f); grounded = false; return; }
        }
    }

    
    public boolean jump() {
        eval(x, z, feet, true);
        float sup = evSup;
        if ((grounded || feet - sup < 0.1f) && vy < 1f) { vy = JUMP_V; grounded = false; return true; }
        return false;
    }

    
    public void fall(float dt) {
        if (grounded) {
            eval(x, z, feet, true);
            if (evSup > -1e8f && feet - evSup <= SNAP_DOWN + 0.02f && vy <= 0f) {
                feet = evSup; vy = 0f; return;
            }
            grounded = false;
        }
        float vyPrev = vy;
        vy -= GRAV * dt;
        if (vy < -TERMINAL) vy = -TERMINAL;
        float ny = feet + 0.5f * (vyPrev + vy) * dt;
        eval(x, z, feet, false);
        float sup = evSup;
        if (vy <= 0f && sup > -1e8f && ny <= sup) { feet = sup; vy = 0f; grounded = true; return; }
        if (vy > 0f) {
            float ceil = Float.POSITIVE_INFINITY;
            float hOld = feet + EYE + 0.1f, hNew = ny + EYE + 0.1f;
            solids.gather(x, z, R + 0.05f);
            for (int ci = 0; ci < 9; ci++) {
                float cdx = 0f, cdz = 0f;
                if (ci > 0) { double ca = Math.toRadians(45 * (ci - 1)); cdx = (float) Math.sin(ca) * R; cdz = (float) Math.cos(ca) * R; }
                float c = solids.ceilingAt(wrapW(x + cdx), wrapW(z + cdz), hOld, hNew);
                if (c < ceil) ceil = c;
            }
            float bc = blockCeiling(world, x, z, hOld, hNew);
            if (bc < ceil) ceil = bc;
            if (ceil < Float.POSITIVE_INFINITY) { ny = ceil - 0.1f - EYE - 0.001f; vy = 0f; }
            if (sup > -1e8f && ny < sup) ny = sup;
        }
        feet = ny;
    }
}
