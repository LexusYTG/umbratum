package com.lexus.umbratum.entitys.aggressive;
import com.lexus.umbratum.entitys.Pisada;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.mundo.Ground;
import java.util.ArrayList;
import java.util.Random;
import com.lexus.umbratum.models.entitys.LoboModel;
import com.lexus.umbratum.entitys.passive.Deer;

public class Lobos {
        public static final int MAX = 12;

        public static final int MAX_VERTS = 60000;

        public static final float DRAW_DIST2 = 65f * 65f;

        
        public static final int VAR_CHILD = 0, VAR_MALE = 1, VAR_FEMALE = 2;

        
        
        
        public static final int IDLE = 0, WALK = 1, ALERT = 2, FLEE = 3, HUNT = 4, STALK = 5,
                                REST = 6, CIRCLE = 7, RETREAT = 8, GRAZE = 9, COME = 10, EAT = 11;

        
        public static class L {
            public float x, y, z, yaw;
            public float vx, vz;
            public float walkPhase, moveAmt;
            public float neckPitch, headYaw, headPitch;
            public float bodyBob, breathe, tailSway, tailWag;
            public float earL, earR;
            public int state;
            public float stateT;
            public float decideT;
            public float targetX, targetZ;
            public float homeX, homeZ;
            public float alertT;
            public boolean seenPlayer;
            public int seed;
            public boolean male;
            public float maturity = 1f;
            public float fearT;
            public float attackCd;
            public float attackAnim;
            
            public float hunger = 0.4f;         
            public float restT;                 
            public int   circleDir = 1;         
            public float lastThreatT = -100f;   
            public float alertHoldT = 0f;       
            public boolean lastSawPlayer;       
            
            public transient float _pd;                 
            public transient boolean _sees, _hears;
            public transient int   _packSize;
            public transient float _nearestDeerD = 1e9f;
            public transient float _nearestDeerX, _nearestDeerZ;
            public transient boolean _deerAlive;
            
            public float hp = 5f;
            public float hitFlash = 0f;         
            public boolean dead = false;
            
            public float eatX, eatZ;            
            public float eatAnim = 0f;          
            public int harvestLeft = 0;         
            public boolean saltando = false;
            public float saltoVy = 0f;
        }

        public final ArrayList<L> list = new ArrayList<L>();

        public final MeshBuf mb = new MeshBuf(MAX_VERTS);

        private final Random rng = new Random();

        
        public interface AttackListener { void onAttack(float x, float y, float z); }
        public AttackListener onAttack;

        
        public interface HowlListener { void onHowl(float hx, float hy, float hz, float ex, float ez); }
        public HowlListener onHowl;

        

        public void broadcastCome(float fromX, float fromZ, float ex, float ez, float radius) {
            for (L l : list) {
                if (l.state == FLEE || l.state == HUNT || l.state == EAT || l.state == COME) continue;
                float dx = World.wrapD(l.x - fromX), dz = World.wrapD(l.z - fromZ);
                if (dx*dx + dz*dz > radius*radius) continue;
                l.eatX = ex;
                l.eatZ = ez;
                setState(l, COME);
            }
        }

        
        public int playerKillCount = 0;

        
        public interface KillListener { void onKill(float x, float y, float z); }
        public KillListener onKilledByPlayer;

        
        public L spawn(float x, float y, float z) {
            if (list.size() >= MAX) return null;
            L l = new L();
            l.x = x; l.y = y; l.z = z;
            l.homeX = x; l.homeZ = z;
            l.yaw = rng.nextFloat() * 6.2832f;
            l.state = IDLE;
            l.stateT = 0f;
            l.seed = rng.nextInt(100000);
            
            
            l.male = rng.nextFloat() < 0.5f;
            l.maturity = 1f;                       
            l.neckPitch = 0f;
            l.moveAmt = 0f;
            
            l.homeX = x;
            l.homeZ = z;
            list.add(l);
            return l;
        }

