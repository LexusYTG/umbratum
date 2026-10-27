package com.lexus.umbratum.models;
import com.lexus.umbratum.logica.mundo.World;
import com.lexus.umbratum.*;

import com.lexus.umbratum.models.MeshBuf;
import com.lexus.umbratum.entitys.aggressive.Slimes;


public class MapModel {
    public static final int MAX_VERTS = 30000;

    static final float W = 0.36f, H = 0.26f;
    static final float SCALE = 0.0045f;

    
    
    static final float DX = 0.02f;
    static final float DY = 0.30f;
    static final float DZ = 0.06f;

    static final float[] PAPER    = {0.93f, 0.88f, 0.74f, 1f};
    static final float[] LEATHER  = {0.42f, 0.24f, 0.12f, 1f};
    static final float[] LEATH_DK = {0.26f, 0.14f, 0.07f, 1f};
    static final float[] BRASS    = {0.66f, 0.54f, 0.24f, 1f};
    static final float[] BRASS_D  = {0.42f, 0.33f, 0.14f, 1f};
    static final float[] NEEDLE_R = {0.80f, 0.20f, 0.14f, 1f};
    static final float[] NEEDLE_W = {0.94f, 0.92f, 0.86f, 1f};
    static final float[] MARK     = {0.16f, 0.14f, 0.12f, 1f};
    static final float[] MARK_AIM = {0.78f, 0.26f, 0.18f, 1f};
    static final float[] PLAYER_C = {0.20f, 0.28f, 0.48f, 1f};

    private final MeshBuf mb;
    public MapModel(MeshBuf mb) { this.mb = mb; }

    public void begin(float px, float py, float pz) {  }

    
    static float[] colorOf(int type) {
        switch (type) {
            case 1: return new float[]{0.16f, 0.42f, 0.16f, 1f};   
            case 2: return new float[]{0.42f, 0.42f, 0.44f, 1f};   
            case 3: return new float[]{0.32f, 0.58f, 0.24f, 1f};   
            case 4: return new float[]{0.82f, 0.42f, 0.12f, 1f};   
            case 5: return new float[]{0.48f, 0.28f, 0.14f, 1f};   
            case 6: return new float[]{0.36f, 0.22f, 0.10f, 1f};   
            default: return MARK;                                   
        }
    }

    private float baseX, baseY, baseZ;
    private float yw_fx, yw_fz, yw_rx, yw_rz;
    private final float[] a = new float[3], b = new float[3], c = new float[3], d = new float[3];

    private void setYaw(float yaw) {
        float sy = (float)Math.sin(yaw), cy = (float)Math.cos(yaw);
        yw_fx = sy; yw_fz = cy;
        yw_rx = -cy; yw_rz = sy;
    }
    private void toEye(float x, float y, float z, float[] out) {
        out[0] = baseX + x * yw_rx + z * yw_fx;
        out[1] = baseY + y;
        out[2] = baseZ + x * yw_rz + z * yw_fz;
    }

