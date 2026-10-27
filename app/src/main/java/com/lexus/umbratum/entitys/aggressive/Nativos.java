package com.lexus.umbratum.entitys.aggressive;
import com.lexus.umbratum.entitys.Pisada;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.mundo.Ground;
import java.util.ArrayList;
import java.util.Random;
import com.lexus.umbratum.models.entitys.NativoModel;
import com.lexus.umbratum.entitys.WorldAI;


public class Nativos {
    public static final int MAX = 16;
    public static final int MAX_VERTS = 64000;
    public static final float DRAW_DIST2 = 75f * 75f;

    public static final int VAR_CHILD = 0, VAR_MALE = 1, VAR_FEMALE = 2;
    
    public static final int IDLE = 0, WALK = 1, ALERT = 2, FLEE = 3,
                            APPROACH = 4, ATTACK = 5, REST = 6,
                            STUDY = 7,      
                            STALK = 8,      
                            MANIP = 9,
                            WORK = 10;      
    
    public static final int ROLE_NONE = 0, ROLE_WATCH = 1, ROLE_APPROACH = 2, ROLE_LAG = 3;
    
    public static final int POSE_QUAD = 0, POSE_ERECT = 1, POSE_CROUCH = 2;
    
    public static final int PROP_ROCK = 0, PROP_STICK = 1, PROP_OTHER = 2;
    
    public static final int MP_NONE = 0, MP_GOTO = 1, MP_REACH = 2, MP_RAISE = 3,
                            MP_EXAMINE = 4, MP_WINDUP = 5, MP_THROW = 6, MP_PUTDOWN = 7;

    private static final float GROUP_R2 = 18f * 18f;
    private static final float G = 14f;
    private static final int MAX_LOOSE = 40;

    public static class N {
        
        public float x, y, z, yaw;
        public float vx, vz;
        public float walkPhase, moveAmt;
        public float torsoLean, headYaw, headPitch;
        public float bodyBob, breathe;
        public int state;
        public float stateT;
        public float decideT;
        public float targetX, targetZ;
        public float homeX, homeZ;
        public int seed;
        public boolean male;
        public float maturity = 1f;
        public float hp = 15f;
        public float hitFlash = 0f;
        public boolean dead = false;
        public float attackCd = 0f;
        public float attackAnim = 0f;
        public int harvestLeft = 0;
        public boolean saltando = false;
        public float saltoVy = 0f;

        
        public float up;                
        public float crouch;            
        public int pose;                
        public float curio, wary;       
        public float callAnim;          
        public float armRaise;          
        public float handSide = 1f;     
        public int hold = -1;           
        public float reach;             
        public float examine;           
        public float examineSpin;       
        public float throwAnim;         
        public boolean throwPending, throwWarn;    

        
        public float alarm, fear, anger, curiosity, trust, grudge;
        public float armedMem, moveMem;
        public float studyT, lostT, boredT;
        public float courageBase;
        public float vigil;

        
        public int role = ROLE_NONE;
        public int groupSize = 1;
        public float roleT;
        public float grpCx, grpCz, grpAlarm, grpFear, grpAnger;
        public boolean grpNoticed;
        public int grpSig;
        public N leader;

        
        public int manip = MP_NONE;
        public float manipT;
        public Loose target;
        public boolean warnThrow;
        public float throwCd, callCd;

        
        public boolean seeded, deathProcessed, killedByPlayer, interrupt;
        public float minT;
        public float flank = 1f;
        public float pd, pdx, pdz;
        public boolean sees, hears, noticed, playerFacingMe;
        public boolean fireNear;
        public float fireAx, fireAz;
        public float lastSeenX, lastSeenZ;

        // ---- tribu: asignacion del cerebro (WorldAI) que este cuerpo 3D ejecuta ----
        public int wid = -1, tribe = -1;         // id en WorldAI / id de tribu (-1 = nativo suelto/spawneado a mano)
        public boolean chief;                    // cacique
        public int wJob = WorldAI.J_IDLE, wSerial = -1, wPhase, wX, wZ, wArg, wSwings;
        public float wT, wTravelT, wSwingT, stuckT, lastDist = 1e9f, wLostT, voiceT = 2f;
    }

    
    public static class Loose {
        public float x, y, z, yaw, vx, vy, vz;
        public int type;
        public boolean flying, hitDone;
        public N claim;
    }

