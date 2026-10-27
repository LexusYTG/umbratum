package com.lexus.umbratum.logica.intro;
import com.lexus.umbratum.logica.GameLogics;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.capsulas.Capsulas;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;


public class IntroCinematic {

    
    public static final float T_CABIN  = 2.5f;
    public static final float T_ALARM  = 5.0f;
    public static final float T_BLACK1 = 5.9f;
    private static final float FALL_DUR = 15.0f;
    public static final float T_FALL   = T_BLACK1 + FALL_DUR;     
    private static final float IMPACT_DUR = 0.7f;
    public static final float T_IMPACT = T_FALL + IMPACT_DUR;     
    public static final float T_BLACK2 = T_IMPACT + 1.1f;         
    public static final float T_SETTLE = T_BLACK2 + 2.0f;         
    public static final float T_KNOCK  = T_SETTLE + 1.7f;         
    private static final float T_RECON  = T_KNOCK + 4.0f;          
    private static final float T_END    = T_RECON + 1.0f;          

    public boolean activa = true;
    public float t = 0f;

    public final MeshBuf mb = new MeshBuf(6000);
    
    public final MeshBuf mbHeat = new MeshBuf(12000);
    private final com.lexus.umbratum.models.builds.misc.Cabin cabin =
        new com.lexus.umbratum.models.builds.misc.Cabin(mb);
    private final com.lexus.umbratum.models.builds.misc.Capsule capsule =
        new com.lexus.umbratum.models.builds.misc.Capsule(mb);

    
    private float baseYaw = 0f;                      
    private float camYaw = 0f, camPitch = 0f;
    private float camYawSm = 0f, camPitchSm = 0f;    
    private float camX, camY, camZ;
    private boolean seated = false;

    
    private float fallStartY = -1f;    
    private float fallEndY = 0f;       
    private boolean fallEndSet = false;
    private float fallY = 500f;

    
    private float capsuleX, capsuleZ;
    private float capsuleYaw;

    
    private float shakeX, shakeY, shakeZ;

    
    public float fade = 0f;      
    public float flash = 0f;     
    public float alarmK = 0f;    
    public float heat = 0f;      
    public boolean terminada = false;

    
    private boolean teleported = false;
    private float groundY = 0f;

    
    private boolean doorLaunched = false;
    private boolean doorSettled = false;
    private boolean capsulaSpawned = false;
    private float doorSpin = 0f;
    private float doorTilt = 1.30f;   
    private float doorX, doorY, doorZ, doorVx, doorVy, doorVz;

    private final float[] savedYawPitch = new float[2];

    public IntroCinematic(GameLogics g) {
        
        camX = g.playerPos.x;
        camZ = g.playerPos.z;
        camY = g.playerPos.y;
        baseYaw = g.yaw;
        camYaw = baseYaw;
        camPitch = -0.05f;
        camYawSm = camYaw;
        camPitchSm = camPitch;
        capsuleX = camX;
        capsuleZ = camZ;
        capsuleYaw = baseYaw;
        
        fallY = g.playerPos.y + 500f;
    }

    
    public void saveBase(float yaw, float pitch) { savedYawPitch[0] = yaw; savedYawPitch[1] = pitch; }

    
    public void aplicar(GameLogics g) {
        g.yaw = camYawSm + shakeX;
        g.pitch = camPitchSm + shakeY;
        g.playerPos.x = camX;
        g.playerPos.y = camY + shakeZ;
        g.playerPos.z = camZ;
        g.hvx = 0f; g.hvz = 0f; g.vy = 0f;
        g.pOnGround = false;
    }

    
    public boolean espacio() { return activa && t < T_BLACK1; }

    
    public boolean enCabina() { return activa && !terminada && t < T_BLACK1; }

    
    public boolean enCaida() { return activa && !terminada && t >= T_BLACK1 && t < T_IMPACT; }

    
    private static float clamp01(float x) { return x < 0f ? 0f : (x > 1f ? 1f : x); }

    
    private static float ss(float e0, float e1, float x) {
        float k = clamp01((x - e0) / (e1 - e0));
        return k * k * (3f - 2f * k);
    }

