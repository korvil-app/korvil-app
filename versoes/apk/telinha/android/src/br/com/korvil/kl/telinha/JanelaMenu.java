package br.com.korvil.kl.telinha;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.widget.FrameLayout;

/**
 * Raiz segura das janelas flutuantes: Voltar, tocar fora, arrastar
 * de volta para a borda e 30s sem toque fecham (nada fica preso
 * cobrindo a tela).
 */
final class JanelaMenu extends FrameLayout {
    private Runnable fechar;
    private int dirX, dirY, limiar;
    private float inicioX, inicioY;
    private final Handler agenda = new Handler(Looper.getMainLooper());
    private final Runnable porTempo = () -> {
        if (fechar != null) fechar.run();
    };

    JanelaMenu(Context c) {
        super(c);
        setFocusable(true);
        setFocusableInTouchMode(true);
    }

    void configurar(Runnable aoFechar, int dx, int dy, int limiarPx) {
        fechar = aoFechar;
        dirX = dx;
        dirY = dy;
        limiar = Math.max(limiarPx, 80);
        agenda.removeCallbacks(porTempo);
        // v219: menu esquerdo das IAs nao some sozinho (so fecha
        // na setinha/toque fora/Voltar/arrastar p/ a borda).
        if (!(dx == -1 && dy == 0)) agenda.postDelayed(porTempo, 30000);
    }

    @Override public boolean dispatchKeyEvent(KeyEvent evento) {
        if (evento.getKeyCode() == KeyEvent.KEYCODE_BACK
                && evento.getAction() == KeyEvent.ACTION_UP
                && fechar != null) {
            fechar.run();
            return true;
        }
        return super.dispatchKeyEvent(evento);
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        agenda.removeCallbacks(porTempo);
        if (!(dirX == -1 && dirY == 0)) agenda.postDelayed(porTempo, 30000);
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            inicioX = e.getRawX();
            inicioY = e.getRawY();
        } else if (e.getAction() == MotionEvent.ACTION_MOVE
                && fechar != null) {
            float dx = e.getRawX() - inicioX;
            float dy = e.getRawY() - inicioY;
            if ((dirX != 0 && dx * dirX > limiar)
                    || (dirY != 0 && dy * dirY > limiar)) {
                fechar.run();
                return true;
            }
        }
        return super.onInterceptTouchEvent(e);
    }

    @Override protected void onDetachedFromWindow() {
        agenda.removeCallbacks(porTempo);
        super.onDetachedFromWindow();
    }
}
