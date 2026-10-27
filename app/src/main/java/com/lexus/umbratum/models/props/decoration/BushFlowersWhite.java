package com.lexus.umbratum.models.props.decoration;
import com.lexus.umbratum.*;

import com.lexus.umbratum.models.MeshBuilder;


public final class BushFlowersWhite {
    private BushFlowersWhite() {}
    private static final float[] FLOWER = new float[]{0.88f, 0.88f, 0.92f};

    public static void build(MeshBuilder mb, int ci, int cj, float[] o) {
        BushCore.build(mb, ci, cj, o, FLOWER);
    }
}
