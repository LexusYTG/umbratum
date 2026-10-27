package com.lexus.umbratum;
import com.lexus.umbratum.logica.mundo.SaveManager;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;


public class SlotActivity extends Activity {

    static final int BG      = 0xFF05050A;
    static final int CARD    = 0xFF14141C;
    static final int CARD_BRD= 0xFF2A2A38;
    static final int ROJO    = 0xFFB03030;
    static final int ACENTO  = 0xFF66C8DC;
    static final int GRIS    = 0xFF7A8896;

    float scale;
    File filesDir;
    int borrarConfirm = -1;   

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        scale = getResources().getDisplayMetrics().density;
        filesDir = getFilesDir();
        buildUi();
    }

    @Override protected void onResume() {
        super.onResume();
        buildUi();
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        int pad = (int)(16 * scale);
        root.setPadding(pad, pad, pad, pad);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        col.setLayoutParams(clp);

        
        FrameLayout botonPlaneta = new FrameLayout(this);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int)(88 * scale));
        blp.bottomMargin = (int)(14 * scale);
        botonPlaneta.setLayoutParams(blp);
        GradientDrawable gbg = new GradientDrawable();
        gbg.setColor(ROJO);
        gbg.setCornerRadius(14 * scale);
        gbg.setStroke((int)(2 * scale), 0xFF701C1C);
        botonPlaneta.setBackground(gbg);
        botonPlaneta.setClickable(true);
        botonPlaneta.setFocusable(true);

        ImageView icoPlaneta = new ImageView(this);
        icoPlaneta.setImageBitmap(planetBitmap((int)(60 * scale)));
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(
                (int)(60 * scale), (int)(60 * scale), Gravity.CENTER);
        icoPlaneta.setLayoutParams(ilp);
        botonPlaneta.addView(icoPlaneta);

        botonPlaneta.setOnTouchListener((v, ev) -> {
            if (ev.getAction() == MotionEvent.ACTION_DOWN) v.animate().scaleY(0.96f).scaleX(0.99f).setDuration(80).start();
            else if (ev.getAction() == MotionEvent.ACTION_UP || ev.getAction() == MotionEvent.ACTION_CANCEL) {
                v.animate().scaleY(1f).scaleX(1f).setDuration(120).start();
                if (ev.getAction() == MotionEvent.ACTION_UP) {
                    Intent i = new Intent(this, GameActivity.class);
                    i.putExtra("new_game", true);
                    i.putExtra("slot", 1);
                    startActivity(i);
                }
            }
            return true;
        });
        col.addView(botonPlaneta);

        
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        grid.setLayoutParams(glp);
        for (int s = 1; s <= SaveManager.SLOTS; s++) {
            View card = makeSlotCard(s);
            LinearLayout.LayoutParams lcp = new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
            if (s > 1) lcp.leftMargin = (int)(10 * scale);
            card.setLayoutParams(lcp);
            grid.addView(card);
        }
        col.addView(grid);

        
        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams blp2 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int)(56 * scale));
        blp2.topMargin = (int)(14 * scale);
        bottom.setLayoutParams(blp2);

        bottom.addView(makeBotonCircular(56, GRIS, "back", this::finish), circularLP(false));
        bottom.addView(makeBotonCircular(56, ACENTO, "gear", () ->
                startActivity(new Intent(this, SettingsActivity.class))), circularLP(true));

        col.addView(bottom);
        root.addView(col);

        
        if (borrarConfirm > 0) root.addView(overlayBorrar(borrarConfirm));

        setContentView(root);
    }

    private LinearLayout.LayoutParams circularLP(boolean margen) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (margen) lp.leftMargin = (int)(20 * scale);
        return lp;
    }

    private View makeBotonCircular(int dp, int colorIcono, String icono, Runnable accion) {
        int sz = (int)(dp * scale);
        FrameLayout f = new FrameLayout(this);
        f.setLayoutParams(new ViewGroup.LayoutParams(sz, sz));
        View fondo = new View(this);
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(sz, sz);
        fondo.setLayoutParams(flp);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(0xFF15151E);
        g.setStroke((int)(2 * scale), CARD_BRD);
        fondo.setBackground(g);
        f.addView(fondo);

        ImageView ic = new ImageView(this);
        int isz = (int)(sz * 0.55f);
        ic.setImageBitmap(iconoBitmap(isz, icono, colorIcono));
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(isz, isz, Gravity.CENTER);
        ic.setLayoutParams(ilp);
        f.addView(ic);

        f.setClickable(true);
        f.setFocusable(true);
        f.setOnTouchListener((v, ev) -> {
            if (ev.getAction() == MotionEvent.ACTION_DOWN) v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(80).start();
            else if (ev.getAction() == MotionEvent.ACTION_UP || ev.getAction() == MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                if (ev.getAction() == MotionEvent.ACTION_UP) accion.run();
            }
            return true;
        });
        return f;
    }

    private Bitmap iconoBitmap(int size, String tipo, int color) {
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        float cx = size / 2f, cy = size / 2f, r = size * 0.40f;
        switch (tipo) {
            case "back": {
                Path t = new Path();
                t.moveTo(cx + r * 0.7f, cy - r);
                t.lineTo(cx - r * 0.9f, cy);
                t.lineTo(cx + r * 0.7f, cy + r);
                t.close();
                c.drawPath(t, p);
                break;
            }
            case "gear": {
                for (int i = 0; i < 8; i++) {
                    double ang = Math.toRadians(i * 45.0);
                    float dx = (float) Math.cos(ang), dy = (float) Math.sin(ang);
                    c.drawCircle(cx + dx * r * 0.85f, cy + dy * r * 0.85f, r * 0.22f, p);
                }
                c.drawCircle(cx, cy, r * 0.72f, p);
                p.setColor(0xFF15151E);
                c.drawCircle(cx, cy, r * 0.30f, p);
                break;
            }
            case "check": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(size * 0.14f);
                p.setStrokeCap(Paint.Cap.ROUND);
                Path t = new Path();
                t.moveTo(cx - r * 0.7f, cy + r * 0.05f);
                t.lineTo(cx - r * 0.1f, cy + r * 0.65f);
                t.lineTo(cx + r * 0.75f, cy - r * 0.75f);
                c.drawPath(t, p);
                break;
            }
            case "cross": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(size * 0.14f);
                p.setStrokeCap(Paint.Cap.ROUND);
                c.drawLine(cx - r * 0.7f, cy - r * 0.7f, cx + r * 0.7f, cy + r * 0.7f, p);
                c.drawLine(cx - r * 0.7f, cy + r * 0.7f, cx + r * 0.7f, cy - r * 0.7f, p);
                break;
            }
        }
        return b;
    }

    private View makeSlotCard(int slot) {
        File dat = SaveManager.datFile(filesDir, slot);
        File png = SaveManager.pngFile(filesDir, slot);
        boolean has = dat.exists();

        FrameLayout card = new FrameLayout(this);
        GradientDrawable g = new GradientDrawable();
        g.setColor(CARD);
        g.setCornerRadius(12 * scale);
        g.setStroke((int)(2 * scale), CARD_BRD);
        card.setBackground(g);
        card.setClickable(true);
        card.setFocusable(true);

        if (has) {
            card.setOnClickListener(v -> {
                Intent i = new Intent(this, GameActivity.class);
                i.putExtra("slot", slot);
                i.putExtra("new_game", false);
                startActivity(i);
            });
        }

        
        ImageView thumb = new ImageView(this);
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        thumb.setLayoutParams(tlp);
        thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);
        if (has && png.exists()) {
            Bitmap bm = BitmapFactory.decodeFile(png.getAbsolutePath());
            if (bm != null) thumb.setImageBitmap(bm);
            else thumb.setImageBitmap(placeholderBitmap());
        } else if (has) {
            thumb.setImageBitmap(placeholderBitmap());
        } else {
            thumb.setImageBitmap(emptyBitmap(slot));
        }
        card.addView(thumb);

        
        if (has) {
            android.widget.TextView fecha = new android.widget.TextView(this);
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM\nHH:mm", Locale.US);
            fecha.setText(sdf.format(new Date(dat.lastModified())));
            fecha.setTextColor(0xFFFFFFFF);
            fecha.setTextSize(11);
            fecha.setShadowLayer(6f, 0f, 0f, 0xFF000000);
            fecha.setGravity(Gravity.START);
            FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.BOTTOM | Gravity.START);
            flp.leftMargin = (int)(8 * scale);
            flp.bottomMargin = (int)(8 * scale);
            fecha.setLayoutParams(flp);
            card.addView(fecha);
        }

        
        if (has) {
            ImageView del = new ImageView(this);
            int sz = (int)(28 * scale);
            del.setImageBitmap(iconoBitmap(sz, "cross", 0xFFFFFFFF));
            GradientDrawable dg = new GradientDrawable();
            dg.setShape(GradientDrawable.OVAL);
            dg.setColor(0xCC802020);
            del.setBackground(dg);
            FrameLayout.LayoutParams dlp = new FrameLayout.LayoutParams(sz, sz,
                    Gravity.TOP | Gravity.END);
            dlp.topMargin = (int)(6 * scale);
            dlp.rightMargin = (int)(6 * scale);
            del.setLayoutParams(dlp);
            del.setClickable(true);
            del.setFocusable(true);
            final int sFin = slot;
            del.setOnClickListener(v -> { borrarConfirm = sFin; buildUi(); });
            card.addView(del);
        }

        return card;
    }

    
    private View overlayBorrar(final int slot) {
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(0xB0000000);
        overlay.setClickable(true);

        LinearLayout caja = new LinearLayout(this);
        caja.setOrientation(LinearLayout.VERTICAL);
        caja.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setColor(CARD);
        g.setCornerRadius(16 * scale);
        g.setStroke((int)(2 * scale), CARD_BRD);
        caja.setBackground(g);
        caja.setPadding((int)(30 * scale), (int)(30 * scale), (int)(30 * scale), (int)(30 * scale));

        
        ImageView mini = new ImageView(this);
        int mw = (int)(200 * scale), mh = (int)(120 * scale);
        File png = SaveManager.pngFile(filesDir, slot);
        if (png.exists()) {
            Bitmap bm = BitmapFactory.decodeFile(png.getAbsolutePath());
            if (bm != null) mini.setImageBitmap(bm);
            else mini.setImageBitmap(placeholderBitmap());
        } else mini.setImageBitmap(placeholderBitmap());
        mini.setScaleType(ImageView.ScaleType.CENTER_CROP);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(mw, mh);
        mlp.bottomMargin = (int)(20 * scale);
        mini.setLayoutParams(mlp);
        GradientDrawable mg = new GradientDrawable();
        mg.setColor(0xFF0A0A10);
        mg.setCornerRadius(10 * scale);
        mini.setBackground(mg);
        caja.addView(mini);

        
        LinearLayout fila = new LinearLayout(this);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        fila.setGravity(Gravity.CENTER);

        fila.addView(makeBotonCircular(80, 0xFF7AD080, "check", () -> {
            SaveManager.delete(filesDir, slot);
            borrarConfirm = -1;
            buildUi();
        }), circularLP(false));
        fila.addView(makeBotonCircular(80, 0xFFE06060, "cross", () -> {
            borrarConfirm = -1;
            buildUi();
        }), circularLP(true));

        caja.addView(fila);

        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER);
        caja.setLayoutParams(clp);
        overlay.addView(caja);
        return overlay;
    }

    private Bitmap emptyBitmap(int slot) {
        Bitmap b = Bitmap.createBitmap(400, 280, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF0A0A10);
        c.drawRect(0, 0, 400, 280, p);
        p.setColor(0xFF303040);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(6);
        float cx = 200, cy = 140, r = 50;
        c.drawCircle(cx, cy, r, p);
        c.drawLine(cx, cy - r, cx, cy + r, p);
        c.drawLine(cx - r, cy, cx + r, cy, p);
        return b;
    }

    private Bitmap placeholderBitmap() {
        Bitmap b = Bitmap.createBitmap(400, 280, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF101018);
        c.drawRect(0, 0, 400, 280, p);
        p.setColor(0xFF2A2A38);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3);
        for (int i = 0; i < 3; i++) {
            float y = 280 * (0.3f + 0.2f * i);
            c.drawLine(400 * 0.15f, y, 400 * 0.85f, y, p);
        }
        return b;
    }

    private Bitmap planetBitmap(int size) {
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float cx = size * 0.5f, cy = size * 0.5f, r = size * 0.32f;
        p.setColor(0xFF4A90D9);
        c.drawCircle(cx, cy, r, p);
        p.setColor(0xFF2A5A8C);
        c.drawArc(new RectF(cx - r, cy - r, cx + r, cy + r), 30, 150, true, p);
        p.setColor(0xFFB8D8F0);
        c.drawCircle(cx - r * 0.35f, cy - r * 0.35f, r * 0.18f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(2f, size * 0.035f));
        p.setColor(0xFFCC4444);
        RectF anillo = new RectF(cx - r * 1.55f, cy - r * 0.5f, cx + r * 1.55f, cy + r * 0.5f);
        c.drawArc(anillo, -10, 200, false, p);
        return b;
    }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radius);
        return g;
    }
}
