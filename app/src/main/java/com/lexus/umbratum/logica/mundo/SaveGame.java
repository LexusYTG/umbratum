package com.lexus.umbratum.logica.mundo;
import com.lexus.umbratum.*;
import com.lexus.umbratum.models.*;
import com.lexus.umbratum.models.player.*;
import com.lexus.umbratum.models.builds.free.*;
import com.lexus.umbratum.models.builds.vehicles.*;
import com.lexus.umbratum.models.weapons.*;
import com.lexus.umbratum.models.effects.*;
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
import java.io.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public class SaveGame {
    static final int MAGIC = 0x554D4252;     
    static final int END = 0x454E4421;       
    public static final int VERSION = 20;   
    static final int MAX_LIST = 100000, MAX_BROKEN = 4000000, MAX_OVERRIDES = 1000000;

    public static class Data {
        public int seed;
        public float px, py, pz, yaw, pitch, tod;
        public double playTime;
        public int[] inv = new int[0];
        public boolean torchLit;
        public ArrayList<float[]> fires = new ArrayList<float[]>();      
        public ArrayList<float[]> brochetas = new ArrayList<float[]>(); 
        public ArrayList<float[]> cocinas = new ArrayList<float[]>();   
        public ArrayList<float[]> shelters = new ArrayList<float[]>();   
        public long[] brokenKeys = new long[0];
        public float[][] brokenVals = new float[0][];                    
        public int tool = -2;                                            
        public ArrayList<float[]> logs = new ArrayList<float[]>();       
        public long[] overrideKeys = new long[0];                        
        public byte[][] overrideVals = new byte[0][];                    
        public ArrayList<float[]> mapMarks = new ArrayList<float[]>();   
        public long[] plantedKeys = new long[0];                         
        public float[][] plantedVals = new float[0][];                   
        public ArrayList<float[]> pending = new ArrayList<float[]>();    
        public ArrayList<float[]> heat = new ArrayList<float[]>();       
        public float soak = 0f;                                          
        public ArrayList<float[]> mushrooms = new ArrayList<float[]>();  
        public long[] waterKeys = new long[0];                           
        public int[] waterVals = new int[0];                             
        public ArrayList<float[]> carts = new ArrayList<float[]>();      
        public ArrayList<float[]> aladeltas = new ArrayList<float[]>(); 
        public int carriedAlaIdx = -1;                                   
        public byte[] worldAIBlob = null;                                
        public boolean cavesDug = false;                                 
        public float kcal = 2000f, agua = 2000f, vida = 5000f;
        public int cantimploraMl = 0;
        public ArrayList<float[]> recolectores = new ArrayList<float[]>();
        public ArrayList<float[]> estructuras = new ArrayList<float[]>();   // x,y,z,rot,kind + 4 slots (kind,t) + estado + 3 depositos
    }

    public static byte[] encode(Data d) throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream(4096);
        DataOutputStream o = new DataOutputStream(bo);
        o.writeInt(MAGIC);
        o.writeInt(VERSION);
        o.writeInt(d.seed);
        o.writeFloat(d.px); o.writeFloat(d.py); o.writeFloat(d.pz);
        o.writeFloat(d.yaw); o.writeFloat(d.pitch); o.writeFloat(d.tod);
        o.writeDouble(d.playTime);
        o.writeInt(d.inv.length);
        for (int c : d.inv) o.writeInt(c);
        o.writeBoolean(d.torchLit);
        writeList(o, d.fires, 7);
        writeList(o, d.shelters, 8);
        o.writeInt(d.brokenKeys.length);
        for (int i = 0; i < d.brokenKeys.length; i++) {
            o.writeLong(d.brokenKeys[i]);
            for (int k = 0; k < 4; k++) o.writeFloat(d.brokenVals[i][k]);
        }
        o.writeInt(d.tool);
        writeList(o, d.logs, 6);
        o.writeInt(d.overrideKeys.length);
        for (int i = 0; i < d.overrideKeys.length; i++) {
            o.writeLong(d.overrideKeys[i]);
            o.write(d.overrideVals[i]);
        }
        
        o.writeInt(d.mapMarks.size());
        for (float[] m : d.mapMarks) { o.writeFloat(m[0]); o.writeFloat(m[1]); o.writeFloat(m.length >= 3 ? m[2] : 0f); }
        
        o.writeInt(d.plantedKeys.length);
        for (int i = 0; i < d.plantedKeys.length; i++) {
            o.writeLong(d.plantedKeys[i]);
            for (int k = 0; k < 5; k++) o.writeFloat(d.plantedVals[i][k]);
        }
        writeList(o, d.pending, 3);
        writeList(o, d.heat, 2);
        
        o.writeFloat(d.soak);
        writeList(o, d.mushrooms, Mushrooms.SAVE_N);
        
        o.writeInt(d.waterKeys.length);
        for (long k : d.waterKeys) o.writeLong(k);
        for (int v : d.waterVals) o.writeInt(v);
        
        writeList(o, d.carts, 8 + Carts.MAX_CARGO);
        
        writeList(o, d.aladeltas, 7);
        
        o.writeInt(d.carriedAlaIdx);
        
        o.writeInt(d.worldAIBlob == null ? 0 : d.worldAIBlob.length);
        if (d.worldAIBlob != null && d.worldAIBlob.length > 0) o.write(d.worldAIBlob);
        o.writeBoolean(d.cavesDug);
        writeList(o, d.brochetas, 8);
        writeList(o, d.cocinas, 8);
        o.writeFloat(d.kcal); o.writeFloat(d.agua); o.writeFloat(d.vida);
        o.writeInt(d.cantimploraMl);
        writeList(o, d.recolectores, 7);
        writeList(o, d.estructuras, 17);
        o.writeInt(END);
        o.flush();
        return bo.toByteArray();
    }

    private static void writeList(DataOutputStream o, ArrayList<float[]> l, int n) throws IOException {
        o.writeInt(l.size());
        for (float[] f : l) for (int k = 0; k < n; k++) o.writeFloat(f[k]);
    }

    private static ArrayList<float[]> readList(DataInputStream in, int n) throws IOException {
        int size = in.readInt();
        if (size < 0 || size > MAX_LIST) throw new IOException("lista invalida: " + size);
        ArrayList<float[]> l = new ArrayList<float[]>(size);
        for (int i = 0; i < size; i++) {
            float[] f = new float[n];
            for (int k = 0; k < n; k++) f[k] = in.readFloat();
            l.add(f);
        }
        return l;
    }

    private static float finite(float v) throws IOException {
        if (Float.isNaN(v) || Float.isInfinite(v)) throw new IOException("valor invalido");
        return v;
    }

    public static Data decode(byte[] bytes) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
        if (in.readInt() != MAGIC) throw new IOException("no es una partida");
        int version = in.readInt();
        if (version < 1) throw new IOException("version desconocida: " + version);
        Data d = new Data();
        d.seed = in.readInt();
        d.px = finite(in.readFloat()); d.py = finite(in.readFloat()); d.pz = finite(in.readFloat());
        d.yaw = finite(in.readFloat()); d.pitch = finite(in.readFloat()); d.tod = finite(in.readFloat());
        d.playTime = in.readDouble();
        if (Double.isNaN(d.playTime) || Double.isInfinite(d.playTime)) throw new IOException("valor invalido");
        int n = in.readInt();
        if (n < 0 || n > 256) throw new IOException("inventario invalido");
        d.inv = new int[n];
        for (int i = 0; i < n; i++) d.inv[i] = Math.max(0, in.readInt());
        d.torchLit = in.readBoolean();
        d.fires = readList(in, 7);
        d.shelters = readList(in, 8);
        int nb = in.readInt();
        if (nb < 0 || nb > MAX_BROKEN) throw new IOException("props rotos invalidos");
        d.brokenKeys = new long[nb];
        d.brokenVals = new float[nb][4];
        for (int i = 0; i < nb; i++) {
            d.brokenKeys[i] = in.readLong();
            for (int k = 0; k < 4; k++) d.brokenVals[i][k] = in.readFloat();
        }
        if (version >= 2) {
            d.tool = in.readInt();
            if (version >= 3) {
                d.logs = readList(in, 6);
                for (float[] l : d.logs) for (float f : l) finite(f);
            } else {
                ArrayList<float[]> old = readList(in, 4);
                d.logs = new ArrayList<float[]>(old.size());
                for (float[] l : old) {
                    for (float f : l) finite(f);
                    d.logs.add(new float[]{ l[0], l[1], l[2], l[3], 0f, 0f });
                }
            }
        }
        if (version >= 4) {
            int no = in.readInt();
            if (no < 0 || no > MAX_OVERRIDES) throw new IOException("overrides invalidos");
            d.overrideKeys = new long[no];
            d.overrideVals = new byte[no][];
            for (int i = 0; i < no; i++) {
                d.overrideKeys[i] = in.readLong();
                d.overrideVals[i] = new byte[256];
                in.readFully(d.overrideVals[i]);
            }
        }
        if (version >= 5) {
            if (version >= 6) {
                d.mapMarks = readList(in, 3);
                for (float[] m : d.mapMarks) for (float f : m) finite(f);
            } else {
                ArrayList<float[]> old = readList(in, 2);
                d.mapMarks = new ArrayList<float[]>(old.size());
                for (float[] m : old) {
                    for (float f : m) finite(f);
                    d.mapMarks.add(new float[]{ m[0], m[1], 0f });
                }
            }
        }
        if (version >= 7) {
            int np = in.readInt();
            if (np < 0 || np > MAX_BROKEN) throw new IOException("brotes invalidos");
            d.plantedKeys = new long[np];
            d.plantedVals = new float[np][5];
            for (int i = 0; i < np; i++) {
                d.plantedKeys[i] = in.readLong();
                for (int k = 0; k < 5; k++) d.plantedVals[i][k] = finite(in.readFloat());
            }
            d.pending = readList(in, 3);
            for (float[] f : d.pending) for (float v : f) finite(v);
            d.heat = readList(in, 2);
            for (float[] f : d.heat) for (float v : f) finite(v);
        }
        if (version >= 8) {
            d.soak = finite(in.readFloat());
            d.mushrooms = readList(in, Mushrooms.SAVE_N);
            for (float[] f : d.mushrooms) for (float v : f) finite(v);
        }
        if (version >= 9) {
            int nw = in.readInt();
            if (nw < 0 || nw > MAX_OVERRIDES) throw new IOException("agua invalida");
            d.waterKeys = new long[nw];
            for (int i = 0; i < nw; i++) d.waterKeys[i] = in.readLong();
            d.waterVals = new int[nw];
            if (version >= 18) {
                for (int i = 0; i < nw; i++) d.waterVals[i] = in.readInt();
            } else {
                
                for (int i = 0; i < nw; i++) d.waterVals[i] = in.readByte() & 0xFF;
            }
        }
        if (version >= 10) {
            d.carts = readList(in, 8 + Carts.MAX_CARGO);
            for (float[] c : d.carts) for (float f : c) finite(f);
        }
        if (version >= 11) {
            d.aladeltas = readList(in, 7);
            for (float[] a : d.aladeltas) for (float f : a) finite(f);
        }
        if (version >= 14) {
            d.carriedAlaIdx = in.readInt();
        }
        if (version >= 12) {
            int blobLen = in.readInt();
            if (blobLen < 0 || blobLen > 32 * 1024 * 1024) throw new IOException("worldAI blob invalido");
            if (blobLen > 0) {
                d.worldAIBlob = new byte[blobLen];
                in.readFully(d.worldAIBlob);
            }
        }
        if (version >= 13) {
            d.cavesDug = in.readBoolean();
        }
        if (version >= 15) {
            d.brochetas = readList(in, 8);
        }
        if (version >= 16) { d.cocinas = readList(in, 8); }
        
        d.kcal = in.readFloat(); d.agua = in.readFloat(); d.vida = in.readFloat();
        d.cantimploraMl = in.readInt();
        d.recolectores = readList(in, 7);
        if (version >= 20) d.estructuras = readList(in, 17);
        else if (version == 19) {
            // v19: estructuras que se construian al instante -> quedan terminadas
            for (float[] old : readList(in, 13)) {
                float[] nf = new float[17];
                System.arraycopy(old, 0, nf, 0, 13);
                nf[13] = 1f;
                int k = (int) old[4];
                if (k >= 0 && k < com.lexus.umbratum.logica.builds.Estructuras.KINDS) {
                    int[][] c = com.lexus.umbratum.logica.builds.Estructuras.COSTO[k];
                    for (int i = 0; i < c.length && i < 3; i++) nf[14 + i] = c[i][1];
                }
                d.estructuras.add(nf);
            }
        }
        if (in.readInt() != END) throw new IOException("archivo incompleto");
        return d;
    }
}
