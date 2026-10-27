package com.lexus.umbratum.models.effects;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;


public class Water {
    public static final int CAPAS_POR_BLOQUE = 16;
    public static final int MAX_VERTS = 60000;
    public static final float DRAW_DIST = 45f;
    public static final int RAIN_CHUNKS = 1;
    public static final float RAIN_P_PER_BLOCK = 0.004f;
    public static final float DECAY_RATE = 0.10f;
    public static final float TICK = 1f / 4f;
    public static final int RADIO_BUSQUEDA = 8;
    private static final long FASE_BUSQUEDA = 8L;
    
    private static final int MAX_BUSQUEDAS_POR_TICK = 48;
    
    private static final int DIF_MIN = 2;
    private static final int LADO = 2 * RADIO_BUSQUEDA + 1;
    private static final int[] DXS = {-1, 1, 0, 0};
    private static final int[] DZS = {0, 0, -1, 1};

    
    private static final class Viaje {
        final long[] camino;   
        int idx;               
        final long origen;     
        Viaje(long[] camino, int idx, long origen) {
            this.camino = camino; this.idx = idx; this.origen = origen;
        }
    }

    private static final class Mov {
        final long from, to;
        final Viaje viaje;     
        Mov(long from, long to, Viaje viaje) { this.from = from; this.to = to; this.viaje = viaje; }
    }

    private final ConcurrentHashMap<Long, Integer> levels = new ConcurrentHashMap<Long, Integer>();
    
    private final ConcurrentHashMap<Long, Viaje> viajes = new ConcurrentHashMap<Long, Viaje>();
    
