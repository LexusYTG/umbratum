package com.lexus.umbratum.models.props.decoration;
import com.lexus.umbratum.*;

import com.lexus.umbratum.models.MeshBuilder;


public final class BushBare {
    private BushBare() {}

    public static void build(MeshBuilder mb, int ci, int cj, float[] o) {
        BushCore.build(mb, ci, cj, o, null);
    }
}