    private void floorQuad(float x0, float y, float z0, float x1, float z1,
                           float cr, float cg, float cb) {
        toEye(x0, y, z0, a); toEye(x0, y, z1, b);
        toEye(x1, y, z1, c); toEye(x1, y, z0, d);
        mb.quad(a[0],a[1],a[2], b[0],b[1],b[2], c[0],c[1],c[2], d[0],d[1],d[2],
                0, 1, 0, cr, cg, cb, false);
    }

    
    private void flatBox(float cx, float cy, float cz, float hx, float hy, float hz,
                         float cr, float cg, float cb) {
        floorQuad(cx - hx, cy + hy, cz - hz, cx + hx, cz + hz, cr, cg, cb);
        toEye(cx - hx, cy - hy, cz - hz, a); toEye(cx + hx, cy - hy, cz - hz, b);
        toEye(cx + hx, cy + hy, cz - hz, c); toEye(cx - hx, cy + hy, cz - hz, d);
        mb.quad(a[0],a[1],a[2], b[0],b[1],b[2], c[0],c[1],c[2], d[0],d[1],d[2], 0,-1,0, cr*0.7f, cg*0.7f, cb*0.7f, false);
        toEye(cx - hx, cy + hy, cz + hz, a); toEye(cx + hx, cy + hy, cz + hz, b);
        toEye(cx + hx, cy - hy, cz + hz, c); toEye(cx - hx, cy - hy, cz + hz, d);
        mb.quad(a[0],a[1],a[2], b[0],b[1],b[2], c[0],c[1],c[2], d[0],d[1],d[2], 0,1,0, cr*0.85f, cg*0.85f, cb*0.85f, false);
        toEye(cx - hx, cy - hy, cz + hz, a); toEye(cx - hx, cy - hy, cz - hz, b);
        toEye(cx - hx, cy + hy, cz - hz, c); toEye(cx - hx, cy + hy, cz + hz, d);
        mb.quad(a[0],a[1],a[2], b[0],b[1],b[2], c[0],c[1],c[2], d[0],d[1],d[2], -1,0,0, cr*0.75f, cg*0.75f, cb*0.75f, false);
        toEye(cx + hx, cy - hy, cz - hz, a); toEye(cx + hx, cy - hy, cz + hz, b);
        toEye(cx + hx, cy + hy, cz + hz, c); toEye(cx + hx, cy + hy, cz - hz, d);
        mb.quad(a[0],a[1],a[2], b[0],b[1],b[2], c[0],c[1],c[2], d[0],d[1],d[2], 1,0,0, cr*0.75f, cg*0.75f, cb*0.75f, false);
    }

    
    private void bar3D(float x0, float y0, float z0, float x1, float y1, float z1,
                       float w, float cr, float cg, float cb) {
        float dx = x1 - x0, dz = z1 - z0;
        float pl = (float)Math.sqrt(dx*dx + dz*dz);
        if (pl < 1e-5f) return;
        float px = -dz / pl, pz = dx / pl;
        toEye(x0 + px*w, y0, z0 + pz*w, a);
        toEye(x0 - px*w, y0, z0 - pz*w, b);
        toEye(x1 - px*w, y1, z1 - pz*w, c);
        toEye(x1 + px*w, y1, z1 + pz*w, d);
        mb.quad(a[0],a[1],a[2], b[0],b[1],b[2], c[0],c[1],c[2], d[0],d[1],d[2], 0,1,0, cr,cg,cb, false);
        mb.quad(d[0],d[1],d[2], c[0],c[1],c[2], b[0],b[1],b[2], a[0],a[1],a[2], 0,-1,0, cr*0.65f,cg*0.65f,cb*0.65f, false);
        
        toEye(x0 + px*w, y0, z0 + pz*w, a);
        toEye(x1 + px*w, y1, z1 + pz*w, b);
        toEye(x1 + px*w, y1, z1 + pz*w, c);
        toEye(x0 + px*w, y0, z0 + pz*w, d);
        
    }

