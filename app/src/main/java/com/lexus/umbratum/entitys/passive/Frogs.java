package com.lexus.umbratum.entitys.passive;
import com.lexus.umbratum.entitys.Pisada;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;

import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.mundo.Ground;
import java.util.ArrayList;
import java.util.Random;
import com.lexus.umbratum.models.entitys.FrogModel;


public class Frogs {
    public static final int MAX = 24;
    public static final int MAX_VERTS = 30000;
    public static final float DRAW_DIST2 = 40f * 40f;

    public static final int STATE_IDLE = 0, STATE_WALK = 1, STATE_JUMP = 2;

    public static class Frog {
        public float x, y, z;
        public float vx, vz, vy;
        public float yaw;
        public float timer;       
        public float walkT;       
        public float fase;        
        public float jumpT;       
        public int state = STATE_IDLE;
        public int seed;
        public float life = 240f;
        public float eatT = 0f;   
        public boolean dead = false;
        public float deadT = 0f;
        public float hp = 1f;
        public boolean air = false;
    }

    public final ArrayList<Frog> list = new ArrayList<Frog>();
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);
    private final FrogModel model = new FrogModel(mb);
    private final Random rng = new Random();
    private float croakTimer = 2.5f;

    public java.util.function.Consumer<float[]> onCroak;

    public Frog spawn(float x, float y, float z) {
        if (list.size() >= MAX) return null;
        Frog f = new Frog();
        f.x = x; f.y = y; f.z = z;
        f.yaw = rng.nextFloat() * 6.2832f;
        f.timer = rng.nextFloat() * 1.5f;
        f.seed = rng.nextInt(100000);
        list.add(f);
        return f;
    }

    public boolean isEmpty() { return list.isEmpty(); }

    
    private void tryEat(Frog f, Critters critters, boolean isNight) {
        if (critters == null) return;
        float fx = (float) Math.sin(f.yaw), fz = (float) Math.cos(f.yaw);
        for (int i = 0; i < critters.list.size(); i++) {
            Critters.Bug b = critters.list.get(i);
            if (b.type != Critters.ROACH && b.type != Critters.FIREFLY) continue;
            if (b.type == Critters.FIREFLY && !isNight) continue;
            float dx = World.wrapD(b.x - f.x);
            float dz = World.wrapD(b.z - f.z);
            float d2 = dx * dx + dz * dz;
            if (d2 > 1.5f * 1.5f) continue;
            float d = (float) Math.sqrt(d2);
            if (d > 0.1f) {
                float dot = (dx * fx + dz * fz) / d;
                if (dot < 0.5f) continue;      
            }
            critters.killType(b);             
            f.eatT = 0.5f;
            f.life = Math.min(240f, f.life + 20f);   
            return;
        }
    }

    public void update(float dt, float px, float py, float pz, Ground terr, World world,
                       Critters critters, boolean isNight) {
        for (int i = list.size() - 1; i >= 0; i--) {
            Frog f = list.get(i);
            if (f.dead) {
                f.deadT += dt;
                if (f.deadT > 30f) { list.remove(i); continue; }
                continue;
            }
            f.life -= dt;
            if (f.life <= 0f) { list.remove(i); continue; }
            f.fase += dt * 4f;
            if (f.eatT > 0f) f.eatT = Math.max(0f, f.eatT - dt);

            if (!f.air) {
                if (f.walkT > 0f) {
                    
                    f.state = STATE_WALK;
                    float wx = (float) Math.sin(f.yaw) * 0.6f;
                    float wz = (float) Math.cos(f.yaw) * 0.6f;
                    f.x = World.wrapP(f.x + wx * dt);
                    f.z = World.wrapP(f.z + wz * dt);
                    f.y = terr.at(f.x, f.z, f.y);
                    f.walkT -= dt;
                    tryEat(f, critters, isNight);
                    if (f.walkT <= 0f) { f.timer = 1.0f + rng.nextFloat() * 2f; f.state = STATE_IDLE; }
                } else {
                    
                    f.state = STATE_IDLE;
                    f.timer -= dt;
                    if (f.timer <= 0f) {
                        float r = rng.nextFloat();
                        if (r < 0.60f) {
                            
                            f.yaw += (rng.nextFloat() - 0.5f) * 1.5f;
                            f.walkT = 1.2f + rng.nextFloat() * 2f;
                            f.timer = 0.4f;
                        } else {
                            
                            f.yaw += (rng.nextFloat() - 0.5f) * 1.5f;
                            float sp = 1.8f + rng.nextFloat() * 0.8f;
                            f.vx = (float) Math.sin(f.yaw) * sp;
                            f.vz = (float) Math.cos(f.yaw) * sp;
                            f.vy = 3.2f;
                            f.air = true;
                            f.jumpT = 0f;
                            f.state = STATE_JUMP;
                            f.timer = 0.6f + rng.nextFloat() * 1.8f;
                        }
                    }
                }
            } else {
                
                f.state = STATE_JUMP;
                f.jumpT += dt * 1.4f;
                if (f.jumpT > 1f) f.jumpT = 1f;
                {
                    float fnx = World.wrapP(f.x + f.vx * dt), fnz = World.wrapP(f.z + f.vz * dt);
                    if (Pisada.alcanza(terr, fnx, fnz, f.y, 0.3f)) { f.x = fnx; f.z = fnz; }      // un arbol o roca alta frena el salto
                    else { f.vx = 0f; f.vz = 0f; }
                }
                f.vy -= 20f * dt;
                f.y += f.vy * dt;
                float ground = terr.at(f.x, f.z, f.y);
                if (f.vy <= 0f && f.y <= ground) {
                    f.y = ground;
                    f.vy = 0f;
                    f.air = false;
                    f.vx = 0f;
                    f.vz = 0f;
                    f.jumpT = 0f;
                    f.state = STATE_IDLE;
                    f.timer = 0.3f + rng.nextFloat() * 0.6f;
                }
            }
            float dx = World.wrapD(f.x - px), dz = World.wrapD(f.z - pz);
            if (dx*dx + dz*dz > 45f*45f) { list.remove(i); continue; }
        }

        if (!list.isEmpty() && onCroak != null) {
            croakTimer -= dt;
            if (croakTimer <= 0f) {
                croakTimer = 2.5f + rng.nextFloat() * 4.0f;
                for (int k = 0; k < 6; k++) {
                    Frog f = list.get(rng.nextInt(list.size()));
                    if (f.dead) continue;
                    float dx = World.wrapD(f.x - px), dz = World.wrapD(f.z - pz);
                    if (dx*dx + dz*dz < 30f * 30f) {
                        onCroak.accept(new float[]{ f.x, f.y, f.z });
                        break;
                    }
                }
            }
        }
    }

    public Frog raycast(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
        Frog best = null; float bestT = maxD;
        float r = 0.40f;
        for (Frog f : list) {
            if (f.dead) continue;
            float cx = World.wrapD(f.x - ox), cy = f.y + 0.08f - oy, cz = World.wrapD(f.z - oz);
            float tc = cx*dx + cy*dy + cz*dz;
            if (tc < -r) continue;
            float d2 = cx*cx + cy*cy + cz*cz - tc*tc;
            if (d2 > r*r) continue;
            float t = Math.max(0f, tc - (float)Math.sqrt(r*r - d2));
            if (t < bestT) { bestT = t; best = f; }
        }
        return best;
    }

    public boolean damage(Frog f, float dmg) {
        f.hp -= dmg;
        if (f.hp <= 0f) { f.dead = true; f.deadT = 0f; return true; }
        float a = rng.nextFloat() * 6.2832f;
        f.vx = (float) Math.cos(a) * 2.5f;
        f.vz = (float) Math.sin(a) * 2.5f;
        f.vy = 4.0f;
        f.air = true;
        f.jumpT = 0f;
        return false;
    }

    public void build(float px, float py, float pz) {
        mb.clear();
        model.build(list, px, py, pz);
    }
}
