package com.lexus.umbratum.logica.mundo;
import com.lexus.umbratum.*;

import java.io.File;


public final class SaveManager {
    public static final int SLOTS = 3;
    private SaveManager() {}

    public static String datName(int slot) { return "umbratum_save_" + slot + ".dat"; }
    public static String pngName(int slot) { return "umbratum_save_" + slot + ".png"; }

    public static File datFile(File base, int slot) { return new File(base, datName(slot)); }
    public static File pngFile(File base, int slot) { return new File(base, pngName(slot)); }

    
    public static long slotTime(File base, int slot) {
        File f = datFile(base, slot);
        return f.exists() ? f.lastModified() : 0L;
    }

    
    public static File decoFile(File base, int slot) { return new File(base, "umbratum_save_" + slot + ".deco"); }
    
    public static File deco2File(File base, int slot) { return new File(base, "umbratum_save_" + slot + ".deco2"); }

    
    public static void rotate(File base) {
        rotateOne(base, 3, 4, true);
        rotateOne(base, 2, 3, false);
        rotateOne(base, 1, 2, false);
    }
    private static void rotateOne(File base, int from, int to, boolean borrar) {
        File srcDat = datFile(base, from), srcPng = pngFile(base, from), srcDeco = decoFile(base, from);
        File srcDeco2 = deco2File(base, from);
        if (borrar) {
            if (srcDat.exists())   srcDat.delete();
            if (srcPng.exists())   srcPng.delete();
            if (srcDeco.exists())  srcDeco.delete();
            if (srcDeco2.exists()) srcDeco2.delete();
            return;
        }
        File dstDat = datFile(base, to), dstPng = pngFile(base, to), dstDeco = decoFile(base, to);
        File dstDeco2 = deco2File(base, to);
        if (srcDat.exists())   srcDat.renameTo(dstDat);
        if (srcPng.exists())   srcPng.renameTo(dstPng);
        if (srcDeco.exists())  srcDeco.renameTo(dstDeco);
        if (srcDeco2.exists()) srcDeco2.renameTo(dstDeco2);
    }

    
    public static void delete(File base, int slot) {
        File f = datFile(base, slot);
        File p = pngFile(base, slot);
        File d = decoFile(base, slot);
        File d2 = deco2File(base, slot);
        if (f.exists())  f.delete();
        if (p.exists())  p.delete();
        if (d.exists())  d.delete();
        if (d2.exists()) d2.delete();
    }
}
