package com.lexus.umbratum.logica.entorno;
import com.lexus.umbratum.*;
import com.lexus.umbratum.models.*;
import com.lexus.umbratum.models.builds.free.*;
import com.lexus.umbratum.logica.mundo.*;
import com.lexus.umbratum.logica.jugador.*;
import com.lexus.umbratum.logica.builds.*;
import com.lexus.umbratum.logica.capsulas.*;
import com.lexus.umbratum.logica.entorno.*;
import com.lexus.umbratum.logica.intro.*;
import com.lexus.umbratum.entitys.*;
import com.lexus.umbratum.entitys.aggressive.*;
import com.lexus.umbratum.entitys.passive.*;
import java.util.*;

public final class Rain {
    public static final int N = 320;
    public static final float RADIUS = 22f, TOP = 18f, BOTTOM = -2f, SPEED = 26f;
    public final float[] xs = new float[N], ys = new float[N], zs = new float[N];
    
    public float tiltX = 0f, tiltZ = 0f;

    public Rain(long seed) {
        Random rng = new Random(seed);
        for (int i = 0; i < N; i++) {
            double a = rng.nextDouble() * 6.2832;
            double r = Math.sqrt(rng.nextDouble()) * RADIUS;
            xs[i] = (float)(Math.cos(a) * r);
            zs[i] = (float)(Math.sin(a) * r);
            ys[i] = BOTTOM + (float)rng.nextDouble() * (TOP - BOTTOM);
        }
    }

    

    public void update(float dt, float intensity, float dirX, float dirZ, float intensityW) {
        float speed = SPEED * (0.35f + 0.65f * intensity);
        float windSp = speed * intensityW * 0.75f;
        tiltX = dirX * intensityW * 0.75f * 0.6f;      
        tiltZ = dirZ * intensityW * 0.75f * 0.6f;
        for (int i = 0; i < N; i++) {
            ys[i] -= speed * dt;
            xs[i] += dirX * windSp * dt;
            zs[i] += dirZ * windSp * dt;
            if (ys[i] < BOTTOM) {
                ys[i] += (TOP - BOTTOM);
                xs[i] = (float)(Math.cos(Math.random()*6.2832) * Math.sqrt(Math.random()) * RADIUS);
                zs[i] = (float)(Math.sin(Math.random()*6.2832) * Math.sqrt(Math.random()) * RADIUS);
            }
            if (xs[i] >  RADIUS) xs[i] -= 2*RADIUS;
            if (xs[i] < -RADIUS) xs[i] += 2*RADIUS;
            if (zs[i] >  RADIUS) zs[i] -= 2*RADIUS;
            if (zs[i] < -RADIUS) zs[i] += 2*RADIUS;
        }
    }
}