        public boolean isEmpty() { return list.isEmpty(); }
    
        
        public L raycast(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
            L best = null;
            float bestT = maxD;
            float r = 0.55f;
            for (L l : list) {
                float cx = World.wrapD(l.x - ox);
                float cy = l.y + 0.45f - oy;
                float cz = World.wrapD(l.z - oz);
                float mx = cx, my = cy, mz = cz;
                float tc = mx*dx + my*dy + mz*dz;
                if (tc < -r) continue;
                float d2 = mx*mx + my*my + mz*mz - tc*tc;
                if (d2 > r*r) continue;
                float t = Math.max(0f, tc - (float)Math.sqrt(r*r - d2));
                if (t < bestT) { bestT = t; best = l; }
            }
            return best;
        }

        
        public boolean damage(L l, float dmg, float dirX, float dirZ) {
            l.hp -= dmg;
            l.hitFlash = 1f;
            
            l.vx += dirX * 2.5f;
            l.vz += dirZ * 2.5f;
            if (l.hp <= 0f) {
                l.dead = true;
                l.stateT = 0f;
                l.harvestLeft = 4;
                return true;
            }
            
            setState(l, RETREAT);
            return false;
        }

        
        
        public static class Env {
            public float[] fireX = new float[4], fireZ = new float[4];
            public int fireCount = 0;
            public float[] buildX = new float[6], buildZ = new float[6];
            public int buildCount = 0;
        }

        public void update(float dt, float px, float py, float pz, float playerSpeed,
                           boolean playerArmed, float playerYaw, boolean isNight,
                           Ground terr, World world, Deer deer, Env env) {
            for (int i = list.size() - 1; i >= 0; i--) {
                L l = list.get(i);
                if (l.dead) {
                    l.stateT += dt;
                    if (l.stateT == dt && onKilledByPlayer != null) {
                        onKilledByPlayer.onKill(l.x, l.y, l.z);
                    }
                    if (l.stateT > 60f || l.harvestLeft <= 0) list.remove(i);
                    continue;
                }
                updateAI(l, dt, px, py, pz, playerSpeed, playerArmed, playerYaw, isNight, terr, world, deer, env);
                l.hitFlash = Math.max(0f, l.hitFlash - dt * 2.5f);
                float dx = World.wrapD(l.x - px), dz = World.wrapD(l.z - pz);
                if (dx*dx + dz*dz > 90f*90f) list.remove(i);
            }
        }

