package com.lexus.umbratum.entitys;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Random;
import com.lexus.umbratum.entitys.aggressive.Lobos;


public class WorldAI {
    public static final int WORLD  = World.WORLD_XZ;
    public static final int MASK   = World.WORLD_MASK;
    public static final int CHUNKS = World.CHUNKS;
    static final int SHIFT = Integer.numberOfTrailingZeros(WORLD);

    
    public static final int SP_DEER = 1, SP_WOLF = 2, SP_MEDUSA = 3, SP_SLIME = 4, SP_TORTUGA = 5,
                            SP_NATIVO = 6;

    static final class Species {
        final int id; final String name; final boolean enabled;
        final int max, herdMin, herdMax, maxHerd, sense, zoneCap;
        final float terrMin, terrMax, walkStep, runStep, lifespan, spawnChance;
        final boolean predator; final int prey;
        Species(int id, String name, boolean enabled, int max, int herdMin, int herdMax, int maxHerd,
                int sense, int zoneCap, float terrMin, float terrMax, float walkStep, float runStep,
                float lifespan, float spawnChance, boolean predator, int prey) {
            this.id = id; this.name = name; this.enabled = enabled; this.max = max;
            this.herdMin = herdMin; this.herdMax = herdMax; this.maxHerd = maxHerd;
            this.sense = sense; this.zoneCap = zoneCap; this.terrMin = terrMin; this.terrMax = terrMax;
            this.walkStep = walkStep; this.runStep = runStep; this.lifespan = lifespan;
            this.spawnChance = spawnChance; this.predator = predator; this.prey = prey;
        }
    }

    
    static final Species[] SPECIES = new Species[7];
    static {
        
        
        
        
        SPECIES[SP_DEER]   = new Species(SP_DEER,   "ciervo", true, 1000, 3, 8, 12, 6, 18, 10f, 22f, 0.60f, 0.22f, 18f, 0.00f, false, 0);
        SPECIES[SP_WOLF]   = new Species(SP_WOLF,   "lobo",   true, 150,  3, 6,  8, 12, 4, 18f, 40f, 0.40f, 0.16f, 14f, 0.00f, true,  SP_DEER);
        SPECIES[SP_MEDUSA] = new Species(SP_MEDUSA, "medusa", true, 200,  4, 8, 10,  5, 12, 8f, 20f, 0.15f, 0.08f, 80f, 0.00f, false, 0);
        SPECIES[SP_SLIME]  = new Species(SP_SLIME,  "slime",  true, 300,  2, 5,  8,  4, 6, 5f, 12f, 0.15f, 0.10f, 30f, 0.20f, true,  SP_TORTUGA);
        SPECIES[SP_TORTUGA]= new Species(SP_TORTUGA,"tortuga",true, 200,  1, 3,  4,  5, 4, 4f, 10f, 0.08f, 0.04f, 40f, 0.15f, false, 0);
        // nativos: tribus pre-fijadas + nomadas sueltos. Cazan ciervos. Tienen su propia IA 3D aparte.
        SPECIES[SP_NATIVO] = new Species(SP_NATIVO, "nativo", true, 220, 4, 7, 10, 8, 4, 28f, 50f, 0.40f, 0.20f, 80f, 0.00f, true, SP_DEER);
    }

    
    public static final int SEX_F = 0, SEX_M = 1;

    
    public static final int ST_IDLE = 0, ST_GRAZE = 1, ST_WANDER = 2, ST_FLEE = 3, ST_SEEK_MATE = 4,
                            ST_FIGHT = 5, ST_FOLLOW = 6, ST_DEAD = 7, ST_TRAVEL = 8, ST_HUNT = 9;

    static final float TICK = 0.2f;
    static final float DAY_SECONDS = 1200f;
    
    static final int SNAP_MAGIC = 0x57414953;   
    static final int SNAP_VERSION = 2;
    static final int MIN_H = 15, MAX_H = 200;          
    static final float GESTATION = 420f;               
    static final float MATE_CD = 300f;                 
    static final int ZSHIFT = 7, ZONE = 1 << ZSHIFT, ZN = WORLD >> ZSHIFT, ZT = ZN * ZN;
    static final float ZONE_RESCAN = 60f;
    static final int GLOBAL_MAX = 100000;   

    
    public static class Entity {
        public int id;
        public int species;
        public int sex;
        public float ageDays, lifespan;
        public float x, y, z;              
        public float yaw;
        public int cx, cz, h;              
        public float hunger, energy, health, maturity;
        public int herdId = -1;
        public boolean alpha = false;
        public int state = ST_IDLE;
        public volatile boolean active = false;
        public boolean gigante = false;   
        
        float decideT, moveT, fleeT, fightT, lastMateT = -1e9f, lastFightT = -1e9f, soloT, gestT;
        boolean pregnant;
        int tx, tz, stuck, fromX, fromZ;
        int fightTargetId = -1, mateTargetId = -1, targetId = -1;

        // ---- nativos: trabajo de tribu (cerebro unico; cuerpo 2D por celdas o cuerpo 3D) ----
        public int job = J_IDLE, jobArg = -1, jobPhase = 0, jobSerial = 0;
        public int jobX, jobZ;                  // celda destino del trabajo
        public int carry = C_NONE, carryAmt = 0;
        float jobT, travelT, jobStart, jobDur, huntT, farT;
        World.PropHit jobHit;
        int jobStr = -1;                        // id de estructura (J_BUILD)
    }

    public static class Herd {
        public int id, species, alphaId = -1;
        public int hx, hz;
        public float radius, food, lastMove;
        public final ArrayList<Integer> members = new ArrayList<>();
        public int lastMateDay = -1;      
        public float birthAccum = 0f;     
        public float starveAccum = 0f;    
        public float migraAccum = 0f;     
        public float lastAttackT = -1e9f; 
        // ---- tribus de nativos ----
        public int wood, sticks, stones, leaves, larder;
        public final ArrayList<Struct> structs = new ArrayList<>();
        public float planT, noFoodT, fireT, socialT;
        public int siteFails;
        public final float[] noRes = new float[5];
    }

    /** Construccion de una tribu (la autoridad vive aca; el mundo 3D solo la refleja). */
    public static class Struct {
        public int id, type, x, z;
        public float rot, work, need;
        public boolean done, lit;
    }

    // ---- trabajos / acarreo / construcciones de nativos ----
    public static final int J_IDLE = 0, J_STICKS = 1, J_BERRIES = 2, J_STONES = 3, J_LEAVES = 4, J_WOOD = 5,
                            J_HUNT = 6, J_BUILD = 7, J_DEPOSIT = 8, J_EAT = 9, J_REST = 10, J_SOCIAL = 11, J_GUARD = 12;
    public static final int C_NONE = 0, C_STICK = 1, C_STONE = 2, C_LEAF = 3, C_WOOD = 4, C_FOOD = 5;
    public static final int S_HUT = 0, S_FIRE = 1;
    /** eventos que el cuerpo 3D le informa al cerebro */
    public static final int EV_DONE = 1, EV_FAIL = 2, EV_WORK = 3, EV_KILLED = 4;
    static final int HUT_STICKS = 9, HUT_STONES = 4, HUT_LEAVES = 12, FIRE_STICKS = 6, FIRE_STONES = 5;
    static final float HUT_WORK = 70f, FIRE_WORK = 35f;
    static final int MAX_HUTS = 5, STOCK_CAP = 60;

    
    static final class IntMap {
        final int[] keys, vals; final int mask;
        IntMap(int cap) { keys = new int[cap]; vals = new int[cap]; mask = cap - 1; Arrays.fill(keys, -1); }
        private int hash(int k) { return (k * 0x9E3779B1) >>> (32 - Integer.numberOfTrailingZeros(keys.length)); }
        int get(int k) {
            int i = hash(k);
            while (keys[i] != -1) { if (keys[i] == k) return vals[i]; i = (i + 1) & mask; }
            return 0;
        }
        void put(int k, int v) {
            int i = hash(k);
            while (keys[i] != -1 && keys[i] != k) i = (i + 1) & mask;
            keys[i] = k; vals[i] = v;
        }
        void clear() { Arrays.fill(keys, -1); }
        void remove(int k) {
            int i = hash(k);
            while (keys[i] != -1 && keys[i] != k) i = (i + 1) & mask;
            if (keys[i] == -1) return;
            keys[i] = -1;
            int j = i;
            while (true) {
                j = (j + 1) & mask;
                if (keys[j] == -1) break;
                int hm = hash(keys[j]);
                boolean inRange = (i <= j) ? (i < hm && hm <= j) : (hm > i || hm <= j);
                if (!inRange) { keys[i] = keys[j]; vals[i] = vals[j]; keys[j] = -1; i = j; }
            }
        }
    }

    private final ArrayList<Entity> alive = new ArrayList<>();
    private final ArrayList<Herd> herds = new ArrayList<>();
    private final HashMap<Integer, Entity> byId = new HashMap<>();
    private final HashMap<Integer, Herd> herdById = new HashMap<>();
    private final IntMap occ = new IntMap(1 << 18);          
    private final int[] speciesCount = new int[SPECIES.length];
    private int nextId = 1, nextHerdId = 1;

    private final Random rng;
    private final World world;
    private volatile boolean running = false;
    private Thread thread;
    private final Object lock = new Object();

    private float simTime = 0f, herdT = 2f;
    
    
    private volatile float[] deerSnapshot = new float[0];
    private volatile int deerSnapshotCount = 0;
    private volatile int aliveCountPub = 0;
    
    public static final int VIS_STRIDE = 15;   
    public volatile float[] visibleData = new float[0];
    public volatile int[] visibleIds = new int[0];
    public volatile int visibleCount = 0;
    
    public volatile String debugPub = "";
    public volatile float[] herdDeerPub = new float[0];
    public volatile int herdDeerCountPub = 0;
    public volatile float[] herdWolfPub = new float[0];
    public volatile int herdWolfCountPub = 0;

    
    private static final class Msg { int type; int id; float x, z, yaw; boolean flag; int a, b; }
    private static final int MSG_WRITEBACK = 1, MSG_SET_ACTIVE = 2, MSG_JOB = 3, MSG_STRUCT_GONE = 4;
    private final java.util.concurrent.ConcurrentLinkedQueue<Msg> inbox =
        new java.util.concurrent.ConcurrentLinkedQueue<>();

    private volatile float focusX = World.SPAWN_X, focusZ = World.SPAWN_Z;
    private float slimeWet = 1f;
    private float slimeSpawnT = 12f;
    private static final float SLIME_DRY_LOSS = 0.010f;
    private static final float SLIME_DRY_KILL_TH = 0.05f;
    private float slimeDryT = 0f;
    


    private float tod = 0.32f;
    private static final float DAY_SECONDS_AI = 1200f;
    
    private boolean esNoche = false;

    
    public void setTimeOfDay(float t) {
        t = t - (float) Math.floor(t);
        if (t < 0f) t += 1f;
        this.tod = t;
        this.esNoche = calcularNoche(t);
    }
    public float getTimeOfDay() { return tod; }
    public boolean getNoche() { return esNoche; }

    
    private static boolean calcularNoche(float t) {
        float a = (float) (2.0 * Math.PI * (t - 0.25));
        float h = (float) Math.sin(a);
        float x = (h + 0.12f) / 0.42f;
        if (x < 0f) x = 0f; if (x > 1f) x = 1f;
        float day = x * x * (3f - 2f * x);
        return day < 0.35f;
    }

    
    private final int[] zonePop = new int[ZT];
    private final float[] zoneNext = new float[ZT], zoneQ = new float[ZT];
    private final int[] zoneScans = new int[ZT];
    private int[] zoneOrder = null;
    private int zonePtr = 0;
    // seeding repartido en etapas (una por tick) para no retener el lock ni monopolizar la CPU
    private static final int SEED_DONE = 7;
    private int seedStage = 0;
    private Throwable lastError;

    public WorldAI(int seed, World world) {
        this.world = world;
        this.rng = new Random(seed ^ 0x4D3A8B1C);
    }

    public void start() {
        if (thread != null) return;
        running = true;
        thread = new Thread(this::loop, "WorldAI");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        // el World no cachea tiles enteros por sondeos sueltos de este hilo (ver World.height)
        world.setSparseThread(thread);
        thread.start();
    }
    public void stop() { running = false; if (thread != null) thread.interrupt(); }

    
    public void setFocus(float x, float z) { focusX = x; focusZ = z; }

