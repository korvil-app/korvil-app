package br.com.korvil.kl.telinha;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;

/**
 * Execução direta na tela: o corvo Kai sai do círculo (o círculo some
 * rapidinho, tipo mágica, sem círculo vazio), voa batendo as asas até o
 * alvo, bate o bico ao clicar (ou segura com as garras ao arrastar) e
 * volta para o lugar dele no lado direito, onde o círculo reaparece na
 * forma original. Usa o corvo original recortado, sem redesenhar.
 * Janela leve, sem tocar na tela (não trava o que está embaixo).
 */
final class AnimacaoKai {
    private AnimacaoKai() {}

    interface AoChegar { void chegou(); }

    static void voarAte(Context contexto, Rect alvo, boolean arrastando,
                        AoChegar aoChegar, Runnable aoVoltar) {
        if (alvo == null || !Settings.canDrawOverlays(contexto)) {
            if (aoChegar != null) aoChegar.chegou();
            if (aoVoltar != null) aoVoltar.run();
            return;
        }
        WindowManager wm = (WindowManager)
                contexto.getSystemService(Context.WINDOW_SERVICE);
        Point tela = new Point();
        wm.getDefaultDisplay().getRealSize(tela);
        int tam = Ui.dp(contexto, 86);
        int casaX = tela.x - tam - Ui.dp(contexto, 10);
        int casaY = tela.y - tam - Ui.dp(contexto, 140);
        int alvoX = clamp(alvo.centerX() - tam / 2, 0, tela.x - tam);
        int alvoY = clamp(alvo.centerY() - tam / 2, 0, tela.y - tam);

        FrameLayout caixa = new FrameLayout(contexto);
        ImageView corvo = new ImageView(contexto);
        corvo.setImageResource(R.drawable.kai_corvo);
        corvo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        caixa.addView(corvo, new FrameLayout.LayoutParams(tam, tam));
        AnelKai anel = new AnelKai(contexto);
        anel.definirEstado(AnelKai.GIRANDO);
        caixa.addView(anel, new FrameLayout.LayoutParams(tam, tam));

        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                tam, tam, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START;
        p.x = casaX;
        p.y = casaY;
        try {
            wm.addView(caixa, p);
        } catch (Exception e) {
            if (aoChegar != null) aoChegar.chegou();
            if (aoVoltar != null) aoVoltar.run();
            return;
        }

        // Sai do círculo: o anel some rapidinho, fica só o Kai voando.
        anel.animate().alpha(0f).setDuration(220).start();
        voar(wm, caixa, corvo, p, casaX, casaY, alvoX, alvoY, () -> {
            // Bico no alvo (ou garras segurando, se arrastando).
            corvo.animate()
                    .translationY(arrastando ? Ui.dp(contexto, 6)
                            : Ui.dp(contexto, 12))
                    .rotation(arrastando ? 0f : 14f)
                    .scaleX(0.92f).scaleY(0.92f)
                    .setDuration(160)
                    .withEndAction(() -> {
                        if (aoChegar != null) aoChegar.chegou();
                        corvo.animate().translationY(0).rotation(0)
                                .scaleX(1f).scaleY(1f).setDuration(160)
                                .withEndAction(() -> new Handler(
                                        Looper.getMainLooper())
                                        .postDelayed(() -> voar(wm, caixa,
                                                corvo, p, alvoX, alvoY,
                                                casaX, casaY, () -> {
                                                    anel.setAlpha(1f);
                                                    anel.definirEstado(
                                                            AnelKai.PARADO);
                                                    new Handler(Looper
                                                            .getMainLooper())
                                                            .postDelayed(() -> {
                                                                try {
                                                                    wm.removeView(caixa);
                                                                } catch (Exception i) { }
                                                                if (aoVoltar != null) {
                                                                    aoVoltar.run();
                                                                }
                                                            }, 260);
                                                }), arrastando ? 700 : 250))
                                .start();
                    }).start();
        });
    }

    private static void voar(WindowManager wm, View caixa, ImageView corvo,
                             WindowManager.LayoutParams p,
                             int deX, int deY, int paraX, int paraY,
                             Runnable fim) {
        // Asas batendo: balanço rápido + inclinação para o lado do voo.
        ValueAnimator asas = ValueAnimator.ofFloat(0f, 1f);
        asas.setDuration(240);
        asas.setRepeatCount(ValueAnimator.INFINITE);
        asas.addUpdateListener(a -> {
            float f = (float) a.getAnimatedValue();
            corvo.setTranslationY((float) Math.sin(f * Math.PI * 2) * -7f);
            corvo.setScaleY(1f + (float) Math.sin(f * Math.PI * 2) * 0.06f);
        });
        corvo.setRotation(paraX < deX ? -10f : 10f);
        asas.start();

        ValueAnimator voo = ValueAnimator.ofFloat(0f, 1f);
        voo.setDuration(650);
        voo.setInterpolator(new AccelerateDecelerateInterpolator());
        voo.addUpdateListener(a -> {
            float f = (float) a.getAnimatedValue();
            p.x = (int) (deX + (paraX - deX) * f);
            // Arco de voo: sobe no meio do caminho.
            p.y = (int) (deY + (paraY - deY) * f
                    - Math.sin(f * Math.PI) * 70);
            try { wm.updateViewLayout(caixa, p); } catch (Exception i) { }
        });
        voo.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator animation) {
                asas.cancel();
                corvo.setRotation(0f);
                corvo.setTranslationY(0f);
                corvo.setScaleY(1f);
                p.x = paraX;
                p.y = paraY;
                try { wm.updateViewLayout(caixa, p); } catch (Exception i) { }
                fim.run();
            }
        });
        voo.start();
    }

    /** Destaque luminoso ao redor do alvo enquanto executa. */
    static void destacar(Context contexto, Rect alvo) {
        if (alvo == null || !Settings.canDrawOverlays(contexto)) return;
        WindowManager wm = (WindowManager)
                contexto.getSystemService(Context.WINDOW_SERVICE);
        View brilho = new View(contexto);
        android.graphics.drawable.GradientDrawable g =
                new android.graphics.drawable.GradientDrawable();
        g.setColor(0x2200E5FF);
        g.setCornerRadius(Ui.dp(contexto, 14));
        g.setStroke(Ui.dp(contexto, 3), Ui.CIANO);
        brilho.setBackground(g);
        int margem = Ui.dp(contexto, 6);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                alvo.width() + margem * 2, alvo.height() + margem * 2,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START;
        p.x = alvo.left - margem;
        p.y = alvo.top - margem;
        try {
            wm.addView(brilho, p);
            brilho.animate().alpha(0.25f).setDuration(350)
                    .withEndAction(() -> brilho.animate().alpha(1f)
                            .setDuration(350)
                            .withEndAction(() -> new Handler(
                                    Looper.getMainLooper()).postDelayed(() -> {
                                try { wm.removeView(brilho); }
                                catch (Exception i) { }
                            }, 500)).start()).start();
        } catch (Exception ignorado) { }
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
