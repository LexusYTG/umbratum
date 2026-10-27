package com.lexus.umbratum.entitys.passive;
import com.lexus.umbratum.entitys.Pisada;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.mundo.Ground;
import java.util.ArrayList;
import java.util.Random;
import com.lexus.umbratum.models.entitys.DeerModel;
import com.lexus.umbratum.entitys.aggressive.Lobos;
import com.lexus.umbratum.models.weapons.Lanzas;

public class Deer {
        public static final int MAX = 8;

        public static final int MAX_VERTS = 48000;

        public static final float DRAW_DIST2 = 65f * 65f;

        public static final int IDLE = 0, GRAZE = 1, WALK = 2, ALERT = 3, FLEE = 4;

        public static class D {
            public float x, y, z, yaw;
            public float vx, vz;
            public float walkPhase, moveAmt;
            public float neckPitch, headYaw, headPitch;
            public float bodyBob, breathe, tailSway;
            public float earL, earR;
            public int state;
            public float stateT;
            public float targetX, targetZ;
            public float homeX, homeZ;
            public float alertT;
            public boolean seenPlayer;
            public int seed;
            public boolean male;
            public float maturity = 1f;   
            public float fearT;
            
            public float _headBaseX, _headBaseY, _headBaseZ, _ang;
            
            public float hp = 5f;
            public float hitFlash = 0f;
            public boolean dead = false;
            public float deadT = 0f;
            public int harvestLeft = 0;   
            public boolean saltando = false;
            public float saltoVy = 0f;
        }

        public final ArrayList<D> list = new ArrayList<D>();

        public final MeshBuf mb = new MeshBuf(MAX_VERTS);

        private final Random rng = new Random();

        public boolean playerKilledDeer = false;

        
        public D spawn(float x, float y, float z) {
            if (list.size() >= MAX) return null;
            D d = new D();
            d.x = x; d.y = y; d.z = z;
            d.homeX = x; d.homeZ = z;
            d.yaw = rng.nextFloat() * 6.2832f;
            d.state = GRAZE;
            d.stateT = 0f;
            d.seed = rng.nextInt(100000);
            d.male = rng.nextFloat() < 0.5f;
            d.neckPitch = -0.8f;
            d.moveAmt = 0f;
            list.add(d);
            return d;
        }

        public boolean isEmpty() { return list.isEmpty(); }
    
        
        public D raycast(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
            D best = null;
            float bestT = maxD;
            float r = 0.55f;
            for (D d : list) {
                float cx = World.wrapD(d.x - ox);
                float cy = d.y + 0.7f - oy;
                float cz = World.wrapD(d.z - oz);
                float mx = cx, my = cy, mz = cz;
                float tc = mx*dx + my*dy + mz*dz;
                if (tc < -r) continue;
                float d2 = mx*mx + my*my + mz*mz - tc*tc;
                if (d2 > r*r) continue;
                float t = Math.max(0f, tc - (float)Math.sqrt(r*r - d2));
                if (t < bestT) { bestT = t; best = d; }
            }
            return best;
        }

        

        public static boolean damage(D d, float dmg, float dirX, float dirZ) {
            d.hp -= dmg;
            d.hitFlash = 1f;
            d.state = FLEE; d.stateT = 0f;
            d.vx += dirX * 4f;
            d.vz += dirZ * 4f;
            if (d.hp <= 0f) {
                d.dead = true;
                d.deadT = 0f;
                d.harvestLeft = 5;
                return true;
            }
            return false;
        }

        
        public void update(float dt, float px, float py, float pz, float playerSpeed,
                           Ground terr, World world) {
            for (int i = list.size() - 1; i >= 0; i--) {
                D d = list.get(i);
                if (d.dead) {
                    d.deadT += dt;
                    
                    if (d.deadT > 60f || d.harvestLeft <= 0) { list.remove(i); }
                    continue;
                }
                d.hitFlash = Math.max(0f, d.hitFlash - dt * 2.5f);
                updateAI(d, dt, px, py, pz, playerSpeed, terr, world);
                float dx = World.wrapD(d.x - px), dz = World.wrapD(d.z - pz);
                if (dx*dx + dz*dz > 90f*90f) list.remove(i);
            }
        }

