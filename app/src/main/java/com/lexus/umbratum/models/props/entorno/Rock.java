package com.lexus.umbratum.models.props.entorno;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;

import com.lexus.umbratum.models.MeshBuilder;


public final class Rock {
    private Rock() {}
    private static final float[] ROCKCOL = {0.47f, 0.46f, 0.44f};

    
    public static void build(MeshBuilder mb, float x, float z, float baseY, float r, float ry, int salt, float mossy, float tone) {
        mb.setT(x, baseY, z, mb.hf(salt, 5) * 6.2832f);
        float sx = 1f + (mb.hf(salt, 6) - 0.5f) * 0.45f, sz = 1f + (mb.hf(salt, 7) - 0.5f) * 0.45f;
        float tn = tone * (0.88f + 0.24f * mb.hf(salt, 8));
        float[] base = {ROCKCOL[0] * tn, ROCKCOL[1] * tn, ROCKCOL[2] * tn};
        mb.mossAmt = mossy;
        mb.emitBlob(0, ry * 0.2f, 0, r * sx, ry, r * sz, 0.27f, 1, salt, base, 0.12f, 0.72f, 1.0f);
        mb.mossAmt = 0f;
    }

}