    private static float lerp(float a, float b, float k) { return a + (b - a) * k; }

    
    private static float bump(float x, float c, float w) {
        float d = 1f - Math.abs(x - c) / w;
        if (d <= 0f) return 0f;
        return d * d * (3f - 2f * d);
    }

    
    private static float sn(float x, float seed) {
        return (float) (Math.sin(x * 1.7 + seed) * 0.5
                      + Math.sin(x * 2.9 + seed * 2.3) * 0.3
                      + Math.sin(x * 4.3 + seed * 0.7) * 0.2);
    }

    
    private float plasmaEnv() {
        if (t < T_BLACK1 || t >= T_IMPACT) return 0f;
        if (t >= T_FALL) return 0.55f * (1f - ss(0f, 1f, (t - T_FALL) / IMPACT_DUR));   
        float k = (t - T_BLACK1) / FALL_DUR;
        return ss(0f, 0.22f, k) * (1f - 0.45f * ss(0.80f, 1f, k));
    }

    
    
    public void update(float dt, GameLogics g) {
        if (terminada) { activa = false; return; }
        t += dt;

        shakeX = 0f; shakeY = 0f; shakeZ = 0f;
        
        if (doorLaunched && !doorSettled) stepDoor(dt, g);

        if (t < T_CABIN) {
            faseCabin(g, dt, 0f);
        } else if (t < T_ALARM) {
            faseCabin(g, dt, ss(0f, 1f, (t - T_CABIN) / (T_ALARM - T_CABIN)));
        } else if (t < T_BLACK1) {
            float k = (t - T_ALARM) / (T_BLACK1 - T_ALARM);
            fade = ss(0f, 1f, k);
            faseCabin(g, dt, 1f - ss(0f, 0.7f, k));   
        } else if (t < T_FALL) {
            float tf = t - T_BLACK1;
            fade = 1f - ss(0f, 0.9f, tf);              
            faseFall(g, dt, tf / FALL_DUR);
        } else if (t < T_IMPACT) {
            faseImpact(g, dt, (t - T_FALL) / IMPACT_DUR);
        } else if (t < T_BLACK2) {
            fade = 1f;
            flash = 0f;
            faseBlack(g, dt);
        } else if (t < T_SETTLE) {
            faseSettle(g, dt, (t - T_BLACK2) / (T_SETTLE - T_BLACK2));
        } else if (t < T_KNOCK) {
            faseKnock(g, dt, (t - T_SETTLE) / (T_KNOCK - T_SETTLE));
        } else if (t < T_RECON) {
            faseRecon(g, dt, (t - T_KNOCK) / (T_RECON - T_KNOCK));
        } else if (t < T_END) {
            float k = (t - T_RECON) / (T_END - T_RECON);
            fade = ss(0f, 1f, k);
            faseEnd(g, dt, k);
        } else {
            terminada = true;
            activa = false;
        }

        
        float lerpK = Math.min(1f, dt * 8f);
        camYawSm   += (camYaw   - camYawSm)   * lerpK;
        camPitchSm += (camPitch - camPitchSm) * lerpK;

        heat = plasmaEnv();
    }

    
    private void faseCabin(GameLogics g, float dt, float alarm) {
        
        if (!seated) {
            seated = true;
            camX = g.playerPos.x;
            camY = g.playerPos.y;
            camZ = g.playerPos.z;
        }
        alarmK = alarm;
        
        float yaw   = 0.045f * sn(t * 0.35f, 3f);
        float pitch = 0.025f * sn(t * 0.45f, 1f);
        yaw   += 0.20f * bump(t, T_CABIN + 0.6f, 0.55f) - 0.14f * bump(t, T_CABIN + 1.7f, 0.45f);
        pitch -= 0.07f * bump(t, T_CABIN + 0.6f, 0.55f) + 0.04f * bump(t, T_CABIN + 1.7f, 0.45f);
        camYaw = baseYaw + yaw;
        camPitch = -0.05f + pitch;
        
        float sh = alarm * 0.018f;
        shakeX = sh * (0.7f * sn(t * 13f, 5f) + 0.3f * sn(t * 31f, 9f));
        shakeY = sh * 0.6f * (0.7f * sn(t * 11f, 2f) + 0.3f * sn(t * 29f, 4f));
        
        shakeZ = 0.004f * (float) Math.sin(t * 1.9f) + alarm * 0.010f * sn(t * 17f, 7f);
    }

