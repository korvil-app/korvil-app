package br.com.korvil.kl.telinha;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * Círculo neon azul turquesa/ciano do Kai, 3 estados:
 * PULSANDO = chamou o nome, aguardando comando (batida de coração);
 * FIXO = ele está falando o comando (luz fixa/estática);
 * GIRANDO = executando (luz neon girando em sentido horário).
 */
public class AnelKai extends View {
    static final int PARADO = 0;
    static final int PULSANDO = 1;
    static final int FIXO = 2;
    static final int GIRANDO = 3;

    private final Paint tinta = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int estado = PARADO;
    private float fase;
    private ValueAnimator animador;

    public AnelKai(Context contexto) {
        super(contexto);
        tinta.setStyle(Paint.Style.STROKE);
        tinta.setStrokeCap(Paint.Cap.ROUND);
        setClickable(false);
        setFocusable(false);
    }

    void definirEstado(int novo) {
        if (estado == novo && animador != null && animador.isRunning()) return;
        estado = novo;
        if (animador != null) animador.cancel();
        if (estado == PULSANDO || estado == GIRANDO) {
            animador = ValueAnimator.ofFloat(0f, 1f);
            animador.setDuration(estado == GIRANDO ? 900 : 1100);
            animador.setRepeatCount(ValueAnimator.INFINITE);
            animador.setInterpolator(new LinearInterpolator());
            animador.addUpdateListener(a -> {
                fase = (float) a.getAnimatedValue();
                invalidate();
            });
            animador.start();
        }
        invalidate();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (animador != null) animador.cancel();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float largura = getWidth();
        float altura = getHeight();
        float raio = Math.min(largura, altura) / 2f;
        float cx = largura / 2f;
        float cy = altura / 2f;
        int ciano = Color.parseColor("#00E5FF");
        int turquesa = Color.parseColor("#00FFD5");

        if (estado == PARADO) {
            tinta.setColor(ciano);
            tinta.setAlpha(140);
            tinta.setStrokeWidth(Math.max(2f, raio * 0.07f));
            canvas.drawCircle(cx, cy, raio - tinta.getStrokeWidth(), tinta);
            return;
        }
        if (estado == FIXO) {
            tinta.setColor(turquesa);
            tinta.setAlpha(255);
            tinta.setStrokeWidth(Math.max(3f, raio * 0.11f));
            tinta.setShadowLayer(raio * 0.25f, 0, 0, ciano);
            canvas.drawCircle(cx, cy, raio - tinta.getStrokeWidth() - 2, tinta);
            tinta.clearShadowLayer();
            return;
        }
        if (estado == PULSANDO) {
            // Batida de coração: dois pulsos por ciclo.
            double batida = Math.max(0, Math.sin(fase * Math.PI * 2))
                    + 0.55 * Math.max(0, Math.sin((fase - 0.22) * Math.PI * 2));
            float escala = 0.86f + (float) (0.13 * Math.min(1, batida));
            tinta.setColor(ciano);
            tinta.setAlpha(120 + (int) (135 * Math.min(1, batida)));
            tinta.setStrokeWidth(Math.max(3f, raio * 0.12f));
            tinta.setShadowLayer(raio * 0.3f, 0, 0, turquesa);
            canvas.drawCircle(cx, cy,
                    (raio - tinta.getStrokeWidth() - 2) * escala, tinta);
            tinta.clearShadowLayer();
            return;
        }
        // GIRANDO: arco neon girando em sentido horário + anel fraco.
        tinta.setColor(ciano);
        tinta.setAlpha(70);
        tinta.setStrokeWidth(Math.max(2f, raio * 0.07f));
        float r = raio - Math.max(4f, raio * 0.14f);
        canvas.drawCircle(cx, cy, r, tinta);
        RectF arco = new RectF(cx - r, cy - r, cx + r, cy + r);
        tinta.setColor(turquesa);
        tinta.setAlpha(255);
        tinta.setStrokeWidth(Math.max(4f, raio * 0.15f));
        tinta.setShadowLayer(raio * 0.3f, 0, 0, ciano);
        canvas.drawArc(arco, -90 + fase * 360f, 110f, false, tinta);
        tinta.setColor(ciano);
        canvas.drawArc(arco, 90 + fase * 360f, 60f, false, tinta);
        tinta.clearShadowLayer();
    }
}
