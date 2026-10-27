package com.lexus.umbratum.models.effects;
import com.lexus.umbratum.logica.mundo.Ground;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;

import java.util.ArrayList;
import java.util.Random;
import com.lexus.umbratum.models.sky.Clouds;


public class Wind {
    public static final int MAX_STREAKS = 3;
    public static final int PTS = 44;                 
    public static final int MAX_LEAVES = 36;
    public static final int MAX_VERTS = 30000;

    private static final float TWO_PI = 6.2831853f;

    
    public float intensity = 0.30f;     
    public float dirX = 1f, dirZ = 0f;
    
    public boolean forced = false;
    public float forcedDirX = 1f, forcedDirZ = 0f, forcedIntensity = 0.3f;
    public float phase = 0f;            
    public double cloudX = 0.0, cloudZ = 0.0;   

    
    private float ang = 0f, targetAng = 0f;     
    private float base = 0.30f, targetBase = 0.30f;
    private float changeT = 8f;
    private float gustWait = 12f, gustAge = -1f, gustDur = 5f, gustAmp = 0.4f;

    
    public static class S {
        public float x, y, z;
        public float age, dur;
        public float len, amp, curlR;
    }
    public final ArrayList<S> list = new ArrayList<S>();
    private float spawnT = 2f;

    
    private static class L {
        float x, y, z, age, life, spin, spinRate, size, seed, r, g, b;
    }
    private final ArrayList<L> leaves = new ArrayList<L>();

    public final MeshBuf mb = new MeshBuf(MAX_VERTS);
    private final Random rng = new Random();

    
    private final float[] PX = new float[PTS], PY = new float[PTS], PZ = new float[PTS];

    
    public float gust = 0f;

