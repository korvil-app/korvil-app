package br.com.korvil.app;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.Button;
import android.widget.TextView;

/** Identidade visual KORVIL: preto, roxo e azul neon, K dourado. */
final class Ui {
    static final int ROXO = Color.parseColor("#762ED0");
    static final int AZUL = Color.parseColor("#2563EB");
    static final int PRETO = Color.parseColor("#050b14");
    static final int DOURADO = Color.parseColor("#F5C542");
    static final int CIANO = Color.parseColor("#00E5FF");
    static final int PRATA = Color.parseColor("#C0C8D4");

    private Ui() {}

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    /** Bolinha do Kai: redonda, boiando sobre a tela, com o K do KORVIL. */
    static TextView bolhaKai(Context c) {
        TextView t = new TextView(c);
        t.setText("K");
        t.setTextColor(DOURADO);
        t.setTextSize(26);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{ROXO, AZUL, Color.parseColor("#0a0030")});
        g.setShape(GradientDrawable.OVAL);
        g.setStroke(dp(c, 2), CIANO);
        t.setBackground(g);
        t.setElevation(dp(c, 8));
        t.setContentDescription("Kai flutuante do KORVIL");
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
        b.setTextSize(14);
        b.setAllCaps(false);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor("#2a0a5e"));
        g.setCornerRadius(dp(c, 10));
        g.setStroke(dp(c, 1), ROXO);
        b.setBackground(g);
        return b;
    }
}
