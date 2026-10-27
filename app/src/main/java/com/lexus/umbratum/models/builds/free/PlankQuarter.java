package com.lexus.umbratum.models.builds.free;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.GameLogics;

import com.lexus.umbratum.logica.mundo.Logs;
public final class PlankQuarter {
    private PlankQuarter() {}
    public static final float LEN = Logs.LEN * 0.25f, RAD = Logs.RAD;

    public static void draw(MeshBuf mb, float cx, float cy, float cz, float yaw, boolean upright,
                            int seed, boolean ghost, float gr, float gg, float gb) {
        LogFull.draw(mb, cx, cy, cz, yaw, upright, RAD, LEN, seed, ghost, gr, gg, gb, true);   
    }
}
