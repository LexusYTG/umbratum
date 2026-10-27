package com.lexus.umbratum.models.props.entorno;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;

import com.lexus.umbratum.models.MeshBuilder;


public final class RockCluster {
    private RockCluster() {}


    
    public static void build(MeshBuilder mb, float[] o, int n, int ci, int cj, float mossy) {
        for (int k = 0; k < n; k++) {
            int b = k * 8;
            Rock.build(mb, o[b], o[b + 1], o[b + 2], o[b + 3], o[b + 4], 700 + ci * 31 + cj * 17 + k * 5, mossy, 1f);
        }
    }
}
