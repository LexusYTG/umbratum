package com.lexus.umbratum.renderizado;
import com.lexus.umbratum.IGModels.PlayerModel;
import com.lexus.umbratum.logica.entorno.Rain;
import com.lexus.umbratum.logica.jugador.Inventory;
import com.lexus.umbratum.Settings;
import com.lexus.umbratum.logica.builds.Campfires;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.builds.Recolectores;
import com.lexus.umbratum.logica.mundo.World;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.lexus.umbratum.logica.GameLogics;
import com.lexus.umbratum.models.player.*;
import com.lexus.umbratum.models.builds.vehicles.Carts;


public final class GameRenderer {

    
    private static final float CHUNK_Y_MID  = 110f;
    private static final float CHUNK_Y_HALF = 112f;

    private static final int FLOATS_PER_TRI = MeshBuf.VF * 3;

    private ShaderProgram sh;

    
    private float[] sortedPool = null;
    private int sortedPoolN = 0;
    private long[] sortKeys = null;
    private Mesh sortedMesh = null;
    private float[] sortedOut = null;

    
    
    

    
    private void addBuf(float[] v, int n) {
        n -= n % FLOATS_PER_TRI;
        if (n <= 0) return;
        ensurePool(n);
        System.arraycopy(v, 0, sortedPool, sortedPoolN, n);
        sortedPoolN += n;
    }

    


    private void addBufWorld(float[] v, int n, float px, float py, float pz) {
        n -= n % FLOATS_PER_TRI;
        if (n <= 0) return;
        ensurePool(n);
        final int VF = MeshBuf.VF;
        for (int t = 0; t < n; t += FLOATS_PER_TRI) {
            float rx = v[t] - px, rz = v[t + 2] - pz;
            float offX = World.wrapD(rx) - rx;
            float offZ = World.wrapD(rz) - rz;
            for (int k = 0; k < 3; k++) {
                int i = t + k * VF;
                int o = sortedPoolN;
                sortedPool[o]     = v[i]     - px + offX;
                sortedPool[o + 1] = v[i + 1] - py;
                sortedPool[o + 2] = v[i + 2] - pz + offZ;
                System.arraycopy(v, i + 3, sortedPool, o + 3, VF - 3);
                sortedPoolN += VF;
            }
        }
    }

    private void ensurePool(int extra) {
        int need = sortedPoolN + extra;
        if (sortedPool == null) sortedPool = new float[Math.max(1 << 16, need)];
        else if (need > sortedPool.length) {
            int cap = sortedPool.length;
            while (cap < need) cap <<= 1;
            sortedPool = java.util.Arrays.copyOf(sortedPool, cap);
        }
    }

    
    private void sortAndFlush() {
        int nTris = sortedPoolN / FLOATS_PER_TRI;
        if (nTris <= 0) return;
        if (sortKeys == null || sortKeys.length < nTris) sortKeys = new long[nTris];
        final int VF = MeshBuf.VF;
        for (int t = 0; t < nTris; t++) {
            int o = t * FLOATS_PER_TRI;
            float cx = (sortedPool[o]     + sortedPool[o + VF]     + sortedPool[o + 2 * VF])     * (1f / 3f);
            float cy = (sortedPool[o + 1] + sortedPool[o + VF + 1] + sortedPool[o + 2 * VF + 1]) * (1f / 3f);
            float cz = (sortedPool[o + 2] + sortedPool[o + VF + 2] + sortedPool[o + 2 * VF + 2]) * (1f / 3f);
            float d2 = cx * cx + cy * cy + cz * cz;
            if (!(d2 < Float.MAX_VALUE)) d2 = Float.MAX_VALUE;           
            
            
            int bits = Float.floatToRawIntBits(d2);
            sortKeys[t] = ((long) (Integer.MAX_VALUE - bits) << 32) | t;   
        }
        java.util.Arrays.sort(sortKeys, 0, nTris);

        int needVerts = nTris * 3;
        int needFloats = nTris * FLOATS_PER_TRI;
        if (sortedMesh == null || sortedMesh.getMaxVertices() < needVerts) {
            if (sortedMesh != null) sortedMesh.dispose();
            int cap = Math.max(needVerts, 1 << 14);
            sortedMesh = new Mesh(false, cap, 0,
                new VertexAttribute(VertexAttributes.Usage.Position, 3, "a_position"),
                new VertexAttribute(VertexAttributes.Usage.ColorUnpacked, 4, "a_color"),
                new VertexAttribute(VertexAttributes.Usage.Normal, 3, "a_normal"));
        }
        if (sortedOut == null || sortedOut.length < needFloats) sortedOut = new float[needFloats];
        for (int k = 0; k < nTris; k++) {
            int src = (int) (sortKeys[k] & 0xFFFFFFFFL);
            System.arraycopy(sortedPool, src * FLOATS_PER_TRI, sortedOut, k * FLOATS_PER_TRI, FLOATS_PER_TRI);
        }
        sortedMesh.setVertices(sortedOut, 0, needFloats);
        sortedMesh.render(sh, GL20.GL_TRIANGLES, 0, needVerts);
    }

    
    
    