        private void updateAI(L l, float dt, float px, float py, float pz,
                              float playerSpeed, boolean playerArmed, float playerYaw, boolean isNight,
                              Ground terr, World world, Deer deer, Env env) {
            l.stateT += dt;
            l.breathe += dt * 1.6f;
            l.attackCd = Math.max(0f, l.attackCd - dt);
            l.attackAnim = Math.max(0f, l.attackAnim - dt * 2.5f);
            l.hunger = Math.min(1f, l.hunger + dt * 0.0035f);
    
            
            
            
            int packSize = 0;
            for (int k = 0; k < list.size(); k++) {
                L other = list.get(k);
                if (other == l) continue;
                float dx = World.wrapD(other.x - l.x), dz = World.wrapD(other.z - l.z);
                if (dx * dx + dz * dz < 18f * 18f) packSize++;
            }
            l._packSize = packSize;
    
            float pdx = World.wrapD(px - l.x), pdz = World.wrapD(pz - l.z);
            float pd = (float) Math.sqrt(pdx*pdx + pdz*pdz);
            l._pd = pd;
    
            boolean sees = false;
            if (pd < 22f) {
                float fwdx = (float) Math.sin(l.yaw), fwdz = (float) Math.cos(l.yaw);
                float dot = (pdx * fwdx + pdz * fwdz) / Math.max(pd, 0.01f);
                if (dot > 0.15f || pd < 5f) sees = true;
            }
            boolean hears = pd < (10f + playerSpeed * 1.5f);
            l._sees = sees;
            l._hears = hears;
    
            boolean playerLookingAtMe = false;
            if (pd < 30f) {
                float jfwdx = (float) Math.sin(playerYaw), jfwdz = (float) Math.cos(playerYaw);
                float dot = (-pdx * jfwdx - pdz * jfwdz) / Math.max(pd, 0.01f);
                if (dot > 0.94f) playerLookingAtMe = true;
            }
    
            
            
            
            float deerD = 1e9f;
            Deer.D deerTarget = null;
            if (deer != null) {
                for (int k = 0; k < deer.list.size(); k++) {
                    Deer.D d = deer.list.get(k);
                    float dx = World.wrapD(d.x - l.x), dz = World.wrapD(d.z - l.z);
                    float dd = (float) Math.sqrt(dx*dx + dz*dz);
                    if (dd < deerD) { deerD = dd; deerTarget = d; }
                }
            }
            l._nearestDeerD = deerD;
            if (deerTarget != null) {
                l._nearestDeerX = deerTarget.x;
                l._nearestDeerZ = deerTarget.z;
                l._deerAlive = true;
            } else {
                l._deerAlive = false;
            }
    
            
            
            
            
            
            
            float threat = 0f;
            if (pd < 5f && playerArmed)                threat = 1.0f;
            else if (pd < 4f && playerSpeed > 3f)      threat = 1.0f;
            else if (pd < 9f && playerArmed)           threat = 0.75f;
            else if (pd < 8f && playerLookingAtMe)     threat = 0.55f;
            else if (pd < 12f && sees)                 threat = 0.40f;
            else if (pd < 18f && hears)                threat = 0.20f;
            else if (pd < 25f && playerSpeed > 4.5f)   threat = 0.15f;
            
            if (playerKillCount > 0 && pd < 20f) {
                float kronico = Math.min(0.55f, 0.20f * playerKillCount);
                threat = Math.max(threat, kronico);
            }
            
            
            if (env != null && env.fireCount > 0) {
                float fireDist = 1e9f;
                for (int i = 0; i < env.fireCount; i++) {
                    float ddx = World.wrapD(env.fireX[i] - l.x);
                    float ddz = World.wrapD(env.fireZ[i] - l.z);
                    float d2 = ddx*ddx + ddz*ddz;
                    if (d2 < fireDist) fireDist = d2;
                }
                fireDist = (float) Math.sqrt(fireDist);
                if (fireDist < 10f) threat = Math.max(threat, 0.5f);
            }
            
            if (env != null && env.buildCount > 0 && pd < 18f) {
                float buildDist = 1e9f;
                for (int i = 0; i < env.buildCount; i++) {
                    float ddx = World.wrapD(env.buildX[i] - l.x);
                    float ddz = World.wrapD(env.buildZ[i] - l.z);
                    float d2 = ddx*ddx + ddz*ddz;
                    if (d2 < buildDist) buildDist = d2;
                }
                buildDist = (float) Math.sqrt(buildDist);
                if (buildDist < 14f) threat = Math.max(threat, 0.45f);
            }
            if (l.state == FLEE) threat = Math.max(threat, 0.8f);
    
            
            
            
            float deerUrge = 0f;
            if (l._deerAlive && deerD < 30f) {
                float distFactor = 1f - Math.min(1f, deerD / 30f);
                deerUrge = l.hunger * (0.4f + 0.6f * distFactor);
                if (packSize >= 2) deerUrge *= 1.4f;
            }
            float playerUrge = 0f;
            if (!playerArmed && l.hunger > 0.28f && pd < 24f) {
                playerUrge = (l.hunger - 0.28f) * 2.6f * (1f - pd / 24f);
                if (playerSpeed > 4f) playerUrge *= 0.55f;
                if (packSize == 0) playerUrge *= 0.4f;
                else if (packSize >= 3) playerUrge *= 1.5f;
                else if (packSize >= 1) playerUrge *= 1.0f;
                
                if (playerKillCount > 0) playerUrge *= Math.max(0.15f, 1f - 0.2f * playerKillCount);
                
                if (env != null && env.fireCount > 0) {
                    for (int i = 0; i < env.fireCount; i++) {
                        float ddx = World.wrapD(env.fireX[i] - l.x);
                        float ddz = World.wrapD(env.fireZ[i] - l.z);
                        if (ddx*ddx + ddz*ddz < 10*10) { playerUrge = 0f; break; }
                    }
                }
            }
    
            
            
            
            l.decideT -= dt;
            boolean wantDecide = l.decideT <= 0f || l.state == ALERT || l.state == RETREAT;
            if (wantDecide) {
                l.decideT = 0.8f + rng.nextFloat() * 1.0f;
                decide(l, threat, deerUrge, playerUrge, sees, playerLookingAtMe, packSize, isNight);
            }
    
            
            
            
            act(l, dt, px, py, pz, pdx, pdz, pd, playerArmed, playerSpeed, deerD, deerTarget, terr, world);
    
            
            
            
            float targetNeck;
            switch (l.state) {
                case ALERT:   targetNeck = 0.40f; break;
                case FLEE:    targetNeck = -0.05f; break;
                case HUNT:    targetNeck = -0.10f; break;
                case CIRCLE:  targetNeck = 0.05f; break;
                case RETREAT: targetNeck = 0.15f; break;
                case REST:    targetNeck = -0.35f; break;
                case GRAZE:   targetNeck = -0.55f; break;
                case EAT:     targetNeck = -0.95f; break;
                default:      targetNeck = -0.05f; break;
            }
            l.neckPitch += (targetNeck - l.neckPitch) * Math.min(1f, dt * 3.0f);
            if (l.state != ALERT && l.state != CIRCLE) {
                l.headYaw += (0f - l.headYaw) * Math.min(1f, dt * 2f);
            }
            float targetEar;
            switch (l.state) {
                case ALERT: case HUNT: case RETREAT: targetEar = 1f; break;
                case REST:   targetEar = 0.05f; break;
                case GRAZE:  targetEar = 0.15f; break;
                default:     targetEar = 0.4f; break;
            }
            l.earL += (targetEar - l.earL) * Math.min(1f, dt * 4f);
            l.earR = l.earL;
    
            
            float tailBase = 0.6f * (float) Math.sin(l.breathe * 0.7f);
            float tailRun  = (l.state == FLEE || l.state == HUNT || l.state == RETREAT) ? 0.9f : 0f;
            l.tailSway = tailBase * (1f - tailRun * 0.5f);
            l.tailWag  = tailRun * (float) Math.sin(l.walkPhase * 2.2f);
    
            
            {
                Pisada.top = terr;
                float nuevoSuelo = terr.at(l.x, l.z, l.y);
                if (l.saltando) {
                    l.saltoVy -= 15f * dt;
                    l.y += l.saltoVy * dt;
                    if (l.saltoVy <= 0f && l.y <= nuevoSuelo) {
                        l.y = nuevoSuelo; l.saltando = false; l.saltoVy = 0f;
                    }
                } else if (nuevoSuelo > l.y + 0.35f && nuevoSuelo <= l.y + Pisada.SALTO_MAX) {
                    l.saltando = true; l.saltoVy = 5.8f;
                } else if (nuevoSuelo > l.y + Pisada.SALTO_MAX) {
                    // pared (arbol, roca alta, construccion): no se sube de golpe; el movimiento ya la bloquea
                } else if (nuevoSuelo < l.y - 0.5f) {
                    l.saltando = true; l.saltoVy = 0f;           // el suelo bajo: cae, no se teletransporta
                } else {
                    l.y = nuevoSuelo;
                }
            }
        }

