package com.lexus.umbratum.entitys.passive;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.mundo.Ground;
import java.util.ArrayList;
import java.util.Random;
import com.lexus.umbratum.models.entitys.CrittersModel;
import com.lexus.umbratum.entitys.aggressive.Slimes;

public class Critters {
        public static final int MAX = 40;

        public static final int MAX_VERTS = 30000;

        public static final float DRAW_DIST2 = 48f * 48f;

        public static final int ROACH = 0, LADYBUG = 1, CENTIPEDE = 2, FIREFLY = 3, BUTTERFLY = 4, LIZARD = 5;

        public static class Bug {
            public int type;
            public float x, y, z;
            public float vx, vz, vy;
            public float yaw;
            public float fase;
            public float life;
            public float targetY;
            public float homeX, homeZ;
            public float runDist;
            public int state;
            public float timer;
            public int seed;
        }

        public final ArrayList<Bug> list = new ArrayList<Bug>();

        public final MeshBuf mb = new MeshBuf(MAX_VERTS);

        private final Random rng = new Random();

        private float butterflyTimer = 0f;

        private float fireflyTimer = 0f;

        private boolean wasNight = false;

        
        public Bug make(int type, float x, float y, float z) {
            Bug b = new Bug();
            b.type = type;
            b.x = x; b.y = y; b.z = z;
            b.homeX = x; b.homeZ = z;
            b.yaw = rng.nextFloat() * 6.2832f;
            b.seed = rng.nextInt(100000);
            return b;
        }

        public void spawnRoach(float x, float y, float z, float px, float pz) {
            if (list.size() >= MAX) return;
            Bug b = make(ROACH, x, y, z);
            float dx = World.wrapD(x - px), dz = World.wrapD(z - pz);
            float l = (float) Math.sqrt(dx*dx + dz*dz);
            if (l < 0.1f) { dx = 1f; dz = 0f; l = 1f; }
            b.vx = dx/l * 3.5f; b.vz = dz/l * 3.5f;
            b.yaw = (float) Math.atan2(b.vx, b.vz);
            b.runDist = 18f + rng.nextFloat() * 5f;
            b.life = 60f;
            list.add(b);
        }

        public void spawnLadybug(float x, float y, float z) {
            if (list.size() >= MAX) return;
            Bug b = make(LADYBUG, x, y, z);
            float a = rng.nextFloat() * 6.2832f;
            b.vx = (float) Math.cos(a) * 1.8f;
            b.vz = (float) Math.sin(a) * 1.8f;
            b.vy = 1.0f;
            b.yaw = a;
            b.life = 6f;
            b.targetY = y + 2.5f + rng.nextFloat() * 2f;
            list.add(b);
        }

        public void spawnCentipede(float x, float y, float z, float px, float pz) {
            if (list.size() >= MAX) return;
            Bug b = make(CENTIPEDE, x, y, z);
            float dx = World.wrapD(x - px), dz = World.wrapD(z - pz);
            float l = (float) Math.sqrt(dx*dx + dz*dz);
            if (l < 0.1f) { dx = 1f; dz = 0f; l = 1f; }
            b.vx = dx/l * 5f; b.vz = dz/l * 5f;
            b.yaw = (float) Math.atan2(b.vx, b.vz);
            b.life = 20f;
            list.add(b);
        }

        public void spawnFirefly(float x, float y, float z) {
            if (list.size() >= MAX) return;
            Bug b = make(FIREFLY, x, y, z);
            b.life = 25f + rng.nextFloat() * 20f;
            list.add(b);
        }

        public void spawnButterfly(float x, float y, float z) {
            if (list.size() >= MAX) return;
            Bug b = make(BUTTERFLY, x, y, z);
            b.life = 90f;
            list.add(b);
        }

        public void spawnLizard(float x, float y, float z) {
            if (list.size() >= MAX) return;
            Bug b = make(LIZARD, x, y, z);
            b.life = 120f;
            list.add(b);
        }