    public void update(float dt, float px, float py, float pz, float viewX, float viewZ, Ground g) {
        if (dt <= 0f) return;
        if (dt > 0.1f) dt = 0.1f;
        if (forced) {
            dirX = forcedDirX; dirZ = forcedDirZ; intensity = forcedIntensity;
            targetAng = (float) Math.atan2(dirZ, dirX);
            ang = targetAng;
            targetBase = intensity;
            base = intensity;
            gust = 0f; gustAge = -1f; gustWait = 20f;
            phase += dt * (1.3f + 3.2f * intensity);
            if (phase > TWO_PI) phase -= TWO_PI;
            float cloudSpeed = Clouds.SCROLL * (0.5f + 1.0f * intensity);
            cloudX += dirX * cloudSpeed * dt;
            cloudZ += dirZ * cloudSpeed * dt;
            updateStreaks(dt, px, py, pz, viewX, viewZ, g);
            updateLeaves(dt, px, pz, g);
            return;
        }

        
        changeT -= dt;
        if (changeT <= 0f) {
            changeT = 12f + rng.nextFloat() * 18f;
            targetAng += (rng.nextFloat() - 0.5f) * 1.2f;               
            float r = rng.nextFloat();
            if (r < 0.30f)      targetBase = 0.02f + rng.nextFloat() * 0.18f;   
            else if (r < 0.85f) targetBase = 0.20f + rng.nextFloat() * 0.35f;   
            else                targetBase = 0.55f + rng.nextFloat() * 0.30f;   
        }
        ang  += (targetAng  - ang)  * (1f - (float) Math.exp(-dt * 0.12f));    
        base += (targetBase - base) * (1f - (float) Math.exp(-dt * 0.25f));
        if (Math.abs(ang) > 12.566f) { ang -= TWO_PI; targetAng -= TWO_PI; }   

        
        gust = 0f;
        if (gustAge < 0f) {
            gustWait -= dt;
            if (gustWait <= 0f) { gustAge = 0f; gustDur = 3.5f + rng.nextFloat() * 5f; gustAmp = 0.25f + rng.nextFloat() * 0.35f; }
        } else {
            gustAge += dt;
            float u = gustAge / gustDur;
            if (u >= 1f) { gustAge = -1f; gustWait = 20f + rng.nextFloat() * 40f; }
            else { float s = (float) Math.sin(Math.PI * u); gust = gustAmp * s * s; }
        }
        float tgt = Math.max(0f, Math.min(1f, base + gust));
        intensity += (tgt - intensity) * (1f - (float) Math.exp(-dt * 2.5f));

        dirX = (float) Math.cos(ang);
        dirZ = (float) Math.sin(ang);

        
        phase += dt * (1.3f + 3.2f * intensity);
        if (phase > TWO_PI) phase -= TWO_PI;

        
        float cloudSpeed = Clouds.SCROLL * (0.5f + 1.0f * intensity);
        cloudX += dirX * cloudSpeed * dt;
        cloudZ += dirZ * cloudSpeed * dt;

        updateStreaks(dt, px, py, pz, viewX, viewZ, g);
        updateLeaves(dt, px, pz, g);
    }

    
    private void updateStreaks(float dt, float px, float py, float pz, float viewX, float viewZ, Ground g) {
        int maxS = intensity < 0.12f ? 0 : 1 + (int) (intensity * 2.5f);   
        if (maxS > MAX_STREAKS) maxS = MAX_STREAKS;

        spawnT -= dt;
        if (spawnT <= 0f) {
            spawnT = (5.5f + (1.8f - 5.5f) * intensity) * (0.7f + 0.6f * rng.nextFloat());
            if (list.size() < maxS) {
                S st = new S();
                float a0;
                float vl = (float) Math.sqrt(viewX * viewX + viewZ * viewZ);
                if (vl > 0.05f) a0 = (float) Math.atan2(viewZ, viewX) + (rng.nextFloat() - 0.5f) * 1.6f;   
                else            a0 = rng.nextFloat() * TWO_PI;
                float r = 7f + rng.nextFloat() * 10f;
                st.x = World.wrapP(px + (float) Math.cos(a0) * r);
                st.z = World.wrapP(pz + (float) Math.sin(a0) * r);
                float ground = g.at(st.x, st.z);
                float y = Math.max(ground + 2f, py + rng.nextFloat() * 3f - 0.5f);
                st.y = Math.min(y, py + 5f);
                st.len = 4.0f + rng.nextFloat() * 2.5f;
                st.amp = 0.30f + rng.nextFloat() * 0.25f;
                st.curlR = 0.50f + rng.nextFloat() * 0.25f;
                st.dur = 2.6f + rng.nextFloat() * 0.8f;
                list.add(st);
            }
        }
        float sp = 1.5f + 3.0f * intensity;
        for (int i = list.size() - 1; i >= 0; i--) {
            S st = list.get(i);
            st.age += dt;
            if (st.age >= st.dur || intensity < 0.06f && st.age > 0.5f) { list.remove(i); continue; }
            st.x = World.wrapP(st.x + dirX * sp * dt);
            st.z = World.wrapP(st.z + dirZ * sp * dt);
            float dx = World.wrapD(st.x - px), dz = World.wrapD(st.z - pz);
            if (dx * dx + dz * dz > 34f * 34f) list.remove(i);
        }
    }

    
    private void updateLeaves(float dt, float px, float pz, Ground g) {
        
        float k = (intensity - 0.55f) / 0.45f;
        if (k > 0f && leaves.size() < MAX_LEAVES && rng.nextFloat() < dt * 9f * k * k) {
            L l = new L();
            float up = 8f + rng.nextFloat() * 12f;                       
            float side = (rng.nextFloat() - 0.5f) * 22f;
            l.x = World.wrapP(px - dirX * up + (-dirZ) * side);
            l.z = World.wrapP(pz - dirZ * up + dirX * side);
            l.y = g.at(l.x, l.z) + 1f + rng.nextFloat() * 6f;
            l.life = 4f + rng.nextFloat() * 3f;
            l.spinRate = 3f + rng.nextFloat() * 6f;
            l.spin = rng.nextFloat() * TWO_PI;
            l.size = 0.07f + rng.nextFloat() * 0.06f;
            l.seed = rng.nextFloat() * 100f;
            float c = rng.nextFloat();
            if (c < 0.45f)      { l.r = 0.30f; l.g = 0.55f; l.b = 0.16f; }    
            else if (c < 0.75f) { l.r = 0.62f; l.g = 0.58f; l.b = 0.16f; }    
            else                { l.r = 0.52f; l.g = 0.30f; l.b = 0.12f; }    
            leaves.add(l);
        }
        for (int i = leaves.size() - 1; i >= 0; i--) {
            L l = leaves.get(i);
            l.age += dt;
            if (l.age >= l.life) { leaves.remove(i); continue; }
            float sp = (2f + intensity * 7f) * (0.85f + 0.3f * (float) Math.sin(l.seed));
            float swirl = (float) Math.sin(l.age * 2.3f + l.seed) * 1.2f;           
            l.x = World.wrapP(l.x + (dirX * sp - dirZ * swirl) * dt);
            l.z = World.wrapP(l.z + (dirZ * sp + dirX * swirl) * dt);
            l.y += ((float) Math.sin(l.age * 3.1f + l.seed) * 1.0f + 0.15f) * dt;   
            l.spin += l.spinRate * dt;
            float gy = g.at(l.x, l.z) + 0.3f;
            if (l.y < gy) l.y = gy;
            float dx = World.wrapD(l.x - px), dz = World.wrapD(l.z - pz);
            if (dx * dx + dz * dz > 40f * 40f) leaves.remove(i);
        }
    }

