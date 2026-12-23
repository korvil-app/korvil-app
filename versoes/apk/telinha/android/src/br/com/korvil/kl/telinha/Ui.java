package br.com.korvil.kl.telinha;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.Outline;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.Button;
import android.widget.ImageView;

/** Identidade visual do Kai/KORVIL: preto, roxo e ciano neon. */
final class Ui {
    static final int ROXO = Color.parseColor("#762ED0");
    static final int PRETO = Color.parseColor("#050b14");
    static final int DOURADO = Color.parseColor("#F5C542");
    static final int CIANO = Color.parseColor("#00E5FF");
    static final int PRATA = Color.parseColor("#C0C8D4");

    private Ui() {}

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** Bolinha do Kai: o ícone do Kai boiando sobre a tela. */
    static ImageView bolha(Context c) {
        ImageView t = new ImageView(c);
        t.setImageResource(R.mipmap.ic_launcher);
        t.setScaleType(ImageView.ScaleType.CENTER_CROP);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(PRETO);
        g.setStroke(dp(c, 2), CIANO);
        t.setBackground(g);
        t.setClipToOutline(true);
        t.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) {
                o.setOval(0, 0, v.getWidth(), v.getHeight());
            }
        });
        t.setElevation(dp(c, 8));
        t.setContentDescription("Kai flutuante");
        return t;
    }

    static GradientDrawable painel(Context c) {
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.parseColor("#12002e"), PRETO});
        g.setCornerRadius(dp(c, 16));
        g.setStroke(dp(c, 1.5f), CIANO);
        return g;
    }

    static Button botao(Context c, String texto) {
        Button b = new Button(c);
        b.setText(texto);
        b.setTextColor(Color.WHITE);
        b.setTextSize(13);
        b.setAllCaps(false);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(c, 10), dp(c, 6), dp(c, 10), dp(c, 6));
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor("#2a0a5e"));
        g.setCornerRadius(dp(c, 10));
        g.setStroke(dp(c, 1), ROXO);
        b.setBackground(g);
        return b;
    }
}
