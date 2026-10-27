package com.lexus.umbratum.models.props.entorno;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;

import com.lexus.umbratum.models.MeshBuilder;


public final class Stump {
    private Stump() {}
    private static final float[] BARK = MeshBuilder.BARK;
    private static final float[] CUT = {0.72f, 0.57f, 0.36f};    

    
    public static void build(MeshBuilder mb, int ci, int cj, float[] o) {
        float r = o[5];
        mb.setT(o[0], o[2], o[1], mb.rnd(ci, cj, 40) * 6.2832f);
        float[] ys = {-1.5f, 0f, 0.28f, 0.50f};
        float[] rs = {r * 1.35f, r * 1.30f, r * 1.12f, r * 1.05f};
        float[] xs = new float[4], zs = new float[4];
        mb.mossAmt = 0f;
        mb.emitTube(xs, ys, zs, rs, 4, 7, mb.rnd(ci, cj, 43) * 6f, 100, BARK, 0.15f, 0.50f, 1.0f, 3.0f, false);
        int N = 7;
        float rot = mb.rnd(ci, cj, 43) * 6f;
        for (int i = 0; i < N; i++) {                 
            float a0 = rot + i * 6.2831853f / N, a1 = rot + (i + 1) * 6.2831853f / N;
            mb.setColV(CUT, 1f, 0.10f, mb.hf(i, 777 + ci));
            mb.ptri((float) Math.cos(a0) * rs[3], 0.50f, (float) Math.sin(a0) * rs[3],
                 (float) Math.cos(a1) * rs[3], 0.50f, (float) Math.sin(a1) * rs[3],
                 0f, 0.52f, 0f, 0f, 0.2f, 0f, 1f);
        }
    }

}
