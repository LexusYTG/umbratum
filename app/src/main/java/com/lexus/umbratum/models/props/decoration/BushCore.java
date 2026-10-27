package com.lexus.umbratum.models.props.decoration;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;

import com.lexus.umbratum.models.MeshBuilder;


final class BushCore {
    private BushCore() {}
    private static final float[] BUSH = {0.22f, 0.47f, 0.17f};

    static void build(MeshBuilder mb, int ci, int cj, float[] o, float[] fc) {
        float s = o[3];
        mb.setT(o[0], o[2], o[1], mb.rnd(ci, cj, 77) * 6.2832f);
        mb.groundLeaf = true;
        int nb = 3 + (mb.rnd(ci, cj, 78) < 0.5f ? 1 : 0);
        float g = 0.88f + mb.rnd(ci, cj, 79) * 0.3f;
        float[] base = {BUSH[0] * (0.9f + mb.rnd(ci, cj, 80) * 0.25f), BUSH[1] * g, BUSH[2]};
        mb.mossAmt = 0f;
        float[] bxs = new float[nb], bys = new float[nb], bzs = new float[nb], brs = new float[nb];
        for (int b = 0; b < nb; b++) {
            float ang = b * 6.2832f / nb + mb.rnd(ci, cj, 83) * 6f;
            float d = (b == 0) ? 0f : 0.75f * s;
            float rr = (0.55f + mb.rnd(ci, cj, 84 + b) * 0.3f) * s;
            bxs[b] = (float) Math.cos(ang) * d; bzs[b] = (float) Math.sin(ang) * d;
            brs[b] = rr; bys[b] = rr * 0.55f - 0.1f;
            mb.leafMode = true; mb.emitBlobLeaf(bxs[b], bys[b], bzs[b], rr, rr * 0.78f, rr, 0.18f, 1, 500 + b * 13 + ci, base, 0.12f, 0.6f, 1.0f); mb.leafMode = false;
        }
        if (fc != null) {
            
            boolean prevBio = mb.biolum;
            boolean prevLeaf = mb.leafMode;
            boolean prevGround = mb.groundLeaf;
            mb.biolum = true;
            mb.leafMode = true;
            mb.groundLeaf = true;
            for (int q = 0; q < 6; q++) {
                int b = q % nb;
                float ang = mb.hf(q, ci * 7 + cj) * 6.2832f;
                float el = 0.35f + mb.hf(q, cj * 5 + ci) * 0.5f;
                float cxz = (float) Math.sqrt(1f - el * el);
                float px = bxs[b] + (float) Math.cos(ang) * cxz * brs[b] * 0.98f;
                float pz = bzs[b] + (float) Math.sin(ang) * cxz * brs[b] * 0.98f;
                float py = bys[b] + el * brs[b] * 0.78f * 0.98f;
                mb.emitBlob(px, py, pz, 0.12f, 0.12f, 0.12f, 0f, 0, 900 + q, fc, 0.05f, 0.9f, 1.0f);
            }
            mb.biolum = prevBio;
            mb.leafMode = prevLeaf;
            mb.groundLeaf = prevGround;
        }
    }

}
