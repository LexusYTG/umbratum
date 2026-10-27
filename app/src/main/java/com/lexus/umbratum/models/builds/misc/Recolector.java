package com.lexus.umbratum.models.builds.misc;
import com.lexus.umbratum.models.MeshBuf;


public final class Recolector {
    private final MeshBuf mb;
    public Recolector(MeshBuf mb) { this.mb = mb; }

    static final float[] WOOD     = {0.55f, 0.37f, 0.20f, 1f};
    static final float[] WOOD_DK  = {0.38f, 0.25f, 0.13f, 1f};
    static final float[] STONE    = {0.52f, 0.50f, 0.44f, 1f};
    static final float[] STONE_DK = {0.34f, 0.32f, 0.28f, 1f};
    static final float[] WATER_TOP = {0.35f, 0.62f, 0.90f, 1f};
    static final float[] GHOST_OK  = {0.35f, 0.90f, 1.00f, 1f};
    static final float[] GHOST_BAD = {1.00f, 0.25f, 0.25f, 1f};

    
    private void palo(float x, float y, float z, float cr, float cg, float cb, boolean em) {
        
        mb.box(x, y + 0.525f, z, 0.05f, 0.525f, 0.05f, 0f, cr, cg, cb, em);
    }
    private void travesanos(float x, float y, float z, float cr, float cg, float cb, boolean em) {
        float yy = y + 1.02f;
        mb.box(x,         yy, z - 0.55f, 0.60f, 0.025f, 0.025f, 0f, cr, cg, cb, em);
        mb.box(x,         yy, z + 0.55f, 0.60f, 0.025f, 0.025f, 0f, cr, cg, cb, em);
        mb.box(x - 0.55f, yy, z,         0.025f, 0.025f, 0.60f, 0f, cr, cg, cb, em);
        mb.box(x + 0.55f, yy, z,         0.025f, 0.025f, 0.60f, 0f, cr, cg, cb, em);
    }
    