    private static void blendOn() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        Gdx.gl.glDepthMask(false);
    }

    private static void blendOff() {
        Gdx.gl.glDepthMask(true);
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    
    private void neutralUniforms() {
        sh.setUniformf("u_origin", 0f, 0f, 0f);
        sh.setUniformf("u_windK", 0f);
        sh.setUniformf("u_alphaMul", 1f);
        sh.setUniformf("u_fogScale", 1f);
        sh.setUniformf("u_noFog", 0f);
        sh.setUniformf("u_flatLight", 0f);
    }

    
    private GameLogics gStats;   // para los contadores del panel de depuracion

    private void dyn(Mesh m, MeshBuf mb) {
        if (mb != null && gStats != null) {
            gStats.frVertsDynScene += mb.vertCount() + mb.culledTris * 3;   // lo que habia antes del culling en CPU
            gStats.frVertsDynDrawn += mb.vertCount();                       // lo que realmente se envia
        }
        if (mb == null || mb.n <= 0) return;
        m.setVertices(mb.v, 0, mb.n);
        m.render(sh, GL20.GL_TRIANGLES, 0, mb.vertCount());
    }

    
    
    

    public void render(GameLogics g) {
        Gdx.gl.glClearColor(g.fogCol.x, g.fogCol.y, g.fogCol.z, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDepthFunc(GL20.GL_LEQUAL);
        Gdx.gl.glDepthMask(true);
        Gdx.gl.glDisable(GL20.GL_BLEND);
        Gdx.gl.glEnable(GL20.GL_CULL_FACE);
        Gdx.gl.glCullFace(GL20.GL_BACK);
        if (g.world == null) return;

        sh = g.shader;
        gStats = g;
        g.frVertsChunksDrawn = 0; g.frVertsDynDrawn = 0; g.frVertsDynScene = 0;
        setupFrame(g);

        drawOpaque(g);          
        drawClouds(g);          
        drawTranslucent(g);     
        drawOverlay(g);         
        drawRain(g);            
        drawHands(g);           

        
        blendOff();
        Gdx.gl.glDepthFunc(GL20.GL_LESS);
    }

    
    private void setupFrame(GameLogics g) {
        sh.bind();
        sh.setUniformMatrix("u_projView", g.cam.combined);
        sh.setUniformf("u_curve", GameLogics.CURVE_K);
        sh.setUniformf("u_sunDir", g.sunDir);
        sh.setUniformf("u_sunCol", g.sunCol);
        sh.setUniformf("u_skyAmb", g.skyAmb);
        sh.setUniformf("u_groundAmb", g.groundAmb);
        sh.setUniformf("u_fogColor", g.fogCol);
        sh.setUniformf("u_fog", g.fogStart, g.fogEnd);
        sh.setUniformf("u_torchR", g.TORCH_RADIUS);
        sh.setUniformf("u_torchK", g.fTorchK);
        sh.setUniform1fv("u_fireK", g.fireLightK, 0, GameLogics.MAX_FIRE_LIGHTS);
        sh.setUniform3fv("u_firePos", g.fireLightPos, 0, GameLogics.MAX_FIRE_LIGHTS * 3);
        sh.setUniformf("u_fireR", g.FIRE_RADIUS);
        sh.setUniformf("u_torchPos", g.fTpx, g.fTpy, g.fTpz);
        sh.setUniformf("u_time", g.gameTime);
        sh.setUniformf("u_windT", g.wind.phase);
        sh.setUniformf("u_windDir", g.wind.dirX, g.wind.dirZ);
        sh.setUniformf("u_bloomK", Settings.bloom ? 1f : 0f);
        sh.setUniformf("u_flickerK", Settings.flicker ? 1f : 0f);
        sh.setUniformf("u_nightvision", (g.devMode && g.devNightVision) ? 1f : 0f);
        sh.setUniformf("u_floraK", g.dayAmt);
        neutralUniforms();
    }

    
    
    

    private void drawOpaque(GameLogics g) {
        drawChunks(g);

        
        neutralUniforms();

        
        if (g.frShelters)     dyn(g.shelterMesh,     g.shelters.mb);
        if (g.frTortugas)     dyn(g.tortugaMesh,     g.tortugas.mb);
        if (g.frRecolectores) dyn(g.recMesh,         g.recolectores.mb);
        if (g.frEstructuras)  dyn(g.estMesh,         g.estructuras.mb);
        if (g.frFrogs)        dyn(g.frogMesh,        g.frogs.mb);
        if (g.frCapsulas)     dyn(g.capsulasMesh,    g.capsulas.mb);
        if (g.frCapsulasSum)  dyn(g.capsulasSumMesh, g.capsulasSum.mb);
        if (g.frEscombrosMet) dyn(g.escombrosMetMesh, g.escombrosMet.mb);
        if (g.frCocinas)      dyn(g.cocinaMesh,      g.cocinas.mb);
        if (g.frMush)         dyn(g.mushMesh,        g.mushrooms.mb);
        if (g.frLogs)         dyn(g.logMesh,         g.logs.mb);
        if (g.frTrees)        dyn(g.fallMesh,        g.trees.mb);
        if (g.frLanzas)       dyn(g.lanzaMesh,       g.lanzas.mb);
        if (g.frFlechasProj)  dyn(g.flechaProjMesh,  g.flechas.mb);
        if (g.frDebris)       dyn(g.debrisMesh,      g.debris.mb);
        if (g.frCritters)     dyn(g.crittersMesh,    g.critters.mb);
        if (g.frDeer)         dyn(g.deerMesh,        g.deer.mb);
        if (g.frLobos)        dyn(g.loboMesh,        g.lobos.mb);
        if (g.frNativos)      dyn(g.nativoMesh,      g.nativos.mb);
        if (g.frAla)          dyn(g.alaMesh,         g.aladelta.mb);
        if (g.frCarts)        dyn(g.cartMesh,        g.carts.mb);
        if (g.frBag)          dyn(g.bagMesh,         g.bag.mb);

        
        if (g.frIntro && g.intro != null && g.intro.mb.n > 0) {
            boolean flat = g.intro.espacio();
            if (flat) sh.setUniformf("u_flatLight", 1f);
            dyn(g.introMesh, g.intro.mb);
            if (flat) sh.setUniformf("u_flatLight", 0f);
        }
    }

    private void drawChunks(GameLogics g) {
        final float px = g.playerPos.x, py = g.playerPos.y, pz = g.playerPos.z;
        final float hx = World.CSX * 0.5f + 2f;       
        final float hz = World.CSZ * 0.5f + 2f;
        final float fe = g.fogEnd;

        sh.setUniformf("u_windK", Settings.wind ? g.wind.intensity : 0f);
        for (int i = 0; i < g.MAX_CHUNKS; i++) {
            if (!g.meshLoaded[i] || g.meshes[i] == null) continue;
            
            float cxm = g.meshCx[i] * World.CSX + World.CSX * 0.5f;
            float czm = g.meshCz[i] * World.CSZ + World.CSZ * 0.5f;
            float ox = -GameLogics.WORLD_SIZE * Math.round((cxm - px) / GameLogics.WORLD_SIZE);
            float oz = -GameLogics.WORLD_SIZE * Math.round((czm - pz) / GameLogics.WORLD_SIZE);
            float rcx = cxm + ox - px;
            float rcz = czm + oz - pz;

            
            
            float dFar = (float) Math.sqrt(rcx * rcx + rcz * rcz) + Math.max(hx, hz) * 1.42f;
            float drop = dFar * dFar * GameLogics.CURVE_K;
            float rcy  = CHUNK_Y_MID - drop * 0.5f - py;
            float hy   = CHUNK_Y_HALF + drop * 0.5f;

            if (!g.cam.frustum.boundsInFrustum(rcx, rcy, rcz, hx, hy, hz)) continue;

            
            float nx = Math.abs(rcx) - hx, ny = Math.abs(rcy) - hy, nz = Math.abs(rcz) - hz;
            if (nx < 0f) nx = 0f;
            if (ny < 0f) ny = 0f;
            if (nz < 0f) nz = 0f;
            if (nx * nx + ny * ny + nz * nz >= fe * fe) continue;

            sh.setUniformf("u_origin", ox - px, -py, oz - pz);
            g.meshes[i].render(sh, GL20.GL_TRIANGLES);
            g.frVertsChunksDrawn += g.meshes[i].getNumVertices();
        }
    }

    
    
    

    private void drawClouds(GameLogics g) {
        if (!g.frClouds) return;
        if (g.frCloudsDirty) g.cloudMesh.setVertices(g.clouds.mb.v, 0, g.clouds.mb.n);
        if (g.clouds.mb.n <= 0) return;

        sh.setUniformf("u_fogScale", 10f);                 
        sh.setUniformf("u_alphaMul", g.frCloudVis);        
        sh.setUniformf("u_origin",
            g.clouds.originX(g.playerPos.x, g.wind.cloudX),
            g.clouds.originY(g.playerPos.y),
            g.clouds.originZ(g.playerPos.z, g.wind.cloudZ));
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        
        Gdx.gl.glDepthMask(g.frCloudVis >= 0.98f);
        g.cloudMesh.render(sh, GL20.GL_TRIANGLES, 0, g.clouds.mb.vertCount());
        blendOff();
        neutralUniforms();
    }

    
    
    

    private void drawTranslucent(GameLogics g) {
        sortedPoolN = 0;
        if (g.frWater && g.waterReady != null)
            addBufWorld(g.waterReady, g.waterReady.length, g.playerPos.x, g.playerPos.y, g.playerPos.z);
        if (g.frSlimes    && g.slimes.mb.n > 0)    addBuf(g.slimes.mb.v,    g.slimes.mb.n);
        if (g.frDestellos && g.destellos.mb.n > 0) addBuf(g.destellos.mb.v, g.destellos.mb.n);
        if (g.frMedusas   && g.medusas.mb.n > 0)   addBuf(g.medusas.mb.v,   g.medusas.mb.n);
        if (g.frManip     && g.manipBuf.n > 0)     addBuf(g.manipBuf.v,     g.manipBuf.n);
        if (g.frFires     && g.fires.mb.n > 0)     addBuf(g.fires.mb.v,     g.fires.mb.n);
        if (g.frBrochetas && g.brochetas.mb.n > 0) addBuf(g.brochetas.mb.v, g.brochetas.mb.n);
        if (g.frWind      && g.wind.mb.n > 0)      addBuf(g.wind.mb.v,      g.wind.mb.n);
        if (g.frIntro && g.intro != null && g.intro.mbHeat.n > 0) addBuf(g.intro.mbHeat.v, g.intro.mbHeat.n);   
        if (sortedPoolN <= 0) return;

        neutralUniforms();
        blendOn();
        sortAndFlush();
        blendOff();
    }

    
    
    

    private void drawOverlay(GameLogics g) {
        if (!g.frOverlay || g.blockOverlayBuf.n <= 0) return;
        neutralUniforms();
        blendOn();
        Gdx.gl.glEnable(GL20.GL_POLYGON_OFFSET_FILL);
        Gdx.gl.glPolygonOffset(-1f, -2f);                  
        sh.setUniformf("u_alphaMul", g.frOverlayAlpha);
        dyn(g.blockMesh, g.blockOverlayBuf);
        sh.setUniformf("u_alphaMul", 1f);
        Gdx.gl.glDisable(GL20.GL_POLYGON_OFFSET_FILL);
        blendOff();
    }

    
    
    

    private void drawRain(GameLogics g) {
        if (!g.raining) return;
        blendOn();
        g.shapes.setProjectionMatrix(g.cam.combined);
        g.shapes.begin(ShapeRenderer.ShapeType.Line);
        g.shapes.setColor(0.65f, 0.78f, 0.95f, 0.5f);
        int nDrops = (int) (Rain.N * g.rainIntensity * 1.2f);
        if (nDrops > Rain.N) nDrops = Rain.N;
        float windX = g.rain.tiltX, windZ = g.rain.tiltZ;
        for (int i = 0; i < nDrops; i++) {
            float wx = g.rain.xs[i], wy = g.rain.ys[i], wz = g.rain.zs[i];
            g.shapes.line(wx, wy, wz, wx - windX, wy - 0.6f, wz - windZ);
        }
        g.shapes.end();
        blendOff();
        
        sh.bind();
    }

    
    
    

    private void drawHands(GameLogics g) {
        
        Gdx.gl.glClear(GL20.GL_DEPTH_BUFFER_BIT);
        sh.bind();
        Gdx.gl.glDisable(GL20.GL_BLEND);
        Gdx.gl.glDepthMask(true);
        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glEnable(GL20.GL_CULL_FACE);
        neutralUniforms();
        sh.setUniformf("u_noFog", 1f);

        g.bodyMesh.setVertices(g.body.verts, 0, g.body.vertCount * PlayerModel.VF);
        g.bodyMesh.render(sh, GL20.GL_TRIANGLES, 0, g.body.vertCount);

        
        if (g.frMap && g.mapBuf.n > 0) dyn(g.mapMesh, g.mapBuf);

        
        if (g.frSlimeHead && g.slimeHeadBuf.n > 0) {
            Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            Gdx.gl.glDepthMask(false);
            g.shader.bind();
            sh.bind();
            sh.setUniformMatrix("u_projView", g.cam.combined);
            sh.setUniformf("u_origin", 0f, 0f, 0f);
            sh.setUniformf("u_alphaMul", 1f);
            sh.setUniformf("u_noFog", 1f);
            g.slimeHeadMesh.setVertices(g.slimeHeadBuf.v, 0, g.slimeHeadBuf.n);
            g.slimeHeadMesh.render(sh, GL20.GL_TRIANGLES, 0, g.slimeHeadBuf.vertCount());
            sh.setUniformf("u_noFog", 0f);
            Gdx.gl.glDepthMask(true);
            Gdx.gl.glDisable(GL20.GL_BLEND);
            Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        }

        sh.setUniformf("u_noFog", 0f);
    }

    

    private static void beginShapes(GameLogics g, ShapeRenderer.ShapeType type) {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        g.shapes.begin(type);
    }

    public void controls(GameLogics g) {
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        controlsImpl(g);
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    private void controlsImpl(GameLogics g) {
        g.shapes.setProjectionMatrix(g.uiMatrix);

        
        if (g.alaFlying) {
            beginShapes(g, ShapeRenderer.ShapeType.Filled);
            
            float cx0 = Gdx.graphics.getWidth() * 0.5f, cy0 = Gdx.graphics.getHeight() * 0.5f;
            g.shapes.setColor(0.95f, 0.95f, 0.95f, 0.55f);
            g.shapes.circle(cx0, cy0, 3.5f);
            
            
            g.shapes.setColor(0.14f, 0.22f, 0.30f, g.alaUpId >= 0 ? 0.98f : 0.82f);
            g.shapes.circle(g.alaUpCx, g.alaUpCy, g.alaUpR);
            g.shapes.setColor(0.55f, 0.92f, 1f, 1f);
            g.shapes.triangle(g.alaUpCx, g.alaUpCy + 30f,
                              g.alaUpCx - 26f, g.alaUpCy - 20f,
                              g.alaUpCx + 26f, g.alaUpCy - 20f);
            
            g.shapes.setColor(0.14f, 0.22f, 0.30f, g.alaDownId >= 0 ? 0.98f : 0.82f);
            g.shapes.circle(g.alaDownCx, g.alaDownCy, g.alaDownR);
            g.shapes.setColor(0.55f, 0.92f, 1f, 1f);
            g.shapes.triangle(g.alaDownCx, g.alaDownCy - 30f,
                              g.alaDownCx - 26f, g.alaDownCy + 20f,
                              g.alaDownCx + 26f, g.alaDownCy + 20f);
            g.shapes.end();
            return;
        }
        
        if (g.carriedAla != null) {
            beginShapes(g, ShapeRenderer.ShapeType.Filled);
            g.shapes.setColor(0.55f, 0.14f, 0.14f, g.alaReleaseId >= 0 ? 1f : 0.90f);
            g.shapes.circle(g.alaRelCx, g.alaRelCy, g.alaRelR);
            g.shapes.setColor(0.98f, 0.90f, 0.90f, 1f);
            float xs = 20f, wd = 8f;
            g.shapes.rectLine(g.alaRelCx - xs, g.alaRelCy - xs, g.alaRelCx + xs, g.alaRelCy + xs, wd);
            g.shapes.rectLine(g.alaRelCx - xs, g.alaRelCy + xs, g.alaRelCx + xs, g.alaRelCy - xs, wd);
            g.shapes.end();
        }

        beginShapes(g, ShapeRenderer.ShapeType.Filled);

        
        if (!g.bagOpen && g.nbMode != g.NB_PAGE) {
            float cx = Gdx.graphics.getWidth() * 0.5f, cy = Gdx.graphics.getHeight() * 0.5f;
            boolean tgt = g.aimProp != null || g.aimSlime != null || g.aimFire != null
                       || g.aimShelter != null || g.aimTree != null || g.aimLog != null || g.aimCart != null;
            float e = 1f + g.aimFlash * 0.7f;
            if (tgt) g.shapes.setColor(1f, 0.92f, 0.45f, 0.9f);
            else     g.shapes.setColor(0.95f, 0.95f, 0.95f, 0.6f);
            g.shapes.circle(cx, cy, 3.5f);
            g.shapes.rect(cx - 20f * e, cy - 1.5f, 11f, 3f);
            g.shapes.rect(cx + 9f * e, cy - 1.5f, 11f, 3f);
            g.shapes.rect(cx - 1.5f, cy + 9f * e, 3f, 11f);
            g.shapes.rect(cx - 1.5f, cy - 20f * e, 3f, 11f);
        }

        
        {
            boolean ctx = g.grabbedCart != null
                          || (g.aimCart != null && g.aimCart.state == Carts.BUILT && g.aimCartT < g.REACH + 0.6f);
            if (ctx) {
                g.shapes.setColor(0.18f, 0.20f, 0.26f, 0.92f);
                g.shapes.circle(g.cartGrabCx, g.cartGrabCy, g.cartGrabR);
                if (g.grabbedCart != null) {
                    g.shapes.setColor(0.90f, 0.45f, 0.30f, 0.98f);
                    g.shapes.rectLine(g.cartGrabCx - 22f, g.cartGrabCy, g.cartGrabCx + 22f, g.cartGrabCy, 10f);
                } else {
                    g.shapes.setColor(0.35f, 0.85f, 0.45f, 0.98f);
                    g.shapes.rect(g.cartGrabCx - 20f, g.cartGrabCy - 10f, 40f, 20f);
                    g.shapes.rect(g.cartGrabCx - 18f, g.cartGrabCy + 10f, 8f, 16f);
                    g.shapes.rect(g.cartGrabCx - 4f,  g.cartGrabCy + 10f, 8f, 18f);
                    g.shapes.rect(g.cartGrabCx + 10f, g.cartGrabCy + 10f, 8f, 16f);
                }
                if (g.grabbedCart == null && g.aimCart != null && !g.aimCart.cargo.isEmpty()) {
                    g.shapes.setColor(0.18f, 0.20f, 0.26f, 0.92f);
                    g.shapes.circle(g.cartTakeCx, g.cartTakeCy, g.cartTakeR);
                    g.shapes.setColor(0.90f, 0.70f, 0.30f, 0.98f);
                    g.shapes.rect(g.cartTakeCx - 5f, g.cartTakeCy - 22f, 10f, 34f);
                    g.shapes.triangle(g.cartTakeCx - 18f, g.cartTakeCy + 6f,
                                      g.cartTakeCx + 18f, g.cartTakeCy + 6f,
                                      g.cartTakeCx,        g.cartTakeCy + 30f);
                }
            }
        }

        
        if (g.aimFire != null && g.aimFire.state == Campfires.LIT && g.aimFireT < g.REACH + 0.6f
                && g.inv.hotItem == Inventory.BROCHETA_CRUDA) {
            g.shapes.setColor(0.14f, 0.22f, 0.30f, g.cookBtnId >= 0 ? 0.98f : 0.85f);
            g.shapes.circle(g.cookBtnCx, g.cookBtnCy, g.cookBtnR);
            g.shapes.setColor(0.55f, 0.37f, 0.20f, 1f);
            g.shapes.rect(g.cookBtnCx - 3f, g.cookBtnCy - g.cookBtnR + 6f, 6f, g.cookBtnR * 2 - 12f);
            g.shapes.setColor(0.78f, 0.30f, 0.24f, 1f);
            g.shapes.circle(g.cookBtnCx, g.cookBtnCy + 10f, 10f);
            g.shapes.circle(g.cookBtnCx, g.cookBtnCy - 6f, 10f);
        }

        if (g.nbMode == g.NB_PLACE && g.placeKind == 5 && !g.ghostOk) {
            float cx = Gdx.graphics.getWidth() * 0.5f, cyI = Gdx.graphics.getHeight() - 260f;
            
            g.shapes.end();
            g.batch.setProjectionMatrix(g.uiMatrix);
            g.batch.begin();
            g.batch.setColor(1f, 1f, 1f, 1f);
            g.batch.draw(g.iconFire, cx - 48f, cyI - 48f, 96f, 96f);
            g.batch.end();
            beginShapes(g, ShapeRenderer.ShapeType.Filled);
            g.shapes.setColor(1f, 0.15f, 0.15f, 1f);
            g.shapes.rectLine(cx - 30f, cyI - 30f, cx + 30f, cyI + 30f, 8f);
            g.shapes.rectLine(cx - 30f, cyI + 30f, cx + 30f, cyI - 30f, 8f);
        }

        
        {
            float hw = 220f, hh = 12f, gap = 3f;
            float hx = g.hbX - hw - 20f;
            if (hx < 10f) hx = 10f;
            float hy = g.hbY + g.hbSlotSize * 0.5f - hh * 1.5f - gap;
            g.shapes.setColor(0f, 0f, 0f, 0.55f);
            g.shapes.rect(hx - 2f, hy - 2f, hw + 4f, hh + 4f);
            g.shapes.setColor(0.70f, 0.18f, 0.18f, 0.95f);
            g.shapes.rect(hx, hy, hw * Math.min(1f, g.vida / GameLogics.MAX_VIDA), hh);
            hy -= hh + gap;
            g.shapes.setColor(0f, 0f, 0f, 0.55f);
            g.shapes.rect(hx - 2f, hy - 2f, hw + 4f, hh + 4f);
            g.shapes.setColor(0.85f, 0.55f, 0.20f, 0.95f);
            g.shapes.rect(hx, hy, hw * Math.min(1f, g.kcal / GameLogics.MAX_KCAL), hh);
            hy -= hh + gap;
            g.shapes.setColor(0f, 0f, 0f, 0.55f);
            g.shapes.rect(hx - 2f, hy - 2f, hw + 4f, hh + 4f);
            g.shapes.setColor(0.25f, 0.55f, 0.90f, 0.95f);
            g.shapes.rect(hx, hy, hw * Math.min(1f, g.agua / GameLogics.MAX_AGUA), hh);
        }

        if (g.inv.hotItem == Inventory.TABLETA_DEV && g.dev.tabletBtnActive()) {
            g.shapes.setColor(0.14f, 0.22f, 0.30f, g.tabletBtnId >= 0 ? 0.98f : 0.85f);
            g.shapes.circle(g.tabletBtnCx, g.tabletBtnCy, g.tabletBtnR);
            
            g.shapes.setColor(0.08f, 0.10f, 0.14f, 1f);
            g.shapes.rect(g.tabletBtnCx - 16f, g.tabletBtnCy - 20f, 32f, 40f);
            
            g.shapes.setColor(0.30f, 0.65f, 0.90f, 1f);
            g.shapes.rect(g.tabletBtnCx - 12f, g.tabletBtnCy - 16f, 24f, 28f);
            
            g.shapes.setColor(0.55f, 0.90f, 0.75f, 1f);
            g.shapes.rect(g.tabletBtnCx - 8f, g.tabletBtnCy + 4f, 16f, 2f);
            g.shapes.rect(g.tabletBtnCx - 8f, g.tabletBtnCy - 2f, 12f, 2f);
            g.shapes.rect(g.tabletBtnCx - 8f, g.tabletBtnCy - 8f, 8f, 2f);
            
            g.shapes.setColor(0.85f, 0.30f, 0.20f, 1f);
            g.shapes.circle(g.tabletBtnCx, g.tabletBtnCy + 16f, 3f);
        }
        if (g.comestibleEnMano() >= 0) {
            g.shapes.setColor(0.14f, 0.22f, 0.30f, g.eatBtnId >= 0 ? 0.98f : 0.85f);
            g.shapes.circle(g.eatBtnCx, g.eatBtnCy, g.eatBtnR);
            g.shapes.setColor(0.85f, 0.55f, 0.20f, 1f);
            g.shapes.rect(g.eatBtnCx - 18f, g.eatBtnCy - 12f, 36f, 24f);
            g.shapes.setColor(0.55f, 0.30f, 0.10f, 1f);
            g.shapes.rect(g.eatBtnCx - 18f, g.eatBtnCy - 12f, 36f, 4f);
        }
        if (g.inv.hotItem == Inventory.CANTIMPLORA && g.cantimploraMl > 0) {
            g.shapes.setColor(0.14f, 0.22f, 0.30f, g.drinkBtnId >= 0 ? 0.98f : 0.85f);
            g.shapes.circle(g.drinkBtnCx, g.drinkBtnCy, g.drinkBtnR);
            g.shapes.setColor(0.30f, 0.55f, 0.90f, 1f);
            g.shapes.circle(g.drinkBtnCx, g.drinkBtnCy + 4f, 16f);
            g.shapes.setColor(0.55f, 0.50f, 0.42f, 1f);
            g.shapes.rect(g.drinkBtnCx - 6f, g.drinkBtnCy + 14f, 12f, 10f);
        }
        if (g.aimRecolector != null && g.aimRecolector.state == Recolectores.BUILT && g.aimRecolectorT < g.REACH + 0.5f
                && g.inv.hotItem == Inventory.CANTIMPLORA && g.aimRecolector.ml > 0) {
            g.shapes.setColor(0.14f, 0.22f, 0.30f, g.asarBtnId >= 0 ? 0.98f : 0.85f);
            g.shapes.circle(g.asarBtnCx, g.asarBtnCy, g.asarBtnR);
            g.shapes.setColor(0.30f, 0.55f, 0.90f, 1f);
            g.shapes.circle(g.asarBtnCx, g.asarBtnCy, 16f);
        }

        
        if (g.underwater || g.air < 1f) {
            float w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
            if (g.underwater) {
                g.shapes.setColor(0.10f, 0.28f, 0.42f, 0.35f);
                g.shapes.rect(0, 0, w, h);
            }
            if (g.air < 1f) {
                float bw = 260f, bh = 16f;
                float bx = (w - bw) * 0.5f, by = h - 80f;
                g.shapes.setColor(0f, 0f, 0f, 0.55f);
                g.shapes.rect(bx - 2f, by - 2f, bw + 4f, bh + 4f);
                float cR = g.air < 0.25f ? 1f : 0.35f;
                float cG = g.air < 0.25f ? 0.35f : 0.75f;
                g.shapes.setColor(cR, cG, 0.95f, 0.9f);
                g.shapes.rect(bx, by, bw * g.air, bh);
            }
        }

        g.shapes.end();

        
        g.batch.setProjectionMatrix(g.uiMatrix);
        g.batch.begin();
        g.batch.setColor(1f, 1f, 1f, 1f);

        
        if (!g.bagOpen && g.nbMode != g.NB_PAGE) {
            float dsz = g.dpadR * 2f;
            g.batch.draw(g.uiBtnDpad, g.dpadCx - g.dpadR, g.dpadCy - g.dpadR, dsz, dsz);
            float js = g.jumpR * 2f;
            g.batch.draw(g.uiBtnJump, g.jumpCx - g.jumpR, g.jumpCy - g.jumpR, js, js);
            float ss = g.sprintR * 2f;
            if (g.sprint) g.batch.setColor(1f, 0.85f, 0.55f, 1f);
            g.batch.draw(g.uiBtnSprint, g.sprintCx - g.sprintR, g.sprintCy - g.sprintR, ss, ss);
            g.batch.setColor(1f, 1f, 1f, 1f);
        }

        
        if (g.devMode && g.devFlying) {
            g.batch.end();                                  
            g.shapes.setProjectionMatrix(g.uiMatrix);
            beginShapes(g, ShapeRenderer.ShapeType.Filled);
            
            g.shapes.setColor(0.14f, 0.22f, 0.30f, g.flyUpId >= 0 ? 0.98f : 0.85f);
            g.shapes.circle(g.flyUpCx, g.flyUpCy, g.flyUpR);
            g.shapes.setColor(0.55f, 0.92f, 1f, 1f);
            g.shapes.triangle(g.flyUpCx, g.flyUpCy + 26f,
                              g.flyUpCx - 22f, g.flyUpCy - 18f,
                              g.flyUpCx + 22f, g.flyUpCy - 18f);
            
            g.shapes.setColor(0.14f, 0.22f, 0.30f, g.flyDownId >= 0 ? 0.98f : 0.85f);
            g.shapes.circle(g.flyDownCx, g.flyDownCy, g.flyDownR);
            g.shapes.setColor(0.55f, 0.92f, 1f, 1f);
            g.shapes.triangle(g.flyDownCx, g.flyDownCy - 26f,
                              g.flyDownCx - 22f, g.flyDownCy + 18f,
                              g.flyDownCx + 22f, g.flyDownCy + 18f);
            g.shapes.end();
            g.batch.begin();                                
            g.batch.setColor(1f, 1f, 1f, 1f);
        }

        
        g.batch.draw(g.uiBtnPause, g.pauseX, g.pauseY, g.pauseW, g.pauseH);

        
        float ms = g.mapBtnR * 2f;
        g.batch.draw(g.uiBtnMap, g.mapBtnCx - g.mapBtnR, g.mapBtnCy - g.mapBtnR, ms, ms);

        
        if (g.bagPulse > 0f) g.batch.setColor(1f, 0.9f, 0.5f, 1f);
        else                 g.batch.setColor(1f, 1f, 1f, 1f);
        float bs = g.bagR * 2f;
        g.batch.draw(g.uiBtnBag, g.bagCx - g.bagR, g.bagCy - g.bagR, bs, bs);
        g.batch.setColor(1f, 1f, 1f, 1f);

        
        float nbs = g.nbBtnR * 2f;
        g.batch.draw(g.uiBtnBook, g.nbCx - g.nbBtnR, g.nbCy - g.nbBtnR, nbs, nbs);

        g.batch.end();

        
        if (g.nbMode != g.NB_PAGE) {
            g.batch.setProjectionMatrix(g.uiMatrix);
            g.batch.begin();
            g.batch.setColor(1f, 1f, 1f, 1f);
            
            int reqTool = g.targetCorrectTool();
            float badge = g.hbSlotSize * 0.34f;      
            for (int i = 0; i < g.inv.hotbar.length; i++) {
                float hbx = g.hbX + i * (g.hbSlotSize + g.hbGap);
                int id = g.inv.hotbar[i];
                boolean has = id >= 0 && g.inv.count[id] > 0;
                boolean sel = (i == g.inv.hotSel);
                g.batch.setColor(1f, 1f, 1f, has ? 1f : 0.35f);
                g.batch.draw(g.uiHbSlot, hbx, g.hbY, g.hbSlotSize, g.hbSlotSize);
                if (has) {
                    float pad = g.hbSlotSize * 0.14f;
                    boolean toolItem = Inventory.isTool(id);
                    Texture ti = g.uiToolKnife;
                    if (id == Inventory.AXE) ti = g.uiToolAxe;
                    else if (id == Inventory.PICKAXE) ti = g.uiToolPickaxe;
                    else if (id == Inventory.HAMMER) ti = g.uiToolHammer;
                    else if (id == Inventory.PALA) ti = g.uiToolPala;
                    else if (id == Inventory.LANZA) ti = g.uiToolLanza;
                    else if (id == Inventory.ARCO) ti = g.uiToolArco;
                    else if (id == Inventory.MANIPULADOR) ti = g.uiToolManipulador;
                    else if (!toolItem) ti = g.uiToolHands;
                    if (toolItem) g.batch.setColor(1f, 1f, 1f, 1f);
                    else {
                        float[] ic = GameLogics.itemColor(id);
                        g.batch.setColor(ic[0], ic[1], ic[2], 1f);
                    }
                    g.batch.draw(ti, hbx + pad, g.hbY + pad, g.hbSlotSize - pad * 2, g.hbSlotSize - pad * 2);
                    g.batch.setColor(1f, 1f, 1f, 1f);
                }
                if (sel) {
                    g.batch.setColor(1f, 1f, 1f, 1f);
                    g.batch.draw(g.uiHbSlotSel, hbx - 3f, g.hbY - 3f, g.hbSlotSize + 6, g.hbSlotSize + 6);
                }
                
                if (reqTool >= 0 && has) {
                    float bx = hbx + g.hbSlotSize - badge + 4f;
                    float by = g.hbY + g.hbSlotSize - badge + 4f;
                    g.batch.setColor(1f, 1f, 1f, 1f);
                    if (id == reqTool) g.batch.draw(g.iconCheck, bx, by, badge, badge);
                    else                g.batch.draw(g.iconCross, bx, by, badge, badge);
                }
            }
            g.batch.setColor(1f, 1f, 1f, 1f);
            g.batch.end();
        }
    }


}
