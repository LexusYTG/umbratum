package com.lexus.umbratum.models.props.decoration;
import com.lexus.umbratum.*;

import com.lexus.umbratum.models.MeshBuilder;


public final class BushBerries {
    private BushBerries() {}
    private static final float[] FLOWER = new float[]{1.00f, 0.30f, 0.85f};   

    public static void build(MeshBuilder mb, int ci, int cj, float[] o) {
        BushCore.build(mb, ci, cj, o, FLOWER);
    }
}
