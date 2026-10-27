package com.lexus.umbratum.models.weapons;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;

import com.lexus.umbratum.logica.mundo.Ground;
import com.lexus.umbratum.models.items.Lanza;

import java.util.ArrayList;
import com.lexus.umbratum.entitys.passive.Deer;
import com.lexus.umbratum.entitys.aggressive.Lobos;
import com.lexus.umbratum.entitys.aggressive.Slimes;
import com.lexus.umbratum.entitys.aggressive.Nativos;


public class Lanzas {
    public static final int MAX_VERTS = 30000;
    public static final float SPEED = 20f;
    public static final float GRAVITY = 9.5f;
    public static final float RECOGER_R = 2.0f;
    public static final float HIT_R = 0.55f;
    public static final float DRAW_DIST = 60f;

    
    public interface Collider {
        
        float segment(float x0, float y0, float z0, float x1, float y1, float z1);
        
        boolean solidAt(float x, float y, float z);
    }

    public static class Spear {
        public float x, y, z, vx, vy, vz;
        public float yaw, pitch;
        public float life = 0f;
        public float checkT = 0f;                             
        public boolean stuck = false;
        public Slimes.Slime target = null;                    
    }

    public final ArrayList<Spear> list = new ArrayList<Spear>();

    
    public java.util.function.Consumer<float[]> onImpact;
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);

    public void throwSpear(float x, float y, float z, float dx, float dy, float dz) {
        float l = (float) Math.sqrt(dx*dx + dy*dy + dz*dz);
        if (l < 1e-6f) return;
        dx /= l; dy /= l; dz /= l;
        Spear s = new Spear();
        s.x = x; s.y = y; s.z = z;
        s.vx = dx * SPEED; s.vy = dy * SPEED; s.vz = dz * SPEED;
        s.yaw = (float) Math.atan2(dx, dz);
        s.pitch = (float) Math.asin(dy);
        list.add(s);
    }

    
    private static float sweepSphere(float ax, float ay, float az, float bx, float by, float bz,
                                     float cx, float cy, float cz, float r) {
        float dx = bx - ax, dy = by - ay, dz = bz - az;
        float fx = ax - cx, fy = ay - cy, fz = az - cz;
        float a = dx*dx + dy*dy + dz*dz;
        float c = fx*fx + fy*fy + fz*fz - r*r;
        if (c <= 0f) return 0f;                               
        if (a < 1e-9f) return -1f;
        float b = fx*dx + fy*dy + fz*dz;
        float disc = b*b - a*c;
        if (disc < 0f) return -1f;
        float t = (-b - (float) Math.sqrt(disc)) / a;
        return (t >= 0f && t <= 1f) ? t : -1f;
    }


    /** Cuerpo alargado (animal): dos esferas a lo largo de su eje (yaw), asi no se falla entre pecho y grupa. */
    private static float sweepBody(float ax, float ay, float az, float bx, float by, float bz,
                                   float cx, float cy, float cz, float yaw, float half, float r) {
        float sx = (float) Math.sin(yaw) * half, sz = (float) Math.cos(yaw) * half;
        float t1 = sweepSphere(ax, ay, az, bx, by, bz, cx + sx, cy, cz + sz, r);
        float t2 = sweepSphere(ax, ay, az, bx, by, bz, cx - sx, cy, cz - sz, r);
        if (t1 < 0f) return t2;
        if (t2 < 0f) return t1;
        return Math.min(t1, t2);
    }

    /** Cuerpo de pie (nativo): dos esferas, una a la altura del torso y otra a la de la cabeza. */
    private static float sweepStanding(float ax, float ay, float az, float bx, float by, float bz,
                                       float cx, float cy, float cz, float r) {
        float t1 = sweepSphere(ax, ay, az, bx, by, bz, cx, cy + 0.55f, cz, r);
        float t2 = sweepSphere(ax, ay, az, bx, by, bz, cx, cy + 1.35f, cz, r);
        if (t1 < 0f) return t2;
        if (t2 < 0f) return t1;
        return Math.min(t1, t2);
    }

    public void update(float dt, Collider col, Slimes slimes, Deer deer, Lobos lobos, Nativos nativos) {
        for (int i = list.size() - 1; i >= 0; i--) {
            Spear s = list.get(i);
            if (s.stuck) {
                if (s.target != null) {
                    if (!slimes.list.contains(s.target)) {
                        
                        s.target = null; s.stuck = false; s.life = 0f;
                        s.vx = 0f; s.vy = 0f; s.vz = 0f;
                    } else {
                        float tx = s.target.x + (float) Math.sin(s.target.yaw) * 0.15f;
                        float tz = s.target.z + (float) Math.cos(s.target.yaw) * 0.15f;
                        float ty = s.target.y + 0.42f;
                        s.x += World.wrapD(tx - s.x) * Math.min(1f, dt * 12f);
                        s.z += World.wrapD(tz - s.z) * Math.min(1f, dt * 12f);
                        s.y += (ty - s.y) * Math.min(1f, dt * 12f);
                        continue;
                    }
                } else {
                    
                    s.checkT -= dt;
                    if (s.checkT <= 0f) {
                        s.checkT = 0.4f;
                        float ex = (float) (Math.sin(s.yaw) * Math.cos(s.pitch)), ey = (float) Math.sin(s.pitch), ez = (float) (Math.cos(s.yaw) * Math.cos(s.pitch));
                        boolean held = col.solidAt(s.x, s.y, s.z) || col.solidAt(s.x + ex * 0.3f, s.y + ey * 0.3f, s.z + ez * 0.3f)
                                    || col.solidAt(s.x, s.y - 0.12f, s.z) || col.solidAt(s.x - ex * 0.3f, s.y - ey * 0.3f, s.z - ez * 0.3f)
                                    || col.solidAt(s.x, s.y - 0.3f, s.z);
                        if (!held) { s.stuck = false; s.life = 0f; s.vx = 0f; s.vy = 0f; s.vz = 0f; }
                    }
                    if (s.stuck) continue;
                }
            }
            
            s.life += dt;
            if (s.life > 40f || s.y < -20f) { list.remove(i); continue; }   
            float sdt = dt;
            s.vy -= GRAVITY * sdt;
            float x0 = s.x, y0 = s.y, z0 = s.z;
            float nx = x0 + s.vx * sdt, ny = y0 + s.vy * sdt, nz = z0 + s.vz * sdt;
            float tWorld = col.segment(x0, y0, z0, nx, ny, nz);
            
            Slimes.Slime hit = null; float tSl = 2f;
            for (int k = 0; k < slimes.list.size(); k++) {
                Slimes.Slime sl = slimes.list.get(k);
                float cx = x0 + World.wrapD(sl.x - x0), cz = z0 + World.wrapD(sl.z - z0);
                float t = sweepSphere(x0, y0, z0, nx, ny, nz, cx, sl.y + 0.42f, cz, HIT_R);
                if (t >= 0f && t < tSl) { tSl = t; hit = sl; }
            }
            
            Deer.D hitDeer = null; float tDeer = 2f;
            if (deer != null) for (int k = 0; k < deer.list.size(); k++) {
                Deer.D d = deer.list.get(k);
                if (d.dead) continue;
                float cx = x0 + World.wrapD(d.x - x0), cz = z0 + World.wrapD(d.z - z0);
                float t = sweepBody(x0, y0, z0, nx, ny, nz, cx, d.y + 0.7f, cz, d.yaw, 0.45f, HIT_R + 0.05f);
                if (t >= 0f && t < tDeer) { tDeer = t; hitDeer = d; }
            }
            
            Lobos.L hitLobo = null; float tLobo = 2f;
            if (lobos != null) for (int k = 0; k < lobos.list.size(); k++) {
                Lobos.L l = lobos.list.get(k);
                if (l.dead) continue;
                float cx = x0 + World.wrapD(l.x - x0), cz = z0 + World.wrapD(l.z - z0);
                float t = sweepBody(x0, y0, z0, nx, ny, nz, cx, l.y + 0.5f, cz, l.yaw, 0.35f, HIT_R + 0.05f);
                if (t >= 0f && t < tLobo) { tLobo = t; hitLobo = l; }
            }
            Nativos.N hitNat = null; float tNat = 2f;
            if (nativos != null) for (int k = 0; k < nativos.list.size(); k++) {
                Nativos.N nv = nativos.list.get(k);
                if (nv.dead) continue;
                float cx = x0 + World.wrapD(nv.x - x0), cz = z0 + World.wrapD(nv.z - z0);
                float t = sweepStanding(x0, y0, z0, nx, ny, nz, cx, nv.y, cz, HIT_R);
                if (t >= 0f && t < tNat) { tNat = t; hitNat = nv; }
            }
            if (hit != null && (tWorld < 0f || tSl <= tWorld)) {
                s.x = x0 + (nx - x0) * tSl; s.y = y0 + (ny - y0) * tSl; s.z = z0 + (nz - z0) * tSl;
                s.stuck = true; s.target = hit;
                if (onImpact != null) onImpact.accept(new float[]{s.x, s.y, s.z});
                float l2 = (float) Math.sqrt(s.vx*s.vx + s.vz*s.vz);
                slimes.damage(hit, 3f, l2 > 1e-4f ? s.vx/l2 : 0f, l2 > 1e-4f ? s.vz/l2 : 0f);
                continue;
            }
            if (hitDeer != null && (tWorld < 0f || tDeer <= tWorld)
                    && (hit == null || tDeer < tSl)) {
                s.x = x0 + (nx - x0) * tDeer; s.y = y0 + (ny - y0) * tDeer; s.z = z0 + (nz - z0) * tDeer;
                s.stuck = true;
                if (onImpact != null) onImpact.accept(new float[]{s.x, s.y, s.z});
                float l2 = (float) Math.sqrt(s.vx*s.vx + s.vz*s.vz);
                Deer.damage(hitDeer, 3f, l2 > 1e-4f ? s.vx/l2 : 0f, l2 > 1e-4f ? s.vz/l2 : 0f);
                continue;
            }
            if (hitLobo != null && (tWorld < 0f || tLobo <= tWorld)
                    && (hit == null || tLobo < tSl)
                    && (hitDeer == null || tLobo < tDeer)) {
                s.x = x0 + (nx - x0) * tLobo; s.y = y0 + (ny - y0) * tLobo; s.z = z0 + (nz - z0) * tLobo;
                s.stuck = true;
                if (onImpact != null) onImpact.accept(new float[]{s.x, s.y, s.z});
                float l2 = (float) Math.sqrt(s.vx*s.vx + s.vz*s.vz);
                lobos.damage(hitLobo, 3f, l2 > 1e-4f ? s.vx/l2 : 0f, l2 > 1e-4f ? s.vz/l2 : 0f);
                continue;
            }
            if (hitNat != null && (tWorld < 0f || tNat <= tWorld)
                    && (hit == null || tNat < tSl) && (hitDeer == null || tNat < tDeer) && (hitLobo == null || tNat < tLobo)) {
                s.x = x0 + (nx - x0) * tNat; s.y = y0 + (ny - y0) * tNat; s.z = z0 + (nz - z0) * tNat;
                s.stuck = true;
                if (onImpact != null) onImpact.accept(new float[]{s.x, s.y, s.z});
                float l2 = (float) Math.sqrt(s.vx*s.vx + s.vz*s.vz);
                nativos.damage(hitNat, 5f, l2 > 1e-4f ? s.vx/l2 : 0f, l2 > 1e-4f ? s.vz/l2 : 0f);
                continue;
            }
            if (tWorld >= 0f) {
                
                float hx = x0 + (nx - x0) * tWorld, hy = y0 + (ny - y0) * tWorld, hz = z0 + (nz - z0) * tWorld;
                float sp = (float) Math.sqrt(s.vx*s.vx + s.vy*s.vy + s.vz*s.vz);
                float dx = s.vx / Math.max(sp, 1e-4f), dy = s.vy / Math.max(sp, 1e-4f), dz = s.vz / Math.max(sp, 1e-4f);
                s.yaw = (float) Math.atan2(s.vx, s.vz);
                float pitch = (float) Math.asin(Math.max(-1f, Math.min(1f, dy)));
                if (Math.abs(pitch) < 0.35f) { s.pitch = 0f; s.x = hx; s.y = hy + 0.03f; s.z = hz; }
                else { s.pitch = pitch; s.x = hx + dx * 0.25f; s.y = hy + dy * 0.25f; s.z = hz + dz * 0.25f; }
                s.x = World.wrapP(s.x); s.z = World.wrapP(s.z);
                s.stuck = true; s.checkT = 0.4f;
                if (onImpact != null) onImpact.accept(new float[]{s.x, s.y, s.z});
                continue;
            }
            s.x = World.wrapP(nx); s.y = ny; s.z = World.wrapP(nz);
            float sp = (float) Math.sqrt(s.vx*s.vx + s.vy*s.vy + s.vz*s.vz);
            if (sp > 0.5f) {
                s.yaw = (float) Math.atan2(s.vx, s.vz);
                s.pitch = (float) Math.asin(Math.max(-1f, Math.min(1f, s.vy / Math.max(sp, 1e-4f))));
            }
        }
    }

    

    public int tryPickup(float px, float py, float pz) {
        int got = 0;
        for (int i = list.size() - 1; i >= 0; i--) {
            Spear s = list.get(i);
            if (!s.stuck) continue;
            if (s.target != null && s.target.hp > 0f) continue;
            float dx = World.wrapD(s.x - px), dy = s.y - py, dz = World.wrapD(s.z - pz);
            if (dx*dx + dy*dy + dz*dz < RECOGER_R * RECOGER_R) {
                list.remove(i);
                got++;
            }
        }
        return got;
    }

    public void build(float px, float py, float pz) {
        mb.clear();
        for (int i = 0; i < list.size(); i++) {
            Spear s = list.get(i);
            float rx = World.wrapD(s.x - px), ry = s.y - py, rz = World.wrapD(s.z - pz);
            if (rx*rx + rz*rz > DRAW_DIST * DRAW_DIST) continue;
            drawSpear(rx, ry, rz, s.yaw, s.pitch);
        }
    }

    
    public static final int SIDES = 8;
    public static final float LEN_BACK = 1.50f, LEN_TIP = 0.30f;      
    public static final float SHAFT_R = 0.024f, TIP_R = 0.050f, TIP_LEN = 0.26f;
    private final float[] cu = new float[SIDES + 1], cv = new float[SIDES + 1];
    { for (int k = 0; k <= SIDES; k++) { double a = 2 * Math.PI * k / SIDES; cu[k] = (float) Math.cos(a); cv[k] = (float) Math.sin(a); } }

    
    private void frustum(float ox, float oy, float oz, float ex, float ey, float ez,
                         float ux, float uy, float uz, float vx, float vy, float vz,
                         float t0, float r0, float t1, float r1, float cr, float cg, float cb, boolean capEnd) {
        for (int k = 0; k < SIDES; k++) {
            float ax = cu[k] * ux + cv[k] * vx, ay = cu[k] * uy + cv[k] * vy, az = cu[k] * uz + cv[k] * vz;
            float bx = cu[k + 1] * ux + cv[k + 1] * vx, by = cu[k + 1] * uy + cv[k + 1] * vy, bz = cu[k + 1] * uz + cv[k + 1] * vz;
            float mx = ax + bx, my = ay + by, mz = az + bz;                 
            float p0x = ox + ex * t0 + ax * r0, p0y = oy + ey * t0 + ay * r0, p0z = oz + ez * t0 + az * r0;
            float p1x = ox + ex * t0 + bx * r0, p1y = oy + ey * t0 + by * r0, p1z = oz + ez * t0 + bz * r0;
            float q0x = ox + ex * t1 + ax * r1, q0y = oy + ey * t1 + ay * r1, q0z = oz + ez * t1 + az * r1;
            float q1x = ox + ex * t1 + bx * r1, q1y = oy + ey * t1 + by * r1, q1z = oz + ez * t1 + bz * r1;
            float sh = 0.82f + 0.18f * (cu[k] * 0.5f + cv[k] * 0.5f + 1f) * 0.5f;   
            mb.tri(p0x, p0y, p0z, p1x, p1y, p1z, q1x, q1y, q1z, mx, my, mz, cr * sh, cg * sh, cb * sh, false);
            if (r1 > 1e-5f) mb.tri(p0x, p0y, p0z, q1x, q1y, q1z, q0x, q0y, q0z, mx, my, mz, cr * sh, cg * sh, cb * sh, false);
            if (capEnd) {                                                   
                float cx = ox + ex * t1, cy = oy + ey * t1, cz = oz + ez * t1;
                mb.tri(cx, cy, cz, q0x, q0y, q0z, q1x, q1y, q1z, ex, ey, ez, cr * 0.9f, cg * 0.9f, cb * 0.9f, false);
            }
        }
    }

    
    private void drawSpear(float ox, float oy, float oz, float yaw, float pitch) {
        float cp = (float) Math.cos(pitch);
        float ex = (float) Math.sin(yaw) * cp, ey = (float) Math.sin(pitch), ez = (float) Math.cos(yaw) * cp;
        
        float rx = 0f, ry = 1f, rz = 0f;
        if (Math.abs(ey) > 0.98f) { rx = 1f; ry = 0f; }
        float ux = ey * rz - ez * ry, uy = ez * rx - ex * rz, uz = ex * ry - ey * rx;
        float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        ux /= ul; uy /= ul; uz /= ul;
        float vx = ey * uz - ez * uy, vy = ez * ux - ex * uz, vz = ex * uy - ey * ux;
        float shaftEnd = LEN_TIP - TIP_LEN;
        
        frustum(ox, oy, oz, ex, ey, ez, ux, uy, uz, vx, vy, vz, -LEN_BACK, SHAFT_R * 0.85f, shaftEnd, SHAFT_R, 0.56f, 0.38f, 0.20f, false);
        frustum(ox, oy, oz, ex, ey, ez, ux, uy, uz, vx, vy, vz, -LEN_BACK, SHAFT_R * 0.85f, -LEN_BACK - 0.02f, 0f, 0.46f, 0.31f, 0.16f, false);
        
        frustum(ox, oy, oz, ex, ey, ez, ux, uy, uz, vx, vy, vz, shaftEnd - 0.07f, SHAFT_R * 1.35f, shaftEnd, SHAFT_R * 1.35f, 0.35f, 0.24f, 0.14f, true);
        
        frustum(ox, oy, oz, ex, ey, ez, ux, uy, uz, vx, vy, vz, shaftEnd, TIP_R, LEN_TIP, 0f, 0.62f, 0.62f, 0.66f, false);
        frustum(ox, oy, oz, ex, ey, ez, ux, uy, uz, vx, vy, vz, shaftEnd, 0f, shaftEnd, TIP_R, 0.5f, 0.5f, 0.54f, false);
    }
}