        private void updateAI(D d, float dt, float px, float py, float pz,
                              float playerSpeed, Ground terr, World world) {
            d.stateT += dt;
            d.breathe += dt * 1.4f;
    
            float pdx = World.wrapD(px - d.x), pdz = World.wrapD(pz - d.z);
            float pd = (float) Math.sqrt(pdx*pdx + pdz*pdz);
    
            
            float hearR = 12f + playerSpeed * 1.2f;
            boolean hears = pd < hearR;
    
            
            boolean sees = false;
            if (pd < 24f) {
                float fwdx = (float) Math.sin(d.yaw), fwdz = (float) Math.cos(d.yaw);
                float dot = (pdx * fwdx + pdz * fwdz) / Math.max(pd, 0.01f);
                if (dot > 0.25f || pd < 5f) sees = true;
            }
    
            
            switch (d.state) {
                case IDLE:
                case GRAZE: {
                    
                    if (d.stateT > 4f + (d.seed % 7)) {
                        d.state = (rng.nextFloat() < 0.5f) ? WALK : IDLE;
                        d.stateT = 0f;
                        if (d.state == WALK) {
                            
                            float a = rng.nextFloat() * 6.2832f;
                            float r = 3f + rng.nextFloat() * 8f;
                            d.targetX = World.wrapP(d.homeX + (float)Math.cos(a) * r);
                            d.targetZ = World.wrapP(d.homeZ + (float)Math.sin(a) * r);
                        }
                    }
                    
                    if (hears) { d.state = ALERT; d.stateT = 0f; d.seenPlayer = sees; }
                    break;
                }
                case WALK: {
                    float tx = World.wrapD(d.targetX - d.x);
                    float tz = World.wrapD(d.targetZ - d.z);
                    float td = (float) Math.sqrt(tx*tx + tz*tz);
                    if (td < 0.6f || d.stateT > 8f) { d.state = GRAZE; d.stateT = 0f; break; }
                    float sxn = tx / td, szn = tz / td;
                    
                    d.vx += (sxn * 1.5f - d.vx) * Math.min(1f, dt * 3f);
                    d.vz += (szn * 1.5f - d.vz) * Math.min(1f, dt * 3f);
                    moveEntity(d, d.vx * dt, d.vz * dt, world);
                    float speed = (float) Math.sqrt(d.vx*d.vx + d.vz*d.vz);
                    d.yaw = (float) Math.atan2(d.vx, d.vz);
                    d.moveAmt += (Math.min(1f, speed / 1.5f) - d.moveAmt) * Math.min(1f, dt * 5f);
                    d.walkPhase += dt * speed * 4f;
                    if (hears) { d.state = ALERT; d.stateT = 0f; d.seenPlayer = sees; }
                    break;
                }
                case ALERT: {
                    
                    d.vx *= Math.max(0f, 1f - dt*4f);
                    d.vz *= Math.max(0f, 1f - dt*4f);
                    moveEntity(d, d.vx * dt, d.vz * dt, world);
                    d.moveAmt += (0f - d.moveAmt) * Math.min(1f, dt * 6f);
    
                    
                    if (sees) {
                        float wantYaw = (float) Math.atan2(pdx, pdz);
                        float rel = wantYaw - d.yaw;
                        while (rel > Math.PI) rel -= 6.2832f;
                        while (rel < -Math.PI) rel += 6.2832f;
                        d.headYaw += (rel - d.headYaw) * Math.min(1f, dt * 4f);
                        d.seenPlayer = true;
                    }
    
                    
                    if (d.stateT > 0.9f) {
                        boolean danger = playerKilledDeer || pd < 6f || playerSpeed > 4f;
                        if (sees && danger) {
                            d.state = FLEE; d.stateT = 0f;
                        } else if (d.stateT > 2.5f) {
                            d.state = GRAZE; d.stateT = 0f;
                        }
                    }
                    break;
                }
                case FLEE: {
                    d.fearT = 3f;
                    
                    float l = Math.max(pd, 0.01f);
                    float sxn = -pdx / l, szn = -pdz / l;
                    d.vx += (sxn * 8f - d.vx) * Math.min(1f, dt * 3f);
                    d.vz += (szn * 8f - d.vz) * Math.min(1f, dt * 3f);
                    moveEntity(d, d.vx * dt, d.vz * dt, world);
                    float speed = (float) Math.sqrt(d.vx*d.vx + d.vz*d.vz);
                    d.yaw = (float) Math.atan2(d.vx, d.vz);
                    d.moveAmt += (Math.min(1f, speed / 8f) - d.moveAmt) * Math.min(1f, dt * 6f);
                    d.walkPhase += dt * speed * 2.6f;
                    if (pd > 40f || d.stateT > 8f) {
                        d.state = WALK; d.stateT = 0f;
                        d.targetX = World.wrapP(d.homeX);
                        d.targetZ = World.wrapP(d.homeZ);
                    }
                    break;
                }
            }
            d.fearT = Math.max(0f, d.fearT - dt);
    
            
            float targetNeck;
            switch (d.state) {
                case GRAZE: targetNeck = -0.85f; break;
                case ALERT: targetNeck = 0.55f; break;
                case FLEE:  targetNeck = 0.25f; break;
                default:    targetNeck = -0.15f; break;
            }
            d.neckPitch += (targetNeck - d.neckPitch) * Math.min(1f, dt * 3.5f);
    
            
            if (d.state != ALERT) {
                d.headYaw += (0f - d.headYaw) * Math.min(1f, dt * 2f);
            }
    
            
            
            
            {
                Pisada.top = terr;
                float nuevoSuelo = terr.at(d.x, d.z, d.y);
                if (d.saltando) {
                    d.saltoVy -= 15f * dt;
                    d.y += d.saltoVy * dt;
                    if (d.saltoVy <= 0f && d.y <= nuevoSuelo) {
                        d.y = nuevoSuelo; d.saltando = false; d.saltoVy = 0f;
                    }
                } else if (nuevoSuelo > d.y + 0.35f && nuevoSuelo <= d.y + Pisada.SALTO_MAX) {
                    d.saltando = true; d.saltoVy = 5.8f;
                } else if (nuevoSuelo > d.y + Pisada.SALTO_MAX) {
                    // pared (arbol, roca alta, construccion): no se sube de golpe; el movimiento ya la bloquea
                } else if (nuevoSuelo < d.y - 0.5f) {
                    d.saltando = true; d.saltoVy = 0f;           // el suelo bajo: cae, no se teletransporta
                } else {
                    d.y = nuevoSuelo;
                }
            }
    
            
            if (d.state != WALK && d.state != FLEE) {
                d.moveAmt += (0f - d.moveAmt) * Math.min(1f, dt * 4f);
            }
        }

        

        private void moveEntity(D d, float dx, float dz, World world) {
            if (world == null) {
                d.x = World.wrapP(d.x + dx);
                d.z = World.wrapP(d.z + dz);
                return;
            }
            
            float fy = d.y + 0.05f;
            float nx = World.wrapP(d.x + dx);
            float nz = World.wrapP(d.z + dz);
            if (Pisada.libre(world, nx, fy, nz, Pisada.SALTO_MAX)) {
                d.x = nx; d.z = nz;
                return;
            }
            
            nx = World.wrapP(d.x + dx);
            if (Pisada.libre(world, nx, fy, d.z, Pisada.SALTO_MAX)) {
                d.x = nx;
                d.vz *= 0.3f;    
                return;
            }
            
            nz = World.wrapP(d.z + dz);
            if (Pisada.libre(world, d.x, fy, nz, Pisada.SALTO_MAX)) {
                d.z = nz;
                d.vx *= 0.3f;
                return;
            }
            
            d.vx *= 0.2f;
            d.vz *= 0.2f;
        }

    private final DeerModel model = new DeerModel(mb);
    public void build(float px, float py, float pz) { model.build(list, px, py, pz); }
}
