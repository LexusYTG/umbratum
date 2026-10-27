package com.lexus.umbratum.logica;
import com.badlogic.gdx.audio.Sound;

import com.lexus.umbratum.*;
import com.lexus.umbratum.models.*;
import com.lexus.umbratum.models.player.*;
import com.lexus.umbratum.models.items.*;
import com.lexus.umbratum.models.tools.*;
import com.lexus.umbratum.models.weapons.*;
import com.lexus.umbratum.models.builds.misc.*;
import com.lexus.umbratum.models.builds.free.*;
import com.lexus.umbratum.models.builds.vehicles.*;
import com.lexus.umbratum.models.builds.shelters.*;
import com.lexus.umbratum.models.effects.*;
import com.lexus.umbratum.models.entitys.*;
import com.lexus.umbratum.models.props.entorno.*;
import com.lexus.umbratum.models.props.decoration.*;
import com.lexus.umbratum.entitys.*;
import com.lexus.umbratum.entitys.aggressive.*;
import com.lexus.umbratum.entitys.passive.*;
import com.lexus.umbratum.logica.mundo.*;
import com.lexus.umbratum.logica.builds.*;
import com.lexus.umbratum.logica.capsulas.*;
import com.lexus.umbratum.logica.entorno.*;
import com.lexus.umbratum.logica.intro.*;
import com.lexus.umbratum.logica.jugador.*;
import com.badlogic.gdx.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.graphics.glutils.*;
import com.badlogic.gdx.math.*;
import com.badlogic.gdx.utils.Align;
import java.util.*;

public final class GameLogicsDev {
    final GameLogics g;
    public GameLogicsDev(GameLogics g) { this.g = g; }

    public void setScrollMax(float m) {
        final float mm = Math.max(0f, m);   // si el contenido cabe, el maximo es 0 (antes quedaba negativo y desplazaba la lista)
        g.devScrollMax[g.devTab] = mm;
        if (g.devScroll[g.devTab] < 0f) g.devScroll[g.devTab] = 0f;
        if (g.devScroll[g.devTab] > mm) g.devScroll[g.devTab] = mm;
    }

    public int chunkCount() {
        int n = 0;
        for (int i = 0; i < g.MAX_CHUNKS; i++) if (g.meshLoaded[i]) n++;
        return n;
    }

    public int totalVerts() {
        int v = 0;
        for (int i = 0; i < g.MAX_CHUNKS; i++) if (g.meshes[i] != null) v += g.meshes[i].getNumVertices();
        return v;
    }

    public boolean inCaveAtPlayer() {
        if (g.world == null) return false;
        int y = (int)g.playerPos.y;
        return g.world.blockAt((int)g.playerPos.x, y, (int)g.playerPos.z) == 0
            && g.world.blockAt((int)g.playerPos.x, y + 1, (int)g.playerPos.z) == 0
            && g.world.blockAt((int)g.playerPos.x, y - 2, (int)g.playerPos.z) != 0
            && g.playerPos.y < g.world.height((int)g.playerPos.x, (int)g.playerPos.z);
    }

    // =====================================================================
    //  TABLETA DEV  -  UI rediseñada
    //
    //  - Todo se registra como "comandos" (rects / texto / hitboxes) y se
    //    vuelca por pasadas: fondo -> contenido (con scissor) -> cabecera/pie.
    //    Asi el contenido que se desplaza NUNCA se sale del panel ni tapa la
    //    cabecera, y las hitboxes se generan junto al dibujo (no hay que
    //    duplicar la geometria en el codigo de toques).
    //  - Los botones se activan al SOLTAR sobre el mismo widget (se puede
    //    cancelar deslizando fuera) y nunca si el dedo arrastro (scroll).
    //  - Acciones destructivas y teletransportes piden un 2o toque.
    //  - La cabecera tiene un boton X grande para cerrar la tableta.
    // =====================================================================

    // ---- ids de widgets ----
    static final int ID_CLOSE = 1, ID_MAP = 2, ID_SLD_TIME = 3, ID_SLD_WIND = 4;
    static final int ID_TAB = 100;       // + 0..8
    static final int ID_PRESET = 200;    // + 0..3
    static final int ID_RAIN = 210;      // + 0..2
    static final int ID_WIND = 220;      // + 0..4
    static final int ID_NIGHT = 230;
    static final int ID_CAP = 240, ID_BOOM = 241;
    static final int ID_AIPAUSE = 250;
    static final int ID_TERR = 260;      // + 0..3
    static final int ID_TP = 270;
    static final int ID_ITEM = 1000;     // + indice de lista (segun la pestana activa)
    static final long ARM_MS = 3500L;    // ventana para confirmar con el 2o toque

    static final String[] TAB_NAMES = {
        "Entidades", "Cuevas", "Tiempo", "Builds", "IA", "Eventos", "Debug info", "Actions", "Mapa"
    };
    static final String[] TAB_TIPS = {
        "Toca una entidad para generarla a 3 bloques frente a ti.",
        "Toca una cueva dos veces para teletransportarte.",
        "Arrastra las barras para ajustar la hora y el viento.",
        "Toca una construccion para colocarla frente a ti.",
        "Pausa la IA o elige que territorios ver en el mapa.",
        "Eventos de prueba. Los que modifican el terreno piden confirmar.",
        "Datos en vivo. Desliza para ver mas.",
        "ATENCION: afectan a TODO el mundo. Piden dos toques.",
        "Toca o arrastra en el mapa para marcar un destino."
    };
    static final float[][] TAB_COL = {
        {0.35f, 0.85f, 0.45f}, {0.30f, 0.80f, 0.90f}, {0.95f, 0.75f, 0.30f},
        {0.95f, 0.60f, 0.30f}, {0.70f, 0.55f, 0.95f}, {0.95f, 0.45f, 0.45f},
        {0.55f, 0.75f, 0.95f}, {0.95f, 0.40f, 0.30f}, {0.40f, 0.85f, 0.75f}
    };

    // ---- estado de interaccion (lo lee GameLogics desde el InputProcessor) ----
    public int pressPtr = -1;        // puntero que mantiene pulsado un widget (-1 = ninguno)
    public int mapDragPtr = -1;      // puntero arrastrando el marcador del mapa
    int pressId = -1;
    int armedId = -1;                // widget esperando el 2o toque de confirmacion
    long armedUntil = 0L;
    boolean mapSelOn = false;        // hay destino marcado en el mapa
    float mapSelU, mapSelV;

    // ---- geometria (se recalcula cada frame) ----
    float tabX, tabY, tabW, tabH;    // rect total de la tableta (tabY = borde inferior)
    float u = 1f, pad = 14f, gap = 10f, btnH = 60f, itemH = 58f;
    float hdrH = 60f, sideW = 210f, tabRowH = 72f, footH = 40f;
    float vpX, vpY, vpW, vpH;        // viewport del contenido (scissor)
    float cur, curStart;             // cursor vertical del "flujo" de widgets

    // ---- buffers de comandos (sin asignaciones por frame) ----
    static final int MAX_SH = 1400, MAX_TX = 600, MAX_HIT = 260;
    final float[] shC = new float[MAX_SH * 10];   // tipo,a,b,c,d,e,r,g,b,a
    int shN = 0;
    final String[] txS = new String[MAX_TX];
    final float[] txC = new float[MAX_TX * 9];    // x,y,w,align,escala,r,g,b,a
    int txN = 0;
    final float[] hitC = new float[MAX_HIT * 4];
    final int[] hitId = new int[MAX_HIT];
    int hitN = 0;

    float cx() { return vpX + pad; }
    float cw() { return vpW - 2f * pad; }

    // ---------------------------------------------------------------------
    //  primitivas
    // ---------------------------------------------------------------------
    void cRect(float x, float y, float w, float h, float r, float gg, float b, float a) {
        if (shN >= MAX_SH) return;
        int o = shN++ * 10;
        shC[o] = 0f; shC[o + 1] = x; shC[o + 2] = y; shC[o + 3] = w; shC[o + 4] = h; shC[o + 5] = 0f;
        shC[o + 6] = r; shC[o + 7] = gg; shC[o + 8] = b; shC[o + 9] = a;
    }

    void cLine(float x1, float y1, float x2, float y2, float th, float r, float gg, float b, float a) {
        if (shN >= MAX_SH) return;
        int o = shN++ * 10;
        shC[o] = 1f; shC[o + 1] = x1; shC[o + 2] = y1; shC[o + 3] = x2; shC[o + 4] = y2; shC[o + 5] = th;
        shC[o + 6] = r; shC[o + 7] = gg; shC[o + 8] = b; shC[o + 9] = a;
    }

    void cDisc(float x, float y, float rad, float r, float gg, float b, float a) {
        if (shN >= MAX_SH) return;
        int o = shN++ * 10;
        shC[o] = 2f; shC[o + 1] = x; shC[o + 2] = y; shC[o + 3] = rad; shC[o + 4] = 0f; shC[o + 5] = 0f;
        shC[o + 6] = r; shC[o + 7] = gg; shC[o + 8] = b; shC[o + 9] = a;
    }

    void cFrame(float x, float y, float w, float h, float t, float r, float gg, float b, float a) {
        cRect(x, y, w, t, r, gg, b, a);
        cRect(x, y + h - t, w, t, r, gg, b, a);
        cRect(x, y, t, h, r, gg, b, a);
        cRect(x + w - t, y, t, h, r, gg, b, a);
    }

    /** Texto centrado verticalmente en la caja (bx..bx+w, by..by+bh). align: 0 izq, 1 centro, 2 der. */
    void cText(String s, float bx, float by, float w, float bh, int align, float scale,
               float r, float gg, float b, float a) {
        if (txN >= MAX_TX || s == null) return;
        g.font.getData().setScale(scale);
        float cap = g.font.getCapHeight();
        int o = txN * 9;
        txS[txN++] = s;
        txC[o] = bx; txC[o + 1] = by + (bh + cap) * 0.5f; txC[o + 2] = w; txC[o + 3] = align; txC[o + 4] = scale;
        txC[o + 5] = r; txC[o + 6] = gg; txC[o + 7] = b; txC[o + 8] = a;
    }

    void cHit(float x, float y, float w, float h, int id, boolean clip) {
        if (hitN >= MAX_HIT) return;
        if (clip) {   // recortar contra el viewport: lo que no se ve no se puede tocar
            float x2 = Math.min(x + w, vpX + vpW), y2 = Math.min(y + h, vpY + vpH);
            x = Math.max(x, vpX); y = Math.max(y, vpY);
            w = x2 - x; h = y2 - y;
            if (w <= 0f || h <= 0f) return;
        }
        int o = hitN * 4;
        hitC[o] = x; hitC[o + 1] = y; hitC[o + 2] = w; hitC[o + 3] = h;
        hitId[hitN++] = id;
    }

    int hitAt(float x, float y) {
        for (int i = hitN - 1; i >= 0; i--) {
            int o = i * 4;
            if (x >= hitC[o] && x <= hitC[o] + hitC[o + 2] && y >= hitC[o + 1] && y <= hitC[o + 1] + hitC[o + 3])
                return hitId[i];
        }
        return -1;
    }

