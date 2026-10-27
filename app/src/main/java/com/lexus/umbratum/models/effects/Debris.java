package com.lexus.umbratum.models.effects;
import com.lexus.umbratum.logica.mundo.Ground;
import com.lexus.umbratum.logica.builds.Campfires;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;

import java.util.ArrayList;
import java.util.Random;
import com.lexus.umbratum.entitys.aggressive.Slimes;
import com.lexus.umbratum.models.weapons.Lanzas;


public class Debris {
    public static final int MAX = 240;
    public static final int MAX_VERTS = 30000;   
    public static final float GRAV = 22f;
    public static final float VIDA_MIN = 1.0f, VIDA_MAX = 1.6f;
    public static final float SIZE = 0.075f;
    public static final float REBOTE = 0.35f;
    public static final float FRICC = 0.55f;
    public static final float DRAW_DIST2 = 30f * 30f;

    public static class P {
        public float x, y, z, vx, vy, vz;
        public float r, g, b;
        public float size;
        public float vida;      
        public float vidaMax;
        public float yaw;
        public boolean tocandoSuelo;
    }

    public final ArrayList<P> list = new ArrayList<P>(MAX);
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);
    private final Random rng = new Random();

    
    public void spawn(int wx, int wy, int wz, float cr, float cg, float cb, Ground terr) {
        int n = 12;
        for (int i = 0; i < n; i++) {
            if (list.size() >= MAX) list.remove(0);
            P p = new P();
            p.x = wx + 0.15f + rng.nextFloat() * 0.70f;
            p.y = wy + 0.15f + rng.nextFloat() * 0.70f;
            p.z = wz + 0.15f + rng.nextFloat() * 0.70f;
            
            float cx = wx + 0.5f, cz = wz + 0.5f;
            float dx = p.x - cx, dz = p.z - cz;
            float l = (float) Math.sqrt(dx * dx + dz * dz);
            if (l < 1e-3f) { dx = rng.nextFloat() - 0.5f; dz = rng.nextFloat() - 0.5f; l = (float) Math.sqrt(dx*dx+dz*dz) + 1e-4f; }
            dx /= l; dz /= l;
            float sp = 1.5f + rng.nextFloat() * 2.2f;
            p.vx = dx * sp * 0.6f + (rng.nextFloat() - 0.5f) * 1.0f;
            p.vy = 2.5f + rng.nextFloat() * 2.5f;
            p.vz = dz * sp * 0.6f + (rng.nextFloat() - 0.5f) * 1.0f;
            
            float tone = 0.75f + rng.nextFloat() * 0.5f;
            p.r = Math.min(1f, cr * tone);
            p.g = Math.min(1f, cg * tone);
            p.b = Math.min(1f, cb * tone);
            p.size = SIZE * (0.7f + rng.nextFloat() * 0.6f);
            p.vidaMax = VIDA_MIN + rng.nextFloat() * (VIDA_MAX - VIDA_MIN);
            p.vida = p.vidaMax;
            p.yaw = rng.nextFloat() * 6.2832f;
            p.tocandoSuelo = false;
            list.add(p);
        }
    }

    

    public void spawnAstillas(float x, float y, float z, float cr, float cg, float cb, int n) {
        for (int i = 0; i < n; i++) {
            if (list.size() >= MAX) list.remove(0);
            P p = new P();
            p.x = x + (rng.nextFloat() - 0.5f) * 0.25f;
            p.y = y + (rng.nextFloat() - 0.5f) * 0.25f;
            p.z = z + (rng.nextFloat() - 0.5f) * 0.25f;
            
            double ang = rng.nextDouble() * Math.PI * 2.0;
            float up = 0.3f + rng.nextFloat() * 0.7f;
            float lat = 0.4f + rng.nextFloat() * 0.6f;
            float sp = 3.5f + rng.nextFloat() * 3.0f;
            p.vx = (float) Math.cos(ang) * lat * sp;
            p.vy = up * sp;
            p.vz = (float) Math.sin(ang) * lat * sp;
            float tone = 0.75f + rng.nextFloat() * 0.5f;
            p.r = Math.min(1f, cr * tone);
            p.g = Math.min(1f, cg * tone);
            p.b = Math.min(1f, cb * tone);
            p.size = 0.028f + rng.nextFloat() * 0.02f;      
            p.vidaMax = 0.35f + rng.nextFloat() * 0.30f;    
            p.vida = p.vidaMax;
            p.yaw = rng.nextFloat() * 6.2832f;
            list.add(p);
        }
    }

    public void update(float dt, Ground terr) {
        for (int i = list.size() - 1; i >= 0; i--) {
            P p = list.get(i);
            p.vida -= dt;
            if (p.vida <= 0f) { list.remove(i); continue; }
            p.vy -= GRAV * dt;
            float nx = p.x + p.vx * dt;
            float ny = p.y + p.vy * dt;
            float nz = p.z + p.vz * dt;
            
            float ground = terr.at(World.wrapP(nx), World.wrapP(nz));
            if (ny <= ground + p.size) {
                p.y = ground + p.size;
                if (Math.abs(p.vy) > 0.4f) {
                    p.vy = -p.vy * REBOTE;
                    p.vx *= FRICC; p.vz *= FRICC;
                    p.tocandoSuelo = true;
                } else {
                    p.vy = 0f;
                    p.vx *= 0.8f; p.vz *= 0.8f;
                    if (p.vx * p.vx + p.vz * p.vz < 0.02f) { p.vx = 0; p.vz = 0; }
                }
            } else {
                p.tocandoSuelo = false;
            }
            p.x = World.wrapP(nx);
            p.y = ny;
            p.z = World.wrapP(nz);
            
            p.yaw += dt * (p.tocandoSuelo ? 1.5f : 6f);
        }
    }

    public boolean isEmpty() { return list.isEmpty(); }

    
    public void build(float px, float py, float pz) {
        mb.clear();
        for (int i = 0; i < list.size(); i++) {
            P p = list.get(i);
            float rx = World.wrapD(p.x - px);
            float ry = p.y - py;
            float rz = World.wrapD(p.z - pz);
            if (rx * rx + rz * rz > DRAW_DIST2) continue;
            
            float esc = 1f;
            if (p.vida < 0.25f) esc = p.vida / 0.25f;
            float s = p.size * esc;
            mb.box(rx, ry, rz, s, s, s, p.yaw, p.r, p.g, p.b, false);
        }
    }
}
