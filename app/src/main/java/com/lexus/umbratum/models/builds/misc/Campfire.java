package com.lexus.umbratum.models.builds.misc;
import com.lexus.umbratum.logica.builds.Campfires;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.GameLogics;

import static com.lexus.umbratum.logica.builds.Campfires.LIT;
import static com.lexus.umbratum.logica.builds.Campfires.SITE;
import static com.lexus.umbratum.logica.builds.Campfires.STICKS;
import static com.lexus.umbratum.logica.builds.Campfires.STONES;

import com.lexus.umbratum.logica.mundo.Ground;
import com.lexus.umbratum.entitys.aggressive.Slimes;


public class Campfire {
    private final MeshBuf mb;
    private final float[] tp = new float[3];
    private float ox, oy, oz;            

    public Campfire(MeshBuf mb) { this.mb = mb; }

    
    public void begin(float px, float py, float pz) { ox = px; oy = py; oz = pz; }

    private float rx(float x) { return World.wrapD(x - ox); }
    private float rz(float z) { return World.wrapD(z - oz); }

    
    private void spot(float fx, float fz, float rot, float r, float ang, Ground g, float[] out) {
        float a = ang + rot;
        float wx = World.wrapP(fx + (float) Math.sin(a) * r), wz = World.wrapP(fz + (float) Math.cos(a) * r);
        out[0] = rx(wx); out[2] = rz(wz); out[1] = g.at(wx, wz) - oy;
    }