    public boolean isEmpty() { return list.isEmpty() && leaves.isEmpty(); }

    
    
    public void build(float px, float py, float pz, float vis) {
        mb.clear();
        buildStreaks(px, py, pz, vis);
        buildLeaves(px, py, pz);
        mb.alphaMul = 1f;
    }

    

    private static final float MAIN = 0.68f;
    private static final float CURL_TURN = 1.75f * 3.1415927f;
    private static float shapeU, shapeV;
    private static void shape(float t, float len, float amp, float R) {
        if (t <= MAIN) {
            float s = t / MAIN;
            shapeU = len * s;
            shapeV = amp * (float) (Math.sin(3.0 * Math.PI * s) * Math.sin(Math.PI * s));
        } else {
            float th = (t - MAIN) / (1f - MAIN) * CURL_TURN;
            float r = R * (1f - 0.62f * th / CURL_TURN);
            shapeU = len + r * (float) Math.sin(th);
            shapeV = R - r * (float) Math.cos(th);
        }
    }

    private void buildStreaks(float px, float py, float pz, float vis) {
        for (int i = 0; i < list.size(); i++) {
            S st = list.get(i);
            float u = st.age / st.dur;
            float head = Math.min(1f, u / 0.45f);
            head = 1f - (1f - head) * (1f - head);                         
            float tail = Math.max(0f, Math.min(1f, (u - 0.45f) / 0.55f));
            tail = (float) Math.pow(tail, 1.5);                            
            if (head - tail < 0.03f) continue;
            float fade = Math.min(1f, st.age / 0.25f) * Math.min(1f, (st.dur - st.age) / 0.5f);
            float a = 0.6f * fade * vis;
            if (a < 0.02f) continue;

            float rx = World.wrapD(st.x - px), ry = st.y - py, rz = World.wrapD(st.z - pz);
            float dl = (float) Math.sqrt(rx * rx + ry * ry + rz * rz);
            if (dl < 0.5f) continue;
            float tvx = -rx / dl, tvy = -ry / dl, tvz = -rz / dl;          

            
            float dd = tvx * dirX + tvz * dirZ;
            float nx = tvx - dirX * dd, ny = tvy, nz = tvz - dirZ * dd;
            float nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            float vax, vay, vaz;
            if (nl < 0.25f) { vax = 0f; vay = 1f; vaz = 0f; }
            else {
                nx /= nl; ny /= nl; nz /= nl;
                vax = ny * dirZ; vay = nz * dirX - nx * dirZ; vaz = -ny * dirX;    
                if (vay < 0f) { vax = -vax; vay = -vay; vaz = -vaz; }                
            }

            for (int k = 0; k < PTS; k++) {
                float tt = tail + (head - tail) * (k / (float) (PTS - 1));
                shape(tt, st.len, st.amp, st.curlR);
                PX[k] = rx + dirX * shapeU + vax * shapeV;
                PY[k] = ry + vay * shapeV;
                PZ[k] = rz + dirZ * shapeU + vaz * shapeV;
            }
            mb.alphaMul = a;
            float pSx = 0, pSy = 0, pSz = 0, pHw = 0;
            float plx = 0, ply = 0, plz = 0, prx = 0, pry = 0, prz = 0;
            for (int k = 0; k < PTS; k++) {
                int k0 = Math.max(0, k - 1), k1 = Math.min(PTS - 1, k + 1);
                float tx = PX[k1] - PX[k0], ty = PY[k1] - PY[k0], tz = PZ[k1] - PZ[k0];
                
                float sx = ty * tvz - tz * tvy, sy = tz * tvx - tx * tvz, sz = tx * tvy - ty * tvx;
                float sl = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
                if (sl < 1e-5f) { sx = pSx; sy = pSy; sz = pSz; } else { sx /= sl; sy /= sl; sz /= sl; }
                float local = k / (float) (PTS - 1);
                float hw = 0.07f * (0.20f + 0.80f * (float) Math.pow(Math.sin(Math.PI * local), 0.6));
                float lx = PX[k] + sx * hw, ly = PY[k] + sy * hw, lz = PZ[k] + sz * hw;
                float rrx = PX[k] - sx * hw, rry = PY[k] - sy * hw, rrz = PZ[k] - sz * hw;
                if (k > 0) {
                    mb.tri(plx, ply, plz, prx, pry, prz, lx, ly, lz, tvx, tvy, tvz, 0.96f, 0.98f, 1f, true);
                    mb.tri(prx, pry, prz, rrx, rry, rrz, lx, ly, lz, tvx, tvy, tvz, 0.96f, 0.98f, 1f, true);
                }
                plx = lx; ply = ly; plz = lz; prx = rrx; pry = rry; prz = rrz;
                pSx = sx; pSy = sy; pSz = sz; pHw = hw;
            }
        }
    }