    private void vasija(float x, float y, float z, float rExt, float rInt, float h, float cr, float cg, float cb, boolean em) {
        final int SEG = 16;
        for (int i = 0; i < SEG; i++) {
            float a0 = (float)(i * 6.2832 / SEG);
            float a1 = (float)((i + 1) * 6.2832 / SEG);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            
            mb.quad(x + c0 * rExt, y + h, z + s0 * rExt,
                    x + c1 * rExt, y + h, z + s1 * rExt,
                    x + c1 * rInt, y + h, z + s1 * rInt,
                    x + c0 * rInt, y + h, z + s0 * rInt,
                    0, 1, 0, cr * 1.08f, cg * 1.08f, cb * 1.08f, em);
            
            mb.quad(x + c0 * rExt, y + h, z + s0 * rExt,
                    x + c1 * rExt, y + h, z + s1 * rExt,
                    x + c1 * (rExt * 0.55f), y, z + s1 * (rExt * 0.55f),
                    x + c0 * (rExt * 0.55f), y, z + s0 * (rExt * 0.55f),
                    c0, 0.15f, s0, cr, cg, cb, em);
            
            mb.quad(x + c0 * rInt, y + h, z + s0 * rInt,
                    x + c0 * (rInt * 0.45f), y + h * 0.25f, z + s0 * (rInt * 0.45f),
                    x + c1 * (rInt * 0.45f), y + h * 0.25f, z + s1 * (rInt * 0.45f),
                    x + c1 * rInt, y + h, z + s1 * rInt,
                    -c0, 0.35f, -s0, cr * 0.72f, cg * 0.72f, cb * 0.72f, em);
        }
        
        for (int i = 0; i < SEG; i++) {
            float a0 = (float)(i * 6.2832 / SEG);
            float a1 = (float)((i + 1) * 6.2832 / SEG);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float rb = rInt * 0.45f;
            mb.tri(x, y + h * 0.25f, z,
                   x + c0 * rb, y + h * 0.25f, z + s0 * rb,
                   x + c1 * rb, y + h * 0.25f, z + s1 * rb,
                   0, 1, 0, cr * 0.55f, cg * 0.55f, cb * 0.55f, em);
        }
    }
    private void agua(float x, float y, float z, float r, float time) {
        final int SEG = 16;
        for (int i = 0; i < SEG; i++) {
            float a0 = (float)(i * 6.2832 / SEG);
            float a1 = (float)((i + 1) * 6.2832 / SEG);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float y0 = y + (float)Math.sin(time * 1.5f + i * 0.7f) * 0.008f;
            float y1 = y + (float)Math.sin(time * 1.5f + (i + 1) * 0.7f) * 0.008f;
            mb.tri(x, y0, z,
                   x + c0 * r, y0, z + s0 * r,
                   x + c1 * r, y1, z + s1 * r,
                   0, 1, 0, WATER_TOP[0], WATER_TOP[1], WATER_TOP[2], false);
        }
    }
    private void caparazonSuelto(float x, float y, float z, float cr, float cg, float cb, boolean em) {
        
        mb.blob(x, y + 0.16f, z, 0.55f, 0.16f, 0.55f, 0.03f, 1, 950, cr, cg, cb, 0.55f, 1.0f, em);
        for (int i = 0; i < 10; i++) {
            float a = (float)(i * 6.2832 / 10);
            mb.box(x + (float)Math.cos(a) * 0.50f, y + 0.10f, z + (float)Math.sin(a) * 0.50f,
                   0.04f, 0.025f, 0.04f, 0f, cr * 1.2f, cg * 1.2f, cb * 1.2f, em);
        }
    }

    
    public void draw(float x, float y, float z, int ml, int caparazones, int palos, boolean site,
                     boolean ghost, boolean gValid, float time) {

        if (ghost) {
            float[] c = gValid ? GHOST_OK : GHOST_BAD;
            for (int i = 0; i < 4; i++) {
                float a = (float)(i * 6.2832 / 4 + 0.78);
                palo(x + (float)Math.cos(a) * 0.55f, y, z + (float)Math.sin(a) * 0.55f, c[0], c[1], c[2], true);
            }
            travesanos(x, y, z, c[0], c[1], c[2], true);
            vasija(x, y + 0.90f, z, 0.80f, 0.62f, 0.32f, c[0], c[1], c[2], true);
            return;
        }

        if (site) {
            
            for (int i = 0; i < 4; i++) {
                if (i < palos) {
                    float a = (float)(i * 6.2832 / 4 + 0.78);
                    palo(x + (float)Math.cos(a) * 0.55f, y, z + (float)Math.sin(a) * 0.55f,
                         WOOD[0], WOOD[1], WOOD[2], false);
                }
            }
            
            if (caparazones >= 1) {
                caparazonSuelto(x + 1.05f, y, z, 0.34f, 0.42f, 0.24f, false);
            }
            
            boolean cuatroPalos = palos >= 4;
            if (cuatroPalos) {
                travesanos(x, y, z, WOOD_DK[0], WOOD_DK[1], WOOD_DK[2], false);
            } else {
                travesanos(x, y, z, GHOST_OK[0], GHOST_OK[1], GHOST_OK[2], true);
            }
            
            if (cuatroPalos && caparazones >= 1) {
                vasija(x, y + 0.90f, z, 0.80f, 0.62f, 0.32f, STONE[0], STONE[1], STONE[2], false);
            } else {
                vasija(x, y + 0.90f, z, 0.80f, 0.62f, 0.32f,
                       GHOST_OK[0] * 0.7f, GHOST_OK[1] * 0.7f, GHOST_OK[2] * 0.7f, true);
            }
            return;
        }

        
        for (int i = 0; i < 4; i++) {
            float a = (float)(i * 6.2832 / 4 + 0.78);
            palo(x + (float)Math.cos(a) * 0.55f, y, z + (float)Math.sin(a) * 0.55f, WOOD[0], WOOD[1], WOOD[2], false);
        }
        travesanos(x, y, z, WOOD_DK[0], WOOD_DK[1], WOOD_DK[2], false);
        vasija(x, y + 0.90f, z, 0.80f, 0.62f, 0.32f, STONE[0], STONE[1], STONE[2], false);
        
        if (ml > 0) {
            float nivel = Math.min(1f, ml / 1000f);
            float rWater = 0.60f * (float)Math.sqrt(nivel);
            float yWater = y + 0.90f + 0.08f + 0.10f * nivel;
            agua(x, yWater, z, rWater, time);
        }
    }
}