    private void faseFall(GameLogics g, float dt, float k) {
        
        if (fallStartY < 0f) fallStartY = g.playerPos.y + 800f;
        float ease = (float) Math.pow(k, 1.5f);   
        
        if (!fallEndSet) {
            float endY = g.topSurfaceAt(camX, camZ, Float.NaN) + 1.0f;
            if (Float.isNaN(endY) || endY < 0f) endY = fallStartY - 100f;
            fallEndY = endY;
            fallEndSet = true;
        }
        fallY = fallStartY * (1f - ease) + fallEndY * ease;
        camX = g.playerPos.x;
        camZ = g.playerPos.z;
        camY = fallY;
        camYaw = baseYaw + 0.03f * sn(t * 0.6f, 12f);          
        camPitch = -0.10f + 0.02f * sn(t * 0.5f, 8f);
        alarmK = 0f;
        
        float env = 0.35f + 0.65f * plasmaEnv();
        float amp = 0.010f + 0.022f * env;
        float buffet = 0.020f * env * sn(t * 1.3f, 11f) * sn(t * 2.1f, 4f);
        shakeX = amp * (0.65f * sn(t * 11f, 2f) + 0.35f * sn(t * 23f, 7f)) + buffet;
        shakeY = amp * (0.65f * sn(t * 9f, 6f) + 0.35f * sn(t * 19f, 3f)) + buffet * 0.7f;
        shakeZ = 0.010f * env * sn(t * 14f, 8f);
    }

    private void faseImpact(GameLogics g, float dt, float k) {
        
        flash = 1f - ss(0f, 0.55f, k);
        fade = ss(0.35f, 1f, k);
        float sh = (1f - k) * (1f - k) * 0.07f;
        shakeX = sh * sn(t * 40f, 1f);
        shakeY = sh * sn(t * 37f, 5f) + 0.05f * bump(k, 0.10f, 0.12f) - 0.03f * bump(k, 0.32f, 0.12f);
        shakeZ = sh * 0.4f * sn(t * 33f, 9f) - 0.06f * bump(k, 0.10f, 0.10f);
        camY = fallEndY + 0.4f;
    }

    private void faseBlack(GameLogics g, float dt) {
        
        if (!teleported) {
            teleported = true;
            camX = g.playerPos.x;
            camZ = g.playerPos.z;
            float surf = g.topSurfaceAt(camX, camZ, Float.NaN);
            if (Float.isNaN(surf)) surf = g.playerPos.y - 1f;
            groundY = surf + 1.6f;
        }
        camY = groundY;
        camYaw = baseYaw;
        camPitch = -0.10f;
    }

    private void faseSettle(GameLogics g, float dt, float k) {
        camY = groundY;
        
        camPitch = lerp(-0.45f, -0.25f, ss(0f, 1f, k));
        camYaw = baseYaw + 0.10f * (1f - k) * (float) Math.sin(k * 9f);
        shakeY += 0.006f * (1f - 0.6f * k) * (float) Math.sin(t * 2.6f);
        
        float open = ss(0.05f, 0.90f, k);
        float blink = 0.55f * bump(k, 0.42f, 0.07f) + 0.40f * bump(k, 0.68f, 0.06f);
        fade = clamp01(1f - open + blink * open);
        if (k < 0.05f) fade = 1f;
    }

    private void faseKnock(GameLogics g, float dt, float k) {
        camY = groundY;
        camYaw = baseYaw;
        fade = 0f;
        
        float p = lerp(-0.25f, -0.12f, ss(0f, 0.40f, k));
        p = lerp(p, -0.50f, ss(0.40f, 0.52f, k));
        p = lerp(p, -0.22f, ss(0.52f, 1f, k));
        camPitch = p;
        
        shakeY += 0.05f * bump(k, 0.46f, 0.08f);
        shakeZ -= 0.05f * bump(k, 0.46f, 0.10f);
        
        if (!doorLaunched && k >= 0.42f) {
            doorLaunched = true;
            float fx = (float) Math.sin(baseYaw), fz = (float) Math.cos(baseYaw);
            doorX = World.wrapP(camX + fx * 0.70f);
            doorY = groundY - 0.35f;                
            doorZ = World.wrapP(camZ + fz * 0.70f);
            doorVx = fx * 3.0f;
            doorVy = 2.8f;
            doorVz = fz * 3.0f;
            doorTilt = 1.30f;
            doorSpin = 0f;
        }
    }

    

