package com.lexus.umbratum.logica;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.lexus.umbratum.entitys.WorldAI;
import com.lexus.umbratum.entitys.aggressive.Nativos;
import com.lexus.umbratum.entitys.aggressive.Slimes;
import com.lexus.umbratum.entitys.passive.Deer;
import com.lexus.umbratum.logica.builds.Campfires;
import com.lexus.umbratum.logica.builds.Shelters;
import com.lexus.umbratum.logica.mundo.World;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;

/**
 * Puente entre las tribus de nativos del WorldAI (cerebro 2D) y el mundo 3D:
 *  - materializa / desmaterializa a los nativos y les pasa sus asignaciones de trabajo;
 *  - ejecuta en el mundo 3D los efectos de su trabajo (romper arbustos, talar, cazar, construir);
 *  - refleja las construcciones de las tribus como cabanas y fogatas reales (con colision y todo);
 *  - dibuja los acopios del campamento y reproduce las voces (sonidos opcionales).
 *
 * Sonidos de voz: se cargan solos si existen en assets/sounds/ con estos nombres (si falta uno, ese
 * evento queda en silencio): nativo_chat.wav, nativo_call.wav, nativo_effort.wav, nativo_greet.wav,
 * nativo_pain.wav, nativo_death.wav, nativo_child.wav
 */
final class NativoSync implements Nativos.WorkListener, Nativos.VoiceListener {
    private static final float STRUCT_RADIUS = 110f;

    private final GameLogics g;
    /** id de estructura de tribu -> objeto 3D real (Shelters.Shelter o Campfires.Fire). */
    private final HashMap<Integer, Object> structObj = new HashMap<Integer, Object>();
    private final float[] sbuf = new float[48 * WorldAI.STRUCT_STRIDE];
    private final int[] tinfo = new int[8];
    private final HashSet<Integer> tribesSeen = new HashSet<Integer>();
    private final float[] tmp2 = new float[2];

    private static final String[] VOICE_FILES = {"chat", "call", "effort", "greet", "pain", "death", "child"};
    private final Sound[] voices = new Sound[VOICE_FILES.length];
    private final boolean[] voiceTried = new boolean[VOICE_FILES.length];

    NativoSync(GameLogics g) {
        this.g = g;
        g.nativos.work = this;
        g.nativos.onVoice = this;
    }

    // ------------------------------------------------------------------ materializacion
    /** Un nativo visible del WorldAI (datos del snapshot). Lo materializa si hace falta y le pasa su trabajo. */
    void visible(int id, float[] d, int off) {
        Nativos.N nn = g.activeNativos.get(id);
        if (nn == null) {
            if (g.nativos.list.size() >= Nativos.MAX) return;
            float ex = d[off], ez = d[off + 1], eH = d[off + 6];
            float sy = g.groundTerr.at(ex, ez, eH);
            if (g.groundTop.at(ex, ez, eH) > sy + com.lexus.umbratum.entitys.Pisada.SALTO_MAX) return;   // adentro de un arbol/roca: no nace ahi
            nn = g.nativos.spawn(ex, sy, ez);
            if (nn == null) return;
            nn.yaw = d[off + 2];
            nn.wid = id;
            g.activeNativos.put(id, nn);
            g.worldAI.setActive(id, true);
        }
        nn.male = ((int) d[off + 3]) == WorldAI.SEX_M;
        nn.maturity = d[off + 4];
        nn.tribe = (int) d[off + 7];
        nn.chief = (((int) d[off + 12]) & 1) != 0;
        if (nn.tribe >= 0) tribesSeen.add(nn.tribe);
        g.nativos.assign(nn, (int) d[off + 8], (int) d[off + 9], (int) d[off + 10],
                         (int) d[off + 13], (int) d[off + 14], (int) d[off + 11]);
    }

