package br.com.korvil.kl.telinha;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;

/**
 * Botao "Agrupar" ao lado da tesourinha na tela de recentes
 * (segundo plano, subindo de baixo para cima).
 *
 * A tela de recentes e do sistema (SystemUI/launcher): nenhum
 * aplicativo entra dentro dela. O jeito nativo possivel e este:
 * a acessibilidade do KORVIL detecta que os recentes abriram e
 * desenha o botao por sobreposicao (TYPE_APPLICATION_OVERLAY,
 * ou a camada de acessibilidade) exatamente ao lado da
 * tesourinha nativa, embaixo. Ao sair dos recentes, some.
 * Tocar abre o agrupamento dentro do KORVIL.
 *
 * Requer: acessibilidade do Kai ligada (ja usada) e permissao
 * "aparecer sobre outros aplicativos" (ja pedida pelo app).
 */
final class AgruparRecentes {
    private static Button botao;
    private static WindowManager wm;

    private AgruparRecentes() { }

    /** Chamado pela acessibilidade a cada troca de janela. */
    static void janelaMudou(AccessibilityService servico, String pacote,
                            String classe) {
        if (ehRecentes(pacote, classe)) mostrar(servico);
        else esconder();
    }

    private static boolean ehRecentes(String pacote, String classe) {
        if (pacote == null) return false;
        String c = classe == null ? "" : classe.toLowerCase();
        boolean sistema = pacote.equals("com.android.systemui")
                || pacote.contains("launcher")
                || pacote.contains("quickstep");
        return sistema && (c.contains("recents") || c.contains("overview")
                || c.contains("recent"));
    }

    private static void mostrar(final AccessibilityService servico) {
        if (botao != null) return;
        Context ctx = servico.getApplicationContext();
        if (Build.VERSION.SDK_INT >= 23
                && !Settings.canDrawOverlays(ctx)) return;
        wm = (WindowManager) ctx.getSystemService(
                Context.WINDOW_SERVICE);
        if (wm == null) return;
        DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
        float d = dm.density;

        Button b = new Button(ctx);
        b.setText("✂ Agrupar");
        b.setTextColor(Color.parseColor("#00d5ff"));
        b.setTextSize(15);
        b.setAllCaps(false);
        GradientDrawable fundo = new GradientDrawable();
        fundo.setColor(Color.parseColor("#041824"));
        fundo.setCornerRadius(999 * d);
        fundo.setStroke((int) (2 * d), Color.parseColor("#00d5ff"));
        b.setBackground(fundo);
        b.setOnClickListener(v -> {
            esconder();
            Intent i = new Intent(ctx, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            i.putExtra("abrir_url",
                    "https://korvil-app.github.io/korvil-app"
                            + "/funcoes/agrupamento/index.html");
            ctx.startActivity(i);
        });

        int tipo = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                (int) (56 * d), tipo,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        // Ao lado da tesourinha nativa: fileira de botoes embaixo
        // dos recentes (cadeado | tesourinha | Agrupar).
        p.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        p.x = (int) (110 * d);
        p.y = (int) (150 * d);
        try {
            wm.addView(b, p);
            botao = b;
        } catch (Exception ignorado) {
            botao = null;
        }
    }

    static void esconder() {
        if (botao != null && wm != null) {
            try { wm.removeView(botao); } catch (Exception ignorado) { }
        }
        botao = null;
    }
}