    private void stepDoor(float dt, GameLogics g) {
        doorVy -= 9.8f * dt;
        doorX = World.wrapP(doorX + doorVx * dt);
        doorZ = World.wrapP(doorZ + doorVz * dt);
        doorY += doorVy * dt;
        
        doorTilt -= dt * 1.4f;
        if (doorTilt < 0f) doorTilt = 0f;
        doorSpin += dt * 6f;
        
        float surf = g.topSurfaceAt(doorX, doorZ, doorY);
        if (Float.isNaN(surf)) surf = groundY - 1.7f;
        if (doorY <= surf + 0.08f) {
            doorY = surf + 0.08f;
            if (doorVy < 0f) doorVy = 0f;
            doorVx *= 0.55f;
            doorVz *= 0.55f;
            if (Math.abs(doorVx) + Math.abs(doorVz) < 0.25f) {
                doorVx = 0f; doorVz = 0f; doorVy = 0f;
                doorSettled = true;
                doorTilt = 0f;
            }
        }
    }

    


    private void faseRecon(GameLogics g, float dt, float k) {
        if (!capsulaSpawned && g != null) {
            capsulaSpawned = true;
            Capsulas.Caps cap = g.capsulas.add(capsuleX, groundY - 1.70f, capsuleZ, capsuleYaw);
            if (doorLaunched) {
                cap.doorX = doorX;
                cap.doorY = doorY;
                cap.doorZ = doorZ;
                cap.doorYaw = baseYaw + 0.4f;
            }
        }
        fade = 0f;
        camYaw = baseYaw;
        float speed = 2.9f * ss(0f, 0.25f, k);          
        float fx = (float) Math.sin(baseYaw);
        float fz = (float) Math.cos(baseYaw);
        camX = World.wrapP(camX + fx * speed * dt);
        camZ = World.wrapP(camZ + fz * speed * dt);
        float surf = g.topSurfaceAt(camX, camZ, Float.NaN);
        if (Float.isNaN(surf)) surf = groundY - 1.7f;
        camY = surf + 1.7f;
        
        shakeX = 0.95f * ss(0.10f, 0.28f, k) - 1.75f * ss(0.40f, 0.62f, k) + 0.80f * ss(0.78f, 0.98f, k);
        shakeY = 0.07f * ss(0.10f, 0.30f, k) * (1f - ss(0.80f, 1f, k)) + 0.03f * sn(t * 0.9f, 6f);
        camPitch = 0f;
        
        float moveK = speed / 2.9f;
        g.moveAmt = moveK;
        g.walkPhase = (g.walkPhase + dt * 4.0f * speed) % 6.2831853f;
        camY += (float) Math.sin(g.walkPhase) * 0.045f * moveK;
    }

    private void faseEnd(GameLogics g, float dt, float k) {
        
        camPitch = 0f;
        camYaw = baseYaw;
    }

    
    public void build(GameLogics g, float time) {
        mb.clear();
        mbHeat.clear();
        if (t < T_BLACK1) {
            cabin.begin(g.playerPos.x, g.playerPos.y, g.playerPos.z);
            cabin.draw(time, alarmK);
        } else if (t < T_SETTLE) {
            
            float shake = (t >= T_FALL) ? 1f : 0f;
            capsule.drawInterior(time, shake);
            
            buildPlasma(g);
        } else {
            
            if (!doorLaunched) {
                capsule.drawInterior(time, 0f);
            } else {
                float lx = doorX - g.playerPos.x;
                float ly = doorY - g.playerPos.y;
                float lz = doorZ - g.playerPos.z;
                capsule.drawDoor(lx, ly, lz, camYaw, doorSpin, doorTilt, doorSettled);
            }
        }
    }

    
    
    
    
    
    
    

    
    private float bfx, bfy, bfz, brx, brz, bux, buy, buz;
    private float cr, cg, cb;                                   
    private final float[] va = new float[7], vb = new float[7], vc = new float[7], vd = new float[7];

