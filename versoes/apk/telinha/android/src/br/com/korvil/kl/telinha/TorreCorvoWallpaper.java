package br.com.korvil.kl.telinha;

import android.app.WallpaperManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

/**
 * Papel de parede vivo Torre Corvo: torre escura, lua e corvo do
 * Kai desenhados no aparelho, sem imagem externa. Quem ativa e o
 * dono, na tela do Android (nenhum aplicativo troca sozinho).
 */
public class TorreCorvoWallpaper extends WallpaperService {
    static void pedirAtivar(Context c) {
        try {
            Intent i = new Intent(
                    WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
            i.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    new ComponentName(c, TorreCorvoWallpaper.class));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Exception e) {
            try {
                Intent i = new Intent(
                        WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(i);
            } catch (Exception ignorado) { }
        }
    }

    @Override public Engine onCreateEngine() {
        return new Motor();
    }

    private class Motor extends Engine {
        private final Handler agenda =
                new Handler(Looper.getMainLooper());
        private boolean visivel;
        private float fase;
        private final Runnable desenhar = new Runnable() {
            @Override public void run() {
                desenharQuadro();
                if (visivel) {
                    fase += 0.02f;
                    agenda.postDelayed(this, 120);
                }
            }
        };

        @Override public void onVisibilityChanged(boolean v) {
            visivel = v;
            agenda.removeCallbacks(desenhar);
            if (v) agenda.post(desenhar);
        }

        @Override public void onSurfaceDestroyed(SurfaceHolder h) {
            visivel = false;
            agenda.removeCallbacks(desenhar);
            super.onSurfaceDestroyed(h);
        }

        private void desenharQuadro() {
            SurfaceHolder holder = getSurfaceHolder();
            Canvas cv = null;
            try {
                cv = holder.lockCanvas();
                if (cv == null) return;
                int w = cv.getWidth(), h = cv.getHeight();
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(Color.parseColor("#050B14"));
                cv.drawRect(0, 0, w, h, p);
                p.setColor(Color.parseColor("#BFEFFF"));
                cv.drawCircle(w * 0.78f, h * 0.16f, w * 0.09f, p);
                p.setColor(Color.parseColor("#050B14"));
                cv.drawCircle(w * 0.75f, h * 0.14f, w * 0.08f, p);
                float base = h * 0.92f;
                float cx = w * 0.5f;
                Path torre = new Path();
                torre.moveTo(cx - w * 0.16f, base);
                torre.lineTo(cx - w * 0.10f, h * 0.34f);
                torre.lineTo(cx, h * 0.20f);
                torre.lineTo(cx + w * 0.10f, h * 0.34f);
                torre.lineTo(cx + w * 0.16f, base);
                torre.close();
                p.setColor(Color.parseColor("#0A1626"));
                cv.drawPath(torre, p);
                p.setStrokeWidth(3f);
                p.setStyle(Paint.Style.STROKE);
                p.setColor(Color.parseColor("#22C8F2"));
                cv.drawPath(torre, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(Color.parseColor("#FFE9A8"));
                for (int i = 0; i < 5; i++) {
                    float y = h * (0.42f + i * 0.09f);
                    float brilho = (float) (0.5 + 0.5
                            * Math.sin(fase * 3 + i));
                    p.setAlpha(120 + (int) (120 * brilho));
                    cv.drawRect(cx - w * 0.025f, y,
                            cx + w * 0.025f, y + h * 0.035f, p);
                }
                p.setAlpha(255);
                float corvoX = cx + (float) Math.sin(fase) * w * 0.18f;
                float corvoY = h * 0.24f
                        + (float) Math.cos(fase * 1.4) * h * 0.02f;
                Path corvo = new Path();
                corvo.moveTo(corvoX - w * 0.07f, corvoY);
                corvo.quadTo(corvoX, corvoY - h * 0.03f,
                        corvoX + w * 0.07f, corvoY);
                corvo.quadTo(corvoX, corvoY + h * 0.015f,
                        corvoX - w * 0.07f, corvoY);
                p.setColor(Color.BLACK);
                cv.drawPath(corvo, p);
            } catch (Exception ignorado) {
            } finally {
                if (cv != null) {
                    try { holder.unlockCanvasAndPost(cv); }
                    catch (Exception ignorado) { }
                }
            }
        }
    }
}
