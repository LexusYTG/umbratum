package com.lexus.umbratum.entitys.passive;
import com.lexus.umbratum.entitys.Pisada;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;

import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.mundo.Ground;
import java.util.ArrayList;
import java.util.Random;
import com.lexus.umbratum.models.entitys.TurtleModel;


public class Tortugas {
    public static final int MAX = 30;
    public static final int MAX_VERTS = 30000;
    public static final float DRAW_DIST2 = 55f * 55f;

    public static class T {
        public float x, y, z, yaw;
        public float vx, vz;
        public float fase, moveAmt;
        public float timer;
        public float stateT;
        public int state = 0;      
        public int seed;
        public float hp = 5f, hitFlash;
        public boolean dead;
        public float deadT;
        public int harvestLeft = 0;
        public boolean saltando = false;
        public float saltoVy = 0f;
        public int worldId = -1;
    }

    public final ArrayList<T> list = new ArrayList<T>();
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);
    private final TurtleModel model = new TurtleModel(mb);
    private final Random rng = new Random();
    private float spawnT = 8f;

    public T spawn(float x, float y, float z) {
        if (list.size() >= MAX) return null;
        T t = new T();
        t.x = x; t.y = y; t.z = z;
        t.yaw = rng.nextFloat() * 6.2832f;
        t.seed = rng.nextInt(100000);
        t.timer = 1f + rng.nextFloat() * 2f;
        list.add(t);
        return t;
    }

    public boolean isEmpty() { return list.isEmpty(); }

    public T addFromWorldAI(int worldId, float x, float y, float z, float yaw) {
        if (list.size() >= MAX) return null;
        T t = new T();
        t.x = x; t.y = y; t.z = z;
        t.yaw = yaw;
        t.seed = rng.nextInt(100000);
        t.timer = 1f + rng.nextFloat() * 2f;
        t.worldId = worldId;
        list.add(t);
        return t;
    }

    public void update(float dt, float px, float py, float pz, Ground terr, World world) {
        
        spawnT -= dt;
        if (spawnT <= 0f) {
            spawnT = 8f + rng.nextFloat() * 12f;
            if (list.size() < MAX) {
                float a = rng.nextFloat() * 6.2832f;
                float d = 20f + rng.nextFloat() * 20f;
                float sx = World.wrapP(px + (float) Math.cos(a) * d);
                float sz = World.wrapP(pz + (float) Math.sin(a) * d);
                float sy = terr.at(sx, sz, py - 1.7f);
                if (!Float.isNaN(sy)) {
                    if (world == null || world.freeForEntity(sx, sy + 0.1f, sz)) spawn(sx, sy, sz);
                }
            }
        }
        for (int i = list.size() - 1; i >= 0; i--) {
            T t = list.get(i);
            if (t.dead) {
                t.deadT += dt;
                if (t.deadT > 60f || t.harvestLeft <= 0) { list.remove(i); }
                continue;
            }
            t.stateT += dt;
            t.hitFlash = Math.max(0f, t.hitFlash - dt * 2.5f);
            float dx = World.wrapD(px - t.x), dz = World.wrapD(pz - t.z);
            float pd = (float) Math.sqrt(dx*dx + dz*dz);
            if (t.state == 2) {
                
                float l = Math.max(pd, 0.01f);
                float sxn = -dx / l, szn = -dz / l;
                t.vx += (sxn * 1.8f - t.vx) * Math.min(1f, dt * 3f);
                t.vz += (szn * 1.8f - t.vz) * Math.min(1f, dt * 3f);
                moveT(t, t.vx * dt, t.vz * dt, world);
                float sp = (float) Math.sqrt(t.vx*t.vx + t.vz*t.vz);
                if (sp > 0.05f) t.yaw = (float) Math.atan2(t.vx, t.vz);
                t.moveAmt += (Math.min(1f, sp / 1.8f) - t.moveAmt) * Math.min(1f, dt * 4f);
                t.fase += dt * sp * 5f;
                if (t.stateT > 4f) { t.state = 1; t.stateT = 0f; }
            } else if (t.state == 1) {
                float sp = 0.6f;
                float wx = (float) Math.sin(t.yaw) * sp;
                float wz = (float) Math.cos(t.yaw) * sp;
                moveT(t, wx * dt, wz * dt, world);
                t.moveAmt += (1f - t.moveAmt) * Math.min(1f, dt * 4f);
                t.fase += dt * 5f;
                if (t.stateT > 3f) { t.state = 0; t.stateT = 0f; t.timer = 1.5f + rng.nextFloat() * 3f; }
            } else {
                
                t.moveAmt += (0f - t.moveAmt) * Math.min(1f, dt * 4f);
                t.timer -= dt;
                if (t.timer <= 0f) {
                    if (rng.nextFloat() < 0.6f) { t.state = 1; t.stateT = 0f; t.yaw = rng.nextFloat() * 6.2832f; }
                    else t.timer = 1.5f + rng.nextFloat() * 3f;
                }
            }
            {
                Pisada.top = terr;
                float nuevoSuelo = terr.at(t.x, t.z, t.y);
                if (t.saltando) {
                    t.saltoVy -= 15f * dt;
                    t.y += t.saltoVy * dt;
                    if (t.saltoVy <= 0f && t.y <= nuevoSuelo) {
                        t.y = nuevoSuelo; t.saltando = false; t.saltoVy = 0f;
                    }
                } else if (nuevoSuelo > t.y + 0.35f && nuevoSuelo <= t.y + 0.5f) {
                    t.saltando = true; t.saltoVy = 4.0f;
                } else if (nuevoSuelo > t.y + 0.5f) {
                    // pared (arbol, roca, construccion): una tortuga no la sube; el movimiento ya la bloquea
                } else if (nuevoSuelo < t.y - 0.5f) {
                    t.saltando = true; t.saltoVy = 0f;           // el suelo bajo: cae, no se teletransporta
                } else {
                    t.y = nuevoSuelo;
                }
            }
            if (dx*dx + dz*dz > 160f * 160f) list.remove(i);
        }
    }

    private void moveT(T t, float dx, float dz, World world) {
        if (world == null) {
            t.x = World.wrapP(t.x + dx); t.z = World.wrapP(t.z + dz); return;
        }
        float fy = t.y + 0.05f;
        float nx = World.wrapP(t.x + dx), nz = World.wrapP(t.z + dz);
        if (Pisada.libre(world, nx, fy, nz, 0.5f)) { t.x = nx; t.z = nz; return; }
        if (Pisada.libre(world, nx, fy, t.z, 0.5f)) { t.x = nx; return; }
        if (Pisada.libre(world, t.x, fy, nz, 0.5f)) { t.z = nz; return; }
        t.vx *= 0.2f; t.vz *= 0.2f;
    }

    public T raycast(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
        T best = null; float bestT = maxD; float r = 0.55f;
        for (T t : list) {
            float cx = World.wrapD(t.x - ox), cy = t.y + 0.25f - oy, cz = World.wrapD(t.z - oz);
            float tc = cx*dx + cy*dy + cz*dz;
            if (tc < -r) continue;
            float d2 = cx*cx + cy*cy + cz*cz - tc*tc;
            if (d2 > r*r) continue;
            float tt = Math.max(0f, tc - (float)Math.sqrt(r*r - d2));
            if (tt < bestT) { bestT = tt; best = t; }
        }
        return best;
    }

    public boolean damage(T t, float dmg, float dirx, float dirz) {
        t.hp -= dmg;
        t.hitFlash = 1f;
        t.vx += dirx * 1.0f;
        t.vz += dirz * 1.0f;
        if (t.hp <= 0f) { t.dead = true; t.deadT = 0f; t.harvestLeft = 4; return true; }
        t.state = 2; t.stateT = 0f;
        return false;
    }

    public void build(float px, float py, float pz) {
        mb.clear();
        model.build(list, px, py, pz);
    }
}
