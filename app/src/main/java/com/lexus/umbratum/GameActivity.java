package com.lexus.umbratum;
import com.lexus.umbratum.logica.GameLogics;
import android.os.Bundle;
import android.os.Environment;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
public class GameActivity extends AndroidApplication {
    public static File logDir;
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        int slot = getIntent().getIntExtra("slot", 1);
        boolean newGame = getIntent().getBooleanExtra("new_game", false);
        GameLogics.pendingSaveSlot = slot;
        GameLogics.pendingNewGame = newGame;
        logDir = new File(Environment.getExternalStorageDirectory(),
                "Android/media/com.lexus.umbratum/logs");
        logDir.mkdirs();
        final File crash = new File(logDir, "crash.txt");
        if (crash.exists()) crash.delete();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try {
                PrintWriter w = new PrintWriter(new FileWriter(crash, true));
                w.println("Thread: " + t.getName());
                e.printStackTrace(w);
                w.close();
            } catch (Throwable ignored) {}
        });
        try {
            AndroidApplicationConfiguration cfg = new AndroidApplicationConfiguration();
            cfg.useGL30 = true;
            cfg.useAccelerometer = true;
            cfg.useCompass = false;
            cfg.useGyroscope = false;
            initialize(new GameLogics(), cfg);
        } catch (Throwable t) {
            try {
                PrintWriter w = new PrintWriter(new FileWriter(crash, true));
                w.println("onCreate:");
                t.printStackTrace(w);
                w.close();
            } catch (Throwable ignored) {}
            throw new RuntimeException(t);
        }
    }
}