    private void stone(float x, float y, float z, int k, float sc, float cr, float cg, float cb, boolean em) {
        float var = 0.88f + 0.24f * MeshBuf.rnd(k, 71);
        mb.blob(x, y + 0.09f * sc, z, 0.16f * sc, 0.11f * sc, 0.14f * sc, 0.20f, 0, k + 5,
                cr * var, cg * var, cb * var, 0.75f, 1f, em);
    }

    
    private void log(float ax, float ay, float az, float bx, float by, float bz, float r,
                     float cr, float cg, float cb, boolean em) {
        float ux = bx - ax, uy = by - ay, uz = bz - az;
        float l = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        if (l < 1e-5f) return;
        ux /= l; uy /= l; uz /= l;
        
        float sx = uy * 0f - uz * 1f, sy = uz * 0f - ux * 0f, sz = ux * 1f - uy * 0f;      
        float sl = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (sl < 1e-4f) { sx = 1f; sy = 0f; sz = 0f; sl = 1f; }
        sx /= sl; sy /= sl; sz /= sl;
        float tx = uy * sz - uz * sy, ty = uz * sx - ux * sz, tz = ux * sy - uy * sx;
        
        float[] cs = { 1f, 1f, 1f, -1f, -1f, -1f, -1f, 1f };      
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) & 3;
            float s0 = cs[i * 2], t0 = cs[i * 2 + 1], s1 = cs[j * 2], t1 = cs[j * 2 + 1];
            float nx = (s0 + s1) * sx + (t0 + t1) * tx, ny = (s0 + s1) * sy + (t0 + t1) * ty, nz = (s0 + s1) * sz + (t0 + t1) * tz;
            float k = 0.9f + 0.1f * (i & 1);
            mb.quad(ax + (s0 * sx + t0 * tx) * r, ay + (s0 * sy + t0 * ty) * r, az + (s0 * sz + t0 * tz) * r,
                    ax + (s1 * sx + t1 * tx) * r, ay + (s1 * sy + t1 * ty) * r, az + (s1 * sz + t1 * tz) * r,
                    bx + (s1 * sx + t1 * tx) * r, by + (s1 * sy + t1 * ty) * r, bz + (s1 * sz + t1 * tz) * r,
                    bx + (s0 * sx + t0 * tx) * r, by + (s0 * sy + t0 * ty) * r, bz + (s0 * sz + t0 * tz) * r,
                    nx, ny, nz, cr * k, cg * k, cb * k, em);
        }
    }

    private void flatRing(float cx, float cy, float cz, float r0, float r1, int seg,
                          float cr, float cg, float cb, boolean em) {
        for (int s = 0; s < seg; s++) {
            float a0 = 6.2831853f * s / seg, a1 = 6.2831853f * (s + 1) / seg;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            mb.quad(cx + c0 * r0, cy, cz + s0 * r0, cx + c0 * r1, cy, cz + s0 * r1,
                    cx + c1 * r1, cy, cz + s1 * r1, cx + c1 * r0, cy, cz + s1 * r0,
                    0f, 1f, 0f, cr, cg, cb, em);
        }
    }

    public void drawFire(float fxw, float fyw, float fzw, float frot, float fpop, int fstate, int fsticks, int fstones,
                         boolean cocinada, Ground g, float time) {
        float cx = rx(fxw), cy = fyw - oy, cz = rz(fzw);
        float jump = fpop > 0f ? 0.05f * (float) Math.sin(fpop * 3.1416f) : 0f;
        boolean lit = fstate == LIT;
        int nStones = fstate == SITE ? fstones : STONES;
        int nSticks = fstate == SITE ? fsticks : STICKS;

        if (fstate == SITE) {                        
            float p = 0.5f + 0.5f * (float) Math.sin(time * 4f);
            flatRing(cx, cy + 0.05f, cz, 0.78f, 0.84f, 20, 0.25f + 0.2f * p, 0.85f, 0.95f, true);
            for (int i = nStones; i < STONES; i++) {
                spot(fxw, fzw, frot, 0.55f, 6.2831853f * i / STONES, g, tp);
                mb.box(tp[0], tp[1] + 0.03f, tp[2], 0.08f, 0.02f, 0.08f, frot + i, 0.25f, 0.8f + 0.15f * p, 0.9f, true);
            }
        }
        for (int i = 0; i < nStones; i++) {
            spot(fxw, fzw, frot, 0.55f, 6.2831853f * i / STONES, g, tp);
            stone(tp[0], tp[1] + (i == STONES - 1 && fpop > 0f ? jump : 0f), tp[2], i, 1f, 0.50f, 0.50f, 0.52f, false);
        }
        
        flatRing(cx, cy + 0.03f, cz, 0f, 0.38f, 12, lit ? 0.16f : 0.09f, lit ? 0.07f : 0.07f, 0.05f, false);

        float wr = lit ? 0.55f : 1f;                   
        for (int i = 0; i < nSticks; i++) {
            float ang = 6.2831853f * i / STICKS + frot + 0.4f * MeshBuf.rnd(i, 9);
            float sn = (float) Math.sin(ang), cs = (float) Math.cos(ang);
            if (fstate == SITE) {                     
                float y = cy + 0.06f + 0.015f * (i % 2);
                log(cx + sn * 0.10f, y, cz + cs * 0.10f, cx + sn * 0.46f, y, cz + cs * 0.46f, 0.035f,
                    0.36f, 0.23f, 0.12f, false);
            } else {                                   
                float topY = cy + (cocinada ? 0.55f * 0.55f : 0.55f);
                log(cx + sn * 0.40f, cy + 0.05f, cz + cs * 0.40f, cx + sn * 0.04f, topY, cz + cs * 0.04f, 0.04f,
                    0.36f * wr, 0.23f * wr, 0.12f * wr, false);
            }
        }
        if (lit) {
            float t1 = (float) Math.sin(time * 17f), t2 = (float) Math.sin(time * 29.3f + 1.3f);
            float fl = 1f + 0.10f * t1 + 0.06f * t2;
            float hK = cocinada ? 0.55f : 1f;             
            
            float r1 = 1f, g1 = cocinada ? 0.20f : 0.40f, b1 = cocinada ? 0.08f : 0.06f;
            float r2 = 1f, g2 = cocinada ? 0.45f : 0.68f, b2 = cocinada ? 0.12f : 0.16f;
            float r3 = 1f, g3 = cocinada ? 0.62f : 0.93f, b3 = cocinada ? 0.28f : 0.55f;
            mb.blob(cx, cy + 0.28f * hK, cz, 0.22f * hK, 0.26f * fl * hK, 0.22f * hK, 0.10f, 0, 3, r1, g1, b1, 1f, 1f, true);
            mb.blob(cx + 0.02f * t1, cy + 0.46f * hK, cz, 0.15f * hK, 0.30f * fl * hK, 0.15f * hK, 0.12f, 0, 5, r2, g2, b2, 1f, 1f, true);
            mb.blob(cx - 0.015f * t2, cy + 0.66f * hK * (0.96f + 0.06f * fl), cz, 0.075f * hK, 0.20f * fl * hK, 0.075f * hK, 0.10f, 0, 7, r3, g3, b3, 1f, 1f, true);
            if (!cocinada) {
                for (int i = 0; i < 4; i++) {              
                    float ph = (time * 0.9f + i * 0.27f) % 1f;
                    float a = i * 1.9f + time * 0.5f;
                    mb.box(cx + (float) Math.sin(a) * 0.18f * (1f - ph), cy + 0.5f + ph * 0.9f, cz + (float) Math.cos(a) * 0.18f * (1f - ph),
                           0.012f, 0.012f, 0.012f, a, 1f, 0.6f * (1f - ph) + 0.2f, 0.1f, true);
                }
            }
        }
    }

    
    public void drawGhost(float gx, float gy, float gz, float rot, boolean valid, Ground g, float time) {
        float p = 0.5f + 0.5f * (float) Math.sin(time * 5f);
        float cr = valid ? 0.35f + 0.15f * p : 1.0f, cg = valid ? 0.90f : 0.25f + 0.1f * p, cb = valid ? 1.0f : 0.25f;
        float cx = rx(gx), cy = gy - oy, cz = rz(gz);
        flatRing(cx, cy + 0.04f, cz, 0.78f, 0.86f, 20, cr, cg, cb, true);
        for (int i = 0; i < STONES; i++) {
            spot(gx, gz, rot, 0.55f, 6.2831853f * i / STONES, g, tp);
            mb.blob(tp[0], tp[1] + 0.09f, tp[2], 0.16f, 0.11f, 0.14f, 0.20f, 0, i + 5, cr * 0.75f, cg * 0.75f, cb * 0.75f, 0.9f, 1f, true);
        }
        for (int i = 0; i < STICKS; i++) {
            float ang = 6.2831853f * i / STICKS + rot;
            float sn = (float) Math.sin(ang), cs = (float) Math.cos(ang);
            log(cx + sn * 0.40f, cy + 0.05f, cz + cs * 0.40f, cx + sn * 0.04f, cy + 0.55f, cz + cs * 0.04f, 0.04f,
                cr * 0.8f, cg * 0.8f, cb * 0.8f, true);
        }
        
        float a = rot, sn = (float) Math.sin(a), cs = (float) Math.cos(a);
        mb.box(cx + sn * 1.05f, cy + 0.05f, cz + cs * 1.05f, 0.05f, 0.015f, 0.12f, -a, cr, cg, cb, true);
    }
}
