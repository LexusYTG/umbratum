package com.lexus.umbratum.entitys.passive;
import com.lexus.umbratum.*;
import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.logica.mundo.World;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import com.lexus.umbratum.models.entitys.MedusaModel;


public class Medusas {
    
    public static final int MAX = 30;
    public static final int MAX_VERTS = 90000;
    public static final float DRAW_DIST = 80f;
    public static final float RADIO_INDIVIDUAL = MedusaModel.RADIO_BASE;
    public static final float RADIO_GIGANTE = MedusaModel.RADIO_BASE * 7f;
    public static final float RADIO_FUSION = 8f;           
    public static final int N_FUSION = 10;                 
    public static final float DURACION_FUSION = 5f;        
    public static final float DIST_JUGADOR_FUSION = 40f;   

    public static class M {
        public int id;
        public float x, y, z, yaw;
        public float radio = RADIO_INDIVIDUAL;
        public float pulsePhase;                            
        public float tentPhase;                             
        public int estado = NORMAL;                         
        public float fusionT;                               
        public int liderId = -1;                            
        public float targetX, targetY, targetZ;             
    }
    public static final int NORMAL = 0, FUSIONANDO = 1, GIGANTE = 2, ABSORBIDA = 3;

    public final ArrayList<M> list = new ArrayList<M>();
    public final Set<Integer> absorbidos = new HashSet<Integer>();   
    public final MeshBuf mb = new MeshBuf(MAX_VERTS);

    private float checkT = 0f;
    
    public java.util.function.Consumer<Integer> onFusionCompleta;

    public boolean isEmpty() { return list.isEmpty(); }

    public boolean tieneId(int id) {
        for (int i = 0; i < list.size(); i++) if (list.get(i).id == id) return true;
        return false;
    }

    public M add(int id, float x, float y, float z, float yaw) {
        if (absorbidos.contains(id)) return null;
        if (list.size() >= MAX) return null;
        M m = new M();
        m.id = id;
        m.x = x; m.y = y; m.z = z; m.yaw = yaw;
        m.pulsePhase = (float) (Math.random() * 6.2831853);
        m.tentPhase = (float) (Math.random() * 6.2831853);
        list.add(m);
        return m;
    }

    
    public void remove(int id) {
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i).id == id) { list.remove(i); return; }
        }
    }

    
    public M buscar(int id) {
        for (int i = 0; i < list.size(); i++) if (list.get(i).id == id) return list.get(i);
        return null;
    }

    public void update(float dt, float px, float py, float pz, float time) {
        
        for (int i = list.size() - 1; i >= 0; i--) {
            M m = list.get(i);
            m.pulsePhase += dt * (1.5f + 0.2f * (m.radio / RADIO_INDIVIDUAL));
            m.tentPhase  += dt * 1.8f;

            if (m.estado == FUSIONANDO) {
                m.fusionT += dt / DURACION_FUSION;
                if (m.fusionT >= 1f) m.fusionT = 1f;
                
                m.x += (m.targetX - m.x) * Math.min(1f, dt * 2.5f);
                m.y += (m.targetY - m.y) * Math.min(1f, dt * 2.5f);
                m.z += (m.targetZ - m.z) * Math.min(1f, dt * 2.5f);
                if (m.liderId >= 0) {
                    
                    m.radio = RADIO_INDIVIDUAL * (1f - m.fusionT);
                    if (m.fusionT >= 1f) {
                        absorbidos.add(m.id);
                        list.remove(i);
                        continue;
                    }
                } else {
                    
                    m.radio = RADIO_INDIVIDUAL + (RADIO_GIGANTE - RADIO_INDIVIDUAL) * m.fusionT;
                    if (m.fusionT >= 1f) {
                        m.estado = GIGANTE;
                        m.radio = RADIO_GIGANTE;
                        if (onFusionCompleta != null) onFusionCompleta.accept(m.id);
                    }
                }
            } else {
                
                m.x += (float) Math.sin(m.pulsePhase * 0.7f + m.id) * 0.05f * dt;
                m.z += (float) Math.cos(m.pulsePhase * 0.6f + m.id) * 0.05f * dt;
                m.y += (float) Math.sin(m.pulsePhase * 0.9f) * 0.10f * dt;
                m.yaw += dt * 0.15f;
            }
        }

        
        checkT -= dt;
        if (checkT <= 0f) {
            checkT = 1.0f;
            detectarFusion(px, pz);
        }
    }

    
    private void detectarFusion(float px, float pz) {
        for (int i = 0; i < list.size(); i++) {
            M m = list.get(i);
            if (m.estado != NORMAL) continue;
            
            float ddx = World.wrapD(m.x - px), ddz = World.wrapD(m.z - pz);
            if (ddx * ddx + ddz * ddz > DIST_JUGADOR_FUSION * DIST_JUGADOR_FUSION) continue;

            
            ArrayList<M> grupo = new ArrayList<M>();
            grupo.add(m);
            for (int j = 0; j < list.size(); j++) {
                if (i == j) continue;
                M o = list.get(j);
                if (o.estado != NORMAL) continue;
                float dx = World.wrapD(o.x - m.x), dz = World.wrapD(o.z - m.z);
                float dy = o.y - m.y;
                if (dx*dx + dz*dz + dy*dy < RADIO_FUSION * RADIO_FUSION) grupo.add(o);
            }
            if (grupo.size() >= N_FUSION) {
                iniciarFusion(grupo);
                return;                                 
            }
        }
    }

    private void iniciarFusion(ArrayList<M> grupo) {
        
        float cx = 0f, cy = 0f, cz = 0f;
        for (M g : grupo) { cx += g.x; cy += g.y; cz += g.z; }
        cx /= grupo.size(); cy /= grupo.size(); cz /= grupo.size();

        
        M lider = grupo.get(0);
        float bd = Float.MAX_VALUE;
        for (M g : grupo) {
            float dx = World.wrapD(g.x - cx), dy = g.y - cy, dz = World.wrapD(g.z - cz);
            float d = dx*dx + dy*dy + dz*dz;
            if (d < bd) { bd = d; lider = g; }
        }

        
        for (M g : grupo) {
            g.estado = FUSIONANDO;
            g.fusionT = 0f;
            g.targetX = cx; g.targetY = cy; g.targetZ = cz;
            g.liderId = (g == lider) ? -1 : lider.id;
        }
    }

    
    public void build(float px, float py, float pz, float time) {
        mb.clear();
        for (int i = 0; i < list.size(); i++) {
            M m = list.get(i);
            float rx = World.wrapD(m.x - px);
            float rz = World.wrapD(m.z - pz);
            float ry = m.y - py;
            if (rx*rx + rz*rz > DRAW_DIST * DRAW_DIST) continue;
            if (m.radio <= 0.001f) continue;
            float glow = (m.estado == GIGANTE) ? 1f : 0.7f;
            MedusaModel.draw(mb, rx, ry, rz, m.radio, m.yaw, time + m.pulsePhase, glow, m.tentPhase);
        }
    }
}
