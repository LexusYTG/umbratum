package com.lexus.umbratum.logica.capsulas;
import com.lexus.umbratum.*;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;

import java.util.ArrayList;


public class Capsulas {
    public static final int MAX = 8;
    public static final int MAX_VERTS = 30000;
    public static final float DRAW_DIST = 90f;

    public static class Caps {
        public float x, y, z, yaw;
        public float doorX, doorY, doorZ, doorYaw;
    }

    public final ArrayList<Caps> list = new ArrayList<Caps>();
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);
    private final com.lexus.umbratum.models.builds.misc.Capsule model =
        new com.lexus.umbratum.models.builds.misc.Capsule(mb);

    public Caps add(float x, float y, float z, float yaw) {
        Caps c = new Caps();
        c.x = x; c.y = y; c.z = z; c.yaw = yaw;
        c.doorX = x; c.doorY = y; c.doorZ = z; c.doorYaw = yaw;
        list.add(c);
        return c;
    }

    public boolean isEmpty() { return list.isEmpty(); }

    public void build(float px, float py, float pz, float time) {
        mb.clear();
        for (int i = 0; i < list.size(); i++) {
            Caps c = list.get(i);
            float dx = World.wrapD(c.x - px), dz = World.wrapD(c.z - pz);
            if (dx * dx + dz * dz > DRAW_DIST * DRAW_DIST) continue;
            model.drawCapsule(c.x - px, c.y - py, c.z - pz, c.yaw);
            model.drawDoor(c.doorX - px, c.doorY - py, c.doorZ - pz, c.doorYaw, 0f, 0f, true);
        }
    }

    
    
    
    
    
    public static final float R_COL = 0.90f;
    public static final float H_COL = 2.20f;

    public float supportTop(float px, float pz, float feet, float tol, float headY) {
        float best = -1f;
        for (int i = 0, n = list.size(); i < n; i++) {
            Caps c = list.get(i);
            float dx = World.wrapD(px - c.x), dz = World.wrapD(pz - c.z);
            float r = R_COL + 0.05f;
            if (dx * dx + dz * dz > r * r) continue;
            float top = c.y + H_COL;
            if (top <= feet + tol && top > best) best = top;
        }
        return best;
    }

    public float blockExcess(float px, float pz, float r, float feet, float tol, float headY) {
        float best = 0f;
        for (int i = 0, n = list.size(); i < n; i++) {
            Caps c = list.get(i);
            float dx = World.wrapD(px - c.x), dz = World.wrapD(pz - c.z);
            float d2 = dx * dx + dz * dz;
            float rr = R_COL + r;
            if (d2 >= rr * rr) continue;
            float d = (float) Math.sqrt(d2);
            if (d < R_COL) continue;                  
            float top = c.y + H_COL;
            float bot = c.y;
            if (bot >= headY) continue;
            float e = top - feet - tol;
            if (e <= 0f) continue;
            float depth = rr - d;
            e += Math.max(depth, 0f);
            if (e > best) best = e;
        }
        return best;
    }

    public float ceilingAt(float px, float pz, float headOld, float headNew) { return Float.POSITIVE_INFINITY; }

    
    
    
    public byte[] export() {
        try {
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream o = new java.io.DataOutputStream(bo);
            o.writeInt(0x554D4244);   
            o.writeInt(1);             
            o.writeInt(list.size());
            for (Caps cc : list) {
                o.writeFloat(cc.x); o.writeFloat(cc.y); o.writeFloat(cc.z); o.writeFloat(cc.yaw);
                o.writeFloat(cc.doorX); o.writeFloat(cc.doorY); o.writeFloat(cc.doorZ); o.writeFloat(cc.doorYaw);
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
            int magic = in.readInt();
            if (magic != 0x554D4244) return;
            int ver = in.readInt();
            if (ver != 1) return;
            int n = in.readInt();
            if (n < 0 || n > MAX) return;
            for (int i = 0; i < n; i++) {
                Caps cc = new Caps();
                cc.x = in.readFloat(); cc.y = in.readFloat(); cc.z = in.readFloat(); cc.yaw = in.readFloat();
                cc.doorX = in.readFloat(); cc.doorY = in.readFloat(); cc.doorZ = in.readFloat(); cc.doorYaw = in.readFloat();
                list.add(cc);
            }
        } catch (Throwable ignored) { list.clear(); }
    }
}
