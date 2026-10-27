package com.lexus.umbratum.entitys.aggressive;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;
import com.lexus.umbratum.logica.GameLogics;
import com.lexus.umbratum.logica.mundo.Ground;
import java.util.ArrayList;
import java.util.Random;
import com.lexus.umbratum.models.entitys.SlimeModel;

public class Slimes {
        public static final int MAX = 40;

        public static final float HP = 3f;

        public static final int MAX_VERTS = 30000;

        static final float WORLD = World.WORLD_XZ;

        static final float SPAWN_MAX_DY = 12f;   
    
        public static class Slime {
            public float x, y, z, vx, vz, vy, hp = HP, yaw, timer, sq, flash;
            public boolean air;
            public int id;
            public int worldId = -1;
            public boolean gigante = false;
            
            public float provocado = 0f;
            
            public int headHits = 0;
            
            public com.lexus.umbratum.entitys.passive.Tortugas.T targetTortuga;
            
            public float digestT = 0f;
        }

        public final ArrayList<Slime> list = new ArrayList<Slime>();

        public final MeshBuf mb = new MeshBuf(MAX_VERTS);
    private int nextId = 1;

        public float hitT;                       
    
        

        public java.util.function.Consumer<Slime> onJump;
        
        public java.util.function.Consumer<Slime> onAttack;
        
        public java.util.function.Consumer<com.lexus.umbratum.entitys.passive.Tortugas.T> onKillTortuga;

        private final Random rng = new Random(4242);


    
        
        public Slime addFromWorldAI(int worldId, float x, float y, float z, float yaw, boolean gigante) {
            if (list.size() >= MAX && !gigante) return null;
            Slime s = new Slime();
            s.x = x; s.z = z; s.y = y; s.id = nextId++;
            s.worldId = worldId;
            s.yaw = yaw;
            s.timer = 0.5f + rng.nextFloat() * 2f;
            s.gigante = gigante;
            s.hp = gigante ? HP * 4f : HP;
            list.add(s);
            return s;
        }

        
        public Slime spawnAt(float x, float y, float z) {
            if (list.size() >= MAX) return null;
            Slime s = new Slime();
            s.x = x; s.z = z; s.y = y;
            s.id = nextId++;
            s.yaw = rng.nextFloat() * 6.2832f;
            s.timer = 0.5f + rng.nextFloat() * 2f;
            list.add(s);
            return s;
        }

        

        private boolean canMove(float nx, float ny, float nz, Ground g) {
            
            float gh = g.at(nx, nz, ny);
            if (gh > ny + 0.6f) return false;
            return true;
        }

        public void update(float dt, float px, float pz, float feetY, Ground g, Ground terr,
                           com.lexus.umbratum.entitys.passive.Tortugas tortugas) {
            for (int i = list.size() - 1; i >= 0; i--) {
                Slime s = list.get(i);
                float dx = World.wrapD(px - s.x), dz = World.wrapD(pz - s.z);
                float d2 = dx * dx + dz * dz;
                if (d2 > 160f * 160f) { list.remove(i); continue; }   
                step(s, dt, dx, dz, d2, g, tortugas, px, pz);
            }
        }

