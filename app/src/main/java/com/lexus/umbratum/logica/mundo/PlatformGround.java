package com.lexus.umbratum.logica.mundo;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.mundo.*;
import com.lexus.umbratum.logica.jugador.*;
import java.util.*;

public final class PlatformGround implements Ground {
    public Ground base;
    public float refY;
    public boolean platform;
    public PlatformGround set(Ground base, float x, float refY, float z) {
        this.base = base; this.refY = refY;
        this.platform = refY - base.at(x, z, refY) > 0.12f;
        return this;
    }
    @Override public float at(float wx, float wz) { return at(wx, wz, refY); }
    @Override public float at(float wx, float wz, float feetY) {
        float t = base.at(wx, wz, refY);
        return platform ? Math.max(t, refY) : t;
    }
    @Override public boolean solidAt(float wx, float wy, float wz) { return base.solidAt(wx, wy, wz); }
}