    public void draw(float open, float yaw, float playerX, float playerZ,
                     java.util.ArrayList<float[]> marks, int aimIdx,
                     float handX, float handY, float handZ) {
        if (open < 0.02f) return;
        setYaw(yaw);
        baseX = handX + DX;
        baseY = handY + DY;
        baseZ = handZ + DZ;

        float hw = W * 0.5f;
        float hh = H * 0.5f;

        
        flatBox(-hw * 0.5f, -0.010f, 0f, hw - 0.005f, 0.005f, hh - 0.005f,
                LEATHER[0], LEATHER[1], LEATHER[2]);
        flatBox(+hw * 0.5f, -0.010f, 0f, hw - 0.005f, 0.005f, hh - 0.005f,
                LEATHER[0], LEATHER[1], LEATHER[2]);
        flatBox(0f, -0.012f, 0f, 0.012f, 0.007f, hh - 0.005f,
                LEATH_DK[0], LEATH_DK[1], LEATH_DK[2]);

        
        floorQuad(-hw + 0.008f, 0f, -hh + 0.008f, -0.006f, hh - 0.008f,
                  PAPER[0], PAPER[1], PAPER[2]);
        floorQuad(0.006f, 0f, -hh + 0.008f, hw - 0.008f, hh - 0.008f,
                  PAPER[0], PAPER[1], PAPER[2]);

        
        drawCompass(-hw * 0.52f, hh * 0.55f, 0.030f, yaw);

        
        float rightX = -(float)Math.cos(yaw), rightZ = (float)Math.sin(yaw);
        float fwdX = (float)Math.sin(yaw), fwdZ = (float)Math.cos(yaw);
        float clipX = hw - 0.014f, clipZ = hh - 0.014f;
        for (int i = 0; i < marks.size(); i++) {
            float[] m = marks.get(i);
            float dx = World.wrapD(m[0] - playerX);
            float dz = World.wrapD(m[1] - playerZ);
            float mapX = (dx * rightX + dz * rightZ) * SCALE;
            float mapZ = (dx * fwdX + dz * fwdZ) * SCALE;
            if (Math.abs(mapX) > clipX || Math.abs(mapZ) > clipZ) continue;
            boolean aim = (i == aimIdx);
            int type = m.length >= 3 ? (int) m[2] : 0;
            float[] col = aim ? MARK_AIM : colorOf(type);
            
            float sz = (aim ? 0.0070f : 0.0055f) * (type == 0 ? 0.85f : 1f);
            flatBox(mapX, 0.0025f, mapZ, sz, 0.0006f, sz, col[0], col[1], col[2]);
        }

        
        flatBox(0f, 0.003f, 0f, 0.007f, 0.0006f, 0.007f,
                PLAYER_C[0], PLAYER_C[1], PLAYER_C[2]);
    }

    
    private void drawCompass(float ccx, float ccz, float cR, float yaw) {
        final int SEG = 16;
        final float baseH = 0.006f;
        final float rimH  = 0.010f;      
        final float rimW  = 0.0035f;     
        final float pinR  = 0.0022f;
        final float pinH  = 0.020f;      

        
        for (int i = 0; i < SEG; i++) {
            float a0 = i * 6.2832f / SEG, a1 = (i + 1) * 6.2832f / SEG;
            float c0 = (float)Math.cos(a0), s0 = (float)Math.sin(a0);
            float c1 = (float)Math.cos(a1), s1 = (float)Math.sin(a1);
            
            toEye(ccx, baseH, ccz, a);
            toEye(ccx + c0*cR, baseH, ccz + s0*cR, b);
            toEye(ccx + c1*cR, baseH, ccz + s1*cR, c);
            mb.tri(a[0],a[1],a[2], b[0],b[1],b[2], c[0],c[1],c[2], 0,1,0,
                   BRASS[0], BRASS[1], BRASS[2], false);
            
            toEye(ccx + c0*cR, 0f, ccz + s0*cR, a);
            toEye(ccx + c1*cR, 0f, ccz + s1*cR, b);
            toEye(ccx + c1*cR, baseH, ccz + s1*cR, c);
            toEye(ccx + c0*cR, baseH, ccz + s0*cR, d);
            mb.quad(a[0],a[1],a[2], b[0],b[1],b[2], c[0],c[1],c[2], d[0],d[1],d[2],
                    0,0,0, BRASS_D[0], BRASS_D[1], BRASS_D[2], false);
        }

        
        float rIn = cR - rimW;
        for (int i = 0; i < SEG; i++) {
            float a0 = i * 6.2832f / SEG, a1 = (i + 1) * 6.2832f / SEG;
            float c0 = (float)Math.cos(a0), s0 = (float)Math.sin(a0);
            float c1 = (float)Math.cos(a1), s1 = (float)Math.sin(a1);
            
            toEye(ccx + c0*cR, baseH, ccz + s0*cR, a);
            toEye(ccx + c1*cR, baseH, ccz + s1*cR, b);
            toEye(ccx + c1*cR, baseH + rimH, ccz + s1*cR, c);
            toEye(ccx + c0*cR, baseH + rimH, ccz + s0*cR, d);
            mb.quad(a[0],a[1],a[2], b[0],b[1],b[2], c[0],c[1],c[2], d[0],d[1],d[2],
                    0,0,0, BRASS[0], BRASS[1], BRASS[2], false);
            
            toEye(ccx + c1*rIn, baseH, ccz + s1*rIn, a);
            toEye(ccx + c0*rIn, baseH, ccz + s0*rIn, b);
            toEye(ccx + c0*rIn, baseH + rimH, ccz + s0*rIn, c);
            toEye(ccx + c1*rIn, baseH + rimH, ccz + s1*rIn, d);
            mb.quad(a[0],a[1],a[2], b[0],b[1],b[2], c[0],c[1],c[2], d[0],d[1],d[2],
                    0,0,0, BRASS_D[0], BRASS_D[1], BRASS_D[2], false);
            
            toEye(ccx + c0*rIn, baseH + rimH, ccz + s0*rIn, a);
            toEye(ccx + c1*rIn, baseH + rimH, ccz + s1*rIn, b);
            toEye(ccx + c1*cR, baseH + rimH, ccz + s1*cR, c);
            toEye(ccx + c0*cR, baseH + rimH, ccz + s0*cR, d);
            mb.quad(a[0],a[1],a[2], b[0],b[1],b[2], c[0],c[1],c[2], d[0],d[1],d[2],
                    0,1,0, BRASS[0], BRASS[1], BRASS[2], false);
        }

        
        bar3D(ccx, baseH, ccz, ccx, baseH + pinH, ccz, pinR, BRASS[0], BRASS[1], BRASS[2]);

        
        float nx = -(float)Math.sin(yaw);
        float nz = -(float)Math.cos(yaw);
        float tipX = ccx + nx * (cR - 0.005f);
        float tipZ = ccz + nz * (cR - 0.005f);
        float tailX = ccx - nx * (cR - 0.005f);
        float tailZ = ccz - nz * (cR - 0.005f);
        float pivotY = baseH + pinH - 0.002f;
        float tipY   = baseH + pinH + 0.002f;
        float tailY  = baseH + pinH - 0.006f;
        float nw = 0.0038f;
        
        bar3D(ccx, pivotY, ccz, tipX, tipY, tipZ, nw, NEEDLE_R[0], NEEDLE_R[1], NEEDLE_R[2]);
        
        bar3D(ccx, pivotY, ccz, tailX, tailY, tailZ, nw, NEEDLE_W[0], NEEDLE_W[1], NEEDLE_W[2]);
    }
}
