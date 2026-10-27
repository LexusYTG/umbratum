package com.lexus.umbratum.logica.mundo;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.mundo.*;
import com.lexus.umbratum.logica.jugador.*;
import java.util.*;

public final class RefGround implements Ground {
    public Ground base;
    public float ref = Float.NaN;
    public RefGround set(Ground base, float ref) { this.base = base; this.ref = ref; return this; }
    @Override public float at(float wx, float wz) { return base.at(wx, wz, ref); }
    @Override public float at(float wx, float wz, float refY) { return base.at(wx, wz, refY); }
    @Override public boolean solidAt(float wx, float wy, float wz) { return base.solidAt(wx, wy, wz); }
}
