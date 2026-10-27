package com.lexus.umbratum.logica.capsulas;
import com.lexus.umbratum.logica.mundo.Ground;
import com.lexus.umbratum.*;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;

import java.util.ArrayList;
import com.lexus.umbratum.models.props.entorno.EscombroMetalico;


public class EscombrosMetalicos {
    public static final int MAX = 96;
    public static final int MAX_VERTS = 30000;
    public static final float DRAW_DIST = 70f;
    public static final float AIM_R = 0.6f;
    public static final float COL_R_BASE = 0.55f;

    public static class E {
        public float x, y, z, yaw, scale;
        public int tipo;
        public float age;
    }

    public final ArrayList<E> list = new ArrayList<E>();
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);
    private final java.util.Random rng = new java.util.Random();

    public E add(float x, float y, float z, float yaw, int tipo, float scale) {
        if (list.size() >= MAX) list.remove(0);
        E e = new E();
        e.x = x; e.y = y; e.z = z; e.yaw = yaw;
        e.tipo = tipo; e.scale = scale;
        list.add(e);
        return e;
    }

    
    public void spawnAround(float cx, float cz, float rMin, float rMax, int n, Ground terr) {
        for (int i = 0; i < n; i++) {
            float a = rng.nextFloat() * 6.2831853f;
            float r = rMin + rng.nextFloat() * (rMax - rMin);
            float x = World.wrapP(cx + (float) Math.cos(a) * r);
            float z = World.wrapP(cz + (float) Math.sin(a) * r);
            float y = terr.at(x, z);
            if (Float.isNaN(y)) continue;
            int tipo = rng.nextInt(EscombroMetalico.TIPOS);
            float sc = 0.55f + rng.nextFloat() * 0.55f;
            float yaw = rng.nextFloat() * 6.2831853f;
            add(x, y, z, yaw, tipo, sc);
        }
    }

    public boolean isEmpty() { return list.isEmpty(); }

    public void update(float dt) {
        for (int i = list.size() - 1; i >= 0; i--) {
            E e = list.get(i);
            e.age += dt;
            
        }
    }

    public E raycast(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
        E best = null; float bestT = maxD;
        for (E e : list) {
            float r = AIM_R * e.scale;
            float cx = World.wrapD(e.x - ox), cy = e.y + 0.15f - oy, cz = World.wrapD(e.z - oz);
            float tc = cx*dx + cy*dy + cz*dz;
            if (tc < -r) continue;
            float d2 = cx*cx + cy*cy + cz*cz - tc*tc;
            if (d2 > r*r) continue;
            float t = Math.max(0f, tc - (float) Math.sqrt(r*r - d2));
            if (t < bestT) { bestT = t; best = e; }
        }
        return best;
    }

    public void build(float px, float py, float pz) {
        mb.clear();
        for (E e : list) {
            float dx = World.wrapD(e.x - px), dz = World.wrapD(e.z - pz);
            if (dx*dx + dz*dz > DRAW_DIST*DRAW_DIST) continue;
            EscombroMetalico.draw(mb, e.tipo, dx, e.y - py, dz, e.yaw, e.scale);
        }
    }

    
    private static final int MAGIC_ESC = 0x554D4553;   
    public byte[] export() {
        try {
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream o = new java.io.DataOutputStream(bo);
            o.writeInt(MAGIC_ESC);
            o.writeInt(1);
            o.writeInt(list.size());
            for (E e : list) {
                o.writeFloat(e.x); o.writeFloat(e.y); o.writeFloat(e.z);
                o.writeFloat(e.yaw); o.writeFloat(e.scale); o.writeInt(e.tipo);
            }
            o.flush();
            return bo.toByteArray();
        } catch (Throwable t) { return new byte[0]; }
    }

    public void restore(byte[] bytes) {
        list.clear();
        if (bytes == null || bytes.length < 12) return;
        try {
            java.io.DataInputStream in = new java.io.DataInputStream(new java.io.ByteArrayInputStream(bytes));
            if (in.readInt() != MAGIC_ESC) return;
            int ver = in.readInt();
            if (ver != 1) return;
            int n = in.readInt();
            if (n < 0 || n > MAX) return;
            for (int i = 0; i < n; i++) {
                E e = new E();
                e.x = in.readFloat(); e.y = in.readFloat(); e.z = in.readFloat();
                e.yaw = in.readFloat(); e.scale = in.readFloat(); e.tipo = in.readInt();
                list.add(e);
            }
        } catch (Throwable ignored) { list.clear(); }
    }

    
    
    public float supportTop(float px, float pz, float feet, float tol, float headY) {
        float best = -1f;
        for (E e : list) {
            float r = COL_R_BASE * e.scale;
            float dx = World.wrapD(px - e.x), dz = World.wrapD(pz - e.z);
            if (dx*dx + dz*dz > r*r) continue;
            float top = e.y + 0.30f * e.scale;
            if (top <= feet + tol && top > best) best = top;
        }
        return best;
    }

    public float blockExcess(float px, float pz, float pr, float feet, float tol, float headY) {
        float best = 0f;
        for (E e : list) {
            float r = COL_R_BASE * e.scale;
            float dx = World.wrapD(px - e.x), dz = World.wrapD(pz - e.z);
            float d2 = dx*dx + dz*dz;
            float rr = r + pr;
            if (d2 >= rr*rr) continue;
            float d = (float) Math.sqrt(d2);
            if (d < r) continue;
            float top = e.y + 0.30f * e.scale;
            if (e.y >= headY) continue;
            float ex = top - feet - tol;
            if (ex <= 0f) continue;
            float depth = rr - d;
            ex += Math.max(depth, 0f);
            if (ex > best) best = ex;
        }
        return best;
    }

    public float ceilingAt(float px, float pz, float headOld, float headNew) {
        return Float.POSITIVE_INFINITY;
    }
}