    private void loop() {
        try {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND
                + android.os.Process.THREAD_PRIORITY_MORE_FAVORABLE);
        } catch (Throwable ignored) { }
        long last = System.nanoTime();
        while (running) {
            try { Thread.sleep((long) (TICK * 1000)); } catch (InterruptedException e) { break; }
            long now = System.nanoTime();
            float dt = Math.min(1.0f, (now - last) / 1e9f);
            last = now;
            try { tick(dt); }
            catch (Throwable t) { if (lastError == null) { lastError = t; t.printStackTrace(); } }
        }
    }

    
    void tick(float dt) {
        
        drainInbox();
        synchronized (lock) {
            simTime += dt;
            tod += dt / DAY_SECONDS_AI;
            if (tod >= 1f) tod -= 1f;
            esNoche = calcularNoche(tod);
            if (seedStage < SEED_DONE) seedStep();

            for (int i = alive.size() - 1; i >= 0; i--) {
                Entity e = alive.get(i);
                if (e.state == ST_DEAD) { removeEntity(e); alive.remove(i); continue; }
                stepEntity(e, dt);
                if (e.state == ST_DEAD) { removeEntity(e); alive.remove(i); }
            }

            herdT -= dt;
            if (herdT <= 0f) { herdT = 2f; stepHerds(2f); }
            slimeTick(dt);

            tribeSpawnT -= dt;
            if (tribeSpawnT <= 0f) {
                tribeSpawnT = 180f;
                int have = 0;
                for (Herd th : herds) if (th.species == SP_NATIVO && !th.members.isEmpty()) have++;
                if (have < TRIBES_TARGET) topUpTribus(have + 1, true);
            }

            if (seedStage >= SEED_DONE) scanZones(8);
        }
        publishSnapshot();
        publishHud();
    }

    
    private void publishHud() {
        synchronized (lock) {
            int[] st = new int[10];
            for (Entity e : alive) st[e.state]++;
            debugPub = "animales=" + alive.size() + " manadas=" + herds.size()
                + " slimes=" + speciesCount[SP_SLIME] + " tortugas=" + speciesCount[SP_TORTUGA]
                + " ciervos=" + speciesCount[SP_DEER] + " lobos=" + speciesCount[SP_WOLF]
                + " medusas=" + speciesCount[SP_MEDUSA] + " nativos=" + speciesCount[SP_NATIVO] + " tribus=" + herdNativoCountPub
                + " t=" + (int) simTime + "s";
            int nD = 0, nW = 0;
            for (Herd h : herds) {
                if (h.members.isEmpty()) continue;
                if (h.species == SP_DEER) nD++;
                else if (h.species == SP_WOLF) nW++;
            }
            float[] bufD = herdDeerPub;
            if (bufD.length < nD * 3) bufD = new float[nD * 3 + 12];
            float[] bufW = herdWolfPub;
            if (bufW.length < nW * 3) bufW = new float[nW * 3 + 12];
            int iD = 0, iW = 0;
            for (Herd h : herds) {
                if (h.members.isEmpty()) continue;
                if (h.species == SP_DEER) {
                    bufD[iD * 3] = h.hx; bufD[iD * 3 + 1] = h.hz; bufD[iD * 3 + 2] = h.radius; iD++;
                } else if (h.species == SP_WOLF) {
                    bufW[iW * 3] = h.hx; bufW[iW * 3 + 1] = h.hz; bufW[iW * 3 + 2] = h.radius; iW++;
                }
            }
            publishTribes();
            herdDeerPub = bufD; herdDeerCountPub = iD;
            herdWolfPub = bufW; herdWolfCountPub = iW;
        }
    }

    
    private void publishSnapshot() {
        synchronized (lock) {
            aliveCountPub = alive.size();
            int needDeer = 0, needAll = 0;
            for (Entity e : alive) {
                if (e.state == ST_DEAD) continue;
                if (e.species == SP_DEER) needDeer++;
                if (e.species == SP_DEER || e.species == SP_WOLF || e.species == SP_MEDUSA || e.species == SP_SLIME || e.species == SP_TORTUGA || e.species == SP_NATIVO) needAll++;
            }
            float[] dbuf = deerSnapshot;
            if (dbuf.length < needDeer * 2) dbuf = new float[needDeer * 2 + 64];
            float[] vbuf = visibleData;
            if (vbuf.length < needAll * VIS_STRIDE) vbuf = new float[needAll * VIS_STRIDE + 128];
            int[] ibuf = visibleIds;
            if (ibuf.length < needAll) ibuf = new int[needAll + 32];
            int dn = 0, vn = 0;
            for (Entity e : alive) {
                if (e.state == ST_DEAD) continue;
                if (e.species == SP_DEER) {
                    if (dn * 2 + 2 <= dbuf.length) { dbuf[dn * 2] = e.x; dbuf[dn * 2 + 1] = e.z; dn++; }
                }
                if ((e.species == SP_DEER || e.species == SP_WOLF || e.species == SP_MEDUSA
                     || e.species == SP_SLIME || e.species == SP_TORTUGA || e.species == SP_NATIVO)
                        && vn * VIS_STRIDE + VIS_STRIDE <= vbuf.length) {
                    int off = vn * VIS_STRIDE;
                    vbuf[off] = e.x;
                    vbuf[off + 1] = e.z;
                    vbuf[off + 2] = e.yaw;
                    vbuf[off + 3] = e.sex;
                    vbuf[off + 4] = e.maturity;
                    vbuf[off + 5] = e.species;
                    for (int q = 7; q < VIS_STRIDE; q++) vbuf[off + q] = 0f;
                    if (e.species == SP_NATIVO) {
                        vbuf[off + 7] = e.herdId;
                        vbuf[off + 8] = e.job;
                        vbuf[off + 9] = e.jobX;
                        vbuf[off + 10] = e.jobZ;
                        vbuf[off + 11] = e.carry;
                        vbuf[off + 12] = (e.alpha ? 1 : 0) | (e.pregnant ? 2 : 0);
                        vbuf[off + 13] = e.jobArg;
                        vbuf[off + 14] = e.jobSerial;
                    }
                    if (e.species == SP_MEDUSA) {
                        vbuf[off + 6] = e.h + 1f + alturaVueloMedusa(e.id);   
                        vbuf[off + 3] = e.gigante ? 1f : 0f;
                    } else if (e.species == SP_SLIME) {
                        vbuf[off + 6] = e.h + 1f;                              
                        vbuf[off + 3] = e.gigante ? 1f : 0f;                   
                    } else {
                        vbuf[off + 6] = e.h + 1f;                              
                    }
                    ibuf[vn] = e.id;
                    vn++;
                }
            }
            deerSnapshot = dbuf;
            deerSnapshotCount = dn;
            visibleData = vbuf;
            visibleIds = ibuf;
            visibleCount = vn;
        }
    }

    
    public static int alturaVueloMedusa(int id) {
        long k = ((long) id * 2654435761L) ^ 0x5bd1e995L;
        return 10 + (int) ((Math.abs(k) >>> 3) % 16);
    }

    


    public int copyNear(float px, float pz, int radiusChunks, float[] outData, int[] outIds) {
        float[] src = visibleData;
        int[] ids = visibleIds;
        int n = Math.min(visibleCount, ids.length);
        if (n == 0) return 0;
        int cap = Math.min(outIds.length, outData.length / VIS_STRIDE);
        if (n > cap) n = cap;
        int pcx = ((int) px >> 4) & (CHUNKS - 1);
        int pcz = ((int) pz >> 4) & (CHUNKS - 1);
        int out = 0;
        for (int i = 0; i < n; i++) {
            int off = i * VIS_STRIDE;
            float x = src[off], z = src[off + 1];
            int ecx = ((int) x >> 4) & (CHUNKS - 1);
            int ecz = ((int) z >> 4) & (CHUNKS - 1);
            int dx = ((ecx - pcx + CHUNKS / 2) & (CHUNKS - 1)) - CHUNKS / 2;
            int dz = ((ecz - pcz + CHUNKS / 2) & (CHUNKS - 1)) - CHUNKS / 2;
            if (Math.abs(dx) > radiusChunks || Math.abs(dz) > radiusChunks) continue;
            System.arraycopy(src, off, outData, out * VIS_STRIDE, VIS_STRIDE);
            outIds[out] = ids[i];
            out++;
        }
        return out;
    }

    
    private void drainInbox() {
        Msg m;
        while ((m = inbox.poll()) != null) {
            synchronized (lock) {
                if (m.type == MSG_STRUCT_GONE) { structGone(m.id); continue; }
                Entity e = byId.get(m.id);
                if (e == null) continue;
                if (m.type == MSG_WRITEBACK) {
                    e.x = ((m.x % WORLD) + WORLD) % WORLD;
                    e.z = ((m.z % WORLD) + WORLD) % WORLD;
                    e.yaw = m.yaw;
                    syncCellFromPos(e);
                } else if (m.type == MSG_SET_ACTIVE) {
                    e.active = m.flag;
                } else if (m.type == MSG_JOB) {
                    onJobEvent(e, m.a, m.b, m.x);
                }
            }
        }
    }

    
    private void stepEntity(Entity e, float dt) {
        if (!live(e, dt)) return;
        if (e.species == SP_NATIVO) { stepNativo(e, dt); return; }
        if (e.active) return;                         
        if (e.state == ST_FLEE && e.fleeT <= 0f) e.decideT = 0f;
        e.decideT -= dt;
        if (e.decideT <= 0f) decide(e);
        act(e, dt);
    }

    
    private boolean live(Entity e, float dt) {
        e.ageDays += dt / DAY_SECONDS;
        e.maturity = Math.min(1f, e.ageDays / 3f);
        boolean nat = e.species == SP_NATIVO;
        e.hunger = Math.min(1f, e.hunger + dt * (nat ? 0.0012f : 0.004f));
        e.energy = Math.max(0f, e.energy - dt * (nat ? 0.0010f : 0.003f));
        e.fleeT = Math.max(0f, e.fleeT - dt);
        e.fightT = Math.max(0f, e.fightT - dt);
        if (e.hunger > 0.95f) e.health -= dt * 0.01f;
        else if (e.health < 1f && e.hunger < 0.5f) e.health = Math.min(1f, e.health + dt * 0.002f);
        if (e.energy < 0.05f) e.health -= dt * 0.004f;
        if (e.ageDays > e.lifespan) e.health -= dt * 0.02f;
        if (e.health <= 0f) { e.state = ST_DEAD; return false; }
        if (e.pregnant) {
            e.gestT -= dt;
            if (e.gestT <= 0f) giveBirth(e);
        }
        return true;
    }

    
    private boolean enCicloApareamiento(Entity e) {
        if (!esNoche) return false;
        int dia = (int) (simTime / DAY_SECONDS);
        if ((dia & 1) != 0) return false;   
        return true;
    }

    private boolean canMate(Entity e) {
        if (e.maturity < 1f || e.state == ST_DEAD || e.pregnant) return false;
        if (e.energy <= 0.35f || e.health <= 0.5f) return false;
        if (simTime - e.lastMateT <= MATE_CD) return false;
        if (!enCicloApareamiento(e)) return false;   
        if (e.species == SP_WOLF) {
            Herd h = herdOf(e);
            if (h == null) return false;
            int dx = dw(e.cx, h.hx), dz = dw(e.cz, h.hz);
            if (dx * dx + dz * dz > 32 * 32) return false;
            if (e.hunger >= 0.75f) return false;
        } else {
            if (e.hunger >= 0.6f) return false;
        }
        return true;
    }

    
    private Entity sThreat, sPrey, sRival, sMate, sLoner;
    private float dThreat, dPrey, dRival, dMate, dLoner;

    
    private void sense(Entity e, int r) {
        sThreat = sPrey = sRival = sMate = sLoner = null;
        dThreat = dPrey = dRival = dMate = dLoner = 1e9f;
        Species sp = SPECIES[e.species];
        boolean adultM = e.sex == SEX_M && e.maturity >= 1f;
        for (int dz = -r; dz <= r; dz++)
        for (int dx = -r; dx <= r; dx++) {
            if (dx == 0 && dz == 0) continue;
            int id = occ.get(key((e.cx + dx) & MASK, (e.cz + dz) & MASK));
            if (id == 0) continue;
            Entity o = byId.get(id);
            if (o == null || o == e || o.state == ST_DEAD) continue;
            float d = dx * dx + dz * dz;
            if (o.species != e.species) {
                Species so = SPECIES[o.species];
                if (!sp.predator && so.predator && so.prey == e.species && d < dThreat) { sThreat = o; dThreat = d; }
                if (sp.predator && sp.prey == o.species && d < dPrey) { sPrey = o; dPrey = d; }
                continue;
            }
            if (o.herdId < 0 && d < dLoner) { sLoner = o; dLoner = d; }
            if (adultM && o.sex == SEX_M && o.maturity >= 1f && o.herdId != e.herdId && !o.active && d < dRival) { sRival = o; dRival = d; }
            if (o.sex != e.sex && canMate(o) && (o.herdId == e.herdId || o.herdId < 0 || e.herdId < 0) && d < dMate) { sMate = o; dMate = d; }
        }
    }

    
    private void decide(Entity e) {
        Species sp = SPECIES[e.species];
        float interval = 0.8f + rng.nextFloat() * 1.4f;
        e.decideT = interval;
        sense(e, sp.sense);
        Herd h = herdOf(e);

        
        if (sThreat != null) {
            startFlee(e, sThreat.cx, sThreat.cz, 6f);
            if (h != null) for (int id : h.members) {
                Entity m = byId.get(id);
                if (m == null || m == e || m.active || m.state == ST_DEAD) continue;
                if (Math.abs(dw(m.cx, e.cx)) + Math.abs(dw(m.cz, e.cz)) < 20) startFlee(m, sThreat.cx, sThreat.cz, 5f);
            }
            return;
        }
        if (e.fleeT > 0f) { startFlee(e, e.fromX, e.fromZ, e.fleeT); return; }

        
        if (sp.predator && e.hunger > 0.45f && sPrey != null) {
            e.state = ST_HUNT; e.targetId = sPrey.id; return;
        }

        
        
        if (e.state == ST_FIGHT && e.fightT > 0f && byId.get(e.fightTargetId) != null) return;
        if (sRival != null) {
            float p  = (e.species == SP_WOLF) ? 0.70f : 0.35f;
            float cd = (e.species == SP_WOLF) ? 8f    : 25f;
            if (simTime - e.lastFightT > cd && simTime - sRival.lastFightT > cd && rng.nextFloat() < p) {
                e.fightTargetId = sRival.id; e.fightT = 10f; e.state = ST_FIGHT;
                return;
            }
        }

        
        if (e.hunger > 0.55f) {
            if (h != null && h.food <= 0.04f) { wanderTarget(e, h); e.state = ST_WANDER; }
            else e.state = ST_GRAZE;
            return;
        }

        
        if (canMate(e) && sMate != null) {
            
            
            if (e.species == SP_WOLF) {
                boolean oneAte = (e.hunger < 0.40f) || (sMate.hunger < 0.40f);
                if (!oneAte) {
                    
                } else {
                    e.mateTargetId = sMate.id; e.state = ST_SEEK_MATE; return;
                }
            } else {
                e.mateTargetId = sMate.id; e.state = ST_SEEK_MATE; return;
            }
        }

        
        if (h == null) { e.herdId = -1; solitary(e, interval); return; }
        e.soloT = 0f;

        
        if (e.sex == SEX_M && e.maturity >= 1f && !e.alpha && h.members.size() > sp.maxHerd && rng.nextFloat() < 0.3f) {
            removeFromHerd(e);
            pickTravelTarget(e, 35, 80);
            e.state = ST_TRAVEL;
            return;
        }

        
        int dx = dw(h.hx, e.cx), dz = dw(h.hz, e.cz);
        float dist = (float) Math.sqrt(dx * dx + dz * dz);
        if (dist > h.radius * 4f + 30f) { removeFromHerd(e); e.state = ST_IDLE; return; }   
        if (dist > h.radius) {
            int r = Math.max(1, (int) (h.radius * 0.5f));
            e.tx = (h.hx + rng.nextInt(2 * r + 1) - r) & MASK;
            e.tz = (h.hz + rng.nextInt(2 * r + 1) - r) & MASK;
            e.state = ST_FOLLOW;
            return;
        }
        if (e.energy < 0.25f) { e.state = ST_IDLE; return; }
        float r = rng.nextFloat();
        if (r < 0.30f) e.state = ST_IDLE;
        else if (r < 0.50f) e.state = ST_GRAZE;
        else { wanderTarget(e, h); e.state = ST_WANDER; }
    }

    
    private void solitary(Entity e, float interval) {
        Species sp = SPECIES[e.species];
        e.soloT += interval;
        Herd best = null; float bd = 70f * 70f;
        for (Herd o : herds) {
            if (o.species != e.species || o.members.size() >= sp.maxHerd) continue;
            int dx = dw(o.hx, e.cx), dz = dw(o.hz, e.cz);
            float d = dx * dx + dz * dz;
            if (d < bd) { bd = d; best = o; }
        }
        if (best != null) {
            if (bd <= (best.radius + 3f) * (best.radius + 3f)) { joinHerd(e, best); e.state = ST_IDLE; return; }
            int r = Math.max(1, (int) (best.radius * 0.4f));
            e.tx = (best.hx + rng.nextInt(2 * r + 1) - r) & MASK;
            e.tz = (best.hz + rng.nextInt(2 * r + 1) - r) & MASK;
            e.state = ST_TRAVEL;
            return;
        }
        boolean free = !homeNear(e.cx, e.cz, null, 12);
        if (free && sLoner != null && e.maturity >= 1f && sLoner.maturity >= 1f && !sLoner.active) {
            Herd nh = createHerd(e.species, e.cx, e.cz);
            joinHerd(e, nh); joinHerd(sLoner, nh);
            e.state = ST_IDLE;
            return;
        }
        if (free && e.soloT > 90f && e.maturity >= 1f) {                 
            Herd nh = createHerd(e.species, e.cx, e.cz);
            joinHerd(e, nh);
            e.state = ST_IDLE;
            return;
        }
        pickTravelTarget(e, 25, 60);
        e.state = ST_TRAVEL;
    }

    private void wanderTarget(Entity e, Herd h) {
        for (int k = 0; k < 6; k++) {
            int tx = (e.cx + rng.nextInt(13) - 6) & MASK, tz = (e.cz + rng.nextInt(13) - 6) & MASK;
            if (h != null) {
                int dx = dw(tx, h.hx), dz = dw(tz, h.hz);
                if (dx * dx + dz * dz > h.radius * h.radius) continue;
            }
            e.tx = tx; e.tz = tz; return;
        }
        if (h != null) { e.tx = h.hx; e.tz = h.hz; } else { e.tx = e.cx; e.tz = e.cz; }
    }

    private void pickTravelTarget(Entity e, int dMin, int dMax) {
        for (int k = 0; k < 8; k++) {
            double a = rng.nextDouble() * 6.2832;
            int d = dMin + rng.nextInt(dMax - dMin + 1);
            int tx = (e.cx + (int) Math.round(Math.cos(a) * d)) & MASK;
            int tz = (e.cz + (int) Math.round(Math.sin(a) * d)) & MASK;
            if (habitatCell(tx, tz)) { e.tx = tx; e.tz = tz; return; }
        }
        e.tx = (e.cx + rng.nextInt(21) - 10) & MASK; e.tz = (e.cz + rng.nextInt(21) - 10) & MASK;
    }

    private void startFlee(Entity e, int fromCx, int fromCz, float secs) {
        e.fleeT = Math.max(e.fleeT, secs);
        e.fromX = fromCx; e.fromZ = fromCz;
        int dx = dw(e.cx, fromCx), dz = dw(e.cz, fromCz);
        float l = (float) Math.sqrt(dx * dx + dz * dz);
        float ux, uz;
        if (l < 0.5f) { double a = rng.nextDouble() * 6.2832; ux = (float) Math.cos(a); uz = (float) Math.sin(a); }
        else { ux = dx / l; uz = dz / l; }
        e.tx = (e.cx + Math.round(ux * 12f) + rng.nextInt(7) - 3) & MASK;
        e.tz = (e.cz + Math.round(uz * 12f) + rng.nextInt(7) - 3) & MASK;
        e.state = ST_FLEE;
        e.decideT = Math.min(e.decideT, 1.5f);
    }

    
    private void act(Entity e, float dt) {
        Species sp = SPECIES[e.species];
        switch (e.state) {
            case ST_IDLE:
                e.energy = Math.min(1f, e.energy + dt * 0.04f);
                break;

            case ST_GRAZE: {
                Herd h = herdOf(e);
                float food = h != null ? h.food : 0.5f;
                if (food > 0.04f) {
                    e.hunger = Math.max(0f, e.hunger - dt * 0.07f);
                    if (h != null) h.food = Math.max(0f, h.food - dt * 0.0012f);
                }
                break;
            }

            case ST_WANDER:
            case ST_FOLLOW:
            case ST_TRAVEL:
                moveToTarget(e, dt, sp.walkStep);
                break;

            case ST_FLEE:
                moveToTarget(e, dt, sp.runStep);
                e.energy = Math.max(0f, e.energy - dt * 0.01f);
                break;

            case ST_SEEK_MATE: {
                Entity m = byId.get(e.mateTargetId);
                if (m == null || m.state == ST_DEAD || !canMate(m) || !canMate(e)) { e.mateTargetId = -1; e.state = ST_IDLE; e.decideT = 0.3f; break; }
                if (adjacent(e, m)) { mate(e, m); e.mateTargetId = -1; e.state = ST_IDLE; }
                else { e.tx = m.cx; e.tz = m.cz; moveToTarget(e, dt, sp.walkStep); }
                break;
            }

            case ST_FIGHT: {
                Entity t = byId.get(e.fightTargetId);
                if (t == null || t.state == ST_DEAD || e.fightT <= 0f) { e.fightTargetId = -1; e.state = ST_IDLE; e.decideT = 0.3f; break; }
                if (adjacent(e, t)) resolveFight(e, t);
                else { e.tx = t.cx; e.tz = t.cz; moveToTarget(e, dt, sp.runStep); }
                break;
            }

            case ST_HUNT: {
                Entity t = byId.get(e.targetId);
                if (t == null || t.state == ST_DEAD || Math.abs(dw(t.cx, e.cx)) + Math.abs(dw(t.cz, e.cz)) > sp.sense * 2) {
                    e.targetId = -1; e.state = ST_IDLE; e.decideT = 0.3f; break;
                }
                if (adjacent(e, t)) {
                    
                    if (rng.nextFloat() < 0.10f) {
                        e.hunger = Math.max(0f, e.hunger - 0.7f);
                        
                        
                        Herd dHerd = herdOf(t);
                        if (dHerd != null && dHerd.members.size() >= 3 && simTime - dHerd.lastAttackT > 60f) {
                            dHerd.lastAttackT = simTime;
                            int total = dHerd.members.size();
                            int maxKill = Math.max(1, (int) Math.ceil(total * 0.5f));
                            int kills = 1 + rng.nextInt(maxKill);
                            for (int k = 0; k < kills && !dHerd.members.isEmpty(); k++) {
                                int idx = rng.nextInt(dHerd.members.size());
                                Entity victim = byId.get(dHerd.members.get(idx));
                                if (victim != null && victim.state != ST_DEAD) victim.state = ST_DEAD;
                            }
                        } else {
                            t.state = ST_DEAD;
                        }
                    } else {
                        startFlee(t, e.cx, e.cz, 25f);
                        e.hunger = Math.max(0f, e.hunger - 0.05f);
                    }
                    e.targetId = -1;
                    e.state = ST_IDLE;
                    e.decideT = 3f + rng.nextFloat() * 3f;
                } else { e.tx = t.cx; e.tz = t.cz; moveToTarget(e, dt, sp.runStep); }
                break;
            }
        }
    }

    private boolean adjacent(Entity a, Entity b) {
        return Math.abs(dw(a.cx, b.cx)) <= 1 && Math.abs(dw(a.cz, b.cz)) <= 1;
    }

    private void moveToTarget(Entity e, float dt, float step) {
        if (e.cx == e.tx && e.cz == e.tz) { arrived(e); return; }
        e.moveT += dt;
        int guard = 0;
        while (e.moveT >= step && guard++ < 3) {
            e.moveT -= step;
            if (!stepToward(e, e.tx, e.tz)) {
                if (++e.stuck >= 3) { e.stuck = 0; e.moveT = 0f; e.state = ST_IDLE; e.decideT = 0.3f + rng.nextFloat() * 0.5f; }
                return;
            }
            e.stuck = 0;
            if (e.cx == e.tx && e.cz == e.tz) { arrived(e); return; }
        }
        if (e.moveT > step * 2f) e.moveT = step * 2f;
    }

    private void arrived(Entity e) {
        e.state = ST_IDLE; e.moveT = 0f;
        e.decideT = Math.min(e.decideT, 0.2f + rng.nextFloat() * 0.6f);
    }

    
    private boolean stepToward(Entity e, int tx, int tz) {
        int dx = dw(tx, e.cx), dz = dw(tz, e.cz);
        if (dx == 0 && dz == 0) return true;
        int ax = Math.abs(dx), az = Math.abs(dz);
        boolean xFirst = ax > az || (ax == az && rng.nextBoolean());
        int sx = Integer.signum(dx), sz = Integer.signum(dz);
        if (xFirst) {
            if (ax > 0 && tryMove(e, sx, 0)) return true;
            if (az > 0 && tryMove(e, 0, sz)) return true;
        } else {
            if (az > 0 && tryMove(e, 0, sz)) return true;
            if (ax > 0 && tryMove(e, sx, 0)) return true;
        }
        int p = rng.nextBoolean() ? 1 : -1;
        if (xFirst || az == 0) return tryMove(e, 0, p) || tryMove(e, 0, -p);
        return tryMove(e, p, 0) || tryMove(e, -p, 0);
    }

    
    private boolean tryMove(Entity e, int dx, int dz) {
        int nx = (e.cx + dx) & MASK, nz = (e.cz + dz) & MASK;
        if (occ.get(key(nx, nz)) != 0) return false;
        int h = world.effectiveHeight(nx, nz);
        if (e.species == SP_MEDUSA) {
            if (h < 5) return false;                                   
        } else if (e.species == SP_SLIME || e.species == SP_TORTUGA) {
            if (h < 5 || h > 220 || Math.abs(h - e.h) > 1) return false;
            if (world.inPuddle(nx, nz)) return false;
        } else {
            if (h < MIN_H || h > MAX_H || Math.abs(h - e.h) > 1) return false;
            if (world.inPuddle(nx, nz)) return false;
        }
        relocate(e, nx, nz, h);
        e.yaw = (float) Math.atan2(dx, dz);
        return true;
    }

    private void relocate(Entity e, int nx, int nz, int h) {
        int ok = key(e.cx, e.cz);
        if (occ.get(ok) == e.id) occ.remove(ok);
        e.cx = nx; e.cz = nz; e.h = h;
        e.x = nx + 0.5f; e.z = nz + 0.5f; e.y = h + 1f;
        occ.put(key(nx, nz), e.id);
    }

    
    private void resolveFight(Entity a, Entity b) {
        float sa = a.maturity * (0.6f + 0.4f * a.health) * (a.alpha ? 1.3f : 1f) * (0.75f + rng.nextFloat() * 0.5f);
        float sb = b.maturity * (0.6f + 0.4f * b.health) * (b.alpha ? 1.3f : 1f) * (0.75f + rng.nextFloat() * 0.5f);
        Entity win = sa >= sb ? a : b, lose = win == a ? b : a;
        a.lastFightT = b.lastFightT = simTime;
        a.fightTargetId = b.fightTargetId = -1; a.fightT = b.fightT = 0f;
        win.state = ST_IDLE; win.decideT = 0.5f;
        lose.health -= 0.15f;
        if (lose.health <= 0f) lose.state = ST_DEAD;
        else startFlee(lose, win.cx, win.cz, 8f);
        if (lose.alpha) {                                   
            lose.alpha = false;
            Herd lh = herdOf(lose);
            if (lh != null) lh.alphaId = -1;
            removeFromHerd(lose);
        }
        Herd wh = herdOf(win);
        if (wh != null && (wh.alphaId <= 0 || byId.get(wh.alphaId) == null)) { wh.alphaId = win.id; win.alpha = true; }
    }

    private void mate(Entity a, Entity b) {
        Entity f = a.sex == SEX_F ? a : b;
        a.lastMateT = b.lastMateT = simTime;
        f.pregnant = true; f.gestT = GESTATION * (0.9f + rng.nextFloat() * 0.2f);
    }

    private void giveBirth(Entity f) {
        Species sp = SPECIES[f.species];
        if (speciesCount[f.species] >= sp.max || alive.size() >= GLOBAL_MAX) { f.pregnant = false; return; }
        int c = findFreeNear(f.cx, f.cz, 2);
        if (c < 0) { f.gestT = 5f; return; }
        Entity baby = newEntity(f.species, c & MASK, c >>> SHIFT, rng.nextInt(2), 0f);
        f.pregnant = false;
        if (baby != null && f.herdId >= 0) { Herd h = herdById.get(f.herdId); if (h != null) joinHerd(baby, h); }
    }

    
    private void slimeTick(float dt) {
        boolean raining = World.rainingCompartido;
        if (raining) slimeWet = Math.min(1f, slimeWet + dt * 0.05f);
        else slimeWet = Math.max(0f, slimeWet - dt * SLIME_DRY_LOSS);

        slimeSpawnT -= dt;
        if (slimeSpawnT <= 0f) {
            slimeSpawnT = (raining ? 3.5f : 14f) + rng.nextFloat() * (raining ? 6.5f : 16f);
            if (speciesCount[SP_SLIME] < SPECIES[SP_SLIME].max && alive.size() < GLOBAL_MAX) {
                int cx = ((int) focusX & MASK), cz = ((int) focusZ & MASK);
                double a = rng.nextDouble() * 6.2832;
                float d = 15f + rng.nextFloat() * 55f;
                int sx = (cx + (int) Math.round(Math.cos(a) * d)) & MASK;
                int sz = (cz + (int) Math.round(Math.sin(a) * d)) & MASK;
                if (habitatCell(sx, sz)) {
                    int n = 2 + rng.nextInt(4);
                    for (int k = 0; k < n; k++) {
                        int c = findFreeNear(sx, sz, 4);
                        if (c < 0) continue;
                        newEntity(SP_SLIME, c & MASK, c >>> SHIFT, rng.nextInt(2), 3f + rng.nextFloat() * 5f);
                    }
                }
            }
        }

        if (slimeWet < SLIME_DRY_KILL_TH) {
            slimeDryT += dt;
            if (slimeDryT >= 5f) {
                slimeDryT = 0f;
                for (int i = alive.size() - 1; i >= 0; i--) {
                    Entity e = alive.get(i);
                    if (e.species == SP_SLIME && rng.nextFloat() < 0.15f) e.state = ST_DEAD;
                }
            }
        } else slimeDryT = 0f;

        
        if (rng.nextFloat() < 0.15f) {
            for (int i = 0; i < alive.size(); i++) {
                Entity e = alive.get(i);
                if (e.species != SP_SLIME || e.state == ST_DEAD) continue;
                int focX = ((int) focusX & MASK), focZ = ((int) focusZ & MASK);
                float dxF = dw(e.cx, focX), dzF = dw(e.cz, focZ);
                if (dxF * dxF + dzF * dzF > 40f * 40f) continue;
                int cerca = 0;
                for (int j = 0; j < alive.size(); j++) {
                    if (i == j) continue;
                    Entity o = alive.get(j);
                    if (o.species != SP_SLIME || o.state == ST_DEAD) continue;
                    float dx = dw(o.cx, e.cx), dz = dw(o.cz, e.cz);
                    if (dx * dx + dz * dz < 36f) cerca++;
                }
                if (cerca >= 4) {
                    int absorbidos = 0;
                    for (int j = 0; j < alive.size() && absorbidos < 4; j++) {
                        if (j == i) continue;
                        Entity o = alive.get(j);
                        if (o.species != SP_SLIME || o.state == ST_DEAD) continue;
                        float dx = dw(o.cx, e.cx), dz = dw(o.cz, e.cz);
                        if (dx * dx + dz * dz < 36f) { o.state = ST_DEAD; absorbidos++; }
                    }
                    if (absorbidos > 0) e.gigante = true;
                    break;
                }
            }
        }
    }

    
    private Herd herdOf(Entity e) { return e.herdId >= 0 ? herdById.get(e.herdId) : null; }

    private Herd createHerd(int species, int cx, int cz) {
        Species sp = SPECIES[species];
        Herd h = new Herd();
        h.id = nextHerdId++; h.species = species; h.hx = cx; h.hz = cz;
        h.radius = sp.terrMin + rng.nextFloat() * (sp.terrMax - sp.terrMin);
        h.food = 0.7f + rng.nextFloat() * 0.3f;
        h.lastMove = simTime;
        herds.add(h); herdById.put(h.id, h);
        return h;
    }

    private void joinHerd(Entity e, Herd h) {
        if (e.herdId == h.id) return;
        removeFromHerd(e);
        e.herdId = h.id; e.soloT = 0f;
        h.members.add(e.id);
    }

    private void removeFromHerd(Entity e) {
        Herd h = herdOf(e);
        if (h != null) h.members.remove(Integer.valueOf(e.id));
        e.herdId = -1; e.alpha = false;
    }

    private boolean homeNear(int cx, int cz, Herd exclude, int range) {
        for (Herd o : herds) {
            if (o == exclude) continue;
            int dx = dw(o.hx, cx), dz = dw(o.hz, cz);
            if (dx * dx + dz * dz < range * range) return true;
        }
        return false;
    }

    
    private void stepHerds(float dt) {
        Arrays.fill(zonePop, 0);
        for (Entity e : alive) if (e.state != ST_DEAD) zonePop[zoneOf(e.cx, e.cz)]++;

        for (int i = herds.size() - 1; i >= 0; i--) {
            Herd h = herds.get(i);
            Species sp = SPECIES[h.species];
            for (int j = h.members.size() - 1; j >= 0; j--) {
                Entity m = byId.get(h.members.get(j));
                if (m == null || m.state == ST_DEAD || m.herdId != h.id) h.members.remove(j);
            }
            if (h.members.isEmpty()) { herdById.remove(h.id); herds.remove(i); continue; }
            if (h.species == SP_NATIVO) { stepTribe(h, dt); continue; }

            
            Entity a = byId.get(h.alphaId);
            if (a == null || a.state == ST_DEAD || a.herdId != h.id || a.maturity < 1f) {
                Entity best = null;
                for (int id : h.members) {
                    Entity m = byId.get(id);
                    if (m == null || m.maturity < 1f) continue;
                    if (best == null || (m.sex == SEX_M && best.sex != SEX_M) || (m.sex == best.sex && m.ageDays > best.ageDays)) best = m;
                }
                h.alphaId = best != null ? best.id : -1;
            }
            for (int id : h.members) { Entity m = byId.get(id); if (m != null) m.alpha = (id == h.alphaId); }

            
            
            
            float sizeK = h.members.size();
            float consumoBase = 0.0012f * (float) Math.pow(sizeK, 0.75f);
            h.food = Math.max(0f, h.food - dt * consumoBase);
            h.food = Math.min(1f, h.food + dt * 0.0015f * (h.radius * h.radius) / 225f);

            
            if (h.food > 0.8f && h.members.size() >= sp.herdMin + 2 && h.radius < sp.terrMax) h.radius = Math.min(sp.terrMax, h.radius + 0.15f);

            
            
            
            int diaActual = (int) (simTime / DAY_SECONDS);
            if (esNoche && (diaActual & 1) == 0) {
                h.birthAccum += dt;
                while (h.birthAccum >= 5f) {
                    h.birthAccum -= 5f;
                    if (rng.nextFloat() < 0.15f && speciesCount[h.species] < sp.max && alive.size() < GLOBAL_MAX) {
                        int c = findFreeNear(h.hx, h.hz, 4);
                        if (c >= 0) {
                            Entity baby = newEntity(h.species, c & MASK, c >>> SHIFT, rng.nextInt(2), 0f);
                            if (baby != null) { joinHerd(baby, h); baby.maturity = 0f; }
                        }
                    }
                }
            } else {
                h.birthAccum = 0f;
            }

            
            if (h.members.size() >= 5) {
                h.migraAccum += dt;
                while (h.migraAccum >= 5f) {
                    h.migraAccum -= 5f;
                    if (rng.nextFloat() < 0.10f && !h.members.isEmpty()) {
                        int idx = rng.nextInt(h.members.size());
                        Entity m = byId.get(h.members.get(idx));
                        if (m != null && m.state != ST_DEAD && !m.active) {
                            removeFromHerd(m);
                            pickTravelTarget(m, 25, 60);
                            m.state = ST_TRAVEL;
                        }
                    }
                }
            } else h.migraAccum = 0f;

            
            
            
            
            
            
            
            
            if (h.food < 0.35f) {
                h.starveAccum += dt;
                while (h.starveAccum >= 2f) {
                    h.starveAccum -= 2f;
                    float pMuerte = 0.04f * (1f - h.food / 0.35f);
                    if (rng.nextFloat() < pMuerte && !h.members.isEmpty()) {
                        int idx = rng.nextInt(h.members.size());
                        Entity m = byId.get(h.members.get(idx));
                        if (m != null) m.state = ST_DEAD;
                    }
                }
            } else h.starveAccum = 0f;

            
            if (h.food < 0.25f && simTime - h.lastMove > 90f) relocateHerd(h);

            
            
            for (int j = 0; j < i; j++) {
                Herd o = herds.get(j);
                if (o.species != h.species) continue;
                int dx = dw(o.hx, h.hx), dz = dw(o.hz, h.hz);
                float lim = (o.radius + h.radius) * 0.6f;
                if (dx * dx + dz * dz < lim * lim) {
                    Herd small = h.members.size() <= o.members.size() ? h : o;
                    float cd = (h.species == SP_WOLF) ? 180f : 30f;   
                    if (simTime - small.lastMove > cd) relocateHerd(small);
                }
            }
        }
    }

    private boolean relocateHerd(Herd h) {
        for (int k = 0; k < 10; k++) {
            double a = rng.nextDouble() * 6.2832;
            float d = 25f + rng.nextFloat() * 35f;
            int nx = (h.hx + (int) Math.round(Math.cos(a) * d)) & MASK;
            int nz = (h.hz + (int) Math.round(Math.sin(a) * d)) & MASK;
            if (!habitatCell(nx, nz) || homeNear(nx, nz, h, 20)) continue;
            h.hx = nx; h.hz = nz; h.lastMove = simTime; h.food = 0.6f;
            return true;
        }
        h.lastMove = simTime;
        return false;
    }

    
    private void buildZoneOrder() {
        final int fz = ((int) focusZ & MASK) >> ZSHIFT, fx = ((int) focusX & MASK) >> ZSHIFT;
        Integer[] o = new Integer[ZT];
        for (int i = 0; i < ZT; i++) o[i] = i;
        Arrays.sort(o, (p, q) -> Integer.compare(zdist(p, fx, fz), zdist(q, fx, fz)));
        zoneOrder = new int[ZT];
        for (int i = 0; i < ZT; i++) zoneOrder[i] = o[i];
    }
    private static int zdist(int z, int fx, int fz) {
        int dx = ((z % ZN) - fx + ZN / 2 + ZN) % ZN - ZN / 2, dz = ((z / ZN) - fz + ZN / 2 + ZN) % ZN - ZN / 2;
        return dx * dx + dz * dz;
    }
    private static int zoneOf(int cx, int cz) { return ((cz >> ZSHIFT) * ZN) + (cx >> ZSHIFT); }

    
    private void scanZones(int n) {
        for (int k = 0; k < n; k++) {
            int z = zoneOrder[zonePtr];
            zonePtr = (zonePtr + 1) % ZT;
            if (simTime < zoneNext[z]) continue;
            scanZone(z);
        }
    }

    private void scanZone(int z) {
        zoneNext[z] = simTime + ZONE_RESCAN * (0.8f + rng.nextFloat() * 0.6f);
        boolean first = zoneScans[z]++ == 0;
        int bx = (z % ZN) << ZSHIFT, bz = (z / ZN) << ZSHIFT;
        final int N = 10;
        int good = 0, fx = -1, fz = -1;
        for (int i = 0; i < N; i++) {
            int cx = bx + rng.nextInt(ZONE), cz = bz + rng.nextInt(ZONE);
            if (habitatCell(cx, cz)) { good++; if (fx < 0) { fx = cx; fz = cz; } }
        }
        float q = good / (float) N;
        zoneQ[z] = q;
        if (fx < 0 || q < 0.3f) return;
        for (Species sp : SPECIES) {
            if (sp == null || !sp.enabled) continue;
            if (speciesCount[sp.id] >= sp.max || alive.size() >= GLOBAL_MAX) continue;
            int cap = Math.round(q * sp.zoneCap);
            if (zonePop[z] >= cap * (first ? 0.5f : 0.25f)) continue;       
            if (rng.nextFloat() >= (first ? sp.spawnChance : sp.spawnChance * 0.5f)) continue;
            spawnHerdAt(sp.id, fx, fz);
        }
    }

    

    // ==========================================================================================
    //  TRIBUS DE NATIVOS
    //  Un solo cerebro (este) y dos cuerpos: el cuerpo 2D mueve al nativo celda por celda cuando
    //  esta lejos del jugador; el cuerpo 3D (clase Nativos) sigue las mismas asignaciones con
    //  movimiento real cuando esta materializado y le informa los resultados con reportJob().
    // ==========================================================================================
    private final HashSet<Long> resSkip = new HashSet<>();
    private final HashMap<Long, Float> resSkipUntil = new HashMap<>();
    private final float[] resOut = new float[3];
    private int nextStructId = 1;
    private float tribeSpawnT = 40f;
    static final int TRIBES_TARGET = 14, TRIBES_MAX = 22;   // tope de tribus (las divisiones no pasan de aca)

    // ---------------------------------------------------------------- utilidades de recursos
    private void claimRes(long key, float secs) {
        resSkip.add(key);
        resSkipUntil.put(key, simTime + secs);
    }

    private void pruneClaims() {
        if (resSkipUntil.isEmpty()) return;
        java.util.Iterator<java.util.Map.Entry<Long, Float>> it = resSkipUntil.entrySet().iterator();
        while (it.hasNext()) {
            java.util.Map.Entry<Long, Float> en = it.next();
            if (en.getValue() <= simTime) { resSkip.remove(en.getKey()); it.remove(); }
        }
    }

    private static int resOf(int job) {
        switch (job) {
            case J_STICKS:  return World.RES_STICKS;
            case J_BERRIES: return World.RES_BERRIES;
            case J_STONES:  return World.RES_STONES;
            case J_LEAVES:  return World.RES_LEAVES;
            default:        return World.RES_WOOD;
        }
    }

    private static float workTime(int job) {
        switch (job) {
            case J_STICKS:  return 5f;
            case J_BERRIES: return 4f;
            case J_STONES:  return 6f;
            case J_LEAVES:  return 4f;
            case J_WOOD:    return 8f;
            default:        return 3f;
        }
    }

    private static boolean isGather(int job) { return job >= J_STICKS && job <= J_WOOD; }
    private static boolean isWork(int job) { return (job >= J_STICKS && job <= J_BUILD); }

    // ---------------------------------------------------------------- estructuras y capacidad
    private boolean inTerr(Herd h, int x, int z) {
        int dx = dw(x, h.hx), dz = dw(z, h.hz);
        float r = h.radius + 8f;
        return dx * dx + dz * dz <= r * r;
    }

    private int countStruct(Herd h, int type, boolean doneOnly) {
        int n = 0;
        for (Struct s : h.structs) {
            if (s.type != type || (doneOnly && !s.done)) continue;
            if (!inTerr(h, s.x, s.z)) continue;
            n++;
        }
        return n;
    }

    private Struct siteOf(Herd h) {
        for (Struct s : h.structs) if (!s.done && inTerr(h, s.x, s.z)) return s;
        return null;
    }

    private Struct structIn(Herd h, int id) {
        for (Struct s : h.structs) if (s.id == id) return s;
        return null;
    }

    private Struct addStruct(Herd h, int type, int x, int z, boolean done) {
        Struct s = new Struct();
        s.id = nextStructId++;
        s.type = type; s.x = x & MASK; s.z = z & MASK;
        s.rot = rng.nextFloat() * 6.2832f;
        s.need = type == S_HUT ? HUT_WORK : FIRE_WORK;
        s.done = done; s.work = done ? s.need : 0f;
        s.lit = done && type == S_FIRE;
        h.structs.add(s);
        return s;
    }

    private int tribeCap(Herd h) {
        return Math.min(SPECIES[SP_NATIVO].maxHerd, 2 + 2 * countStruct(h, S_HUT, true));
    }

    private int countJob(Herd h, int job) {
        int n = 0;
        for (int id : h.members) { Entity m = byId.get(id); if (m != null && m.job == job) n++; }
        return n;
    }

    /** Distancia al hogar de la manada mas cercana de esa especie, menos su radio (margen real). */
    private float nearestHerdDist(int species, int x, int z, Herd exclude) {
        float best = 1e9f;
        for (Herd o : herds) {
            if (o == exclude || o.species != species || o.members.isEmpty()) continue;
            int dx = dw(o.hx, x), dz = dw(o.hz, z);
            float d = (float) Math.sqrt(dx * dx + dz * dz) - o.radius;
            if (d < best) best = d;
        }
        return best;
    }

    // ---------------------------------------------------------------- sitio seguro para construir
    /** Busca un lugar para una cabana o un fogon dentro del territorio de la tribu: plano, firme, sin charcos
     *  ni arboles encima, alto respecto de su entorno (el mundo se encharca), lejos de lobos y compacto. */
    private int[] findSite(Herd h, int type) {
        int[] best = null;
        float bestScore = -1e9f;
        int r = (type == S_HUT) ? 2 : 1;
        for (int k = 0; k < 28; k++) {
            double a = rng.nextDouble() * 6.2832;
            float d = (type == S_FIRE) ? 2f + rng.nextFloat() * 4f : 4f + rng.nextFloat() * Math.max(5f, h.radius * 0.55f);
            int x = (h.hx + (int) Math.round(Math.cos(a) * d)) & MASK;
            int z = (h.hz + (int) Math.round(Math.sin(a) * d)) & MASK;
            int hh = world.effectiveHeight(x, z);
            if (hh < MIN_H || hh > MAX_H) continue;
            if (world.blockAt(x, hh, z) != World.GRASS) continue;
            if (!world.siteFlat(x, z, r + 1)) continue;
            boolean clash = false;
            for (Struct s : h.structs) {
                int dx = dw(s.x, x), dz = dw(s.z, z);
                if (dx * dx + dz * dz < 36) { clash = true; break; }
            }
            if (clash) continue;
            float wolfD = nearestHerdDist(SP_WOLF, x, z, null);
            if (wolfD < 12f) continue;                         // dentro o pegado a territorio de lobos: no
            float score = Math.min(wolfD, 120f) * 0.04f - d * 0.12f;
            int[] dxs = {6, -6, 0, 0}, dzs = {0, 0, 6, -6};
            for (int q = 0; q < 4; q++) {
                int nx = (x + dxs[q]) & MASK, nz = (z + dzs[q]) & MASK;
                if (world.effectiveHeight(nx, nz) <= hh) score += 0.4f;   // el entorno no es mas alto: no se inunda
                if (world.inPuddle(nx, nz)) score -= 1.2f;
            }
            if (type == S_HUT) score += Math.min(3, world.countResources(World.RES_WOOD, x, z, 10)) * 0.25f;
            if (score > bestScore) { bestScore = score; best = new int[]{x, z}; }
        }
        return best;
    }

    // ---------------------------------------------------------------- sembrado de tribus
    public Herd seedNativoTribeAt(int cx, int cz, int count) {
        synchronized (lock) { return seedTribeLocked(cx, cz, count, true); }
    }

    private Herd seedTribeLocked(int cx, int cz, int count, boolean built) {
        Species sp = SPECIES[SP_NATIVO];
        if (speciesCount[SP_NATIVO] + count > sp.max) return null;
        for (Herd o : herds) {
            if (o.species != SP_NATIVO) continue;
            int dx = dw(o.hx, cx), dz = dw(o.hz, cz);
            if (dx * dx + dz * dz < 80 * 80) return null;
        }
        Herd h = createHerd(SP_NATIVO, cx, cz);
        h.radius = 28f + rng.nextFloat() * 10f;
        for (int i = 0; i < count; i++) {
            int c = findFreeNear(cx, cz, 8);
            if (c < 0) continue;
            int sex = (i == 0) ? SEX_M : (i == 1) ? SEX_F : rng.nextInt(2);
            float age = (i < 2) ? 4f + rng.nextFloat() * 9f : (i < count - 1 ? 3.2f + rng.nextFloat() * 8f : 0.4f + rng.nextFloat() * 2f);
            Entity e = newEntity(SP_NATIVO, c & MASK, c >>> SHIFT, sex, age);
            if (e != null) joinHerd(e, h);
        }
        if (h.members.isEmpty()) { herds.remove(h); herdById.remove(h.id); return null; }
        h.sticks = 3 + rng.nextInt(6); h.stones = 2 + rng.nextInt(4);
        h.wood = 3 + rng.nextInt(4); h.leaves = rng.nextInt(6);
        h.larder = h.members.size() * 3;
        if (built) {
            int[] fire = findSite(h, S_FIRE);
            if (fire != null) addStruct(h, S_FIRE, fire[0], fire[1], true);
            int[] hut = findSite(h, S_HUT);
            if (hut != null) addStruct(h, S_HUT, hut[0], hut[1], true);
        }
        return h;
    }

    /** Siembra tribus hasta 'target'. farFromFocus: para refuerzos en partida (lejos del jugador). */
    private void topUpTribus(int target, boolean farFromFocus) {
        int have = 0;
        for (Herd h : herds) if (h.species == SP_NATIVO && !h.members.isEmpty()) have++;
        int tries = 0;
        int sx = (int) World.SPAWN_X, sz = (int) World.SPAWN_Z;
        int fx = ((int) focusX) & MASK, fz = ((int) focusZ) & MASK;
        while (have < target && tries < target * 70) {
            tries++;
            int cx = rng.nextInt(WORLD), cz = rng.nextInt(WORLD);
            int ddx = dw(cx, sx), ddz = dw(cz, sz);
            if (ddx * ddx + ddz * ddz < 260 * 260) continue;               // no en el punto de aparicion
            if (farFromFocus) {
                int px = dw(cx, fx), pz = dw(cz, fz);
                if (px * px + pz * pz < 200 * 200) continue;
            }
            if (!habitatCell(cx, cz) || !world.siteFlat(cx, cz, 3)) continue;
            if (nearestHerdDist(SP_WOLF, cx, cz, null) < 50f) continue;
            if (world.countResources(World.RES_WOOD, cx, cz, 22) < 3) continue;
            if (world.countResources(World.RES_STICKS, cx, cz, 22) < 2) continue;
            Herd h = seedTribeLocked(cx, cz, 4 + rng.nextInt(3), true);
            if (h != null) have++;
        }
        android.util.Log.i("umbratum", "tribus: " + have + " (objetivo " + target + ", intentos " + tries + ")");
    }

    // ---------------------------------------------------------------- planificacion de la tribu
    private int nextStructType(Herd h) {
        int huts = countStruct(h, S_HUT, false), fires = countStruct(h, S_FIRE, false);
        int memb = h.members.size();
        int wantHuts = Math.min(MAX_HUTS, Math.max(1, (memb + 1) / 2));
        if (huts == 0) return S_HUT;
        if (fires == 0) return S_FIRE;
        if (huts < wantHuts) return S_HUT;
        if (fires < 2 && huts >= 3) return S_FIRE;
        return -1;
    }

    private void planTribe(Herd h) {
        if (siteOf(h) != null || simTime < h.planT) return;
        h.planT = simTime + 8f;
        int type = nextStructType(h);
        if (type < 0) return;
        int sticks = type == S_HUT ? HUT_STICKS : FIRE_STICKS;
        int stones = type == S_HUT ? HUT_STONES : FIRE_STONES;
        int leaves = type == S_HUT ? HUT_LEAVES : 0;
        if (h.sticks < sticks || h.stones < stones || h.leaves < leaves) return;
        int[] spot = findSite(h, type);
        if (spot == null) {
            if (++h.siteFails >= 4) { h.siteFails = 0; relocateHerd(h); }
            return;
        }
        h.siteFails = 0;
        h.sticks -= sticks; h.stones -= stones; h.leaves -= leaves;      // los materiales se apartan al empezar
        addStruct(h, type, spot[0], spot[1], false);
    }

    // ---------------------------------------------------------------- tick de tribu (cada 2 s)
    private void stepTribe(Herd h, float dt) {
        pruneClaims();
        h.food = 1f;                                                      // el pasto generico no aplica a tribus
        // cacique: el adulto mas viejo (se mantiene mientras viva)
        Entity ld = byId.get(h.alphaId);
        if (ld == null || ld.state == ST_DEAD || ld.herdId != h.id || ld.maturity < 1f) {
            Entity best = null;
            for (int id : h.members) {
                Entity m = byId.get(id);
                if (m == null || m.state == ST_DEAD || m.maturity < 1f) continue;
                if (best == null || m.ageDays > best.ageDays) best = m;
            }
            h.alphaId = best != null ? best.id : -1;
        }
        for (int id : h.members) { Entity m = byId.get(id); if (m != null) m.alpha = (id == h.alphaId); }

        int memb = h.members.size();
        int huts = countStruct(h, S_HUT, true);
        float wantR = Math.min(SPECIES[SP_NATIVO].terrMax, 28f + huts * 4f + Math.min(8f, memb));
        if (h.radius < wantR) h.radius = Math.min(wantR, h.radius + 0.1f * dt);

        // hogueras: arden mientras haya lena; cada tanto consumen un leno
        boolean anyFire = false;
        for (Struct s : h.structs) {
            if (s.type != S_FIRE || !s.done) continue;
            s.lit = h.wood > 0;
            if (s.lit) anyFire = true;
        }
        if (anyFire) {
            h.fireT += dt;
            if (h.fireT >= 300f) { h.fireT = 0f; if (h.wood > 0) h.wood--; }
        }

        // hambruna: sin comida mucho tiempo, la tribu se muda
        if (h.larder <= 0) h.noFoodT += dt; else h.noFoodT = 0f;
        if (h.noFoodT > 240f) { h.noFoodT = 0f; relocateHerd(h); }

        planTribe(h);

        // reproduccion: de noche, con comida y lugar (cabanas), una pareja del grupo
        if (esNoche && memb < tribeCap(h) && h.larder >= memb && rng.nextFloat() < 0.15f) {
            boolean preg = false;
            Entity f = null, m = null;
            for (int id : h.members) {
                Entity x = byId.get(id);
                if (x == null || x.state == ST_DEAD) continue;
                if (x.pregnant) preg = true;
                if (!canMateNativo(x)) continue;
                if (x.sex == SEX_F) { if (f == null) f = x; } else if (m == null) m = x;
            }
            if (!preg && f != null && m != null
                && Math.abs(dw(f.cx, m.cx)) + Math.abs(dw(f.cz, m.cz)) < 30) mate(f, m);
        }

        // sobrepoblacion: parte del grupo funda otro campamento lejos
        if (memb >= SPECIES[SP_NATIVO].maxHerd && huts >= 3 && simTime - h.socialT > 300f
            && herdNativoCountPub < TRIBES_MAX) splitTribe(h);

        // rescate de extraviados (cuerpo 2D atascado muy lejos del campamento)
        float lim = h.radius * 3f + 60f;
        for (int id : h.members) {
            Entity m = byId.get(id);
            if (m == null || m.active || m.state == ST_DEAD) continue;
            int dx = dw(m.cx, h.hx), dz = dw(m.cz, h.hz);
            if (dx * dx + dz * dz > lim * lim) {
                m.farT += dt;
                if (m.farT > 150f) {
                    m.farT = 0f;
                    int c = findFreeNear(h.hx, h.hz, 8);
                    if (c >= 0) relocate(m, c & MASK, c >>> SHIFT, world.effectiveHeight(c & MASK, c >>> SHIFT));
                    endJob(m);
                }
            } else m.farT = 0f;
        }
    }

    private boolean canMateNativo(Entity x) {
        return x.maturity >= 1f && !x.pregnant && x.health > 0.5f && x.hunger < 0.6f
            && simTime - x.lastMateT > MATE_CD && x.ageDays < x.lifespan * 0.7f;
    }

    private void splitTribe(Herd h) {
        h.socialT = simTime;
        int[] spot = null;
        for (int k = 0; k < 14 && spot == null; k++) {
            double a = rng.nextDouble() * 6.2832;
            float d = 90f + rng.nextFloat() * 50f;
            int x = (h.hx + (int) Math.round(Math.cos(a) * d)) & MASK;
            int z = (h.hz + (int) Math.round(Math.sin(a) * d)) & MASK;
            if (!habitatCell(x, z) || !world.siteFlat(x, z, 2)) continue;
            if (homeNear(x, z, h, 70)) continue;
            if (nearestHerdDist(SP_WOLF, x, z, null) < 40f) continue;
            if (world.countResources(World.RES_WOOD, x, z, 22) < 2) continue;
            spot = new int[]{x, z};
        }
        if (spot == null) return;
        Entity m = null, f = null;
        ArrayList<Entity> kids = new ArrayList<>();
        for (int id : new ArrayList<Integer>(h.members)) {
            Entity x = byId.get(id);
            if (x == null || x.state == ST_DEAD || x.active || id == h.alphaId) continue;
            if (x.maturity >= 1f) {
                if (x.sex == SEX_M && m == null) m = x;
                else if (x.sex == SEX_F && f == null && !x.pregnant) f = x;
            } else if (kids.size() < 2) kids.add(x);
        }
        if (m == null || f == null) return;
        Herd nh = createHerd(SP_NATIVO, spot[0], spot[1]);
        nh.radius = 28f;
        ArrayList<Entity> go = new ArrayList<>();
        go.add(m); go.add(f); go.addAll(kids);
        for (Entity x : go) {
            joinHerd(x, nh);
            x.carry = C_NONE; x.carryAmt = 0;
            setJob(x, J_SOCIAL, spot[0], spot[1], 30f);
        }
        int ss = h.sticks / 3, st = h.stones / 3, lv = h.leaves / 3, wd = h.wood / 3, lr = h.larder / 3;
        h.sticks -= ss; h.stones -= st; h.leaves -= lv; h.wood -= wd; h.larder -= lr;
        nh.sticks = ss; nh.stones = st; nh.leaves = lv; nh.wood = wd; nh.larder = lr;
    }

    // ---------------------------------------------------------------- asignacion de trabajos
    private void setJob(Entity e, int job, int tx, int tz, float dur) {
        e.job = job; e.jobPhase = 0; e.jobT = 0f; e.travelT = 0f; e.huntT = 0f;
        e.jobStart = simTime; e.jobDur = dur;
        e.jobX = tx & MASK; e.jobZ = tz & MASK;
        e.tx = e.jobX; e.tz = e.jobZ;
        e.jobStr = -1; e.jobHit = null;
        e.jobSerial = (e.jobSerial + 1) & 0xFFFF;
        e.stuck = 0; e.moveT = 0f;
        e.state = ST_TRAVEL;
    }

    private void endJob(Entity e) {
        e.job = J_IDLE; e.jobPhase = 0; e.jobHit = null; e.jobStr = -1; e.jobArg = -1;
        e.jobSerial = (e.jobSerial + 1) & 0xFFFF;
        if (!e.active) e.state = ST_IDLE;
        e.decideT = Math.min(e.decideT, 0.15f);
    }

    private void idleSpot(Entity e, Herd h, int job, float dur) {
        int cx = h.hx, cz = h.hz;
        Struct anchor = null;
        if (job == J_REST) {
            ArrayList<Struct> huts = new ArrayList<>();
            for (Struct s : h.structs) if (s.type == S_HUT && s.done && inTerr(h, s.x, s.z)) huts.add(s);
            if (!huts.isEmpty()) anchor = huts.get(Math.abs(e.id) % huts.size());
        }
        if (anchor == null) {
            for (Struct s : h.structs) if (s.type == S_FIRE && s.done && inTerr(h, s.x, s.z)) { anchor = s; break; }
        }
        if (anchor != null) { cx = anchor.x; cz = anchor.z; }
        float a = ((Math.abs(e.id) * 137) % 628) / 100f;
        float rr = (job == J_REST && anchor != null && anchor.type == S_HUT) ? 2.5f : 2.5f + (Math.abs(e.id) % 3);
        int x = (cx + Math.round((float) Math.cos(a) * rr)) & MASK;
        int z = (cz + Math.round((float) Math.sin(a) * rr)) & MASK;
        setJob(e, job, x, z, dur);
    }

    private boolean assignGather(Entity e, Herd h, int job) {
        int res = resOf(job);
        if (simTime < h.noRes[res]) return false;
        int range = (int) (h.radius + 12f);
        World.PropHit hit = world.findResource(res, h.hx, h.hz, range, resSkip, resOut);
        if (hit == null) { h.noRes[res] = simTime + 45f; return false; }
        claimRes(hit.key(), res == World.RES_BERRIES ? 600f : (res == World.RES_WOOD ? 150f : 120f));
        int x = ((int) Math.floor(resOut[0])) & MASK, z = ((int) Math.floor(resOut[1])) & MASK;
        setJob(e, job, x, z, 0f);
        e.jobHit = hit;
        return true;
    }

    private boolean assignHunt(Entity e, Herd h) {
        Entity best = null;
        float bd = 1e9f;
        int R = 18;
        for (int dz = -R; dz <= R; dz++)
        for (int dx = -R; dx <= R; dx++) {
            int id = occ.get(key((e.cx + dx) & MASK, (e.cz + dz) & MASK));
            if (id == 0) continue;
            Entity o = byId.get(id);
            if (o == null || o.state == ST_DEAD) continue;
            if (o.species == SP_DEER) { if (o.maturity < 0.5f) continue; }
            else if (o.species == SP_SLIME) { if (o.gigante) continue; }
            else continue;
            float d = dx * dx + dz * dz;
            if (d < bd) { bd = d; best = o; }
        }
        if (best == null) return false;
        setJob(e, J_HUNT, best.cx, best.cz, 0f);
        e.jobArg = best.id;
        return true;
    }

    private void pickJob(Entity e, Herd h) {
        boolean adult = e.maturity >= 1f;
        boolean leader = h.alphaId == e.id;
        boolean male = e.sex == SEX_M;
        if (e.carry != C_NONE) { setJob(e, J_DEPOSIT, h.hx, h.hz, 0f); return; }
        if (e.hunger > 0.5f && h.larder > 0) { setJob(e, J_EAT, h.hx, h.hz, 0f); return; }
        if (!adult) { idleSpot(e, h, J_SOCIAL, 20f + rng.nextFloat() * 20f); return; }
        if (esNoche) { idleSpot(e, h, rng.nextFloat() < 0.7f ? J_REST : J_SOCIAL, 40f + rng.nextFloat() * 50f); return; }

        Struct site = siteOf(h);
        if (site != null && countJob(h, J_BUILD) < 3 && (!leader || rng.nextFloat() < 0.6f)
            && !(e.pregnant && rng.nextFloat() < 0.6f)) {
            setJob(e, J_BUILD, site.x, site.z, 0f);
            e.jobStr = site.id;
            return;
        }
        if (leader && rng.nextFloat() < 0.75f) { idleSpot(e, h, rng.nextFloat() < 0.5f ? J_GUARD : J_SOCIAL, 20f + rng.nextFloat() * 25f); return; }

        int memb = h.members.size();
        if (h.larder < memb * 3 || e.hunger > 0.5f) {
            if (male && !e.pregnant && rng.nextFloat() < 0.65f && assignHunt(e, h)) return;
            if (assignGather(e, h, J_BERRIES)) return;
            if (male && !e.pregnant && assignHunt(e, h)) return;
        }

        int type = site == null ? nextStructType(h) : -1;
        int wSt = 6, wSn = 3, wLv = 0;
        if (type == S_HUT) { wSt = HUT_STICKS + 2; wSn = HUT_STONES + 1; wLv = HUT_LEAVES; }
        else if (type == S_FIRE) { wSt = FIRE_STICKS + 2; wSn = FIRE_STONES + 1; }
        int wWood = 6 + 3 * countStruct(h, S_FIRE, true);
        float[] sc = new float[4];
        sc[0] = Math.max(0, wSt - h.sticks) / (float) wSt;
        sc[1] = Math.max(0, wSn - h.stones) / (float) wSn;
        sc[2] = wLv > 0 ? Math.max(0, wLv - h.leaves) / (float) wLv : 0f;
        sc[3] = Math.max(0, wWood - h.wood) / (float) wWood;
        if (male) { sc[3] *= 1.3f; sc[1] *= 1.2f; } else { sc[2] *= 1.3f; }
        int[] jobs = {J_STICKS, J_STONES, J_LEAVES, J_WOOD};
        for (int attempt = 0; attempt < 4; attempt++) {
            float tot = 0f;
            for (int i = 0; i < 4; i++) tot += sc[i];
            if (tot <= 0.01f) break;
            float r = rng.nextFloat() * tot;
            int pick = 0;
            for (int i = 0; i < 4; i++) { r -= sc[i]; if (r <= 0f) { pick = i; break; } pick = i; }
            sc[pick] = 0f;
            if (assignGather(e, h, jobs[pick])) return;
        }
        idleSpot(e, h, rng.nextFloat() < 0.6f ? J_SOCIAL : J_GUARD, 15f + rng.nextFloat() * 25f);
    }

    private void thinkNativo(Entity e, Herd h) {
        if (e.job == J_REST || e.job == J_SOCIAL || e.job == J_GUARD) {
            if (simTime - e.jobStart > e.jobDur) endJob(e);
        }
        if (e.job != J_IDLE && e.job != J_EAT && e.job != J_DEPOSIT && e.carry == C_NONE
            && e.hunger > 0.85f && h.larder > 0) endJob(e);
        if (esNoche && isWork(e.job) && e.carry == C_NONE) endJob(e);
        if (e.job == J_BUILD) {
            Struct s = structIn(h, e.jobStr);
            if (s == null || s.done) endJob(e);
        }
        if (e.job == J_IDLE) pickJob(e, h);
    }

    // ---------------------------------------------------------------- cuerpo 2D (lejos del jugador)
    private boolean nearJob(Entity e, int r) {
        return Math.abs(dw(e.cx, e.jobX)) <= r && Math.abs(dw(e.cz, e.jobZ)) <= r;
    }

    private void walkJob(Entity e, float dt, float step) {
        e.travelT += dt;
        e.tx = e.jobX; e.tz = e.jobZ;
        e.state = ST_TRAVEL;
        moveToTarget(e, dt, step);
        if (e.state == ST_IDLE) e.state = ST_TRAVEL;
    }

    private void stepNativo(Entity e, float dt) {
        Herd h = herdOf(e);
        if (h == null) {                                   // sin tribu: busca una o funda una (logica generica)
            if (e.job != J_IDLE) { e.job = J_IDLE; e.carry = C_NONE; e.carryAmt = 0; }
            if (e.active) return;
            e.decideT -= dt;
            if (e.decideT <= 0f) decide(e);
            act(e, dt);
            return;
        }
        e.decideT -= dt;
        if (e.decideT <= 0f) {
            e.decideT = e.active ? 0.8f : 0.4f + rng.nextFloat() * 0.5f;
            thinkNativo(e, h);
        }
        if (e.active) return;                              // el cuerpo 3D se mueve y trabaja
        actNativo(e, h, dt);
    }

    private void actNativo(Entity e, Herd h, float dt) {
        final float WALK = SPECIES[SP_NATIVO].walkStep;
        switch (e.job) {
            case J_IDLE:
                e.state = ST_IDLE;
                e.energy = Math.min(1f, e.energy + dt * 0.03f);
                return;
            case J_REST: case J_SOCIAL: case J_GUARD:
                if (!nearJob(e, 1)) {
                    walkJob(e, dt, WALK);
                    if (e.travelT > 90f) endJob(e);
                    return;
                }
                e.state = ST_IDLE;
                e.energy = Math.min(1f, e.energy + dt * (e.job == J_REST ? 0.05f : 0.02f));
                return;
            case J_EAT:
                if (!nearJob(e, 2)) { walkJob(e, dt, WALK); if (e.travelT > 90f) endJob(e); return; }
                eatNow(e, h); endJob(e);
                return;
            case J_DEPOSIT:
                if (!nearJob(e, 2)) { walkJob(e, dt, WALK); if (e.travelT > 90f) { depositNow(e, h); endJob(e); } return; }
                depositNow(e, h); endJob(e);
                return;
            case J_BUILD: {
                Struct s = structIn(h, e.jobStr);
                if (s == null || s.done) { endJob(e); return; }
                if (!nearJob(e, 3)) { walkJob(e, dt, WALK); if (e.travelT > 90f) endJob(e); return; }
                e.state = ST_IDLE;
                addWork(h, s, dt);
                return;
            }
            case J_HUNT:
                actHunt(e, h, dt);
                return;
            default: {                                      // recoleccion
                if (e.jobPhase == 0) {
                    if (!nearJob(e, 1)) { walkJob(e, dt, WALK); if (e.travelT > 90f) endJob(e); return; }
                    e.jobPhase = 1; e.jobT = 0f;
                }
                e.state = ST_IDLE;
                e.jobT += dt;
                if (e.jobT >= workTime(e.job)) finishGather(e, h, true);
            }
        }
    }

    private void actHunt(Entity e, Herd h, float dt) {
        Entity t = byId.get(e.jobArg);
        e.huntT += dt;
        if (t == null || t.state == ST_DEAD || e.huntT > 70f
            || Math.abs(dw(t.cx, e.cx)) + Math.abs(dw(t.cz, e.cz)) > 40) { endJob(e); return; }
        e.jobX = t.cx; e.jobZ = t.cz; e.tx = t.cx; e.tz = t.cz;
        if (adjacent(e, t)) {
            e.state = ST_IDLE;
            e.jobT += dt;
            if (e.jobT >= 1.0f) {
                e.jobT = 0f;
                boolean slime = t.species == SP_SLIME;
                if (rng.nextFloat() < (slime ? 0.65f : 0.30f)) {
                    t.state = ST_DEAD; t.health = 0f;
                    e.carry = C_FOOD; e.carryAmt = slime ? 4 : 10;
                    setJob(e, J_DEPOSIT, h.hx, h.hz, 0f);
                } else if (!slime) startFlee(t, e.cx, e.cz, 10f);
            }
        } else {
            e.state = ST_TRAVEL;
            moveToTarget(e, dt, SPECIES[SP_NATIVO].runStep);
        }
    }

    // ---------------------------------------------------------------- efectos (comunes a 2D y 3D)
    private void eatNow(Entity e, Herd h) {
        if (h.larder > 0) { h.larder--; e.hunger = Math.max(0f, e.hunger - 0.5f); }
    }

    private void depositNow(Entity e, Herd h) {
        switch (e.carry) {
            case C_STICK: h.sticks = Math.min(STOCK_CAP, h.sticks + e.carryAmt); break;
            case C_STONE: h.stones = Math.min(STOCK_CAP, h.stones + e.carryAmt); break;
            case C_LEAF:  h.leaves = Math.min(STOCK_CAP, h.leaves + e.carryAmt); break;
            case C_WOOD:  h.wood   = Math.min(STOCK_CAP, h.wood + e.carryAmt); break;
            case C_FOOD:  h.larder = Math.min(80, h.larder + e.carryAmt); break;
            default: break;
        }
        e.carry = C_NONE; e.carryAmt = 0;
    }

    private void breakStanding(int job, Entity e) {
        if (e.jobHit == null) return;
        World.PropHit now = world.findResource(resOf(job), e.jobX + 0.5f, e.jobZ + 0.5f, 3, null, null);
        if (now != null && now.key() == e.jobHit.key()) world.breakProp(now, world.getNow());
    }

    /** Termina una recoleccion: apunta lo recogido y manda al nativo a dejarlo en el campamento. */
    private void finishGather(Entity e, Herd h, boolean applyWorld) {
        int job = e.job;
        int amt;
        switch (job) {
            case J_STICKS:  e.carry = C_STICK; amt = 2 + rng.nextInt(3); if (applyWorld) breakStanding(job, e); break;
            case J_BERRIES: e.carry = C_FOOD;  amt = 3 + rng.nextInt(2); break;
            case J_STONES:  e.carry = C_STONE; amt = 1 + rng.nextInt(2); if (applyWorld) breakStanding(job, e); break;
            case J_LEAVES:  e.carry = C_LEAF;  amt = 2 + rng.nextInt(2); if (applyWorld) breakStanding(job, e); break;
            default:        e.carry = C_WOOD;  amt = 1 + rng.nextInt(2); break;   // 2D: junta ramas; el 3D tala de verdad
        }
        e.carryAmt = amt;
        setJob(e, J_DEPOSIT, h.hx, h.hz, 0f);
    }

    private void addWork(Herd h, Struct s, float secs) {
        s.work += secs;
        if (s.work >= s.need) finishStruct(h, s);
    }

    private void finishStruct(Herd h, Struct s) {
        s.done = true; s.work = s.need;
        if (s.type == S_FIRE) s.lit = h.wood > 0;
        for (int id : h.members) {
            Entity m = byId.get(id);
            if (m != null && m.job == J_BUILD && m.jobStr == s.id) endJob(m);
        }
    }

    private void structGone(int id) {
        for (Herd h : herds) {
            for (int i = h.structs.size() - 1; i >= 0; i--) {
                if (h.structs.get(i).id != id) continue;
                h.structs.remove(i);
                for (int mid : h.members) {
                    Entity m = byId.get(mid);
                    if (m != null && m.job == J_BUILD && m.jobStr == id) endJob(m);
                }
                return;
            }
        }
    }

    /** Resultado informado por el cuerpo 3D (se ejecuta dentro del lock, desde drainInbox). */
    private void onJobEvent(Entity e, int ev, int serial, float val) {
        if (e.species != SP_NATIVO) return;
        Herd h = herdOf(e);
        if (h == null) return;
        if (serial != e.jobSerial) return;                  // evento de un trabajo viejo
        switch (ev) {
            case EV_WORK: {
                if (e.job != J_BUILD) return;
                Struct s = structIn(h, e.jobStr);
                if (s != null && !s.done) addWork(h, s, val);
                return;
            }
            case EV_FAIL:
                endJob(e);
                return;
            case EV_KILLED:
                if (e.job == J_HUNT) {
                    e.carry = C_FOOD; e.carryAmt = val > 0f ? (int) val : 6;
                    setJob(e, J_DEPOSIT, h.hx, h.hz, 0f);
                }
                return;
            case EV_DONE: {
                if (isGather(e.job)) {
                    boolean wood = e.job == J_WOOD;
                    finishGather(e, h, false);
                    if (wood && val > 0f) e.carryAmt = (int) val;
                } else if (e.job == J_DEPOSIT) { depositNow(e, h); endJob(e); }
                else if (e.job == J_EAT) { eatNow(e, h); endJob(e); }
                else endJob(e);
                return;
            }
            default: return;
        }
    }

    // ---------------------------------------------------------------- API publica (hilo del juego)
    /** El cuerpo 3D informa un resultado de trabajo. serial = el jobSerial visible con el que trabajo. */
    public void reportJob(int id, int serial, int ev, float val) {
        Msg m = new Msg(); m.type = MSG_JOB; m.id = id; m.b = serial; m.a = ev; m.x = val;
        inbox.add(m);
    }

    /** El jugador (o algo) destruyo una construccion de tribu. */
    public void destroyStruct(int structId) {
        Msg m = new Msg(); m.type = MSG_STRUCT_GONE; m.id = structId;
        inbox.add(m);
    }

    /** Datos de una tribu para dibujar sus acopios: hx, hz, palos, piedras, hojas, lena, comida, miembros. */
    public boolean tribeInfo(int herdId, int[] out) {
        synchronized (lock) {
            Herd h = herdById.get(herdId);
            if (h == null || out.length < 8) return false;
            out[0] = h.hx; out[1] = h.hz; out[2] = h.sticks; out[3] = h.stones;
            out[4] = h.leaves; out[5] = h.wood; out[6] = h.larder; out[7] = h.members.size();
            return true;
        }
    }

    public static final int STRUCT_STRIDE = 9;

    /** Construcciones de tribu cerca de (px,pz): id, tipo, x, z, rot, progreso 0..1, hecha, encendida, tribu. */
    public int copyStructsNear(float px, float pz, float radius, float[] out) {
        int n = 0;
        synchronized (lock) {
            for (Herd h : herds) {
                if (h.species != SP_NATIVO) continue;
                for (Struct s : h.structs) {
                    if (n * STRUCT_STRIDE + STRUCT_STRIDE > out.length) return n;
                    float dx = World.wrapD(s.x + 0.5f - px), dz = World.wrapD(s.z + 0.5f - pz);
                    if (dx * dx + dz * dz > radius * radius) continue;
                    int o = n * STRUCT_STRIDE;
                    out[o] = s.id; out[o + 1] = s.type; out[o + 2] = s.x + 0.5f; out[o + 3] = s.z + 0.5f;
                    out[o + 4] = s.rot; out[o + 5] = Math.min(1f, s.work / Math.max(1f, s.need));
                    out[o + 6] = s.done ? 1f : 0f; out[o + 7] = s.lit ? 1f : 0f; out[o + 8] = h.id;
                    n++;
                }
            }
        }
        return n;
    }

    // publicados para el mapa de depuracion (se rellenan en publishHud)
    public volatile float[] herdNativoPub = new float[0];
    public volatile int herdNativoCountPub = 0;      // stride 5: x, z, radio, miembros, cabanas
    public volatile float[] structPub = new float[0];
    public volatile int structCountPub = 0;          // stride 4: x, z, tipo, hecha

    private void publishTribes() {
        int nT = 0, nS = 0;
        for (Herd h : herds) if (h.species == SP_NATIVO && !h.members.isEmpty()) { nT++; nS += h.structs.size(); }
        float[] bt = herdNativoPub;
        if (bt.length < nT * 5) bt = new float[nT * 5 + 10];
        float[] bs = structPub;
        if (bs.length < nS * 4) bs = new float[nS * 4 + 20];
        int i = 0, j = 0;
        for (Herd h : herds) {
            if (h.species != SP_NATIVO || h.members.isEmpty()) continue;
            bt[i * 5] = h.hx; bt[i * 5 + 1] = h.hz; bt[i * 5 + 2] = h.radius;
            bt[i * 5 + 3] = h.members.size(); bt[i * 5 + 4] = countStruct(h, S_HUT, true);
            i++;
            for (Struct s : h.structs) {
                bs[j * 4] = s.x + 0.5f; bs[j * 4 + 1] = s.z + 0.5f; bs[j * 4 + 2] = s.type; bs[j * 4 + 3] = s.done ? 1f : 0f;
                j++;
            }
        }
        herdNativoPub = bt; herdNativoCountPub = i;
        structPub = bs; structCountPub = j;
    }

    public Herd seedWolfPackAt(int cx, int cz, int count) {
        synchronized (lock) {
            if (homeNear(cx, cz, null, 20)) return null;
            Herd h = createHerd(SP_WOLF, cx, cz);
            h.radius = 22f + rng.nextFloat() * 8f;
            for (int i = 0; i < count; i++) {
                int c = findFreeNear(cx, cz, 6);
                if (c < 0) continue;
                int sex = rng.nextInt(2);
                float age = 3f + rng.nextFloat() * 6f;
                Entity e = newEntity(SP_WOLF, c & MASK, c >>> SHIFT, sex, age);
                if (e != null) joinHerd(e, h);
            }
            if (h.members.isEmpty()) { herds.remove(h); herdById.remove(h.id); return null; }
            return h;
        }
    }

    

    public Herd seedWolfPackAtRaw(int cx, int cz, int count) {
        synchronized (lock) {
            
            for (Herd o : herds) {
                if (o.species != SP_WOLF) continue;
                int dx = dw(o.hx, cx), dz = dw(o.hz, cz);
                if (dx*dx + dz*dz < 40*40) return null;
            }
            Herd h = createHerd(SP_WOLF, cx, cz);
            h.radius = 18f + rng.nextFloat() * 10f;
            for (int i = 0; i < count; i++) {
                int x = (cx + rng.nextInt(17) - 8) & MASK;
                int z = (cz + rng.nextInt(17) - 8) & MASK;
                if (occ.get(key(x, z)) != 0) continue;
                int sex = (i == 0) ? SEX_M : ((i == 1) ? SEX_F : rng.nextInt(2));
                float age = 3f + rng.nextFloat() * 6f;
                Entity e = newEntity(SP_WOLF, x, z, sex, age);
                if (e != null) joinHerd(e, h);
            }
            if (h.members.isEmpty()) { herds.remove(h); herdById.remove(h.id); return null; }
            return h;
        }
    }

    
    public boolean hasWolfHerdNear(int cx, int cz, int radius) {
        synchronized (lock) {
            int r2 = radius * radius;
            for (Herd h : herds) {
                if (h.species != SP_WOLF) continue;
                int dx = dw(h.hx, cx), dz = dw(h.hz, cz);
                if (dx*dx + dz*dz < r2) return true;
            }
            return false;
        }
    }

    
    public int countSpecies(int species) {
        synchronized (lock) {
            int n = 0;
            for (Entity e : alive) if (e.species == species && e.state != ST_DEAD) n++;
            return n;
        }
    }

    
    private static final int META_DEER = 1000, META_WOLF = 150, META_MEDUSA = 200,
                             META_SLIME = 400, META_TORTUGA = 250, META_NATIVO = 0;

    

    private int seedDeerAntes, seedWolfAntes, seedMedusaAntes;

    /** Una etapa del sembrado inicial por tick (el lock se suelta entre etapas). */
    private void seedStep() {
        switch (seedStage) {
            case 0:
                buildZoneOrder();
                seedDeerAntes = speciesCount[SP_DEER]; seedWolfAntes = speciesCount[SP_WOLF];
                seedMedusaAntes = speciesCount[SP_MEDUSA];
                break;
            case 1: topUpEspecie(SP_DEER,   META_DEER);   break;
            case 2: topUpEspecie(SP_WOLF,   META_WOLF);   break;
            case 3: topUpEspecie(SP_MEDUSA, META_MEDUSA); break;
            case 4: topUpSuelto(SP_SLIME,   META_SLIME);  break;
            case 5: topUpSuelto(SP_TORTUGA, META_TORTUGA); break;
            case 6:
                topUpTribus(TRIBES_TARGET, false);
                android.util.Log.i("umbratum", "seeding: ciervos " + seedDeerAntes + "->" + speciesCount[SP_DEER]
                    + ", lobos " + seedWolfAntes + "->" + speciesCount[SP_WOLF]
                    + ", medusas " + seedMedusaAntes + "->" + speciesCount[SP_MEDUSA]
                    + "  (total " + alive.size() + ")");
                break;
        }
        seedStage++;
    }

    private void topUpSuelto(int species, int objetivo) {
        int deficit = objetivo - speciesCount[species];
        if (deficit <= 0) return;
        final int CELLS = 64;
        final int CELL_SIZE = WORLD / CELLS;
        java.util.ArrayList<Integer> celdas = new java.util.ArrayList<>(CELLS * CELLS);
        for (int i = 0; i < CELLS * CELLS; i++) celdas.add(i);
        java.util.Collections.shuffle(celdas, rng);
        int puestos = 0;
        int saltadas = 0;
        for (int idx : celdas) {
            if (speciesCount[species] >= objetivo) break;
            int cellX = idx % CELLS, cellZ = idx / CELLS;
            int cx = cellX * CELL_SIZE + rng.nextInt(CELL_SIZE);
            int cz = cellZ * CELL_SIZE + rng.nextInt(CELL_SIZE);
            if (!habitatCell(cx, cz)) { saltadas++; continue; }
            if (occ.get(key(cx, cz)) != 0) { saltadas++; continue; }
            newEntity(species, cx, cz, rng.nextInt(2), 3f + rng.nextFloat() * 5f);
            puestos++;
        }
        android.util.Log.i("umbratum", "topUpSuelto sp=" + species + " objetivo=" + objetivo
            + " puestos=" + puestos + " totalAhora=" + speciesCount[species]
            + " celdasSaltadas=" + saltadas + " / " + (CELLS * CELLS));
    }

    

    private void topUpEspecie(int species, int objetivo) {
        int deficit = objetivo - speciesCount[species];
        if (deficit <= 0) return;

        final int CELLS = 32;
        final int CELL_SIZE = WORLD / CELLS;    
        java.util.ArrayList<Integer> celdas = new java.util.ArrayList<>(CELLS * CELLS);
        for (int i = 0; i < CELLS * CELLS; i++) celdas.add(i);
        java.util.Collections.shuffle(celdas, rng);

        for (int idx : celdas) {
            if (speciesCount[species] >= objetivo) break;
            int cellX = idx % CELLS, cellZ = idx / CELLS;
            int cx = cellX * CELL_SIZE + rng.nextInt(CELL_SIZE);
            int cz = cellZ * CELL_SIZE + rng.nextInt(CELL_SIZE);
            if (!habitatCell(cx, cz)) continue;
            spawnHerdAt(species, cx, cz);
        }
    }

    
    private Herd spawnHerdAt(int species, int cx, int cz) {
        Species sp = SPECIES[species];
        if (homeNear(cx, cz, null, 8)) return null;
        int n = sp.herdMin + rng.nextInt(sp.herdMax - sp.herdMin + 1);
        if (speciesCount[species] + n > sp.max || alive.size() + n > GLOBAL_MAX) return null;
        Herd h = createHerd(species, cx, cz);
        for (int i = 0; i < n; i++) {
            int c = findFreeNear(cx, cz, 5);
            if (c < 0) continue;
            int sex = i == 0 ? SEX_M : (i == 1 ? SEX_F : rng.nextInt(2));
            float age = (i < 2 || rng.nextFloat() < 0.8f) ? 3f + rng.nextFloat() * 8f : 0.5f + rng.nextFloat() * 2f;
            Entity e = newEntity(species, c & MASK, c >>> SHIFT, sex, age);
            if (e != null) joinHerd(e, h);
        }
        if (h.members.isEmpty()) { herds.remove(h); herdById.remove(h.id); return null; }
        return h;
    }

    

    

    public byte[] exportSnapshot() {
        synchronized (lock) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream(1 << 18);
            DataOutputStream o = new DataOutputStream(bo);
            try {
                o.writeInt(SNAP_MAGIC);
                o.writeInt(SNAP_VERSION);
                o.writeInt(nextId);
                o.writeInt(nextHerdId);
                o.writeFloat(simTime);
                o.writeInt(alive.size());
                for (Entity e : alive) {
                    o.writeInt(e.id);
                    o.writeByte(e.species);
                    o.writeByte(e.sex);
                    o.writeFloat(e.ageDays);
                    o.writeFloat(e.lifespan);
                    o.writeFloat(e.x); o.writeFloat(e.y); o.writeFloat(e.z);
                    o.writeFloat(e.yaw);
                    o.writeInt(e.cx); o.writeInt(e.cz); o.writeInt(e.h);
                    o.writeFloat(e.hunger); o.writeFloat(e.energy);
                    o.writeFloat(e.health); o.writeFloat(e.maturity);
                    o.writeInt(e.herdId);
                    o.writeBoolean(e.alpha);
                    o.writeByte(e.state);
                    o.writeBoolean(e.pregnant);
                    o.writeFloat(e.gestT);
                    o.writeFloat(e.decideT);
                    o.writeFloat(e.moveT);
                    o.writeFloat(e.fleeT);
                    o.writeFloat(e.fightT);
                    o.writeFloat(e.lastMateT);
                    o.writeFloat(e.lastFightT);
                    o.writeFloat(e.soloT);
                    o.writeInt(e.tx); o.writeInt(e.tz);
                    o.writeInt(e.stuck);
                    o.writeInt(e.fromX); o.writeInt(e.fromZ);
                    o.writeInt(e.fightTargetId);
                    o.writeInt(e.mateTargetId);
                    o.writeInt(e.targetId);
                }
                o.writeInt(herds.size());
                for (Herd h : herds) {
                    o.writeInt(h.id);
                    o.writeInt(h.species);
                    o.writeInt(h.alphaId);
                    o.writeInt(h.hx); o.writeInt(h.hz);
                    o.writeFloat(h.radius);
                    o.writeFloat(h.food);
                    o.writeFloat(h.lastMove);
                    o.writeInt(h.members.size());
                    for (int mid : h.members) o.writeInt(mid);
                }
                
                o.writeInt(zoneScans.length);
                for (int z : zoneScans) o.writeInt(z);
                // v2: tribus de nativos
                o.writeInt(nextStructId);
                int nT = 0;
                for (Herd h : herds) if (h.species == SP_NATIVO) nT++;
                o.writeInt(nT);
                for (Herd h : herds) {
                    if (h.species != SP_NATIVO) continue;
                    o.writeInt(h.id);
                    o.writeInt(h.wood); o.writeInt(h.sticks); o.writeInt(h.stones); o.writeInt(h.leaves); o.writeInt(h.larder);
                    o.writeInt(h.structs.size());
                    for (Struct st : h.structs) {
                        o.writeInt(st.id); o.writeInt(st.type); o.writeInt(st.x); o.writeInt(st.z);
                        o.writeFloat(st.rot); o.writeFloat(st.work); o.writeFloat(st.need);
                        o.writeBoolean(st.done); o.writeBoolean(st.lit);
                    }
                }
                o.flush();
                return bo.toByteArray();
            } catch (IOException ex) {
                return new byte[0];
            }
        }
    }

    

    public void restoreSnapshot(byte[] bytes) {
        if (bytes == null || bytes.length < 16) return;
        synchronized (lock) {
            try {
                DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
                int magic = in.readInt();
                if (magic != SNAP_MAGIC) return;
                int ver = in.readInt();
                if (ver != 1 && ver != 2) return;

                
                alive.clear();
                byId.clear();
                herds.clear();
                herdById.clear();
                occ.clear();
                Arrays.fill(speciesCount, 0);

                nextId = in.readInt();
                nextHerdId = in.readInt();
                simTime = in.readFloat();

                int nE = in.readInt();
                if (nE < 0 || nE > GLOBAL_MAX * 4) return;
                for (int i = 0; i < nE; i++) {
                    Entity e = new Entity();
                    e.id = in.readInt();
                    e.species = in.readByte();
                    e.sex = in.readByte();
                    e.ageDays = in.readFloat();
                    e.lifespan = in.readFloat();
                    e.x = in.readFloat(); e.y = in.readFloat(); e.z = in.readFloat();
                    e.yaw = in.readFloat();
                    e.cx = in.readInt(); e.cz = in.readInt(); e.h = in.readInt();
                    e.hunger = in.readFloat(); e.energy = in.readFloat();
                    e.health = in.readFloat(); e.maturity = in.readFloat();
                    e.herdId = in.readInt();
                    e.alpha = in.readBoolean();
                    e.state = in.readByte();
                    e.pregnant = in.readBoolean();
                    e.gestT = in.readFloat();
                    e.decideT = in.readFloat();
                    e.moveT = in.readFloat();
                    e.fleeT = in.readFloat();
                    e.fightT = in.readFloat();
                    e.lastMateT = in.readFloat();
                    e.lastFightT = in.readFloat();
                    e.soloT = in.readFloat();
                    e.tx = in.readInt(); e.tz = in.readInt();
                    e.stuck = in.readInt();
                    e.fromX = in.readInt(); e.fromZ = in.readInt();
                    e.fightTargetId = in.readInt();
                    e.mateTargetId = in.readInt();
                    e.targetId = in.readInt();
                    e.active = false;
                    if (e.species < 0 || e.species >= SPECIES.length || SPECIES[e.species] == null) continue;
                    alive.add(e);
                    byId.put(e.id, e);
                    occ.put(key(e.cx, e.cz), e.id);
                    speciesCount[e.species]++;
                }
                int nH = in.readInt();
                if (nH < 0 || nH > 100000) return;
                for (int i = 0; i < nH; i++) {
                    Herd h = new Herd();
                    h.id = in.readInt();
                    h.species = in.readInt();
                    h.alphaId = in.readInt();
                    h.hx = in.readInt(); h.hz = in.readInt();
                    h.radius = in.readFloat();
                    h.food = in.readFloat();
                    h.lastMove = in.readFloat();
                    int n = in.readInt();
                    if (n < 0 || n > 100000) return;
                    for (int j = 0; j < n; j++) h.members.add(in.readInt());
                    herds.add(h);
                    herdById.put(h.id, h);
                }
                int zLen = in.readInt();
                if (zLen == zoneScans.length) {
                    for (int i = 0; i < zLen; i++) zoneScans[i] = in.readInt();
                }
                if (ver >= 2) {
                    nextStructId = Math.max(1, in.readInt());
                    int nT = in.readInt();
                    for (int t = 0; t < nT && t < 100000; t++) {
                        Herd h = herdById.get(in.readInt());
                        int w = in.readInt(), sk = in.readInt(), sn = in.readInt(), lv = in.readInt(), lr = in.readInt();
                        int nS = in.readInt();
                        if (nS < 0 || nS > 1000) return;
                        if (h != null) { h.wood = w; h.sticks = sk; h.stones = sn; h.leaves = lv; h.larder = lr; }
                        for (int k = 0; k < nS; k++) {
                            Struct st = new Struct();
                            st.id = in.readInt(); st.type = in.readInt(); st.x = in.readInt(); st.z = in.readInt();
                            st.rot = in.readFloat(); st.work = in.readFloat(); st.need = in.readFloat();
                            st.done = in.readBoolean(); st.lit = in.readBoolean();
                            if (h != null) h.structs.add(st);
                        }
                    }
                }
                
            } catch (IOException ex) {
                
                alive.clear();
                byId.clear();
                herds.clear();
                herdById.clear();
                occ.clear();
                Arrays.fill(speciesCount, 0);
            }
        }
    }

    
    private static int key(int cx, int cz) { return (cz << SHIFT) | cx; }
    private static int dw(int a, int b) { return ((a - b + WORLD / 2) & MASK) - WORLD / 2; }

    
    private boolean habitatCell(int cx, int cz) {
        int h = world.effectiveHeight(cx, cz);
        if (h < MIN_H || h > MAX_H) return false;
        if (world.inPuddle(cx, cz)) return false;
        return world.blockAt(cx, h, cz) == World.GRASS && world.blockAt(cx, h + 1, cz) == 0;
    }

    
    private int findFreeNear(int cx, int cz, int r) {
        for (int k = 0; k < 30; k++) {
            int x = (cx + rng.nextInt(2 * r + 1) - r) & MASK, z = (cz + rng.nextInt(2 * r + 1) - r) & MASK;
            if (occ.get(key(x, z)) != 0) continue;
            if (!habitatCell(x, z)) continue;
            return key(x, z);
        }
        return -1;
    }

    private Entity newEntity(int species, int cx, int cz, int sex, float ageDays) {
        Species sp = SPECIES[species];
        Entity e = new Entity();
        e.id = nextId++;
        e.species = species; e.sex = sex;
        e.cx = cx & MASK; e.cz = cz & MASK;
        e.h = world.effectiveHeight(e.cx, e.cz);
        e.x = e.cx + 0.5f; e.z = e.cz + 0.5f; e.y = e.h + 1f;
        e.yaw = rng.nextFloat() * 6.2832f;
        e.health = 1f;
        e.hunger = 0.15f + rng.nextFloat() * 0.35f;
        e.energy = 0.6f + rng.nextFloat() * 0.4f;
        e.ageDays = ageDays; e.maturity = Math.min(1f, ageDays / 3f);
        e.lifespan = sp.lifespan * (0.8f + rng.nextFloat() * 0.4f);
        e.decideT = rng.nextFloat() * 2f;
        e.lastMateT = simTime - rng.nextFloat() * MATE_CD;
        alive.add(e); byId.put(e.id, e);
        occ.put(key(e.cx, e.cz), e.id);
        speciesCount[species]++;
        return e;
    }

    private void removeEntity(Entity e) {
        int k = key(e.cx, e.cz);
        if (occ.get(k) == e.id) occ.remove(k);
        byId.remove(e.id);
        speciesCount[e.species]--;
        Herd h = herdOf(e);
        if (h != null) h.members.remove(Integer.valueOf(e.id));
    }

    
    private void syncCellFromPos(Entity e) {
        int nx = ((int) Math.floor(e.x)) & MASK, nz = ((int) Math.floor(e.z)) & MASK;
        if (nx == e.cx && nz == e.cz) return;
        relocate(e, nx, nz, world.effectiveHeight(nx, nz));
    }

    
    public Entity getById(int id) { synchronized (lock) { return byId.get(id); } }

    
    public void marcarGigante(int id) {
        synchronized (lock) {
            Entity e = byId.get(id);
            if (e != null) e.gigante = true;
        }
    }

    
    public ArrayList<Entity> pollInRadius(float px, float pz, int radiusChunks) {
        ArrayList<Entity> out = new ArrayList<>();
        int pcx = ((int) px >> 4) & (CHUNKS - 1), pcz = ((int) pz >> 4) & (CHUNKS - 1);
        synchronized (lock) {
            for (Entity e : alive) {
                if (e.state == ST_DEAD) continue;
                int dx = (((e.cx >> 4) - pcx + CHUNKS / 2) & (CHUNKS - 1)) - CHUNKS / 2;
                int dz = (((e.cz >> 4) - pcz + CHUNKS / 2) & (CHUNKS - 1)) - CHUNKS / 2;
                if (Math.abs(dx) <= radiusChunks && Math.abs(dz) <= radiusChunks) out.add(e);
            }
        }
        return out;
    }

    
    public void writeBack(int id, float x, float z, float yaw) {
        
        Msg m = new Msg(); m.type = MSG_WRITEBACK; m.id = id; m.x = x; m.z = z; m.yaw = yaw;
        inbox.add(m);
    }

    
    public void setActive(int id, boolean active) {
        Msg m = new Msg(); m.type = MSG_SET_ACTIVE; m.id = id; m.flag = active;
        inbox.add(m);
    }

    
    public void kill(int id) {
        synchronized (lock) {
            Entity e = byId.get(id);
            if (e == null) return;
            e.state = ST_DEAD; e.health = 0f;
            Herd h = herdOf(e);
            if (h == null) return;
            for (int mid : h.members) {
                Entity m = byId.get(mid);
                if (m == null || m == e || m.state == ST_DEAD) continue;
                startFlee(m, e.cx, e.cz, 30f);
            }
        }
    }

    
    public void killAllSpecies(int species) {
        synchronized (lock) {
            for (Entity e : alive) {
                if (e.state == ST_DEAD) continue;
                if (species < 0 || e.species == species) {
                    e.state = ST_DEAD;
                    e.health = 0f;
                }
            }
        }
    }

    

    public int copyDeerXZ(float[] out) {
        
        
        float[] src = deerSnapshot;
        int n = Math.min(deerSnapshotCount, out.length / 2);
        System.arraycopy(src, 0, out, 0, n * 2);
        return n;
    }

    
    public int copyLoboXZ(float[] out) {
        float[] src = visibleData;
        int[] ids = visibleIds;
        int n = Math.min(visibleCount, ids.length);
        if (n == 0) return 0;
        int cap = out.length / 2;
        int m = 0;
        for (int i = 0; i < n && m < cap; i++) {
            int off = i * VIS_STRIDE;
            if ((int) src[off + 5] != SP_WOLF) continue;
            out[m * 2]     = src[off];
            out[m * 2 + 1] = src[off + 1];
            m++;
        }
        return m;
    }

    
    public int copySlimeXZ(float[] out) {
        float[] src = visibleData;
        int[] ids = visibleIds;
        int n = Math.min(visibleCount, ids.length);
        if (n == 0) return 0;
        int cap = out.length / 3;
        int m = 0;
        for (int i = 0; i < n && m < cap; i++) {
            int off = i * VIS_STRIDE;
            if ((int) src[off + 5] != SP_SLIME) continue;
            out[m * 3]     = src[off];
            out[m * 3 + 1] = src[off + 1];
            out[m * 3 + 2] = src[off + 3];   
            m++;
        }
        return m;
    }

    
    public int copyTortugaXZ(float[] out) {
        float[] src = visibleData;
        int[] ids = visibleIds;
        int n = Math.min(visibleCount, ids.length);
        if (n == 0) return 0;
        int cap = out.length / 2;
        int m = 0;
        for (int i = 0; i < n && m < cap; i++) {
            int off = i * VIS_STRIDE;
            if ((int) src[off + 5] != SP_TORTUGA) continue;
            out[m * 2]     = src[off];
            out[m * 2 + 1] = src[off + 1];
            m++;
        }
        return m;
    }

    
    public int copyNativoXZ(float[] out) {
        float[] src = visibleData;
        int[] ids = visibleIds;
        int n = Math.min(visibleCount, ids.length);
        if (n == 0) return 0;
        int cap = out.length / 2;
        int m = 0;
        for (int i = 0; i < n && m < cap; i++) {
            int off = i * VIS_STRIDE;
            if ((int) src[off + 5] != SP_NATIVO) continue;
            out[m * 2]     = src[off];
            out[m * 2 + 1] = src[off + 1];
            m++;
        }
        return m;
    }

    public int copyMedusaXZ(float[] out) {
        float[] src = visibleData;
        int[] ids = visibleIds;
        int n = Math.min(visibleCount, ids.length);
        if (n == 0) return 0;
        int cap = out.length / 3;
        int m = 0;
        for (int i = 0; i < n && m < cap; i++) {
            int off = i * VIS_STRIDE;
            if ((int) src[off + 5] != SP_MEDUSA) continue;
            out[m * 3]     = src[off];
            out[m * 3 + 1] = src[off + 1];
            out[m * 3 + 2] = src[off + 3];   
            m++;
        }
        return m;
    }

    


    public int copyHerdsXZ(int species, float[] out) {
        ArrayList<Herd> snapshot;
        synchronized (lock) {
            snapshot = new ArrayList<Herd>(herds.size());
            for (Herd h : herds) if (h.species == species && !h.members.isEmpty()) snapshot.add(h);
        }
        int n = 0;
        for (Herd h : snapshot) {
            if (n * 3 + 3 > out.length) break;
            out[n * 3] = h.hx;
            out[n * 3 + 1] = h.hz;
            out[n * 3 + 2] = h.radius;
            n++;
        }
        return n;
    }

    public int aliveCount() { return aliveCountPub; }   
    public int herdCount()  { synchronized (lock) { return herds.size(); } }
    public int alphaDeerId() {
        synchronized (lock) {
            for (Herd h : herds) if (h.species == SP_DEER) return h.alphaId;
            return -1;
        }
    }

    
    public float nearestDistance(float px, float pz, int species) {
        synchronized (lock) {
            float best = -1f;
            int cx = (int) px & MASK, cz = (int) pz & MASK;
            for (Entity e : alive) {
                if (e.species != species || e.state == ST_DEAD) continue;
                int dx = dw(e.cx, cx), dz = dw(e.cz, cz);
                float d = (float) Math.sqrt(dx * dx + dz * dz);
                if (best < 0f || d < best) best = d;
            }
            return best;
        }
    }

    public String debugInfo() {
        synchronized (lock) {
            int[] st = new int[10];
            for (Entity e : alive) st[e.state]++;
            return "animales=" + alive.size() + " manadas=" + herds.size() + " t=" + (int) simTime
                   + "s estados=" + Arrays.toString(st) + (lastError != null ? " ERROR=" + lastError : "");
        }
    }
}