    private final ConcurrentHashMap<Long, Long> emisores = new ConcurrentHashMap<Long, Long>();
    private long tickCounter = 0L;
    private float tickAcc = 0f, decayAcc = 0f;
    private final Random rng = new Random(9182731);
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);

    
    private final int[] bfsMarca = new int[LADO * LADO];
    private final int[] bfsSurf = new int[LADO * LADO];
    private final int[] bfsPadre = new int[LADO * LADO];
    private final int[] bfsCola = new int[LADO * LADO];
    private int bfsStamp = 0;

    private long[] snapK;
    private int[] snapV;

    private static int wrap(int v) { return v & World.WORLD_MASK; }
    private static long colKey(int wx, int wz) {
        return ((long)(wx & World.WORLD_MASK)) | ((long)(wz & World.WORLD_MASK) << 20);
    }
    private static int keyX(long k) { return (int)(k & 0xFFFFF); }
    private static int keyZ(long k) { return (int)((k >> 20) & 0xFFFFF); }

    public boolean isEmpty() { return levels.isEmpty(); }

    public int levelAt(int wx, int wz) { return levelAtKey(colKey(wx, wz)); }

    private int levelAtKey(long k) {
        Integer v = levels.get(k);
        return v == null ? 0 : v;
    }

    
    private int surf(World world, int wx, int wz) {
        return (world.effectiveHeight(wx, wz) + 1) * CAPAS_POR_BLOQUE + levelAt(wx, wz);
    }

    public float surfaceY(int wx, int wz, World world) {
        int L = levelAt(wx, wz);
        if (L <= 0 || world == null) return Float.NaN;
        int floorY = world.effectiveHeight(wx, wz);
        return floorY + 1f + L / (float) CAPAS_POR_BLOQUE;
    }

    public void addLevel(int wx, int wz, int n) { addLevelKey(colKey(wx, wz), n); }
    public void removeLevel(int wx, int wz, int n) { removeLevelKey(colKey(wx, wz), n); }

    private void addLevelKey(long k, int n) {
        if (n <= 0) return;
        levels.compute(k, (kk, prev) -> (prev == null ? 0 : prev) + n);
    }

    private void removeLevelKey(long k, int n) {
        if (n <= 0) return;
        levels.compute(k, (kk, prev) -> {
            if (prev == null) return null;
            int nuevo = prev - n;
            return nuevo <= 0 ? null : nuevo;
        });
        if (!levels.containsKey(k)) soltarViaje(k);
    }

    
    private void soltarViaje(long cellKey) {
        Viaje v = viajes.remove(cellKey);
        if (v != null) emisores.remove(v.origen);
    }

    public void tick(float dt, float rainIntensity, World world, float px, float pz) {
        if (world == null) return;
        tickAcc += dt;
        int maxTicks = 4;
        while (tickAcc >= TICK && maxTicks-- > 0) { tickAcc -= TICK; simTick(world); }
        if (tickAcc > TICK * 4) tickAcc = 0f;

        if (rainIntensity > 0.05f) {
            float p = rainIntensity * RAIN_P_PER_BLOCK * dt;
            int pcx = Math.floorDiv((int) Math.floor(px), World.CSX);
            int pcz = Math.floorDiv((int) Math.floor(pz), World.CSZ);
            for (int dz = -RAIN_CHUNKS; dz <= RAIN_CHUNKS; dz++)
            for (int dx = -RAIN_CHUNKS; dx <= RAIN_CHUNKS; dx++) {
                int bx = (pcx + dx) * World.CSX, bz = (pcz + dz) * World.CSZ;
                for (int lx = 0; lx < World.CSX; lx++)
                for (int lz = 0; lz < World.CSZ; lz++) {
                    if (rng.nextFloat() < p) addLevel(bx + lx, bz + lz, 1);
                }
            }
        }

        if (rainIntensity < 0.1f) {
            decayAcc += dt;
            int maxDecay = 4;
            while (decayAcc >= 0.125f && maxDecay-- > 0) { decayAcc -= 0.125f; tickDecay(world); }
            if (decayAcc > 0.125f) decayAcc = 0f;
        } else decayAcc = 0f;
    }

    private void tickDecay(World world) {
        for (Map.Entry<Long, Integer> e : levels.entrySet()) {
            int L = e.getValue();
            if (L <= 0) continue;
            long key = e.getKey();
            int wx = keyX(key), wz = keyZ(key);
            if (L >= CAPAS_POR_BLOQUE && isContainedFull(wx, wz, world)) continue;
            if (rng.nextFloat() < DECAY_RATE * L / 8f) removeLevelKey(key, 1);
        }
    }

    
    private boolean isContainedFull(int wx, int wz, World world) {
        if (world == null) return false;
        if (levelAt(wx, wz) < CAPAS_POR_BLOQUE) return false;
        int sHere = surf(world, wx, wz);
        for (int i = 0; i < 4; i++) {
            int nx = wrap(wx + DXS[i]), nz = wrap(wz + DZS[i]);
            if (surf(world, nx, nz) <= sHere - DIF_MIN) return false;
        }
        return true;
    }

    
    private void simTick(World world) {
        if (levels.isEmpty()) return;
        tickCounter++;
        if ((tickCounter & 15L) == 0L) purgarEmisoresVencidos();

        long[] keys = new long[levels.size()];
        int n = 0;
        for (Long k : levels.keySet()) { if (n >= keys.length) break; keys[n++] = k; }

        
        ArrayList<Mov> movs = new ArrayList<Mov>();
        int busquedas = 0;
        for (int i = 0; i < n; i++) {
            long key = keys[i];
            int L = levelAtKey(key);
            if (L <= 0) { soltarViaje(key); continue; }
            int wx = keyX(key), wz = keyZ(key);

            
            Viaje v = viajes.get(key);
            if (v != null) {
                long next = v.camino[v.idx];
                if (surf(world, keyX(next), keyZ(next)) <= surf(world, wx, wz)) {
                    movs.add(new Mov(key, next, v));
                    continue;
                }
                viajes.remove(key);              
                emisores.remove(v.origen);
            }

            
            if (busquedas < MAX_BUSQUEDAS_POR_TICK && tocaBuscar(key) && !emisores.containsKey(key)) {
                busquedas++;
                long[] camino = buscarCamino(wx, wz, world);
                if (camino != null) {
                    Viaje nv = new Viaje(camino, 0, key);
                    emisores.put(key, tickCounter + camino.length + 6L);
                    movs.add(new Mov(key, camino[0], nv));
                    continue;
                }
            }

            
            int sHere = surf(world, wx, wz);
            int best = -1, bestS = Integer.MAX_VALUE;
            int off = rng.nextInt(4);
            for (int j = 0; j < 4; j++) {
                int d = (j + off) & 3;
                int nx = wrap(wx + DXS[d]), nz = wrap(wz + DZS[d]);
                int s = surf(world, nx, nz);
                if (s <= sHere - DIF_MIN && s < bestS) { bestS = s; best = d; }
            }
            if (best >= 0) {
                movs.add(new Mov(key, colKey(wx + DXS[best], wz + DZS[best]), null));
            }
        }

        
        for (int i = 0; i < movs.size(); i++) {
            Mov m = movs.get(i);
            if (m.viaje != null) viajes.remove(m.from);
        }
        ArrayList<Mov> llegadas = new ArrayList<Mov>();
        for (int i = 0; i < movs.size(); i++) {
            Mov m = movs.get(i);
            if (levelAtKey(m.from) <= 0) {
                if (m.viaje != null) emisores.remove(m.viaje.origen);
                continue;
            }
            removeLevelKey(m.from, 1);
            addLevelKey(m.to, 1);
            if (m.viaje == null) continue;
            m.viaje.idx++;
            if (m.viaje.idx >= m.viaje.camino.length) {
                llegadas.add(m);
            } else if (viajes.putIfAbsent(m.to, m.viaje) != null) {
                
                emisores.remove(m.viaje.origen);
            }
        }

        
        for (int i = 0; i < llegadas.size(); i++) {
            Mov m = llegadas.get(i);
            long origen = m.viaje.origen;
            long[] camino = null;
            if (levelAtKey(m.to) > 0 && busquedas < MAX_BUSQUEDAS_POR_TICK * 2) {
                busquedas++;
                camino = buscarCamino(keyX(m.to), keyZ(m.to), world);
            }
            if (camino != null) {
                Viaje nv = new Viaje(camino, 0, origen);
                if (viajes.putIfAbsent(m.to, nv) == null) {
                    emisores.put(origen, tickCounter + camino.length + 6L);
                    continue;
                }
            }
            emisores.remove(origen);             
        }
    }

    private boolean tocaBuscar(long key) {
        long h = (key * 0x9E3779B97F4A7C15L) >>> 40;
        return ((tickCounter + h) % FASE_BUSQUEDA) == 0L;
    }

    private void purgarEmisoresVencidos() {
        for (Map.Entry<Long, Long> e : emisores.entrySet()) {
            if (e.getValue() < tickCounter) emisores.remove(e.getKey());
        }
    }

    


    private long[] buscarCamino(int wx, int wz, World world) {
        final int R = RADIO_BUSQUEDA, S = LADO;
        bfsStamp++;
        int sO = surf(world, wx, wz);
        int c0 = R * S + R;
        int head = 0, tail = 0;
        bfsMarca[c0] = bfsStamp; bfsSurf[c0] = sO; bfsPadre[c0] = -1; bfsCola[tail++] = c0;
        while (head < tail) {
            int c = bfsCola[head++];
            int cx = (c % S) - R, cz = (c / S) - R;
            int sC = bfsSurf[c];
            if (c != c0 && sC <= sO - DIF_MIN) {
                int pasos = 0;
                for (int p = c; p != c0; p = bfsPadre[p]) pasos++;
                long[] camino = new long[pasos];
                int idx = pasos - 1;
                for (int p = c; p != c0; p = bfsPadre[p]) {
                    int px = (p % S) - R, pz = (p / S) - R;
                    camino[idx--] = colKey(wx + px, wz + pz);
                }
                return camino;
            }
            for (int i = 0; i < 4; i++) {
                int ax = cx + DXS[i], az = cz + DZS[i];
                if (ax < -R || ax > R || az < -R || az > R) continue;
                int a = (az + R) * S + (ax + R);
                if (bfsMarca[a] == bfsStamp) continue;
                int s = surf(world, wrap(wx + ax), wrap(wz + az));
                if (s > sC) continue;            
                bfsMarca[a] = bfsStamp; bfsSurf[a] = s; bfsPadre[a] = c; bfsCola[tail++] = a;
            }
        }
        return null;
    }

    
    public float[] buildMesh(float px, float py, float pz, World world) {
        mb.clear();
        if (world == null) return new float[0];
        for (Map.Entry<Long, Integer> e : levels.entrySet()) {
            int L = e.getValue();
            if (L <= 0) continue;
            
            if (mb.n + 30 * MeshBuf.VF > mb.v.length) break;
            int wx = keyX(e.getKey()), wz = keyZ(e.getKey());
            float dx = World.wrapD(wx + 0.5f - px);
            float dz = World.wrapD(wz + 0.5f - pz);
            if (dx * dx + dz * dz > DRAW_DIST * DRAW_DIST) continue;
            float cx = px + dx, cz = pz + dz;
            int floorY = world.effectiveHeight(wx, wz);

            float yBot = floorY + 1f;
            float yTop = floorY + 1f + L / (float) CAPAS_POR_BLOQUE;
            float x0 = cx - 0.5f, x1 = x0 + 1;
            float z0 = cz - 0.5f, z1 = z0 + 1;

            mb.quad(x0, yTop, z0, x0, yTop, z1, x1, yTop, z1, x1, yTop, z0,
                    0, 1, 0, 0.20f, 0.42f, 0.54f, false);

            for (int i = 0; i < 4; i++) {
                int nx = wrap(wx + DXS[i]), nz = wrap(wz + DZS[i]);
                int nL = levelAt(nx, nz);
                int nFloor = world.effectiveHeight(nx, nz);
                float nTopeY = nFloor + 1f + nL / (float) CAPAS_POR_BLOQUE;
                float wallBot = Math.max(yBot, nTopeY);
                float wallTop = yTop;
                if (wallBot >= wallTop - 0.005f) continue;
                switch (i) {
                    case 0: mb.quad(x0, wallBot, z0, x0, wallBot, z1, x0, wallTop, z1, x0, wallTop, z0, -1, 0, 0, 0.15f, 0.34f, 0.44f, false); break;
                    case 1: mb.quad(x1, wallBot, z1, x1, wallBot, z0, x1, wallTop, z0, x1, wallTop, z1,  1, 0, 0, 0.15f, 0.34f, 0.44f, false); break;
                    case 2: mb.quad(x1, wallBot, z0, x0, wallBot, z0, x0, wallTop, z0, x1, wallTop, z0,  0, 0,-1, 0.15f, 0.34f, 0.44f, false); break;
                    case 3: mb.quad(x0, wallBot, z1, x1, wallBot, z1, x1, wallTop, z1, x0, wallTop, z1,  0, 0, 1, 0.15f, 0.34f, 0.44f, false); break;
                }
            }
        }
        for (int i = 0; i + MeshBuf.VF <= mb.n; i += MeshBuf.VF) mb.v[i + 6] = 1.15f;
        return Arrays.copyOf(mb.v, mb.n);
    }

    
    
    private synchronized void tomarSnapshot() {
        ArrayList<Long> ks = new ArrayList<Long>(levels.size());
        ArrayList<Integer> vs = new ArrayList<Integer>(levels.size());
        for (Map.Entry<Long, Integer> e : levels.entrySet()) {
            int v = e.getValue();
            if (v > 0) { ks.add(e.getKey()); vs.add(v); }
        }
        snapK = new long[ks.size()];
        snapV = new int[vs.size()];
        for (int i = 0; i < snapK.length; i++) { snapK[i] = ks.get(i); snapV[i] = vs.get(i); }
    }

    
    public synchronized long[] exportKeys() {
        if (snapK == null) tomarSnapshot();
        long[] r = snapK; snapK = null; return r;
    }
    public synchronized int[] exportVals() {
        if (snapV == null) tomarSnapshot();
        int[] r = snapV; snapV = null; return r;
    }

    public synchronized void restore(long[] keys, int[] vals) {
        levels.clear();
        viajes.clear();
        emisores.clear();
        snapK = null; snapV = null;
        if (keys == null || vals == null) return;
        int n = Math.min(keys.length, vals.length);
        for (int i = 0; i < n; i++) if (vals[i] > 0) levels.put(keys[i], vals[i]);
    }
}
