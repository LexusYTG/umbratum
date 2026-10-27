package com.lexus.umbratum;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;


public final class Settings {
    private Settings() {}

    public static boolean vfx        = true;   
    public static boolean wind       = true;
    public static boolean clouds     = true;
    public static boolean bloom      = true;
    public static boolean flicker    = true;   
    public static int     renderDistance = 3;  

    public static void load() {
        try {
            FileHandle f = Gdx.files.local("settings.txt");
            if (!f.exists()) return;
            String s = f.readString();
            for (String line : s.split("\n")) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int eq = line.indexOf('=');
                if (eq <= 0) continue;
                String k = line.substring(0, eq).trim();
                String v = line.substring(eq + 1).trim();
                if      (k.equals("vfx"))     vfx = v.equals("1");
                else if (k.equals("wind"))    wind = v.equals("1");
                else if (k.equals("clouds"))  clouds = v.equals("1");
                else if (k.equals("bloom"))   bloom = v.equals("1");
                else if (k.equals("flicker")) flicker = v.equals("1");
                else if (k.equals("rd"))      renderDistance = Integer.parseInt(v);
            }
        } catch (Throwable ignored) {}
        
        if (!vfx) { wind = false; clouds = false; bloom = false; flicker = false; }
    }
}