        private void decide(L l, float threat, float deerUrge, float playerUrge,
                            boolean sees, boolean playerLookingAtMe, int packSize, boolean isNight) {
            if (threat >= 0.75f) { setState(l, FLEE); return; }
            if (threat >= 0.45f) { setState(l, RETREAT); return; }
    
            if (deerUrge > 0.25f) {
                
                if (deerUrge > 0.55f && l._nearestDeerD < 18f) setState(l, HUNT);
                else setState(l, STALK);
                return;
            }
    
            if (playerUrge > 0.25f && playerUrge > deerUrge) {
                if (l.state == CIRCLE && l.stateT > 3f) setState(l, HUNT);
                else if (l.state != HUNT && l.state != CIRCLE) setState(l, CIRCLE);
                return;
            }
    
            if (threat >= 0.30f || (sees && playerLookingAtMe && l._pd < 10f)) {
                if (l.state == ALERT && l.stateT > 3.0f) {
                    
                    if (threat >= 0.45f) setState(l, RETREAT);
                    else setState(l, IDLE);
                } else {
                    setState(l, ALERT);
                }
                return;
            }
    
            if (l.state == REST) {
                if (l.stateT > 4f + (l.seed % 5)) setState(l, IDLE);
                return;
            }
            if (l.hunger > 0.3f && l.hunger < 0.55f && rng.nextFloat() < 0.5f) {
                setState(l, GRAZE);
                return;
            }
            float wanderP = isNight ? 0.75f : 0.45f;
            if (rng.nextFloat() < wanderP) {
                for (int k = 0; k < 5; k++) {
                    float a = rng.nextFloat() * 6.2832f;
                    float r = 3f + rng.nextFloat() * 25f;
                    float tx = World.wrapP(l.homeX + (float) Math.cos(a) * r);
                    float tz = World.wrapP(l.homeZ + (float) Math.sin(a) * r);
                    float dx = World.wrapD(tx - l.x), dz = World.wrapD(tz - l.z);
                    if (dx*dx + dz*dz > 4f) { l.targetX = tx; l.targetZ = tz; break; }
                }
                setState(l, WALK);
            } else {
                setState(l, IDLE);
            }
        }

