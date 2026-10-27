package com.lexus.umbratum;

import android.app.Activity;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.util.Scanner;


public class SettingsActivity extends Activity {

    
    static final int BG         = 0xFF08080C;
    static final int PANEL      = 0xFF0E0E13;
    static final int PANEL_BRD  = 0xFF1E1E26;
    static final int ROW        = 0xFF16161D;
    static final int ROW_SUB    = 0xFF13131A;
    static final int BTN        = 0xFF1E2F3A;
    static final int BTN_BRD    = 0xFF3A5A6A;
    static final int ACCENT     = 0xFF5FB8C8;
    static final int TRACK_OFF  = 0xFF2A3A44;

    private final int dp;

    private File file;
    private boolean vfx = true, wind = true, clouds = true, bloom = true, flicker = true;
    private int rd = 3;

    public SettingsActivity() { dp = 1; }   

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        final float scale = getResources().getDisplayMetrics().density;
        file = new File(getFilesDir(), "settings.txt");
        read();

        
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);

        
        FrameLayout root = new FrameLayout(this);
        int padPx = (int)(24 * scale);
        root.setPadding(padPx, padPx, padPx, padPx);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        int panelW = (int)(520 * scale);
        FrameLayout.LayoutParams plp = new FrameLayout.LayoutParams(panelW, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL);
        panel.setLayoutParams(plp);
        panel.setBackground(rounded(PANEL, (int)(20 * scale), 1, PANEL_BRD));
        int inner = (int)(20 * scale);
        panel.setPadding(inner, inner, inner, inner);

        
        LinearLayout row1 = makeRow(scale, false);
        ImageView ico1 = makeIcon("ui/set_sparkle.png", scale);
        row1.addView(ico1, new LinearLayout.LayoutParams((int)(36 * scale), (int)(36 * scale)));
        row1.addView(spacer(scale));
        Switch sw1 = makeSwitch();
        sw1.setChecked(vfx);
        row1.addView(sw1);
        panel.addView(row1, rowLP(scale, false));

        
        LinearLayout row2 = makeRow(scale, true);
        ImageView ico2 = makeIcon("ui/set_eye.png", scale);
        row2.addView(ico2, new LinearLayout.LayoutParams((int)(36 * scale), (int)(36 * scale)));
        row2.addView(spacer(scale));
        ImageView chev = makeIcon("ui/set_chev_down.png", scale);
        row2.addView(chev, new LinearLayout.LayoutParams((int)(28 * scale), (int)(28 * scale)));
        panel.addView(row2, rowLP(scale, true));

        
        LinearLayout sub = new LinearLayout(this);
        sub.setOrientation(LinearLayout.VERTICAL);
        sub.setVisibility(View.GONE);
        int subIndent = (int)(16 * scale);
        sub.setPadding(subIndent, 0, 0, 0);

        Switch swWind    = addSubRow(sub, scale, "ui/set_wind.png",  wind);
        Switch swClouds  = addSubRow(sub, scale, "ui/set_cloud.png", clouds);
        Switch swBloom   = addSubRow(sub, scale, "ui/set_sun.png",   bloom);
        Switch swFlicker = addSubRow(sub, scale, "ui/set_flame.png", flicker);

        swWind.setOnCheckedChangeListener((v, c)    -> { wind = c; save(); });
        swClouds.setOnCheckedChangeListener((v, c)  -> { clouds = c; save(); });
        swBloom.setOnCheckedChangeListener((v, c)   -> { bloom = c; save(); });
        swFlicker.setOnCheckedChangeListener((v, c) -> { flicker = c; save(); });

        
        sw1.setOnCheckedChangeListener((v, c) -> {
            vfx = c;
            setSubEnabled(swWind, swClouds, swBloom, swFlicker, c);
            save();
        });

        panel.addView(sub);

        row2.setOnClickListener(v -> {
            boolean open = sub.getVisibility() != View.VISIBLE;
            sub.setVisibility(open ? View.VISIBLE : View.GONE);
            chev.setImageBitmap(loadBmp(open ? "ui/set_chev_up.png" : "ui/set_chev_down.png"));
        });
        row2.setClickable(true);

        
        LinearLayout row3 = new LinearLayout(this);
        row3.setOrientation(LinearLayout.VERTICAL);
        row3.setBackground(rounded(ROW, (int)(12 * scale), 0, 0));
        int p3 = (int)(20 * scale);
        row3.setPadding(p3, (int)(14 * scale), p3, (int)(14 * scale));

        DistanceSlider slider = new DistanceSlider(this, scale, rd);
        slider.setOnChange(val -> { rd = val; save(); });
        row3.addView(slider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int)(76 * scale)));

        LinearLayout.LayoutParams r3lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        r3lp.topMargin = (int)(20 * scale);
        panel.addView(row3, r3lp);

        
        ImageView back = makeIcon("ui/icon_door_out.png", scale);
        back.setBackground(rounded(BTN, (int)(12 * scale), 1, BTN_BRD));
        int backPad = (int)(16 * scale);
        back.setPadding(backPad, backPad, backPad, backPad);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int)(64 * scale));
        blp.topMargin = (int)(20 * scale);
        back.setLayoutParams(blp);
        back.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        back.setOnClickListener(v -> { save(); finish(); });
        panel.addView(back);

        root.addView(panel);
        scroll.addView(root);
        setContentView(scroll);

        
        setSubEnabled(swWind, swClouds, swBloom, swFlicker, vfx);
    }

    
    private GradientDrawable rounded(int color, int radius, int strokeW, int strokeColor) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        if (strokeW > 0) g.setStroke(strokeW, strokeColor);
        return g;
    }

    private LinearLayout makeRow(float scale, boolean withTopMargin) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setBackground(rounded(ROW, (int)(12 * scale), 0, 0));
        int p = (int)(20 * scale);
        l.setPadding(p, 0, (int)(12 * scale), 0);
        l.setMinimumHeight((int)(64 * scale));
        return l;
    }

    private LinearLayout.LayoutParams rowLP(float scale, boolean top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int)(64 * scale));
        if (top) lp.topMargin = (int)(12 * scale);
        return lp;
    }

    private View spacer(float scale) {
        View v = new View(this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 1, 1f);
        v.setLayoutParams(lp);
        return v;
    }

    private ImageView makeIcon(String asset, float scale) {
        ImageView iv = new ImageView(this);
        iv.setImageBitmap(loadBmp(asset));
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        return iv;
    }

    private Switch makeSwitch() {
        Switch s = new Switch(this);
        s.setThumbTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        s.setTrackTintList(android.content.res.ColorStateList.valueOf(TRACK_OFF));
        s.setShowText(false);
        return s;
    }

    private Switch addSubRow(LinearLayout parent, float scale, String icon, boolean initial) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setBackground(rounded(ROW_SUB, (int)(10 * scale), 0, 0));
        int p = (int)(16 * scale);
        l.setPadding(p, 0, (int)(12 * scale), 0);
        ImageView ico = makeIcon(icon, scale);
        l.addView(ico, new LinearLayout.LayoutParams((int)(32 * scale), (int)(32 * scale)));
        l.addView(spacer(scale));
        Switch s = makeSwitch();
        s.setChecked(initial);
        l.addView(s);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int)(56 * scale));
        lp.topMargin = (int)(8 * scale);
        parent.addView(l, lp);
        return s;
    }

    private void setSubEnabled(Switch a, Switch b, Switch c, Switch d, boolean en) {
        float alpha = en ? 1f : 0.35f;
        for (Switch s : new Switch[]{a, b, c, d}) {
            s.setEnabled(en);
            s.setAlpha(alpha);
        }
    }

    private Bitmap loadBmp(String asset) {
        try {
            AssetManager am = getAssets();
            InputStream is = am.open(asset);
            Bitmap b = BitmapFactory.decodeStream(is);
            is.close();
            return b;
        } catch (IOException e) { return null; }
    }

    
    private void read() {
        try {
            if (!file.exists()) return;
            Scanner sc = new Scanner(file);
            while (sc.hasNextLine()) {
                String line = sc.nextLine().trim();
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
                else if (k.equals("rd")) { try { rd = Integer.parseInt(v); } catch (Exception ignored) {} }
            }
            sc.close();
        } catch (Throwable ignored) {}
    }

    private void save() {
        try {
            PrintWriter w = new PrintWriter(new FileWriter(file, false));
            w.println("vfx="     + (vfx ? 1 : 0));
            w.println("wind="    + (wind ? 1 : 0));
            w.println("clouds="  + (clouds ? 1 : 0));
            w.println("bloom="   + (bloom ? 1 : 0));
            w.println("flicker=" + (flicker ? 1 : 0));
            w.println("rd="      + rd);
            w.close();
        } catch (Throwable ignored) {}
    }

    
    
    
    public static class DistanceSlider extends View {
        public interface OnChange { void onChange(int value); }

        private final float scale;
        private int value;   
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private Bitmap eye;
        private OnChange cb;

        public DistanceSlider(Activity a, float scale, int init) {
            super(a);
            this.scale = scale;
            this.value = Math.max(2, Math.min(6, init));
            try {
                InputStream is = a.getAssets().open("ui/set_eye.png");
                eye = BitmapFactory.decodeStream(is); is.close();
            } catch (IOException ignored) {}
            setClickable(true);
        }

        public void setOnChange(OnChange c) { cb = c; }

        private void setFromX(float x) {
            float pad = 12 * scale;
            float barW = getWidth() - pad * 2 - (28 + 12) * scale;  
            float t = (x - pad - (28 + 12) * scale) / barW;
            t = Math.max(0f, Math.min(1f, t));
            int v = 2 + Math.round(t * 4f);
            if (v != value) { value = v; if (cb != null) cb.onChange(v); invalidate(); }
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            float pad = 12 * scale;
            float iconS = 28 * scale;
            
            if (eye != null) {
                r.set(pad, (h - iconS) * 0.5f, pad + iconS, (h + iconS) * 0.5f);
                c.drawBitmap(eye, null, r, p);
            }
            float barX = pad + iconS + 12 * scale;
            float barW = w - barX - pad;
            float barY = h * 0.5f - 3 * scale;
            
            p.setColor(TRACK_OFF);
            r.set(barX, barY, barX + barW, barY + 6 * scale);
            c.drawRoundRect(r, 3 * scale, 3 * scale, p);
            
            float t = (value - 2) / 4f;
            p.setColor(ACCENT);
            r.set(barX, barY, barX + barW * t, barY + 6 * scale);
            c.drawRoundRect(r, 3 * scale, 3 * scale, p);
            
            float knobX = barX + barW * t;
            p.setColor(ACCENT);
            c.drawCircle(knobX, h * 0.5f, 12 * scale, p);
            p.setColor(0xFFDDF0F5);
            c.drawCircle(knobX, h * 0.5f, 5 * scale, p);
            
            float dotsY = h - 10 * scale;
            float dotsGap = 14 * scale;
            float dotsW = 4 * dotsGap;
            float dotsX0 = barX + (barW - dotsW) * 0.5f;
            for (int i = 0; i < 5; i++) {
                boolean on = (i + 2) <= value;
                p.setColor(on ? ACCENT : TRACK_OFF);
                c.drawCircle(dotsX0 + i * dotsGap, dotsY, 3.5f * scale, p);
            }
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                case MotionEvent.ACTION_MOVE:
                    setFromX(e.getX()); return true;
                case MotionEvent.ACTION_UP:
                    setFromX(e.getX()); performClick(); return true;
            }
            return super.onTouchEvent(e);
        }
        @Override public boolean performClick() { super.performClick(); return true; }
    }
}