    /** Vuelca los comandos acumulados: primero formas, luego texto. clip = scissor al viewport. */
    void cFlush(boolean clip) {
        if (clip) {
            Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST);
            Gdx.gl.glScissor((int) vpX, (int) vpY, (int) Math.ceil(vpW), (int) Math.ceil(vpH));
        }
        if (shN > 0) {
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            g.shapes.setProjectionMatrix(g.uiMatrix);
            g.shapes.begin(ShapeRenderer.ShapeType.Filled);
            for (int i = 0; i < shN; i++) {
                int o = i * 10;
                g.shapes.setColor(shC[o + 6], shC[o + 7], shC[o + 8], shC[o + 9]);
                int t = (int) shC[o];
                if (t == 0)      g.shapes.rect(shC[o + 1], shC[o + 2], shC[o + 3], shC[o + 4]);
                else if (t == 1) g.shapes.rectLine(shC[o + 1], shC[o + 2], shC[o + 3], shC[o + 4], shC[o + 5]);
                else             g.shapes.circle(shC[o + 1], shC[o + 2], shC[o + 3]);
            }
            g.shapes.end();
        }
        if (txN > 0) {
            g.batch.setProjectionMatrix(g.uiMatrix);
            g.batch.begin();
            for (int i = 0; i < txN; i++) {
                int o = i * 9;
                g.font.getData().setScale(txC[o + 4]);
                g.font.setColor(txC[o + 5], txC[o + 6], txC[o + 7], txC[o + 8]);
                int al = (int) txC[o + 3];
                g.font.draw(g.batch, txS[i], txC[o], txC[o + 1], txC[o + 2],
                            al == 1 ? Align.center : (al == 2 ? Align.right : Align.left), false);
                txS[i] = null;
            }
            g.batch.end();
        }
        if (clip) Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
        shN = 0;
        txN = 0;
    }

    // ---------------------------------------------------------------------
    //  estado de widgets
    // ---------------------------------------------------------------------
    boolean isPressed(int id) {
        return pressPtr >= 0 && pressId == id && !g.devScrollMoved;
    }

    boolean isArmed(int id) {
        return armedId == id && System.currentTimeMillis() <= armedUntil;
    }

    float armedFrac() {
        return MathUtils.clamp((armedUntil - System.currentTimeMillis()) / (float) ARM_MS, 0f, 1f);
    }

    /** 1er toque: arma. 2o toque dentro de la ventana: devuelve true (ejecutar). */
    boolean confirm(int id) {
        long now = System.currentTimeMillis();
        if (armedId == id && now <= armedUntil) { armedId = -1; return true; }
        armedId = id;
        armedUntil = now + ARM_MS;
        return false;
    }

    // ---------------------------------------------------------------------
    //  widgets
    // ---------------------------------------------------------------------
    /** Tarjeta pulsable de la lista (1 toque). */
    void tile(float x, float y, float w, float h, String label, int id, float[] ac) {
        boolean pr = isPressed(id);
        cRect(x, y, w, h, pr ? 0.22f : 0.12f, pr ? 0.30f : 0.165f, pr ? 0.38f : 0.23f, 0.97f);
        cRect(x, y, 6f * u, h, ac[0], ac[1], ac[2], 0.95f);
        cText(label, x + 20f * u, y, w - 28f * u, h, 0, 1.5f * u, 0.93f, 0.97f, 1f, 1f);
        cHit(x, y, w, h, id, true);
    }

    /** Fila que pide confirmacion (2 toques). tag = texto corto a la derecha (puede ser null). */
    void confirmRow(float x, float y, float w, float h, String label, String tag, int id,
                    float[] ac, boolean strong) {
        boolean armed = isArmed(id), pr = isPressed(id);
        if (armed)       cRect(x, y, w, h, 0.52f, 0.13f, 0.12f, 1f);
        else if (strong) cRect(x, y, w, h, pr ? 0.36f : 0.27f, 0.11f, 0.12f, 0.97f);
        else             cRect(x, y, w, h, pr ? 0.22f : 0.12f, pr ? 0.30f : 0.165f, pr ? 0.38f : 0.23f, 0.97f);
        cRect(x, y, 6f * u, h, ac[0], ac[1], ac[2], 0.95f);
        if (armed) {
            cText("SEGURO? Toca otra vez para confirmar", x + 20f * u, y, w - 28f * u, h, 0, 1.4f * u, 1f, 0.92f, 0.80f, 1f);
            cRect(x, y, w * armedFrac(), 4f * u, 1f, 0.75f, 0.30f, 1f);
        } else {
            cText(label, x + 20f * u, y, w - 28f * u, h, 0, 1.45f * u, 0.95f, 0.97f, 1f, 1f);
            if (tag != null) cText(tag, x, y, w - 16f * u, h, 2, 1.0f * u, 0.60f, 0.70f, 0.80f, 0.9f);
        }
        cHit(x, y, w, h, id, true);
    }

    /** Boton solido. confirm = pide 2o toque. */
    void actionButton(float x, float y, float w, float h, String label, int id,
                      float r, float gg, float b, boolean confirm) {
        boolean armed = confirm && isArmed(id), pr = isPressed(id);
        if (armed) cRect(x, y, w, h, 0.55f, 0.14f, 0.12f, 1f);
        else { float k = pr ? 0.10f : 0f; cRect(x, y, w, h, r + k, gg + k, b + k, 0.97f); }
        cRect(x, y + h - 2.5f * u, w, 2.5f * u, 1f, 1f, 1f, 0.16f);
        if (armed) cRect(x, y, w * armedFrac(), 4f * u, 1f, 0.75f, 0.30f, 1f);
        cText(armed ? "SEGURO? Toca otra vez" : label, x, y, w, h, 1, 1.35f * u, 1f, 1f, 1f, 1f);
        cHit(x, y, w, h, id, true);
    }

    void beginFlow() {
        curStart = vpY + vpH - pad + g.devScrollY();
        cur = curStart;
    }

    void endFlow() {
        setScrollMax((curStart - cur) + 2f * pad - vpH);
    }

    void flowSection(String s, float[] ac) {
        float h = 36f * u, y = cur - h;
        cText(s, cx(), y, cw(), h, 0, 1.1f * u, ac[0], ac[1], ac[2], 0.95f);
        cRect(cx(), y + 2f * u, cw(), 2f * u, ac[0], ac[1], ac[2], 0.22f);
        cur = y - gap * 0.5f;
    }

    /** Selector segmentado: un widget por opcion. active = opcion marcada (o -1). */
    void flowSegmented(String[] labels, int active, int idBase, float[] ac) {
        int n = labels.length;
        float sg = 6f * u, sw = (cw() - (n - 1) * sg) / n, y = cur - btnH;
        for (int i = 0; i < n; i++) {
            float x = cx() + i * (sw + sg);
            boolean act = (i == active), pr = isPressed(idBase + i);
            if (act) cRect(x, y, sw, btnH, ac[0] * 0.50f, ac[1] * 0.50f, ac[2] * 0.50f, 0.98f);
            else     cRect(x, y, sw, btnH, pr ? 0.22f : 0.12f, pr ? 0.28f : 0.16f, pr ? 0.36f : 0.23f, 0.97f);
            if (act) {
                cRect(x, y, sw, 5f * u, ac[0], ac[1], ac[2], 1f);
                cFrame(x, y, sw, btnH, 2f * u, ac[0], ac[1], ac[2], 0.7f);
            }
            cText(labels[i], x, y, sw, btnH, 1, 1.35f * u, act ? 1f : 0.78f, act ? 1f : 0.84f, act ? 1f : 0.92f, 1f);
            cHit(x, y, sw, btnH, idBase + i, true);
        }
        cur = y - gap;
    }

    /** Interruptor tipo pill con etiqueta. */
    void flowToggle(String label, boolean on, int id, float[] ac) {
        float y = cur - btnH, x = cx(), w = cw();
        boolean pr = isPressed(id);
        cRect(x, y, w, btnH, on ? 0.10f + ac[0] * 0.14f : 0.12f, on ? 0.13f + ac[1] * 0.14f : 0.16f,
              on ? 0.17f + ac[2] * 0.14f : 0.23f, 0.97f);
        if (pr) cRect(x, y, w, btnH, 1f, 1f, 1f, 0.08f);
        cText(label, x + 18f * u, y, w - 140f * u, btnH, 0, 1.45f * u, 0.95f, 0.97f, 1f, 1f);
        float pw = 100f * u, ph = 40f * u, px = x + w - pw - 14f * u, py = y + (btnH - ph) * 0.5f;
        cRect(px, py, pw, ph, on ? 0.22f : 0.26f, on ? 0.68f : 0.28f, on ? 0.38f : 0.32f, 1f);
        cDisc(on ? px + pw - ph * 0.5f : px + ph * 0.5f, py + ph * 0.5f, ph * 0.38f, 1f, 1f, 1f, 1f);
        cText(on ? "ON" : "OFF", on ? px : px + ph * 0.8f, py, pw - ph * 0.8f, ph, 1, 1.15f * u,
              on ? 0.04f : 0.80f, on ? 0.20f : 0.84f, on ? 0.08f : 0.90f, 1f);
        cHit(x, y, w, btnH, id, true);
        cur = y - gap;
    }

    /** Dos botones lado a lado. */
    void flowButtons2(String l1, int id1, float[] c1, boolean conf1,
                      String l2, int id2, float[] c2, boolean conf2) {
        float bw = (cw() - gap) * 0.5f, y = cur - btnH;
        actionButton(cx(), y, bw, btnH, l1, id1, c1[0], c1[1], c1[2], conf1);
        actionButton(cx() + bw + gap, y, bw, btnH, l2, id2, c2[0], c2[1], c2[2], conf2);
        cur = y - gap;
    }

    /** Rejilla de 2 columnas con nombres de DEV_SPAWN_NAMES. El id de cada tile es ID_ITEM + posicion en ids[]. */
    void flowGrid(int[] ids, float[] ac) {
        final float tw = (cw() - gap) * 0.5f;
        for (int i = 0; i < ids.length; i += 2) {
            float y = cur - itemH;
            for (int c = 0; c < 2 && i + c < ids.length; c++) {
                String name = g.DEV_SPAWN_NAMES[ids[i + c]];
                if (name.length() == 0) continue;
                if (y + itemH >= vpY && y <= vpY + vpH)
                    tile(cx() + c * (tw + gap), y, tw, itemH, name, ID_ITEM + i + c, ac);
            }
            cur = y - gap;
        }
    }

    void notice(String s) {
        setScrollMax(0f);
        cText(s, vpX, vpY, vpW, vpH, 1, 1.3f * u, 0.70f, 0.78f, 0.88f, 1f);
    }

    // ---------------------------------------------------------------------
    //  HUD principal
    // ---------------------------------------------------------------------
    public void drawDevHud() {
        final int w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        g.devMapSize = 0f;   // el mapa vive en la pestana "Mapa" (drawTabMapa)
        if (armedId >= 0 && System.currentTimeMillis() > armedUntil) armedId = -1;

        // ---- layout ----
        u = MathUtils.clamp(h / 1080f, 0.80f, 1.50f);
        pad = 14f * u; gap = 10f * u; btnH = 60f * u; itemH = 58f * u;
        hdrH = 60f * u; sideW = 210f * u; footH = 40f * u;
        tabH = h - 32f;
        final float panelW = Math.max(480f * u, Math.min(w - sideW - 40f, tabH - 20f * u));
        tabW = sideW + panelW;
        tabX = (w - tabW) * 0.5f;
        tabY = (h - tabH) * 0.5f;
        final float top = tabY + tabH;
        tabRowH = Math.min(72f * u, (tabH - hdrH) / 9f);
        vpX = tabX + sideW; vpW = panelW; vpY = tabY + footH; vpH = tabH - hdrH - footH;
        // campos antiguos (por compatibilidad con el resto del codigo)
        g.devSidebarX = tabX; g.devSidebarY = top; g.devSidebarW = sideW; g.devSidebarH = tabH; g.devSidebarRowH = tabRowH;
        g.devPanelX = vpX; g.devPanelY = top; g.devPanelW = panelW; g.devPanelH = tabH;
        hitN = 0;

        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        // ---- boton "Ocultar UI" (siempre visible) ----
        g.devHideBtnW = 150f * u; g.devHideBtnH = 48f * u;
        g.devHideBtnX = g.pauseX + g.pauseW + 16f;
        g.devHideBtnY = g.pauseY + (g.pauseH - g.devHideBtnH) * 0.5f;
        cRect(g.devHideBtnX, g.devHideBtnY, g.devHideBtnW, g.devHideBtnH, 0.10f, 0.12f, 0.18f, 0.88f);
        cFrame(g.devHideBtnX, g.devHideBtnY, g.devHideBtnW, g.devHideBtnH, 2f * u, 0.60f, 0.62f, 0.95f, 0.85f);
        cText("Ocultar UI", g.devHideBtnX, g.devHideBtnY, g.devHideBtnW, g.devHideBtnH, 1, 1.2f * u, 0.92f, 0.93f, 1f, 1f);

        if (!g.devTabletOpen) {
            cFlush(false);
            g.font.getData().setScale(1.1f);
            g.font.setColor(1f, 1f, 1f, 1f);
            return;
        }

        final float[] ac = TAB_COL[g.devTab];

        // ---- fondo, marco y barra lateral ----
        cRect(tabX - 6f * u, tabY - 6f * u, tabW + 12f * u, tabH + 12f * u, 0f, 0f, 0f, 0.38f);
        cRect(tabX, tabY, tabW, tabH, 0.045f, 0.06f, 0.085f, 0.97f);
        cRect(tabX, tabY, sideW, tabH, 0.07f, 0.09f, 0.125f, 0.99f);
        cRect(tabX + sideW - 1.5f * u, tabY, 1.5f * u, tabH - hdrH, 1f, 1f, 1f, 0.07f);
        for (int i = 0; i < 9; i++) {
            float ty = top - hdrH - (i + 1) * tabRowH;
            boolean act = (g.devTab == i), pr = isPressed(ID_TAB + i);
            float[] c = TAB_COL[i];
            float k = act ? 0.30f : (pr ? 0.18f : 0f);
            cRect(tabX + 4f * u, ty + 3f * u, sideW - 8f * u, tabRowH - 3f * u,
                  0.10f + c[0] * k, 0.13f + c[1] * k, 0.18f + c[2] * k, 0.98f);
            cRect(tabX + 4f * u, ty + 3f * u, (act ? 8f : 4f) * u, tabRowH - 3f * u, c[0], c[1], c[2], act ? 1f : 0.5f);
            cText(TAB_NAMES[i], tabX + 24f * u, ty + 3f * u, sideW - 32f * u, tabRowH - 3f * u, 0, 1.45f * u,
                  act ? 1f : 0.80f, act ? 1f : 0.86f, 1f, 1f);
            cHit(tabX, ty, sideW, tabRowH, ID_TAB + i, false);
        }
        // estado en vivo (solo lectura) en el espacio libre de la barra
        final float stTop = top - hdrH - 9f * tabRowH - gap;
        if (stTop - tabY > 96f * u) {
            float ly = stTop - 30f * u;
            cText("ESTADO", tabX + 20f * u, ly, sideW - 24f * u, 30f * u, 0, 1.0f * u, 0.55f, 0.65f, 0.75f, 0.9f);
            ly -= 30f * u;
            cText("FPS " + Gdx.graphics.getFramesPerSecond(), tabX + 20f * u, ly, sideW - 24f * u, 30f * u, 0, 1.2f * u, 0.85f, 0.92f, 1f, 1f);
            ly -= 30f * u;
            float hh = g.tod * 24f; int hI = (int) hh; int mI = (int) ((hh - hI) * 60f);
            cText(String.format(java.util.Locale.US, "Hora %02d:%02d", hI, mI), tabX + 20f * u, ly, sideW - 24f * u, 30f * u, 0, 1.2f * u, 0.85f, 0.92f, 1f, 1f);
            ly -= 30f * u;
            cText("Pos " + (int) g.playerPos.x + ", " + (int) g.playerPos.z, tabX + 20f * u, ly, sideW - 24f * u, 30f * u, 0, 1.2f * u, 0.85f, 0.92f, 1f, 1f);
        }
        cFlush(false);

        // ---- contenido de la pestana (con scissor) ----
        switch (g.devTab) {
            case 0: drawTabEntidades(); break;
            case 1: drawTabCuevas();    break;
            case 2: drawTabTiempo();    break;
            case 3: drawTabBuilds();    break;
            case 4: drawTabIA();        break;
            case 5: drawTabEventos();   break;
            case 6: drawTabDebug();     break;
            case 7: drawTabActions();   break;
            case 8: drawTabMapa();      break;
        }
        cFlush(true);

        // ---- cabecera, pie y barra de scroll (encima del contenido) ----
        cRect(tabX, top - hdrH, tabW, hdrH, 0.06f, 0.085f, 0.115f, 1f);
        cRect(tabX, top - hdrH, tabW, 3f * u, ac[0], ac[1], ac[2], 0.9f);
        cText("TABLETA DEV", tabX + 20f * u, top - hdrH, sideW - 20f * u, hdrH, 0, 1.3f * u, 0.55f, 0.95f, 0.65f, 1f);
        cText(TAB_NAMES[g.devTab], vpX + pad, top - hdrH, vpW - hdrH - 2f * pad, hdrH, 0, 1.7f * u, 1f, 1f, 1f, 1f);
        // boton cerrar (X grande, siempre visible arriba a la derecha)
        final float cs = hdrH, cxb = tabX + tabW - cs, cyb = top - cs;
        final boolean prc = isPressed(ID_CLOSE);
        cRect(cxb, cyb, cs, cs, prc ? 0.95f : 0.72f, prc ? 0.30f : 0.16f, prc ? 0.30f : 0.16f, 1f);
        final float mm = cs * 0.30f;
        cLine(cxb + mm, cyb + mm, cxb + cs - mm, cyb + cs - mm, 5f * u, 1f, 1f, 1f, 1f);
        cLine(cxb + mm, cyb + cs - mm, cxb + cs - mm, cyb + mm, 5f * u, 1f, 1f, 1f, 1f);
        cHit(cxb - 8f * u, cyb, cs + 8f * u, cs, ID_CLOSE, false);

        cRect(vpX, tabY, vpW, footH, 0.06f, 0.085f, 0.115f, 1f);
        cRect(vpX, tabY + footH - 1.5f * u, vpW, 1.5f * u, 1f, 1f, 1f, 0.08f);
        final boolean toast = g.msgT > 0f && g.msg != null && g.msg.length() > 0;
        cText(toast ? g.msg : TAB_TIPS[g.devTab], vpX + pad, tabY, vpW - 2f * pad, footH, 0, 1.1f * u,
              toast ? 0.65f : 0.62f, toast ? 1f : 0.72f, toast ? 0.75f : 0.80f, 1f);

        final float smax = g.devScrollMax[g.devTab];
        if (smax > 1f) {
            float tx = vpX + vpW - 9f * u, tw = 5f * u;
            float th = Math.max(40f * u, vpH * vpH / (vpH + smax));
            float frac = MathUtils.clamp(g.devScroll[g.devTab] / smax, 0f, 1f);
            cRect(tx, vpY, tw, vpH, 1f, 1f, 1f, 0.06f);
            cRect(tx, vpY + vpH - th - frac * (vpH - th), tw, th, ac[0], ac[1], ac[2], 0.75f);
        }
        cFlush(false);

        g.font.getData().setScale(1.1f);
        g.font.setColor(1f, 1f, 1f, 1f);
    }

    // ---------------------------------------------------------------------
    //  pestanas
    // ---------------------------------------------------------------------
    public void drawTabEntidades() {
        beginFlow();
        flowGrid(g.DEV_ENT_IDS, TAB_COL[0]);
        endFlow();
    }

    public void drawTabCuevas() {
        if (g.world == null) { notice("Mundo no cargado."); return; }
        final int total = g.world.caveCount();
        if (total <= 0) { notice("No hay cuevas en este mundo."); return; }
        final float[] ac = TAB_COL[1];
        final float step = itemH + 8f * u;
        setScrollMax(2f * pad + total * step - vpH);
        final float top = vpY + vpH - pad + g.devScrollY();
        for (int i = 0; i < total; i++) {
            float y = top - (i + 1) * step + 8f * u;
            if (y + itemH < vpY || y > vpY + vpH) continue;
            float[] info = g.world.caveInfo(i);
            if (info == null) continue;
            float dx = World.wrapD(info[0] - g.playerPos.x), dz = World.wrapD(info[2] - g.playerPos.z);
            int dist = (int) Math.sqrt(dx * dx + dz * dz);
            String tipo = info[3] > 0.5f ? "Pozo" : "Cueva";
            confirmRow(cx(), y, cw(), itemH, tipo + " " + i + "   (" + (int) info[0] + ", " + (int) info[2] + ")",
                       dist + " m", ID_ITEM + i, ac, false);
        }
    }

    public void drawTabTiempo() {
        final float[] ac = TAB_COL[2];
        beginFlow();

        float secY = cur - 36f * u;
        flowSection("Hora del dia", ac);
        float hh = g.tod * 24f; int hI = (int) hh; int mI = (int) ((hh - hI) * 60f);
        cText(String.format(java.util.Locale.US, "%02d:%02d", hI, mI), cx(), secY, cw(), 36f * u, 2, 1.6f * u, 1f, 0.92f, 0.60f, 1f);

        final float[] PRESET_T = {0.50f, 0.00f, 0.75f, 0.25f};
        int near = -1;
        for (int i = 0; i < 4; i++) {
            float d = Math.abs(g.tod - PRESET_T[i]);
            if (Math.min(d, 1f - d) < 0.02f) near = i;
        }
        flowSegmented(new String[]{"Dia", "Noche", "Atardecer", "Amanecer"}, near, ID_PRESET, ac);

        // barra de hora (degradado dia/noche)
        {
            float th = 36f * u, y = cur - btnH, ty = y + (btnH - th) * 0.5f;
            g.devTiempoBarX = cx(); g.devTiempoBarY = ty; g.devTiempoBarW = cw(); g.devTiempoBarH = th;
            final int BANDS = 24;
            float bw = cw() / BANDS;
            for (int i = 0; i < BANDS; i++) {
                float t = i / (float) BANDS, cr, cg, cb;
                if (t < 0.15f)      { cr = 0.05f; cg = 0.05f; cb = 0.14f; }
                else if (t < 0.28f) { float k = (t - 0.15f) / 0.13f; cr = 0.05f + 0.80f * k; cg = 0.05f + 0.35f * k; cb = 0.14f + 0.16f * k; }
                else if (t < 0.72f) { cr = 0.40f; cg = 0.62f; cb = 0.95f; }
                else if (t < 0.85f) { float k = (t - 0.72f) / 0.13f; cr = 0.40f + 0.55f * k; cg = 0.62f - 0.27f * k; cb = 0.95f - 0.75f * k; }
                else                { cr = 0.05f; cg = 0.05f; cb = 0.14f; }
                cRect(cx() + i * bw, ty, bw + 1f, th, cr, cg, cb, 0.97f);
            }
            cFrame(cx(), ty, cw(), th, 2f * u, 1f, 1f, 1f, 0.18f);
            float tx = cx() + g.tod * cw();
            cRect(tx - 6f * u, ty - 9f * u, 12f * u, th + 18f * u, 0.04f, 0.05f, 0.08f, 1f);
            cRect(tx - 3.5f * u, ty - 7f * u, 7f * u, th + 14f * u, 1f, 1f, 1f, 1f);
            cHit(cx(), y, cw(), btnH, ID_SLD_TIME, true);
            cur = y - gap;
        }

        flowSection("Lluvia", ac);
        flowSegmented(new String[]{"Natural", "Seco", "Lluvia"}, g.devLluviaMode, ID_RAIN, ac);

        flowSection("Viento", ac);
        flowSegmented(new String[]{"Off", "N", "S", "E", "O"}, g.devVientoOn ? g.devVientoDir + 1 : 0, ID_WIND, ac);
        {
            float th = 36f * u, y = cur - btnH, ty = y + (btnH - th) * 0.5f;
            float dim = g.devVientoOn ? 1f : 0.45f;
            g.devVientoBarX = cx(); g.devVientoBarY = ty; g.devVientoBarW = cw(); g.devVientoBarH = th;
            cRect(cx(), ty, cw(), th, 0.12f, 0.16f, 0.23f, 0.97f);
            cRect(cx(), ty, cw() * g.devVientoIntensity, th, 0.40f * dim, 0.85f * dim, 0.55f * dim, 0.97f);
            cFrame(cx(), ty, cw(), th, 2f * u, 1f, 1f, 1f, 0.18f);
            float tx = cx() + g.devVientoIntensity * cw();
            cRect(tx - 6f * u, ty - 9f * u, 12f * u, th + 18f * u, 0.04f, 0.05f, 0.08f, 1f);
            cRect(tx - 3.5f * u, ty - 7f * u, 7f * u, th + 14f * u, 1f, 1f, 1f, 1f);
            cText(g.devVientoOn ? "Intensidad " + (int) (g.devVientoIntensity * 100f) + "%" : "Viento apagado - elige una direccion",
                  cx() + 12f * u, ty, cw() - 24f * u, th, 0, 1.15f * u, 1f, 1f, 1f, 1f);
            cHit(cx(), y, cw(), btnH, ID_SLD_WIND, true);
            cur = y - gap;
        }

        flowSection("Vision", ac);
        flowToggle("Vision nocturna", g.devNightVision, ID_NIGHT, ac);
        endFlow();
    }

    public void drawTabBuilds() {
        final float[] ac = TAB_COL[3];
        beginFlow();
        flowSection("Pruebas rapidas", ac);
        flowButtons2("Capsula con crater", ID_CAP, new float[]{0.14f, 0.30f, 0.40f}, true,
                     "Destello visual",    ID_BOOM, new float[]{0.30f, 0.20f, 0.10f}, false);
        flowSection("Construcciones", ac);
        flowGrid(g.DEV_BUILD_IDS, ac);
        endFlow();
    }

    public void drawTabIA() {
        final float[] ac = TAB_COL[4];
        beginFlow();
        flowSection("Simulacion", ac);
        flowToggle("Pausar IA", g.devAiPaused, ID_AIPAUSE, ac);
        flowSection("Territorios (se ven en la pestana Mapa)", ac);
        flowSegmented(new String[]{"Off", "Ciervos", "Lobos", "Tribus"}, g.devTerritoryMode, ID_TERR, ac);
        endFlow();
    }

    public void drawTabEventos() {
        final float[] ac = TAB_COL[5];
        beginFlow();
        flowSection("Efectos", ac);
        flowButtons2("Disparar destello", ID_BOOM, new float[]{0.30f, 0.14f, 0.10f}, false,
                     "Capsula con crater", ID_CAP, new float[]{0.14f, 0.24f, 0.30f}, true);
        flowSection("Clima", ac);
        flowSegmented(new String[]{"Natural", "Seco", "Lluvia"}, g.devLluviaMode, ID_RAIN, ac);
        endFlow();
    }

    public void drawTabActions() {
        final float[] ac = TAB_COL[7];
        final float[][] GC = { {0.45f, 0.90f, 0.45f}, {0.85f, 0.55f, 0.30f}, {0.95f, 0.35f, 0.55f} };
        final String[] GN = { "Talar", "Romper", "Matar" };
        final float step = itemH + 8f * u;
        beginFlow();
        // aviso
        {
            float h = 44f * u, y = cur - h;
            cRect(cx(), y, cw(), h, 0.30f, 0.10f, 0.08f, 0.95f);
            cRect(cx(), y, 6f * u, h, 0.95f, 0.40f, 0.30f, 1f);
            cText("Afectan a TODO el mundo y no se pueden deshacer", cx() + 18f * u, y, cw() - 24f * u, h, 0, 1.15f * u, 1f, 0.85f, 0.75f, 1f);
            cur = y - gap;
        }
        for (int gi = 0; gi < 3; gi++) {
            flowSection(GN[gi], GC[gi]);
            int from = gi == 0 ? 0 : (gi == 1 ? 5 : 10);
            int to = gi == 0 ? 4 : (gi == 1 ? 9 : g.DEV_ACTIONS.length - 1);
            for (int i = from; i <= to; i++) {
                float y = cur - itemH;
                if (y + itemH >= vpY && y <= vpY + vpH) {
                    boolean master = (i == 0 || i == 5 || i == 10);
                    confirmRow(cx(), y, cw(), itemH, g.DEV_ACTIONS[i], master ? "TODO" : null, ID_ITEM + i, GC[gi], master);
                }
                cur = y - 8f * u;
            }
            cur -= gap * 0.5f;
        }
        endFlow();
    }

    public void drawTabDebug() {
        String[] lineas = devDebugString().split("\n");
        final float rh = 38f * u;
        setScrollMax(2f * pad + lineas.length * rh - vpH);
        final float top = vpY + vpH - pad + g.devScrollY();
        final float[] ac = TAB_COL[6];
        for (int i = 0; i < lineas.length; i++) {
            float y = top - (i + 1) * rh;
            if (y + rh < vpY || y > vpY + vpH) continue;
            String ln = lineas[i];
            if (ln.length() == 0) continue;
            if (ln.startsWith("---")) {
                cText(ln.replace("-", "").trim().toUpperCase(java.util.Locale.US), cx(), y, cw(), rh, 0, 1.05f * u, ac[0], ac[1], ac[2], 0.95f);
                cRect(cx(), y + 3f * u, cw(), 2f * u, ac[0], ac[1], ac[2], 0.22f);
                continue;
            }
            if ((i & 1) == 0) cRect(cx(), y, cw(), rh - 2f * u, 0.10f, 0.13f, 0.18f, 0.9f);
            int k = ln.indexOf(": ");
            if (k > 0 && k < 28) {
                String key = ln.substring(0, k), val = ln.substring(k + 2);
                float vr = 0.92f, vg = 0.97f, vb = 1f;
                if (key.equals("FPS")) {
                    int f = Gdx.graphics.getFramesPerSecond();
                    if (f >= 50)      { vr = 0.45f; vg = 1f;    vb = 0.55f; }
                    else if (f >= 30) { vr = 1f;    vg = 0.85f; vb = 0.35f; }
                    else              { vr = 1f;    vg = 0.40f; vb = 0.35f; }
                }
                cText(key, cx() + 12f * u, y, cw() * 0.40f, rh, 0, 1.15f * u, 0.60f, 0.72f, 0.84f, 1f);
                cText(val, cx() + cw() * 0.38f, y, cw() * 0.62f - 12f * u, rh, 0, 1.15f * u, vr, vg, vb, 1f);
            } else {
                cText(ln, cx() + 12f * u, y, cw() - 24f * u, rh, 0, 1.15f * u, 0.92f, 0.97f, 1f, 1f);
            }
        }
    }

    public void drawTabMapa() {
        setScrollMax(0f);
        final float[] ac = TAB_COL[8];
        final float ctlH = 2f * btnH + 2f * gap;
        final int ms = (int) Math.max(120f, Math.min(cw(), vpH - 2f * pad - ctlH));
        final float mx = vpX + (vpW - ms) * 0.5f;
        final float my = vpY + vpH - pad - ms;
        g.devMapX = mx; g.devMapY = my; g.devMapSize = ms;

        // minimapa (dibujo directo, queda debajo de los widgets)
        Gdx.gl.glEnable(GL20.GL_BLEND);
        g.shapes.setProjectionMatrix(g.uiMatrix);
        g.shapes.begin(ShapeRenderer.ShapeType.Filled);
        drawMiniMapShapes(mx, my, ms);
        g.shapes.end();
        cHit(mx, my, ms, ms, ID_MAP, true);

        // marcador de destino
        if (mapSelOn) {
            float px = mx + mapSelU * ms, py = my + mapSelV * ms;
            cLine(px - 20f * u, py, px + 20f * u, py, 3f * u, 1f, 1f, 1f, 0.95f);
            cLine(px, py - 20f * u, px, py + 20f * u, 3f * u, 1f, 1f, 1f, 0.95f);
            cDisc(px, py, 9f * u, 1f, 1f, 1f, 0.95f);
            cDisc(px, py, 5.5f * u, 0.95f, 0.30f, 0.20f, 1f);
        }

        // boton de teletransporte (solo activo con destino marcado)
        final float tpY = my - gap - btnH;
        if (mapSelOn) {
            actionButton(cx(), tpY, cw(), btnH,
                         "Teletransportar a " + (int) (mapSelU * World.WORLD_XZ) + ", " + (int) (mapSelV * World.WORLD_XZ),
                         ID_TP, 0.12f, 0.36f, 0.30f, false);
        } else {
            cRect(cx(), tpY, cw(), btnH, 0.10f, 0.12f, 0.16f, 0.95f);
            cText("Toca el mapa para elegir destino", cx(), tpY, cw(), btnH, 1, 1.25f * u, 0.55f, 0.62f, 0.72f, 1f);
        }

        // territorios
        cur = tpY - gap;
        flowSegmented(new String[]{"Sin territorio", "Ciervos", "Lobos", "Tribus"}, g.devTerritoryMode, ID_TERR, ac);
    }

    // ---------------------------------------------------------------------
    //  interaccion (la llama GameLogics desde el InputProcessor)
    // ---------------------------------------------------------------------
    public boolean devInsideTablet(float x, float y) {
        return x >= tabX && x <= tabX + tabW && y >= tabY && y <= tabY + tabH;
    }

    /** El boton redondo de la tableta solo cuenta si el panel abierto no lo tapa. */
    public boolean tabletBtnActive() {
        if (!g.devTabletOpen) return true;
        final float cxb = g.tabletBtnCx, cyb = g.tabletBtnCy, r = g.tabletBtnR;
        return cxb + r < tabX || cxb - r > tabX + tabW || cyb + r < tabY || cyb - r > tabY + tabH;
    }

    public void devToggleTablet() {
        if (g.devTabletOpen) devCloseTablet();
        else g.devTabletOpen = true;
    }

    public void devCloseTablet() {
        g.devTabletOpen = false;
        pressPtr = -1; pressId = -1; mapDragPtr = -1;
        armedId = -1;
        g.devScrollPtr = -1; g.devScrollMoved = false;
        g.devTiempoDrag = -1; g.devVientoDrag = -1;
    }

    /** Toque nuevo dentro de la tableta. Devuelve true si lo consume (todo lo que cae dentro). */
    public boolean devTouchDown(float x, float y, int p) {
        if (!devInsideTablet(x, y)) return false;
        g.devScrollPtr = -1; g.devScrollMoved = false;
        g.devTiempoDrag = -1; g.devVientoDrag = -1;
        mapDragPtr = -1;
        final int id = hitAt(x, y);
        // controles de arrastre: actuan nada mas tocar y siguen al dedo
        if (id == ID_SLD_TIME) {
            g.tod = MathUtils.clamp((x - g.devTiempoBarX) / g.devTiempoBarW, 0f, 1f);
            g.devTiempoDrag = p;
            return true;
        }
        if (id == ID_SLD_WIND) {
            g.devVientoIntensity = MathUtils.clamp((x - g.devVientoBarX) / g.devVientoBarW, 0f, 1f);
            g.devVientoDrag = p;
            return true;
        }
        if (id == ID_MAP) {
            devMapSet(x, y);
            mapDragPtr = p;
            return true;
        }
        // resto de widgets: se activan al SOLTAR sobre el mismo widget
        pressPtr = p; pressId = id;   // el ultimo toque manda (evita punteros "pegados")
        // la zona de contenido captura el dedo para el scroll
        if (x >= vpX && x <= vpX + vpW && y >= vpY && y <= vpY + vpH) {
            g.devScrollPtr = p;
            g.devScrollStartY = y;
            g.devScrollStartOff = g.devScroll[g.devTab];
        }
        return true;
    }

    public void devMapSet(float x, float y) {
        if (g.devMapSize <= 0f) return;
        mapSelU = MathUtils.clamp((x - g.devMapX) / g.devMapSize, 0f, 1f);
        mapSelV = MathUtils.clamp((y - g.devMapY) / g.devMapSize, 0f, 1f);
        mapSelOn = true;
    }

    /** Se soltó el dedo que pulsaba un widget. Solo activa si sigue encima y no hubo scroll. */
    public void devPressUp(float x, float y) {
        final int id = pressId;
        pressPtr = -1;
        pressId = -1;
        if (id < 0 || g.devScrollMoved) return;
        if (hitAt(x, y) != id) return;   // solto fuera: cancelado
        devActivate(id);
    }

    void devSetTab(int t) {
        if (t < 0 || t > 8) return;
        g.devTab = t;
        armedId = -1;
    }

    void devActivate(int id) {
        if (id == ID_CLOSE) { devCloseTablet(); return; }
        if (id >= ID_TAB && id < ID_TAB + 9) { devSetTab(id - ID_TAB); return; }
        // cualquier otra accion cancela una confirmacion pendiente de otro widget
        if (armedId >= 0 && armedId != id) armedId = -1;

        if (id >= ID_ITEM) { devListActivate(id - ID_ITEM); return; }

        if (id >= ID_PRESET && id < ID_PRESET + 4) {
            switch (id - ID_PRESET) {
                case 0: g.tod = 0.50f; break;
                case 1: g.tod = 0.00f; break;
                case 2: g.tod = 0.75f; break;
                case 3: g.tod = 0.25f; break;
            }
            return;
        }
        if (id >= ID_RAIN && id < ID_RAIN + 3) { g.devLluviaMode = id - ID_RAIN; return; }
        if (id >= ID_WIND && id < ID_WIND + 5) {
            int k = id - ID_WIND;
            if (k == 0) g.devVientoOn = false;
            else { g.devVientoOn = true; g.devVientoDir = k - 1; }
            return;
        }
        if (id == ID_NIGHT) { g.devNightVision = !g.devNightVision; return; }
        if (id == ID_BOOM) { g.destellos.trigger(g.playerPos.x, g.playerPos.z); g.say("Destello lanzado"); return; }
        if (id == ID_CAP) { if (confirm(id)) testSpawnCapsulaSuministro(); return; }
        if (id == ID_AIPAUSE) {
            g.devAiPaused = !g.devAiPaused;
            g.say(g.devAiPaused ? "IA pausada" : "IA corriendo");
            return;
        }
        if (id >= ID_TERR && id < ID_TERR + 4) {
            g.devTerritoryMode = id - ID_TERR;
            say(g.devTerritoryMode == 0 ? "Territorios: off"
              : g.devTerritoryMode == 1 ? "Territorios: ciervos"
              : g.devTerritoryMode == 2 ? "Territorios: lobos" : "Territorios: tribus");
            return;
        }
        if (id == ID_TP) {
            if (!mapSelOn) return;
            final float wx = mapSelU * World.WORLD_XZ, wz = mapSelV * World.WORLD_XZ;
            mapSelOn = false;
            teleportDevTo(wx, wz);
        }
    }

    /** Accion de un elemento de lista (idx = posicion dentro de la lista de la pestana activa). */
    void devListActivate(int idx) {
        switch (g.devTab) {
            case 0: {   // entidades: 1 toque
                final int[] IDS = g.DEV_ENT_IDS;
                if (idx < 0 || idx >= IDS.length) return;
                if (g.DEV_SPAWN_NAMES[IDS[idx]].length() == 0) return;
                spawnDevEntity(IDS[idx]);
                return;
            }
            case 1: {   // cuevas: teletransporte -> 2 toques
                if (g.world == null || idx < 0 || idx >= g.world.caveCount()) return;
                if (!confirm(ID_ITEM + idx)) return;
                float[] info = g.world.caveInfo(idx);
                if (info != null) teleportDevToCave(info);
                return;
            }
            case 3: {   // builds: 1 toque
                final int[] B = g.DEV_BUILD_IDS;
                if (idx < 0 || idx >= B.length) return;
                spawnDevEntity(B[idx]);
                return;
            }
            case 7: {   // acciones masivas -> 2 toques
                if (idx < 0 || idx >= g.DEV_ACTIONS.length) return;
                if (!confirm(ID_ITEM + idx)) return;
                devActionsExecute(idx);
                return;
            }
        }
    }


    /** Dibuja el minimapa con las shapes YA iniciadas (begin() hecho por quien llama). */
    void drawMiniMapShapes(float mx, float my, int ms) {
        g.shapes.setColor(0.03f, 0.04f, 0.06f, 0.85f);
        g.shapes.rect(mx - 6f, my - 6f, ms + 12f, ms + 12f);
        g.shapes.setColor(0.35f, 0.85f, 0.45f, 0.9f);
        g.shapes.rect(mx - 2f, my - 2f, ms + 4f, 2f);
        g.shapes.rect(mx - 2f, my + ms, ms + 4f, 2f);
        g.shapes.rect(mx - 2f, my - 2f, 2f, ms + 4f);
        g.shapes.rect(mx + ms, my - 2f, 2f, ms + 4f);
        if (g.devTerritoryMode == 3 && g.worldAI != null) {
            float[] tb3 = g.worldAI.herdNativoPub;
            int cap3 = Math.min(g.worldAI.herdNativoCountPub, tb3.length / 5);
            float W3 = World.WORLD_XZ;
            for (int i = 0; i < cap3; i++) {
                float sxp = mx + tb3[i * 5] / W3 * ms, szp = my + tb3[i * 5 + 1] / W3 * ms, srp = tb3[i * 5 + 2] / W3 * ms;
                g.shapes.setColor(1.00f, 0.85f, 0.15f, 0.16f); g.shapes.circle(sxp, szp, srp);
                g.shapes.setColor(1.00f, 0.85f, 0.15f, 0.80f); g.shapes.circle(sxp, szp, srp + 0.6f);
            }
        }
        if (g.devTerritoryMode > 0 && g.devTerritoryMode < 3 && g.worldAI != null) {
            float[] hb = (g.devTerritoryMode == 1) ? g.worldAI.herdDeerPub : g.worldAI.herdWolfPub;
            int nH = (g.devTerritoryMode == 1) ? g.worldAI.herdDeerCountPub : g.worldAI.herdWolfCountPub;
            float W = World.WORLD_XZ;
            int cap = Math.min(nH, hb.length / 3);
            for (int i = 0; i < cap; i++) {
                float hx = hb[i * 3], hz = hb[i * 3 + 1], hr = hb[i * 3 + 2];
                float sxp = mx + hx / W * ms, szp = my + hz / W * ms, srp = hr / W * ms;
                if (g.devTerritoryMode == 1) {
                    g.shapes.setColor(0.30f, 0.90f, 0.35f, 0.18f); g.shapes.circle(sxp, szp, srp);
                    g.shapes.setColor(0.30f, 0.90f, 0.35f, 0.75f); g.shapes.circle(sxp, szp, srp + 0.6f);
                } else {
                    g.shapes.setColor(0.95f, 0.25f, 0.20f, 0.18f); g.shapes.circle(sxp, szp, srp);
                    g.shapes.setColor(0.95f, 0.25f, 0.20f, 0.75f); g.shapes.circle(sxp, szp, srp + 0.6f);
                }
            }
        }
        g.shapes.setColor(0.12f, 0.22f, 0.16f, 0.55f);
        for (int i = 1; i < 8; i++) {
            float gx = mx + ms * i / 8f, gy = my + ms * i / 8f;
            g.shapes.rect(gx, my, 1f, ms);
            g.shapes.rect(mx, gy, ms, 1f);
        }
        if (g.devCaveCount < 0 && g.world != null) g.devCaveCount = g.world.copyCaveXZ(g.devCaveBuf);
        if (g.devCaveCount > 0) {
            g.shapes.setColor(0.20f, 1.00f, 1.00f, 1f);
            for (int i = 0; i < g.devCaveCount; i++) {
                float dx = g.devCaveBuf[i * 2] / World.WORLD_XZ * ms;
                float dz = g.devCaveBuf[i * 2 + 1] / World.WORLD_XZ * ms;
                g.shapes.rect(mx + dx - 2f, my + dz - 2f, 4f, 4f);
            }
        }
        float W = World.WORLD_XZ;
        if (g.worldAI != null && (g.devDeerTick++ % g.DEV_DEER_CACHE_FRAMES) == 0) {
            g.devDeerCount = g.worldAI.copyDeerXZ(g.devDeerBuf);
        }
        if (g.devDeerCount > 0) {
            int n = Math.min(g.devDeerCount, g.DEV_DEER_DRAW_CAP);
            g.shapes.setColor(1f, 0.18f, 0.12f, 1f);
            for (int i = 0; i < n; i++) {
                float dx = g.devDeerBuf[i * 2] / W * ms;
                float dz = g.devDeerBuf[i * 2 + 1] / W * ms;
                g.shapes.rect(mx + dx - 1.5f, my + dz - 1.5f, 3f, 3f);
            }
        }
        
        if (g.worldAI != null && (g.devMedusaTick++ % g.DEV_DEER_CACHE_FRAMES) == 0) {
            g.devMedusaCount = g.worldAI.copyMedusaXZ(g.devMedusaBuf);
            g.devLoboCount = g.worldAI.copyLoboXZ(g.devLoboBuf);
            g.devNativoCount = g.worldAI.copyNativoXZ(g.devNativoBuf);
            g.devSlimeCount = g.worldAI.copySlimeXZ(g.devSlimeBuf);
            g.devTortugaCount = g.worldAI.copyTortugaXZ(g.devTortugaBuf);
            
            int nc = Math.min(g.capsulasSum.list.size(), g.devCapsulaBuf.length / 2);
            for (int i = 0; i < nc; i++) {
                CapsulasSuministro.C c = g.capsulasSum.list.get(i);
                g.devCapsulaBuf[i * 2]     = c.x;
                g.devCapsulaBuf[i * 2 + 1] = c.z;
            }
            g.devCapsulaCount = nc;
        }
        if (g.devMedusaCount > 0) {
            int n = Math.min(g.devMedusaCount, g.devMedusaBuf.length / 3);
            for (int i = 0; i < n; i++) {
                boolean gig = g.devMedusaBuf[i * 3 + 2] > 0.5f;
                float dx = g.devMedusaBuf[i * 3] / W * ms;
                float dz = g.devMedusaBuf[i * 3 + 1] / W * ms;
                if (gig) {
                    g.shapes.setColor(0.85f, 0.35f, 1.00f, 1f);
                    g.shapes.rect(mx + dx - 3f, my + dz - 3f, 6f, 6f);
                } else {
                    g.shapes.setColor(0.70f, 0.45f, 1.00f, 1f);
                    g.shapes.rect(mx + dx - 1.5f, my + dz - 1.5f, 3f, 3f);
                }
            }
        }
        
        if (g.devSlimeCount > 0) {
            int n = Math.min(g.devSlimeCount, g.devSlimeBuf.length / 3);
            for (int i = 0; i < n; i++) {
                boolean gig = g.devSlimeBuf[i * 3 + 2] > 0.5f;
                float dx = g.devSlimeBuf[i * 3] / W * ms;
                float dz = g.devSlimeBuf[i * 3 + 1] / W * ms;
                if (gig) {
                    g.shapes.setColor(0.35f, 1.00f, 0.40f, 1f);
                    g.shapes.rect(mx + dx - 3f, my + dz - 3f, 6f, 6f);
                } else {
                    g.shapes.setColor(0.30f, 0.75f, 0.40f, 1f);
                    g.shapes.rect(mx + dx - 1.5f, my + dz - 1.5f, 3f, 3f);
                }
            }
        }
        
        if (g.devTortugaCount > 0) {
            int n = Math.min(g.devTortugaCount, g.devTortugaBuf.length / 2);
            g.shapes.setColor(0.55f, 0.65f, 0.30f, 1f);
            for (int i = 0; i < n; i++) {
                float dx = g.devTortugaBuf[i * 2] / W * ms;
                float dz = g.devTortugaBuf[i * 2 + 1] / W * ms;
                g.shapes.rect(mx + dx - 1.5f, my + dz - 1.5f, 3f, 3f);
            }
        }
        
        if (g.devLoboCount > 0) {
            int n = Math.min(g.devLoboCount, g.devLoboBuf.length / 2);
            g.shapes.setColor(0.95f, 0.95f, 0.95f, 1f);
            for (int i = 0; i < n; i++) {
                float dx = g.devLoboBuf[i * 2] / W * ms;
                float dz = g.devLoboBuf[i * 2 + 1] / W * ms;
                g.shapes.rect(mx + dx - 1.5f, my + dz - 1.5f, 3f, 3f);
            }
        }
        
        if (g.worldAI != null) {
            float[] sb = g.worldAI.structPub;
            int ns = Math.min(g.worldAI.structCountPub, sb.length / 4);
            for (int i = 0; i < ns; i++) {
                boolean hut = sb[i * 4 + 2] < 0.5f, done = sb[i * 4 + 3] > 0.5f;
                if (hut) g.shapes.setColor(0.80f, 0.50f, 0.20f, done ? 1f : 0.55f);
                else g.shapes.setColor(1.00f, 0.35f, 0.10f, done ? 1f : 0.55f);
                float dx = sb[i * 4] / W * ms, dz = sb[i * 4 + 1] / W * ms;
                g.shapes.rect(mx + dx - 2f, my + dz - 2f, 4f, 4f);
            }
        }
        if (g.devNativoCount > 0) {
            int n = Math.min(g.devNativoCount, g.devNativoBuf.length / 2);
            g.shapes.setColor(1.00f, 0.90f, 0.10f, 1f);
            for (int i = 0; i < n; i++) {
                float dx = g.devNativoBuf[i * 2] / W * ms;
                float dz = g.devNativoBuf[i * 2 + 1] / W * ms;
                g.shapes.rect(mx + dx - 1.5f, my + dz - 1.5f, 3f, 3f);
            }
        }
        if (g.devCapsulaCount > 0) {
            int n = Math.min(g.devCapsulaCount, g.devCapsulaBuf.length / 2);
            g.shapes.setColor(1.00f, 0.55f, 0.15f, 1f);
            for (int i = 0; i < n; i++) {
                float dx = g.devCapsulaBuf[i * 2] / W * ms;
                float dz = g.devCapsulaBuf[i * 2 + 1] / W * ms;
                g.shapes.rect(mx + dx - 2f, my + dz - 2f, 4f, 4f);
            }
        }
        g.shapes.setColor(0.20f, 1f, 0.30f, 1f);
        g.shapes.circle(mx + g.playerPos.x / W * ms, my + g.playerPos.z / W * ms, 4.0f);
    }

    public void devActionsExecute(int idx) {
        switch (idx) {
            case 0: devFellAllTrees(-1); return;
            case 1: devFellAllTrees(World.SP_OAK); return;
            case 2: devFellAllTrees(World.SP_PINE); return;
            case 3: devFellAllTrees(World.SP_BIRCH); return;
            case 4: devFellAllTrees(World.SP_WILLOW); return;
            case 5: devBreakAllProps(-1); return;
            case 6: devBreakAllProps(World.PROP_BUSH); return;
            case 7: devBreakAllProps(World.PROP_ROCK); return;
            case 8: devBreakAllProps(World.PROP_VEG); return;
            case 9: devBreakAllProps(World.PROP_MUSH); return;
            case 10: devKillAllEntities(-1); return;
            case 11: devKillAllEntities(0); return;
            case 12: devKillAllEntities(1); return;
            case 13: devKillAllEntities(2); return;
            case 14: devKillAllEntities(3); return;
            case 15: devKillAllEntities(4); return;
            case 16: devKillAllEntities(5); return;
        }
    }

    public void devFellAllTrees(int speciesFilter) {
        if (g.world == null) return;
        final int species = speciesFilter;
        final float now = (float) g.playTime;
        final World w = g.world;
        say("TALANDO MUNDO ENTERO" + (species < 0 ? "" : " (especie)") + "... puede tardar");
        g.worker.submit(new GameLogics.PrioRunnable(0, () -> {
            final java.util.ArrayList<World.TreeHit> hits = new java.util.ArrayList<>();
            final int n = w.fellAllTreesWorld(species, now, hits);
            Gdx.app.postRunnable(() -> {
                for (World.TreeHit t : hits) {
                    float dx = World.wrapD(t.x - g.playerPos.x), dz = World.wrapD(t.z - g.playerPos.z);
                    float l = (float) Math.sqrt(dx * dx + dz * dz);
                    if (l < 1e-3f) { dx = 0f; dz = 1f; l = 1f; }
                    dx /= l; dz /= l;
                    ArrayList<Logs.Log> lg = g.spawnLogs(t, dx, dz);
                    for (Logs.Log lo : lg) lo.delay = 0f;   
                }
                g.rebuildAllLoaded();
                say("TALADOS " + n + " arboles del mundo");
            });
        }));
    }

    public void devBreakAllProps(int typeFilter) {
        if (g.world == null) return;
        final int t = typeFilter;
        final float now = (float) g.playTime;
        final World w = g.world;
        say("ROMPIENDO PROPS DEL MUNDO ENTERO... puede tardar");
        g.worker.submit(new GameLogics.PrioRunnable(0, () -> {
            final int n = w.breakAllPropsWorld(t, now);
            Gdx.app.postRunnable(() -> {
                g.rebuildAllLoaded();
                say("ROTAS " + n + " props del mundo");
            });
        }));
    }

    public void devKillAllEntities(int filter) {
        int n = 0;
        if (filter < 0 || filter == 0) { n += g.deer.list.size(); g.deer.list.clear(); }
        if (filter < 0 || filter == 1) { n += g.lobos.list.size(); g.lobos.list.clear(); }
        if (filter < 0 || filter == 2) { n += g.slimes.list.size(); g.slimes.list.clear(); }
        if (filter < 0 || filter == 3) { n += g.critters.list.size(); g.critters.list.clear(); }
        if (filter < 0 || filter == 4) { n += g.frogs.list.size(); g.frogs.list.clear(); }
        if (filter < 0 || filter == 5) { n += g.tortugas.list.size(); g.tortugas.list.clear(); }
        if (g.worldAI != null) {
            int spec = -1;
            if (filter == 0) spec = WorldAI.SP_DEER;
            else if (filter == 1) spec = WorldAI.SP_WOLF;
            if (filter < 0 || filter == 0 || filter == 1) g.worldAI.killAllSpecies(spec);
        }
        g.activeDeer.clear();
        g.activeLobos.clear();
        if (filter < 0) { g.activeNativos.clear(); g.nativos.list.clear(); }
        g.activeSlimes.clear();
        g.activeTortugas.clear();
        say("MUERTAS " + n + " entidades del mundo");
    }

    public String devDebugString() {
        g.devDebugSb.setLength(0);
        g.devDebugSb.append("Pos: ").append((int)g.playerPos.x).append(", ").append((int)g.playerPos.y).append(", ").append((int)g.playerPos.z).append('\n');
        g.devDebugSb.append("Hora: ").append((int)(g.tod * 24f)).append(":00\n");
        g.devDebugSb.append("FPS: ").append(Gdx.graphics.getFramesPerSecond()).append('\n');
        g.devDebugSb.append(String.format(java.util.Locale.US,
            "CPU frame: sim %.1f | prep %.1f | draw %.1f | ui %.1f (ms)\n",
            g.msSim, g.msPrep, g.msDraw, g.msUi));
        g.devDebugSb.append("Dia: ").append(g.world != null ? (int)(g.playTime / g.world.dayLen) : 0).append('\n');
        g.devDebugSb.append("Tiempo jugado: ").append((int)g.playTime).append("s\n");
        g.devDebugSb.append("Chunks cargados: ").append(chunkCount()).append('\n');
        int vChunks = totalVerts();
        g.devDebugSb.append("Vertices en escena: ").append(vChunks + g.frVertsDynScene)
                 .append(" (chunks ").append(vChunks).append(" + dinamicos ").append(g.frVertsDynScene).append(")\n");
        g.devDebugSb.append("Vertices en pantalla: ").append(g.frVertsChunksDrawn + g.frVertsDynDrawn)
                 .append(" (chunks ").append(g.frVertsChunksDrawn).append(" + dinamicos ").append(g.frVertsDynDrawn).append(")\n");
        int cores = Runtime.getRuntime().availableProcessors();
        g.devDebugSb.append("--- recursos (").append(cores).append(" cores) ---\n");
        g.devDebugSb.append("CPU: ").append(String.format(java.util.Locale.US, "%.0f%%", g.devCpuPct * 100f))
                 .append(" (de 1 core) | ").append(String.format(java.util.Locale.US, "%.0f%%", g.devCpuPct / cores * 100f))
                 .append(" (del sistema)\n");
        g.devDebugSb.append("Heap (Java): ").append(g.devRamHeapMb).append(" MB usados, tope app ").append(g.devRamHeapMaxMb).append(" MB\n");
        g.devDebugSb.append("Mem real (PSS): ").append(g.devRamPssMb).append(" MB\n");
        g.devDebugSb.append("VRAM (est): ").append(g.devVramMb).append(" MB (").append(g.devVramVerts).append(" verts)\n");
        if (g.devThreadsPub != null && !g.devThreadsPub.isEmpty()) g.devDebugSb.append(g.devThreadsPub).append('\n');
        if (g.worldAI != null) g.devDebugSb.append(g.worldAI.debugPub).append('\n');
        g.devDebugSb.append("Bioma: ").append(g.currentBiomeName()).append('\n');
        g.devDebugSb.append("En agua: ").append(g.underwater ? "si" : "no").append('\n');
        g.devDebugSb.append("Cueva: ").append(inCaveAtPlayer() ? "si" : "no").append('\n');
        return g.devDebugSb.toString();
    }

    void layoutUi() {
        float w = Gdx.graphics.getWidth();
        float h = Gdx.graphics.getHeight();
    g.dpadCx = 200f; g.dpadCy = 200f; g.dpadR = 170f;
    g.jumpCx = w - 130f; g.jumpCy = 130f; g.jumpR = 80f;
    g.sprintCx = w - 130f; g.sprintCy = 300f; g.sprintR = 70f;
        g.flyUpR = 60f; g.flyUpCx = w - 130f - 175f; g.flyUpCy = 130f;
        g.flyDownR = 60f; g.flyDownCx = w - 130f - 175f; g.flyDownCy = 300f;
        g.alaUpR = 70f; g.alaUpCx = w - 130f - 195f; g.alaUpCy = 130f;
        g.alaDownR = 70f; g.alaDownCx = w - 130f - 195f; g.alaDownCy = 320f;
        g.alaRelR = 52f; g.alaRelCx = w - 80f; g.alaRelCy = h - 80f;
    g.bagCx = w - 130f; g.bagCy = 470f; g.bagR = 62f;
        g.cartGrabR = 62f; g.cartTakeR = 62f;
        g.cookBtnR = 46f; g.asarBtnR = 46f; g.eatBtnR = 46f; g.drinkBtnR = 46f;
    g.cartGrabCx = w - 130f; g.cartGrabCy = 620f;
    g.cartTakeCx = w - 270f; g.cartTakeCy = 620f;
        g.nbBtnR = 62f; g.nbCx = w - 270f; g.nbCy = 470f;
        g.toolR = 62f; g.toolCx = w - 410f; g.toolCy = 470f;
        g.pnW = Math.min(w * 0.68f, 1150f); g.pnH = Math.min(h * 0.80f, 720f);
        g.pnX = (w - g.pnW) * 0.5f; g.pnY = (h - g.pnH) * 0.5f;
        g.closeR = 34f; g.closeCx = g.pnX + g.pnW - 46f; g.closeCy = g.pnY + g.pnH - 46f;
        {
            // libro 3D: las hojas ocupan ~[0.17..0.87] del ancho y ~[0.26..0.86] del alto de la imagen
            final float bx = g.pnX - 12f, bw = g.pnW + 24f, by = g.pnY - 12f, bh = g.pnH + 24f;
            g.lpX = bx + bw * 0.18f; g.lpW = bw * 0.30f;
            g.rpX = bx + bw * 0.565f; g.rpW = bw * 0.31f;
            g.tabR = Math.min(38f, g.lpW * 0.095f);
            g.tabCx0 = g.lpX + g.lpW * 0.10f; g.tabDx = g.lpW * 0.20f;
            g.tabCy = by + bh * 0.80f;
            g.artS = Math.min(g.lpW, bh * 0.40f);
            g.artY = by + bh * 0.30f;
            g.pgR = 34f; g.pgCy = by + bh * 0.19f;
            g.pgPrevCx = bx + bw * 0.27f; g.pgNextCx = bx + bw * 0.43f;
            g.plW = Math.min(g.rpW * 0.92f, 420f); g.plH = Math.min(g.plW * 0.29f, 96f);
            g.plX = g.rpX + (g.rpW - g.plW) * 0.5f; g.plY = by + bh * 0.28f;
        }
        g.okR = 64f; g.okCx = w * 0.5f + 300f; g.okCy = 130f;
        g.cnR = 58f; g.cnCx = w * 0.5f - 300f; g.cnCy = 130f;
        g.rotR = 52f; g.rotCx = w * 0.5f; g.rotCy = 130f; g.dialR = 36f;
        g.rlCx = g.rotCx - 120f; g.rlCy = g.rotCy; g.rrCx = g.rotCx + 120f; g.rrCy = g.rotCy;
        g.upR = 46f; g.upCx = g.rotCx; g.upCy = g.rotCy + 100f;
    g.pauseX = 20f; g.pauseY = h - 90f; g.pauseW = 70f; g.pauseH = 70f;
    g.hbSlotSize = 84f; g.hbGap = 8f;
    g.hbY = 20f;
        g.hbW = 6 * g.hbSlotSize + 5 * g.hbGap;
    g.hbX = (w - g.hbW) * 0.5f;
        g.mapBtnR = 34f; g.mapBtnCx = g.pauseX + g.pauseW * 0.5f; g.mapBtnCy = g.pauseY - 60f;
        g.craftBtnR = 44f; g.craftBtnCx = w * 0.5f; g.craftBtnCy = h * 0.20f;
        g.resumeW = 400f; g.resumeH = 90f;
        g.resumeX = (w - g.resumeW) * 0.5f; g.resumeY = h * 0.5f + 20f;
        g.exitW = 400f; g.exitH = 90f;
        g.exitX = (w - g.exitW) * 0.5f; g.exitY = h * 0.5f - 100f;
        g.uiMatrix.setToOrtho2D(0, 0, w, h);
    }

    boolean inRect(float x, float y, float rx, float ry, float rw, float rh) {
        return x >= rx && x <= rx + rw && y >= ry && y <= ry + rh;
    }
    boolean inCircle(float x, float y, float cx, float cy, float r) {
        float dx = x - cx, dy = y - cy;
        return dx*dx + dy*dy <= r*r;
    }

    void updateDpad(float x, float y) {
        float dx = x - g.dpadCx, dy = y - g.dpadCy;
        if (dx*dx + dy*dy > g.dpadR*g.dpadR) { g.fwd = 0; g.side = 0; return; }
        if (Math.abs(dx) > Math.abs(dy)) { g.fwd = 0; g.side = dx > 0 ? 1f : -1f; }
        else { g.side = 0; g.fwd = dy > 0 ? 1f : -1f; }
    }
    void releaseAll() { g.fwd = 0; g.side = 0; g.sprint = false; g.dragId = -1; g.jumpId = -1; g.sprintId = -1; }
    Mesh newDynMesh(int maxVerts) {
        return new Mesh(false, maxVerts, 0,
            new VertexAttribute(VertexAttributes.Usage.Position, 3, "a_position"),
            new VertexAttribute(VertexAttributes.Usage.ColorUnpacked, 4, "a_color"),
            new VertexAttribute(VertexAttributes.Usage.Normal, 3, "a_normal"));
    }

    
    float bagFlatY() {
        float c = MathUtils.cos(g.yaw), sn = MathUtils.sin(g.yaw);
        float best = g.playerPos.y - g.PHY_EYE;
        final float U0 = -1.30f, U1 = 1.30f, V0 = 0.40f, V1 = 1.95f;
        for (int ii = 0; ii <= 6; ii++)
            for (int jj = 0; jj <= 6; jj++) {
                float uu = U0 + (U1 - U0) * ii / 6f;
                float vv = V0 + (V1 - V0) * jj / 6f;
                float wx = g.playerPos.x + (-c * uu + sn * vv);
                float wz = g.playerPos.z + (sn * uu + c * vv);
                float h = g.terrainSurfaceAt(wx, wz, g.playerPos.y - g.PHY_EYE);
                if (h > best) best = h;
            }
        return best;
    }

    void toggleBag() {
        if (g.state != GameLogics.State.PLAYING || g.paused) return;
        if (g.carryingKind >= 0) { g.say("Estas cargando un tronco"); return; }
        if (g.bagOpen) g.releaseCart();
        boolean wasOpen = g.bagOpen;
        if (g.bagOpen && !wasOpen) g.setBagSel(-1);
        g.bagOpen = !g.bagOpen;
        if (g.bagOpen && !wasOpen) { g.bagPreY = g.playerPos.y; }
        else if (!g.bagOpen && wasOpen && !Float.isNaN(g.bagPreY)) { g.playerPos.y = g.bagPreY; g.bagPreY = Float.NaN; }
        if (g.bagOpen) g.mapOpen = false;
        g.nbMode = g.NB_NONE; g.rotLId = g.rotRId = -1;
        g.hands.reset(); g.hands.flashT = 0f;
        if (g.bagOpen) { releaseAll(); g.fwd = 0; g.side = 0; }
        else g.returnPlateToInv();
    }

    void say(String m) {
        g.msg = m;
        g.msgT = 2.6f;
        g.msgIcon = null;
        g.msgCount = -1;
        if (m == null) return;
        String ml = m.toLowerCase();
        
        if (ml.contains("necesitas") || ml.contains("equipa") || ml.contains("no tienes")) return;
        
        if      (ml.contains("pico"))       g.msgIcon = g.hudReqPickaxe;
        else if (ml.contains("hacha"))      g.msgIcon = g.hudReqAxe;
        else if (ml.contains("pala"))       g.msgIcon = g.hudReqPala;
        else if (ml.contains("martillo"))   g.msgIcon = g.hudReqHammer;
        else if (ml.contains("cuchillo"))   g.msgIcon = g.hudReqKnife;
        else if (ml.contains("lanza"))      g.msgIcon = g.hudReqLanza;
        else if (ml.contains("palos"))      g.msgIcon = g.hudReqStick;
        else if (ml.contains("piedras"))    g.msgIcon = g.hudReqStone;
        else if (ml.contains("hojas"))      g.msgIcon = g.hudReqLeaf;
        else if (ml.contains("carro"))      g.msgIcon = g.iconCart;
        else if (ml.contains("fogata"))     g.msgIcon = g.iconFire;
        else if (ml.contains("refugio"))    g.msgIcon = g.iconShelter;
        else if (ml.contains("caparazon"))  g.msgIcon = g.uiItem[Inventory.CAPARAZON_TORTUGA];
        else if (ml.contains("ancas") || ml.contains("anca ")) g.msgIcon = g.uiItem[Inventory.ANCA_RANA];
        else if (ml.contains("trozo"))      g.msgIcon = g.uiItem[Inventory.MEAT_BIG];
        else if (ml.contains("carne"))      g.msgIcon = g.uiItem[Inventory.MEAT_SMALL];
        else if (ml.contains("brocheta"))   g.msgIcon = g.uiItem[Inventory.BROCHETA_CRUDA];
        else if (ml.contains("cantimplora")) g.msgIcon = g.uiItem[Inventory.CANTIMPLORA];
        else if (ml.contains("tela"))       g.msgIcon = g.uiItem[Inventory.TELA_IMPERMEABLE];
        else if (ml.contains("fibras"))     g.msgIcon = g.uiItem[Inventory.FIBERS];
        else if (ml.contains("pedernal"))   g.msgIcon = g.uiItem[Inventory.FLINT];
        else if (ml.contains("antorcha"))   g.msgIcon = g.uiItem[Inventory.TORCH];
        else if (ml.contains("flecha"))     g.msgIcon = g.uiItem[Inventory.FLECHA];
        else if (ml.contains("baya"))       g.msgIcon = g.uiItem[Inventory.BERRY];
        else if (ml.contains("limo"))       g.msgIcon = g.uiItem[Inventory.SLIME];
        else if (ml.contains("cocina"))     g.msgIcon = g.uiBuild[4];
        else if (ml.contains("recolector")) g.msgIcon = g.uiBuild[5];
        else if (ml.contains("lleno"))      g.msgIcon = g.iconFull;
        else if (ml.contains("vacio") || ml.contains("vacío")) g.msgIcon = g.iconEmpty;
        
        int op = m.indexOf('('), cp = m.indexOf('/'), cl = m.indexOf(')');
        if (op >= 0 && cp > op && cl > cp) {
            try { g.msgCount = Integer.parseInt(m.substring(op+1, cp).trim()); } catch (Exception ignored) {}
        }
    }
    

    

    void playSoundAt(Sound s, float wx, float wy, float wz, float baseVol, float basePitch) {
        if (s == null) return;
        float dx = World.wrapD(wx - g.playerPos.x);
        float dy = wy - g.playerPos.y;
        float dz = World.wrapD(wz - g.playerPos.z);
        float dist = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist > g.AUDIO_MAX_DIST) return;
        float att = 1f - dist / g.AUDIO_MAX_DIST;
        att = att * att;                         
        float vol = baseVol * att;
        if (vol < 0.02f) return;
        
        float fx = MathUtils.sin(g.yaw), fz = MathUtils.cos(g.yaw);
        float rx = -fz, rz = fx;
        float pan = dist > 0.1f ? (dx * rx + dz * rz) / dist : 0f;
        pan = MathUtils.clamp(pan, -1f, 1f) * 0.75f;
        
        float pitch = basePitch * (1f - 0.16f * (dist / g.AUDIO_MAX_DIST));
        if (pitch < 0.6f) pitch = 0.6f;

        s.play(vol, pitch, pan);

        
        float enc = enclosure();
        if (enc > 0.25f && dist < 30f) {
            int echoes = 1 + (int)(enc * 2.4f);   
            for (int i = 0; i < echoes; i++) {
                GameLogics.PendingSound ps = new GameLogics.PendingSound();
                ps.s = s;
                ps.delay = 0.07f + i * 0.10f + g.rng.nextFloat() * 0.05f;
                ps.volume = vol * (0.30f / (i + 1)) * enc;
                ps.pitch = pitch * (0.94f - i * 0.04f);
                ps.pan = -pan * 0.55f;              
                g.pendingSounds.add(ps);
            }
            if (g.pendingSounds.size() > 32) g.pendingSounds.remove(0);
        }
    }

    

    float enclosure() {
        if (g.enclosureTimer > 0f) return g.enclosureCache;
        g.enclosureTimer = 0.35f;
        if (g.world == null) { g.enclosureCache = 0f; return 0f; }
        int px = (int) Math.floor(g.playerPos.x);
        int py = (int) Math.floor(g.playerPos.y);
        int pz = (int) Math.floor(g.playerPos.z);
        int[][] dirs = {{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
        int hit = 0;
        for (int[] d : dirs) {
            for (int k = 2; k <= 6; k++) {
                if (g.world.blockAt(px + d[0]*k, py + d[1]*k, pz + d[2]*k) != 0) { hit++; break; }
            }
        }
        g.enclosureCache = hit / 6f;
        return g.enclosureCache;
    }

    void toggleNotebook() {
        if (g.state != GameLogics.State.PLAYING || g.paused) return;
        if (g.carryingKind >= 0) { g.say("Estas cargando un tronco"); return; }
        if (g.bagOpen) { g.bagOpen = false; g.hands.reset(); }
        if (g.nbMode == g.NB_NONE) g.mapOpen = false;
        if (g.nbMode == g.NB_NONE) g.releaseCart();
        g.rotLId = g.rotRId = -1;
        if (g.nbMode == g.NB_NONE) {
            g.nbMode = g.NB_PAGE; releaseAll(); g.fwd = 0; g.side = 0;
            if (g.sBookOpen != null) g.sBookOpen.play(0.8f, 1f, 0f);
        } else {
            g.nbMode = g.NB_NONE;
            if (g.sBookClose != null) g.sBookClose.play(0.7f, 1f, 0f);
        }
    }

    void toggleMap() {
        if (g.state != GameLogics.State.PLAYING || g.paused) return;
        if (g.carryingKind >= 0) { g.say("Estas cargando un tronco"); return; }
        g.mapOpen = !g.mapOpen;
        if (g.mapOpen) { g.bagOpen = false; g.nbMode = g.NB_NONE; g.hands.reset(); g.rotLId = g.rotRId = -1; }
    }

    
    void markWithMap() {
        if (g.state != GameLogics.State.PLAYING || g.world == null) return;
        float wx, wz;
        int type = 0;
        float cp = MathUtils.cos(g.lastVp);
        float hx = g.playerPos.x, hz = g.playerPos.z;
        if (g.aimTree != null && g.aimTree.dist < g.REACH + 2f) {
            wx = g.aimTree.x; wz = g.aimTree.z; type = 1;
        } else if (g.aimProp != null && g.aimProp.dist < g.REACH + 2f) {
            wx = g.playerPos.x + MathUtils.sin(g.yaw) * cp * g.aimProp.dist;
            wz = g.playerPos.z + MathUtils.cos(g.yaw) * cp * g.aimProp.dist;
            type = g.aimProp.type == World.PROP_ROCK ? 2 : 3;
        } else if (g.aimFire != null && g.aimFireT < g.REACH + 2f) {
            wx = g.aimFire.x; wz = g.aimFire.z; type = 4;
        } else if (g.aimShelter != null && g.aimShelterT < g.REACH + 2f) {
            wx = g.aimShelter.x; wz = g.aimShelter.z; type = 5;
        } else if (g.aimLog != null && g.aimLogT < g.REACH + 2f) {
            wx = g.aimLog.x; wz = g.aimLog.z; type = 6;
        } else if (g.aimBlock != null && g.aimBlock.dist < g.REACH + 2f) {
            wx = g.aimBlock.wx + 0.5f; wz = g.aimBlock.wz + 0.5f; type = 0;
        } else {
            say("Apunta a algo para marcarlo");
            return;
        }
        for (int i = 0; i < g.mapMarks.size(); i++) {
            float[] m = g.mapMarks.get(i);
            float dx = World.wrapD(m[0] - wx), dz = World.wrapD(m[1] - wz);
            if (dx * dx + dz * dz < 16f) {
                g.mapMarks.remove(i);
                say("Marca quitada");
                g.bagPulse = 1f;
                return;
            }
        }
        if (g.mapMarks.size() >= 200) { g.say("El mapa esta lleno"); return; }
        g.mapMarks.add(new float[]{ wx, wz, type });
        String tipo = type == 1 ? "Arbol" : type == 2 ? "Roca" : type == 3 ? "Arbusto"
                    : type == 4 ? "Fogata" : type == 5 ? "Refugio" : type == 6 ? "Tronco" : "Punto";
        say(tipo + " marcado (" + g.mapMarks.size() + ")");
        g.bagPulse = 1f; g.swing = 1f;
    }

    void notebookTouch(float x, float y) {
        if (g.nbT < 0.8f) return;
        if (inCircle(x, y, g.closeCx, g.closeCy, g.closeR) || !inRect(x, y, g.pnX, g.pnY, g.pnW, g.pnH)) {
            g.nbMode = g.NB_NONE;
            if (g.sBookClose != null) g.sBookClose.play(0.7f, 1f, 0f);
            return;
        }
        // pestañas de categoria
        final int cat = Recetas.catOf(g.nbPage);
        for (int c = 0; c < Recetas.CAT_RECETAS.length; c++) {
            if (inCircle(x, y, g.tabCx0 + g.tabDx * c, g.tabCy, g.tabR * 1.25f)) {
                if (c != cat) {
                    g.catLast[cat] = g.nbPage;
                    g.nbPage = g.catLast[c];
                    g.nbFlip = 1f;
                    if (g.sPageFlip != null) g.sPageFlip.play(0.7f, 1.1f, 0f);
                } else if (g.sUiClick != null) g.sUiClick.play(0.5f, 1f, 0f);
                return;
            }
        }
        // flechas: recorren las recetas de la categoria actual
        final int[] lst = Recetas.CAT_RECETAS[cat];
        final int ix = Recetas.idxInCat(g.nbPage);
        if (inCircle(x, y, g.pgPrevCx, g.pgCy, g.pgR)) {
            g.nbPage = lst[(ix + lst.length - 1) % lst.length]; g.catLast[cat] = g.nbPage; g.nbFlip = 1f;
            if (g.sPageFlip != null) g.sPageFlip.play(0.7f, 0.95f, 0f);
            return;
        }
        if (inCircle(x, y, g.pgNextCx, g.pgCy, g.pgR)) {
            g.nbPage = lst[(ix + 1) % lst.length]; g.catLast[cat] = g.nbPage; g.nbFlip = 1f;
            if (g.sPageFlip != null) g.sPageFlip.play(0.7f, 1.05f, 0f);
            return;
        }
        if (inRect(x, y, g.plX, g.plY, g.plW, g.plH)) {
            final int id = g.nbPage;
            g.placeRecipe = id;
            g.placeKind = Recetas.placeKind(id);
            g.nbMode = g.NB_PLACE; g.ghostRot = 0f; g.rotLId = g.rotRId = -1;
            say(g.placeKind == 0 ? "Apunta donde quieras la fogata"
              : g.placeKind == 1 ? "Apunta donde quieras el refugio"
              : g.placeKind == 3 ? "Apunta donde quieras el carro"
              : g.placeKind == 4 ? "Apunta donde quieras el ala delta"
              : g.placeKind == 5 ? "Coloca la cocina sobre una fogata"
              : g.placeKind == 6 ? "Apunta donde quieras el recolector"
              : "Apunta donde quieras: " + Recetas.NOMBRE[id].toLowerCase());
            g.msgIcon = g.uiBuild[id]; g.msgCount = -1;
        }
    }

    boolean placeTouch(float x, float y, int p) {
        if (inCircle(x, y, g.okCx, g.okCy, g.okR)) { g.confirmPlace(); return true; }
        if (inCircle(x, y, g.cnCx, g.cnCy, g.cnR)) { g.cancelPlace(); return true; }
        if (inCircle(x, y, g.rlCx, g.rlCy, g.rotR)) { g.rotLId = p; return true; }
        if (inCircle(x, y, g.rrCx, g.rrCy, g.rotR)) { g.rotRId = p; return true; }
        return false;
    }

    
    void cancelPlace() {
        if (g.carryingKind >= 0) {
            float[] pz = dropPose();
            g.logs.add(pz[0], pz[1], pz[2], pz[3],
                     Logs.radOf(g.carryingKind), Logs.lenOf(g.carryingKind), g.uprightGhost, g.carryingKind);
            g.carryingKind = -1;
            say("Soltaste el tronco");
        }
        g.nbMode = g.NB_NONE; g.rotLId = g.rotRId = -1;
    }

    
    float[] dropPose() {
        int kind = g.carryingKind < 0 ? Logs.KIND_FULL : g.carryingKind;
        float yl = g.uprightGhost ? 0f : g.yaw + 1.5708f;
        float x = World.wrapP(g.playerPos.x + MathUtils.sin(g.yaw) * 2.2f), z = World.wrapP(g.playerPos.z + MathUtils.cos(g.yaw) * 2.2f);
        g.logs.gref = g.playerPos.y - g.PHY_EYE;                        
        g.logs.capTop = g.playerPos.y - g.PHY_EYE + 0.55f;              
        float y = g.logs.supportY(x, z, yl, kind, g.uprightGhost, g.groundTerr, g.logs.list);
        g.logs.gref = Float.NaN; g.logs.capTop = Float.POSITIVE_INFINITY;
        return new float[]{ x, y, z, yl };
    }

    void confirmPlace() {
        if (g.placeKind == 2 && g.carryingKind >= 0) {
            g.findTarget(g.lastVp);
            
            boolean esCuarto = (g.carryingKind == Logs.KIND_QUARTER || g.carryingKind == Logs.KIND_PLANK_QUARTER);
            if (esCuarto && g.aimFire != null && g.aimFire.state == Campfires.LIT && g.aimFireT < g.REACH + 0.7f) {
                if (g.fires.addFuelLog(g.aimFire)) {
                    g.carryingKind = -1; g.carryT = 0f;
                    g.nbMode = g.NB_NONE; g.rotLId = g.rotRId = -1;
                    g.swing = 1f;
                    playSoundAt(g.sPlaceWood, g.aimFire.x, g.aimFire.y + 0.5f, g.aimFire.z, 0.75f, 0.85f + (g.rng.nextFloat() - 0.5f) * 0.08f);
                    say("Combustible agregado (+3min)");
                    return;
                }
                say("La fogata ya esta llena");
                return;
            }
            
            
            
            if (g.aimCart != null && g.aimCart.state == Carts.BUILT && g.aimCartT < g.REACH + 0.7f) {
                if (g.carts.addLog(g.aimCart, g.carryingKind)) {
                    g.carryingKind = -1; g.carryT = 0f;
                    g.nbMode = g.NB_NONE; g.rotLId = g.rotRId = -1;
                    g.swing = 1f;
                    playSoundAt(g.sPlaceWood, g.aimCart.x, g.aimCart.y + 0.5f, g.aimCart.z, 0.7f, 0.9f + (g.rng.nextFloat() - 0.5f) * 0.1f);
                    say("Tronco guardado (" + g.aimCart.cargo.size() + "/" + Carts.MAX_CARGO + ")");
                    return;
                }
                say("El carro esta lleno");
                return;
            }
        }
        if (!g.ghostOk) { g.say(g.placeKind == 2 && !g.ghostWhy.isEmpty() ? "No se puede: " + g.ghostWhy : "No se puede colocar ahi"); return; }
        if (g.placeKind == 2) {
            g.logs.add(g.ghostX, g.ghostY, g.ghostZ, g.ghostYaw,
                     Logs.radOf(g.carryingKind), Logs.lenOf(g.carryingKind), g.uprightGhost, g.carryingKind, true);
            g.carryingKind = -1;
            g.nbMode = g.NB_NONE; g.rotLId = g.rotRId = -1;
            g.swing = 1f;
            playSoundAt(g.sPlaceWood, g.ghostX, g.ghostY + 0.3f, g.ghostZ, 0.85f, 0.95f + (g.rng.nextFloat() - 0.5f) * 0.1f);
            say("Tronco colocado");
            return;
        }
        if (g.placeKind == 0) g.fires.add(g.ghostX, g.ghostY, g.ghostZ, g.ghostRot);
        else if (g.placeKind == 1) g.shelters.add(g.ghostX, g.ghostY, g.ghostZ, g.ghostRot);
        else if (g.placeKind == 3) g.carts.add(g.ghostX, g.ghostY, g.ghostZ, g.ghostRot);
        else if (g.placeKind == 4) g.aladelta.add(g.ghostX, g.ghostY, g.ghostZ, g.ghostRot);
        else if (g.placeKind == 6) { g.recolectores.add(g.ghostX, g.ghostY, g.ghostZ); }
        else if (g.placeKind == 7) {
            final int k = g.placeRecipe - Recetas.ESTRUCT_BASE;
            if (k < 0 || k >= Estructuras.KINDS) { g.nbMode = g.NB_NONE; return; }
            g.estructuras.add(g.ghostX, g.ghostY, g.ghostZ, g.ghostRot, k);      // queda la obra: se completa dejando materiales
        }
        else if (g.placeKind == 5 && g.cocinaBase != null) {
            g.cocinas.add(g.ghostX, g.ghostY, g.ghostZ, g.ghostRot, g.cocinaBase);
            g.cocinaBase.cocinada = true;
            g.cocinaBase = null;
        }
        g.nbMode = g.NB_NONE; g.rotLId = g.rotRId = -1;
        g.swing = 1f;
        playSoundAt(g.sPlaceBar, g.ghostX, g.ghostY + 0.5f, g.ghostZ, 0.9f, 0.95f + (g.rng.nextFloat() - 0.5f) * 0.1f);
        say(g.placeKind == 0 ? "Toca la fogata para dejar palos y piedras"
          : g.placeKind == 1 ? "Toca el refugio para dejar palos, piedras y hojas"
          : g.placeKind == 3 ? "Toca el carro para dejar palos y piedras"
          : g.placeKind == 6 ? "Toca el recolector para dejar el caparazon y los palos largos"
          : g.placeKind == 7 ? "Toca la obra para dejar los materiales de " + Recetas.NOMBRE[g.placeRecipe].toLowerCase()
          : "Toca el ala para dejar palos y hojas grandes");
        if (g.placeKind == 7) { g.msgIcon = g.uiBuild[g.placeRecipe]; g.msgCount = -1; }
    }

    

    void recGhost(boolean hit, float hx, float hz, float hy) {
        g.ghostX = hx; g.ghostZ = hz; g.ghostY = hy;
        boolean ok = hit;
        if (ok) {
            float mn = hy, mx = hy;
            for (int i = 0; i < 8; i++) {
                float a = i * 0.7854f;
                float sx = World.wrapP(hx + (float)Math.sin(a) * 0.9f);
                float sz = World.wrapP(hz + (float)Math.cos(a) * 0.9f);
                float t = g.terrainSurfaceAt(sx, sz, hy);
                if (Float.isNaN(t)) { ok = false; break; }
                mn = Math.min(mn, t); mx = Math.max(mx, t);
            }
            if (ok && mx - mn > 1.4f) ok = false;                        
            if (ok && g.blocksIn(hx, hz, hy + 0.1f, hy + 1.4f)) ok = false; 
        }
        g.ghostOk = ok;
    }

    
    void cocinaGhost(boolean hit, float hx, float hz, float hy) {
        g.cocinaBase = g.fires.at(hx, hz, 1.2f);
        if (g.cocinaBase == null) {
            g.ghostX = hx; g.ghostZ = hz; g.ghostY = hy;
            g.ghostOk = false;
            return;
        }
        g.ghostX = g.cocinaBase.x; g.ghostZ = g.cocinaBase.z; g.ghostRot = 0f;
        g.ghostY = g.cocinaBase.y;
        g.ghostOk = true;
    }

    
    void updateGhost(float vp) {
        float cp = MathUtils.cos(vp);
        float dx = MathUtils.sin(g.yaw) * cp, dy = MathUtils.sin(vp), dz = MathUtils.cos(g.yaw) * cp;
        boolean hit = false;
        float hx = 0f, hz = 0f;
        final boolean onLogs = g.placeKind == 2;                    
        float hitTop = -1f;                                       
        float capTopHit = -1f;                                    
        float hy = g.playerPos.y;                                   
        float lx = g.playerPos.x, ly = g.playerPos.y, lz = g.playerPos.z;   
        for (float t = 0.4f; t <= g.PLACE_MAX; t += 0.08f) {
            float x = g.playerPos.x + dx * t, y = g.playerPos.y + dy * t, z = g.playerPos.z + dz * t;
            
            
            if (g.blockSolidAt(x, y, z)) { hit = true; hx = lx; hz = lz; hy = ly; break; }
            if (onLogs) {
                if (g.logs.solidAt(x, y, z)) {
                    hit = true;
                    if (ly < g.logs.solidBotAt(x, y, z) - 0.02f) { hx = lx; hz = lz; hy = ly; }   
                    else { hx = x; hz = z; hy = y; capTopHit = g.logs.solidTopAt(x, y, z); }
                    break;
                }
            } else {
                float lt = g.logs.solidTopAt(x, y, z);
                if (lt >= 0f) {
                    hit = true;
                    if (dy < 0f && ly >= lt - 0.03f) { hx = x; hz = z; hy = y; hitTop = lt; }   
                    else { hx = lx; hz = lz; hy = ly; }                                           
                    break;
                }
            }
            lx = x; ly = y; lz = z;
        }
        if (!hit) {
            hx = g.playerPos.x + MathUtils.sin(g.yaw) * 3.5f; hz = g.playerPos.z + MathUtils.cos(g.yaw) * 3.5f;
            hy = g.playerPos.y - g.PHY_EYE + g.STEP_TOL;                
        }
        if (g.placeKind == 5) { g.cocinaGhost(hit, hx, hz, hy); return; }
        if (g.placeKind == 6 || g.placeKind == 7) { g.recGhost(hit, hx, hz, hy); return; }
        hx = World.wrapP(hx); hz = World.wrapP(hz);
        final float floorY = g.terrainSurfaceAt(hx, hz, hy - g.STEP_TOL);   
        if (hit && hitTop < 0f && g.placeKind != 2 && dy < 0f) {          
            float lf = g.logs.flatFloorBelow(hx, hz, hy);
            if (lf > floorY + 0.05f && hy - lf <= 0.6f) hitTop = lf;
        }
        g.ghostFloor = floorY;
        
        g.ghostCap = capTopHit >= 0f ? capTopHit + 0.02f : floorY + 0.55f;
        g.ghostX = hx; g.ghostZ = hz; g.ghostY = hitTop >= 0f ? hitTop : floorY;
        if (g.placeKind == 2) { g.updateLogGhost(hit); return; }
        boolean shelter = g.placeKind == 1;
        boolean cartP = g.placeKind == 3;
        boolean alaP = g.placeKind == 4;
        float rad = shelter ? Shelters.CHECK_R : cartP ? 1.1f : alaP ? 1.6f : 0.8f;
        float slopeMax = shelter ? 0.45f : (cartP || alaP) ? 0.50f : 0.55f;
        boolean ok = hit;
        final boolean onFloor = hitTop >= 0f;                      
        final float propH = shelter ? Shelters.HEIGHT : cartP ? 0.9f : alaP ? 0.7f : g.FIRE_H;
        float mn = g.ghostY, mx = g.ghostY;
        for (int ring = 0; ring < (shelter ? 2 : 1) && ok; ring++)
        for (int i = 0; i < 8 && ok; i++) {
            float a = i * 0.7854f;
            float rr = ring == 0 ? rad : rad * 0.5f;
            float sx = World.wrapP(hx + MathUtils.sin(a) * rr), sz = World.wrapP(hz + MathUtils.cos(a) * rr);
            float tg = g.terrainSurfaceAt(sx, sz, floorY);
            if (onFloor) {
                if (!g.logs.flatTopAt(sx, sz, hitTop)) ok = false;                         
                else if (g.logs.obstructedAt(sx, sz, hitTop, hitTop + propH)
                         || g.blocksIn(sx, sz, hitTop, hitTop + propH)) ok = false;        
            } else {
                mn = Math.min(mn, tg); mx = Math.max(mx, tg);
                if (g.propSurfaceFor(sx, sz, floorY) - tg > 0.3f || g.logs.obstructedAt(sx, sz, tg, tg + propH)
                    || g.blocksIn(sx, sz, g.ghostY, g.ghostY + propH)) ok = false;   
            }
        }
        if (!onFloor && mx - mn > slopeMax) ok = false;            
        if (onFloor) { if (!g.logs.flatTopAt(hx, hz, hitTop) || g.logs.obstructedAt(hx, hz, hitTop, hitTop + propH)) ok = false; }
        else if (g.propSurfaceFor(hx, hz, floorY) - g.ghostY > 0.3f || g.logs.obstructedAt(hx, hz, g.ghostY, g.ghostY + propH)) ok = false;
        if (g.blocksIn(hx, hz, g.ghostY, g.ghostY + propH)) ok = false;   
        float pdx = World.wrapD(hx - g.playerPos.x), pdz = World.wrapD(hz - g.playerPos.z);
        float pdr = shelter ? 1.0f : 0.8f;
        if (pdx * pdx + pdz * pdz < pdr * pdr) ok = false;         
        float minFire = shelter ? 2.8f : (cartP || alaP) ? 2.4f : 2f, minShel = shelter ? 3.6f : (cartP || alaP) ? 3.0f : 2.8f;
        for (Campfires.Fire f : g.fires.list) {
            float fx = World.wrapD(f.x - hx), fz = World.wrapD(f.z - hz);
            if (Math.abs(f.y - g.ghostY) <= 2.2f && fx * fx + fz * fz < minFire * minFire) ok = false;
        }
        for (Shelters.Shelter sh : g.shelters.list) {
            float fx = World.wrapD(sh.x - hx), fz = World.wrapD(sh.z - hz);
            if (Math.abs(sh.y - g.ghostY) <= 2.2f && fx * fx + fz * fz < minShel * minShel) ok = false;
        }
        g.ghostOk = ok;
    }

    boolean ghostHitsBuilds(float x, float z, float yaw, float rad, float len, boolean upright, float yLo, float yHi) {
        for (Campfires.Fire f : g.fires.list) {
            if (yLo >= f.y + g.FIRE_H - 0.02f || yHi <= f.y + 0.02f) continue;          
            if (Logs.footprintDist(x, z, yaw, rad, len, upright, f.x, f.z) < 0.85f) return true;
        }
        for (Shelters.Shelter sh : g.shelters.list) {
            if (yLo >= sh.y + Shelters.HEIGHT - 0.02f || yHi <= sh.y + 0.02f) continue;
            if (Logs.footprintDist(x, z, yaw, rad, len, upright, sh.x, sh.z) < Shelters.CHECK_R) return true;
        }
        return false;
    }
    void why(String m) { if (!g.ghostWhy.contains(m)) g.ghostWhy += (g.ghostWhy.isEmpty() ? "" : ", ") + m; }

    void updateLogGhost(boolean hit) {
        int kind = g.carryingKind < 0 ? Logs.KIND_FULL : g.carryingKind;
        float rad = Logs.radOf(kind), len = Logs.lenOf(kind);
        boolean ok = hit;
        g.ghostWhy = "";
        if (!hit) why("no hay donde apuntar");
        float feetY = g.playerPos.y - 1.7f;
        g.logs.gref = g.ghostFloor;                                   
        g.logs.capTop = g.ghostCap;
        
        g.snapTmp[0] = g.ghostX; g.snapTmp[1] = g.ghostZ; g.snapTmp[2] = g.ghostRot;
        if (g.logs.snapPose(g.snapTmp, kind, g.uprightGhost, g.groundTerr)) {
            g.ghostX = g.snapTmp[0]; g.ghostZ = g.snapTmp[1];
            g.ghostYaw = g.uprightGhost ? g.ghostRot : g.snapTmp[2];
        } else g.ghostYaw = g.ghostRot;
        float yawG = g.ghostYaw;

        
        if (g.uprightGhost) {
            float tg = g.terrainSurfaceAt(g.ghostX, g.ghostZ, g.ghostFloor);
            if (g.propSurfaceFor(g.ghostX, g.ghostZ, g.ghostFloor) > tg + 0.3f) { ok = false; why("hay un arbol o roca"); }
        } else {
            float dx = MathUtils.sin(yawG), dz = MathUtils.cos(yawG), half = len * 0.5f;
            for (int k = -3; k <= 3; k++) {
                float t = k * (half / 3f);
                float sx = World.wrapP(g.ghostX + dx * t), sz = World.wrapP(g.ghostZ + dz * t);
                float tg = g.terrainSurfaceAt(sx, sz, g.ghostFloor);
                if (g.propSurfaceFor(sx, sz, g.ghostFloor) > tg + 0.3f) { ok = false; why("hay un arbol o roca"); }
            }
        }
        g.ghostY = g.logs.supportY(g.ghostX, g.ghostZ, yawG, kind, g.uprightGhost, g.groundTerr, g.logs.list);
        float gLo = g.ghostY - (g.uprightGhost ? len * 0.5f : rad);
        float gHi = g.ghostY + (g.uprightGhost ? len * 0.5f : (Logs.isPlank(kind) ? 0f : rad * Logs.APO));
        if (ghostHitsBuilds(g.ghostX, g.ghostZ, yawG, rad, len, g.uprightGhost, gLo, gHi)) { ok = false; why("fogata o refugio cerca"); }
        
        {
            float dxl = MathUtils.sin(yawG), dzl = MathUtils.cos(yawG);
            int ks = g.uprightGhost ? 0 : 3;
            for (int k = -ks; k <= ks; k++) {
                float t = g.uprightGhost ? 0f : k * (len * 0.5f / 3f);
                float sx = World.wrapP(g.ghostX + dxl * t), sz = World.wrapP(g.ghostZ + dzl * t);
                if (g.blocksIn(sx, sz, gLo + 0.15f, gHi)) { ok = false; why("hay un bloque"); break; }
            }
        }
        
        boolean onTerrain = g.ghostY <= g.logs.terrainSupportY(g.ghostX, g.ghostZ, yawG, kind, g.uprightGhost, g.groundTerr) + 0.02f;
        if (onTerrain && g.logs.terrainSpan(g.ghostX, g.ghostZ, yawG, kind, g.uprightGhost, g.groundTerr) > 0.6f) { ok = false; why("terreno muy desnivelado"); }
        
        Logs.Log bl = g.logs.blockedBy(g.ghostX, g.ghostY, g.ghostZ, yawG, kind, g.uprightGhost);
        if (bl != null) {
            ok = false;
            why("choca con " + (bl.upright ? "parado" : Logs.isPlank(bl.kind) ? "tabla" : "tronco")
                + " (mi y=" + Math.round(g.ghostY * 100f) / 100f + ", otra y=" + Math.round(bl.y * 100f) / 100f
                + ", prof=" + Math.round(g.logs.lastBlockDepth * 100f) + "cm)");
        }
        
        float pd = Logs.footprintDist(g.ghostX, g.ghostZ, yawG, rad, len, g.uprightGhost, g.playerPos.x, g.playerPos.z);
        float gBottom = g.ghostY - (g.uprightGhost ? len * 0.5f : rad);
        if (pd < 0.5f && gBottom < feetY + 1.8f) { ok = false; why("demasiado cerca de ti"); }
        g.ghostOk = ok;
        g.logs.gref = Float.NaN;
        g.logs.capTop = Float.POSITIVE_INFINITY;
    }

    
    void plantBrocheta(Campfires.Fire f) {
        
        Cocinas.Cocina c = null;
        for (Cocinas.Cocina co : g.cocinas.list) {
            if (co.fire == f && co.state == Cocinas.BUILT) { c = co; break; }
        }
        float ang = g.rng.nextFloat() * 6.2832f;
        float x, z, y;
        boolean enCocina = false;
        if (c != null) {
            int n = 0;
            for (Brochetas.Brocheta b : g.brochetas.list) if (b.enCocina && b.cocinaHost == c) n++;
            if (n >= 6) { g.say("La plancha esta llena"); return; }
            float[] SLOTU = {-0.30f, 0.30f, -0.30f, 0.30f, 0f, 0f};
            float[] SLOTV = {-0.22f, -0.22f, 0.22f, 0.22f, 0f, 0f};
            float u = SLOTU[n], v = SLOTV[n];
            float ca = MathUtils.cos(c.rot), sa = MathUtils.sin(c.rot);
            x = World.wrapP(c.x + (u * ca - v * sa));
            z = World.wrapP(c.z + (u * sa + v * ca));
            y = c.y + 0.52f;
            ang = 0f;
            enCocina = true;
        } else {
            float dist = 0.7f;
            x = World.wrapP(f.x + (float)Math.cos(ang) * dist);
            z = World.wrapP(f.z + (float)Math.sin(ang) * dist);
            y = g.terrainSurfaceAt(x, z, g.playerPos.y - g.PHY_EYE);
        }
        Brochetas.Brocheta b = g.brochetas.add(x, y, z, ang, 0);
        if (enCocina) { b.enCocina = true; b.cocinaHost = c; }
        g.inv.count[Inventory.BROCHETA_CRUDA]--;
        g.swing = 1f;
        playSoundAt(g.sPlaceWood, x, y + 0.5f, z, 0.65f, 1.10f + (g.rng.nextFloat() - 0.5f) * 0.08f);
        say("Brocheta clavada. Espera 2 minutos");
    }

    


    void handleHotbarTap(int i) {
        long now = System.currentTimeMillis();
        if (i == g.lastHotSlot && now - g.lastHotT < 400) {
            g.inv.hotbar[i] = -1;
            g.inv.refreshHotItem();
            say("Slot " + (i+1) + " vacio");
            g.lastHotSlot = -1;
            return;
        }
        g.lastHotSlot = i;
        g.lastHotT = now;
        if (g.bagSel >= 0) {
            if (g.inv.count[g.bagSel] > 0) {
                g.inv.hotbar[i] = g.bagSel;
                g.inv.refreshHotItem();
                say(Inventory.name(g.bagSel) + " en slot " + (i+1));
            }
            g.setBagSel(-1);
            return;
        }
        g.inv.hotSel = i;
        g.inv.refreshHotItem();
        say(g.inv.hotItem < 0 ? "Slot " + (i+1) + " vacio" : Inventory.name(g.inv.hotItem) + " en mano");
    }

    

    /** Muestra con un icono lo que falta para terminar la obra: el material y cuantas unidades. */
    void avisoObra(Estructuras.Est e) {
        int[][] c = Estructuras.COSTO[e.kind];
        for (int i = 0; i < c.length; i++) {
            int f = c[i][1] - e.have[i];
            if (f > 0) { say(""); g.msgIcon = g.uiItem[c[i][0]]; g.msgCount = f; return; }
        }
    }

    /** Secadero: deja carne cruda a secar (sin fuego) y la recoge cuando esta lista. */
    void interactEstructura(Estructuras.Est e) {
        if (e == null) return;
        if (e.state == Estructuras.SITE) {
            if (Estructuras.deposit(e, g.inv)) {
                g.swing = 1f; g.bagPulse = 1f;
                playSoundAt(g.sPlaceWood, e.x, e.y + 0.6f, e.z, 0.55f, 0.95f + g.rng.nextFloat() * 0.15f);
                if (e.state == Estructuras.BUILT) {
                    if (g.sCraftOk != null) g.sCraftOk.play(0.55f, 1f, 0f);
                    say(""); g.msgIcon = g.uiBuild[e.kind + Recetas.ESTRUCT_BASE]; g.msgCount = -1;
                } else {
                    avisoObra(e);
                }
                return;
            }
            avisoObra(e);
            return;
        }
        if (e.kind != Estructuras.SECADERO) return;
        // 1) recoger lo que ya esta seco
        int sacadas = 0;
        for (int i = 0; i < Estructuras.SLOTS; i++) {
            if (!Estructuras.slotListo(e, i)) continue;
            int id = e.slotKind[i] == 2 ? Inventory.MEAT_BIG_COOKED : (e.slotKind[i] == 3 ? Inventory.ANCA_RANA_COCIDA : Inventory.MEAT_SMALL_COOKED);
            g.inv.add(id, 1);
            e.slotKind[i] = 0; e.slotT[i] = 0f;
            sacadas++;
        }
        if (sacadas > 0) {
            g.inv.refreshHotItem();
            g.swing = 1f; g.bagPulse = 1f;
            playSoundAt(g.sPlaceWood, e.x, e.y + 1.2f, e.z, 0.55f, 1.15f);
            say(""); g.msgIcon = g.uiItem[Inventory.MEAT_SMALL_COOKED]; g.msgCount = sacadas;
            return;
        }
        // 2) colgar carne cruda de la mano
        final int hot = g.inv.hotItem;
        if (hot == Inventory.MEAT_SMALL || hot == Inventory.MEAT_BIG || hot == Inventory.ANCA_RANA) {
            for (int i = 0; i < Estructuras.SLOTS; i++) {
                if (e.slotKind[i] != 0) continue;
                e.slotKind[i] = hot == Inventory.MEAT_BIG ? 2 : (hot == Inventory.ANCA_RANA ? 3 : 1);
                e.slotT[i] = 0f;
                g.inv.count[hot]--;
                g.inv.refreshHotItem();
                g.swing = 1f;
                playSoundAt(g.sPlaceWood, e.x, e.y + 1.2f, e.z, 0.5f, 1.2f);
                say(""); g.msgIcon = g.uiItem[hot]; g.msgCount = -1;
                return;
            }
            say(""); g.msgIcon = g.iconFull; g.msgCount = -1;
            return;
        }
        // 3) estado
        int secando = 0;
        for (int i = 0; i < Estructuras.SLOTS; i++) if (e.slotKind[i] != 0) secando++;
        say(""); g.msgIcon = secando == 0 ? g.iconEmpty : g.uiBuild[Recetas.ESTRUCT_BASE + Estructuras.SECADERO]; g.msgCount = secando == 0 ? -1 : secando;
    }

    void interactRecolector(Recolectores.Rec r) {
        if (r == null) { g.say("sin objetivo"); return; }
        if (r.state == Recolectores.SITE) {
            
            boolean dep = g.recolectores.deposit(r, g.inv);
            if (dep) {
                if (r.state == Recolectores.BUILT) { g.say("Recolector listo"); g.bagPulse = 1f; }
                else {
                    say("Depositado (" + r.caparazones + "/1 caparazon, "
                        + r.palosLargos + "/4 palos largos)");
                    g.bagPulse = 1f;
                }
                g.swing = 1f;
                return;
            }
            
            boolean faltaCapa = r.caparazones < Recolectores.CAPARAZONES;
            boolean faltaPalos = r.palosLargos < Recolectores.PALOS_LARGOS;
            if (faltaCapa && g.inv.count[Inventory.CAPARAZON_TORTUGA] <= 0) {
                say("Necesitas 1 caparazon de tortuga");
            } else if (faltaPalos && g.inv.count[Inventory.LONG_STICK] <= 0) {
                say("Necesitas palos largos (te faltan "
                    + (Recolectores.PALOS_LARGOS - r.palosLargos) + ")");
            } else {
                say("Ya esta completo");
            }
            return;
        }
        
        if (r.ml <= 0) g.say("Recolector vacio (llueve y se llena)");
        else say("Recolector: " + r.ml + "/1000 ml");
    }

    


    void interactCocina(Cocinas.Cocina c) {
    if (c == null) return;
    if (c.state == Cocinas.SITE) {
        if (g.cocinas.deposit(c, g.inv)) {
            if (c.state == Cocinas.BUILT) g.say("Cocina lista");
            return;
        }
        String falta = "";
        if (c.laminas < Cocinas.LAMINAS && g.inv.count[Inventory.LAMINA_PIEDRA] <= 0)
            falta += "laminas";
        if (c.stones < Cocinas.STONES && g.inv.count[Inventory.STONE] <= 0)
            falta += (falta.isEmpty() ? "" : ", ") + "piedras";
        if (!falta.isEmpty()) g.say("Te faltan: " + falta);
        return;
    }
    
    if (g.inv.hotItem == Inventory.MEAT_SMALL || g.inv.hotItem == Inventory.MEAT_BIG
            || g.inv.hotItem == Inventory.ANCA_RANA) {
        if (c.carnes.size() >= 6) { g.say("La plancha esta llena"); return; }
        int kind = (g.inv.hotItem == Inventory.MEAT_BIG) ? 1 : (g.inv.hotItem == Inventory.ANCA_RANA ? 2 : 0);
        float[] SU = {-0.30f, 0.30f, -0.30f, 0.30f, 0f, 0f};
        float[] SV = {-0.22f, -0.22f, 0.22f, 0.22f, 0f, 0f};
        int nn = c.carnes.size();
        c.carnes.add(new float[]{ SU[nn], SV[nn], 0f, kind, 0f, 1f });
        g.inv.count[g.inv.hotItem]--;
        g.inv.refreshHotItem();
        g.swing = 1f;
        playSoundAt(g.sPlaceWood, c.x, c.y + 0.5f, c.z, 0.55f, 1.05f + (g.rng.nextFloat() - 0.5f) * 0.08f);
        say("Carne sobre la plancha");
        return;
    }
    
    if (!c.carnes.isEmpty()) {
        float[] m = c.carnes.remove(c.carnes.size() - 1);
        int kind = (int) m[3];
        int st = (int) m[4];
        int id;
        if (kind == 2)      id = (st == 1) ? Inventory.ANCA_RANA_COCIDA : Inventory.ANCA_RANA;
        else if (st == 1)   id = (kind == 1) ? Inventory.MEAT_BIG_COOKED : Inventory.MEAT_SMALL_COOKED;
        else                id = (kind == 1) ? Inventory.MEAT_BIG : Inventory.MEAT_SMALL;
        g.inv.add(id, 1);
        g.bagPulse = 1f;
        say(Inventory.name(id));
        return;
    }
    
    Campfires.Fire f = c.fire;
    if (f == null) return;
    if (f.state == Campfires.BUILT) {
        if (g.fires.light(f, g.inv)) { g.say("Cocina encendida"); g.bagPulse = 1f; }
        else say(g.inv.torchState() == 1 ? "La antorcha esta apagada" : "Necesitas una antorcha encendida");
        return;
    }
    if (f.state == Campfires.LIT) {
        if (g.fires.addFuelStick(f, g.inv)) {
            say("Combustible agregado (+30s)");
            g.bagPulse = 1f;
            g.swing = 1f;
            playSoundAt(g.sPlaceWood, f.x, f.y + 0.5f, f.z, 0.55f, 1.10f + (g.rng.nextFloat() - 0.5f) * 0.08f);
        } else {
            if (g.inv.count[Inventory.STICK] <= 0) g.say("Necesitas palos");
            else say("La cocina ya esta llena");
        }
        return;
    }
    if (f.state == Campfires.SITE) g.say("Termina la fogata primero");
}

    
    void asarCarne(Cocinas.Cocina c) {
        if (c == null || c.state != Cocinas.BUILT) return;
        if (c.carnes.size() >= 6) { g.say("La plancha esta llena"); return; }
        int kind;
        if (g.inv.hotItem == Inventory.MEAT_BIG) kind = 1;
        else if (g.inv.hotItem == Inventory.MEAT_SMALL) kind = 0;
        else { g.say("Elegi la carne en la hotbar"); return; }
        float[] SLOTU = {-0.30f, 0.30f, -0.30f, 0.30f, 0f, 0f};
        float[] SLOTV = {-0.22f, -0.22f, 0.22f, 0.22f, 0f, 0f};
        int n = c.carnes.size();
        c.carnes.add(new float[]{ SLOTU[n], SLOTV[n], 0f, kind, 0f, 1f });
        if (kind == 1) g.inv.count[Inventory.MEAT_BIG]--; else g.inv.count[Inventory.MEAT_SMALL]--;
        g.swing = 1f;
        playSoundAt(g.sPlaceWood, c.x, c.y + 0.5f, c.z, 0.55f, 1.10f + (g.rng.nextFloat() - 0.5f) * 0.08f);
        say("Carne sobre la plancha");
    }

    

    void interactFire(Campfires.Fire f) {
        
        for (Cocinas.Cocina co : g.cocinas.list) {
            if (co.fire == f) { g.interactCocina(co); return; }
        }
        if (f.state == Campfires.SITE) {
            if (g.fires.deposit(f, g.inv)) {
                if (f.state == Campfires.BUILT) g.say("Fogata lista. Enciendela con una antorcha encendida");
                return;
            }
            boolean needS = f.sticks < Campfires.STICKS, needR = f.stones < Campfires.STONES;
            boolean noS = g.inv.count[Inventory.STICK] <= 0, noR = g.inv.count[Inventory.STONE] <= 0;
            if (needS && noS && (!needR || noR)) g.say(needR ? "Te faltan palos y piedras" : "Te faltan palos");
            else if (needR && noR) g.say("Te faltan piedras");
        } else if (f.state == Campfires.BUILT) {
            if (g.fires.light(f, g.inv)) { g.say("Fogata encendida"); g.bagPulse = 1f; }
            else say(g.inv.torchState() == 1 ? "La antorcha esta apagada" : "Necesitas una antorcha encendida");
        } else if (f.state == Campfires.LIT) {
            
            if (g.fires.addFuelStick(f, g.inv)) {
                say("Combustible agregado (+30s)");
                g.bagPulse = 1f;
                g.swing = 1f;
                playSoundAt(g.sPlaceWood, f.x, f.y + 0.5f, f.z, 0.55f, 1.10f + (g.rng.nextFloat() - 0.5f) * 0.08f);
            } else {
                if (g.inv.count[Inventory.STICK] <= 0) g.say("Necesitas palos");
                else say("La fogata ya esta llena");
            }
        }
    }

    
    void interactShelter(Shelters.Shelter sh) {
        if (sh.state == Shelters.SITE) {
            if (g.shelters.deposit(sh, g.inv)) {
                if (sh.state == Shelters.BUILT) { g.say("Refugio listo. Tocalo para dormir"); g.bagPulse = 1f; }
                return;
            }
            String falta = "";
            if (sh.sticks < Shelters.STICKS && g.inv.count[Inventory.STICK] <= 0) falta += "palos";
            if (sh.stones < Shelters.STONES && g.inv.count[Inventory.STONE] <= 0) falta += (falta.isEmpty() ? "" : ", ") + "piedras";
            if (sh.leaves < Shelters.LEAVES && g.inv.count[Inventory.BIG_LEAF] <= 0) falta += (falta.isEmpty() ? "" : ", ") + "hojas grandes";
            if (!falta.isEmpty()) g.say("Te faltan: " + falta);
        } else {
            startSleep();
        }
    }

    
    void interactAla(Aladelta.Glider al) {
        if (al == null) return;
        if (al.state == Aladelta.SITE) {
            if (g.aladelta.deposit(al, g.inv)) {
                if (al.state == Aladelta.BUILT) { g.say("Ala delta lista. Tocala para levantarla"); g.bagPulse = 1f; }
                return;
            }
            String falta = "";
            if (al.sticks < Aladelta.STICKS && g.inv.count[Inventory.STICK] <= 0) falta += "palos";
            if (al.leaves < Aladelta.LEAVES && g.inv.count[Inventory.BIG_LEAF] <= 0) falta += (falta.isEmpty() ? "" : ", ") + "hojas grandes";
            if (!falta.isEmpty()) g.say("Te faltan: " + falta);
            return;
        }
        if (g.carriedAla != null) {
            if (g.alaFlying) return;
            dropAla(false);
            return;
        }
        if (g.carryingKind >= 0) { g.say("Solta el tronco primero"); return; }
        if (g.grabbedCart != null) { g.say("Solta el carro primero"); return; }
        al.grabbed = true;
        g.carriedAla = al;
        g.say("Ala delta en la cabeza. Corre contra el viento para despegar");
    }

    
    void dropAla(boolean drop) {
        if (g.carriedAla == null) return;
        g.carriedAla.grabbed = false;
        g.carriedAla.x = g.playerPos.x;
        g.carriedAla.z = g.playerPos.z;
        g.carriedAla.y = g.terrainSurfaceAt(g.playerPos.x, g.playerPos.z, g.playerPos.y - g.PHY_EYE) + 0.02f;
        g.carriedAla.rot = g.yaw;
        g.carriedAla = null;
        g.alaFlying = false;
        g.alaVx = g.alaVy = g.alaVz = 0f;
        g.alaPitch = 0f;
        say("Ala delta soltada");
    }

    


    void interactCart(Carts.Cart c) {
        if (c.state == Carts.SITE) {
            if (g.carts.deposit(c, g.inv)) {
                if (c.state == Carts.BUILT) g.say("Carro listo. Agarra las manijas para llevarlo");
                return;
            }
            String falta = "";
            if (c.sticks < Carts.STICKS && g.inv.count[Inventory.STICK] <= 0) falta += "palos";
            if (c.stones < Carts.STONES && g.inv.count[Inventory.STONE] <= 0) falta += (falta.isEmpty() ? "" : ", ") + "piedras";
            if (!falta.isEmpty()) g.say("Te faltan: " + falta);
            return;
        }
        if (g.carryingKind >= 0) {
            if (g.carts.addLog(c, g.carryingKind)) {
                g.carryingKind = -1; g.carryT = 0f;
                playSoundAt(g.sPlaceWood, c.x, c.y + 0.5f, c.z, 0.7f, 0.9f + (g.rng.nextFloat() - 0.5f) * 0.1f);
                say("Tronco guardado (" + c.cargo.size() + "/" + Carts.MAX_CARGO + ")");
            } else g.say("El carro esta lleno");
            return;
        }
        
        say("Usa los botones de al lado para agarrar o sacar carga");
    }

    
    void grabOrReleaseCart() {
        if (g.grabbedCart != null) {
            g.grabbedCart.grabbed = false; g.grabbedCart = null;
            say("Carro soltado");
            return;
        }
        if (g.aimCart == null || g.aimCart.state != Carts.BUILT) return;
        if (g.carryingKind >= 0) { g.say("Solta el tronco primero"); return; }
        g.aimCart.grabbed = true;
        g.grabbedCart = g.aimCart;
        say("Carro agarrado. Usa el boton para soltarlo");
    }

    
    void takeFromCart(Carts.Cart c) {
        if (c.state != Carts.BUILT) return;
        if (g.carryingKind >= 0) { g.say("Ya llevas un tronco"); return; }
        int k = g.carts.takeLog(c);
        if (k < 0) { g.say("El carro esta vacio"); return; }
        g.carryingKind = k;
        g.uprightGhost = false;
        g.nbMode = g.NB_PLACE; g.placeKind = 2; g.ghostRot = g.yaw + 1.5708f;
        g.rotLId = g.rotRId = -1;
        say("Tronco en brazos (" + c.cargo.size() + "/" + Carts.MAX_CARGO + ")");
    }

    
    void updateGrabbedCart() {
        if (g.grabbedCart == null) return;
        if (g.grabbedCart.state != Carts.BUILT) {
            g.grabbedCart.grabbed = false; g.grabbedCart = null; return;
        }
        float fx = MathUtils.sin(g.yaw), fz = MathUtils.cos(g.yaw);
        g.grabbedCart.x = World.wrapP(g.playerPos.x + fx * 1.30f);
        g.grabbedCart.z = World.wrapP(g.playerPos.z + fz * 1.30f);
        g.grabbedCart.rot = -g.yaw;   
        g.grabbedCart.y = g.terrainSurfaceAt(g.grabbedCart.x, g.grabbedCart.z, g.playerPos.y - g.PHY_EYE);
        g.grabbedCart.vx = 0f; g.grabbedCart.vz = 0f;
    }

    
    void releaseCart() {
        if (g.grabbedCart != null) { g.grabbedCart.grabbed = false; g.grabbedCart = null; }
    }

    static float clamp01(float x) { return x < 0 ? 0 : (x > 1 ? 1 : x); }

    

    

    void updateWindEnv(float dt) {
        g.windEnvTimer -= dt;
        if (g.windEnvTimer > 0f) return;
        g.windEnvTimer = 0.5f;
        if (g.world == null) return;
        int px = (int) Math.floor(g.playerPos.x);
        int pz = (int) Math.floor(g.playerPos.z);
        int py = (int) Math.floor(g.playerPos.y);

        
        
        int covered = 0, total = 0, thickSum = 0;
        for (int dz = -2; dz <= 2; dz++)
        for (int dx = -2; dx <= 2; dx++) {
            total++;
            int firstSolid = -1;
            int wx = px + dx, wz = pz + dz;
            for (int y = py + 1; y < py + 30 && y < 255; y++) {
                if (g.world.blockAt(wx, y, wz) != 0) { firstSolid = y; break; }
            }
            if (firstSolid < 0) continue;
            covered++;
            int h = firstSolid;
            while (h < 255 && g.world.blockAt(wx, h, wz) != 0) h++;
            thickSum += (h - firstSolid);
        }
        float coverage = covered / (float) total;
        float avgThick = covered > 0 ? thickSum / (float) covered : 0f;
        g.windCeilAmt = coverage * Math.min(1f, avgThick / 8f);

        
        int treeCount = 0;
        for (int dz = -6; dz <= 6; dz += 2)
        for (int dx = -6; dx <= 6; dx += 2) {
            float wx = g.playerPos.x + dx, wz = g.playerPos.z + dz;
            float ps = g.world.propSurface(wx, wz);
            float ground = g.world.effectiveHeight((int) Math.floor(wx), (int) Math.floor(wz)) + 1f;
            if (ps > ground + 3f) treeCount++;
        }
        g.windTreeAmt = Math.min(1f, treeCount / 16f);

        
        float vegSum = 0f; int vegN = 0;
        for (int dz = -6; dz <= 6; dz += 2)
        for (int dx = -6; dx <= 6; dx += 2) {
            vegSum += g.world.foliageDensity(px + dx, pz + dz);
            vegN++;
        }
        g.windVegAmt = vegN > 0 ? vegSum / vegN : 0f;
    }

    void updateWeather(float dt) {
        g.weatherStep -= dt;
        if (g.weatherStep <= 0f) {
            g.weatherStep = 2f + g.rng.nextFloat() * 2.5f;
            g.temperature = clamp01(g.temperature + (g.rng.nextFloat() - 0.5f) * 0.06f);
            g.humidity    = clamp01(g.humidity    + (g.rng.nextFloat() - 0.5f) * 0.05f);
            g.airMoisture = clamp01(g.airMoisture + (g.rng.nextFloat() - 0.5f) * 0.08f);
        }
        boolean canRain = g.temperature > 0.35f && g.humidity > 0.55f && g.airMoisture > 0.55f;
        float target = canRain ? 1f : 0f;
        if (g.devMode && g.devLluviaMode == 1) target = 0f;   
        if (g.devMode && g.devLluviaMode == 2) target = 1f;   
        if (target > g.rainIntensity) g.rainIntensity = Math.min(target, g.rainIntensity + dt * 0.08f);   
        else                        g.rainIntensity = Math.max(target, g.rainIntensity - dt * 0.20f);   
        int bucket = (int)(g.rainIntensity * 4.99f);
        if (bucket != g.lastRainBucket) {
            g.lastRainBucket = bucket;
            boolean r = bucket > 0;
            if (r != g.raining) {
                g.raining = r;
                g.world.setRaining(r);
                g.rebuildAllLoaded();
            }
        }
    }

    
    void updateMiningDecay(float dt) {
        if (g.miningHit == null) return;
        g.timeSinceLastTap += dt;
        if (g.timeSinceLastTap < g.RECOVER_DELAY) return;
        g.miningT -= g.RECOVER_RATE * dt;
        if (g.miningT <= 0f) { g.miningT = 0f; g.miningHit = null; }
    }

    
    void rebuildAround(int wx, int wz) {
        int cx = g.wrapC(Math.floorDiv(wx, World.CSX));
        int cz = g.wrapC(Math.floorDiv(wz, World.CSZ));
        int lx = Math.floorMod(wx, World.CSX);
        int lz = Math.floorMod(wz, World.CSZ);
        g.rebuildChunk(cx, cz);
        if (lx == 0) g.rebuildChunk(g.wrapC(cx - 1), cz);
        if (lx == World.CSX - 1) g.rebuildChunk(g.wrapC(cx + 1), cz);
        if (lz == 0) g.rebuildChunk(cx, g.wrapC(cz - 1));
        if (lz == World.CSZ - 1) g.rebuildChunk(cx, g.wrapC(cz + 1));
        if (lx == 0 && lz == 0) g.rebuildChunk(g.wrapC(cx - 1), g.wrapC(cz - 1));
        if (lx == 0 && lz == World.CSZ - 1) g.rebuildChunk(g.wrapC(cx - 1), g.wrapC(cz + 1));
        if (lx == World.CSX - 1 && lz == 0) g.rebuildChunk(g.wrapC(cx + 1), g.wrapC(cz - 1));
        if (lx == World.CSX - 1 && lz == World.CSZ - 1) g.rebuildChunk(g.wrapC(cx + 1), g.wrapC(cz + 1));
    }

    void updateStats(float dt) {
        boolean fullK = g.kcal >= g.MAX_KCAL - 1f;
        boolean fullA = g.agua >= g.MAX_AGUA - 1f;
        float mult = 1f;
        if (g.sprint && (g.fwd != 0 || g.side != 0)) mult *= 2.0f;
        if (g.swing > 0.5f) mult *= 1.8f;
        if (fullK && fullA) mult *= 0.5f;
        g.kcal = Math.max(0f, g.kcal - 0.50f * mult * dt);
        g.agua = Math.max(0f, g.agua - 0.50f * mult * dt);
        if (g.kcal > 1000f && g.agua > 1000f && g.vida < g.MAX_VIDA) {
            g.vida = Math.min(g.MAX_VIDA, g.vida + 25f * dt);
            g.kcal = Math.max(0f, g.kcal - 5f * dt);
            g.agua = Math.max(0f, g.agua - 5f * dt);
        }
        float pctK = g.kcal / g.MAX_KCAL;
        float pctA = g.agua / g.MAX_AGUA;
        float dmgPS = 0f;
        if (g.kcal <= 0f && g.agua <= 0f) dmgPS = 1000f / 60f;
        else if (pctK <= 0.05f && pctA <= 0.05f) dmgPS = 400f / 60f;
        else if (pctK <= 0.10f && pctA <= 0.10f) dmgPS = 200f / 60f;
        else if (pctK <= 0.15f && pctA <= 0.15f) dmgPS = 100f / 60f;
        else if (pctK <= 0.20f || pctA <= 0.20f) dmgPS = 50f / 60f;
        if (dmgPS > 0f) g.vida = Math.max(0f, g.vida - dmgPS * dt);
    }

    public int comestibleEnMano () {
        int id = g.inv.hotItem;
        switch (id) {
            case Inventory.MEAT_SMALL: case Inventory.MEAT_BIG:
            case Inventory.MEAT_SMALL_COOKED: case Inventory.MEAT_BIG_COOKED:
            case Inventory.ANCA_RANA: case Inventory.ANCA_RANA_COCIDA:
            case Inventory.BROCHETA_CRUDA: case Inventory.BROCHETA_COCIDA: case Inventory.BROCHETA_QUEMADA:
            case Inventory.BERRY: case Inventory.LIZARD_MEAT:
            case Inventory.LATA: case Inventory.BARRITA:
                return id;
        }
        return -1;
    }

    float kcalDe(int id) {
        switch (id) {
            case Inventory.MEAT_SMALL:        return 90f;
            case Inventory.MEAT_SMALL_COOKED: return 180f;
            case Inventory.MEAT_BIG:          return 250f;
            case Inventory.MEAT_BIG_COOKED:   return 500f;
            case Inventory.ANCA_RANA:         return 100f;
            case Inventory.ANCA_RANA_COCIDA:  return 200f;
            case Inventory.BROCHETA_CRUDA:    return 200f;
            case Inventory.BROCHETA_COCIDA:   return 400f;
            case Inventory.BROCHETA_QUEMADA:  return 100f;
            case Inventory.BERRY:             return 50f;
            case Inventory.LIZARD_MEAT:       return 60f;
            case Inventory.LATA:              return 350f;
            case Inventory.BARRITA:           return 400f;
        }
        return 0f;
    }

    
    void aplicarDanioPorVelocidad(float v) {
        if (v <= 12.5f) return;
        float extra = v - 12.5f;
        float danio = 40f * extra;
        float lent  = 2f  * extra;
        recibirDanio(danio, g.playerPos.x, g.playerPos.z);
        g.danioSlowT = Math.max(g.danioSlowT, lent);
        playSoundAt(g.sHitDirt, g.playerPos.x, g.playerPos.y - 1.0f, g.playerPos.z, 0.9f, 0.7f);
    }

    
    void recibirDanio(float dmg, float fromX, float fromZ) {
        if (dmg <= 0f) return;
        if (g.vida <= 0f) return;
        g.vida = Math.max(0f, g.vida - dmg);
        g.dmgFlash = Math.min(1f, g.dmgFlash + dmg / 600f + 0.35f);
    }

    void comer() {
        int id = comestibleEnMano();
        if (id < 0) return;
        if (g.inv.count[id] <= 0) return;
        float k = kcalDe(id);
        g.inv.count[id]--;
        g.kcal = Math.min(g.MAX_KCAL, g.kcal + k);
        
        float aguaGanada = (id == Inventory.LATA) ? 400f : 0f;
        if (aguaGanada > 0f) g.agua = Math.min(g.MAX_AGUA, g.agua + aguaGanada);
        g.inv.refreshHotItem();
        g.swing = 1f;
        g.bagPulse = 1f;
        if (aguaGanada > 0f) g.say("+" + (int)k + " kcal, +" + (int)aguaGanada + " ml");
        else say("+" + (int)k + " kcal");
    }

    void beber() {
        if (g.inv.count[Inventory.CANTIMPLORA] <= 0) return;
        if (g.cantimploraMl <= 0) return;
        int q = Math.min(200, g.cantimploraMl);
        g.cantimploraMl -= q;
        g.agua = Math.min(g.MAX_AGUA, g.agua + q);
        g.swing = 1f;
        say("+" + q + " ml");
    }

    void recolectar() {
        if (g.aimRecolector == null) return;
        if (g.aimRecolector.state != Recolectores.BUILT) { g.say("Falta armarla"); return; }
        if (g.aimRecolector.ml <= 0) { g.say("Vacia"); return; }
        if (g.inv.count[Inventory.CANTIMPLORA] <= 0) { g.say("Necesitas la cantimplora"); return; }
        int libre = 2000 - g.cantimploraMl;
        int q = Math.min(libre, g.aimRecolector.ml);
        if (q <= 0) { g.say("Cantimplora llena"); return; }
        g.aimRecolector.ml -= q;
        g.cantimploraMl += q;
        g.swing = 1f;
        say("+" + q + " ml");
    }

    void startSleep() {
        if (g.SLEEP_ONLY_AT_NIGHT && g.dayAmt > 0.5f) { g.say("Todavia no tienes sueno. Espera a que anochezca"); return; }
        g.sleepPhase = 1; g.sleepT = 0f;
        releaseAll();
    }

    
    void updateSleep(float dt) {
        if (g.sleepPhase == 0) return;
        if (g.sleepPhase == 1) {
            g.sleepT += dt / 1.3f;
            if (g.sleepT >= 1f) {
                float skip = (((g.SLEEP_WAKE_TOD - g.tod) % 1f) + 1f) % 1f * g.DAY_SECONDS;
                g.tod = g.SLEEP_WAKE_TOD;
                g.playTime += skip;              
                g.slimes.list.clear();
                g.saveNow(false);
                g.sleepPhase = 2; g.sleepT = 0f;
                say("Amaneces descansado. Partida guardada");
            }
        } else {
            g.sleepT += dt / 2.2f;
            if (g.sleepT >= 1f) { g.sleepPhase = 0; g.sleepT = 0f; }
        }
    }

    void drawSleep() {
        if (g.sleepPhase == 0) return;
        float al = g.sleepPhase == 1 ? g.sleepT : MathUtils.clamp(1f - (g.sleepT - 0.25f) / 0.75f, 0f, 1f);
        al = g.smooth(0f, 1f, al);
        float w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        g.shapes.setProjectionMatrix(g.uiMatrix);
        g.shapes.begin(ShapeRenderer.ShapeType.Filled);
        g.shapes.setColor(0f, 0f, 0f, al);
        g.shapes.rect(0f, 0f, w, h);
        g.shapes.end();
        if (al > 0.6f) {
            g.batch.setProjectionMatrix(g.uiMatrix);
            g.batch.begin();
            g.txt("Zzz...", 0f, h * 0.5f + 20f, w, 3f, 0.8f, 0.8f, 0.92f, (al - 0.6f) / 0.4f, false);
            g.batch.end();
        }
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    
    
    void migrarSaveViejo() {
        try {
            java.io.File base = new java.io.File(Gdx.files.getLocalStoragePath());
            java.io.File viejo = new java.io.File(base, "umbratum_save.dat");
            java.io.File nuevo = SaveManager.datFile(base, 1);
            if (viejo.exists() && !nuevo.exists()) {
                viejo.renameTo(nuevo);
                java.io.File viejoBad = new java.io.File(base, "umbratum_save.dat.bad");
                if (viejoBad.exists()) viejoBad.renameTo(nuevo);
            }
        } catch (Throwable ignored) {}
    }

    SaveGame.Data readSave() {
        if (g.pendingNewGame) return null;              
        try {
            java.io.File base = new java.io.File(Gdx.files.getLocalStoragePath());
            java.io.File dst = SaveManager.datFile(base, g.pendingSaveSlot);
            java.io.File deco = SaveManager.decoFile(base, g.pendingSaveSlot);
            if (deco.exists()) {
                try { g.capsulas.restore(Gdx.files.absolute(deco.getAbsolutePath()).readBytes()); }
                catch (Throwable t) { g.capsulas.list.clear(); }
            } else {
                g.capsulas.list.clear();
            }
            
            java.io.File deco2 = SaveManager.deco2File(base, g.pendingSaveSlot);
            if (deco2.exists()) {
                try {
                    byte[] blob = Gdx.files.absolute(deco2.getAbsolutePath()).readBytes();
                    int off = 0;
                    while (off + 4 <= blob.length) {
                        int len = ((blob[off]&0xFF)<<24)|((blob[off+1]&0xFF)<<16)|((blob[off+2]&0xFF)<<8)|(blob[off+3]&0xFF);
                        off += 4;
                        if (len <= 0 || off + len > blob.length) break;
                        byte[] chunk = new byte[len];
                        System.arraycopy(blob, off, chunk, 0, len);
                        off += len;
                        
                        if (len >= 4) {
                            int mg = ((chunk[0]&0xFF)<<24)|((chunk[1]&0xFF)<<16)|((chunk[2]&0xFF)<<8)|(chunk[3]&0xFF);
                            if (mg == 0x554D5355) g.capsulasSum.restore(chunk);
                            else if (mg == 0x554D4553) g.escombrosMet.restore(chunk);
                        }
                    }
                } catch (Throwable t) { g.capsulasSum.list.clear(); g.escombrosMet.list.clear(); }
            } else {
                g.capsulasSum.list.clear();
                g.escombrosMet.list.clear();
            }
            if (!dst.exists()) return null;
            return SaveGame.decode(Gdx.files.absolute(dst.getAbsolutePath()).readBytes());
        } catch (Throwable t) {
            Gdx.app.error("save", "partida ilegible, empieza una nueva", t);
            return null;
        }
    }

    public void devUpdateStats(float dt) {
        g.devStatsT -= dt;
        if (g.devStatsT > 0f) return;
        g.devStatsT = 1f;
        
        try {
            byte[] buf = new byte[512];
            int n = 0;
            try (java.io.FileInputStream in = new java.io.FileInputStream("/proc/self/stat")) {
                n = in.read(buf);
            }
            if (n > 0) {
                String line = new String(buf, 0, n);
                int close = line.lastIndexOf(')');
                if (close > 0 && close + 2 < line.length()) {
                    String[] rest = line.substring(close + 2).trim().split("\\s+");
                    if (rest.length >= 13) {
                        long utime = Long.parseLong(rest[11]);
                        long stime = Long.parseLong(rest[12]);
                        long totalTicks = utime + stime;
                        long nowNanos = System.nanoTime();
                        if (g.devCpuLastTicks >= 0) {
                            long dTicks = totalTicks - g.devCpuLastTicks;
                            long dNanos = nowNanos - g.devCpuLastNanos;
                            if (dNanos > 0) {
                                float pct = (dTicks * 10_000_000f) / (float) dNanos;
                                g.devCpuPct += (pct - g.devCpuPct) * 0.5f;
                            }
                        }
                        g.devCpuLastTicks = totalTicks;
                        g.devCpuLastNanos = nowNanos;
                    }
                }
            }
        } catch (Throwable ignored) {}
        
        Runtime rt = Runtime.getRuntime();
        g.devRamHeapMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024);
        g.devRamHeapMaxMb = rt.maxMemory() / (1024 * 1024);
        try { g.devRamPssMb = android.os.Debug.getPss() / 1024; } catch (Throwable ignored) {}
        
        long verts = 0;
        for (int i = 0; i < g.MAX_CHUNKS; i++) if (g.meshes[i] != null) verts += g.meshes[i].getNumVertices();
        Mesh[] all = { g.bagMesh, g.slimeMesh, g.fireMesh, g.cocinaMesh, g.introMesh, g.capsulasMesh,
                       g.capsulasSumMesh, g.destellosMesh, g.escombrosMetMesh, g.frogMesh, g.tortugaMesh,
                       g.recMesh, g.brochetaMesh, g.shelterMesh, g.mushMesh, g.logMesh, g.fallMesh,
                       g.lanzaMesh, g.waterMesh, g.debrisMesh, g.windMesh, g.crittersMesh, g.deerMesh,
                       g.loboMesh, g.nativoMesh, g.alaMesh, g.cartMesh, g.cloudMesh, g.mapMesh, g.blockMesh, g.bodyMesh };
        for (Mesh m : all) if (m != null) verts += m.getNumVertices();
        g.devVramVerts = verts;
        g.devVramMb = (verts * 40L) / (1024 * 1024);
    }

    public void testSpawnCapsulaSuministro() {
        float x = g.playerPos.x, z = g.playerPos.z;
        g.world.digCrater(x, z, 6.5f, 3);
        g.escombrosMet.spawnAround(x, z, 4.5f, 10f, 6 + (int)(Math.random() * 4f), g.groundTerr);
        float sy = g.topSurfaceAt(x, z, Float.NaN);
        if (Float.isNaN(sy)) sy = g.playerPos.y;
        float yaw = (float) (Math.random() * 6.2831853);
        int kind = (int) (Math.random() * 3f);
        int n = 2 + (int) (Math.random() * 3f);
        g.capsulasSum.add(x, sy, z, yaw, kind, n);
        int cx = ((int) Math.floor(x)) >> 4, cz = ((int) Math.floor(z)) >> 4;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                g.rebuildChunk((cx + dx) & (World.CHUNKS - 1), (cz + dz) & (World.CHUNKS - 1), 1);
        say("Capsula + crater spawneados");
    }

    public void spawnDevEntity(int idx) {
        if (g.world == null) return;
        float fx = MathUtils.sin(g.yaw), fz = MathUtils.cos(g.yaw);
        float sx = World.wrapP(g.playerPos.x + fx * 3f);
        float sz = World.wrapP(g.playerPos.z + fz * 3f);
        
        float feetY = g.playerPos.y - g.PHY_EYE;
        float sy = g.topSurfaceAt(sx, sz, feetY + 0.5f);
        if (Float.isNaN(sy) || sy < 0f) {
            sy = g.world.effectiveHeight((int) Math.floor(sx) & World.WORLD_MASK,
                                       (int) Math.floor(sz) & World.WORLD_MASK);
        }
        switch (idx) {
            case 0:  g.slimes.spawnAt(sx, sy + 0.05f, sz); break;
            case 1:  { Deer.D d = g.deer.spawn(sx, sy, sz); if (d != null) d.yaw = g.yaw + (float) Math.PI; break; }
            case 2:  { Deer.D d = g.deer.spawn(sx, sy, sz); if (d != null) { d.male = true;  d.maturity = 1f;   d.yaw = g.yaw + (float) Math.PI; } break; }
            case 3:  { Deer.D d = g.deer.spawn(sx, sy, sz); if (d != null) { d.male = g.rng.nextBoolean(); d.maturity = 0.3f; d.yaw = g.yaw + (float) Math.PI; } break; }
            case 4:  g.critters.spawnRoach(sx, sy, sz, g.playerPos.x, g.playerPos.z); break;
            case 5:  g.critters.spawnLadybug(sx, sy + 0.5f, sz); break;
            case 6:  g.critters.spawnCentipede(sx, sy, sz, g.playerPos.x, g.playerPos.z); break;
            case 7:  g.critters.spawnFirefly(sx, sy + 1.5f, sz); break;
            case 8:  g.critters.spawnButterfly(sx, sy + 1.0f, sz); break;
            case 9:  g.critters.spawnLizard(sx, sy, sz); break;
            case 10: { Lobos.L l = g.lobos.spawn(sx, sy, sz); if (l != null) { l.male = true;  l.maturity = 1f;   l.yaw = g.yaw + (float) Math.PI; } break; }
            case 11: { Lobos.L l = g.lobos.spawn(sx, sy, sz); if (l != null) { l.male = false; l.maturity = 1f;   l.yaw = g.yaw + (float) Math.PI; } break; }
            case 12: { Lobos.L l = g.lobos.spawn(sx, sy, sz); if (l != null) { l.male = g.rng.nextBoolean(); l.maturity = 0.3f; l.yaw = g.yaw + (float) Math.PI; } break; }
            case 13: g.fires.add(sx, sy, sz, g.yaw); break;
            case 14: g.shelters.add(sx, sy, sz, g.yaw); break;
            case 15: g.carts.add(sx, sy, sz, g.yaw); break;
            case 16: g.aladelta.add(sx, sy, sz, g.yaw); break;
            case 17: g.logs.add(sx, sy, sz, g.yaw); break;
            case 18: {  
                g.logs.gref = sy; g.logs.capTop = sy + 0.55f;
                float ly2 = g.logs.supportY(sx, sz, g.yaw, Logs.KIND_PLANK_FULL, false, g.groundTerr, g.logs.list);
                g.logs.gref = Float.NaN; g.logs.capTop = Float.POSITIVE_INFINITY;
                g.logs.add(sx, ly2, sz, g.yaw, Logs.KIND_PLANK_FULL);
                break;
            }
            case 19: {  
                g.logs.gref = sy; g.logs.capTop = sy + 0.55f;
                float ly2 = g.logs.supportY(sx, sz, g.yaw, Logs.KIND_PLANK_HALF, false, g.groundTerr, g.logs.list);
                g.logs.gref = Float.NaN; g.logs.capTop = Float.POSITIVE_INFINITY;
                g.logs.add(sx, ly2, sz, g.yaw, Logs.KIND_PLANK_HALF);
                break;
            }
            case 20: {  
                g.logs.gref = sy; g.logs.capTop = sy + 0.55f;
                float ly2 = g.logs.supportY(sx, sz, g.yaw, Logs.KIND_PLANK_QUARTER, false, g.groundTerr, g.logs.list);
                g.logs.gref = Float.NaN; g.logs.capTop = Float.POSITIVE_INFINITY;
                g.logs.add(sx, ly2, sz, g.yaw, Logs.KIND_PLANK_QUARTER);
                break;
            }
            case 21: {  
                float ly2 = g.logs.supportY(sx, sz, g.yaw, Logs.KIND_HALF, false, g.groundTerr, g.logs.list);
                g.logs.add(sx, ly2, sz, g.yaw, Logs.KIND_HALF);
                break;
            }
            case 22: {  
                float ly2 = g.logs.supportY(sx, sz, g.yaw, Logs.KIND_QUARTER, false, g.groundTerr, g.logs.list);
                g.logs.add(sx, ly2, sz, g.yaw, Logs.KIND_QUARTER);
                break;
            }
            case 23: {  
                
                float fy = g.terrainSurfaceAt(sx, sz, sy + 0.5f);
                if (Float.isNaN(fy)) fy = sy;
                Frogs.Frog fr = g.frogs.spawn(sx, fy, sz);
                if (fr != null) fr.yaw = g.yaw + (float) Math.PI;
                break;
            }
            case 24: {  
                Campfires.Fire f = g.fires.add(sx, sy, sz, g.yaw);
                f.state = Campfires.LIT;
                f.sticks = Campfires.STICKS;
                f.stones = Campfires.STONES;
                Cocinas.Cocina co = g.cocinas.add(sx, sy, sz, g.yaw, f);
                co.state = Cocinas.BUILT;
                co.laminas = Cocinas.LAMINAS;
                co.stones = Cocinas.STONES;
                f.cocinada = true;
                break;
            }
            case 25: g.capsulas.add(sx, sy, sz, g.yaw); break;   
            case 26: { Tortugas.T tg = g.tortugas.spawn(sx, sy, sz); if (tg != null) tg.yaw = g.yaw + (float) Math.PI; break; }
            case 27: { Recolectores.Rec rr = g.recolectores.add(sx, sy, sz); rr.state = Recolectores.BUILT;
                       rr.caparazones = Recolectores.CAPARAZONES; rr.palosLargos = Recolectores.PALOS_LARGOS;
                       rr.ml = Recolectores.MAX_ML; break; }
            case 28: {  
                Deer.D d = g.deer.spawn(sx, sy, sz);
                if (d != null) { d.dead = true; d.deadT = 0f; d.harvestLeft = 20; d.hp = 0f; d.yaw = g.yaw + (float) Math.PI; }
                break;
            }
            case 29: {  
                Lobos.L l = g.lobos.spawn(sx, sy, sz);
                if (l != null) { l.dead = true; l.stateT = 0f; l.harvestLeft = 20; l.hp = 0f; l.yaw = g.yaw + (float) Math.PI; }
                break;
            }
            case 30: {  
                Tortugas.T t = g.tortugas.spawn(sx, sy, sz);
                if (t != null) { t.dead = true; t.deadT = 0f; t.harvestLeft = 20; t.hp = 0f; t.yaw = g.yaw + (float) Math.PI; }
                break;
            }
            case 31: {  
                int devId = -1000 - (int)(System.nanoTime() & 0xFFFFF);
                g.medusas.add(devId, sx, sy + 2.0f, sz, g.yaw);
                break;
            }
            case 32: {  
                Slimes.Slime sl = g.slimes.spawnAt(sx, sy + 0.05f, sz);
                if (sl != null) { sl.gigante = true; sl.hp = Slimes.HP * 4f; sl.yaw = g.yaw + (float) Math.PI; }
                break;
            }
            case 33: {  
                Nativos.N nn = g.nativos.spawn(sx, sy, sz);
                if (nn != null) { nn.male = true; nn.maturity = 1f; nn.yaw = g.yaw + (float) Math.PI; }
                break;
            }
            case 34: {  
                Nativos.N nn = g.nativos.spawn(sx, sy, sz);
                if (nn != null) { nn.male = false; nn.maturity = 1f; nn.yaw = g.yaw + (float) Math.PI; }
                break;
            }
            case 35: {  
                Nativos.N nn = g.nativos.spawn(sx, sy, sz);
                if (nn != null) { nn.male = g.rng.nextBoolean(); nn.maturity = 0.3f; nn.yaw = g.yaw + (float) Math.PI; }
                break;
            }
            case 36: {  
                Nativos.N nn = g.nativos.spawn(sx, sy, sz);
                if (nn != null) { nn.dead = true; nn.stateT = 0f; nn.harvestLeft = 20; nn.hp = 0f; nn.yaw = g.yaw + (float) Math.PI; }
                break;
            }
            case 37: {  // tribu nativa completa con campamento (si hay lugar; pide 80 bloques libres de otras tribus)
                if (g.worldAI != null) {
                    com.lexus.umbratum.entitys.WorldAI.Herd th = g.worldAI.seedNativoTribeAt(
                        (int) Math.floor(sx) & World.WORLD_MASK, (int) Math.floor(sz) & World.WORLD_MASK, 5);
                    say(th != null ? "Tribu fundada aca" : "No se pudo: hay otra tribu a menos de 80 bloques o no hay terreno");
                }
                break;
            }
        }
        g.devSpawnListOpen = false;
        say("Spawn: " + g.DEV_SPAWN_NAMES[idx]);
    }

    public void teleportDevToCave(float[] info) {
        if (g.world == null || info == null) return;
        float wx = World.wrapP(info[0]);
        float wz = World.wrapP(info[2]);
        float wy = info[1];
        g.playerPos.set(wx, wy + g.PHY_EYE, wz);
        g.hvx = 0f; g.hvz = 0f; g.vy = 0f;
        g.pOnGround = false;
        if (g.pbody != null) {
            g.pbody.x = wx; g.pbody.z = wz; g.pbody.feet = wy;
            g.pbody.vy = 0f; g.pbody.hvx = 0f; g.pbody.hvz = 0f;
        }
        say("TP cueva " + (int) wx + "," + (int) wz);
    }

    public void buildTestPlatform() {
        if (g.world == null) return;
        int cx = (int) Math.floor(g.playerPos.x);
        int cz = (int) Math.floor(g.playerPos.z);
        int feetBlock = (int) Math.floor(g.playerPos.y - g.PHY_EYE);
        int y = feetBlock - 1;                        
        if (y < 1) y = 1;
        if (y > 253) y = 253;
        int placed = g.world.buildStonePlatform(cx, cz, y, 64);
        
        float newY = y + 1 + g.PHY_EYE;
        g.playerPos.y = newY;
        g.vy = 0f; g.hvx = 0f; g.hvz = 0f;
        g.pOnGround = false;
        if (g.pbody != null) {
            g.pbody.x = g.playerPos.x; g.pbody.z = g.playerPos.z; g.pbody.feet = y + 1;
            g.pbody.vy = 0f; g.pbody.hvx = 0f; g.pbody.hvz = 0f;
        }
        
        int minCx = g.wrapC(Math.floorDiv(cx - 32, World.CSX));
        int maxCx = g.wrapC(Math.floorDiv(cx + 31, World.CSX));
        int minCz = g.wrapC(Math.floorDiv(cz - 32, World.CSZ));
        int maxCz = g.wrapC(Math.floorDiv(cz + 31, World.CSZ));
        int n = 0;
        for (int ccx = minCx; ; ccx = g.wrapC(ccx + 1)) {
            for (int ccz = minCz; ; ccz = g.wrapC(ccz + 1)) {
                g.rebuildChunk(ccx, ccz, 0);
                n++;
                if (ccz == maxCz) break;
            }
            if (ccx == maxCx) break;
        }
        say("Plataforma: " + placed + " bloques, " + n + " chunks");
    }

    public void renderLoading() {
        Gdx.gl.glClearColor(0.05f, 0.05f, 0.08f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);

        float dtR = Math.min(Gdx.graphics.getDeltaTime(), 0.05f);
        int loaded = 0;
        if (g.world != null) { g.processUploads(4); loaded = g.loadingLoaded(); }

        
        
        float loadCap = g.world != null ? 1f : (g.loadingWorld != null ? g.loadingWorld.prewarmProgress : 0f);
        g.loadShown = Math.min(loadCap, g.loadShown + dtR / 1.5f);

        int w = Gdx.graphics.getWidth();
        int h = Gdx.graphics.getHeight();
        float barW = w * 0.6f;
        float barH = 24f;
        float bx = (w - barW) * 0.5f;
        float by = (h - barH) * 0.5f;

        g.uiMatrix.setToOrtho2D(0, 0, w, h);
        g.shapes.setProjectionMatrix(g.uiMatrix);
        Gdx.gl.glDisable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glDisable(GL20.GL_CULL_FACE);
        g.shapes.begin(ShapeRenderer.ShapeType.Filled);
        g.shapes.setColor(0.15f, 0.15f, 0.18f, 1f);
        g.shapes.rect(bx, by, barW, barH);
        g.shapes.setColor(0.72f, 0.72f, 0.78f, 1f);
        g.shapes.rect(bx, by, barW * g.loadShown, barH);
        g.shapes.end();

        if (g.world != null && loaded >= g.LOAD_TOTAL && g.loadShown >= 1f) {
            g.state = GameLogics.State.PLAYING;
            if (g.worldAI == null && g.world != null) {
                g.worldAI = new WorldAI(g.worldSeed, g.world);
                g.worldAI.setFocus(g.playerPos.x, g.playerPos.z);
                g.worldAI.setTimeOfDay(g.tod);   
                if (g.pendingWorldAISnapshot != null && g.pendingWorldAISnapshot.length > 0) {
                    g.worldAI.restoreSnapshot(g.pendingWorldAISnapshot);
                    g.pendingWorldAISnapshot = null;
                }
                g.worldAI.start();
                
                
                
                if (!g.worldAI.hasWolfHerdNear(World.MTN_X, World.MTN_Z - 140, 40)) {
                    g.worldAI.seedWolfPackAt(World.MTN_X, World.MTN_Z - 140, 5);
                }
                
                int total = g.world.caveCount();
                int nuevas = 0, existentes = 0;
                for (int i = 0; i < total; i++) {
                    float[] info = g.world.caveInfo(i);
                    if (info == null) continue;
                    int cx = (int) info[0], cz = (int) info[2];
                    if (g.worldAI.hasWolfHerdNear(cx, cz, 40)) { existentes++; continue; }
                    WorldAI.Herd h2 = g.worldAI.seedWolfPackAtRaw(cx, cz, 4);
                    if (h2 != null) nuevas++;
                }
                android.util.Log.i("umbratum", "lobos: " + existentes + " manadas ya estaban, " + nuevas + " sembradas nuevas (de " + total + " cuevas)");
            }
            if (g.introPendiente && g.intro == null) {
                g.introPendiente = false;
                
                g.intro = new IntroCinematic(g);
                g.introSnd = 0;
            }
        }
    }

    public void teleportDevTo(float wx, float wz) {

        if (g.world == null) return;
        wx = World.wrapP(wx);
        wz = World.wrapP(wz);
        int ix = (int) Math.floor(wx) & World.WORLD_MASK;
        int iz = (int) Math.floor(wz) & World.WORLD_MASK;
        float[] cave = g.world.caveAt(ix, iz);
        float targetY;
        String tag;
        if (cave != null) {
            wx = cave[0]; wz = cave[2];
            targetY = cave[1] + g.PHY_EYE;
            tag = "cueva";
        } else {
            float top = g.topSurfaceAt(wx, wz);
            if (Float.isNaN(top) || top < 0f) top = g.world.effectiveHeight(ix, iz) + 1f;
            targetY = top + g.PHY_EYE;
            tag = "superficie";
        }
        g.playerPos.set(wx, targetY, wz);
        g.hvx = 0f; g.hvz = 0f; g.vy = 0f;
        g.pOnGround = false;
        if (g.pbody != null) {
            g.pbody.x = wx; g.pbody.z = wz; g.pbody.feet = targetY - g.PHY_EYE;
            g.pbody.vy = 0f; g.pbody.hvx = 0f; g.pbody.hvz = 0f;
        }
        say("TP " + tag + " " + (int) wx + "," + (int) wz);
        }

}
