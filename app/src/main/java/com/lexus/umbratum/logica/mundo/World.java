package com.lexus.umbratum.logica.mundo;
import com.lexus.umbratum.*;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.entorno.Mushrooms;

import com.lexus.umbratum.models.MeshBuilder;
import com.lexus.umbratum.models.props.decoration.BushBare;
import com.lexus.umbratum.models.props.decoration.BushBerries;
import com.lexus.umbratum.models.props.decoration.BushFlowersWhite;
import com.lexus.umbratum.models.props.decoration.BushFlowersYellow;
import com.lexus.umbratum.models.props.decoration.Veg;
import com.lexus.umbratum.models.props.decoration.Mushroom;
import com.lexus.umbratum.models.props.entorno.Oak;
import com.lexus.umbratum.models.props.entorno.Pine;
import com.lexus.umbratum.models.props.entorno.Rock;
import com.lexus.umbratum.models.props.entorno.RockCluster;
import com.lexus.umbratum.models.props.entorno.Stump;
import com.lexus.umbratum.models.props.entorno.Birch;
import com.lexus.umbratum.models.props.entorno.Willow;

import java.util.concurrent.atomic.AtomicReferenceArray;
import com.lexus.umbratum.models.effects.Water;

public class World {
    public static final int CSX = 16, CSZ = 16;
    
    
    public static final int WORLD_XZ = 4096;
    public static final int WORLD_MASK = WORLD_XZ - 1;
    public static final int CHUNKS = WORLD_XZ / CSX;   

    public static final int BEDROCK = 1;
    public static final int STONE = 2;
    public static final int DIRT = 3;
    public static final int GRASS = 4;

    public static final int RAMP_BASE = 4;
    public static final int RAMP_MIN = 5, RAMP_MAX = 19;

    private final int seed;

    
    
    
    private static final int TILE_SHIFT = 6, TILE = 1 << TILE_SHIFT;
    private static final int TILES = WORLD_XZ >> TILE_SHIFT;
    private final AtomicReferenceArray<byte[]> tiles = new AtomicReferenceArray<byte[]>(TILES * TILES);

    private static final int BASE_CELLS = 23;   

    
    
    public static final int MTN_X = 1024, MTN_Z = 1024;
    public static final float MTN_R = 320f;
    public static final int MTN_H = 110;

    public World(int seed) {
        this.seed = seed;
        this.mb = new MeshBuilder(seed);
        buildCaves();
    }

    private int hash(int x) {
        x = ((x >>> 16) ^ x) * 0x45d9f3b;
        x = ((x >>> 16) ^ x) * 0x45d9f3b;
        return (x >>> 16) ^ x;
    }
    private float noise2d(int x, int z, int salt) {
        int h = hash(x * 374761393 + z * 668265263 + seed + salt * 1013904223);
        return (h & 0xffff) / 65535.0f;
    }
    private static int pmod(int a, int p) {
        int r = a % p;
        return r < 0 ? r + p : r;
    }
    

    private float vnoise(float x, float z, int cells, int salt) {
        int xi = (int)Math.floor(x), zi = (int)Math.floor(z);
        float xf = x - xi, zf = z - zi;
        int x0 = pmod(xi, cells), z0 = pmod(zi, cells);
        int x1 = (x0 + 1 == cells) ? 0 : x0 + 1;
        int z1 = (z0 + 1 == cells) ? 0 : z0 + 1;
        float a = noise2d(x0, z0, salt), b = noise2d(x1, z0, salt);
        float c = noise2d(x0, z1, salt), d = noise2d(x1, z1, salt);
        float u = xf*xf*(3-2*xf), v = zf*zf*(3-2*zf);
        return a*(1-u)*(1-v) + b*u*(1-v) + c*(1-u)*v + d*u*v;
    }
    
    private float pnoise(int wx, int wz, int cells, float ox, float oz, int salt) {
        float s = cells / (float) WORLD_XZ;
        return vnoise(wx * s + ox, wz * s + oz, cells, salt);
    }
    
    private int baseHeight(int wx, int wz) {
        float h = 0, amp = 1, tot = 0;
        int cells = BASE_CELLS;
        for (int o = 0; o < 5; o++) {
            h += pnoise(wx, wz, cells, 0f, 0f, 0) * amp;
            tot += amp; amp *= 0.5f; cells *= 2;
        }
        h /= tot;
        int v = 10 + (int)(h * 40.0f);   
        
        
        int mdx = wx - MTN_X, mdz = wz - MTN_Z;
        if (mdx >  WORLD_XZ / 2) mdx -= WORLD_XZ;
        else if (mdx < -WORLD_XZ / 2) mdx += WORLD_XZ;
        if (mdz >  WORLD_XZ / 2) mdz -= WORLD_XZ;
        else if (mdz < -WORLD_XZ / 2) mdz += WORLD_XZ;

        
        final float MROT = 0.55f;
        float mc = (float) Math.cos(MROT), ms = (float) Math.sin(MROT);
        float lx = (mdx * mc - mdz * ms) / 1.6f;
        float lz = (mdx * ms + mdz * mc);
        float lr = (float) Math.sqrt(lx * lx + lz * lz);

        if (lr < MTN_R) {
            
            float ang = (float) Math.atan2(lz, lx);
            float steep = 1f + 0.30f * (float) Math.cos(ang - 0.3f);
            float effR = lr * steep;
            if (effR < MTN_R) {
                float u = 1f - effR / MTN_R;                  
                
                float profile = (float) Math.pow(u, 1.6);
                
                float rib = 1f + 0.22f * (float) Math.sin(ang * 7f + 0.9f) * (1f - u * u);
                profile *= rib;
                int baseLocal = v;   
                if (baseLocal < MTN_H) v += (int) (profile * (MTN_H - baseLocal));
            }
            
            int sx = mdx - 170, sz = mdz + 130;
            float sr2 = (float) (sx * sx + sz * sz);
            if (sr2 < 200f * 200f) {
                float su = 1f - (float) Math.sqrt(sr2) / 200f;
                int baseLocalSub = v;
                int subObjetivo = 95;
                if (baseLocalSub < subObjetivo) v += (int) ((float) Math.pow(su, 1.5) * (subObjetivo - baseLocalSub));
            }
        }

        if (v < 1) v = 1;
        if (v > 220) v = 220;
        return v;
    }

    
    
    
    private static final int PUDDLE_CELL = 32;
    private static final float PUDDLE_CHANCE = 0.15f;
    private static final float PUDDLE_R_MIN = 3.0f, PUDDLE_R_MAX = 6.0f;
    private static final int PUDDLE_MAX_DEPTH = 2;          
    private static final ThreadLocal<float[]> PUDDLE_SCRATCH =
        ThreadLocal.withInitial(() -> new float[2]);

    
    private boolean puddleAt(int wx, int wz, float[] out) {
        int ci = Math.floorDiv(wx, PUDDLE_CELL);
        int cj = Math.floorDiv(wz, PUDDLE_CELL);
        boolean found = false;
        int bestDep = 0;
        float bestWy = 0f;
        for (int dj = -1; dj <= 1; dj++)
        for (int di = -1; di <= 1; di++) {
            int ccx = ci + di, ccz = cj + dj;
            if (rnd(ccx, ccz, 200) >= PUDDLE_CHANCE) continue;
            float px = ccx * PUDDLE_CELL + 3f + rnd(ccx, ccz, 201) * (PUDDLE_CELL - 6);
            float pz = ccz * PUDDLE_CELL + 3f + rnd(ccx, ccz, 202) * (PUDDLE_CELL - 6);
            float r  = PUDDLE_R_MIN + rnd(ccx, ccz, 203) * (PUDDLE_R_MAX - PUDDLE_R_MIN);
            float dx = wx + 0.5f - px, dz = wz + 0.5f - pz;
            float d2 = dx * dx + dz * dz;
            if (d2 >= r * r) continue;
            float t = 1f - d2 / (r * r);                    
            int dep = (int) Math.round(PUDDLE_MAX_DEPTH * t);
            if (dep > bestDep) {
                bestDep = dep;
                int hC = baseHeight((int) Math.floor(px), (int) Math.floor(pz));
                bestWy = hC - 1f;                    
                found = true;
            }
        }
        if (found) { out[0] = bestDep; out[1] = bestWy; }
        return found;
    }

    
    private int computeHeight(int wx, int wz) {
        int h = baseHeight(wx, wz);
        float[] o = PUDDLE_SCRATCH.get();
        if (puddleAt(wx, wz, o)) {
            h -= (int) o[0];
            if (h < 1) h = 1;
        }
        return h;
    }

    
    public float waterYAt(int wx, int wz) { return Float.NaN; }

    
    public boolean inPuddle(int wx, int wz) {
        return puddleAt(wx, wz, PUDDLE_SCRATCH.get());
    }

    
    
    
    
    
    private volatile boolean raining = false;
    private static final int RAIN_PUDDLE_R = 3;

    


    private final java.util.concurrent.ConcurrentHashMap<Long, Float> rainCache =
        new java.util.concurrent.ConcurrentHashMap<Long, Float>();

    public static volatile boolean rainingCompartido = false;
    public boolean raining() { return raining; }
    public void setRaining(boolean r) {
        rainingCompartido = r;
        if (r == raining) return;
        raining = r;
        rainCache.clear();
    }

    
    public float rainYAt(int wx, int wz) { return Float.NaN; }
    private byte[] genTile(int ti) {
        int x0 = (ti % TILES) * TILE, z0 = (ti / TILES) * TILE;
        byte[] t = new byte[TILE * TILE];
        for (int z = 0; z < TILE; z++)
            for (int x = 0; x < TILE; x++)
                t[(z << TILE_SHIFT) | x] = (byte) computeHeight(x0 + x, z0 + z);
        return tiles.compareAndSet(ti, null, t) ? t : tiles.get(ti);
    }
    
    // ---- Precalentado de los tiles de altura (pantalla de carga) ----
    // La altura es una funcion pura de la semilla: se calculan los 4096 tiles de una vez, en paralelo, antes
    // de empezar a jugar, y se guardan en un archivo. En los siguientes inicios solo se lee el archivo a RAM.
    // Asi ningun hilo (ni el de render) genera tiles durante el juego.
    public volatile float prewarmProgress = 0f;      // 0..1, para la barra de carga
    public volatile boolean tilesReady = false;
    private static final int TILE_CACHE_MAGIC = 0x55544C31;      // "UTL1"
    private static final int TILE_CACHE_SAMPLES = 256;

    /** Alturas calculadas sin cache en puntos fijos: si el archivo no las reproduce, esta desactualizado. */
    private int[] tileSamples() {
        int[] s = new int[TILE_CACHE_SAMPLES];
        for (int i = 0; i < s.length; i++) {
            int x = (int) (((i + 1L) * 0x9E3779B97F4A7C15L) >>> 40) & WORLD_MASK;
            int z = (int) (((i + 77L) * 0xC2B2AE3D27D4EB4FL) >>> 40) & WORLD_MASK;
            s[i] = computeHeight(x, z);
        }
        return s;
    }

    private boolean loadTileCache(java.io.File f) {
        final int n = TILES * TILES;
        if (f == null || !f.isFile()) return false;
        if (f.length() != 16L + 4L * TILE_CACHE_SAMPLES + (long) n * TILE * TILE) return false;
        try (java.io.DataInputStream in = new java.io.DataInputStream(
                new java.io.BufferedInputStream(new java.io.FileInputStream(f), 1 << 16))) {
            if (in.readInt() != TILE_CACHE_MAGIC || in.readInt() != seed
                || in.readInt() != WORLD_XZ || in.readInt() != TILE_SHIFT) return false;
            int[] want = tileSamples();
            for (int i = 0; i < want.length; i++) if (in.readInt() != want[i]) return false;
            byte[][] loaded = new byte[n][];
            for (int ti = 0; ti < n; ti++) {
                byte[] t = new byte[TILE * TILE];
                in.readFully(t);
                loaded[ti] = t;
                prewarmProgress = (ti + 1) / (float) n;
            }
            for (int ti = 0; ti < n; ti++) tiles.compareAndSet(ti, null, loaded[ti]);
            return true;
        } catch (java.io.IOException e) {
            return false;
        }
    }