        private void setState(L l, int s) {
            if (l.state == s) return;
            l.state = s;
            l.stateT = 0f;
            if (s == CIRCLE) l.circleDir = (rng.nextFloat() < 0.5f) ? 1 : -1;
        }

        private void act(L l, float dt, float px, float py, float pz,
                         float pdx, float pdz, float pd,
                         boolean playerArmed, float playerSpeed,
                         float deerD, Deer.D deerTarget, Ground terr, World world) {
            switch (l.state) {
                case IDLE: {
                    l.vx *= Math.max(0f, 1f - dt * 5f);
                    l.vz *= Math.max(0f, 1f - dt * 5f);
                    moveLobo(l, l.vx * dt, l.vz * dt, world);
                    l.moveAmt += (0f - l.moveAmt) * Math.min(1f, dt * 6f);
                    break;
                }
                case WALK: {
                    float tx = World.wrapD(l.targetX - l.x), tz = World.wrapD(l.targetZ - l.z);
                    float td = (float) Math.sqrt(tx*tx + tz*tz);
                    if (td < 0.8f || l.stateT > 10f) { setState(l, IDLE); break; }
                    float sxn = tx / td, szn = tz / td;
                    l.vx += (sxn * 1.3f - l.vx) * Math.min(1f, dt * 3f);
                    l.vz += (szn * 1.3f - l.vz) * Math.min(1f, dt * 3f);
                    moveLobo(l, l.vx * dt, l.vz * dt, world);
                    float speed = (float) Math.sqrt(l.vx*l.vx + l.vz*l.vz);
                    if (speed > 0.1f) l.yaw = (float) Math.atan2(l.vx, l.vz);
                    l.moveAmt += (Math.min(1f, speed / 1.3f) - l.moveAmt) * Math.min(1f, dt * 5f);
                    l.walkPhase += dt * speed * 3.5f;
                    break;
                }
                case GRAZE: {
                    l.vx *= Math.max(0f, 1f - dt * 6f);
                    l.vz *= Math.max(0f, 1f - dt * 6f);
                    moveLobo(l, l.vx * dt, l.vz * dt, world);
                    l.moveAmt += (0.15f - l.moveAmt) * Math.min(1f, dt * 3f);
                    if (l.stateT > 3f + (l.seed % 4)) {
                        l.vx = (rng.nextFloat() - 0.5f) * 0.6f;
                        l.vz = (rng.nextFloat() - 0.5f) * 0.6f;
                        l.stateT = 0f;
                    }
                    break;
                }
                case REST: {
                    l.vx = 0f; l.vz = 0f;
                    l.moveAmt += (0f - l.moveAmt) * Math.min(1f, dt * 4f);
                    break;
                }
                case ALERT: {
                    l.vx *= Math.max(0f, 1f - dt * 5f);
                    l.vz *= Math.max(0f, 1f - dt * 5f);
                    moveLobo(l, l.vx * dt, l.vz * dt, world);
                    l.moveAmt += (0f - l.moveAmt) * Math.min(1f, dt * 6f);
                    if (l._sees) {
                        float wantYaw = (float) Math.atan2(pdx, pdz);
                        float rel = wantYaw - l.yaw;
                        while (rel >  Math.PI) rel -= 6.2832f;
                        while (rel < -Math.PI) rel += 6.2832f;
                        l.headYaw += (rel - l.headYaw) * Math.min(1f, dt * 3.5f);
                    }
                    break;
                }
                case RETREAT: {
                    float ll = Math.max(pd, 0.01f);
                    float sxn = -pdx / ll, szn = -pdz / ll;
                    l.vx += (sxn * 3f - l.vx) * Math.min(1f, dt * 3f);
                    l.vz += (szn * 3f - l.vz) * Math.min(1f, dt * 3f);
                    moveLobo(l, l.vx * dt, l.vz * dt, world);
                    float wantYaw = (float) Math.atan2(pdx, pdz);
                    float rel = wantYaw - l.yaw;
                    while (rel >  Math.PI) rel -= 6.2832f;
                    while (rel < -Math.PI) rel += 6.2832f;
                    l.yaw += rel * Math.min(1f, dt * 2f);
                    float speed = (float) Math.sqrt(l.vx*l.vx + l.vz*l.vz);
                    l.moveAmt += (Math.min(1f, speed / 3f) * 0.7f - l.moveAmt) * Math.min(1f, dt * 5f);
                    l.walkPhase += dt * speed * 4f;
                    if (l.stateT > 2f + rng.nextFloat() * 2f) l.decideT = 0f;
                    break;
                }
                case CIRCLE: {
                    float ll = Math.max(pd, 0.01f);
                    float tox = pdx / ll, toz = pdz / ll;
                    float perpx = -toz * l.circleDir, perpz = tox * l.circleDir;
                    float keepOut = 6f;
                    float radial = (pd - keepOut) / Math.max(keepOut, 1f);
                    if (radial > 1f) radial = 1f;
                    if (radial < -1f) radial = -1f;
                    float dirX = perpx * 0.75f + tox * radial * 0.35f;
                    float dirZ = perpz * 0.75f + toz * radial * 0.35f;
                    l.vx += (dirX * 3.2f - l.vx) * Math.min(1f, dt * 3f);
                    l.vz += (dirZ * 3.2f - l.vz) * Math.min(1f, dt * 3f);
                    moveLobo(l, l.vx * dt, l.vz * dt, world);
                    float speed = (float) Math.sqrt(l.vx*l.vx + l.vz*l.vz);
                    if (speed > 0.1f) l.yaw = (float) Math.atan2(l.vx, l.vz);
                    l.moveAmt += (Math.min(1f, speed / 3.2f) - l.moveAmt) * Math.min(1f, dt * 5f);
                    l.walkPhase += dt * speed * 4f;
                    if (rng.nextFloat() < dt * 0.15f) l.circleDir = -l.circleDir;
                    
                    if (l.stateT > 6f) { setState(l, IDLE); break; }
                    break;
                }
                case FLEE: {
                    l.fearT = 3f;
                    float ll = Math.max(pd, 0.01f);
                    float sxn = -pdx / ll, szn = -pdz / ll;
                    l.vx += (sxn * 8f - l.vx) * Math.min(1f, dt * 3f);
                    l.vz += (szn * 8f - l.vz) * Math.min(1f, dt * 3f);
                    moveLobo(l, l.vx * dt, l.vz * dt, world);
                    float speed = (float) Math.sqrt(l.vx*l.vx + l.vz*l.vz);
                    l.yaw = (float) Math.atan2(l.vx, l.vz);
                    l.moveAmt += (Math.min(1f, speed / 8f) - l.moveAmt) * Math.min(1f, dt * 6f);
                    l.walkPhase += dt * speed * 2.4f;
                    if (l.stateT > 5f + rng.nextFloat() * 3f) l.decideT = 0f;
                    break;
                }
                case STALK: {
                    float tx, tz, dd;
                    if (l._deerAlive && deerD < 30f) { tx = l._nearestDeerX; tz = l._nearestDeerZ; dd = deerD; }
                    else { tx = px; tz = pz; dd = pd; }
                    float dx = World.wrapD(tx - l.x), dz = World.wrapD(tz - l.z);
                    
                    if (l._deerAlive && deerTarget != null && deerD < 2.0f && l.attackCd <= 0f) {
                        l.attackCd = 1.2f;
                        l.attackAnim = 1f;
                        l.hunger = Math.max(0f, l.hunger - 0.15f);
                        
                        if (rng.nextFloat() < 0.10f) {
                            deerTarget.dead = true;
                            deerTarget.deadT = 0f;
                            l.hunger = Math.max(0f, l.hunger - 0.5f);
                            l.eatX = deerTarget.x; l.eatZ = deerTarget.z;
                            if (onHowl != null) onHowl.onHowl(l.x, l.y, l.z, l.eatX, l.eatZ);
                            setState(l, EAT);
                        } else {
                            float ddx = World.wrapD(deerTarget.x - l.x);
                            float ddz = World.wrapD(deerTarget.z - l.z);
                            float dlen = (float)Math.sqrt(ddx*ddx + ddz*ddz);
                            if (dlen < 0.01f) dlen = 1f;
                            Deer.damage(deerTarget, 1f, -ddx/dlen, -ddz/dlen);
                            setState(l, ALERT);
                        }
                        break;
                    }
                    if (dd < 1.2f) { setState(l, ALERT); break; }
                    float sxn = dx / Math.max(dd, 0.01f), szn = dz / Math.max(dd, 0.01f);
                    l.vx += (sxn * 1.4f - l.vx) * Math.min(1f, dt * 2f);
                    l.vz += (szn * 1.4f - l.vz) * Math.min(1f, dt * 2f);
                    moveLobo(l, l.vx * dt, l.vz * dt, world);
                    float speed = (float) Math.sqrt(l.vx*l.vx + l.vz*l.vz);
                    if (speed > 0.1f) l.yaw = (float) Math.atan2(l.vx, l.vz);
                    l.moveAmt += (Math.min(1f, speed / 1.4f) * 0.7f - l.moveAmt) * Math.min(1f, dt * 4f);
                    l.walkPhase += dt * speed * 4.5f;
                    if (dd > 35f) setState(l, IDLE);
                    break;
                }
                case COME: {
                    
                    float dx = World.wrapD(l.eatX - l.x);
                    float dz = World.wrapD(l.eatZ - l.z);
                    float dd = (float) Math.sqrt(dx*dx + dz*dz);
                    if (dd < 1.5f) { setState(l, EAT); break; }
                    float sxn = dx / Math.max(dd, 0.01f), szn = dz / Math.max(dd, 0.01f);
                    l.vx += (sxn * 4.5f - l.vx) * Math.min(1f, dt * 3f);
                    l.vz += (szn * 4.5f - l.vz) * Math.min(1f, dt * 3f);
                    moveLobo(l, l.vx * dt, l.vz * dt, world);
                    float speed = (float) Math.sqrt(l.vx*l.vx + l.vz*l.vz);
                    if (speed > 0.1f) l.yaw = (float) Math.atan2(l.vx, l.vz);
                    l.moveAmt += (Math.min(1f, speed / 4.5f) - l.moveAmt) * Math.min(1f, dt * 5f);
                    l.walkPhase += dt * speed * 2.8f;
                    if (l.stateT > 25f) setState(l, IDLE);   
                    break;
                }
                case EAT: {
                    
                    l.vx *= Math.max(0f, 1f - dt * 5f);
                    l.vz *= Math.max(0f, 1f - dt * 5f);
                    moveLobo(l, l.vx * dt, l.vz * dt, world);
                    l.moveAmt += (0f - l.moveAmt) * Math.min(1f, dt * 5f);
                    l.eatAnim = 0.5f + 0.5f * (float) Math.sin(l.stateT * 7f);
                    l.hunger = Math.max(0f, l.hunger - dt * 0.06f);
                    
                    if (l.hunger < 0.10f || l.stateT > 20f) setState(l, IDLE);
                    break;
                }
                case HUNT: {
                    float tx, tz, dd;
                    boolean huntingDeer = false;
                    if (l._deerAlive && deerD < 30f && deerD < pd) {
                        tx = l._nearestDeerX; tz = l._nearestDeerZ; dd = deerD; huntingDeer = true;
                    } else {
                        tx = px; tz = pz; dd = pd;
                    }
                    float dx = World.wrapD(tx - l.x), dz = World.wrapD(tz - l.z);
                    float sxn = dx / Math.max(dd, 0.01f), szn = dz / Math.max(dd, 0.01f);
                    l.vx += (sxn * 7f - l.vx) * Math.min(1f, dt * 3f);
                    l.vz += (szn * 7f - l.vz) * Math.min(1f, dt * 3f);
                    moveLobo(l, l.vx * dt, l.vz * dt, world);
                    float speed = (float) Math.sqrt(l.vx*l.vx + l.vz*l.vz);
                    if (speed > 0.1f) l.yaw = (float) Math.atan2(l.vx, l.vz);
                    l.moveAmt += (Math.min(1f, speed / 7f) - l.moveAmt) * Math.min(1f, dt * 6f);
                    l.walkPhase += dt * speed * 2.6f;
                    if (dd < 2.5f && l.attackCd <= 0f) {
                        l.attackCd = 1.2f;
                        l.attackAnim = 1f;
                        if (huntingDeer && deerTarget != null) {
                            
                            l.hunger = Math.max(0f, l.hunger - 0.15f);
                            if (rng.nextFloat() < 0.10f) {
                                deerTarget.dead = true;
                                deerTarget.deadT = 0f;
                                l.hunger = Math.max(0f, l.hunger - 0.5f);
                                l.eatX = deerTarget.x; l.eatZ = deerTarget.z;
                                if (onHowl != null) onHowl.onHowl(l.x, l.y, l.z, l.eatX, l.eatZ);
                                setState(l, EAT);
                            } else {
                                float ddx = World.wrapD(deerTarget.x - l.x);
                                float ddz = World.wrapD(deerTarget.z - l.z);
                                float dlen = (float)Math.sqrt(ddx*ddx + ddz*ddz);
                                if (dlen < 0.01f) dlen = 1f;
                                Deer.damage(deerTarget, 1f, -ddx/dlen, -ddz/dlen);
                            }
                        } else {
                            
                            l.hunger = Math.max(0f, l.hunger - 0.05f);
                            if (onAttack != null) onAttack.onAttack(l.x, l.y, l.z);
                        }
                    }
                    if (l.stateT > 8f + rng.nextFloat() * 4f) setState(l, RETREAT);
                    break;
                }
            }
        }

        
        private void moveLobo(L l, float dx, float dz, World world) {
            if (world == null) {
                l.x = World.wrapP(l.x + dx);
                l.z = World.wrapP(l.z + dz);
                return;
            }
            float fy = l.y + 0.05f;
            float nx = World.wrapP(l.x + dx);
            float nz = World.wrapP(l.z + dz);
            if (Pisada.libre(world, nx, fy, nz, Pisada.SALTO_MAX)) { l.x = nx; l.z = nz; return; }
            nx = World.wrapP(l.x + dx);
            if (Pisada.libre(world, nx, fy, l.z, Pisada.SALTO_MAX)) { l.x = nx; l.vz *= 0.3f; return; }
            nz = World.wrapP(l.z + dz);
            if (Pisada.libre(world, l.x, fy, nz, Pisada.SALTO_MAX)) { l.z = nz; l.vx *= 0.3f; return; }
            l.vx *= 0.2f; l.vz *= 0.2f;
        }

    private final LoboModel model = new LoboModel(mb);
    public void build(float px, float py, float pz) { model.build(list, px, py, pz); }
}