    /** Desmaterializa a los que se alejaron o salieron de la lista 3D; avisa al WorldAI de los muertos. */
    void cleanup(HashSet<Integer> near) {
        Iterator<Map.Entry<Integer, Nativos.N>> it = g.activeNativos.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Nativos.N> en = it.next();
            int id = en.getKey();
            Nativos.N nn = en.getValue();
            if (nn.dead || nn.hp <= 0f) {            // lo mato el jugador: muere tambien en el cerebro
                g.worldAI.kill(id);
                it.remove();
                continue;
            }
            boolean inList = g.nativos.list.contains(nn);
            if (!inList || !near.contains(id)) {
                if (inList) g.nativos.list.remove(nn);
                g.worldAI.writeBack(id, nn.x, nn.z, nn.yaw);
                g.worldAI.setActive(id, false);
                it.remove();
                continue;
            }
            g.worldAI.writeBack(id, nn.x, nn.z, nn.yaw);
        }
    }

    // ------------------------------------------------------------------ construcciones y acopios
    private int groundY(float x, float z) {
        return g.world.effectiveHeight((int) Math.floor(x), (int) Math.floor(z)) + 1;
    }

    /** Refleja las construcciones de tribu cercanas como objetos 3D reales y dibuja los acopios. */
    void syncStructs() {
        if (g.world == null) return;
        int n = g.worldAI.copyStructsNear(g.playerPos.x, g.playerPos.z, STRUCT_RADIUS, sbuf);
        // 1) el jugador destruyo alguna: avisar al cerebro
        Iterator<Map.Entry<Integer, Object>> it = structObj.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Object> en = it.next();
            Object o = en.getValue();
            boolean alive = (o instanceof Shelters.Shelter) ? g.shelters.list.contains(o) : g.fires.list.contains(o);
            if (!alive) { g.worldAI.destroyStruct(en.getKey()); it.remove(); }
        }
        // 2) crear / actualizar
        HashSet<Integer> seen = new HashSet<Integer>();
        tribesSeen.clear();
        for (int i = 0; i < n; i++) {
            int o = i * WorldAI.STRUCT_STRIDE;
            int id = (int) sbuf[o];
            int type = (int) sbuf[o + 1];
            float x = sbuf[o + 2], z = sbuf[o + 3], rot = sbuf[o + 4], prog = sbuf[o + 5];
            boolean done = sbuf[o + 6] > 0.5f, lit = sbuf[o + 7] > 0.5f;
            tribesSeen.add((int) sbuf[o + 8]);
            seen.add(id);
            Object obj = structObj.get(id);
            float y = groundY(x, z);
            if (type == WorldAI.S_HUT) {
                Shelters.Shelter s;
                if (obj == null) { s = g.shelters.add(x, y, z, rot); structObj.put(id, s); }
                else s = (Shelters.Shelter) obj;
                int sticks = done ? Shelters.STICKS : (int) (prog * Shelters.STICKS);
                int stones = done ? Shelters.STONES : (int) (prog * Shelters.STONES);
                int leaves = done ? Shelters.LEAVES : (int) (prog * Shelters.LEAVES);
                if (sticks != s.sticks || stones != s.stones || leaves != s.leaves) s.pop = 1f;
                s.sticks = sticks; s.stones = stones; s.leaves = leaves;
                s.state = done ? Shelters.BUILT : Shelters.SITE;
            } else {
                Campfires.Fire f;
                if (obj == null) { f = g.fires.add(x, y, z, rot); structObj.put(id, f); }
                else f = (Campfires.Fire) obj;
                f.sticks = done ? Campfires.STICKS : (int) (prog * Campfires.STICKS);
                f.stones = done ? Campfires.STONES : (int) (prog * Campfires.STONES);
                if (!done) f.state = Campfires.SITE;
                else if (lit) { if (f.state != Campfires.LIT) f.pop = 1f; f.state = Campfires.LIT; f.fuel = Campfires.MAX_FUEL * 0.5f; }
                else f.state = Campfires.BUILT;
            }
        }
        // 3) las que quedaron fuera de rango (o ya no existen) salen de la lista 3D
        it = structObj.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Object> en = it.next();
            if (seen.contains(en.getKey())) continue;
            Object o = en.getValue();
            if (o instanceof Shelters.Shelter) g.shelters.list.remove(o); else g.fires.list.remove(o);
            it.remove();
        }
        // 4) acopios de las tribus cercanas
        g.nativos.piles.clear();
        for (int tid : tribesSeen) {
            if (!g.worldAI.tribeInfo(tid, tinfo)) continue;
            float px = tinfo[0] + 0.5f, pz = tinfo[1] + 0.5f;
            float dx = World.wrapD(px - g.playerPos.x), dz = World.wrapD(pz - g.playerPos.z);
            if (dx * dx + dz * dz > 100f * 100f) continue;
            g.nativos.piles.add(new float[]{px, groundY(px, pz), pz, tinfo[2], tinfo[3], tinfo[6]});
        }
    }

    // ------------------------------------------------------------------ guardado: no persistir lo de las tribus
    boolean isTribal(Object o) { return structObj.containsValue(o); }

    /** Indice de un fuego dentro de la lista guardada (sin los de tribu); -1 si no esta o es de tribu. */
    int saveFireIndex(Campfires.Fire f) {
        if (f == null || isTribal(f)) return -1;
        int k = 0;
        for (Campfires.Fire o : g.fires.list) {
            if (isTribal(o)) continue;
            if (o == f) return k;
            k++;
        }
        return -1;
    }

    // ------------------------------------------------------------------ efectos del trabajo en el mundo 3D
    private static int resOfJob(int job) {
        switch (job) {
            case WorldAI.J_STICKS:  return World.RES_STICKS;
            case WorldAI.J_BERRIES: return World.RES_BERRIES;
            case WorldAI.J_STONES:  return World.RES_STONES;
            case WorldAI.J_LEAVES:  return World.RES_LEAVES;
            default:                return World.RES_WOOD;
        }
    }

    @Override public boolean harvest(Nativos.N n, int job, float x, float z) {
        if (g.world == null) return false;
        World.PropHit hit = g.world.findResource(resOfJob(job), x, z, 3, null, null);
        if (hit == null) return false;
        if (job == WorldAI.J_BERRIES) {
            g.playSoundAt(g.sHitBush, x, n.y + 0.6f, z, 0.35f, 1.2f);
            return true;                                   // las bayas se recogen y el arbusto queda
        }
        g.world.breakProp(hit, (float) g.playTime);
        g.playSoundAt(job == WorldAI.J_STONES ? g.sBreakRock : g.sBreakBush, x, n.y + 0.5f, z, 0.6f, 1.0f);
        g.rebuildChunk(hit.chunkX, hit.chunkZ);
        return true;
    }

    @Override public float fell(Nativos.N n, float x, float z) {
        if (g.world == null) return 0f;
        World.PropHit h = g.world.findResource(World.RES_WOOD, x, z, 3, null, null);
        if (h == null) return 0f;
        World.TreeHit t = g.world.armarTreeHit(h.ciRaw, h.cjRaw);
        if (t == null) return 0f;
        float dx = World.wrapD(t.x - n.x), dz = World.wrapD(t.z - n.z);
        float l = (float) Math.sqrt(dx * dx + dz * dz);
        if (l < 1e-3f) { dx = 1f; dz = 0f; l = 1f; }
        dx /= l; dz /= l;
        if (g.trees.requested.add(t.key())) g.requestTreeMesh(t);
        g.trees.queueFall(t, dx, dz, g.spawnLogs(t, dx, dz));
        g.playSoundAt(g.sTreeFall, t.x, t.baseY + 1f, t.z, 0.6f, 0.95f);
        g.world.breakProp(t, (float) g.playTime);
        g.rebuildChunk(t.chunkX, t.chunkZ);
        return 3f;
    }

    @Override public void swing(Nativos.N n, int job, float x, float y, float z) {
        if (job == WorldAI.J_WOOD) {
            g.playSoundAt(g.sChopTree, x, y, z, 0.7f, 0.92f + (g.rng.nextFloat() - 0.5f) * 0.14f);
            g.debris.spawnAstillas(x, y, z, 0.55f, 0.36f, 0.20f, 4);
        } else {
            g.playSoundAt(g.sCutLog, x, y, z, 0.45f, 1.1f + (g.rng.nextFloat() - 0.5f) * 0.12f);
            g.debris.spawnAstillas(x, y, z, 0.62f, 0.45f, 0.26f, 3);
        }
    }

    @Override public boolean preyPos(int preyId, float[] out) {
        Deer.D d = g.activeDeer.get(preyId);
        if (d != null && !d.dead) { out[0] = d.x; out[1] = d.z; return true; }
        Slimes.Slime s = g.activeSlimes.get(preyId);
        if (s != null && g.slimes.list.contains(s)) { out[0] = s.x; out[1] = s.z; return true; }
        return false;
    }

    @Override public int hitPrey(Nativos.N n, int preyId, float dirX, float dirZ) {
        Deer.D d = g.activeDeer.get(preyId);
        if (d != null && !d.dead) {
            boolean died = Deer.damage(d, 3f, dirX, dirZ);
            g.playSoundAt(g.sHitHand, d.x, d.y + 0.6f, d.z, 0.5f, 0.9f);
            if (died) { g.activeDeer.remove(preyId); g.worldAI.kill(preyId); return 2; }
            return 1;
        }
        Slimes.Slime s = g.activeSlimes.get(preyId);
        if (s != null && g.slimes.list.contains(s)) {
            boolean died = g.slimes.damage(s, 3f, dirX, dirZ);
            g.playSoundAt(g.sHitHand, s.x, s.y + 0.3f, s.z, 0.5f, 1.2f);
            return died ? 3 : 1;
        }
        return 0;
    }

    @Override public void report(Nativos.N n, int ev, float val) {
        if (n.wid >= 0 && g.worldAI != null) g.worldAI.reportJob(n.wid, n.wSerial, ev, val);
    }

    // ------------------------------------------------------------------ voces
    @Override public void onVoice(float x, float y, float z, int kind) {
        if (kind < 0 || kind >= voices.length) return;
        if (!voiceTried[kind]) {
            voiceTried[kind] = true;
            try {
                String path = "sounds/nativo_" + VOICE_FILES[kind] + ".wav";
                if (Gdx.files.internal(path).exists()) voices[kind] = Gdx.audio.newSound(Gdx.files.internal(path));
            } catch (Throwable t) { voices[kind] = null; }
        }
        Sound s = voices[kind];
        if (s != null) g.playSoundAt(s, x, y, z, 0.8f, 0.92f + g.rng.nextFloat() * 0.16f);
    }
}