        private void step(Slime s, float dt, float dx, float dz, float d2,
                           Ground g, com.lexus.umbratum.entitys.passive.Tortugas tortugas,
                           float px, float pz) {
            s.flash = Math.max(0f, s.flash - dt * 3f);
            if (s.provocado > 0f) s.provocado -= dt;

            
            if (s.digestT > 0f) {
                s.digestT -= dt;
                s.vx = 0f; s.vz = 0f; s.vy = 0f; s.air = false;
                s.sq = 0.35f * (float) Math.sin(s.digestT * 8f);
                return;
            }

            
            
            
            if (s.provocado > 0f) {
                if (!s.air) {
                    float pdx = World.wrapD(px - s.x), pdz = World.wrapD(pz - s.z);
                    float pd2 = pdx * pdx + pdz * pdz;
                    s.timer -= dt;
                    if (pd2 < 6f * 6f && s.timer <= 0f) {
                        
                        float ang = (float) Math.atan2(pdx, pdz);
                        s.vx = (float) Math.sin(ang) * 4.0f;
                        s.vz = (float) Math.cos(ang) * 4.0f;
                        s.yaw = ang;
                        s.vy = 7.5f;
                        s.air = true;
                        s.sq = -0.25f;
                        s.timer = 0.9f + rng.nextFloat() * 0.6f;
                        if (onJump != null) onJump.accept(s);
                    } else if (pd2 < 6f * 6f) {
                        
                        float ang = (float) Math.atan2(pdx, pdz);
                        float wx = (float) Math.sin(ang) * 1.2f;
                        float wz = (float) Math.cos(ang) * 1.2f;
                        float nx2 = World.wrapP(s.x + wx * dt), nz2 = World.wrapP(s.z + wz * dt);
                        if (canMove(nx2, s.y, s.z, g)) s.x = nx2;
                        if (canMove(s.x, s.y, nz2, g)) s.z = nz2;
                        s.y = g.at(s.x, s.z, s.y);
                        s.yaw = ang;
                    }
                } else {
                    
                    float nx = s.x + s.vx * dt, nz = s.z + s.vz * dt;
                    boolean bx = canMove(s.x + s.vx * dt, s.y, s.z, g);
                    boolean bz = canMove(s.x, s.y, s.z + s.vz * dt, g);
                    if (bx && g.at(nx, s.z, s.y) <= s.y + 0.1f) s.x = World.wrapP(nx); else s.vx = 0f;
                    if (bz && g.at(s.x, nz, s.y) <= s.y + 0.1f) s.z = World.wrapP(nz); else s.vz = 0f;
                    s.vy -= 18f * dt;
                    s.y += s.vy * dt;
                    s.sq = -0.2f * Math.min(1f, Math.abs(s.vy) / 4.8f);
                    float surf = g.at(s.x, s.z, s.y);
                    if (s.vy <= 0f && s.y <= surf) {
                        s.y = surf; s.air = false; s.vx = 0f; s.vz = 0f; s.sq = 0.38f;
                        
                        float pdx = World.wrapD(px - s.x), pdz = World.wrapD(pz - s.z);
                        if (pdx * pdx + pdz * pdz < 1.8f * 1.8f) {
                            if (onAttack != null) onAttack.accept(s);
                            s.provocado = 0f;
                        } else {
                            s.timer = 0f;   
                        }
                    }
                }
                return;
            }

            
            
            
            
            if (!s.air && s.targetTortuga != null) {
                if (s.targetTortuga.dead || !tortugas.list.contains(s.targetTortuga)) s.targetTortuga = null;
            }
            if (!s.air && s.targetTortuga == null && tortugas != null) {
                float bestD2 = 8f * 8f;
                com.lexus.umbratum.entitys.passive.Tortugas.T best = null;
                for (int k = 0; k < tortugas.list.size(); k++) {
                    com.lexus.umbratum.entitys.passive.Tortugas.T t = tortugas.list.get(k);
                    if (t.dead) continue;
                    float tdx = World.wrapD(t.x - s.x), tdz = World.wrapD(t.z - s.z);
                    float td2 = tdx * tdx + tdz * tdz;
                    if (td2 < bestD2) { bestD2 = td2; best = t; }
                }
                s.targetTortuga = best;
            }

            if (!s.air) {
                float surf = g.at(s.x, s.z, s.y);
                if (surf < s.y - 0.05f) { s.air = true; s.vy = 0f; s.vx = 0f; s.vz = 0f; return; }
                s.y = surf;
                s.sq -= s.sq * Math.min(1f, 9f * dt);
                s.timer -= dt;

                if (s.timer <= 0f) {
                    float ang;
                    boolean move = true;
                    if (s.targetTortuga != null) {
                        
                        float tdx = World.wrapD(s.targetTortuga.x - s.x);
                        float tdz = World.wrapD(s.targetTortuga.z - s.z);
                        ang = (float) Math.atan2(tdx, tdz);
                    } else {
                        
                        ang = rng.nextFloat() * 6.2832f;
                        move = rng.nextFloat() < 0.6f;
                    }
                    s.vx = move ? (float) Math.sin(ang) * 2.6f : 0f;
                    s.vz = move ? (float) Math.cos(ang) * 2.6f : 0f;
                    s.yaw = ang;
                    s.vy = 4.8f; s.air = true; s.sq = -0.2f;
                    s.timer = 0.8f + rng.nextFloat() * 1.4f;
                    if (onJump != null && d2 < 50f * 50f) onJump.accept(s);
                }
            } else {
                
                float nx = s.x + s.vx * dt, nz = s.z + s.vz * dt;
                boolean bx = canMove(s.x + s.vx * dt, s.y, s.z, g);
                boolean bz = canMove(s.x, s.y, s.z + s.vz * dt, g);
                if (bx && g.at(nx, s.z, s.y) <= s.y + 0.1f) s.x = World.wrapP(nx); else s.vx = 0f;
                if (bz && g.at(s.x, nz, s.y) <= s.y + 0.1f) s.z = World.wrapP(nz); else s.vz = 0f;
                s.vy -= 18f * dt;
                s.y += s.vy * dt;
                s.sq = -0.2f * Math.min(1f, Math.abs(s.vy) / 4.8f);
                float surf = g.at(s.x, s.z, s.y);
                if (s.vy <= 0f && s.y <= surf) {
                    s.y = surf; s.air = false; s.vx = 0f; s.vz = 0f; s.sq = 0.38f;
                    
                    if (s.targetTortuga != null && !s.targetTortuga.dead) {
                        float tdx = World.wrapD(s.targetTortuga.x - s.x);
                        float tdz = World.wrapD(s.targetTortuga.z - s.z);
                        float td2 = tdx * tdx + tdz * tdz;
                        if (td2 < 0.55f * 0.55f) {
                            s.targetTortuga.dead = true;
                            s.targetTortuga.deadT = 0f;
                            s.targetTortuga.harvestLeft = 0;
                            if (onKillTortuga != null) onKillTortuga.accept(s.targetTortuga);
                            s.targetTortuga = null;
                            s.digestT = 3.0f;
                            s.sq = 0.45f;
                        }
                    }
                }
            }
        }

        
        public Slime raycast(float ox, float oy, float oz, float dx, float dy, float dz, float maxD) {
            Slime best = null; float bestT = maxD;
            for (Slime s : list) {
                float cx = ox + World.wrapD(s.x - ox), cz = oz + World.wrapD(s.z - oz), cy = s.y + 0.42f;
                float mx = cx - ox, my = cy - oy, mz = cz - oz;
                float tc = mx * dx + my * dy + mz * dz;
                float r = 0.62f;
                if (tc < -r) continue;
                float d2 = mx * mx + my * my + mz * mz - tc * tc;
                if (d2 > r * r) continue;
                float t = Math.max(0f, tc - (float) Math.sqrt(r * r - d2));
                if (t < bestT) { bestT = t; best = s; }
            }
            if (best != null) hitT = bestT;
            return best;
        }

        
        public void bump(Slime s, float dirx, float dirz) {
            s.flash = 0.4f; s.sq = 0.35f;
            s.vx = dirx * 1.6f; s.vz = dirz * 1.6f; s.vy = 2.2f; s.air = true;
        }

        
        public boolean golpearAdherido(Slime s) {
            if (s.headHits <= 0) return false;
            s.headHits--;
            s.flash = 1f;
            s.sq = 0.4f;
            if (s.headHits <= 0) return true;
            return false;
        }

        
        public void soltar(Slime s, float dx, float dz) {
            s.headHits = 0;
            s.air = true;
            s.vx = dx * 8f;
            s.vz = dz * 8f;
            s.vy = 4.5f;
            s.sq = -0.2f;
            s.provocado = 0f;   
        }

        
        public boolean damage(Slime s, float dmg, float dirx, float dirz) {
            s.hp -= dmg;
            
            
            s.provocado = 15f;
            s.timer = 0f;
            if (s.hp <= 0f) { list.remove(s); return true; }
            s.flash = 1f; s.sq = 0.3f;
            s.vx = dirx * 1.5f; s.vz = dirz * 1.5f;
            return false;
        }

    
    public void buildHeadForHud(MeshBuf buf, float time) {
        SlimeModel headModel = new SlimeModel(buf);
        headModel.buildHead(buf, time);
    }

    private final SlimeModel model = new SlimeModel(mb);
    public void build(float px, float py, float pz) { model.build(list, px, py, pz); }
}