    private void buildLeaves(float px, float py, float pz) {
        for (int i = 0; i < leaves.size(); i++) {
            L l = leaves.get(i);
            float rx = World.wrapD(l.x - px), ry = l.y - py, rz = World.wrapD(l.z - pz);
            float fade = Math.min(1f, l.age / 0.4f) * Math.min(1f, (l.life - l.age) / 0.8f);
            if (fade < 0.02f) continue;
            
            float cs = (float) Math.cos(l.spin), sn = (float) Math.sin(l.spin);
            float e2x = -dirZ * cs, e2y = sn, e2z = dirX * cs;
            float a1 = l.size * 1.4f, a2 = l.size * 0.7f;
            float ax = rx - dirX * a1 - e2x * a2, ay = ry - e2y * a2, az = rz - dirZ * a1 - e2z * a2;
            float bx = rx + dirX * a1 - e2x * a2, by = ry - e2y * a2, bz = rz + dirZ * a1 - e2z * a2;
            float cx = rx + dirX * a1 + e2x * a2, cy = ry + e2y * a2, cz = rz + dirZ * a1 + e2z * a2;
            float dx = rx - dirX * a1 + e2x * a2, dy = ry + e2y * a2, dz = rz - dirZ * a1 + e2z * a2;
            
            float nx = 0f * e2z - dirZ * e2y, ny = dirZ * e2x - dirX * e2z, nz = dirX * e2y - 0f * e2x;
            mb.alphaMul = fade;
            mb.quad(ax, ay, az, bx, by, bz, cx, cy, cz, dx, dy, dz,  nx,  ny,  nz, l.r, l.g, l.b, false);
            mb.quad(ax, ay, az, bx, by, bz, cx, cy, cz, dx, dy, dz, -nx, -ny, -nz, l.r * 0.8f, l.g * 0.8f, l.b * 0.8f, false);
        }
    }
}
