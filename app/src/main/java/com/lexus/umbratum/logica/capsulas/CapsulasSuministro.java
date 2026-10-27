package com.lexus.umbratum.logica.capsulas;
import com.lexus.umbratum.*;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;

import java.util.ArrayList;


public class CapsulasSuministro {
    public static final int MAX = 6;
    public static final int MAX_VERTS = 30000;
    public static final float DRAW_DIST = 90f;
    public static final float AIM_R = 0.75f;
    public static final float AUTO_OPEN_DIST = 3.5f;
    public static final float OPEN_TIME = 0.8f;

    
    public static final int LOOT_LATAS = 0, LOOT_BARRITAS = 1, LOOT_MIXTO = 2, LOOT_MANIPULADOR = 3;

    public static class C {
        public float x, y, z, yaw;
        public float openT;         
        public boolean looted;
        public float age;           
        public int lootKind, lootN;
        public float hp = 40f;      
        public float hitFlash = 0f;
    }

    public final ArrayList<C> list = new ArrayList<C>();
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);

    private final com.lexus.umbratum.models.builds.misc.CapsulaSuministro model =
        new com.lexus.umbratum.models.builds.misc.CapsulaSuministro(mb);

    
    public interface LootListener { void onLoot(float x, float y, float z, int kind, int n); }
    public LootListener onLoot;

    public C add(float x, float y, float z, float yaw, int kind, int n) {
        if (list.size() >= MAX) list.remove(0);
        C c = new C();
        c.x = x; c.y = y; c.z = z; c.yaw = yaw;
        c.lootKind = kind; c.lootN = n;
        list.add(c);
        return c;
    }

    public boolean isEmpty() { return list.isEmpty(); }

    public void update(float dt, float px, float py, float pz) {
        for (int i = list.size() - 1; i >= 0; i--) {
            C c = list.get(i);
            c.age += dt;
            c.hitFlash = Math.max(0f, c.hitFlash - dt * 3f);
            float dx = World.wrapD(c.x - px), dz = World.wrapD(c.z - pz);
            float d2 = dx*dx + dz*dz;
            if (d2 > 120f * 120f) { list.remove(i); continue; }
            
            if (!c.looted && c.openT > 0f) {
                c.openT = Math.min(1f, c.openT + dt / OPEN_TIME);
                if (c.openT >= 1f) {
                    c.looted = true;
                    if (onLoot != null) onLoot.onLoot(c.x, c.y, c.z, c.lootKind, c.lootN);
                }
            }
        }
    }


    
    public boolean damage(C c, float dmg) {
        if (c == null) return false;
        c.hp -= dmg;
        c.hitFlash = 1f;
        if (c.hp <= 0f) {
            list.remove(c);
            return true;
        }
        return false;
    }

    
    public boolean triggerOpen(C c) {
        if (c == null || c.looted || c.openT > 0f) return false;
        c.openT = 0.0001f;
        return true;
    }

    public C raycast(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
        C best = null; float bestT = maxD;
        for (C c : list) {
            
            float cx = World.wrapD(c.x - ox), cy = c.y + 0.55f - oy, cz = World.wrapD(c.z - oz);
            float tc = cx*dx + cy*dy + cz*dz;
            if (tc < -AIM_R) continue;
            float d2 = cx*cx + cy*cy + cz*cz - tc*tc;
            if (d2 > AIM_R*AIM_R) continue;
            float t = Math.max(0f, tc - (float)Math.sqrt(AIM_R*AIM_R - d2));
            if (t < bestT) { bestT = t; best = c; }
        }
        return best;
    }

    
    private static final int MAGIC_SUM = 0x554D5355;   
    public byte[] export() {
        try {
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            java.io.DataOutputStream o = new java.io.DataOutputStream(bo);
            o.writeInt(MAGIC_SUM);
            o.writeInt(1);
            o.writeInt(list.size());
            for (C c : list) {
                o.writeFloat(c.x); o.writeFloat(c.y); o.writeFloat(c.z); o.writeFloat(c.yaw);
                o.writeFloat(c.openT); o.writeBoolean(c.looted);
                o.writeFloat(c.hp); o.writeInt(c.lootKind); o.writeInt(c.lootN);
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
            if (in.readInt() != MAGIC_SUM) return;
            int ver = in.readInt();
            if (ver != 1) return;
            int n = in.readInt();
            if (n < 0 || n > MAX) return;
            for (int i = 0; i < n; i++) {
                C c = new C();
                c.x = in.readFloat(); c.y = in.readFloat(); c.z = in.readFloat(); c.yaw = in.readFloat();
                c.openT = in.readFloat(); c.looted = in.readBoolean();
                c.hp = in.readFloat(); c.lootKind = in.readInt(); c.lootN = in.readInt();
                list.add(c);
            }
        } catch (Throwable ignored) { list.clear(); }
    }

    public void build(float px, float py, float pz, float time) {
        mb.clear();
        for (C c : list) {
            float dx = World.wrapD(c.x - px), dz = World.wrapD(c.z - pz);
            if (dx*dx + dz*dz > DRAW_DIST*DRAW_DIST) continue;
            model.draw(c.x - px, c.y - py, c.z - pz, c.yaw, c.openT, time + c.age);
        }
    }
}