    public final ArrayList<N> list = new ArrayList<N>();
    public final ArrayList<Loose> loose = new ArrayList<Loose>();
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);
    private final Random rng = new Random();
    private final int[] gid = new int[MAX];
    private final int[] gSize = new int[MAX], gSig = new int[MAX];
    private final float[] gCx = new float[MAX], gCz = new float[MAX];
    private final float[] gAlarm = new float[MAX], gFear = new float[MAX], gAnger = new float[MAX];
    private final boolean[] gNoticed = new boolean[MAX];
    private final N[] gLeader = new N[MAX];
    private float groupT = 0f;

    public interface AttackListener { void onAttack(float x, float y, float z); }
    public AttackListener onAttack;

    public interface KillListener { void onKill(float x, float y, float z); }
    public KillListener onKilledByPlayer;

    
    public interface ThrowListener {
        void onThrow(float x, float y, float z);
        void onThrowHit(float x, float y, float z, float dmg);
    }
    public ThrowListener onThrowEvent;

    
    public interface CallListener { void onCall(float x, float y, float z, boolean angry); }
    public CallListener onCall;
    
    public boolean throwAtPlayer = true;
    public float throwDamage = 0f;

    public int playerKillCount = 0;

    // ---- trabajo de tribu: efectos en el mundo 3D (los implementa GameLogics) ----
    public interface WorkListener {
        /** Recolecta en el mundo (rompe arbusto/roca/planta; las bayas no rompen nada). true si pudo. */
        boolean harvest(N n, int job, float x, float z);
        /** Tala el arbol cercano a (x,z). Devuelve la madera obtenida (0 = no habia arbol). */
        float fell(N n, float x, float z);
        /** Golpe de trabajo (hachazo, martillazo): sonido, astillas. */
        void swing(N n, int job, float x, float y, float z);
        /** Posicion 3D de la presa (ciervo/slime) con ese id de WorldAI. false si no esta materializada. */
        boolean preyPos(int preyId, float[] out);
        /** Golpea a la presa: 0 = no esta, 1 = golpe, 2 = ciervo muerto, 3 = slime muerto. */
        int hitPrey(N n, int preyId, float dirX, float dirZ);
        /** Informa el resultado de un trabajo al cerebro. */
        void report(N n, int ev, float val);
    }
    public WorkListener work;

    public static final int V_CHAT = 0, V_CALL = 1, V_EFFORT = 2, V_GREET = 3, V_PAIN = 4, V_DEATH = 5, V_CHILD = 6;
    public interface VoiceListener { void onVoice(float x, float y, float z, int kind); }
    public VoiceListener onVoice;

    /** Acopios de las tribus cercanas, para dibujarlos: {x, y, z, palos, piedras, comida}. */
    public final ArrayList<float[]> piles = new ArrayList<float[]>();
    private final float[] tmpXZ = new float[2];

    private void voice(N n, int kind) { if (onVoice != null) onVoice.onVoice(n.x, n.y + 1.2f, n.z, kind); }

    /** Adopta una asignacion nueva del cerebro (solo si cambio el serial). */
    public void assign(N n, int job, int x, int z, int arg, int serial, int carry) {
        if (serial == n.wSerial) return;
        n.wSerial = serial; n.wJob = job; n.wX = x; n.wZ = z; n.wArg = arg;
        n.wPhase = 0; n.wT = 0f; n.wTravelT = 0f; n.stuckT = 0f; n.lastDist = 1e9f;
        n.wSwings = 0; n.wLostT = 0f; n.wSwingT = 0f;
        switch (carry) {
            case WorldAI.C_STICK: n.hold = PROP_STICK; break;
            case WorldAI.C_STONE: n.hold = PROP_ROCK; break;
            case WorldAI.C_NONE:  if (n.manip == MP_NONE) n.hold = -1; break;
            default:              n.hold = PROP_OTHER; break;
        }
        if (job == WorldAI.J_BUILD && n.callCd <= 0f && rng.nextFloat() < 0.5f) { n.callAnim = 1f; n.callCd = 8f; voice(n, V_CALL); }
        n.decideT = Math.min(n.decideT, 0.2f);
        n.interrupt = true;
    }
    
    public float notoriety = 0f;

    private float lastPx, lastPy, lastPz, lastPYaw;

    public N spawn(float x, float y, float z) {
        if (list.size() >= MAX) return null;
        N n = new N();
        n.x = x; n.y = y; n.z = z;
        n.homeX = x; n.homeZ = z;
        n.yaw = rng.nextFloat() * 6.2832f;
        n.state = IDLE;
        n.stateT = 0f;
        n.seed = rng.nextInt(100000);
        n.male = rng.nextFloat() < 0.5f;
        n.maturity = 1f;
        n.courageBase = MeshBuf.rnd(n.seed, 3);
        n.vigil = MeshBuf.rnd(n.seed, 7);
        n.handSide = MeshBuf.rnd(n.seed, 11) < 0.5f ? -1f : 1f;
        n.alarm = notoriety * 0.4f;
        n.grudge = notoriety * 0.5f;
        n.decideT = 0.3f + rng.nextFloat();
        list.add(n);
        return n;
    }

    public boolean isEmpty() { return list.isEmpty(); }

    
    public Loose addLoose(float x, float y, float z, int type) {
        if (loose.size() >= MAX_LOOSE + 8) return null;
        Loose l = new Loose();
        l.x = x; l.y = y; l.z = z; l.type = type;
        l.yaw = rng.nextFloat() * 6.2832f;
        loose.add(l);
        return l;
    }

    
    public void hearNoise(float x, float z, float loud) {
        for (N n : list) {
            if (n.dead) continue;
            float dx = World.wrapD(x - n.x), dz = World.wrapD(z - n.z);
            float d = (float) Math.sqrt(dx*dx + dz*dz);
            float rad = 8f + loud * 22f;
            if (d > rad) continue;
            n.alarm = Math.max(n.alarm, loud * (1f - d / rad) * 0.8f);
            n.decideT = 0f;
        }
    }

    public N raycast(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
        N best = null;
        float bestT = maxD;
        float r = 0.75f;
        for (N n : list) {
            if (n.dead) continue;
            float cx = World.wrapD(n.x - ox);
            float cy = n.y + 0.95f - oy;
            float cz = World.wrapD(n.z - oz);
            float mx = cx, my = cy, mz = cz;
            float tc = mx*dx + my*dy + mz*dz;
            if (tc < -r) continue;
            float d2 = mx*mx + my*my + mz*mz - tc*tc;
            if (d2 > r*r) continue;
            float t = Math.max(0f, tc - (float)Math.sqrt(r*r - d2));
            if (t < bestT) { bestT = t; best = n; }
        }
        return best;
    }

    
    
    

    
    public boolean damage(N n, float dmg, float dirX, float dirZ) {
        n.hp -= dmg;
        n.hitFlash = 1f;
        voice(n, n.hp <= 0f ? V_DEATH : V_PAIN);
        n.vx += dirX * 2f;
        n.vz += dirZ * 2f;
        n.grudge = 1f;
        if (n.hp <= 0f) {
            n.dead = true;
            n.killedByPlayer = true;
            n.stateT = 0f;
            n.harvestLeft = 4;
            cancelManip(n);
            notoriety = Math.min(1f, notoriety + 0.35f);
            reactToAttack(n, true);
            return true;
        }
        notoriety = Math.min(1f, notoriety + 0.08f);
        
        float ce = courageEff(n, n.groupSize);
        if (ce > 0.55f && n.maturity >= 0.9f) n.anger = Math.max(n.anger, 0.9f);
        else n.fear = Math.max(n.fear, 0.9f);
        n.alarm = 1f;
        n.interrupt = true;
        reactToAttack(n, false);
        return false;
    }

    
    private void reactToAttack(N victim, boolean killed) {
        for (N o : list) {
            if (o == victim || o.dead) continue;
            float dx = World.wrapD(victim.x - o.x), dz = World.wrapD(victim.z - o.z);
            float d = (float) Math.sqrt(dx*dx + dz*dz);
            if (d > 45f) continue;
            boolean sameGroup = o.groupSize > 1 && Math.abs(World.wrapD(o.grpCx - victim.x)) < 20f
                                && Math.abs(World.wrapD(o.grpCz - victim.z)) < 20f;
            float close = sameGroup ? 1f : Math.max(0.35f, 1f - d / 45f);
            o.alarm = Math.max(o.alarm, 0.8f * close + 0.2f);
            o.grudge = Math.max(o.grudge, (killed ? 0.8f : 0.5f) * close);
            float ce = courageEff(o, Math.max(2, o.groupSize));
            if (ce > 0.5f && o.maturity >= 0.9f) {
                o.anger = Math.max(o.anger, (killed ? 0.75f : 0.65f) * close);
                o.fear = Math.min(o.fear, 0.3f);
            } else {
                o.fear = Math.max(o.fear, (killed ? 0.85f : 0.7f) * close);
            }
            if (o.maturity < 0.9f) o.fear = Math.max(o.fear, 0.85f);   
            o.lastSeenX = lastPx; o.lastSeenZ = lastPz;
            o.interrupt = true;
        }
    }

    private float courageEff(N n, int groupSize) {
        float base = 0.30f + 0.45f * n.courageBase + (n.male ? 0.10f : 0f);
        float allies = Math.min(3, Math.max(0, groupSize - 1)) * 0.14f;
        float c = base + allies - notoriety * 0.10f;
        if (n.maturity < 0.9f) c -= 0.45f;
        return clamp(c, 0f, 1f);
    }

    public static class Env {
        public float[] fireX = new float[4], fireZ = new float[4];
        public int fireCount = 0;
        public float[] buildX = new float[6], buildZ = new float[6];
        public int buildCount = 0;
    }

    
    
    

    public void update(float dt, float px, float py, float pz, float playerSpeed,
                       boolean playerArmed, float playerYaw, boolean isNight,
                       Ground terr, World world, Env env) {
        lastPx = px; lastPy = py; lastPz = pz; lastPYaw = playerYaw;
        notoriety = Math.max(0f, notoriety - dt * 0.0015f);

        groupT -= dt;
        if (groupT <= 0f) { groupT = 0.4f; updateGroups(); }

        for (int i = list.size() - 1; i >= 0; i--) {
            N n = list.get(i);
            if (n.dead) {
                n.stateT += dt;
                if (!n.deathProcessed) {
                    n.deathProcessed = true;
                    n.throwAnim = 0f; n.throwPending = false;
                    releaseHeld(n, terr);
                    if (n.killedByPlayer) {
                        if (onKilledByPlayer != null) onKilledByPlayer.onKill(n.x, n.y, n.z);
                        playerKillCount++;
                    }
                }
                if (n.stateT > 60f || n.harvestLeft <= 0) list.remove(i);
                continue;
            }
            updateAI(n, dt, px, py, pz, playerSpeed, playerArmed, playerYaw, isNight, terr, world, env);
            n.hitFlash = Math.max(0f, n.hitFlash - dt * 2.5f);
            float dx = World.wrapD(n.x - px), dz = World.wrapD(n.z - pz);
            if (dx*dx + dz*dz > 100f*100f) { releaseHeld(n, terr); list.remove(i); }
        }
        updateLoose(dt, px, py, pz, terr);
    }

    private void updateAI(N n, float dt, float px, float py, float pz,
                          float playerSpeed, boolean playerArmed, float playerYaw, boolean isNight,
                          Ground terr, World world, Env env) {
        n.stateT += dt;
        n.breathe += dt * 1.4f;
        n.attackCd = Math.max(0f, n.attackCd - dt);
        n.attackAnim = Math.max(0f, n.attackAnim - dt * 2.5f);
        n.callAnim = Math.max(0f, n.callAnim - dt * 0.7f);
        n.callCd = Math.max(0f, n.callCd - dt);
        n.throwCd = Math.max(0f, n.throwCd - dt);
        n.boredT = Math.max(0f, n.boredT - dt);
        n.roleT -= dt;
        if (!n.seeded) { n.seeded = true; if (n.wid < 0) seedLoose(n, terr); }

        perceive(n, dt, px, pz, playerSpeed, playerArmed, playerYaw, env);
        accumulate(n, dt, playerSpeed, playerArmed, isNight);

        n.decideT -= dt;
        if (n.decideT <= 0f || n.interrupt) {
            n.decideT = 0.35f + rng.nextFloat() * 0.35f;
            if (n.interrupt || n.stateT >= n.minT) decide(n, isNight);
            n.interrupt = false;
        }

        act(n, dt, px, py, pz, playerYaw, terr, world);
        separate(n, dt, world);
        updateThrow(n, dt, terr);
        updatePosture(n, dt);
        n.curio = n.curiosity;
        n.wary = n.alarm;

        
        Pisada.top = terr;
        float nuevoSuelo = terr.at(n.x, n.z, n.y);
        if (n.saltando) {
            n.saltoVy -= 15f * dt;
            n.y += n.saltoVy * dt;
            if (n.saltoVy <= 0f && n.y <= nuevoSuelo) {
                n.y = nuevoSuelo; n.saltando = false; n.saltoVy = 0f;
            }
        } else if (nuevoSuelo > n.y + 0.45f && nuevoSuelo <= n.y + Pisada.SALTO_MAX) {
            n.saltando = true; n.saltoVy = 5.8f;
        } else if (nuevoSuelo > n.y + Pisada.SALTO_MAX) {
            // pared (arbol, roca alta, construccion): no se sube de golpe; el movimiento ya la bloquea
        } else if (nuevoSuelo < n.y - 0.5f) {
            n.saltando = true; n.saltoVy = 0f;               // el suelo bajo: cae, no se teletransporta
        } else {
            n.y = nuevoSuelo;
        }
    }

    
    
    
    private void perceive(N n, float dt, float px, float pz, float playerSpeed,
                          boolean playerArmed, float playerYaw, Env env) {
        n.pdx = World.wrapD(px - n.x);
        n.pdz = World.wrapD(pz - n.z);
        n.pd = (float) Math.sqrt(n.pdx*n.pdx + n.pdz*n.pdz);

        float gaze = n.yaw + n.headYaw;
        float dot = (n.pdx * (float) Math.sin(gaze) + n.pdz * (float) Math.cos(gaze)) / Math.max(n.pd, 0.01f);
        n.sees = n.pd < 30f && (dot > 0.25f || n.pd < 5f);
        n.hears = n.pd < 9f + playerSpeed * 2f;
        n.noticed = n.sees || n.hears;

        
        float pfx = (float) Math.sin(playerYaw), pfz = (float) Math.cos(playerYaw);
        float toMeX = -n.pdx / Math.max(n.pd, 0.01f), toMeZ = -n.pdz / Math.max(n.pd, 0.01f);
        n.playerFacingMe = (toMeX * pfx + toMeZ * pfz) > 0.55f;

        if (n.sees) { n.lostT = 0f; n.lastSeenX = px; n.lastSeenZ = pz; }
        else {
            n.lostT += dt;
            if (n.lostT > 10f) n.studyT = 0f;     
        }

        
        n.fireNear = false;
        if (env != null) {
            float best = 8f * 8f;
            for (int i = 0; i < env.fireCount; i++) {
                float ddx = World.wrapD(env.fireX[i] - n.x), ddz = World.wrapD(env.fireZ[i] - n.z);
                float d2 = ddx*ddx + ddz*ddz;
                if (d2 < best) {
                    best = d2; n.fireNear = true;
                    float dd = (float) Math.sqrt(d2) + 0.01f;
                    n.fireAx = -ddx / dd; n.fireAz = -ddz / dd;
                }
            }
        }
    }

    private void accumulate(N n, float dt, float playerSpeed, boolean playerArmed, boolean isNight) {
        float prox = clamp(1f - n.pd / 24f, 0f, 1f);

        
        if (n.sees) {
            float k = Math.min(1f, dt * (0.25f + prox * 0.9f));
            n.armedMem += ((playerArmed ? 1f : 0f) - n.armedMem) * k;
        }
        if (n.noticed) n.moveMem += (playerSpeed - n.moveMem) * Math.min(1f, dt * 1.5f);

        
        float dArmed = n.armedMem * (0.25f + 0.75f * prox);
        float dRun = clamp((n.moveMem - 3f) / 4f, 0f, 1f) * (0.3f + 0.7f * prox);
        float dClose = n.pd < 3.5f ? (1f - n.pd / 3.5f) : 0f;
        float target = dArmed * 0.75f + dRun * 0.55f + dClose * 0.35f
                     + notoriety * 0.35f * (n.noticed ? 1f : 0.3f);
        if (isNight) target *= 1.15f;
        if (n.fireNear) target = Math.max(target, 0.4f);
        target = clamp(target, 0f, 1f);

        if (n.noticed || n.fireNear) {
            float diff = target - n.alarm;
            if (diff > 0f) n.alarm += diff * Math.min(1f, dt * (0.25f + target));   
            else           n.alarm += diff * Math.min(1f, dt * 0.08f);              
        } else {
            n.alarm -= dt * 0.04f;
        }

        
        if (n.sees && n.armedMem < 0.3f && n.moveMem < 1.2f && n.pd < 20f)
            n.trust += dt * 0.03f;
        else if (n.armedMem > 0.4f || n.moveMem > 3f)
            n.trust -= dt * 0.08f;
        n.trust = clamp(n.trust, 0f, 1f - notoriety);

        
        float curTarget = 0f;
        if (n.sees) {
            float watched = clamp(n.studyT / 6f, 0f, 1f);
            curTarget = clamp((0.35f + 0.5f * n.trust + (n.maturity < 0.9f ? 0.15f : 0f)) * (0.4f + 0.6f * watched)
                              - n.alarm * 1.2f, 0f, 1f);
        }
        n.curiosity += (curTarget - n.curiosity) * Math.min(1f, dt * 0.4f);
        if (n.state == STUDY || n.state == ALERT || n.state == STALK || n.state == APPROACH)
            if (n.sees) n.studyT += dt;

        
        float ce = courageEff(n, n.groupSize);
        if (n.alarm > 0.55f) {
            float pressure = (n.alarm - 0.55f) / 0.45f;
            n.fear += pressure * (1f - ce) * dt * 0.5f;
            float provocation = Math.max(n.grudge, notoriety);
            n.anger += pressure * ce * provocation * dt * 0.6f;
        }

        
        if (n.groupSize > 1) {
            float ga = n.grpAlarm * 0.9f;
            if (ga > n.alarm) n.alarm += (ga - n.alarm) * Math.min(1f, dt * 0.7f);
            float gf = n.grpFear * 0.85f;
            if (gf > n.fear) n.fear += (gf - n.fear) * Math.min(1f, dt * 1.0f);
            float gan = n.grpAnger * 0.7f;
            if (n.maturity >= 0.9f && gan > n.anger) n.anger += (gan - n.anger) * Math.min(1f, dt * 0.6f);
        }

        
        n.fear -= dt * (n.noticed ? 0.02f : 0.06f) + dt * 0.08f * clamp((n.pd - 12f) / 20f, 0f, 1f);
        n.anger -= dt * 0.015f;
        n.grudge -= dt * 0.003f;
        n.alarm = clamp(n.alarm, 0f, 1f);
        n.fear = clamp(n.fear, 0f, 1f);
        n.anger = clamp(n.anger, 0f, 1f);
        n.grudge = clamp(n.grudge, 0f, 1f);
    }

    
    
    
    private void updateGroups() {
        int c = list.size();
        for (int i = 0; i < c; i++) gid[i] = i;
        boolean ch = true;
        for (int it = 0; ch && it <= c; it++) {
            ch = false;
            for (int i = 0; i < c; i++) {
                N a = list.get(i);
                if (a.dead) continue;
                for (int j = i + 1; j < c; j++) {
                    N b = list.get(j);
                    if (b.dead) continue;
                    float dx = World.wrapD(b.x - a.x), dz = World.wrapD(b.z - a.z);
                    if (dx*dx + dz*dz < GROUP_R2) {
                        int m = Math.min(gid[i], gid[j]);
                        if (gid[i] != m) { gid[i] = m; ch = true; }
                        if (gid[j] != m) { gid[j] = m; ch = true; }
                    }
                }
            }
        }
        for (int i = 0; i < c; i++) {
            gSize[i] = 0; gSig[i] = 0; gCx[i] = 0f; gCz[i] = 0f;
            gAlarm[i] = 0f; gFear[i] = 0f; gAnger[i] = 0f; gNoticed[i] = false; gLeader[i] = null;
        }
        for (int i = 0; i < c; i++) {
            N n = list.get(i);
            if (n.dead) continue;
            int r = gid[i];
            N ref = list.get(r);
            gSize[r]++;
            gSig[r] += n.seed * 31 + 1;
            gCx[r] += World.wrapD(n.x - ref.x);
            gCz[r] += World.wrapD(n.z - ref.z);
            gAlarm[r] = Math.max(gAlarm[r], n.alarm);
            gFear[r] = Math.max(gFear[r], n.fear);
            if (n.maturity >= 0.9f) gAnger[r] = Math.max(gAnger[r], n.anger);
            if (n.noticed) gNoticed[r] = true;
            if (gLeader[r] == null || n.seed < gLeader[r].seed) gLeader[r] = n;
        }
        
        for (int r = 0; r < c; r++) {
            if (gSize[r] < 2) continue;
            boolean need = false;
            for (int i = 0; i < c; i++) {
                if (gid[i] != r) continue;
                N m = list.get(i);
                if (!m.dead && (m.grpSig != gSig[r] || m.roleT <= 0f)) { need = true; break; }
            }
            if (!need) continue;
            int appr = -1, wat = -1;
            float bestA = -9f, bestW = -9f;
            for (int i = 0; i < c; i++) {
                if (gid[i] != r) continue;
                N m = list.get(i);
                if (m.dead) continue;
                float sa = courageEff(m, gSize[r]) + (m.maturity >= 0.9f ? 0f : -2f);
                if (sa > bestA) { bestA = sa; appr = i; }
            }
            for (int i = 0; i < c; i++) {
                if (gid[i] != r || i == appr) continue;
                N m = list.get(i);
                if (m.dead) continue;
                float sw = m.vigil + (m.maturity >= 0.9f ? 0f : -2f);
                if (sw > bestW) { bestW = sw; wat = i; }
            }
            float rt = 18f + rng.nextFloat() * 14f;
            for (int i = 0; i < c; i++) {
                if (gid[i] != r) continue;
                N m = list.get(i);
                if (m.dead) continue;
                m.role = (i == appr) ? ROLE_APPROACH : (i == wat ? ROLE_WATCH : ROLE_LAG);
                m.roleT = rt;
                m.grpSig = gSig[r];
            }
        }
        for (int i = 0; i < c; i++) {
            N n = list.get(i);
            if (n.dead) continue;
            int r = gid[i];
            n.groupSize = Math.max(1, gSize[r]);
            if (n.groupSize < 2) { n.role = ROLE_NONE; n.leader = null; n.grpSig = 0; }
            else n.leader = gLeader[r];
            N ref = list.get(r);
            n.grpCx = World.wrapP(ref.x + gCx[r] / n.groupSize);
            n.grpCz = World.wrapP(ref.z + gCz[r] / n.groupSize);
            n.grpAlarm = gAlarm[r]; n.grpFear = gFear[r]; n.grpAnger = gAnger[r];
            n.grpNoticed = gNoticed[r];
        }
    }

    
    
    
    private float studyNeed(N n) {
        return 3f + (n.seed % 4) + (n.armedMem > 0.3f ? 3f : 0f);
    }

    private float stopDist(N n) {
        float base;
        if (n.trust > 0.6f && n.armedMem < 0.2f) base = 2.4f;
        else if (n.armedMem > 0.3f) base = 8f;
        else base = 4.5f;
        return base + n.alarm * 4f;
    }

    private void decide(N n, boolean isNight) {
        boolean calm = n.alarm < 0.3f && n.fear < 0.3f && n.anger < 0.3f;
        float fleeThr = 0.6f + (n.role == ROLE_LAG ? -0.15f : (n.role == ROLE_APPROACH ? 0.1f : 0f));

        
        if (n.fear >= fleeThr && n.fear >= n.anger) { setState(n, FLEE); return; }

        
        if (n.anger >= 0.6f) {
            boolean charger = n.role == ROLE_APPROACH || n.role == ROLE_NONE;
            if (charger && n.pd < 30f) {
                
                if (n.playerFacingMe && n.pd > 5f) {
                    if (n.state != STALK) n.flank = rng.nextBoolean() ? 1f : -1f;
                    setState(n, STALK); return;
                }
                setState(n, ATTACK); return;
            }
            setState(n, ALERT); return;
        }

        
        if (n.alarm >= 0.5f) { setState(n, ALERT); return; }

        
        if (n.state == MANIP && calm) return;

        
        if (n.wid >= 0 && n.wJob != WorldAI.J_IDLE && n.alarm < 0.25f && n.fear < 0.25f && n.anger < 0.25f
            && (n.pd > 12f || !n.noticed)) { setState(n, WORK); return; }

        boolean engaged = n.noticed || (n.grpNoticed && n.groupSize > 1 && n.pd < 30f);
        if (engaged && n.boredT <= 0f) {
            if (n.groupSize > 1) {
                if (n.role == ROLE_WATCH) { setState(n, ALERT); return; }
                if (n.role == ROLE_LAG)   { setState(n, STUDY); return; }
            }
            if (n.sees) {
                if (n.studyT < studyNeed(n)) { setState(n, STUDY); return; }
                if (n.alarm >= 0.22f && n.curiosity > 0.3f && n.pd > stopDist(n)) {
                    setState(n, STALK); return;
                }
                if (n.curiosity >= 0.4f && n.pd > stopDist(n)) { setState(n, APPROACH); return; }
                
                if (n.state == STUDY && n.stateT > 12f) { n.boredT = 25f; n.studyT = 0f; }
                else { setState(n, STUDY); return; }
            } else if (n.noticed) {
                setState(n, ALERT); return;      
            }
        }

        
        if (n.state == REST) {
            if (n.stateT > 4f + (n.seed % 5)) setState(n, IDLE);
            return;
        }
        if (n.state == STUDY || n.state == ALERT || n.state == STALK || n.state == APPROACH) {
            setState(n, IDLE);      
        }

        float r = rng.nextFloat();
        if (calm && n.wid < 0) {
            if (n.hold < 0 && r < 0.30f) {
                Loose l = nearestLoose(n, 14f);
                if (l != null) { startManip(n, l); return; }
            } else if (n.hold >= 0 && r < 0.22f) {
                beginExamine(n); return;
            }
        }

        
        if (n.groupSize > 1 && n.leader != null && n.leader != n && !n.leader.dead) {
            N ld = n.leader;
            float ldx = World.wrapD(ld.x - n.x), ldz = World.wrapD(ld.z - n.z);
            float dl = (float) Math.sqrt(ldx*ldx + ldz*ldz);
            float ang = (n.seed % 628) / 100f;
            float rad = 2f + (n.seed % 3);
            if (ld.state == WALK) {
                n.targetX = World.wrapP(ld.targetX + (float) Math.cos(ang) * rad);
                n.targetZ = World.wrapP(ld.targetZ + (float) Math.sin(ang) * rad);
                setState(n, WALK); return;
            }
            if (dl > 7f) {
                n.targetX = World.wrapP(ld.x + (float) Math.cos(ang) * rad);
                n.targetZ = World.wrapP(ld.z + (float) Math.sin(ang) * rad);
                setState(n, WALK); return;
            }
            setState(n, (ld.state == REST || r < 0.25f) ? REST : IDLE);
            return;
        }

        float wanderP = isNight ? 0.65f : 0.5f;
        if (r < wanderP) {
            for (int k = 0; k < 5; k++) {
                float a = rng.nextFloat() * 6.2832f;
                float rr = 4f + rng.nextFloat() * 22f;
                float tx = World.wrapP(n.homeX + (float) Math.cos(a) * rr);
                float tz = World.wrapP(n.homeZ + (float) Math.sin(a) * rr);
                float dx = World.wrapD(tx - n.x), dz = World.wrapD(tz - n.z);
                if (dx*dx + dz*dz > 6f) { n.targetX = tx; n.targetZ = tz; break; }
            }
            setState(n, WALK);
        } else if (r < wanderP + 0.12f) {
            setState(n, REST);
        } else {
            setState(n, IDLE);
        }
    }

    private void setState(N n, int s) {
        if (n.state == s) return;
        if (n.state == MANIP && s != MANIP) cancelManip(n);
        n.state = s;
        n.stateT = 0f;
        if (s == FLEE && n.fear > 0.7f && n.callCd <= 0f) callOut(n, false);
        if (s == ATTACK && n.callCd <= 0f) callOut(n, true);
        switch (s) {
            case STUDY: n.minT = 1.5f; break;
            case ALERT: n.minT = 1.2f; break;
            case FLEE:  n.minT = 2.0f; break;
            case ATTACK: n.minT = 1.0f; break;
            case STALK: n.minT = 1.5f; break;
            default: n.minT = 0.8f; break;
        }
    }

    
    
    
    private void act(N n, float dt, float px, float py, float pz, float playerYaw,
                     Ground terr, World world) {
        
        if (n.fireNear && n.state != ATTACK && n.state != FLEE) {
            n.vx += n.fireAx * dt * 3.5f;
            n.vz += n.fireAz * dt * 3.5f;
        }
        boolean carrying = n.hold >= 0;
        switch (n.state) {
            case IDLE:
                stop(n, dt, world, 5f);
                glance(n, dt, py);
                break;

            case WALK: {
                float tx = World.wrapD(n.targetX - n.x), tz = World.wrapD(n.targetZ - n.z);
                float td = (float) Math.sqrt(tx*tx + tz*tz);
                if (td < 0.8f || n.stateT > 12f) { setState(n, IDLE); break; }
                steer(n, tx / td, tz / td, carrying ? 0.9f : 1.2f, dt, world, 3f, true);
                glance(n, dt, py);
                break;
            }

            case REST:
                n.vx = 0f; n.vz = 0f;
                n.moveAmt += (0f - n.moveAmt) * Math.min(1f, dt * 4f);
                glance(n, dt, py);
                break;

            case STUDY: {
                
                float ring = (n.role == ROLE_LAG && n.groupSize > 1) ? 17f : 0f;
                float minD = n.armedMem > 0.3f ? 5.5f : 2.5f;
                if (ring > 0f && n.pd < ring - 2.5f) retreat(n, dt, world, 1.0f);
                else if (n.pd < minD) retreat(n, dt, world, 0.8f);
                else stop(n, dt, world, 5f);
                faceAndTrack(n, dt, py, 3f);
                break;
            }

            case ALERT: {
                float minD = n.role == ROLE_WATCH ? 10f : (n.armedMem > 0.3f ? 6f : 3f);
                if (n.pd < minD) retreat(n, dt, world, 0.9f);
                else if (n.role == ROLE_WATCH && n.pd > 15f && n.groupSize > 1)
                    steer(n, n.pdx / n.pd, n.pdz / n.pd, 1.0f, dt, world, 3f, false);
                else stop(n, dt, world, 5f);
                faceAndTrack(n, dt, py, 3f);
                
                if (throwAtPlayer && carrying && n.manip == MP_NONE && n.sees && n.alarm > 0.6f
                    && n.pd > 6f && n.pd < 18f && n.throwCd <= 0f) {
                    n.throwCd = 6f + rng.nextFloat() * 4f;
                    n.warnThrow = true; n.manip = MP_WINDUP; n.manipT = 0f;
                    setState(n, MANIP);
                }
                
                if (n.sees && n.pd < 22f && (n.alarm >= 0.65f || n.anger >= 0.4f)
                    && n.callCd <= 0f && n.stateT > 0.5f) callOut(n, n.anger >= 0.4f);
                if (n.stateT > 4f) n.decideT = 0f;
                break;
            }

            case APPROACH: {
                float stopD = stopDist(n);
                if (n.pd <= stopD) { n.studyT = studyNeed(n) * 0.5f; setState(n, STUDY); break; }
                if (n.stateT > 12f) { setState(n, IDLE); break; }
                steer(n, n.pdx / n.pd, n.pdz / n.pd, carrying ? 1.2f : 1.6f, dt, world, 3.2f, true);
                headToward(n, dt, py, 3f, 0.5f);
                break;
            }

            case STALK: {
                float burst = (float) Math.sin(n.stateT * 2.2f + n.seed) > -0.3f ? 1f : 0.15f;
                float tx, tz;
                if (n.anger >= 0.6f) {
                    
                    float pfx = (float) Math.sin(playerYaw), pfz = (float) Math.cos(playerYaw);
                    float gx = n.pdx - pfx * 4f + pfz * n.flank * 4f;
                    float gz = n.pdz - pfz * 4f - pfx * n.flank * 4f;
                    float gd = Math.max(0.01f, (float) Math.sqrt(gx*gx + gz*gz));
                    tx = gx / gd; tz = gz / gd;
                    steer(n, tx, tz, 1.0f * burst, dt, world, 3.5f, false);
                } else {
                    if (n.pd <= stopDist(n)) { n.studyT = studyNeed(n) * 0.5f; setState(n, STUDY); break; }
                    steer(n, n.pdx / n.pd, n.pdz / n.pd, 0.9f * burst, dt, world, 3.5f, false);
                }
                faceAndTrack(n, dt, py, 2.5f);
                if (n.stateT > 14f) setState(n, IDLE);
                break;
            }

            case ATTACK: {
                if (n.pd > 30f) { setState(n, ALERT); break; }
                faceAndTrack(n, dt, py, 6f);
                if (n.pd > 2.3f) {
                    steer(n, n.pdx / n.pd, n.pdz / n.pd, 3.4f, dt, world, 2.6f, false);
                } else {
                    stop(n, dt, world, 3f);
                    if (n.attackCd <= 0f) {
                        n.attackCd = 1.5f;
                        n.attackAnim = 1f;
                        if (onAttack != null) onAttack.onAttack(n.x, n.y, n.z);
                    }
                }
                break;
            }

            case FLEE: {
                float ll = Math.max(n.pd, 0.01f);
                float dx = -n.pdx / ll, dz = -n.pdz / ll;
                
                if (n.groupSize > 1) {
                    float gx = World.wrapD(n.grpCx - n.x), gz = World.wrapD(n.grpCz - n.z);
                    float gd = (float) Math.sqrt(gx*gx + gz*gz);
                    if (gd > 10f) { dx = dx * 0.7f + gx / gd * 0.3f; dz = dz * 0.7f + gz / gd * 0.3f; }
                }
                float l2 = Math.max(0.01f, (float) Math.sqrt(dx*dx + dz*dz));
                steer(n, dx / l2, dz / l2, n.maturity < 0.9f ? 4.5f : 5.5f, dt, world, 2.4f, true);
                headToward(n, dt, py, 3f, 0f);
                if (n.stateT > 5f && !n.sees && n.pd > 24f) n.decideT = 0f;
                break;
            }

            case MANIP:
                actManip(n, dt, py, terr, world);
                break;

            case WORK:
                actWork(n, dt, py, terr, world);
                break;
        }
    }

    
    private void steer(N n, float dirx, float dirz, float speed, float dt, World world, float gait, boolean faceVel) {
        float k = Math.min(1f, dt * 3f);
        n.vx += (dirx * speed - n.vx) * k;
        n.vz += (dirz * speed - n.vz) * k;
        moveNativo(n, n.vx * dt, n.vz * dt, world);
        float sp = (float) Math.sqrt(n.vx*n.vx + n.vz*n.vz);
        if (faceVel && sp > 0.1f) turnTo(n, (float) Math.atan2(n.vx, n.vz), 7f, dt);
        n.moveAmt += (Math.min(1f, sp / Math.max(speed, 0.5f)) - n.moveAmt) * Math.min(1f, dt * 5f);
        n.walkPhase += dt * sp * gait;
    }

    private void stop(N n, float dt, World world, float fr) {
        n.vx *= Math.max(0f, 1f - dt * fr);
        n.vz *= Math.max(0f, 1f - dt * fr);
        moveNativo(n, n.vx * dt, n.vz * dt, world);
        n.moveAmt += (0f - n.moveAmt) * Math.min(1f, dt * 6f);
    }

    
    private void retreat(N n, float dt, World world, float speed) {
        float ll = Math.max(n.pd, 0.01f);
        steer(n, -n.pdx / ll, -n.pdz / ll, speed, dt, world, 3f, false);
    }

    private void turnTo(N n, float wantYaw, float rate, float dt) {
        float rel = wrapAng(wantYaw - n.yaw);
        n.yaw += rel * Math.min(1f, dt * rate);
    }

    
    private void faceAndTrack(N n, float dt, float py, float bodyRate) {
        float want = wrapAng((float) Math.atan2(n.pdx, n.pdz) - n.yaw);
        n.headYaw += (clamp(want, -1.3f, 1.3f) - n.headYaw) * Math.min(1f, dt * 4f);
        if (Math.abs(want) > 0.9f || n.state == ATTACK) turnTo(n, (float) Math.atan2(n.pdx, n.pdz), bodyRate, dt);
        float pitch = (float) Math.atan2(py - (n.y + 0.9f), Math.max(n.pd, 0.5f));
        n.headPitch += (clamp(pitch, -0.6f, 0.6f) - n.headPitch) * Math.min(1f, dt * 4f);
    }

    
    private void headToward(N n, float dt, float py, float rate, float amount) {
        float want = wrapAng((float) Math.atan2(n.pdx, n.pdz) - n.yaw) * amount;
        n.headYaw += (clamp(want, -1.3f, 1.3f) - n.headYaw) * Math.min(1f, dt * rate);
        n.headPitch += (0f - n.headPitch) * Math.min(1f, dt * 3f);
    }

    
    private void glance(N n, float dt, float py) {
        if (n.noticed && n.sees && ((int) (n.stateT * 0.6f + n.seed)) % 3 != 0) {
            headToward(n, dt, py, 2.5f, 1f);
        } else {
            n.headYaw += (0f - n.headYaw) * Math.min(1f, dt * 2f);
            n.headPitch += (0f - n.headPitch) * Math.min(1f, dt * 2f);
        }
    }

    private void separate(N n, float dt, World world) {
        for (N o : list) {
            if (o == n || o.dead) continue;
            float dx = World.wrapD(n.x - o.x), dz = World.wrapD(n.z - o.z);
            float d2 = dx*dx + dz*dz;
            if (d2 < 1.0f && d2 > 0.0001f) {
                float d = (float) Math.sqrt(d2);
                moveNativo(n, dx / d * dt * 1.5f, dz / d * dt * 1.5f, world);
            }
        }
    }

    
    
    
    private void seedLoose(N n, Ground terr) {
        int near = 0;
        for (Loose l : loose) {
            float dx = World.wrapD(l.x - n.homeX), dz = World.wrapD(l.z - n.homeZ);
            if (dx*dx + dz*dz < 12f*12f) near++;
        }
        for (int k = near; k < 3 && loose.size() < MAX_LOOSE; k++) {
            float a = rng.nextFloat() * 6.2832f;
            float r = 3f + rng.nextFloat() * 7f;
            float lx = World.wrapP(n.homeX + (float) Math.cos(a) * r);
            float lz = World.wrapP(n.homeZ + (float) Math.sin(a) * r);
            float ly = terr.at(lx, lz, n.y) + 0.03f;
            addLoose(lx, ly, lz, rng.nextFloat() < 0.6f ? PROP_ROCK : PROP_STICK);
        }
    }

    private Loose nearestLoose(N n, float maxD) {
        Loose best = null;
        float bd = maxD * maxD;
        for (Loose l : loose) {
            if (l.flying || l.claim != null) continue;
            float dx = World.wrapD(l.x - n.x), dz = World.wrapD(l.z - n.z);
            float d2 = dx*dx + dz*dz;
            if (d2 < bd) { bd = d2; best = l; }
        }
        return best;
    }

    private void startManip(N n, Loose l) {
        l.claim = n;
        n.target = l;
        n.manip = MP_GOTO;
        n.manipT = 0f;
        n.warnThrow = false;
        setState(n, MANIP);
    }

    private void beginExamine(N n) {
        n.manip = MP_RAISE;
        n.manipT = 0f;
        n.warnThrow = false;
        setState(n, MANIP);
    }

    private void cancelManip(N n) {
        if (n.target != null && n.target.claim == n) n.target.claim = null;
        n.target = null;
        n.manip = MP_NONE;
        n.manipT = 0f;
        n.warnThrow = false;
    }

    private void actManip(N n, float dt, float py, Ground terr, World world) {
        n.manipT += dt;
        switch (n.manip) {
            case MP_GOTO: {
                Loose l = n.target;
                if (l == null || l.flying || l.claim != n || n.stateT > 14f) { setState(n, IDLE); break; }
                float dx = World.wrapD(l.x - n.x), dz = World.wrapD(l.z - n.z);
                float d = (float) Math.sqrt(dx*dx + dz*dz);
                if (d < 0.80f * scaleOf(n) + 0.10f) { n.manip = MP_REACH; n.manipT = 0f; break; }
                steer(n, dx / d, dz / d, 1.2f, dt, world, 3f, true);
                headToward(n, dt, py, 3f, 0f);
                break;
            }
            case MP_REACH: {
                Loose l = n.target;
                if (l == null || l.flying) { setState(n, IDLE); break; }
                stop(n, dt, world, 6f);
                float dx = World.wrapD(l.x - n.x), dz = World.wrapD(l.z - n.z);
                turnTo(n, (float) Math.atan2(dx, dz), 5f, dt);
                n.headPitch += (-0.5f - n.headPitch) * Math.min(1f, dt * 4f);
                if (n.manipT > 0.7f) {
                    n.hold = l.type;
                    n.examineSpin = 0f;
                    loose.remove(l);
                    n.target = null;
                    n.manip = MP_RAISE; n.manipT = 0f;
                }
                break;
            }
            case MP_RAISE:
                stop(n, dt, world, 6f);
                n.headPitch += (0f - n.headPitch) * Math.min(1f, dt * 4f);   
                if (n.manipT > 0.5f) { n.manip = MP_EXAMINE; n.manipT = 0f; }
                break;
            case MP_EXAMINE: {
                stop(n, dt, world, 6f);
                n.examineSpin += dt * (1.5f + (n.seed % 3) * 0.4f);
                n.headPitch += ((float) Math.sin(n.examineSpin * 2f) * 0.06f - n.headPitch) * Math.min(1f, dt * 4f);
                n.headYaw += (((float) Math.sin(n.examineSpin) * 0.3f) - n.headYaw) * Math.min(1f, dt * 3f);
                if (n.manipT > 2.5f + (n.seed % 3)) {
                    float r = rng.nextFloat();
                    if (r < 0.40f) { n.warnThrow = false; n.manip = MP_WINDUP; n.manipT = 0f; }
                    else if (r < 0.70f) { n.manip = MP_PUTDOWN; n.manipT = 0f; }
                    else { setState(n, IDLE); }      
                }
                break;
            }
            case MP_WINDUP:
                stop(n, dt, world, 6f);
                if (n.warnThrow) faceAndTrack(n, dt, py, 6f);
                if (n.hold < 0 || n.throwAnim >= 0.70f) { n.manip = MP_THROW; n.manipT = 0f; }
                else if (n.throwAnim <= 0f && !n.throwPending) beginThrow(n, n.warnThrow);
                break;
            case MP_THROW:
                stop(n, dt, world, 6f);
                if (n.throwAnim <= 0f || n.manipT > 1.2f) { n.warnThrow = false; setState(n, IDLE); n.decideT = 0f; }
                break;
            case MP_PUTDOWN:
                stop(n, dt, world, 6f);
                n.headPitch += (-0.5f - n.headPitch) * Math.min(1f, dt * 4f);
                if (n.manipT > 0.8f) {
                    releaseHeld(n, terr, 0.78f * scaleOf(n));
                    setState(n, IDLE);
                }
                break;
            default:
                setState(n, IDLE);
        }
    }

    private void releaseHeld(N n, Ground terr) { releaseHeld(n, terr, 0.5f); }

    private void releaseHeld(N n, Ground terr, float dist) {
        if (n.hold < 0) return;
        float fx = (float) Math.sin(n.yaw), fz = (float) Math.cos(n.yaw);
        float lx = World.wrapP(n.x + fx * dist), lz = World.wrapP(n.z + fz * dist);
        addLoose(lx, terr.at(lx, lz, n.y) + 0.03f, lz, n.hold);
        n.hold = -1;
    }

    

    private void beginThrow(N n, boolean warn) {
        if (n.hold < 0 || n.throwAnim > 0f) return;
        n.throwAnim = 0.001f;
        n.throwPending = true;
        n.throwWarn = warn;
    }

    
    private void updateThrow(N n, float dt, Ground terr) {
        if (n.throwAnim <= 0f) return;
        n.throwAnim += dt * 1.1f;
        if (n.throwPending && n.throwAnim >= 0.70f) {
            n.throwPending = false;
            throwHeld(n, terr, n.throwWarn);
        }
        if (n.throwAnim >= 1f) { n.throwAnim = 0f; n.throwPending = false; }
    }

    private void throwHeld(N n, Ground terr, boolean warn) {
        if (n.hold < 0) return;
        float dxT, dzT;
        if (warn) {
            float ux = n.pdx / Math.max(n.pd, 0.01f), uz = n.pdz / Math.max(n.pd, 0.01f);
            float side = (rng.nextFloat() - 0.5f) * 7f;
            float shortBy = 1.5f + rng.nextFloat() * 3f;
            dxT = n.pdx - ux * shortBy - uz * side;
            dzT = n.pdz - uz * shortBy + ux * side;
        } else {
            float a = n.yaw + (rng.nextFloat() - 0.5f) * 1.6f;
            float d = 6f + rng.nextFloat() * 8f;
            dxT = (float) Math.sin(a) * d;
            dzT = (float) Math.cos(a) * d;
        }
        float dist = (float) Math.sqrt(dxT*dxT + dzT*dzT);
        
        float sc = scaleOf(n);
        float fx = (float) Math.sin(n.yaw), fz = (float) Math.cos(n.yaw);
        float shoulder = lerp(lerp(0.80f, 1.40f, n.up), 0.52f, n.crouch);
        float sx = n.x + fx * 0.60f * sc, sz = n.z + fz * 0.60f * sc, sy = n.y + sc * (shoulder + 0.05f);
        float gy = terr.at(World.wrapP(n.x + dxT), World.wrapP(n.z + dzT), n.y) + 0.1f;
        float T = 0.8f + dist * 0.05f;
        Loose l = new Loose();
        l.x = World.wrapP(sx); l.y = sy; l.z = World.wrapP(sz);
        l.vx = dxT / T; l.vz = dzT / T;
        l.vy = (gy - sy + 0.5f * G * T * T) / T;
        l.type = n.hold;
        l.flying = true;
        l.yaw = n.yaw;
        loose.add(l);
        n.hold = -1;
        if (onThrowEvent != null) onThrowEvent.onThrow(l.x, l.y, l.z);
    }

    
    private void callOut(N n, boolean angry) {
        n.callAnim = 1f;
        n.callCd = 6f + rng.nextFloat() * 4f;
        if (onCall != null) onCall.onCall(n.x, n.y, n.z, angry);
        for (N o : list) {
            if (o == n || o.dead) continue;
            float dx = World.wrapD(n.x - o.x), dz = World.wrapD(n.z - o.z);
            if (dx*dx + dz*dz < 30f*30f) o.alarm = Math.max(o.alarm, 0.35f);
        }
    }

    
    private static float scaleOf(N n) {
        if (n.maturity < 0.5f) return 0.40f + 0.60f * n.maturity;
        if (n.maturity < 1f)   return 0.70f + 0.30f * ((n.maturity - 0.5f) / 0.5f);
        return n.male ? 1.0f : 0.92f;
    }

    private void updateLoose(float dt, float px, float py, float pz, Ground terr) {
        for (int i = loose.size() - 1; i >= 0; i--) {
            Loose l = loose.get(i);
            float fdx = World.wrapD(l.x - px), fdz = World.wrapD(l.z - pz);
            if (fdx*fdx + fdz*fdz > 130f*130f && l.claim == null) { loose.remove(i); continue; }
            if (!l.flying) continue;
            l.vy -= G * dt;
            l.x = World.wrapP(l.x + l.vx * dt);
            l.y += l.vy * dt;
            l.z = World.wrapP(l.z + l.vz * dt);
            l.yaw += dt * 8f;
            
            if (!l.hitDone && throwDamage > 0f && onThrowEvent != null) {
                float hdx = World.wrapD(l.x - px), hdz = World.wrapD(l.z - pz);
                if (hdx*hdx + hdz*hdz < 0.5f && Math.abs(l.y - (py - 0.8f)) < 1.0f) {
                    l.hitDone = true;
                    onThrowEvent.onThrowHit(l.x, l.y, l.z, throwDamage);
                    l.vx *= 0.1f; l.vz *= 0.1f;
                }
            }
            float gy = terr.at(l.x, l.z, l.y + 0.5f) + 0.03f;
            if (l.y <= gy && l.vy < 0f) {
                l.y = gy;
                if (Math.abs(l.vy) > 2.5f) { l.vy = -l.vy * 0.3f; l.vx *= 0.5f; l.vz *= 0.5f; }
                else { l.flying = false; l.vx = l.vy = l.vz = 0f; l.hitDone = false; }
            }
        }
    }

    
    
    
    private void updatePosture(N n, float dt) {
        boolean holding = n.hold >= 0;
        float tUp = 0f, tCrouch = 0f, tReach = 0f, tExam = 0f;
        switch (n.state) {
            case WORK: {
                int j = n.wJob;
                if (n.wPhase == 0) { tUp = holding ? 0.40f : 0f; break; }
                switch (j) {
                    case WorldAI.J_STICKS: case WorldAI.J_BERRIES: case WorldAI.J_STONES: case WorldAI.J_LEAVES:
                    case WorldAI.J_DEPOSIT:
                        tUp = 0.10f; tCrouch = 0.5f; tReach = 1f; break;
                    case WorldAI.J_WOOD: case WorldAI.J_BUILD: case WorldAI.J_GUARD: tUp = 0.95f; break;
                    case WorldAI.J_HUNT:  tUp = 1f; break;
                    case WorldAI.J_SOCIAL: tUp = 0.75f; break;
                    case WorldAI.J_REST: case WorldAI.J_EAT: tUp = 0.30f; tCrouch = 0.6f; break;
                    default: break;
                }
                break;
            }
            case IDLE:     tUp = holding ? 0.35f : 0f; break;
            case WALK:     tUp = holding ? 0.40f : 0f; break;           
            case REST:     tUp = 0.30f; tCrouch = 0.6f; break;
            case STUDY:    tUp = (n.armedMem > 0.35f || n.alarm > 0.3f) ? 1f : 0.45f; break;
            case ALERT:    tUp = 1f; break;
            case APPROACH: tUp = holding ? 0.40f : 0f; break;
            case STALK:    tUp = 0f; tCrouch = 1f; break;
            case ATTACK:   tUp = 1f; break;
            case FLEE:     tUp = holding ? 0.30f : 0f; break;
            case MANIP:
                switch (n.manip) {
                    case MP_GOTO:    tUp = 0f; break;
                    case MP_REACH:   tUp = 0.10f; tCrouch = 0.5f; tReach = 1f; break;
                    case MP_RAISE:   tUp = 0.60f; tExam = 1f; break;
                    case MP_EXAMINE: tUp = 0.70f; tExam = 1f; break;
                    case MP_WINDUP:  case MP_THROW: tUp = 1f; break;
                    case MP_PUTDOWN: tUp = 0.10f; tCrouch = 0.5f; tReach = 1f; break;
                    default: break;
                }
                break;
        }
        
        if (n.throwAnim > 0f) tUp = 1f;

        float k = Math.min(1f, dt * 3f);
        n.up += (tUp - n.up) * k;
        n.crouch += (tCrouch - n.crouch) * k;
        n.reach += (tReach - n.reach) * Math.min(1f, dt * 6f);
        n.examine += (tExam - n.examine) * Math.min(1f, dt * 5f);

        boolean display = n.state == ALERT && n.sees && n.pd < 22f && (n.alarm >= 0.65f || n.anger >= 0.4f);
        n.armRaise += ((display ? 1f : 0f) - n.armRaise) * Math.min(1f, dt * 4f);

        n.torsoLean = -0.30f * n.up;     
        n.pose = n.crouch > 0.5f ? POSE_CROUCH : (n.up > 0.55f ? POSE_ERECT : POSE_QUAD);
    }

    // ---------------------------------------------------------------------------------------------
    //  Cuerpo 3D del trabajo de tribu
    // ---------------------------------------------------------------------------------------------
    private void finishWork(N n, int ev, float val) {
        if (work != null) work.report(n, ev, val);
        n.wJob = WorldAI.J_IDLE;
        n.wPhase = 0;
        n.decideT = 0.3f;
        n.interrupt = true;
    }

    private N partnerOf(N n) {
        N best = null;
        float bd = 8f * 8f;
        for (N o : list) {
            if (o == n || o.dead || n.tribe < 0 || o.tribe != n.tribe) continue;
            float dx = World.wrapD(o.x - n.x), dz = World.wrapD(o.z - n.z);
            float d2 = dx * dx + dz * dz;
            if (d2 < bd) { bd = d2; best = o; }
        }
        return best;
    }

    private void actWork(N n, float dt, float py, Ground terr, World world) {
        int job = n.wJob;
        if (n.wid < 0 || job == WorldAI.J_IDLE) { stop(n, dt, world, 5f); glance(n, dt, py); return; }
        n.wT += dt;
        float sc = scaleOf(n);
        float tx = n.wX + 0.5f, tz = n.wZ + 0.5f;
        if (job == WorldAI.J_HUNT && work != null) {
            if (work.preyPos(n.wArg, tmpXZ)) { tx = tmpXZ[0]; tz = tmpXZ[1]; n.wLostT = 0f; }
            else {
                n.wLostT += dt;
                if (n.wLostT > 8f) { finishWork(n, WorldAI.EV_FAIL, 0f); return; }
            }
        }
        float dx = World.wrapD(tx - n.x), dz = World.wrapD(tz - n.z);
        float d = Math.max(0.01f, (float) Math.sqrt(dx * dx + dz * dz));
        boolean carrying = n.hold >= 0;
        float stopD;
        switch (job) {
            case WorldAI.J_BUILD:   stopD = 2.4f; break;
            case WorldAI.J_DEPOSIT: case WorldAI.J_EAT: stopD = 1.9f; break;
            case WorldAI.J_HUNT:    stopD = 1.6f; break;
            case WorldAI.J_REST: case WorldAI.J_SOCIAL: case WorldAI.J_GUARD: stopD = 0.9f; break;
            default:                stopD = 1.15f * sc + 0.1f; break;
        }
        if (n.wPhase == 1 && job == WorldAI.J_HUNT && d > stopD + 0.7f) n.wPhase = 0;   // la presa se alejo

        if (n.wPhase == 0) {
            if (d <= stopD) { n.wPhase = 1; n.wT = 0f; n.wSwingT = 0f; n.wSwings = 0; stop(n, dt, world, 6f); return; }
            n.wTravelT += dt;
            if (job != WorldAI.J_HUNT && n.wTravelT > 60f) { finishWork(n, WorldAI.EV_FAIL, 0f); return; }
            if (job == WorldAI.J_HUNT && n.wTravelT > 40f) { finishWork(n, WorldAI.EV_FAIL, 0f); return; }
            float spd = job == WorldAI.J_HUNT ? 3.6f : (carrying ? 1.0f : 1.35f);
            steer(n, dx / d, dz / d, spd, dt, world, 3f, true);
            headToward(n, dt, py, 3f, 0f);
            n.stuckT += dt;
            if (n.stuckT > 3f) {
                if (n.lastDist - d < 0.4f && job != WorldAI.J_HUNT) { finishWork(n, WorldAI.EV_FAIL, 0f); return; }
                n.lastDist = d; n.stuckT = 0f;
            }
            return;
        }

        // ---- fase 1: en el lugar ----
        stop(n, dt, world, 6f);
        float gy = terr.at(tx, tz, n.y);
        switch (job) {
            case WorldAI.J_STICKS: case WorldAI.J_BERRIES: case WorldAI.J_STONES: case WorldAI.J_LEAVES: {
                turnTo(n, (float) Math.atan2(dx, dz), 5f, dt);
                n.headPitch += (-0.5f - n.headPitch) * Math.min(1f, dt * 4f);
                if (n.wT >= (job == WorldAI.J_BERRIES ? 2.5f : 3.2f)) {
                    boolean ok = work != null && work.harvest(n, job, tx, tz);
                    if (ok) {
                        n.hold = job == WorldAI.J_STICKS ? PROP_STICK : (job == WorldAI.J_STONES ? PROP_ROCK : PROP_OTHER);
                        finishWork(n, WorldAI.EV_DONE, 0f);
                    } else finishWork(n, WorldAI.EV_FAIL, 0f);
                }
                break;
            }
            case WorldAI.J_WOOD: {
                turnTo(n, (float) Math.atan2(dx, dz), 6f, dt);
                n.wSwingT -= dt;
                if (n.wSwingT <= 0f) {
                    n.wSwingT = 0.9f; n.wSwings++; n.attackAnim = 1f;
                    if (work != null) work.swing(n, job, tx, gy + 1.0f, tz);
                    if (n.wSwings % 2 == 0) voice(n, V_EFFORT);
                    if (n.wSwings >= 6) {
                        float w = work != null ? work.fell(n, tx, tz) : 0f;
                        if (w > 0f) { n.hold = PROP_OTHER; finishWork(n, WorldAI.EV_DONE, w); }
                        else finishWork(n, WorldAI.EV_FAIL, 0f);
                    }
                }
                break;
            }
            case WorldAI.J_BUILD: {
                turnTo(n, (float) Math.atan2(dx, dz), 5f, dt);
                n.wSwingT -= dt;
                if (n.wSwingT <= 0f) {
                    n.wSwingT = 1.3f; n.wSwings++; n.attackAnim = 1f;
                    if (work != null) { work.swing(n, job, tx, gy + 0.8f, tz); work.report(n, WorldAI.EV_WORK, 1.3f); }
                    if (n.wSwings % 3 == 0) voice(n, V_EFFORT);
                }
                if (n.wT > 150f) finishWork(n, WorldAI.EV_FAIL, 0f);
                break;
            }
            case WorldAI.J_HUNT: {
                faceAndTrack(n, dt, py, 6f);
                turnTo(n, (float) Math.atan2(dx, dz), 8f, dt);
                n.wSwingT -= dt;
                if (n.wSwingT <= 0f) {
                    n.wSwingT = 0.9f; n.attackAnim = 1f;
                    int r = work != null ? work.hitPrey(n, n.wArg, dx / d, dz / d) : 0;
                    if (r == 2 || r == 3) { n.hold = PROP_OTHER; finishWork(n, WorldAI.EV_KILLED, r == 2 ? 10f : 4f); }
                    else if (r == 0) n.wLostT += 2f;
                }
                break;
            }
            case WorldAI.J_DEPOSIT: {
                turnTo(n, (float) Math.atan2(dx, dz), 4f, dt);
                n.headPitch += (-0.5f - n.headPitch) * Math.min(1f, dt * 4f);
                if (n.wT > 0.9f) { n.hold = -1; finishWork(n, WorldAI.EV_DONE, 0f); }
                break;
            }
            case WorldAI.J_EAT: {
                n.headPitch += (-0.3f - n.headPitch) * Math.min(1f, dt * 4f);
                if (n.wT > 2.6f) { finishWork(n, WorldAI.EV_DONE, 0f); }
                break;
            }
            case WorldAI.J_SOCIAL: {
                N o = partnerOf(n);
                if (o != null) {
                    float ox = World.wrapD(o.x - n.x), oz = World.wrapD(o.z - n.z);
                    turnTo(n, (float) Math.atan2(ox, oz), 3.5f, dt);
                    n.headYaw += (((float) Math.sin(n.wT * 1.3f + n.seed) * 0.25f) - n.headYaw) * Math.min(1f, dt * 3f);
                } else glance(n, dt, py);
                n.voiceT -= dt;
                if (n.voiceT <= 0f) {
                    n.voiceT = 3f + rng.nextFloat() * 6f;
                    if (o != null) { n.callAnim = 0.8f; voice(n, n.maturity < 0.9f ? V_CHILD : V_CHAT); }
                }
                break;
            }
            case WorldAI.J_GUARD: {
                n.headYaw += (((float) Math.sin(n.wT * 0.5f + n.seed) * 0.9f) - n.headYaw) * Math.min(1f, dt * 2f);
                break;
            }
            case WorldAI.J_REST:
            default:
                glance(n, dt, py);
                break;
        }
    }

    private void moveNativo(N n, float dx, float dz, World world) {
        if (world == null) {
            n.x = World.wrapP(n.x + dx);
            n.z = World.wrapP(n.z + dz);
            return;
        }
        float fy = n.y + 0.1f;
        float nx = World.wrapP(n.x + dx);
        float nz = World.wrapP(n.z + dz);
        if (Pisada.libre(world, nx, fy, nz, Pisada.SALTO_MAX)) { n.x = nx; n.z = nz; return; }
        nx = World.wrapP(n.x + dx);
        if (Pisada.libre(world, nx, fy, n.z, Pisada.SALTO_MAX)) { n.x = nx; n.vz *= 0.3f; return; }
        nz = World.wrapP(n.z + dz);
        if (Pisada.libre(world, n.x, fy, nz, Pisada.SALTO_MAX)) { n.z = nz; n.vx *= 0.3f; return; }
        n.vx *= 0.2f; n.vz *= 0.2f;
    }

    
    
    
    private final NativoModel model = new NativoModel(mb);

    public void build(float px, float py, float pz) {
        model.build(list, px, py, pz);      
        mb.alphaMul = 1f;
        buildProps(px, py, pz);
    }

    
    private void buildPiles(float px, float py, float pz) {
        for (float[] p : piles) {
            float dx = World.wrapD(p[0] - px), dz = World.wrapD(p[2] - pz);
            if (dx * dx + dz * dz > DRAW_DIST2) continue;
            float y = p[1] - py;
            int ns = Math.min(7, (int) p[3] / 3), nr = Math.min(6, (int) p[4] / 2), nf = Math.min(6, (int) p[5] / 4);
            for (int i = 0; i < ns; i++) {
                float a = i * 0.9f;
                mb.box(dx + (float) Math.cos(a) * 0.35f, y + 0.04f + (i % 3) * 0.04f, dz + (float) Math.sin(a) * 0.35f,
                       0.32f, 0.025f, 0.025f, a + 0.6f, 0.40f, 0.28f, 0.16f, false);
            }
            for (int i = 0; i < nr; i++) {
                float a = 2.1f + i * 1.1f;
                float g = 0.48f + 0.05f * (i % 3);
                mb.blob(dx + (float) Math.cos(a) * 0.9f, y + 0.09f, dz + (float) Math.sin(a) * 0.9f,
                        0.14f, 0.10f, 0.13f, 0.25f, 0, 31 + i, g, g, g * 0.96f, 0.75f, 1.05f, false);
            }
            for (int i = 0; i < nf; i++) {
                float a = 4.0f + i * 0.7f;
                mb.blob(dx + (float) Math.cos(a) * 0.6f, y + 0.06f, dz + (float) Math.sin(a) * 0.6f,
                        0.07f, 0.06f, 0.07f, 0.2f, 0, 77 + i, 0.70f, 0.14f, 0.18f, 0.7f, 1.0f, false);
            }
        }
    }

    private void buildProps(float px, float py, float pz) {
        buildPiles(px, py, pz);
        for (Loose l : loose) {
            float dx = World.wrapD(l.x - px), dz = World.wrapD(l.z - pz);
            if (dx*dx + dz*dz > DRAW_DIST2) continue;
            drawObj(l.type, dx, l.y - py, dz, l.yaw, (int) (l.x * 7f + l.z * 13f));
        }
    }

    private void drawObj(int type, float x, float y, float z, float yaw, int salt) {
        if (type == PROP_ROCK) {
            float g = 0.50f + 0.12f * MeshBuf.rnd(salt, 5);
            mb.blob(x, y + 0.08f, z, 0.13f, 0.09f, 0.12f, 0.25f, 0, salt, g, g, g * 0.96f, 0.75f, 1.05f, false);
        } else if (type == PROP_STICK) {
            mb.box(x, y + 0.03f, z, 0.30f, 0.025f, 0.025f, yaw, 0.40f, 0.28f, 0.16f, false);
        } else {
            mb.box(x, y + 0.05f, z, 0.08f, 0.05f, 0.08f, yaw, 0.55f, 0.50f, 0.38f, false);
        }
    }

    
    
    
    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    private static float clamp(float v, float a, float b) { return v < a ? a : (v > b ? b : v); }

    private static float wrapAng(float a) {
        while (a >  Math.PI) a -= 6.2832f;
        while (a < -Math.PI) a += 6.2832f;
        return a;
    }
}