    private void saveTileCache(java.io.File f) {
        java.io.File tmp = new java.io.File(f.getPath() + ".tmp");
        try (java.io.DataOutputStream out = new java.io.DataOutputStream(
                new java.io.BufferedOutputStream(new java.io.FileOutputStream(tmp), 1 << 16))) {
            out.writeInt(TILE_CACHE_MAGIC); out.writeInt(seed); out.writeInt(WORLD_XZ); out.writeInt(TILE_SHIFT);
            int[] smp = tileSamples();
            for (int v : smp) out.writeInt(v);
            for (int ti = 0; ti < TILES * TILES; ti++) out.write(tiles.get(ti));
        } catch (java.io.IOException e) {
            tmp.delete();
            return;
        }
        if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f); }
    }

    /** Bloquea hasta tener TODOS los tiles en RAM. Llamar desde un hilo de carga, nunca desde el de render. */
    public void prewarmTiles(java.io.File cache, int threads) {
        final long t0 = System.nanoTime();
        final int n = TILES * TILES;
        boolean fromFile = loadTileCache(cache);
        if (!fromFile) {
            prewarmProgress = 0f;
            final java.util.concurrent.atomic.AtomicInteger next = new java.util.concurrent.atomic.AtomicInteger();
            final java.util.concurrent.atomic.AtomicInteger done = new java.util.concurrent.atomic.AtomicInteger();
            Thread[] ths = new Thread[Math.max(1, threads)];
            for (int k = 0; k < ths.length; k++) {
                ths[k] = new Thread(() -> {
                    int ti;
                    while ((ti = next.getAndIncrement()) < n) {
                        if (tiles.get(ti) == null) genTile(ti);
                        prewarmProgress = done.incrementAndGet() / (float) n;
                    }
                }, "TilePrewarm" + k);
                ths[k].start();
            }
            for (Thread t : ths) {
                try { t.join(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
            }
            if (cache != null) saveTileCache(cache);
        }
        prewarmProgress = 1f;
        tilesReady = true;
        android.util.Log.i("umbratum", "tiles de altura: " + (fromFile ? "leidos del archivo" : "generados")
            + " en " + ((System.nanoTime() - t0) / 1000000L) + " ms");
    }

    // Hilo (WorldAI) que sondea el mundo de forma dispersa: si el tile no existe todavia calcula solo la
    // celda pedida en vez de generar los 4096 valores del tile. Si un mismo tile recibe muchos pedidos
    // (la IA trabaja ahi) se genera completo y queda cacheado.
    private volatile Thread sparseThread = null;
    private final int[] tileMiss = new int[TILES * TILES];    // solo lo toca sparseThread
    private static final int SPARSE_GEN_AFTER = 64;
    public void setSparseThread(Thread t) { sparseThread = t; }

    public int height(int wx, int wz) {
        wx &= WORLD_MASK; wz &= WORLD_MASK;
        int ti = (wz >> TILE_SHIFT) * TILES + (wx >> TILE_SHIFT);
        byte[] t = tiles.get(ti);
        if (t == null) {
            if (Thread.currentThread() == sparseThread && ++tileMiss[ti] < SPARSE_GEN_AFTER)
                return computeHeight(wx, wz);
            t = genTile(ti);
        }
        return t[((wz & (TILE - 1)) << TILE_SHIFT) | (wx & (TILE - 1))] & 0xFF;
    }

    public static boolean isRamp(int b) { return b >= RAMP_MIN && b <= RAMP_MAX; }

    
    public static float wrapD(float d) { return d - WORLD_XZ * Math.round(d / WORLD_XZ); }
    
    public static float wrapP(float p) { p %= WORLD_XZ; if (p < 0f) p += WORLD_XZ; return p; }

    
    public static class BlockHit {
        public int wx, y, wz;
        public int nx, ny, nz;   
        public float dist;
        public int block;
    }

    
    public BlockHit raycastBlock(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
        int x = (int) Math.floor(ox);
        int y = (int) Math.floor(oy);
        int z = (int) Math.floor(oz);
        int stepX = dx > 0 ? 1 : (dx < 0 ? -1 : 0);
        int stepY = dy > 0 ? 1 : (dy < 0 ? -1 : 0);
        int stepZ = dz > 0 ? 1 : (dz < 0 ? -1 : 0);
        float tDeltaX = stepX != 0 ? Math.abs(1f / dx) : Float.MAX_VALUE;
        float tDeltaY = stepY != 0 ? Math.abs(1f / dy) : Float.MAX_VALUE;
        float tDeltaZ = stepZ != 0 ? Math.abs(1f / dz) : Float.MAX_VALUE;
        float tMaxX = stepX > 0 ? (x + 1 - ox) / dx : (stepX < 0 ? (x - ox) / dx : Float.MAX_VALUE);
        float tMaxY = stepY > 0 ? (y + 1 - oy) / dy : (stepY < 0 ? (y - oy) / dy : Float.MAX_VALUE);
        float tMaxZ = stepZ > 0 ? (z + 1 - oz) / dz : (stepZ < 0 ? (z - oz) / dz : Float.MAX_VALUE);
        int nx = 0, ny = 0, nz = 0;
        float t = 0f;
        for (int iter = 0; iter < 400; iter++) {
            int b = blockAt(x, y, z);
            if (b != 0) {
                BlockHit h = new BlockHit();
                h.wx = x; h.y = y; h.wz = z;
                h.nx = nx; h.ny = ny; h.nz = nz;
                h.dist = t;
                h.block = b;
                return h;
            }
            if (tMaxX < tMaxY && tMaxX < tMaxZ) {
                x += stepX; t = tMaxX; tMaxX += tDeltaX;
                nx = -stepX; ny = 0; nz = 0;
            } else if (tMaxY < tMaxZ) {
                y += stepY; t = tMaxY; tMaxY += tDeltaY;
                nx = 0; ny = -stepY; nz = 0;
            } else {
                z += stepZ; t = tMaxZ; tMaxZ += tDeltaZ;
                nx = 0; ny = 0; nz = -stepZ;
            }
            if (t > maxD) return null;
        }
        return null;
    }


    private int rampMask(int wx, int wz) {
        int h = height(wx, wz);
        int mask = 0;
        for (int j = 0; j < 2; j++)
        for (int i = 0; i < 2; i++) {
            int a = height(wx + i - 1, wz + j - 1), b = height(wx + i, wz + j - 1);
            int c = height(wx + i - 1, wz + j),     d = height(wx + i, wz + j);
            int mn = Math.min(Math.min(a, b), Math.min(c, d));
            int mx = Math.max(Math.max(a, b), Math.max(c, d));
            if (h == mn && mx == mn + 1) mask |= 1 << (j * 2 + i);
        }
        return mask;
    }

    public int blockAt(int wx, int y, int wz) {
        if (y < 0) return 0;
        if (y == 0) return BEDROCK;
        byte[] ov = overrides.get(colKey(wx, wz));
        if (ov != null && y <= 255) {
            byte o = ov[y];
            if (o != NO_OVERRIDE) return o & 0xFF;
        }
        return naturalBlockAt(wx, y, wz);
    }

    
    public static float[] blockColor(int b) { return colorOf(b).clone(); }

    private static float[] colorOf(int b) {
        if (isRamp(b)) b = GRASS;
        switch (b) {
            case 1: return new float[]{0.10f,0.10f,0.11f,1f};
            case 2: return new float[]{0.42f,0.42f,0.44f,1f};
            case 3: return new float[]{0.38f,0.26f,0.16f,1f};
            case 4: return new float[]{0.26f,0.52f,0.26f,1f};
            default: return new float[]{0.55f,0.38f,0.22f,1f};
        }
    }

    
    
    public static final int VERT_FLOATS = MeshBuilder.VERT_FLOATS;

    
    private final MeshBuilder mb;

    
    
    
    
    
    
    private static final byte NO_OVERRIDE = -1;
    private final java.util.concurrent.ConcurrentHashMap<Long, byte[]> overrides =
        new java.util.concurrent.ConcurrentHashMap<Long, byte[]>();

    private static long colKey(int wx, int wz) {
        return ((long)(wx & WORLD_MASK)) | ((long)(wz & WORLD_MASK) << 20);
    }

    
    public int naturalBlockAt(int wx, int y, int wz) {
        if (y < 0) return 0;
        if (y == 0) return BEDROCK;
        int h = height(wx, wz);
        if (y > h) {
            if (y == h + 1) {
                int m = rampMask(wx, wz);
                if (m != 0) return RAMP_BASE + m;
            }
            return 0;
        }
        if (y == h) return GRASS;
        if (y >= h - 3) return DIRT;
        return STONE;
    }

    

    public int buildStonePlatform(int cx, int cz, int y, int size) {
        if (y <= 0 || y > 254) return 0;
        int half = size / 2;
        int placed = 0;
        
        for (int dx = -half; dx < size - half; dx++) {
            for (int dz = -half; dz < size - half; dz++) {
                int wx = (cx + dx) & WORLD_MASK;
                int wz = (cz + dz) & WORLD_MASK;
                long key = colKey(wx, wz);
                byte[] cur = overrides.get(key);
                byte[] nuevo;
                if (cur == null) {
                    nuevo = new byte[256];
                    java.util.Arrays.fill(nuevo, NO_OVERRIDE);
                } else {
                    if (cur[y] == (byte) STONE) continue;   
                    nuevo = cur.clone();
                }
                nuevo[y] = (byte) STONE;
                overrides.put(key, nuevo);
                placed++;
            }
        }
        return placed;
    }

    


    public int digCrater(float cx, float cz, float radius, int depth) {
        int cxI = (int) Math.floor(cx), czI = (int) Math.floor(cz);
        int rI = (int) Math.ceil(radius) + 1;
        int total = 0;
        for (int dx = -rI; dx <= rI; dx++)
        for (int dz = -rI; dz <= rI; dz++) {
            int wx = cxI + dx, wz = czI + dz;
            float fdx = wx + 0.5f - cx, fdz = wz + 0.5f - cz;
            float d = (float) Math.sqrt(fdx * fdx + fdz * fdz);
            if (d > radius) continue;
            float t = 1f - d / radius;
            int prof = (int) Math.round(depth * t * t);
            if (prof <= 0) continue;
            int h = height(wx, wz);
            for (int k = 0; k < prof; k++) {
                int y = h - k;
                if (y <= 0) break;
                setOverride(wx, y, wz, (byte) 0);
                total++;
            }
        }
        return total;
    }

    
    public void setOverridePublico(int wx, int y, int wz, byte b) {
        if (y <= 0) return;
        setOverride(wx, y, wz, b);
    }

    
    public void breakBlock(int wx, int y, int wz) {
        if (y <= 0) return;
        setOverride(wx, y, wz, (byte) 0);
    }

    

    private void setOverride(int wx, int y, int wz, byte b) {
        if (y < 0 || y > 255) return;
        long key = colKey(wx, wz);
        byte[] cur = overrides.get(key);
        if (cur == null) {
            byte[] nuevo = new byte[256];
            java.util.Arrays.fill(nuevo, NO_OVERRIDE);
            nuevo[y] = b;
            byte[] prev = overrides.putIfAbsent(key, nuevo);
            if (prev == null) return;
            cur = prev;
        }
        byte[] nuevo = cur.clone();
        nuevo[y] = b;
        overrides.replace(key, cur, nuevo);
    }

    
    public java.util.Map<Long, byte[]> exportOverrides() {
        java.util.HashMap<Long, byte[]> out = new java.util.HashMap<Long, byte[]>(overrides.size());
        for (java.util.Map.Entry<Long, byte[]> e : overrides.entrySet()) {
            out.put(e.getKey(), e.getValue().clone());
        }
        return out;
    }

    
    public void restoreOverrides(long[] keys, byte[][] vals) {
        for (int i = 0; i < keys.length; i++) overrides.put(keys[i], vals[i]);
    }

    
    public int effectiveHeight(int wx, int wz) {
        byte[] ov = overrides.get(colKey(wx, wz));
        if (ov == null) return height(wx, wz);
        for (int y = 255; y >= 0; y--) {
            if (ov[y] != NO_OVERRIDE) {
                if (ov[y] != 0) return y;
                continue;
            }
            if (naturalBlockAt(wx, y, wz) != 0) return y;
        }
        return 0;
    }

    


    public int topSolidBelow(int wx, int wz, int maxY) {
        if (maxY > 255) maxY = 255;
        if (maxY < 0) return 0;
        if (overrides.get(colKey(wx, wz)) == null) {
            int natTop = height(wx, wz) + 1;           
            if (maxY > natTop) maxY = natTop;
        }
        for (int y = maxY; y > 0; y--) {
            if (blockAt(wx, y, wz) != 0) return y;
        }
        return 0;
    }

    private void tri(float ax, float ay, float az, float bx, float by, float bz,
                     float cx, float cy, float cz, float[] col, float br) {
        mb.tri(ax, ay, az, bx, by, bz, cx, cy, cz, col, br);
    }
    private void quad(float ax, float ay, float az, float bx, float by, float bz,
                      float cx, float cy, float cz, float dx, float dy, float dz,
                      float[] col, float br) {
        mb.quad(ax, ay, az, bx, by, bz, cx, cy, cz, dx, dy, dz, col, br);
    }

    private void slopeTri(float ax, float ay, float az, float bx, float by, float bz,
                          float cx, float cy, float cz, float baseY, float[] col) {
        if (ay == baseY && by == baseY && cy == baseY) return;
        tri(ax, ay, az, bx, by, bz, cx, cy, cz, col, 1f);
    }

    private void emitRamp(int wx, int y, int wz, int mask, float[] col) {
        float hA = (mask & 1) != 0 ? 1 : 0;
        float hD = (mask & 2) != 0 ? 1 : 0;
        float hB = (mask & 4) != 0 ? 1 : 0;
        float hC = (mask & 8) != 0 ? 1 : 0;
        float x0 = wx, x1 = wx + 1, z0 = wz, z1 = wz + 1, yb = y;
        float yA = yb + hA, yB = yb + hB, yC = yb + hC, yD = yb + hD;

        if (hA + hC <= hB + hD) {
            slopeTri(x0,yA,z0, x0,yB,z1, x1,yC,z1, yb, col);
            slopeTri(x0,yA,z0, x1,yC,z1, x1,yD,z0, yb, col);
        } else {
            slopeTri(x0,yA,z0, x0,yB,z1, x1,yD,z0, yb, col);
            slopeTri(x0,yB,z1, x1,yC,z1, x1,yD,z0, yb, col);
        }

        if (hA + hB > 0 && blockAt(wx - 1, y, wz) == 0)
            quad(x0,yb,z0, x0,yb,z1, x0,yB,z1, x0,yA,z0, col, 1f);
        if (hD + hC > 0 && blockAt(wx + 1, y, wz) == 0)
            quad(x1,yb,z1, x1,yb,z0, x1,yD,z0, x1,yC,z1, col, 1f);
        if (hA + hD > 0 && blockAt(wx, y, wz - 1) == 0)
            quad(x1,yb,z0, x0,yb,z0, x0,yA,z0, x1,yD,z0, col, 1f);
        if (hB + hC > 0 && blockAt(wx, y, wz + 1) == 0)
            quad(x0,yb,z1, x1,yb,z1, x1,yC,z1, x0,yB,z1, col, 1f);
    }


    
    
    
    
    
    
    

    
    private static final int TREE_CELL = 4, ROCK_CELL = 8, BUSH_CELL = 8;
    private static final int TREE_MASK = WORLD_XZ / TREE_CELL - 1;
    private static final int ROCK_MASK = WORLD_XZ / ROCK_CELL - 1;
    private static final int BUSH_MASK = WORLD_XZ / BUSH_CELL - 1;
    
    
    
    private static final int CLUSTER_CELL = 32;                       
    private static final int CLUSTER_MASK = WORLD_XZ / CLUSTER_CELL - 1;
    public static final float SPAWN_X = WORLD_XZ / 2 + 0.5f, SPAWN_Z = WORLD_XZ / 2 + 0.5f;
    private static final float SPAWN_CLEAR = 10f;
    private static final float PLAYER_PAD = 0.30f;      
    private static final float ROCK_PAD = 0.30f;        
    private static final float ROCK_SOLID_MIN = 0.90f;  

    
    private float rnd(int a, int b, int salt) {
        int h = hash(a * 73856093 + b * 19349663 + salt * 83492791 + seed * 977);
        return (h & 0xffffff) / 16777216f;
    }
    private float hf(int a, int b) {
        int h = hash(a * 7919 + b * 104729 + seed * 31 + 12345);
        return (h & 0xffff) / 65535f;
    }
    private static float clamp01(float x) { return x < 0 ? 0 : (x > 1 ? 1 : x); }

    
    private boolean propTileOk(int wx, int wz) {
        float[] o = PUDDLE_SCRATCH.get();
        if (puddleAt(wx, wz, o)) return false;              
        if (!Float.isNaN(rainYAt(wx, wz))) return false;    
        float dx = wx + 0.5f - SPAWN_X, dz = wz + 0.5f - SPAWN_Z;
        return dx * dx + dz * dz >= SPAWN_CLEAR * SPAWN_CLEAR;
    }
    private boolean flat(int wx, int wz, int h) {
        return height(wx - 1, wz) == h && height(wx + 1, wz) == h
            && height(wx, wz - 1) == h && height(wx, wz + 1) == h
            && rampMask(wx, wz) == 0;
    }
    
    
    
    private float forestNoise(int wx, int wz) {
        float a = pnoise(wx, wz, 46, 311.7f, 127.3f, 1);    
        float b = pnoise(wx, wz, 117, 71.1f, 453.9f, 2);    
        return clamp01((a * 0.7f + b * 0.3f - 0.30f) * 2.5f);
    }

    
    private float grassNoise(int wx, int wz) {
        float a = pnoise(wx, wz, 80, 200.1f, 400.2f, 7);    
        float b = pnoise(wx, wz, 220, 500.5f, 300.6f, 8);   
        return clamp01((a * 0.60f + b * 0.40f - 0.42f) * 2.8f);
    }

    


    private float clusterDensity(int wx, int wz) {
        int ci = wx >> 5, cj = wz >> 5;                               
        float sum = 0f;
        for (int dj = -1; dj <= 1; dj++)
        for (int di = -1; di <= 1; di++) {
            int ccx = ci + di, ccz = cj + dj;
            int ri = ccx & CLUSTER_MASK, rj = ccz & CLUSTER_MASK;
            float forest = forestNoise(ccx * CLUSTER_CELL + (CLUSTER_CELL >> 1),
                                       ccz * CLUSTER_CELL + (CLUSTER_CELL >> 1));
            
            if (rnd(ri, rj, 500) >= 0.55f + forest * 0.45f) continue;
            float cx = ccx * CLUSTER_CELL + CLUSTER_CELL * 0.25f + rnd(ri, rj, 501) * CLUSTER_CELL * 0.5f;
            float cz = ccz * CLUSTER_CELL + CLUSTER_CELL * 0.25f + rnd(ri, rj, 502) * CLUSTER_CELL * 0.5f;
            float r = 5f + rnd(ri, rj, 503) * 6f;                     
            float dx = wx + 0.5f - cx, dz = wz + 0.5f - cz;
            float d2 = dx * dx + dz * dz;
            if (d2 >= r * r) continue;
            float t = 1f - d2 / (r * r);
            sum += t;                                                 
        }
        return sum > 1f ? 1f : sum;
    }

    
    private boolean treeAt(int ci, int cj, float[] o, float qx, float qz, float qr) {
        return treeAtImpl(ci, cj, o, qx, qz, qr, false);
    }

    
    private boolean treeAtImpl(int ci, int cj, float[] o, float qx, float qz, float qr, boolean ignoreBroken) {
        return treeCore(ci, cj, o, qx, qz, qr, ignoreBroken ? TF_IGNORE_BROKEN : 0);
    }

    
    private static final int TF_IGNORE_BROKEN = 1;   
    private static final int TF_IGNORE_DENSITY = 2;  
    private static final int TF_SAPLING = 4;         
    private static final ThreadLocal<float[]> TREE_SCRATCH = new ThreadLocal<float[]>() {
        @Override protected float[] initialValue() { return new float[32]; }
    };

    
    public static final int SP_OAK = 0, SP_PINE = 1, SP_BIRCH = 2, SP_WILLOW = 3;
    private static final float WILLOW_RANGE = 7.5f;          

    
    private boolean nearPuddle(int wx, int wz, float range) {
        int ci = Math.floorDiv(wx, PUDDLE_CELL), cj = Math.floorDiv(wz, PUDDLE_CELL);
        for (int dj = -1; dj <= 1; dj++)
        for (int di = -1; di <= 1; di++) {
            int ccx = ci + di, ccz = cj + dj;
            if (rnd(ccx, ccz, 200) >= PUDDLE_CHANCE) continue;
            float px = ccx * PUDDLE_CELL + 3f + rnd(ccx, ccz, 201) * (PUDDLE_CELL - 6);
            float pz = ccz * PUDDLE_CELL + 3f + rnd(ccx, ccz, 202) * (PUDDLE_CELL - 6);
            float r  = PUDDLE_R_MIN + rnd(ccx, ccz, 203) * (PUDDLE_R_MAX - PUDDLE_R_MIN);
            float dx = wx + 0.5f - px, dz = wz + 0.5f - pz;
            float lim = r + range;
            if (dx * dx + dz * dz < lim * lim) return true;
        }
        return false;
    }

    
    private float birchNoise(int wx, int wz) { return pnoise(wx, wz, 70, 123.4f, 871.2f, 5); }

    
    private int deciduousSpecies(int wx, int wz, int ri, int rj, boolean nearW) {
        if (nearW && rnd(ri, rj, 11) < 0.75f) return SP_WILLOW;
        if (birchNoise(wx, wz) + (rnd(ri, rj, 12) - 0.5f) * 0.16f > 0.55f) return SP_BIRCH;
        return SP_OAK;
    }

    private void emitTreeModel(int species, int ci, int cj, float[] o) {
        switch (species) {
            case SP_PINE:   Pine.build(mb, ci, cj, o); break;
            case SP_BIRCH:  Birch.build(mb, ci, cj, o); break;
            case SP_WILLOW: Willow.build(mb, ci, cj, o); break;
            default:        Oak.build(mb, ci, cj, o); break;
        }
    }

    private boolean treeCore(int ci, int cj, float[] o, float qx, float qz, float qr, int flags) {
        int ri = ci & TREE_MASK, rj = cj & TREE_MASK;
        
        float[] pl = planted.isEmpty() ? null : planted.get(bkey(PROP_TREE, ri, rj));
        float g = 1f;
        if (pl != null) {
            g = treeGrowth(pl);
            if (g < 0f) { if ((flags & TF_SAPLING) == 0) return false; g = 1f; }
        }
        if ((flags & TF_IGNORE_BROKEN) == 0 && isBroken(PROP_TREE, ri, rj)) return false;
        int wx = ci * TREE_CELL + 1 + (int) (rnd(ri, rj, 1) * (TREE_CELL - 2));
        int wz = cj * TREE_CELL + 1 + (int) (rnd(ri, rj, 2) * (TREE_CELL - 2));
        if (qr > 0) {
            float dx = wx + 0.5f - qx, dz = wz + 0.5f - qz;
            if (dx * dx + dz * dz > qr * qr) return false;
        }
        if (!propTileOk(wx, wz)) return false;
        int h = height(wx, wz);
        if (h >= 200) return false;   
        
        
        boolean nearW = nearPuddle(wx, wz, WILLOW_RANGE);
        if (pl == null && (flags & TF_IGNORE_DENSITY) == 0) {
            float cluster = clusterDensity(wx, wz);
            float p = 0.02f + forestNoise(wx, wz) * 0.12f + cluster * 0.95f;
            if (nearW) p += 0.22f;                    
            if (rnd(ri, rj, 3) >= p) return false;
        }
        if (!flat(wx, wz, h)) return false;

        float spec = pnoise(wx, wz, 37, 901.3f, 17.9f, 3) * 0.7f + clamp01((h - 45) / 60f) * 0.5f;
        boolean pine = spec + (rnd(ri, rj, 4) - 0.5f) * 0.25f > 0.48f;
        int species = pine ? SP_PINE : deciduousSpecies(wx, wz, ri, rj, nearW);
        float H, r;
        if (species == SP_PINE)        { H = 11f + rnd(ri, rj, 5) * 5f;   r = 0.45f + rnd(ri, rj, 6) * 0.15f; }
        else if (species == SP_BIRCH)  { H = 10f + rnd(ri, rj, 5) * 4f;   r = 0.30f + rnd(ri, rj, 6) * 0.10f; }
        else if (species == SP_WILLOW) { H = 8f + rnd(ri, rj, 5) * 3f;    r = 0.62f + rnd(ri, rj, 6) * 0.18f; }
        else                           { H = 9.5f + rnd(ri, rj, 5) * 4f;  r = 0.55f + rnd(ri, rj, 6) * 0.20f; }
        if (pl != null) { H *= g; r *= g; }          
        o[0] = wx + 0.5f + (rnd(ri, rj, 7) - 0.5f) * 0.5f;
        o[1] = wz + 0.5f + (rnd(ri, rj, 8) - 0.5f) * 0.5f;
        o[2] = h + 1;
        o[3] = species == SP_PINE ? 1 : 0;
        o[4] = H; o[5] = r; o[6] = wx; o[7] = wz; o[8] = species;
        return true;
    }

    
    private int rockAt(int ci, int cj, float[] o, float qx, float qz, float qr) {
        int ri = ci & ROCK_MASK, rj = cj & ROCK_MASK;
        if (isBroken(PROP_ROCK, ri, rj)) return 0;
        int wx = ci * ROCK_CELL + 1 + (int) (rnd(ri, rj, 21) * (ROCK_CELL - 2));
        int wz = cj * ROCK_CELL + 1 + (int) (rnd(ri, rj, 22) * (ROCK_CELL - 2));
        if (qr > 0) {
            float dx = wx + 0.5f - qx, dz = wz + 0.5f - qz;
            if (dx * dx + dz * dz > qr * qr) return 0;
        }
        if (!propTileOk(wx, wz)) return 0;
        int h = height(wx, wz);
        float p = (h >= 200 ? 0.55f : (h >= 62 ? 0.28f : 0.16f)) * (ROCK_CELL * ROCK_CELL) / 81f;  
        if (rnd(ri, rj, 23) >= p) return 0;
        if (!flat(wx, wz, h)) return 0;

        float t = rnd(ri, rj, 24), u = rnd(ri, rj, 25);
        float r; int n = 1;
        if (t < 0.20f)      { r = 1.5f + u * 1.1f; n = 2 + (rnd(ri, rj, 26) < 0.5f ? 1 : 0); } 
        else if (t < 0.55f) { r = 0.95f + u * 0.7f; }                                          
        else                { r = 0.3f + u * 0.25f; }                                         

        float x = wx + 0.5f + (rnd(ri, rj, 27) - 0.5f) * 0.4f;
        float z = wz + 0.5f + (rnd(ri, rj, 28) - 0.5f) * 0.4f;
        for (int k = 0; k < n; k++) {
            float rx = x, rz = z, rr = r;
            if (k > 0) {
                float ang = rnd(ri, rj, 30 + k) * 6.2832f;
                float dist = r + 0.5f + rnd(ri, rj, 40 + k) * 1.0f;
                rx = x + (float) Math.cos(ang) * dist;
                rz = z + (float) Math.sin(ang) * dist;
                rr = 0.35f + rnd(ri, rj, 50 + k) * 0.5f;
            }
            float ry = rr * (0.60f + rnd(ri, rj, 60 + k) * 0.30f);
            int base = k * 8;
            o[base]     = rx;
            o[base + 1] = rz;
            o[base + 2] = height((int) Math.floor(rx), (int) Math.floor(rz)) + 1;
            o[base + 3] = rr;
            o[base + 4] = ry;
            o[base + 5] = wx; o[base + 6] = wz;
            o[base + 7] = (1.2f * ry >= ROCK_SOLID_MIN) ? 1 : 0;
        }
        return n;
    }

    
    private boolean bushAt(int ci, int cj, float[] o) { return bushAtImpl(ci, cj, o, false); }

    
    private boolean bushAtImpl(int ci, int cj, float[] o, boolean ignoreDensity) {
        int ri = ci & BUSH_MASK, rj = cj & BUSH_MASK;
        if (isBroken(PROP_BUSH, ri, rj)) return false;
        float[] pl = planted.isEmpty() ? null : planted.get(bkey(PROP_BUSH, ri, rj));
        int wx = ci * BUSH_CELL + 1 + (int) (rnd(ri, rj, 71) * (BUSH_CELL - 2));
        int wz = cj * BUSH_CELL + 1 + (int) (rnd(ri, rj, 72) * (BUSH_CELL - 2));
        if (!propTileOk(wx, wz)) return false;
        int h = height(wx, wz);
        if (h >= 200) return false;
        if (pl == null && !ignoreDensity) {
            float p = (0.10f + forestNoise(wx, wz) * 0.40f) * (BUSH_CELL * BUSH_CELL) / 36f;  
            if (rnd(ri, rj, 73) >= p) return false;
        }
        if (!flat(wx, wz, h)) return false;
        o[0] = wx + 0.5f + (rnd(ri, rj, 74) - 0.5f) * 0.5f;
        o[1] = wz + 0.5f + (rnd(ri, rj, 75) - 0.5f) * 0.5f;
        o[2] = h + 1;
        o[3] = 0.8f + rnd(ri, rj, 76) * 0.5f;
        if (pl != null) o[3] *= smallGrowth(pl);          
        
        o[4] = (rnd(ri, rj, 81) < 0.35f && rnd(ri, rj, 82) < 0.4f) ? 1 : 0;
        o[6] = wx; o[7] = wz;
        return true;
    }

    
    
    
    
    
    
    
    
    public static final int PROP_BUSH = 1, PROP_ROCK = 2, PROP_TREE = 3, PROP_VEG = 4;
    public static final int PROP_MUSH = 6;      
    public static final int PROP_SAPLING = 5;   
    public static final int PROP_STUMP = 7;     
    public static final int VEG_FERN = 0, VEG_BROADLEAF = 1, VEG_SAPLING = 2;   
    public static final float VEG_SCALE_MAX = 1.2f;                                 

    public static class PropHit {
        public int type, ri, rj, chunkX, chunkZ;
        public float dist;
        public boolean berries;
        public int kind;           
        public float size;         
        public int ciRaw, cjRaw;   
        public boolean stump;      
        public boolean big;        
        public int need;           
        public int rocks;          
        public long key() { return type * 1000000L + ri * 1000L + rj; }
    }

    
    public static class TreeHit extends PropHit {
        public int ci, cj;
        public float x, z, baseY, r, H, hitY;
        public boolean pine;
        public int species;        
        public boolean stump;      
    }

    private final java.util.concurrent.ConcurrentHashMap<Long, float[]> broken =
        new java.util.concurrent.ConcurrentHashMap<Long, float[]>();

    private static long bkey(int type, int ri, int rj) { return ((long) type << 40) | ((long) ri << 20) | rj; }
    private boolean isBroken(int type, int ri, int rj) {
        return !broken.isEmpty() && broken.containsKey(bkey(type, ri, rj));
    }

    
    public java.util.Map<Long, float[]> exportBroken() {
        return new java.util.HashMap<Long, float[]>(broken);
    }

    
    public void restoreBroken(long[] keys, float[][] vals) {
        for (int i = 0; i < keys.length; i++) broken.put(keys[i], vals[i]);
    }

    
    
    
    
    
    
    
    
    
    
    
    
    
    
    
    public static final float RESPAWN_MIN = 10f, RESPAWN_MAX = 600f;   
    public static final float SMALL_DAYS = 2f;                         
    public static final float SAPLING_DAYS = 5f, MATURE_DAYS = 14f;    
    private static final int SMALL_STAGES = 6, SAP_STAGES = 6, TREE_STAGES = 9;
    private static final float REVIVE_DAYS = 3f, REVIVE_HEAT = 60f;    
    private static final float HEAT_HALF_LIFE_DAYS = 8f, HEAT_REF = 240f, HEAT_FLOOR = 0.08f, HEAT_SPREAD = 0.35f;
    private static final float PLANT_MIN_DIST = 8f;                    
    private static final int PLANT_RING = 4, MAX_PLANTS_PER_TICK = 8, MAX_RETRIES = 4;

    
    public interface SpotFilter { boolean ok(float x, float z); }

    
    public volatile float dayLen = 1200f;
    private volatile float nowT = 0f;
    private float lastTick = 0f;

    private final java.util.concurrent.ConcurrentHashMap<Long, float[]> planted =
        new java.util.concurrent.ConcurrentHashMap<Long, float[]>();
    private final java.util.ArrayList<float[]> pending = new java.util.ArrayList<float[]>();   
    private final java.util.HashMap<Integer, Float> heat = new java.util.HashMap<Integer, Float>();
    private final java.util.Random growRng = new java.util.Random();
    private int visCx = -1, visCz = -1;
    private float visT = 0f;

    
    public synchronized void setNow(float t) { nowT = t; lastTick = t; }
    public float getNow() { return nowT; }

    private int plantStage(float[] pl) {
        float age = (nowT - pl[0]) / dayLen;           
        if (age < 0f) age = 0f;
        if ((int) pl[3] == PROP_TREE) {
            if (age < SAPLING_DAYS) return (int) (age / SAPLING_DAYS * SAP_STAGES);          
            float p = Math.min(1f, (age - SAPLING_DAYS) / (MATURE_DAYS - SAPLING_DAYS));
            return SAP_STAGES + (int) (p * TREE_STAGES);                                      
        }
        return (int) (Math.min(1f, age / SMALL_DAYS) * SMALL_STAGES);                         
    }
    
    private float smallGrowth(float[] pl) { return 0.15f + 0.85f * plantStage(pl) / SMALL_STAGES; }
    
    private float treeGrowth(float[] pl) {
        int st = plantStage(pl);
        if (st < SAP_STAGES) return -1f;
        return 0.30f + 0.70f * (st - SAP_STAGES) / TREE_STAGES;
    }

    
    private static int chunkIdx(float t) { return Math.floorMod(Math.floorDiv((int) Math.floor(t), CSX), CHUNKS); }
    private static int heatKey(int cx, int cz) { return Math.floorMod(cz, CHUNKS) * CHUNKS + Math.floorMod(cx, CHUNKS); }
    private void addHeat(int cx, int cz, float v) {
        int k = heatKey(cx, cz);
        Float c = heat.get(k);
        heat.put(k, (c == null ? 0f : c) + v);
    }
    private float heatAt(int cx, int cz) { Float c = heat.get(heatKey(cx, cz)); return c == null ? 0f : c; }
    
    private float plantWeight(int cx, int cz) { return Math.max(HEAT_FLOOR, 1f / (1f + heatAt(cx, cz) / HEAT_REF)); }

    private void flushVisit() {
        if (visT > 0f && visCx >= 0) {
            addHeat(visCx, visCz, visT);
            for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++)
                if (dx != 0 || dz != 0) addHeat(visCx + dx, visCz + dz, visT * HEAT_SPREAD);
        }
        visT = 0f;
    }

    
    public java.util.ArrayList<PropHit> propsSobreBloque(int wx, int y, int wz) {
        java.util.ArrayList<PropHit> out = new java.util.ArrayList<PropHit>();
        float[] o = new float[32];
        
        int c0 = Math.floorDiv(wx, VEG_CELL), d0 = Math.floorDiv(wz, VEG_CELL);
        for (int di = -1; di <= 1; di++) for (int dj = -1; dj <= 1; dj++) {
            if (!vegAt(c0 + di, d0 + dj, o)) continue;
            if ((int) Math.floor(o[0]) == wx && (int) Math.floor(o[1]) == wz && (int) (o[2] - 1) == y) {
                PropHit h = new PropHit();
                h.type = PROP_VEG; h.kind = (int) o[4]; h.size = o[8];
                h.ri = (c0 + di) & VEG_MASK; h.rj = (d0 + dj) & VEG_MASK;
                h.ciRaw = c0 + di; h.cjRaw = d0 + dj;
                h.chunkX = chunkOf(o[6]); h.chunkZ = chunkOf(o[7]);
                out.add(h);
            }
        }
        
        c0 = Math.floorDiv(wx, BUSH_CELL); d0 = Math.floorDiv(wz, BUSH_CELL);
        for (int di = -1; di <= 1; di++) for (int dj = -1; dj <= 1; dj++) {
            if (!bushAt(c0 + di, d0 + dj, o)) continue;
            if ((int) Math.floor(o[0]) == wx && (int) Math.floor(o[1]) == wz && (int) (o[2] - 1) == y) {
                PropHit h = new PropHit();
                h.type = PROP_BUSH; h.berries = o[4] > 0.5f;
                h.ri = (c0 + di) & BUSH_MASK; h.rj = (d0 + dj) & BUSH_MASK;
                h.ciRaw = c0 + di; h.cjRaw = d0 + dj;
                h.chunkX = chunkOf(o[6]); h.chunkZ = chunkOf(o[7]);
                out.add(h);
            }
        }
        
        c0 = Math.floorDiv(wx, WILD_CELL); d0 = Math.floorDiv(wz, WILD_CELL);
        for (int di = -1; di <= 1; di++) for (int dj = -1; dj <= 1; dj++) {
            if (!wildAt(c0 + di, d0 + dj, o)) continue;
            if ((int) Math.floor(o[0]) == wx && (int) Math.floor(o[1]) == wz && (int) (o[2] - 1) == y) {
                PropHit h = new PropHit();
                h.type = PROP_MUSH;
                h.ri = (c0 + di) & WILD_MASK; h.rj = (d0 + dj) & WILD_MASK;
                h.ciRaw = c0 + di; h.cjRaw = d0 + dj;
                h.chunkX = chunkOf(o[6]); h.chunkZ = chunkOf(o[7]);
                out.add(h);
            }
        }
        
        c0 = Math.floorDiv(wx, TREE_CELL); d0 = Math.floorDiv(wz, TREE_CELL);
        for (int di = -1; di <= 1; di++) for (int dj = -1; dj <= 1; dj++) {
            if (!treeAtImpl(c0 + di, d0 + dj, o, 0, 0, 0, true)) continue;
            if (isBroken(PROP_TREE, (c0 + di) & TREE_MASK, (d0 + dj) & TREE_MASK)) continue;   
            if ((int) Math.floor(o[0]) == wx && (int) Math.floor(o[1]) == wz && (int) (o[2] - 1) == y) {
                PropHit h = new PropHit();
                h.type = PROP_TREE;
                h.ri = (c0 + di) & TREE_MASK; h.rj = (d0 + dj) & TREE_MASK;
                h.ciRaw = c0 + di; h.cjRaw = d0 + dj;
                h.chunkX = chunkOf(o[6]); h.chunkZ = chunkOf(o[7]);
                out.add(h);
            }
        }
        return out;
    }

    
    public TreeHit armarTreeHit(int ci, int cj) {
        float[] o = new float[32];
        if (!treeAtImpl(ci, cj, o, 0, 0, 0, true)) return null;
        if (isBroken(PROP_TREE, ci & TREE_MASK, cj & TREE_MASK)) return null;
        TreeHit t = new TreeHit();
        t.type = PROP_TREE; t.ri = ci & TREE_MASK; t.rj = cj & TREE_MASK;
        t.ci = ci; t.cj = cj;
        t.x = o[0]; t.z = o[1]; t.baseY = o[2]; t.r = o[5]; t.H = o[4];
        t.pine = o[3] > 0.5f;
        t.species = (int) o[8];
        t.hitY = o[2] + 1f;
        t.dist = 0;
        t.big = false;
        t.need = (int) Math.ceil(4f + o[5] * 6f);
        t.chunkX = chunkOf(o[6]); t.chunkZ = chunkOf(o[7]);
        return t;
    }

    
    public synchronized void breakStump(int ri, int rj, float now, int chunkX, int chunkZ) {
        broken.put(bkey(PROP_STUMP, ri, rj), new float[]{now, chunkX, chunkZ, PROP_STUMP});
    }

    
    public synchronized void visit(float px, float pz, float dt) {
        int cx = chunkIdx(px), cz = chunkIdx(pz);
        if (cx != visCx || cz != visCz) { flushVisit(); visCx = cx; visCz = cz; }
        visT += dt;
        if (visT >= 1f) flushVisit();
    }

    
    public synchronized void breakProp(PropHit h, float now) {
        float[] pl = null;
        if (h.type == PROP_SAPLING) {
            planted.remove(bkey(PROP_TREE, h.ri, h.rj));            
        } else if ((h.type == PROP_BUSH || h.type == PROP_VEG)
                   && (pl = planted.remove(bkey(h.type, h.ri, h.rj))) != null) {
            
        } else {
            broken.put(bkey(h.type, h.ri, h.rj), new float[]{now, h.chunkX, h.chunkZ, h.type});
        }
        int plantType = -1;
        if (h.type == PROP_BUSH) plantType = PROP_BUSH;
        else if (h.type == PROP_VEG) plantType = h.kind == VEG_SAPLING ? PROP_TREE : PROP_VEG;
        else if (h.type == PROP_SAPLING) plantType = PROP_TREE;
        if (plantType >= 0)
            pending.add(new float[]{now + RESPAWN_MIN + growRng.nextFloat() * (RESPAWN_MAX - RESPAWN_MIN), plantType, 0});
    }

    


    public synchronized java.util.List<int[]> growthTick(float now, float px, float pz, SpotFilter filter) {
        java.util.ArrayList<int[]> out = new java.util.ArrayList<int[]>();
        float dt = Math.max(0f, now - lastTick);
        lastTick = now;
        nowT = now;
        flushVisit();

        
        if (dt > 0f && !heat.isEmpty()) {
            float f = (float) Math.exp(-dt * 0.6931472f / (HEAT_HALF_LIFE_DAYS * dayLen));
            for (java.util.Iterator<java.util.Map.Entry<Integer, Float>> it = heat.entrySet().iterator(); it.hasNext();) {
                java.util.Map.Entry<Integer, Float> e = it.next();
                float v = e.getValue() * f;
                if (v < 0.05f) it.remove(); else e.setValue(v);
            }
        }

        
        java.util.ArrayList<float[]> retry = new java.util.ArrayList<float[]>();
        int done = 0;
        for (java.util.Iterator<float[]> it = pending.iterator(); it.hasNext() && done < MAX_PLANTS_PER_TICK;) {
            float[] pe = it.next();
            if (pe[0] > now) continue;
            it.remove();
            done++;
            int[] c = plantOne((int) pe[1], now, px, pz, filter);
            if (c != null) out.add(c);
            else if (pe[2] < MAX_RETRIES) { pe[0] = now + 20f + growRng.nextFloat() * 40f; pe[2] += 1f; retry.add(pe); }
        }
        pending.addAll(retry);

        
        for (float[] v : planted.values()) {
            int st = plantStage(v);
            if (st != (int) v[4]) { v[4] = st; out.add(new int[]{(int) v[1], (int) v[2]}); }
        }

        
        float reviveAge = REVIVE_DAYS * dayLen;
        for (java.util.Map.Entry<Long, float[]> e : broken.entrySet()) {
            float[] v = e.getValue();
            int t = (int) v[3];
            if ((t == PROP_BUSH || t == PROP_VEG) && now - v[0] >= reviveAge && heatAt((int) v[1], (int) v[2]) < REVIVE_HEAT) {
                broken.remove(e.getKey());
                out.add(new int[]{(int) v[1], (int) v[2]});
            }
        }

        
        java.util.ArrayList<int[]> uniq = new java.util.ArrayList<int[]>();
        outer:
        for (int[] c : out) {
            for (int[] u : uniq) if (u[0] == c[0] && u[1] == c[1]) continue outer;
            uniq.add(c);
        }
        return uniq;
    }

    
    private int[] plantOne(int type, float now, float px, float pz, SpotFilter filter) {
        int pcx = chunkIdx(px), pcz = chunkIdx(pz);
        for (int attempt = 0; attempt < 3; attempt++) {
            
            int[] cxs = new int[8], czs = new int[8];
            float[] ws = new float[8];
            float total = 0f;
            for (int i = 0; i < 8; i++) {
                int dx, dz;
                do {
                    dx = growRng.nextInt(2 * PLANT_RING + 1) - PLANT_RING;
                    dz = growRng.nextInt(2 * PLANT_RING + 1) - PLANT_RING;
                } while (dx == 0 && dz == 0);
                cxs[i] = Math.floorMod(pcx + dx, CHUNKS); czs[i] = Math.floorMod(pcz + dz, CHUNKS);
                ws[i] = plantWeight(cxs[i], czs[i]);
                total += ws[i];
            }
            float r = growRng.nextFloat() * total;
            int pick = 7;
            for (int i = 0; i < 8; i++) { r -= ws[i]; if (r <= 0f) { pick = i; break; } }
            int[] res = plantInChunk(type, cxs[pick], czs[pick], now, px, pz, filter);
            if (res != null) return res;
        }
        return null;
    }

    private int[] plantInChunk(int type, int ccx, int ccz, float now, float px, float pz, SpotFilter filter) {
        int cell = type == PROP_BUSH ? BUSH_CELL : (type == PROP_VEG ? VEG_CELL : TREE_CELL);
        int bx = ccx * CSX, bz = ccz * CSZ;
        int c0 = Math.floorDiv(bx, cell), c1 = Math.floorDiv(bx + CSX - 1, cell);
        int d0 = Math.floorDiv(bz, cell), d1 = Math.floorDiv(bz + CSZ - 1, cell);
        float[] o = new float[32];
        for (int tries = 0; tries < 12; tries++) {
            int ci = c0 + growRng.nextInt(c1 - c0 + 1), cj = d0 + growRng.nextInt(d1 - d0 + 1);
            boolean valid;
            long key;
            if (type == PROP_BUSH) {
                int ri = ci & BUSH_MASK, rj = cj & BUSH_MASK;
                key = bkey(PROP_BUSH, ri, rj);
                if (planted.containsKey(key) || broken.containsKey(key)) continue;
                if (bushAtImpl(ci, cj, o, false)) continue;               
                valid = bushAtImpl(ci, cj, o, true);
            } else if (type == PROP_VEG) {
                int ri = ci & VEG_MASK, rj = cj & VEG_MASK;
                key = bkey(PROP_VEG, ri, rj);
                if (planted.containsKey(key) || broken.containsKey(key)) continue;
                if (vegAtImpl(ci, cj, o, false)) continue;
                valid = vegAtImpl(ci, cj, o, true);
            } else {
                int ri = ci & TREE_MASK, rj = cj & TREE_MASK;
                key = bkey(PROP_TREE, ri, rj);
                if (planted.containsKey(key) || broken.containsKey(key)) continue;
                if (treeCore(ci, cj, o, 0, 0, 0, TF_IGNORE_BROKEN)) continue;   
                valid = treeCore(ci, cj, o, 0, 0, 0, TF_IGNORE_BROKEN | TF_IGNORE_DENSITY);
            }
            if (!valid) continue;
            int wx = (int) Math.floor(o[0]), wz = (int) Math.floor(o[1]);
            int h = (int) o[2] - 1;
            if (blockAt(wx, h, wz) != GRASS || blockAt(wx, h + 1, wz) != 0) continue;   
            if (type == PROP_TREE && (blockAt(wx, h + 2, wz) != 0)) continue;
            float dx = Math.abs(o[0] - px), dz = Math.abs(o[1] - pz);
            dx = Math.min(dx, WORLD_XZ - dx); dz = Math.min(dz, WORLD_XZ - dz);
            if (dx * dx + dz * dz < PLANT_MIN_DIST * PLANT_MIN_DIST) continue;
            if (filter != null && !filter.ok(o[0], o[1])) continue;
            int chX = chunkOf(o[6]), chZ = chunkOf(o[7]);
            float[] pl = new float[]{now, chX, chZ, type, 0};
            planted.put(key, pl);
            pl[4] = plantStage(pl);
            return new int[]{chX, chZ};
        }
        return null;
    }

    
    public java.util.Map<Long, float[]> exportPlanted() {
        java.util.HashMap<Long, float[]> out = new java.util.HashMap<Long, float[]>();
        for (java.util.Map.Entry<Long, float[]> e : planted.entrySet()) out.put(e.getKey(), e.getValue().clone());
        return out;
    }
    public synchronized java.util.ArrayList<float[]> exportPending() {
        java.util.ArrayList<float[]> out = new java.util.ArrayList<float[]>();
        for (float[] p : pending) out.add(p.clone());
        return out;
    }
    public synchronized java.util.ArrayList<float[]> exportHeat() {
        flushVisit();
        java.util.ArrayList<float[]> out = new java.util.ArrayList<float[]>();
        for (java.util.Map.Entry<Integer, Float> e : heat.entrySet()) out.add(new float[]{e.getKey(), e.getValue()});
        return out;
    }
    
    public void restorePlanted(long[] keys, float[][] vals) {
        for (int i = 0; i < keys.length; i++) planted.put(keys[i], vals[i]);
    }
    public synchronized void restorePending(java.util.List<float[]> list) {
        for (float[] p : list) pending.add(p.clone());
    }
    public synchronized void restoreHeat(java.util.List<float[]> list) {
        for (float[] h : list) heat.put((int) h[0], h[1]);
    }

    private static float raySphere(float ox, float oy, float oz, float dx, float dy, float dz,
                                   float cx, float cy, float cz, float r, float maxT) {
        float mx = cx - ox, my = cy - oy, mz = cz - oz;
        float tc = mx * dx + my * dy + mz * dz;
        if (tc < -r) return -1f;
        float d2 = mx * mx + my * my + mz * mz - tc * tc;
        if (d2 > r * r) return -1f;
        float t = Math.max(0f, tc - (float) Math.sqrt(r * r - d2));
        return t <= maxT ? t : -1f;
    }

    private static int chunkOf(float tile) {
        return Math.floorMod(Math.floorDiv((int) tile, CSX), CHUNKS);
    }

    

    public PropHit raycastProp(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
        PropHit best = null;
        float bestT = maxD;
        float[] o = new float[32];
        int ix = (int) Math.floor(ox), iz = (int) Math.floor(oz);
        int R = (int) Math.ceil(maxD) + 2;
        
        for (int ci = Math.floorDiv(ix - R, VEG_CELL); ci <= Math.floorDiv(ix + R, VEG_CELL); ci++)
        for (int cj = Math.floorDiv(iz - R, VEG_CELL); cj <= Math.floorDiv(iz + R, VEG_CELL); cj++) {
            if (!vegAt(ci, cj, o)) continue;
            float s = o[3];
            int kind = (int) o[4];
            float t = -1f;
            if (kind == VEG_SAPLING) {                                       
                float t1 = raySphere(ox, oy, oz, dx, dy, dz, o[0], o[2] + 0.5f * s, o[1], 0.45f * s, bestT);
                float t2 = raySphere(ox, oy, oz, dx, dy, dz, o[0], o[2] + 1.4f * s, o[1], 0.45f * s, bestT);
                float t3 = raySphere(ox, oy, oz, dx, dy, dz, o[0], o[2] + 2.3f * s, o[1], 0.9f * s, bestT);
                for (float tt : new float[]{t1, t2, t3}) if (tt >= 0f && (t < 0f || tt < t)) t = tt;
            } else {
                t = raySphere(ox, oy, oz, dx, dy, dz, o[0], o[2] + 0.55f * s, o[1], 0.85f * s, bestT);
            }
            if (t >= 0f && t < bestT) {
                bestT = t;
                best = new PropHit();
                best.type = PROP_VEG; best.kind = kind; best.size = o[8];
                best.ri = ci & VEG_MASK; best.rj = cj & VEG_MASK;
                best.dist = t; best.berries = false;
                best.chunkX = chunkOf(o[6]); best.chunkZ = chunkOf(o[7]);
            }
        }
        
        if (!planted.isEmpty())
        for (int ci = Math.floorDiv(ix - R, TREE_CELL); ci <= Math.floorDiv(ix + R, TREE_CELL); ci++)
        for (int cj = Math.floorDiv(iz - R, TREE_CELL); cj <= Math.floorDiv(iz + R, TREE_CELL); cj++) {
            if (!plantedSaplingAt(ci, cj, o)) continue;
            float s = o[3];
            float t1 = raySphere(ox, oy, oz, dx, dy, dz, o[0], o[2] + 0.5f * s, o[1], 0.45f * s, bestT);
            float t2 = raySphere(ox, oy, oz, dx, dy, dz, o[0], o[2] + 1.4f * s, o[1], 0.45f * s, bestT);
            float t3 = raySphere(ox, oy, oz, dx, dy, dz, o[0], o[2] + 2.3f * s, o[1], 0.9f * s, bestT);
            float t = -1f;
            for (float tt : new float[]{t1, t2, t3}) if (tt >= 0f && (t < 0f || tt < t)) t = tt;
            if (t >= 0f && t < bestT) {
                bestT = t;
                best = new PropHit();
                best.type = PROP_SAPLING; best.kind = VEG_SAPLING; best.size = o[8];
                best.ri = ci & TREE_MASK; best.rj = cj & TREE_MASK;
                best.dist = t; best.berries = false;
                best.chunkX = chunkOf(o[6]); best.chunkZ = chunkOf(o[7]);
            }
        }
        for (int ci = Math.floorDiv(ix - R, BUSH_CELL); ci <= Math.floorDiv(ix + R, BUSH_CELL); ci++)
        for (int cj = Math.floorDiv(iz - R, BUSH_CELL); cj <= Math.floorDiv(iz + R, BUSH_CELL); cj++) {
            if (bushAt(ci, cj, o)) {
                float s = o[3];
                float t = raySphere(ox, oy, oz, dx, dy, dz, o[0], o[2] + 0.55f * s, o[1], 1.05f * s, bestT);
                if (t >= 0f && t < bestT) {
                    bestT = t;
                    best = new PropHit();
                    best.type = PROP_BUSH; best.ri = ci & BUSH_MASK; best.rj = cj & BUSH_MASK;
                    best.dist = t; best.berries = o[4] > 0.5f;
                    best.chunkX = chunkOf(o[6]); best.chunkZ = chunkOf(o[7]);
                }
            }
            int n = rockAt(ci, cj, o, 0, 0, 0);
            if (n == 1 && o[3] < 0.6f) {
                float t = raySphere(ox, oy, oz, dx, dy, dz, o[0], o[2] + o[4] * 0.4f, o[1], o[3] * 1.25f + 0.15f, bestT);
                if (t >= 0f && t < bestT) {
                    bestT = t;
                    best = new PropHit();
                    best.type = PROP_ROCK; best.ri = ci & ROCK_MASK; best.rj = cj & ROCK_MASK;
                    best.dist = t; best.berries = false; best.big = false; best.rocks = 1;
                    best.chunkX = chunkOf(o[5]); best.chunkZ = chunkOf(o[6]);
                }
            } else if (n > 0) {
                
                
                float bt = bestT;
                for (int k = 0; k < n; k++) {
                    int b = k * 8;
                    float t = raySphere(ox, oy, oz, dx, dy, dz, o[b], o[b + 2] + o[b + 4] * 0.4f, o[b + 1],
                                        o[b + 3] * 1.1f + 0.15f, bt);
                    if (t >= 0f && t < bt) bt = t;
                }
                if (bt < bestT) {
                    bestT = bt;
                    best = new PropHit();
                    best.type = PROP_ROCK; best.ri = ci & ROCK_MASK; best.rj = cj & ROCK_MASK;
                    best.dist = bt; best.berries = false; best.big = true; best.rocks = n;
                    best.need = n > 1 ? 12 : (o[3] > 1.3f ? 9 : 6);
                    best.chunkX = chunkOf(o[5]); best.chunkZ = chunkOf(o[6]);
                }
            }
        }
        
        for (int ci = Math.floorDiv(ix - R, WILD_CELL); ci <= Math.floorDiv(ix + R, WILD_CELL); ci++)
        for (int cj = Math.floorDiv(iz - R, WILD_CELL); cj <= Math.floorDiv(iz + R, WILD_CELL); cj++) {
            if (!wildAt(ci, cj, o)) continue;
            float t = raySphere(ox, oy, oz, dx, dy, dz, o[0], o[2] + 0.12f, o[1], 0.22f, bestT);
            if (t >= 0f && t < bestT) {
                bestT = t;
                best = new PropHit();
                best.type = PROP_MUSH; best.ri = ci & WILD_MASK; best.rj = cj & WILD_MASK;
                best.dist = t; best.berries = false;
                best.chunkX = chunkOf(o[6]); best.chunkZ = chunkOf(o[7]);
            }
        }
        return best;
    }

    
    public TreeHit raycastTree(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
        float a = dx * dx + dz * dz;
        if (a < 1e-6f) return null;
        TreeHit best = null;
        float bestT = maxD;
        float[] o = new float[32];
        int ix = (int) Math.floor(ox), iz = (int) Math.floor(oz);
        int R = (int) Math.ceil(maxD) + 2;
        for (int ci = Math.floorDiv(ix - R, TREE_CELL); ci <= Math.floorDiv(ix + R, TREE_CELL); ci++)
        for (int cj = Math.floorDiv(iz - R, TREE_CELL); cj <= Math.floorDiv(iz + R, TREE_CELL); cj++) {
            if (!treeAtImpl(ci, cj, o, 0, 0, 0, true)) continue;
            boolean esTocon = isBroken(PROP_TREE, ci & TREE_MASK, cj & TREE_MASK);
            if (esTocon && isBroken(PROP_STUMP, ci & TREE_MASK, cj & TREE_MASK)) continue;
            float rr = o[5] * 1.15f + 0.08f;
            float mx = ox - o[0], mz = oz - o[1];
            float bb = mx * dx + mz * dz;
            float cc = mx * mx + mz * mz - rr * rr;
            float disc = bb * bb - a * cc;
            if (disc < 0f) continue;
            float t = (-bb - (float) Math.sqrt(disc)) / a;
            if (t < 0f) { if (cc < 0f) t = 0f; else continue; }
            if (t >= bestT) continue;
            float hy = oy + dy * t;
            float topEfectivo = esTocon ? o[2] + 0.6f : o[2] + 5f;
            if (hy < o[2] - 0.3f || hy > topEfectivo) continue;
            bestT = t;
            best = new TreeHit();
            best.type = PROP_TREE; best.ri = ci & TREE_MASK; best.rj = cj & TREE_MASK;
            best.ci = ci; best.cj = cj;
            best.x = o[0]; best.z = o[1]; best.baseY = o[2]; best.r = o[5]; best.H = o[4];
            best.pine = o[3] > 0.5f;
            best.species = (int) o[8];
            best.hitY = Math.max(o[2] + 0.5f, Math.min(o[2] + 2.4f, hy));
            best.dist = t; best.big = false; best.berries = false;
            best.stump = esTocon;
            best.need = (int) Math.ceil(4f + o[5] * 6f);
            best.chunkX = chunkOf(o[6]); best.chunkZ = chunkOf(o[7]);
        }
        return best;
    }

    


    public float[] buildTreeMesh(int ci, int cj) {
        float[] o = new float[32];
        if (!treeAtImpl(ci, cj, o, 0, 0, 0, true)) return new float[0];
        int ri = ci & TREE_MASK, rj = cj & TREE_MASK;
        mb.reset();
        emitTreeModel((int) o[8], ri, rj, o);
        return mb.result();
    }

    
    
    
    
    
    private static final int WILD_CELL = 8, WILD_MASK = WORLD_XZ / WILD_CELL - 1;
    private static final float WILD_CHANCE = 0.12f;       

    private static final ThreadLocal<MeshBuf> WILD_BUF = new ThreadLocal<MeshBuf>() {
        @Override protected MeshBuf initialValue() { return new MeshBuf(4000); }
    };

    
    private boolean wildAt(int ci, int cj, float[] o) {
        int ri = ci & WILD_MASK, rj = cj & WILD_MASK;
        if (rnd(ri, rj, 700) >= WILD_CHANCE) return false;
        if (isBroken(PROP_MUSH, ri, rj)) return false;
        int wx = ci * WILD_CELL + 1 + (int) (rnd(ri, rj, 701) * (WILD_CELL - 2));
        int wz = cj * WILD_CELL + 1 + (int) (rnd(ri, rj, 702) * (WILD_CELL - 2));
        if (!propTileOk(wx, wz)) return false;
        int h = height(wx, wz);
        if (h >= 200 || !flat(wx, wz, h)) return false;
        if (naturalBlockAt(wx, h, wz) != GRASS) return false;
        o[0] = wx + 0.5f + (rnd(ri, rj, 703) - 0.5f) * 0.5f;
        o[1] = wz + 0.5f + (rnd(ri, rj, 704) - 0.5f) * 0.5f;
        o[2] = h + 1;
        o[3] = (int) (rnd(ri, rj, 705) * 1048576f);
        o[6] = wx; o[7] = wz;
        return true;
    }

    
    public int mushroomGround(int wx, int wz) {
        if (!propTileOk(wx, wz)) return -1;
        int h = effectiveHeight(wx, wz);
        if (h >= 200 || rampMask(wx, wz) != 0) return -1;
        if (blockAt(wx, h, wz) != GRASS || blockAt(wx, h + 1, wz) != 0) return -1;
        return h + 1;
    }

    
    public boolean isMeadow(int wx, int wz) {
        return forestNoise(wx, wz) < 0.32f && clusterDensity(wx, wz) < 0.05f;
    }

    

    public float foliageDensity(int wx, int wz) {
        return Math.min(1f, forestNoise(wx, wz) * 0.55f + clusterDensity(wx, wz) * 0.45f);
    }

    
    // ------------------------------------------------------------------------------------------
    //  Recursos para las tribus de nativos (IA 2D en WorldAI y IA 3D en Nativos).
    //  Todo es procedural (no requiere chunks cargados) y solo lee, asi que se puede llamar
    //  desde el hilo de WorldAI.
    // ------------------------------------------------------------------------------------------
    public static final int RES_STICKS = 0;    // arbusto sin bayas -> palos
    public static final int RES_BERRIES = 1;   // arbusto con bayas -> comida (el arbusto queda en pie)
    public static final int RES_STONES = 2;    // roca chica -> piedras
    public static final int RES_LEAVES = 3;    // planta de hoja ancha -> hojas para techos
    public static final int RES_WOOD = 4;      // arbol en pie -> madera

    /** Recurso mas cercano a (fx,fz) dentro de 'range' bloques, o null. skip = claves (PropHit.key()) a ignorar.
     *  out (opcional, largo >= 3) recibe x, z, y del centro del recurso. */
    public PropHit findResource(int res, float fx, float fz, int range, java.util.Set<Long> skip, float[] out) {
        return scanResources(res, fx, fz, range, skip, out, null);
    }

    /** Cuantos recursos de ese tipo hay en 'range' bloques (para elegir donde asentarse). */
    public int countResources(int res, float fx, float fz, int range) {
        int[] cnt = new int[1];
        scanResources(res, fx, fz, range, null, null, cnt);
        return cnt[0];
    }

    private PropHit scanResources(int res, float fx, float fz, int range, java.util.Set<Long> skip,
                                  float[] out, int[] cnt) {
        float[] o = new float[32];
        int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
        int cell = (res == RES_LEAVES) ? VEG_CELL : (res == RES_WOOD) ? TREE_CELL : BUSH_CELL;
        PropHit best = null;
        float bd = (float) range * range;
        float bx = 0f, bz = 0f, by = 0f;
        for (int ci = Math.floorDiv(ix - range, cell); ci <= Math.floorDiv(ix + range, cell); ci++)
        for (int cj = Math.floorDiv(iz - range, cell); cj <= Math.floorDiv(iz + range, cell); cj++) {
            float px, pz, py;
            PropHit h = new PropHit();
            if (res == RES_STICKS || res == RES_BERRIES) {
                if (!bushAt(ci, cj, o)) continue;
                boolean berries = o[4] > 0.5f;
                if (res == RES_BERRIES ? !berries : berries) continue;
                px = o[0]; pz = o[1]; py = o[2];
                h.type = PROP_BUSH; h.ri = ci & BUSH_MASK; h.rj = cj & BUSH_MASK;
                h.berries = berries;
                h.chunkX = chunkOf(o[6]); h.chunkZ = chunkOf(o[7]);
            } else if (res == RES_STONES) {
                int n = rockAt(ci, cj, o, 0, 0, 0);
                if (n != 1 || o[3] >= 0.6f) continue;
                px = o[0]; pz = o[1]; py = o[2];
                h.type = PROP_ROCK; h.ri = ci & ROCK_MASK; h.rj = cj & ROCK_MASK;
                h.big = false; h.rocks = 1;
                h.chunkX = chunkOf(o[5]); h.chunkZ = chunkOf(o[6]);
            } else if (res == RES_LEAVES) {
                if (!vegAt(ci, cj, o)) continue;
                if ((int) o[4] != VEG_BROADLEAF) continue;
                px = o[0]; pz = o[1]; py = o[2];
                h.type = PROP_VEG; h.kind = VEG_BROADLEAF; h.size = o[8];
                h.ri = ci & VEG_MASK; h.rj = cj & VEG_MASK;
                h.chunkX = chunkOf(o[6]); h.chunkZ = chunkOf(o[7]);
            } else {
                if (!treeAt(ci, cj, o, 0, 0, 0)) continue;
                px = o[0]; pz = o[1]; py = o[2];
                h.type = PROP_TREE; h.ri = ci & TREE_MASK; h.rj = cj & TREE_MASK;
                h.chunkX = chunkOf(o[6]); h.chunkZ = chunkOf(o[7]);
            }
            h.ciRaw = ci; h.cjRaw = cj;
            float dx = wrapD(px - fx), dz = wrapD(pz - fz);
            float d2 = dx * dx + dz * dz;
            if (d2 > (float) range * range) continue;
            if (skip != null && skip.contains(h.key())) continue;
            if (cnt != null) cnt[0]++;
            if (best == null || d2 < bd) {
                bd = d2; best = h; bx = px; bz = pz; by = py;
            }
        }
        if (best != null && out != null && out.length >= 3) { out[0] = wrapP(bx); out[1] = wrapP(bz); out[2] = by; }
        return best;
    }

    /** Terreno apto para levantar una cabaña: 'r' bloques alrededor sin desniveles (>1), sin charcos ni arboles encima. */
    public boolean siteFlat(int cx, int cz, int r) {
        int h0 = effectiveHeight(cx, cz);
        for (int dz = -r; dz <= r; dz++)
        for (int dx = -r; dx <= r; dx++) {
            int h = effectiveHeight(cx + dx, cz + dz);
            if (Math.abs(h - h0) > 1) return false;
            if (inPuddle(cx + dx, cz + dz)) return false;
        }
        float t = nearestTreeDist(cx + 0.5f, cz + 0.5f, r + 1f);
        return t < 0f;       // -1 = ningun arbol dentro del radio
    }

    public float nearestTreeDist(float x, float z, float range) {
        float[] o = new float[32];
        float best = -1f;
        int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
        int R = (int) Math.ceil(range) + 1;
        for (int ci = Math.floorDiv(ix - R, TREE_CELL); ci <= Math.floorDiv(ix + R, TREE_CELL); ci++)
        for (int cj = Math.floorDiv(iz - R, TREE_CELL); cj <= Math.floorDiv(iz + R, TREE_CELL); cj++) {
            if (!treeAt(ci, cj, o, x, z, range + 1.5f)) continue;
            float dx = o[0] - x, dz = o[1] - z;
            float d = (float) Math.sqrt(dx * dx + dz * dz) - o[5];
            if (d < range && (best < 0f || d < best)) best = Math.max(0f, d);
        }
        return best;
    }

    


    public void treesInChunk(int cx, int cz, java.util.List<float[]> out) {
        int bx = (cx & (CHUNKS - 1)) * CSX, bz = (cz & (CHUNKS - 1)) * CSZ;
        float[] o = new float[32];
        for (int ci = Math.floorDiv(bx, TREE_CELL); ci <= Math.floorDiv(bx + CSX - 1, TREE_CELL); ci++)
        for (int cj = Math.floorDiv(bz, TREE_CELL); cj <= Math.floorDiv(bz + CSZ - 1, TREE_CELL); cj++) {
            if (!treeAtImpl(ci, cj, o, 0, 0, 0, true)) continue;
            if (!inChunk(o[6], o[7], bx, bz)) continue;
            int ri = ci & TREE_MASK, rj = cj & TREE_MASK;
            boolean stump = isBroken(PROP_TREE, ri, rj);
            out.add(new float[]{o[0], o[1], o[2], o[5], o[4], stump ? 1f : 0f, o[8], ri, rj, stump ? 0f : 1f});
        }
    }

    
    public boolean treeStanding(int ri, int rj) { return !isBroken(PROP_TREE, ri, rj); }
    
    public boolean treeStump(int ri, int rj) {
        return isBroken(PROP_TREE, ri, rj) && !isBroken(PROP_STUMP, ri, rj);
    }

    
    
    
    
    
    
    
    public static final class Cave {
        final float cx, cy, cz, rx, ry, rz;
        final boolean vertical;
        final float vTop, vBot;
        final int seed;
        Cave(float cx, float cy, float cz, float rx, float ry, float rz, int seed) {
            this.cx = cx; this.cy = cy; this.cz = cz;
            this.rx = rx; this.ry = ry; this.rz = rz;
            this.vertical = false;
            this.vTop = 0f; this.vBot = 0f; this.seed = seed;
        }
        Cave(float cx, float cz, float radius, float vTop, float vBot, int seed) {
            this.cx = cx; this.cy = 0f; this.cz = cz;
            this.rx = radius; this.ry = 0f; this.rz = radius;
            this.vertical = true;
            this.vTop = vTop; this.vBot = vBot; this.seed = seed;
        }
    }

    private Cave[] caves;

    

    public int copyCaveXZ(float[] out) {
        if (caves == null) return 0;
        int n = 0;
        for (Cave c : caves) {
            if (n * 2 + 2 > out.length) break;
            out[n * 2] = c.cx;
            out[n * 2 + 1] = c.cz;
            n++;
        }
        return n;
    }
    private static final int CAVE_CELL = 64;
    private static final int CAVE_CELLS = WORLD_XZ / CAVE_CELL;   
    
    
    private boolean[] caveCellAny = new boolean[CAVE_CELLS * CAVE_CELLS];
    private int[][] caveCellIds = new int[CAVE_CELLS * CAVE_CELLS][];
    private static int caveCellIdx(int cx, int cz) {
        return (cz & (CAVE_CELLS - 1)) * CAVE_CELLS + (cx & (CAVE_CELLS - 1));
    }

    private void buildCaves() {
        java.util.ArrayList<Cave> list = new java.util.ArrayList<>();

        
        
        int gx = MTN_X, gz = MTN_Z - 140;
        int gSurf = height(gx, gz);
        
        float gcy = gSurf - 8f;
        int gSeed = 70001;
        
        list.add(new Cave(gx + 0.5f, gcy, gz + 0.5f, 14f, 6f, 14f, gSeed));
        
        list.add(new Cave(gx + 0.5f - 16f, gcy - 1f, gz + 0.5f - 14f, 8f, 4f, 8f, gSeed + 1));
        list.add(new Cave(gx + 0.5f + 13f, gcy + 1f, gz + 0.5f - 18f, 7f, 4f, 7f, gSeed + 2));
        
        list.add(new Cave(gx + 0.5f + 22f, gcy - 2f, gz + 0.5f + 6f, 6f, 3.5f, 6f, gSeed + 3));

        
        
        
        
        
        int peakY = height(MTN_X, MTN_Z);
        float pozoTop = peakY + 5f;
        float pozoBot = gcy - 3f;     
        if (pozoTop > pozoBot + 3f) {
            list.add(new Cave(MTN_X + 0.5f, MTN_Z + 0.5f, 3.5f, pozoTop, pozoBot, gSeed + 10));
        }

        
        java.util.Random cr = new java.util.Random(seed ^ 0xC0FFEE);
        int placed = 0;
        for (int tries = 0; tries < 400 && placed < 24; tries++) {
            int cx = cr.nextInt(WORLD_XZ);
            int cz = cr.nextInt(WORLD_XZ);
            
            float dx = cx + 0.5f - SPAWN_X, dz = cz + 0.5f - SPAWN_Z;
            dx = dx - WORLD_XZ * Math.round(dx / WORLD_XZ);
            dz = dz - WORLD_XZ * Math.round(dz / WORLD_XZ);
            if (dx * dx + dz * dz < 150f * 150f) continue;                 
            float[] po = PUDDLE_SCRATCH.get();
            if (puddleAt(cx, cz, po)) continue;                             
            int h = height(cx, cz);
            if (h < 30 || h > 90) continue;                                 
            
            int mdx = cx - MTN_X, mdz = cz - MTN_Z;
            if (mdx * mdx + mdz * mdz < (int)(MTN_R + 50) * (int)(MTN_R + 50)) continue;
            
            boolean tooClose = false;
            for (Cave c : list) {
                float ddx = c.cx - cx, ddz = c.cz - cz;
                if (ddx * ddx + ddz * ddz < 60f * 60f) { tooClose = true; break; }
            }
            if (tooClose) continue;
            float cy = h - 5f - cr.nextFloat() * 6f;
            float rr = 6f + cr.nextFloat() * 4f;
            float ry = 3f + cr.nextFloat() * 2f;
            float rz = rr * (0.8f + cr.nextFloat() * 0.4f);
            list.add(new Cave(cx + 0.5f, cy, cz + 0.5f, rr, ry, rz, 80000 + placed * 17));
            placed++;
        }

        caves = list.toArray(new Cave[0]);

        
        for (int i = 0; i < caves.length; i++) {
            Cave c = caves[i];
            float maxR = Math.max(c.rx, c.rz) + 2f;
            int x0 = (int) Math.floor((c.cx - maxR) / CAVE_CELL);
            int x1 = (int) Math.floor((c.cx + maxR) / CAVE_CELL);
            int z0 = (int) Math.floor((c.cz - maxR) / CAVE_CELL);
            int z1 = (int) Math.floor((c.cz + maxR) / CAVE_CELL);
            for (int gx2 = x0; gx2 <= x1; gx2++) {
                for (int gz2 = z0; gz2 <= z1; gz2++) {
                    int idx = caveCellIdx(gx2, gz2);
                    caveCellAny[idx] = true;
                    int[] prev = caveCellIds[idx];
                    if (prev == null) caveCellIds[idx] = new int[]{ i };
                    else {
                        int[] next = new int[prev.length + 1];
                        System.arraycopy(prev, 0, next, 0, prev.length);
                        next[prev.length] = i;
                        caveCellIds[idx] = next;
                    }
                }
            }
        }
    }

    
    public int caveCount() { return caves == null ? 0 : caves.length; }

    

    public float[] caveInfo(int i) {
        if (caves == null || i < 0 || i >= caves.length) return null;
        Cave c = caves[i];
        float fy;
        if (c.vertical) fy = c.vBot + 2f;
        else fy = c.cy - c.ry * 0.55f;
        return new float[]{ c.cx, fy, c.cz, c.vertical ? 1f : 0f };
    }

    


    public boolean freeForEntity(float fx, float fy, float fz) {
        int wx = (int) Math.floor(fx) & WORLD_MASK;
        int wz = (int) Math.floor(fz) & WORLD_MASK;
        int yFeet = (int) Math.floor(fy);
        if (yFeet <= 0) return false;
        if (blockAt(wx, yFeet + 2, wz) != 0) return false;
        return true;
    }

    
    private boolean columnNearCave(int wx, int wz) {
        return caveCellAny[caveCellIdx(wx >> 6, wz >> 6)];
    }

    
    private boolean inCave(int wx, int wy, int wz) {
        int idx = caveCellIdx((wx & WORLD_MASK) >> 6, (wz & WORLD_MASK) >> 6);
        if (!caveCellAny[idx]) return false;   
        int[] ids = caveCellIds[idx];
        if (ids == null) return false;
        float fx = wx + 0.5f, fy = wy + 0.5f, fz = wz + 0.5f;
        for (int id : ids) {
            Cave c = caves[id];
            if (c.vertical) {
                float dx = fx - c.cx, dz = fz - c.cz;
                if (dx * dx + dz * dz > c.rx * c.rx) continue;
                if (fy < c.vBot || fy > c.vTop) continue;
                return true;
            } else {
                float dx = (fx - c.cx) / c.rx;
                float dy = (fy - c.cy) / c.ry;
                float dz = (fz - c.cz) / c.rz;
                float d2 = dx * dx + dy * dy + dz * dz;
                if (d2 > 1.5f) continue;                                  
                
                float noise = (rnd(wx + (int) c.cx, wz + (int) c.cz, 800 + c.seed) - 0.5f) * 0.4f;
                if (d2 + noise < 1f) return true;
            }
        }
        return false;
    }

    
    
    
    
    
    
    
    public int digCaves() {
        if (caves == null || caves.length == 0) return 0;
        java.util.HashMap<Long, java.util.HashSet<Integer>> perCol = new java.util.HashMap<>();

        
        for (Cave c : caves) {
            if (c.vertical) {
                int r = (int) Math.ceil(c.rx) + 1;
                int x0 = (int) Math.floor(c.cx) - r, x1 = (int) Math.floor(c.cx) + r;
                int z0 = (int) Math.floor(c.cz) - r, z1 = (int) Math.floor(c.cz) + r;
                int y0 = Math.max(1, (int) Math.floor(c.vBot));
                int y1 = Math.min(254, (int) Math.ceil(c.vTop));
                for (int wx = x0; wx <= x1; wx++)
                for (int wz = z0; wz <= z1; wz++) {
                    float dx = wx + 0.5f - c.cx, dz = wz + 0.5f - c.cz;
                    if (dx * dx + dz * dz > c.rx * c.rx) continue;
                    long key = colKey(wx, wz);
                    java.util.HashSet<Integer> ys = perCol.get(key);
                    if (ys == null) { ys = new java.util.HashSet<>(); perCol.put(key, ys); }
                    for (int y = y0; y <= y1; y++) ys.add(y);
                }
            } else {
                int x0 = (int) Math.floor(c.cx - c.rx) - 1, x1 = (int) Math.ceil(c.cx + c.rx) + 1;
                int z0 = (int) Math.floor(c.cz - c.rz) - 1, z1 = (int) Math.ceil(c.cz + c.rz) + 1;
                int y0 = Math.max(1, (int) Math.floor(c.cy - c.ry) - 1);
                int y1 = Math.min(254, (int) Math.ceil(c.cy + c.ry) + 1);
                for (int wx = x0; wx <= x1; wx++)
                for (int wz = z0; wz <= z1; wz++) {
                    float ndx = (wx + 0.5f - c.cx) / c.rx;
                    float ndz = (wz + 0.5f - c.cz) / c.rz;
                    float rXZ = ndx * ndx + ndz * ndz;
                    if (rXZ > 1.4f) continue;
                    long key = colKey(wx, wz);
                    java.util.HashSet<Integer> ys = perCol.get(key);
                    if (ys == null) { ys = new java.util.HashSet<>(); perCol.put(key, ys); }
                    for (int y = y0; y <= y1; y++) {
                        float ndy = (y + 0.5f - c.cy) / c.ry;
                        float d2 = rXZ + ndy * ndy;
                        float noise = (rnd(wx + (int) c.cx, wz + (int) c.cz, 800 + c.seed) - 0.5f) * 0.4f;
                        if (d2 + noise >= 1f) continue;
                        ys.add(y);
                    }
                }
            }
        }

        
        
        
        
        
        
        for (Cave c : caves) {
            if (c.vertical) continue;
            
            float bestH = 1e9f, ang = 0f;
            for (int k = 0; k < 16; k++) {
                float a0 = k * (float) (Math.PI / 8.0);
                int h = height((int) Math.floor(c.cx + Math.cos(a0) * 24f),
                               (int) Math.floor(c.cz + Math.sin(a0) * 24f));
                h += (int) (rnd(k, c.seed, 901) * 6f);           
                if (h < bestH) { bestH = h; ang = a0; }
            }
            ang += (rnd(1, c.seed, 902) - 0.5f) * 0.5f;
            
            
            float x = c.cx, y = c.cy - c.ry * 0.9f + 2.0f, z = c.cz;
            final float STEP = 0.6f, SLOPE = 0.6f;
            int extra = 0;
            boolean out = false;
            for (int i = 0; i < 700 && y < 253f; i++) {
                float rad = 1.9f + rnd(i, c.seed, 903) * 0.7f;    
                digSphere(perCol, x, y, z, rad);
                int ground = height((int) Math.floor(x), (int) Math.floor(z));
                
                if (!out && y - 2.0f >= ground + 1) out = true;
                if (out && ++extra >= 6) break;                   
                ang += (rnd(i, c.seed, 904) - 0.5f) * 0.16f;     
                x += (float) Math.cos(ang) * STEP;
                z += (float) Math.sin(ang) * STEP;
                if (!out) y += STEP * SLOPE + (rnd(i, c.seed, 905) - 0.5f) * 0.25f;
            }
        }

        
        
        
        if (caves.length >= 4) {
            Cave g0 = caves[0];
            if (!g0.vertical) {
                for (int i = 1; i <= 3 && i < caves.length; i++) {
                    Cave gi = caves[i];
                    if (gi.vertical) continue;
                    
                    float yt = Math.max(g0.cy - g0.ry * 0.4f, gi.cy - gi.ry * 0.4f);
                    float dx = gi.cx - g0.cx, dz = gi.cz - g0.cz;
                    float len = (float) Math.sqrt(dx * dx + dz * dz);
                    if (len < 0.5f) continue;
                    int steps = (int) Math.ceil(len / 0.6f);
                    for (int s = 0; s <= steps; s++) {
                        float t = s / (float) steps;
                        digSphere(perCol, g0.cx + dx * t, yt, g0.cz + dz * t, 2.0f);
                    }
                }
            }
        }

        
        if (caves.length >= 1 && !caves[0].vertical) {
            Cave g0 = caves[0];
            for (Cave c : caves) {
                if (!c.vertical) continue;
                float ty = c.vBot + 2.2f;
                digTunnel(perCol, c.cx, ty, c.cz, g0.cx, ty, g0.cz, 2.2f);
            }
        }

        
        int total = 0;
        for (java.util.Map.Entry<Long, java.util.HashSet<Integer>> e : perCol.entrySet()) {
            long key = e.getKey();
            java.util.HashSet<Integer> ys = e.getValue();
            if (ys == null || ys.isEmpty()) continue;
            byte[] prev = overrides.get(key);
            byte[] nuevo;
            if (prev == null) {
                nuevo = new byte[256];
                java.util.Arrays.fill(nuevo, NO_OVERRIDE);
            } else {
                nuevo = prev.clone();
            }
            boolean changed = false;
            for (int y : ys) {
                if (y < 1 || y > 254) continue;
                if (nuevo[y] == NO_OVERRIDE) { nuevo[y] = 0; changed = true; total++; }
            }
            if (changed) overrides.put(key, nuevo);
        }
        return total;
    }

    
    private void digSphere(java.util.HashMap<Long, java.util.HashSet<Integer>> perCol,
                           float cx, float cy, float cz, float radius) {
        int ri = (int) Math.ceil(radius) + 1;
        int bx = (int) Math.floor(cx), by = (int) Math.floor(cy), bz = (int) Math.floor(cz);
        for (int ox = -ri; ox <= ri; ox++)
        for (int oy = -ri; oy <= ri; oy++)
        for (int oz = -ri; oz <= ri; oz++) {
            float ddx = ox + 0.5f, ddy = oy + 0.5f, ddz = oz + 0.5f;
            if (ddx*ddx + ddy*ddy + ddz*ddz > radius * radius) continue;
            int wx = (bx + ox) & WORLD_MASK;
            int wy = by + oy;
            int wz = (bz + oz) & WORLD_MASK;
            if (wy < 1 || wy > 254) continue;
            long key = colKey(wx, wz);
            java.util.HashSet<Integer> ys = perCol.get(key);
            if (ys == null) { ys = new java.util.HashSet<>(); perCol.put(key, ys); }
            ys.add(wy);
        }
    }

    

    public float[] caveAt(int wx, int wz) {
        if (caves == null || caves.length == 0) return null;
        int idx = caveCellIdx((wx & WORLD_MASK) >> 6, (wz & WORLD_MASK) >> 6);
        if (!caveCellAny[idx]) return null;
        int[] ids = caveCellIds[idx];
        if (ids == null) return null;
        float fx = wx + 0.5f, fz = wz + 0.5f;
        for (int id : ids) {
            Cave c = caves[id];
            if (c.vertical) {
                float dx = fx - c.cx, dz = fz - c.cz;
                if (dx * dx + dz * dz < c.rx * c.rx) return new float[]{ c.cx, c.vBot + 2f, c.cz };
            } else {
                float ndx = (fx - c.cx) / c.rx, ndz = (fz - c.cz) / c.rz;
                if (ndx * ndx + ndz * ndz < 1.3f) return new float[]{ c.cx, c.cy - c.ry * 0.5f, c.cz };
            }
        }
        return null;
    }

    
    private void digTunnel(java.util.HashMap<Long, java.util.HashSet<Integer>> perCol,
                           float x0, float y0, float z0, float x1, float y1, float z1, float radius) {
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-3f) return;
        int steps = (int) Math.ceil(len / 0.6f);
        if (steps < 2) steps = 2;
        int ri = (int) Math.ceil(radius) + 1;
        for (int s = 0; s <= steps; s++) {
            float t = s / (float) steps;
            float cx = x0 + dx * t, cy = y0 + dy * t, cz = z0 + dz * t;
            int bx = (int) Math.floor(cx), by = (int) Math.floor(cy), bz = (int) Math.floor(cz);
            for (int ox = -ri; ox <= ri; ox++)
            for (int oy = -ri; oy <= ri; oy++)
            for (int oz = -ri; oz <= ri; oz++) {
                float ddx = ox + 0.5f, ddy = oy + 0.5f, ddz = oz + 0.5f;
                if (ddx*ddx + ddy*ddy + ddz*ddz > radius * radius) continue;
                int wx = (bx + ox) & WORLD_MASK;
                int wy = by + oy;
                int wz = (bz + oz) & WORLD_MASK;
                if (wy < 1 || wy > 254) continue;
                long key = colKey(wx, wz);
                java.util.HashSet<Integer> ys = perCol.get(key);
                if (ys == null) { ys = new java.util.HashSet<>(); perCol.put(key, ys); }
                ys.add(wy);
            }
        }
    }

    
    
    
    
    
    
    
    public float propSurface(float px, float pz) {
        float best = -1f;
        float[] o = new float[32];
        int ix = (int) Math.floor(px), iz = (int) Math.floor(pz);

        for (int ci = Math.floorDiv(ix - 3, TREE_CELL); ci <= Math.floorDiv(ix + 3, TREE_CELL); ci++)
        for (int cj = Math.floorDiv(iz - 3, TREE_CELL); cj <= Math.floorDiv(iz + 3, TREE_CELL); cj++) {
            if (!treeAtImpl(ci, cj, o, px, pz, 3f, true)) continue;
            float dx = px - o[0], dz = pz - o[1];
            if (isBroken(PROP_TREE, ci & TREE_MASK, cj & TREE_MASK)) {       
                if (isBroken(PROP_STUMP, ci & TREE_MASK, cj & TREE_MASK)) continue;  
                float sr = o[5] * 1.15f;
                if (dx * dx + dz * dz < sr * sr) best = Math.max(best, o[2] + 0.5f);
                continue;
            }
            float rad = o[5] * 1.25f + PLAYER_PAD;
            if (dx * dx + dz * dz < rad * rad) best = Math.max(best, o[2] + o[4]);
        }

        for (int ci = Math.floorDiv(ix - 7, ROCK_CELL); ci <= Math.floorDiv(ix + 7, ROCK_CELL); ci++)
        for (int cj = Math.floorDiv(iz - 7, ROCK_CELL); cj <= Math.floorDiv(iz + 7, ROCK_CELL); cj++) {
            int n = rockAt(ci, cj, o, px, pz, 7f);
            for (int k = 0; k < n; k++) {
                int b = k * 8;
                if (o[b + 7] < 0.5f) continue;
                float dx = px - o[b], dz = pz - o[b + 1];
                float e = Math.max(0f, (float) Math.sqrt(dx * dx + dz * dz) - ROCK_PAD) / (o[b + 3] * 0.78f);
                if (e >= 1f) continue;
                
                
                float surf = o[b + 2] + 1.2f * o[b + 4] * (0.68f + 0.32f * (float) Math.sqrt(1f - e * e));
                if (surf > best) best = surf;
            }
        }
        return best;
    }

    
    private void emitBush(int ci, int cj, float[] o) {
        if (rnd(ci, cj, 81) >= 0.35f) { BushBare.build(mb, ci, cj, o); return; }
        float fr = rnd(ci, cj, 82);
        if (fr < 0.4f) BushBerries.build(mb, ci, cj, o);
        else if (fr < 0.7f) BushFlowersYellow.build(mb, ci, cj, o);
        else BushFlowersWhite.build(mb, ci, cj, o);
    }

    
    
    
    private static final int VEG_CELL = 4;
    private static final int VEG_MASK = WORLD_XZ / VEG_CELL - 1;
    private static final ThreadLocal<float[]> VEG_SCRATCH = new ThreadLocal<float[]>() {
        @Override protected float[] initialValue() { return new float[32]; }
    };

    
    private boolean vegAt(int ci, int cj, float[] o) { return vegAtImpl(ci, cj, o, false); }

    
    private boolean vegAtImpl(int ci, int cj, float[] o, boolean ignoreDensity) {
        int ri = ci & VEG_MASK, rj = cj & VEG_MASK;
        if (isBroken(PROP_VEG, ri, rj)) return false;
        float[] pl = planted.isEmpty() ? null : planted.get(bkey(PROP_VEG, ri, rj));
        int wx = ci * VEG_CELL + (int) (rnd(ri, rj, 400) * VEG_CELL);
        int wz = cj * VEG_CELL + (int) (rnd(ri, rj, 401) * VEG_CELL);
        if (pl == null && !ignoreDensity) {
            float dens = 0.20f + 0.65f * clamp01(forestNoise(wx, wz) * 0.65f + grassNoise(wx, wz) * 0.55f);
            if (rnd(ri, rj, 402) >= dens) return false;
        }
        if (!propTileOk(wx, wz)) return false;
        int h = height(wx, wz);
        if (h < 12 || h >= 200) return false;                              
        if (rampMask(wx, wz) != 0) return false;
        if (blockAt(wx, h, wz) != GRASS || blockAt(wx, h + 1, wz) != 0) return false;
        if (treeAtImpl(ci, cj, VEG_SCRATCH.get(), 0, 0, 0, true)) return false;   
        
        float tier = rnd(ri, rj, 407), u = rnd(ri, rj, 408);
        float m = tier < 0.45f ? 0.80f + 0.20f * u            
                : tier < 0.80f ? 0.45f + 0.15f * u            
                :                0.25f + 0.10f * u;           
        float t = rnd(ri, rj, 406);
        float gr = 1f;
        if (pl != null) {
            gr = smallGrowth(pl);
            
            if (t >= 0.80f) t = (t - 0.80f) * 5f < 0.5f ? 0.1f : 0.6f;
        }
        o[0] = wx + 0.5f + (rnd(ri, rj, 403) - 0.5f) * 0.8f;
        o[1] = wz + 0.5f + (rnd(ri, rj, 404) - 0.5f) * 0.8f;
        o[2] = h + 1;
        o[3] = VEG_SCALE_MAX * m * gr;
        o[4] = t < 0.42f ? VEG_FERN : (t < 0.80f ? VEG_BROADLEAF : VEG_SAPLING);
        o[5] = rnd(ri, rj, 409) * 6.2832f;                                
        o[6] = wx; o[7] = wz; o[8] = m * gr;
        return true;
    }

    
    private boolean plantedSaplingAt(int ci, int cj, float[] o) {
        if (planted.isEmpty()) return false;
        int ri = ci & TREE_MASK, rj = cj & TREE_MASK;
        float[] pl = planted.get(bkey(PROP_TREE, ri, rj));
        if (pl == null || treeGrowth(pl) >= 0f) return false;
        float[] t = TREE_SCRATCH.get();
        if (!treeCore(ci, cj, t, 0, 0, 0, TF_IGNORE_BROKEN | TF_SAPLING)) return false;   
        float sc = 0.22f + 0.78f * plantStage(pl) / (SAP_STAGES - 1);
        o[0] = t[0]; o[1] = t[1]; o[2] = t[2]; o[3] = sc; o[4] = t[8];   
        o[5] = rnd(ri, rj, 409) * 6.2832f;
        o[6] = t[6]; o[7] = t[7]; o[8] = sc;
        return true;
    }

    private void emitPlantedSaplings(int bx, int bz) {
        if (planted.isEmpty()) return;
        float[] o = new float[32];
        for (int ci = Math.floorDiv(bx, TREE_CELL); ci <= Math.floorDiv(bx + CSX - 1, TREE_CELL); ci++)
        for (int cj = Math.floorDiv(bz, TREE_CELL); cj <= Math.floorDiv(bz + CSZ - 1, TREE_CELL); cj++) {
            if (!plantedSaplingAt(ci, cj, o)) continue;
            if (!inChunk(o[6], o[7], bx, bz)) continue;
            int ri = ci & TREE_MASK, rj = cj & TREE_MASK;
            switch ((int) o[4]) {
                case SP_PINE:   Veg.pineSapling(mb, ri, rj, o[0], o[1], o[2], o[3], o[5]); break;
                case SP_BIRCH:  Veg.birchSapling(mb, ri, rj, o[0], o[1], o[2], o[3], o[5]); break;
                case SP_WILLOW: Veg.willowSapling(mb, ri, rj, o[0], o[1], o[2], o[3], o[5]); break;
                default:        Veg.sapling(mb, ri, rj, o[0], o[1], o[2], o[3], o[5]); break;
            }
        }
    }

    private void emitVegetation(int bx, int bz) {
        float[] o = new float[32];
        for (int ci = Math.floorDiv(bx, VEG_CELL); ci <= Math.floorDiv(bx + CSX - 1, VEG_CELL); ci++)
        for (int cj = Math.floorDiv(bz, VEG_CELL); cj <= Math.floorDiv(bz + CSZ - 1, VEG_CELL); cj++) {
            if (!vegAt(ci, cj, o)) continue;
            if (!inChunk(o[6], o[7], bx, bz)) continue;
            int ri = ci & VEG_MASK, rj = cj & VEG_MASK;
            int kind = (int) o[4];
            if (kind == VEG_FERN)          Veg.fern(mb, ri, rj, o[0], o[1], o[2], o[3], o[5]);
            else if (kind == VEG_BROADLEAF) Veg.broadleaf(mb, ri, rj, o[0], o[1], o[2], o[3], o[5]);
            else {                         
                int sp = deciduousSpecies((int) o[6], (int) o[7], ri, rj, nearPuddle((int) o[6], (int) o[7], WILLOW_RANGE));
                if (sp == SP_BIRCH)       Veg.birchSapling(mb, ri, rj, o[0], o[1], o[2], o[3], o[5]);
                else if (sp == SP_WILLOW) Veg.willowSapling(mb, ri, rj, o[0], o[1], o[2], o[3], o[5]);
                else                      Veg.sapling(mb, ri, rj, o[0], o[1], o[2], o[3], o[5]);
            }
        }
    }

    
    
    
    private static final float[] GRASS_COL_A = {0.30f, 0.60f, 0.28f, 1f};
    private static final float[] GRASS_COL_B = {0.24f, 0.48f, 0.22f, 1f};
    private void emitGrass(int bx, int bz) {
        for (int x = 0; x < CSX; x++)
        for (int z = 0; z < CSZ; z++) {
            int wx = bx + x, wz = bz + z;
            
            boolean scatter = rnd(wx, wz, 380) < 0.025f;
            float d = grassNoise(wx, wz);
            if (!scatter && d < 0.30f) continue;
            
            float dens = scatter ? 1f : (d * d * 0.85f);
            if (rnd(wx, wz, 300) > dens) continue;
            int h = height(wx, wz);
            if (h < 44 || h >= 72) continue;
            int b = blockAt(wx, h + 1, wz);
            if (b != 0) continue;
            if (puddleAt(wx, wz, PUDDLE_SCRATCH.get())) continue;
            
            float jx = (rnd(wx, wz, 305) - 0.5f) * 0.7f;
            float jz = (rnd(wx, wz, 306) - 0.5f) * 0.7f;
            emitGrassTuft(wx + 0.5f + jx, h + 1, wz + 0.5f + jz, wx, wz);
        }
    }

    

    private void emitGrassTuft(float px, float py, float pz, int wx, int wz) {
        int nBlades = 2 + (int)(rnd(wx, wz, 310) * 2f);   
        for (int i = 0; i < nBlades; i++) {
            float a = rnd(wx, wz, 320 + i) * 6.2832f;
            float rx = (float) Math.cos(a);
            float rz = (float) Math.sin(a);
            float off = rnd(wx, wz, 330 + i) * 0.14f;
            float bx2 = px + rx * off;
            float bz2 = pz + rz * off;
            float h = 0.30f + rnd(wx, wz, 340 + i) * 0.55f;    
            float hw = 0.020f + rnd(wx, wz, 350 + i) * 0.018f; 
            float yaw = rnd(wx, wz, 360 + i) * 6.2832f;
            float var = 0.80f + rnd(wx, wz, 370 + i) * 0.35f;
            float[] base = ((wx + wz + i) & 1) == 0 ? GRASS_COL_A : GRASS_COL_B;
            float[] col = { base[0] * var, base[1] * var, base[2] * var, 1f };
            
            emitBlade(bx2, py, bz2, hw, h, yaw, col);
        }
    }

    

    private void emitBlade(float cx, float cy, float cz, float hw, float h, float yaw, float[] col) {
        float ca = (float) Math.cos(yaw), sa = (float) Math.sin(yaw);
        float y0 = cy, y1 = cy + h;
        
        
        float x0 = cx + (-hw) * ca - (-hw) * sa, z0 = cz + (-hw) * sa + (-hw) * ca;
        float x1 = cx + ( hw) * ca - (-hw) * sa, z1 = cz + ( hw) * sa + (-hw) * ca;
        float x2 = cx + ( hw) * ca - ( hw) * sa, z2 = cz + ( hw) * sa + ( hw) * ca;
        float x3 = cx + (-hw) * ca - ( hw) * sa, z3 = cz + (-hw) * sa + ( hw) * ca;
        float cr = col[0], cg = col[1], cb = col[2];
        
        
        mb.quad(x0, y0, z0, x3, y0, z3, x3, y1, z3, x0, y1, z0, col, 1f);
        
        mb.quad(x1, y0, z1, x2, y0, z2, x2, y1, z2, x1, y1, z1, col, 1f);
        
        mb.quad(x0, y0, z0, x0, y1, z0, x3, y1, z3, x3, y0, z3, col, 0.85f);
        
        mb.quad(x2, y0, z2, x2, y1, z2, x1, y1, z1, x1, y0, z1, col, 0.85f);
        
        mb.tri(x0, y1, z0, x1, y1, z1, x2, y1, z2, col, 1.1f);
        mb.tri(x0, y1, z0, x2, y1, z2, x3, y1, z3, col, 1.1f);
    }

    
    private static final float[] WATER_COL = {0.20f, 0.42f, 0.54f, 0.5f};   
    private static final ThreadLocal<float[]> WATER_SCRATCH =
        ThreadLocal.withInitial(() -> new float[2]);

    
    private void emitWater(int bx, int bz) {}

    private static boolean inChunk(float tx_, float tz_, int bx, int bz) {
        return tx_ >= bx && tx_ < bx + CSX && tz_ >= bz && tz_ < bz + CSZ;
    }

    

    public int fellAllTreesNear(int cx, int cz, int radiusBlocks, int speciesFilter, float now,
                                java.util.List<TreeHit> outHits) {
        float[] o = new float[32];
        int c0 = Math.floorDiv(cx - radiusBlocks, TREE_CELL);
        int c1 = Math.floorDiv(cx + radiusBlocks, TREE_CELL);
        int d0 = Math.floorDiv(cz - radiusBlocks, TREE_CELL);
        int d1 = Math.floorDiv(cz + radiusBlocks, TREE_CELL);
        int n = 0;
        for (int ci = c0; ci <= c1; ci++) {
            for (int cj = d0; cj <= d1; cj++) {
                if (!treeAtImpl(ci, cj, o, 0, 0, 0, false)) continue;
                if (speciesFilter >= 0 && (int) o[8] != speciesFilter) continue;
                int ri = ci & TREE_MASK, rj = cj & TREE_MASK;
                TreeHit t = new TreeHit();
                t.type = PROP_TREE;
                t.ri = ri; t.rj = rj;
                t.ci = ci; t.cj = cj;
                t.x = o[0]; t.z = o[1]; t.baseY = o[2];
                t.r = o[5]; t.H = o[4];
                t.pine = o[3] > 0.5f;
                t.species = (int) o[8];
                t.hitY = o[2] + 1.0f;
                t.dist = 0f;
                t.big = false; t.berries = false;
                t.need = (int) Math.ceil(4f + o[5] * 6f);
                t.chunkX = chunkOf(o[6]);
                t.chunkZ = chunkOf(o[7]);
                breakProp(t, now);
                if (outHits != null) outHits.add(t);
                n++;
            }
        }
        return n;
    }

    


    public int fellAllTreesWorld(int speciesFilter, float now, java.util.List<TreeHit> outHits) {
        float[] o = new float[32];
        final int SIDE = TREE_MASK + 1;
        int n = 0;
        for (int ci = 0; ci < SIDE; ci++) {
            for (int cj = 0; cj < SIDE; cj++) {
                if (!treeAtImpl(ci, cj, o, 0, 0, 0, false)) continue;
                if (speciesFilter >= 0 && (int) o[8] != speciesFilter) continue;
                int ri = ci & TREE_MASK, rj = cj & TREE_MASK;
                TreeHit t = new TreeHit();
                t.type = PROP_TREE;
                t.ri = ri; t.rj = rj;
                t.ci = ci; t.cj = cj;
                t.x = o[0]; t.z = o[1]; t.baseY = o[2];
                t.r = o[5]; t.H = o[4];
                t.pine = o[3] > 0.5f;
                t.species = (int) o[8];
                t.hitY = o[2] + 1.0f;
                t.dist = 0f;
                t.big = false; t.berries = false;
                t.need = (int) Math.ceil(4f + o[5] * 6f);
                t.chunkX = chunkOf(o[6]);
                t.chunkZ = chunkOf(o[7]);
                breakProp(t, now);
                if (outHits != null) outHits.add(t);
                n++;
            }
        }
        return n;
    }

    

    public int breakAllPropsWorld(int typeFilter, float now) {
        int n = 0;
        float[] o = new float[32];
        
        if (typeFilter < 0 || typeFilter == PROP_BUSH) {
            int SIDE = BUSH_MASK + 1;
            for (int ci = 0; ci < SIDE; ci++)
            for (int cj = 0; cj < SIDE; cj++) {
                if (!bushAt(ci, cj, o)) continue;
                PropHit h = new PropHit();
                h.type = PROP_BUSH;
                h.ri = ci & BUSH_MASK; h.rj = cj & BUSH_MASK;
                h.chunkX = chunkOf(o[6]); h.chunkZ = chunkOf(o[7]);
                h.berries = o[4] > 0.5f;
                breakProp(h, now);
                n++;
            }
        }
        
        if (typeFilter < 0 || typeFilter == PROP_ROCK) {
            int SIDE = ROCK_MASK + 1;
            for (int ci = 0; ci < SIDE; ci++)
            for (int cj = 0; cj < SIDE; cj++) {
                int cnt = rockAt(ci, cj, o, 0, 0, 0);
                if (cnt == 0) continue;
                PropHit h = new PropHit();
                h.type = PROP_ROCK;
                h.ri = ci & ROCK_MASK; h.rj = cj & ROCK_MASK;
                h.chunkX = chunkOf(o[5]); h.chunkZ = chunkOf(o[6]);
                h.big = cnt > 1 || o[3] >= 0.6f;
                h.rocks = cnt;
                breakProp(h, now);
                n++;
            }
        }
        
        if (typeFilter < 0 || typeFilter == PROP_VEG) {
            int SIDE = VEG_MASK + 1;
            for (int ci = 0; ci < SIDE; ci++)
            for (int cj = 0; cj < SIDE; cj++) {
                if (!vegAt(ci, cj, o)) continue;
                PropHit h = new PropHit();
                h.type = PROP_VEG;
                h.ri = ci & VEG_MASK; h.rj = cj & VEG_MASK;
                h.chunkX = chunkOf(o[6]); h.chunkZ = chunkOf(o[7]);
                h.kind = (int) o[4];
                h.size = o[8];
                breakProp(h, now);
                n++;
            }
        }
        
        if (typeFilter < 0 || typeFilter == PROP_MUSH) {
            int SIDE = WILD_MASK + 1;
            for (int ci = 0; ci < SIDE; ci++)
            for (int cj = 0; cj < SIDE; cj++) {
                if (!wildAt(ci, cj, o)) continue;
                PropHit h = new PropHit();
                h.type = PROP_MUSH;
                h.ri = ci & WILD_MASK; h.rj = cj & WILD_MASK;
                h.chunkX = chunkOf(o[6]); h.chunkZ = chunkOf(o[7]);
                breakProp(h, now);
                n++;
            }
        }
        return n;
    }

    

    public int breakAllPropsNear(int cx, int cz, int radiusBlocks, int typeFilter, float now) {
        int n = 0;
        float[] o = new float[32];
        
        if (typeFilter < 0 || typeFilter == PROP_BUSH) {
            int c0 = Math.floorDiv(cx - radiusBlocks, BUSH_CELL), c1 = Math.floorDiv(cx + radiusBlocks, BUSH_CELL);
            int d0 = Math.floorDiv(cz - radiusBlocks, BUSH_CELL), d1 = Math.floorDiv(cz + radiusBlocks, BUSH_CELL);
            for (int ci = c0; ci <= c1; ci++)
            for (int cj = d0; cj <= d1; cj++) {
                if (!bushAt(ci, cj, o)) continue;
                PropHit h = new PropHit();
                h.type = PROP_BUSH;
                h.ri = ci & BUSH_MASK; h.rj = cj & BUSH_MASK;
                h.chunkX = chunkOf(o[6]); h.chunkZ = chunkOf(o[7]);
                h.berries = o[4] > 0.5f;
                breakProp(h, now);
                n++;
            }
        }
        
        if (typeFilter < 0 || typeFilter == PROP_ROCK) {
            int c0 = Math.floorDiv(cx - radiusBlocks, ROCK_CELL), c1 = Math.floorDiv(cx + radiusBlocks, ROCK_CELL);
            int d0 = Math.floorDiv(cz - radiusBlocks, ROCK_CELL), d1 = Math.floorDiv(cz + radiusBlocks, ROCK_CELL);
            for (int ci = c0; ci <= c1; ci++)
            for (int cj = d0; cj <= d1; cj++) {
                int cnt = rockAt(ci, cj, o, 0, 0, 0);
                if (cnt == 0) continue;
                PropHit h = new PropHit();
                h.type = PROP_ROCK;
                h.ri = ci & ROCK_MASK; h.rj = cj & ROCK_MASK;
                h.chunkX = chunkOf(o[5]); h.chunkZ = chunkOf(o[6]);
                h.big = cnt > 1 || o[3] >= 0.6f;
                h.rocks = cnt;
                breakProp(h, now);
                n++;
            }
        }
        
        if (typeFilter < 0 || typeFilter == PROP_VEG) {
            int c0 = Math.floorDiv(cx - radiusBlocks, VEG_CELL), c1 = Math.floorDiv(cx + radiusBlocks, VEG_CELL);
            int d0 = Math.floorDiv(cz - radiusBlocks, VEG_CELL), d1 = Math.floorDiv(cz + radiusBlocks, VEG_CELL);
            for (int ci = c0; ci <= c1; ci++)
            for (int cj = d0; cj <= d1; cj++) {
                if (!vegAt(ci, cj, o)) continue;
                PropHit h = new PropHit();
                h.type = PROP_VEG;
                h.ri = ci & VEG_MASK; h.rj = cj & VEG_MASK;
                h.chunkX = chunkOf(o[6]); h.chunkZ = chunkOf(o[7]);
                h.kind = (int) o[4];
                h.size = o[8];
                breakProp(h, now);
                n++;
            }
        }
        
        if (typeFilter < 0 || typeFilter == PROP_MUSH) {
            int c0 = Math.floorDiv(cx - radiusBlocks, WILD_CELL), c1 = Math.floorDiv(cx + radiusBlocks, WILD_CELL);
            int d0 = Math.floorDiv(cz - radiusBlocks, WILD_CELL), d1 = Math.floorDiv(cz + radiusBlocks, WILD_CELL);
            for (int ci = c0; ci <= c1; ci++)
            for (int cj = d0; cj <= d1; cj++) {
                if (!wildAt(ci, cj, o)) continue;
                PropHit h = new PropHit();
                h.type = PROP_MUSH;
                h.ri = ci & WILD_MASK; h.rj = cj & WILD_MASK;
                h.chunkX = chunkOf(o[6]); h.chunkZ = chunkOf(o[7]);
                breakProp(h, now);
                n++;
            }
        }
        return n;
    }

        public float[] buildChunk(int cx, int cz) {
        int bx = (cx & (CHUNKS - 1)) * CSX, bz = (cz & (CHUNKS - 1)) * CSZ;
        mb.reset();
        int[][] dirs = {{-1,0,0},{1,0,0},{0,-1,0},{0,1,0},{0,0,-1},{0,0,1}};

        for (int x = 0; x < CSX; x++)
        for (int z = 0; z < CSZ; z++) {
            int wx = bx + x, wz = bz + z;
            int h = effectiveHeight(wx, wz);
            int top = h;
            if (rampMask(wx, wz) != 0) top = h + 1;

            for (int y = 0; y <= top; y++) {
                int b = blockAt(wx, y, wz);
                if (b == 0) continue;
                float[] col = colorOf(b);
                float br = 1f;
                {   
                    float[] po = PUDDLE_SCRATCH.get();
                    if (puddleAt(wx, wz, po) && y < po[1]) br = 0.65f;
                }

                if (isRamp(b)) {
                    emitRamp(wx, y, wz, b - RAMP_BASE, col);
                    continue;
                }

                for (int d = 0; d < 6; d++) {
                    if (y == 0 && d == 2) continue;   
                    int nb = blockAt(wx + dirs[d][0], y + dirs[d][1], wz + dirs[d][2]);
                    if (nb != 0 && !isRamp(nb)) continue;
                    float x0=wx, y0=y, z0=wz, x1=wx+1, y1=y+1, z1=wz+1;
                    switch (d) {
                        case 0: quad(x0,y0,z0, x0,y0,z1, x0,y1,z1, x0,y1,z0, col, br); break;
                        case 1: quad(x1,y0,z1, x1,y0,z0, x1,y1,z0, x1,y1,z1, col, br); break;
                        case 2: quad(x1,y0,z1, x0,y0,z1, x0,y0,z0, x1,y0,z0, col, br); break;
                        case 3: quad(x0,y1,z0, x0,y1,z1, x1,y1,z1, x1,y1,z0, col, br); break;
                        case 4: quad(x1,y0,z0, x0,y0,z0, x0,y1,z0, x1,y1,z0, col, br); break;
                        case 5: quad(x0,y0,z1, x1,y0,z1, x1,y1,z1, x0,y1,z1, col, br); break;
                    }
                }
            }
        }

        
        emitWater(bx, bz);

        
        
        emitVegetation(bx, bz);
        emitPlantedSaplings(bx, bz);

        
        float[] o = new float[32];

        
        for (int ci = Math.floorDiv(bx, TREE_CELL); ci <= Math.floorDiv(bx + CSX - 1, TREE_CELL); ci++)
        for (int cj = Math.floorDiv(bz, TREE_CELL); cj <= Math.floorDiv(bz + CSZ - 1, TREE_CELL); cj++) {
            if (!treeAtImpl(ci, cj, o, 0, 0, 0, true)) continue;
            if (!inChunk(o[6], o[7], bx, bz)) continue;
            if (isBroken(PROP_TREE, ci & TREE_MASK, cj & TREE_MASK)) {
                if (!isBroken(PROP_STUMP, ci & TREE_MASK, cj & TREE_MASK)) Stump.build(mb, ci, cj, o);
            }
            else emitTreeModel((int) o[8], ci, cj, o);
        }

        
        for (int ci = Math.floorDiv(bx, ROCK_CELL); ci <= Math.floorDiv(bx + CSX - 1, ROCK_CELL); ci++)
        for (int cj = Math.floorDiv(bz, ROCK_CELL); cj <= Math.floorDiv(bz + CSZ - 1, ROCK_CELL); cj++) {
            int n = rockAt(ci, cj, o, 0, 0, 0);
            if (n == 0 || !inChunk(o[5], o[6], bx, bz)) continue;
            float mossy = (rnd(ci, cj, 90) < 0.45f && height((int) o[5], (int) o[6]) < 70) ? 0.6f : 0f;
            RockCluster.build(mb, o, n, ci, cj, mossy);
        }

        
        for (int ci = Math.floorDiv(bx, BUSH_CELL); ci <= Math.floorDiv(bx + CSX - 1, BUSH_CELL); ci++)
        for (int cj = Math.floorDiv(bz, BUSH_CELL); cj <= Math.floorDiv(bz + CSZ - 1, BUSH_CELL); cj++) {
            if (!bushAt(ci, cj, o)) continue;
            if (!inChunk(o[6], o[7], bx, bz)) continue;
            emitBush(ci, cj, o);
        }

        float[] res = mb.result();

        
        MeshBuf wb = WILD_BUF.get();
        wb.clear();
        for (int ci = Math.floorDiv(bx, WILD_CELL); ci <= Math.floorDiv(bx + CSX - 1, WILD_CELL); ci++)
        for (int cj = Math.floorDiv(bz, WILD_CELL); cj <= Math.floorDiv(bz + CSZ - 1, WILD_CELL); cj++) {
            if (!wildAt(ci, cj, o)) continue;
            if (!inChunk(o[6], o[7], bx, bz)) continue;
            Mushroom.drawUp(wb, Mushroom.WILD, o[0], o[2], o[1], 1f, 0f, (int) o[3]);
        }
        if (wb.n > 0) {
            float[] all = java.util.Arrays.copyOf(res, res.length + wb.n);
            System.arraycopy(wb.v, 0, all, res.length, wb.n);
            res = all;
        }
        return res;
    }
}
