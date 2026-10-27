package com.lexus.umbratum.models.props.decoration;
import com.lexus.umbratum.*;

import com.lexus.umbratum.models.MeshBuilder;


public final class BushFlowersYellow {
    private BushFlowersYellow() {}
    private static final float[] FLOWER = new float[]{0.92f, 0.82f, 0.25f};

    public static void build(MeshBuilder mb, int ci, int cj, float[] o) {
        BushCore.build(mb, ci, cj, o, FLOWER);
    }
}
