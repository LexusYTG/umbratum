package com.lexus.umbratum.models.items;
import com.lexus.umbratum.models.MeshBuf;

import com.lexus.umbratum.models.HandBuilder;


public final class TabletaDev {
    private TabletaDev() {}

    private static final float[] FRAME  = {0.16f, 0.17f, 0.20f, 1f};
    private static final float[] FRAME2 = {0.24f, 0.26f, 0.30f, 1f};
    private static final float[] SCR_A  = {0.20f, 0.45f, 0.80f, 1f};
    private static final float[] SCR_B  = {0.40f, 0.85f, 0.75f, 1f};
    private static final float[] BTN    = {0.85f, 0.30f, 0.20f, 1f};
    private static final float[] LED    = {0.95f, 0.65f, 0.15f, 1f};

    private static final float HW = 0.09f;   
    private static final float HH = 0.12f;   
    private static final float HD = 0.010f;  

    
    public static void inHand(HandBuilder hb, float x, float y, float z) {
        
        hb.limb(x, y - HH, z, x, y + HH, z, 1f, 0f, 0f,
                HD * 2f, HW * 2f, HD * 2f, HW * 2f,
                FRAME, FRAME2, false);
        
        hb.limb(x, y - HH * 0.82f, z - HD * 1.05f,
                x, y + HH * 0.82f, z - HD * 1.05f, 1f, 0f, 0f,
                0.004f, HW * 1.55f, 0.004f, HW * 1.55f,
                SCR_A, SCR_B, true);
        
        hb.limb(x, y - HH * 0.96f, z - HD * 1.05f,
                x, y - HH * 0.90f, z - HD * 1.05f, 1f, 0f, 0f,
                0.004f, 0.035f, 0.004f, 0.035f,
                BTN, BTN, false);
        
        hb.limb(x - HW * 0.78f, y + HH * 0.92f, z - HD * 1.05f,
                x - HW * 0.66f, y + HH * 0.92f, z - HD * 1.05f, 1f, 0f, 0f,
                0.004f, 0.012f, 0.004f, 0.012f,
                LED, LED, true);
    }

    
    public static void onGround(MeshBuf mb, float x, float y, float z, float yaw, float var, float sc) {
        float hw = HW * sc, hh = HH * sc, hd = HD * sc;
        mb.box(x, y + hd, z, hw, hd, hh, yaw, FRAME[0], FRAME[1], FRAME[2], false);
        mb.box(x, y + hd * 2f, z, hw * 0.82f, 0.002f * sc, hh * 0.82f, yaw,
               SCR_B[0], SCR_B[1], SCR_B[2], true);
    }
}
