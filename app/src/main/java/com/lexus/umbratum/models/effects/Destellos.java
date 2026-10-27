package com.lexus.umbratum.models.effects;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;


import java.util.ArrayList;


public class Destellos {
    public static final int MAX_VERTS = 12000;
    public static final int MAX = 3;
    public static final float DUR_TRAYECTO = 3.0f;   
    public static final float DELAY_ESTRUENDO = 0.6f;
    public static final float DELAY_LOOT = 2.5f;      

    public static class D {
        public float sx, sz, ex, ez;       
        public float sy, ey;               
        public float t;                    
        public float age;
        public float dirYaw;
        public float boomAt, lootAt;
        public boolean boomed, looted;
        public int lootKind, lootN;
    }

    public final ArrayList<D> list = new ArrayList<D>();
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);

    public interface LootListener { void spawn(float x, float z, int kind, int n); }
    public LootListener onLoot;
    public interface BoomListener { void boom(float x, float y, float z); }
    public BoomListener onBoom;

    private final java.util.Random rng = new java.util.Random();
    
    public boolean jugadorTieneManipulador = false;
    
    public int capsulasSinManipulador = 0;

    
    public void trigger(float px, float pz) {
        if (list.size() >= MAX) return;
        
        float a0 = rng.nextFloat() * 6.2832f;
        float separ = (float) (Math.PI * (0.6 + rng.nextFloat() * 0.5));
        float a1 = a0 + separ;
        float r0 = 180f + rng.nextFloat() * 120f;
        float r1 = 180f + rng.nextFloat() * 120f;
        D d = new D();
        d.sx = World.wrapP(px + (float) Math.cos(a0) * r0);
        d.sz = World.wrapP(pz + (float) Math.sin(a0) * r0);
        d.ex = World.wrapP(px + (float) Math.cos(a1) * r1);
        d.ez = World.wrapP(pz + (float) Math.sin(a1) * r1);
        d.sy = 220f + rng.nextFloat() * 80f;
        d.ey = -30f;
        d.dirYaw = (float) Math.atan2(d.ex - d.sx, d.ez - d.sz);
        d.boomAt = DELAY_ESTRUENDO;
        d.lootAt = DELAY_ESTRUENDO + DELAY_LOOT;
        
        
        boolean darManip = false;
        if (!jugadorTieneManipulador) {
            if (capsulasSinManipulador >= 3) darManip = true;                  
            else if (rng.nextFloat() < 0.30f) darManip = true;                  
        }
        if (darManip) {
            d.lootKind = 3; d.lootN = 1;
            capsulasSinManipulador = 0;
        } else {
            capsulasSinManipulador++;
            float k = rng.nextFloat();
            if (k < 0.50f) { d.lootKind = 0; d.lootN = 1 + rng.nextInt(3); }
            else if (k < 0.80f) { d.lootKind = 1; d.lootN = 2 + rng.nextInt(3); }
            else { d.lootKind = 2; d.lootN = 3 + rng.nextInt(3); }
        }
        list.add(d);
    }

    public boolean isEmpty() { return list.isEmpty(); }

    public void update(float dt, float px, float pz) {
        for (int i = list.size() - 1; i >= 0; i--) {
            D d = list.get(i);
            d.age += dt;
            if (d.age < DUR_TRAYECTO) {
                d.t = d.age / DUR_TRAYECTO;
            } else {
                d.t = 1f;
            }
            if (!d.boomed && d.age >= d.boomAt) {
                d.boomed = true;
                if (onBoom != null) {
                    float bx = lerpWrap(d.sx, d.ex, 0.5f, px);
                    float bz = lerpWrap(d.sz, d.ez, 0.5f, pz);
                    onBoom.boom(bx, 100f, bz);
                }
            }
            if (!d.looted && d.age >= d.lootAt) {
                d.looted = true;
                if (onLoot != null) onLoot.spawn(d.ex, d.ez, d.lootKind, d.lootN);
            }
            if (d.age >= d.lootAt + 0.5f) list.remove(i);
        }
    }

    private float lerpWrap(float a, float b, float t, float ref) {
        float d = World.wrapD(b - a);
        return World.wrapP(a + d * t);
    }

    public void build(float px, float py, float pz, float time) {
        mb.clear();
        for (D d : list) {
            if (d.t >= 1f && d.age > DUR_TRAYECTO + 0.3f) continue;
            float x = lerpWrap(d.sx, d.ex, d.t, px);
            float z = lerpWrap(d.sz, d.ez, d.t, pz);
            float y = d.sy + (d.ey - d.sy) * d.t;
            float rx = World.wrapD(x - px), ry = y - py, rz = World.wrapD(z - pz);
            float life = Math.min(1f, d.t * 6f) * (d.t >= 1f ? Math.max(0f, 1f - (d.age - DUR_TRAYECTO) / 0.3f) : 1f);
            if (life <= 0.01f) continue;
            float flick = 0.85f + 0.15f * (float) Math.sin(time * 32f);
            float br = life * flick;
            
            mb.blob(rx, ry, rz, 1.6f * br, 1.6f * br, 1.6f * br, 0.10f, 1, 91,
                    1.00f * br, 0.96f * br, 0.78f * br, 0.8f, 1f, true);
            
            mb.blob(rx, ry, rz, 2.6f * br, 2.6f * br, 2.6f * br, 0.14f, 0, 93,
                    0.95f * br, 0.42f * br, 0.10f * br, 0.7f, 1f, true);
            
            float bx = (float) Math.cos(d.dirYaw), bz = (float) Math.sin(d.dirYaw);
            for (int k = 1; k <= 6; k++) {
                float f = k / 6f;
                float ex = -bx * (1.6f + 2.4f * f);
                float ez = -bz * (1.6f + 2.4f * f);
                float escala = br * (1f - f * 0.85f);
                float r = 0.85f * escala, g = 0.42f * escala, b = 0.10f * escala;
                mb.blob(rx + ex, ry + 0.1f * f, rz + ez,
                        1.0f * escala, 1.0f * escala, 1.0f * escala,
                        0.12f, 0, 100 + k, r, g, b, 0.6f, 1f, true);
            }
        }
    }
}