        public boolean isEmpty() { return list.isEmpty(); }
    
        
        public void update(float dt, float px, float py, float pz, Ground terr, World world,
                           boolean isNight, boolean isRaining) {
            if (isNight && !wasNight) {
                for (int i = 0; i < 4; i++) {
                    float a = rng.nextFloat() * 6.2832f;
                    float d = 6f + rng.nextFloat() * 14f;
                    float sx = World.wrapP(px + (float) Math.cos(a) * d);
                    float sz = World.wrapP(pz + (float) Math.sin(a) * d);
                    float sy = terr.at(sx, sz) + 1.5f;
                    spawnFirefly(sx, sy, sz);
                }
            }
            wasNight = isNight;
    
            if (isNight) {
                fireflyTimer -= dt;
                if (fireflyTimer <= 0f) {
                    fireflyTimer = 3f + rng.nextFloat() * 4f;
                    if (list.size() < MAX/2) {
                        float a = rng.nextFloat() * 6.2832f;
                        float d = 10f + rng.nextFloat() * 15f;
                        float sx = World.wrapP(px + (float) Math.cos(a) * d);
                        float sz = World.wrapP(pz + (float) Math.sin(a) * d);
                        float sy = terr.at(sx, sz) + 1.5f + rng.nextFloat() * 3f;
                        spawnFirefly(sx, sy, sz);
                    }
                }
            } else {
                fireflyTimer = 0f;
            }
    
            butterflyTimer -= dt;
            if (butterflyTimer <= 0f) {
                butterflyTimer = 5f;
                if (!isNight && !isRaining && rng.nextFloat() < 0.000833f && list.size() < MAX - 2) {
                    float a = rng.nextFloat() * 6.2832f;
                    float d = 8f + rng.nextFloat() * 20f;
                    float sx = World.wrapP(px + (float) Math.cos(a) * d);
                    float sz = World.wrapP(pz + (float) Math.sin(a) * d);
                    float sy = terr.at(sx, sz) + 1.2f;
                    spawnButterfly(sx, sy, sz);
                }
            }
    
            for (int i = list.size() - 1; i >= 0; i--) {
                Bug b = list.get(i);
                b.life -= dt;
                if (b.life <= 0f) { list.remove(i); continue; }
                b.fase += dt * 8f;
                b.timer -= dt;
                float ground = terr.at(b.x, b.z);
                if (b.type == ROACH) {
                    if (isNight) {
                        float dx = World.wrapD(px - b.x), dz = World.wrapD(pz - b.z);
                        float d = (float) Math.sqrt(dx*dx + dz*dz);
                        if (d > 2f) {
                            b.vx = dx/d * 2.5f; b.vz = dz/d * 2.5f;
                            b.x = World.wrapP(b.x + b.vx * dt);
                            b.z = World.wrapP(b.z + b.vz * dt);
                            b.yaw = (float) Math.atan2(b.vx, b.vz);
                        } else { b.vx = 0f; b.vz = 0f; }
                    } else {
                        float hdx = World.wrapD(b.x - b.homeX);
                        float hdz = World.wrapD(b.z - b.homeZ);
                        float hd = (float) Math.sqrt(hdx*hdx + hdz*hdz);
                        if (hd < b.runDist) {
                            b.x = World.wrapP(b.x + b.vx * dt);
                            b.z = World.wrapP(b.z + b.vz * dt);
                        } else { b.vx = 0f; b.vz = 0f; }
                    }
                    b.y = ground + 0.04f;
                } else if (b.type == LADYBUG) {
                    b.x = World.wrapP(b.x + b.vx * dt);
                    b.z = World.wrapP(b.z + b.vz * dt);
                    if (b.y < b.targetY) b.y += b.vy * dt;
                    b.yaw += dt * 4f;
                } else if (b.type == CENTIPEDE) {
                    if (b.state == 0) {
                        b.x = World.wrapP(b.x + b.vx * dt);
                        b.z = World.wrapP(b.z + b.vz * dt);
                        b.y = ground + 0.03f;
                        float ps = world.propSurface(b.x, b.z);
                        if (ps > ground + 3f) b.state = 1;
                    } else {
                        b.y += 6f * dt;
                        float ps = world.propSurface(b.x, b.z);
                        if (b.y > ps + 1f || b.y > ground + 12f) b.life = 0f;
                    }
                } else if (b.type == FIREFLY) {
                    b.x = World.wrapP(b.x + b.vx * dt + (float)Math.sin(b.fase*0.4f) * 0.15f * dt);
                    b.z = World.wrapP(b.z + b.vz * dt + (float)Math.cos(b.fase*0.3f) * 0.15f * dt);
                    b.y = ground + 1.5f + (float)Math.sin(b.fase*0.5f) * 0.4f;
                    b.yaw += dt * 2f;
                    if (!isNight) b.life = Math.min(b.life, 3f);
                } else if (b.type == BUTTERFLY) {
                    float dx = World.wrapD(b.x - px), dz = World.wrapD(b.z - pz);
                    float d = (float) Math.sqrt(dx*dx + dz*dz);
                    if (d < 3f && b.state != 1) {
                        b.state = 1;
                        b.vx = dx/(d+0.001f) * 4.5f;
                        b.vz = dz/(d+0.001f) * 4.5f;
                    }
                    if (b.state == 1) {
                        b.x = World.wrapP(b.x + b.vx * dt);
                        b.z = World.wrapP(b.z + b.vz * dt);
                        b.y += 1.5f * dt;
                    } else {
                        if (b.y > ground + 0.5f) b.y -= 0.5f * dt;
                        b.yaw += dt * 0.5f;
                    }
                } else if (b.type == LIZARD) {
                    float dx = World.wrapD(b.x - px), dz = World.wrapD(b.z - pz);
                    float d = (float) Math.sqrt(dx*dx + dz*dz);
                    if (d < 2.5f && b.timer <= 0f) {
                        b.vx = dx/(d+0.001f) * 3f;
                        b.vz = dz/(d+0.001f) * 3f;
                        b.timer = 0.8f;
                    }
                    if (b.timer > 0f) {
                        b.x = World.wrapP(b.x + b.vx * dt);
                        b.z = World.wrapP(b.z + b.vz * dt);
                        b.yaw = (float) Math.atan2(b.vx, b.vz);
                    }
                    b.y = ground;
                }
                float dx2 = World.wrapD(b.x - px), dz2 = World.wrapD(b.z - pz);
                float lim = (b.type == BUTTERFLY) ? 45f : 32f;
                if (dx2*dx2 + dz2*dz2 > lim*lim) list.remove(i);
            }
        }

        
        public Bug raycast(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
            Bug best = null;
            float bestT = maxD;
            for (Bug b : list) {
                float cx = ox + World.wrapD(b.x - ox);
                float cz = oz + World.wrapD(b.z - oz);
                float cy = b.y + 0.05f;
                float mx = cx - ox, my = cy - oy, mz = cz - oz;
                float tc = mx*dx + my*dy + mz*dz;
                float r = 0.35f;
                if (tc < -r) continue;
                float d2 = mx*mx + my*my + mz*mz - tc*tc;
                if (d2 > r*r) continue;
                float t = Math.max(0f, tc - (float) Math.sqrt(r*r - d2));
                if (t < bestT) { bestT = t; best = b; }
            }
            return best;
        }

        public int killType(Bug b) {
            if (b == null) return -1;
            int t = b.type;
            list.remove(b);
            return t;
        }

        public int checkStomp(float px, float py, float pz) {
            int n = 0;
            for (int i = list.size() - 1; i >= 0; i--) {
                Bug b = list.get(i);
                if (b.type != ROACH && b.type != LIZARD) continue;
                float dx = World.wrapD(b.x - px), dz = World.wrapD(b.z - pz);
                if (dx*dx + dz*dz > 0.25f) continue;
                list.remove(i);
                n++;
            }
            return n;
        }

    private final CrittersModel model = new CrittersModel(mb);
    public void build(float px, float py, float pz) { model.build(list, px, py, pz); }
}