    private static float h(int i, int s) {
        double x = Math.sin(i * 127.1 + s * 311.7) * 43758.5453;
        return (float) (x - Math.floor(x));
    }

    

    private void ramp(float s) {
        if (s < 0.5f) {
            float u = s * 2f;
            cr = 1.9f - 0.2f * u;  cg = 1.6f - 0.85f * u;  cb = 1.15f - 0.95f * u;
        } else {
            float u = (s - 0.5f) * 2f;
            cr = 1.7f - 0.8f * u;  cg = 0.75f - 0.57f * u; cb = 0.20f + 0.08f * u;
        }
    }

    private void set(float[] v, float x, float y, float z, float s, float a) {
        ramp(s);
        v[0] = x; v[1] = y; v[2] = z; v[3] = cr; v[4] = cg; v[5] = cb; v[6] = a;
    }

    private void put(float[] v) {
        float[] o = mbHeat.v;
        int n = mbHeat.n;
        o[n] = v[0]; o[n + 1] = v[1]; o[n + 2] = v[2];
        o[n + 3] = v[3]; o[n + 4] = v[4]; o[n + 5] = v[5]; o[n + 6] = v[6];
        o[n + 7] = 0f; o[n + 8] = 0f; o[n + 9] = 0f;          
        mbHeat.n = n + MeshBuf.VF;
    }

    
    private void tri2(float[] a, float[] b, float[] c) {
        if (mbHeat.n + 6 * MeshBuf.VF > mbHeat.v.length) return;   
        put(a); put(b); put(c);
        put(a); put(c); put(b);
    }

    private void quad2(float[] a, float[] b, float[] c, float[] d) {
        tri2(a, b, c);
        tri2(a, c, d);
    }

