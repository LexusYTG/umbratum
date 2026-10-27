package com.lexus.umbratum;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;


public class MainActivity extends Activity {

    static final int BG      = 0xFF05050A;
    static final int ACENTO  = 0xFF66C8DC;
    static final int OSCURO  = 0xFF15151E;
    static final int BORDE   = 0xFF2E3A48;
    static final int GRIS    = 0xFF7A8896;

    float scale;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        scale = getResources().getDisplayMetrics().density;

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        setContentView(root);

        
        LogoView logo = new LogoView(this);
        FrameLayout.LayoutParams llp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0);
        llp.topMargin = 0;
        
        logo.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(logo);

        
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        rlp.bottomMargin = (int)(30 * scale);
        row.setLayoutParams(rlp);

        row.addView(makeBotonCircular(160, ACENTO, "play", () ->
                startActivity(new Intent(this, SlotActivity.class))), circularLP(false));
        row.addView(makeBotonCircular(160, GRIS, "gear", () ->
                startActivity(new Intent(this, SettingsActivity.class))), circularLP(true));
        row.addView(makeBotonCircular(160, GRIS, "exit", this::finish), circularLP(true));

        root.addView(row);
    }

    private LinearLayout.LayoutParams circularLP(boolean margen) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        if (margen) lp.leftMargin = (int)(28 * scale);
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
        g.setColor(OSCURO);
        g.setStroke((int)(2 * scale), BORDE);
        fondo.setBackground(g);
        f.addView(fondo);

        ImageView ic = new ImageView(this);
        int isz = (int)(sz * 0.50f);
        ic.setImageBitmap(iconoBitmap(isz, icono, colorIcono));
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(isz, isz, Gravity.CENTER);
        ic.setLayoutParams(ilp);
        f.addView(ic);

        f.setClickable(true);
        f.setFocusable(true);
        f.setOnTouchListener((v, ev) -> {
            if (ev.getAction() == MotionEvent.ACTION_DOWN) {
                v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(80).start();
            } else if (ev.getAction() == MotionEvent.ACTION_UP || ev.getAction() == MotionEvent.ACTION_CANCEL) {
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
            case "play": {
                Path t = new Path();
                t.moveTo(cx - r * 0.6f, cy - r);
                t.lineTo(cx + r * 1.0f, cy);
                t.lineTo(cx - r * 0.6f, cy + r);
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
                p.setColor(OSCURO);
                c.drawCircle(cx, cy, r * 0.30f, p);
                break;
            }
            case "exit": {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(size * 0.10f);
                android.graphics.RectF marco = new android.graphics.RectF(
                        cx - r * 0.85f, cy - r, cx + r * 0.25f, cy + r);
                c.drawRect(marco, p);
                p.setStyle(Paint.Style.FILL);
                Path f = new Path();
                f.moveTo(cx + r * 0.25f, cy - r * 0.55f);
                f.lineTo(cx + r * 1.0f, cy);
                f.lineTo(cx + r * 0.25f, cy + r * 0.55f);
                f.close();
                c.drawPath(f, p);
                break;
            }
        }
        return b;
    }

    
    
    
    
    
    static class LogoView extends View implements Choreographer.FrameCallback {

        static final int N = 8;
        static final String LETRAS = "UMBRATUM";
        static final float ELEV = 0.42f;         
        static final float VELOCIDAD = 0.85f;    
        
        static final float ARC = 1.92f;          


        
        static final int STARS = 60;

        final Paint paintTexto = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint paintEclipse = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint paintHalo = new Paint(Paint.ANTI_ALIAS_FLAG);

        float angle = 0f;
        float starsScroll = 0f;
        long lastNanos = 0L;
        boolean running = false;

        float cx, cy, eclipseR, orbR, fDist, textSize;
        float w, h;                                  
        final float[] starX = new float[STARS];
        final float[] starY = new float[STARS];
        final float[] starS = new float[STARS];
        final java.util.Random rng = new java.util.Random(1337);
        boolean starsInit = false;

        
        static final int DEBRIS = 11;
        final float[] dBx = new float[DEBRIS];
        final float[] dBy = new float[DEBRIS];
        final float[] dBr = new float[DEBRIS];
        final float[] dBro = new float[DEBRIS];
        final float[] dBrv = new float[DEBRIS];
        final float[] dBdr = new float[DEBRIS];
        final float[] dBph = new float[DEBRIS];
        final int[]   dBtipo = new int[DEBRIS];
        boolean debrisInit = false;

        public LogoView(Context c) {
            super(c);
            paintTexto.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
            paintTexto.setColor(0xFFFFFFFF);
            paintTexto.setTextAlign(Paint.Align.CENTER);
            paintTexto.setShadowLayer(18f, 0f, 0f, 0xFF80C8E0);
            setLayerType(LAYER_TYPE_HARDWARE, null);
        }

        @Override protected void onSizeChanged(int nw, int nh, int ow, int oh) {
            w = nw; h = nh;
            cx = nw / 2f;
            cy = nh * 0.42f;                          
            float base = Math.min(nw, nh);
            eclipseR = base * 0.13f;
            orbR = eclipseR * 1.75f;
            fDist = orbR * 2.6f;                      
            textSize = eclipseR * 0.60f;
            paintTexto.setTextSize(textSize);
            if (!starsInit) { initStars(); starsInit = true; }
            if (!debrisInit) { initDebris(); debrisInit = true; }
        }

        private void initDebris() {
            java.util.Random r = new java.util.Random(44021L);
            for (int i = 0; i < DEBRIS; i++) {
                double ang = r.nextDouble() * 6.2832;
                float rad = (float) Math.sqrt(r.nextDouble());
                dBx[i] = (float) Math.cos(ang) * rad * 0.9f;
                dBy[i] = (float) Math.sin(ang) * rad * 0.55f;
                dBr[i] = 0.045f + r.nextFloat() * 0.10f;
                dBro[i] = r.nextFloat() * 6.2832f;
                dBrv[i] = (r.nextFloat() - 0.5f) * 0.30f;
                dBdr[i] = 4f + r.nextFloat() * 8f;
                dBph[i] = r.nextFloat() * 6.2832f;
                dBtipo[i] = r.nextFloat() < 0.30f ? 1 : 0;
            }
        }

        private void initStars() {
            for (int i = 0; i < STARS; i++) {
                starX[i] = rng.nextFloat() * w;
                starY[i] = rng.nextFloat() * h * 0.85f;
                starS[i] = 0.8f + rng.nextFloat() * 1.8f;
            }
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            running = true;
            lastNanos = 0L;
            Choreographer.getInstance().postFrameCallback(this);
        }

        @Override protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            running = false;
            Choreographer.getInstance().removeFrameCallback(this);
        }

        @Override public void doFrame(long frameTimeNanos) {
            if (!running) return;
            if (lastNanos != 0L) {
                float dt = (frameTimeNanos - lastNanos) / 1_000_000_000f;
                if (dt > 0.1f) dt = 0.1f;
                angle += dt * VELOCIDAD;
                if (angle > 6.2831853f) angle -= 6.2831853f;
                
                starsScroll -= dt * 8f;
                for (int i = 0; i < STARS; i++) {
                    starX[i] += dt * (2.5f + starS[i] * 1.5f);
                    if (starX[i] > w + 6f) starX[i] -= (w + 12f);
                }
                for (int i = 0; i < DEBRIS; i++) {
                    dBro[i] += dBrv[i] * dt;
                    dBph[i] += dt * 0.4f;
                }
            }
            lastNanos = frameTimeNanos;
            invalidate();
            Choreographer.getInstance().postFrameCallback(this);
        }

        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            drawEstrellas(c);
            drawSol(c);
            drawEscombros(c);
            drawHalo(c);

            float sinE = (float) Math.sin(ELEV);
            float cosE = (float) Math.cos(ELEV);

            
            float[] sx = new float[N], sy = new float[N], sc = new float[N], al = new float[N];
            float[] z = new float[N];
            
            
            float lettersSpan = (float) ((N - 1) * (ARC / (N - 1)));
            for (int i = 0; i < N; i++) {
                float local = ((N - 1) * 0.5f - i) / (N - 1);   
                float th = angle + local * ARC;
                float x3 = (float) Math.cos(th) * orbR;
                float z3 = (float) Math.sin(th) * orbR;   
                float y3 = z3 * sinE;                     
                z[i] = z3 * cosE;
                
                float t = (z3 / orbR + 1f) * 0.5f;
                
                float esc = (float) Math.pow(t, 2.4) * 1.35f + 0.04f;
                if (esc > 1.55f) esc = 1.55f;
                sx[i] = cx + x3;
                sy[i] = cy + y3;
                sc[i] = esc;
                
                al[i] = (float) Math.pow(t, 1.8);
            }

            
            for (int i = 0; i < N; i++) if (z[i] < 0) drawLetra(c, i, sx, sy, sc, al);
            
            drawEclipse(c);
            
            for (int i = 0; i < N; i++) if (z[i] >= 0) drawLetra(c, i, sx, sy, sc, al);
        }

        private void drawLetra(Canvas c, int i, float[] sx, float[] sy, float[] sc, float[] al) {
            int a = (int) (al[i] * 255f);
            int base = paintTexto.getColor();
            int color = (a << 24) | (base & 0x00FFFFFF);
            paintTexto.setColor(color);
            float oldSize = paintTexto.getTextSize();
            paintTexto.setTextSize(textSize * sc[i]);
            c.drawText(String.valueOf(LETRAS.charAt(i)), sx[i], sy[i], paintTexto);
            paintTexto.setTextSize(oldSize);
            paintTexto.setColor(base);
        }

        private void drawEclipse(Canvas c) {
            
            paintEclipse.setStyle(Paint.Style.FILL);
            paintEclipse.setColor(0xFF05050A);
            paintEclipse.setShader(null);
            c.drawCircle(cx, cy, eclipseR, paintEclipse);

            
            paintEclipse.setStyle(Paint.Style.STROKE);
            paintEclipse.setStrokeWidth(eclipseR * 0.05f);
            paintEclipse.setColor(0xFFB8E0F0);
            c.drawCircle(cx, cy, eclipseR, paintEclipse);

            
            paintEclipse.setStrokeWidth(eclipseR * 0.02f);
            paintEclipse.setColor(0x66B8E0F0);
            c.drawCircle(cx, cy, eclipseR * 1.18f, paintEclipse);

            
            paintEclipse.setStrokeWidth(eclipseR * 0.04f);
            paintEclipse.setColor(0x55B8E0F0);
            c.drawLine(cx - eclipseR * 1.55f, cy, cx - eclipseR * 1.20f, cy, paintEclipse);
            c.drawLine(cx + eclipseR * 1.20f, cy, cx + eclipseR * 1.55f, cy, paintEclipse);
        }

        private void drawHalo(Canvas c) {
            
            float r1 = eclipseR * 6.5f;
            RadialGradient g1 = new RadialGradient(cx, cy, r1,
                    new int[]{0x24204860, 0x10101820, 0x00000000},
                    new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP);
            paintHalo.setShader(g1);
            paintHalo.setStyle(Paint.Style.FILL);
            c.drawCircle(cx, cy, r1, paintHalo);
            
            float r2 = eclipseR * 3.2f;
            RadialGradient g2 = new RadialGradient(cx, cy, r2,
                    new int[]{0x500A3050, 0x24203048, 0x00000000},
                    new float[]{0.0f, 0.35f, 1f}, Shader.TileMode.CLAMP);
            paintHalo.setShader(g2);
            c.drawCircle(cx, cy, r2, paintHalo);
            
            float r3 = eclipseR * 1.9f;
            RadialGradient g3 = new RadialGradient(cx, cy, r3,
                    new int[]{0x7030A0C0, 0x40184060, 0x00000000},
                    new float[]{0.0f, 0.30f, 1f}, Shader.TileMode.CLAMP);
            paintHalo.setShader(g3);
            c.drawCircle(cx, cy, r3, paintHalo);
        }

        
        private void drawSol(Canvas c) {
            float sx = w * 0.16f;
            float sy = h * 0.16f;
            float sr = Math.min(w, h) * 0.10f;
            RadialGradient halo = new RadialGradient(sx, sy, sr * 4.5f,
                    new int[]{0x66FFD080, 0x22C08040, 0x00000000},
                    new float[]{0.10f, 0.42f, 1f}, Shader.TileMode.CLAMP);
            paintHalo.setShader(halo);
            c.drawCircle(sx, sy, sr * 4.5f, paintHalo);
            paintHalo.setShader(null);
            paintHalo.setColor(0xFFFFE0A0);
            c.drawCircle(sx, sy, sr, paintHalo);
            paintHalo.setColor(0xFFFFF4C8);
            c.drawCircle(sx, sy, sr * 0.55f, paintHalo);
        }

        
        private void drawEstrellas(Canvas c) {
            paintHalo.setShader(null);
            for (int i = 0; i < STARS; i++) {
                float x = starX[i];
                
                if (x < -6f) x += (w + 12f);
                int alpha = 0x60 + (int) ((starS[i] - 0.8f) / 1.8f * 0x90f);
                paintHalo.setColor((alpha << 24) | 0xFFFFFF);
                c.drawCircle(x, starY[i], starS[i], paintHalo);
            }
        }

        
        private void drawEscombros(Canvas c) {
            float clusterX = w * 0.20f;
            float clusterY = h * 0.26f;
            float size = Math.min(w, h) * 0.055f;
            paintHalo.setShader(null);

            for (int i = 0; i < DEBRIS; i++) {
                float px = clusterX + dBx[i] * size * 4.5f;
                float py = clusterY + dBy[i] * size * 4.5f + (float) Math.sin(dBph[i]) * dBdr[i];
                float rr = dBr[i] * size * 2.2f;
                float rot = dBro[i];
                if (dBtipo[i] == 1) drawPanel(c, px, py, rr, rot);
                else               drawChapa(c, px, py, rr, rot);
            }

            long tms = android.os.SystemClock.uptimeMillis();
            float blink = (float) (0.5 + 0.5 * Math.sin(tms * 0.005));
            paintHalo.setColor(((int) (0x90 * blink) << 24) | 0xFFD060);
            c.drawCircle(clusterX + size * 1.2f, clusterY - size * 0.9f, size * 0.18f, paintHalo);
            paintHalo.setColor(((int) (0x70 * (1 - blink)) << 24) | 0xFFA040);
            c.drawCircle(clusterX - size * 1.5f, clusterY + size * 0.6f, size * 0.14f, paintHalo);
        }

        
        private void drawChapa(Canvas c, float x, float y, float r, float rot) {
            java.util.Random rnd = new java.util.Random((long) (x * 17 + y * 71));
            int nv = 5;
            float[] vx = new float[nv], vy = new float[nv];
            for (int i = 0; i < nv; i++) {
                double ang = rot + i * (2 * Math.PI / nv);
                float rr = r * (0.6f + rnd.nextFloat() * 0.7f);
                vx[i] = x + (float) Math.cos(ang) * rr;
                vy[i] = y + (float) Math.sin(ang) * rr;
            }
            Path p = new Path();
            p.moveTo(vx[0], vy[0]);
            for (int i = 1; i < nv; i++) p.lineTo(vx[i], vy[i]);
            p.close();
            paintHalo.setColor(0xFF9AA0A8);
            c.drawPath(p, paintHalo);
            paintHalo.setColor(0xFF5A6068);
            c.drawCircle(x + r * 0.15f, y + r * 0.15f, r * 0.45f, paintHalo);
            paintHalo.setColor(0xFFE8ECF0);
            paintHalo.setStyle(Paint.Style.STROKE);
            paintHalo.setStrokeWidth(Math.max(1.2f, r * 0.10f));
            c.drawPath(p, paintHalo);
            paintHalo.setStyle(Paint.Style.FILL);
        }

        
        private void drawPanel(Canvas c, float x, float y, float r, float rot) {
            float hw = r * 0.95f, hh = r * 0.55f;
            c.save();
            c.rotate((float) Math.toDegrees(rot), x, y);
            paintHalo.setColor(0xFF1A2848);
            c.drawRect(x - hw, y - hh, x + hw, y + hh, paintHalo);
            paintHalo.setColor(0xFFD6A040);
            paintHalo.setStyle(Paint.Style.STROKE);
            paintHalo.setStrokeWidth(Math.max(1f, r * 0.06f));
            int cols = 3, rows = 2;
            for (int i = 1; i < cols; i++) {
                float cx2 = x - hw + (i / (float) cols) * (hw * 2f);
                c.drawLine(cx2, y - hh, cx2, y + hh, paintHalo);
            }
            for (int j = 1; j < rows; j++) {
                float cy2 = y - hh + (j / (float) rows) * (hh * 2f);
                c.drawLine(x - hw, cy2, x + hw, cy2, paintHalo);
            }
            paintHalo.setColor(0xFFE0C080);
            c.drawRect(x - hw, y - hh, x + hw, y + hh, paintHalo);
            c.restore();
            
            paintHalo.setStyle(Paint.Style.FILL);
            paintHalo.setColor(0xFF0A0A14);
            Path gap = new Path();
            gap.moveTo(x + hw * 0.4f, y - hh);
            gap.lineTo(x + hw, y - hh);
            gap.lineTo(x + hw, y + hh * 0.2f);
            gap.close();
            c.drawPath(gap, paintHalo);
        }

    }
}