    private void buildPlasma(GameLogics g) {
        float env = plasmaEnv();
        if (env < 0.01f) return;
        
        float flick = 1f + 0.10f * (float) Math.sin(t * 21f) + 0.06f * (float) Math.sin(t * 37f + 1.3f)
                         + 0.05f * (float) Math.sin(t * 8.3f + 2f);
        float e = Math.min(1.25f, env * flick);

        
        float cp = (float) Math.cos(g.pitch), sp = (float) Math.sin(g.pitch);
        float sy = (float) Math.sin(g.yaw),   cy = (float) Math.cos(g.yaw);
        bfx = sy * cp;  bfy = sp;  bfz = cy * cp;
        brx = -cy;      brz = sy;
        bux = -sy * sp; buy = cp;  buz = -cy * sp;

        veil(e);
        blobs(e);
        streaks(80, 100, 3.0f, 11f, 30f, 55f, 1.2f, 4.5f, 0.020f, 0.70f, e);   
        streaks(40, 200, 2.6f, 7f,  45f, 80f, 0.25f, 0.9f, 0.012f, 0.95f, e);   
    }

    
    private void veil(float e) {
        final int SEG = 28;
        final float d = 3.0f;               
        final float rxO = 5.0f, ryO = 2.4f; 
        final float[] f  = { 0.00f, 0.38f, 0.72f, 1.00f };
        final float[] al = { 0.07f, 0.00f, 0.26f, 0.50f };
        final float[] sc = { 0.10f, 0.30f, 0.50f, 0.72f };
        for (int b = 0; b < 3; b++) {
            for (int i = 0; i < SEG; i++) {
                float a0 = 6.2831853f * i / SEG, a1 = 6.2831853f * (i + 1) / SEG;
                float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
                float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
                vert(va, c0 * rxO * f[b],     s0 * ryO * f[b],     d, sc[b],     al[b] * e);
                vert(vb, c0 * rxO * f[b + 1], s0 * ryO * f[b + 1], d, sc[b + 1], al[b + 1] * e);
                vert(vc, c1 * rxO * f[b + 1], s1 * ryO * f[b + 1], d, sc[b + 1], al[b + 1] * e);
                vert(vd, c1 * rxO * f[b],     s1 * ryO * f[b],     d, sc[b],     al[b] * e);
                quad2(va, vb, vc, vd);
            }
        }
    }

    
    private void vert(float[] v, float x, float y, float z, float s, float a) {
        set(v, brx * x + bux * y + bfx * z, buy * y + bfy * z, brz * x + buz * y + bfz * z, s, a);
    }

    
    private void blobs(float e) {
        final int N = 12, SEG = 10;
        for (int i = 0; i < N; i++) {
            float d = 3.5f + 7f * h(i, 21);
            float x0 = (h(i, 22) * 2f - 1f) * 1.5f * d;
            float spd = 6f + 9f * h(i, 23);
            float H = 1.8f * d;
            float ph = (h(i, 24) * H + spd * t) % H;
            float u = ph / H;
            float edge = ss(0f, 0.15f, u) * ss(0f, 0.15f, 1f - u);          
            float R = (0.9f + 1.6f * h(i, 25)) * d * 0.22f;
            float fl = 0.65f + 0.35f * (float) Math.sin(t * (5f + h(i, 26) * 8f) + h(i, 27) * 40f);
            float a = 0.20f * e * edge * fl;
            if (a < 0.003f) continue;
            float cx = brx * x0 + bfx * d;
            float cy = bfy * d + (ph - H * 0.5f);
            float cz = brz * x0 + bfz * d;
            set(va, cx, cy, cz, 0.10f, a);
            for (int k = 0; k < SEG; k++) {
                float a0 = 6.2831853f * k / SEG, a1 = 6.2831853f * (k + 1) / SEG;
                
                set(vb, cx + brx * (float) Math.cos(a0) * R, cy + (float) Math.sin(a0) * R * 1.6f,
                        cz + brz * (float) Math.cos(a0) * R, 0.55f, 0f);
                set(vc, cx + brx * (float) Math.cos(a1) * R, cy + (float) Math.sin(a1) * R * 1.6f,
                        cz + brz * (float) Math.cos(a1) * R, 0.55f, 0f);
                tri2(va, vb, vc);
            }
        }
    }

    


    private void streaks(int count, int seed, float dMin, float dMax, float spdMin, float spdMax,
                         float lenMin, float lenMax, float width, float alphaK, float e) {
        for (int i = 0; i < count; i++) {
            if (h(i, seed + 6) > e * 1.1f) continue;                 
            float d = dMin + (dMax - dMin) * h(i, seed + 1);
            float x0 = (h(i, seed + 2) * 2f - 1f) * 1.75f * d;
            float spd = (spdMin + (spdMax - spdMin) * h(i, seed + 3)) * (0.55f + 0.75f * e);
            float H = 1.9f * d;
            float ph = (h(i, seed + 4) * H + spd * t) % H;
            float u = ph / H;
            float edge = ss(0f, 0.12f, u) * ss(0f, 0.12f, 1f - u);   
            float a = alphaK * Math.min(1f, e) * edge;
            if (a < 0.01f) continue;
            float len = lenMin + (lenMax - lenMin) * h(i, seed + 5);
            float hx = brx * x0 + bfx * d;
            float hz = brz * x0 + bfz * d;
            float hy = bfy * d + (ph - H * 0.5f);
            float vl = (float) Math.sqrt(hx * hx + hz * hz);
            if (vl < 0.05f) continue;
            
            float half = width * d * (0.7f + 0.6f * h(i, seed + 7)) * 0.5f;
            float wx = hz / vl * half, wz = -hx / vl * half;
            set(va, hx - wx, hy, hz - wz, 0.08f + 0.2f * h(i, seed + 8), a);       
            set(vb, hx + wx, hy, hz + wz, 0.08f + 0.2f * h(i, seed + 8), a);
            set(vc, hx + wx * 0.15f, hy - len, hz + wz * 0.15f, 0.80f, 0f);        
            set(vd, hx - wx * 0.15f, hy - len, hz - wz * 0.15f, 0.80f, 0f);
            quad2(va, vb, vc, vd);
        }
    }
}
