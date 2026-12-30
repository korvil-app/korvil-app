package br.com.korvil.kl.telinha;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.HorizontalScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.JavascriptInterface;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * v39: 4 bordas neon azul turquesa/ciano sobrepostas em todas as telas
 * (overlay TYPE_APPLICATION_OVERLAY). A linha da borda NAO captura toque
 * (FLAG_NOT_TOUCHABLE): o app do meio navega normal. So a setinha central
 * de cada borda e tocavel/arrastavel e abre o menu daquela borda.
 * Acoes reais via acessibilidade/intents; o que o Android bloqueia
 * (banco/senha/seguranca) avisa em vez de fingir.
 */
final class BordasNeon {
    private static final List<View> JANELAS = new ArrayList<>();
    private static View menuAberto;
    // V123: instante do ultimo fechamento de menu/painel. Tocar na
    // setinha com o menu aberto fecha pelo toque-fora (DOWN) e o
    // mesmo toque (UP) reabria: menu preso na tela. O toque que
    // fechou nao reabre; o proximo clique abre de novo.
    private static volatile long ultimoFechamento;
    // v45: qual lado esta aberto (null = nenhum). Clicar de novo na
    // MESMA setinha fecha/sobe; antes reabria e travava na tela.
    private static String ladoAberto;
    private static final Map<String, TextView> SETAS = new HashMap<>();
    private static final Map<String, String> SETA_FECHADA = new HashMap<>();
    static {
        SETA_FECHADA.put("cima", "\u25BC");
        SETA_FECHADA.put("baixo", "\u25B2");
        SETA_FECHADA.put("esquerda", "\u25B6");
        SETA_FECHADA.put("direita", "\u25C0");
    }
    // v40: dentro do index do app = SEM bordas; fora (tela inicial,
    // outro app, navegador) = bolinha + 4 bordas. Estado com debounce
    // para nao piscar na troca de janela.
    private static volatile boolean dentroDoApp;
    private static final Handler AGENDA = new Handler(Looper.getMainLooper());
    private static Runnable trocaPendente;

    private BordasNeon() {}

    static boolean dentroDoApp() { return dentroDoApp; }

    static boolean ligada(Context c) {
        return Automacoes.ajuste(c, "bordas_neon", true);
    }

    // V86 (correcao dele): arrastar SO o icone do Kai pro xzinho no
    // meio da tela fecha SO o icone e MANTEM as bordas. Fechar tudo
    // (Kai+bordas, aplicativo todo) e SO no X do chat do Kai.
    static boolean fechadaNoX(Context c) {
        return Automacoes.ajuste(c, "kai_fechado_no_x", false);
    }
    static void fecharNoX(Context ctx) {
        Automacoes.prefs(ctx).edit().putBoolean("kai_fechado_no_x", true)
                .putBoolean("bolinha_auto", false).apply();
        fecharIndexNaTela(ctx);
        esconder(ctx);
    }
    static void reabrirDoX(Context ctx) {
        Automacoes.prefs(ctx).edit().putBoolean("kai_fechado_no_x", false).apply();
    }

    static synchronized void mostrar(Context ctx) {
        final Context c = ctx.getApplicationContext();
        if (!Automacoes.tileTopoLigado(c)) return; // V150 corvo desligado
        if (dentroDoApp || fechadaNoX(c) || !ligada(c) || !Settings.canDrawOverlays(c)) return;
        AGENDA.post(() -> { if (dentroDoApp) { aplicarVisibilidade(c, false); return; } montar(c); aplicarVisibilidade(c, true); HologramaKorvil.mostrarBarra(c); NativoPermanente.mostrarFaixa(c); });
    }

    /** Entrou no app (index normal, lista lateral das IAs): esconde as
     *  bordas na hora, sem remover as janelas (sem piscar ao voltar). */
    static synchronized void entrarNoApp(Context ctx) {
        dentroDoApp = true;
        final Context c = ctx.getApplicationContext();
        if (trocaPendente != null) AGENDA.removeCallbacks(trocaPendente);
        AGENDA.post(() -> { aplicarVisibilidade(c, false); fecharIndexNaTela(c); HologramaKorvil.esconderBarra(c); NativoPermanente.esconderFaixa(c); });
    }

    /** Saiu do app (segundo plano/tela inicial/outro app/navegador):
     *  mostra as 4 bordas de novo, com pequeno debounce anti-piscada. */
    static synchronized void sairDoApp(Context ctx) {
        dentroDoApp = false;
        final Context c = ctx.getApplicationContext();
        if (trocaPendente != null) AGENDA.removeCallbacks(trocaPendente);
        trocaPendente = () -> { if (Automacoes.tileTopoLigado(c) && !dentroDoApp && !fechadaNoX(c)) { mostrar(c); HologramaKorvil.mostrarBarra(c); NativoPermanente.mostrarFaixa(c); } };
        // V94: espera o gesto home/recents assentar antes de mostrar
        // as bordas; aos 250ms elas pipocavam por cima da animacao
        // do segundo plano e parecia preso/travado no app.
        AGENDA.postDelayed(trocaPendente, 700);
    }

    private static void aplicarVisibilidade(Context c, boolean visivel) {
        if (!visivel) fecharTudo(c);
        for (View v : JANELAS) v.setVisibility(visivel ? View.VISIBLE : View.GONE);
    }

    static synchronized void esconder(Context ctx) {
        final Context c = ctx.getApplicationContext();
        new Handler(Looper.getMainLooper()).post(() -> {
            WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
            fecharTudo(c);
            HologramaKorvil.removerBarra(c);
            NativoPermanente.removerFaixa(c);
            for (View v : JANELAS) {
                try { wm.removeView(v); } catch (Exception ignorado) { }
            }
            JANELAS.clear();
        });
    }

    private static WindowManager.LayoutParams params(int w, int h, int flags) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(w, h,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                flags, PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START;
        return p;
    }

    private static void montar(Context c) {
        if (!JANELAS.isEmpty()) return;
        WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
        Point tela = new Point();
        wm.getDefaultDisplay().getRealSize(tela);
        int esp = Ui.dp(c, 2); // v46: fina, externa, clique atravessa
        // linhas neon (nao capturam toque)
        // v51: SEM linha de cima (a barra opaca unica ja e o topo)
        int[][] linhas = {
            {0, 0, tela.x, esp},
            {0, tela.y - esp, tela.x, esp},
            {0, 0, esp, tela.y}, {tela.x - esp, 0, esp, tela.y}};
        for (int[] l : linhas) {
            View v = new View(c);
            GradientDrawable g = new GradientDrawable();
            g.setColor(Color.parseColor("#00E5FF"));
            v.setBackground(g);
            v.setAlpha(0.55f);
            WindowManager.LayoutParams p = params(l[2], l[3],
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                    | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN);
            p.x = l[0]; p.y = l[1];
            try { wm.addView(v, p); JANELAS.add(v); } catch (Exception ignorado) { }
        }
        // setinhas centrais: cima, baixo, esquerda, direita
        String[] setas = {"\u25BC", "\u25B2", "\u25B6", "\u25C0"};
        String[] lados = {"cima", "baixo", "esquerda", "direita"};
        int larg = Ui.dp(c, 44), alt = Ui.dp(c, 18); // v46 setinha pequena na extremidade
        int[][] pos = {
            {(tela.x - larg) / 2, Ui.dp(c, 64)},
            // V94: seta de baixo ACIMA da faixa do gesto nativo
            // (antes colada no rodape, centro, capturava o arrastar
            // de baixo p/ cima e nao minimizava/mostrava home).
            {(tela.x - larg) / 2, tela.y - alt - Ui.dp(c, 56)}, // V121: faixa do gesto nativo livre
            {0, (tela.y - larg) / 2}, {tela.x - alt, (tela.y - larg) / 2}};
        for (int i = 0; i < 4; i++) { // v64: setinha de cima tambem (faltava)
            final String lado = lados[i];
            boolean vertical = i >= 2;
            TextView seta = new TextView(c);
            seta.setText(setas[i]);
            seta.setTextColor(Color.parseColor("#00E5FF"));
            seta.setTextSize(11);
            seta.setGravity(Gravity.CENTER);
            GradientDrawable g = new GradientDrawable();
            g.setColor(Color.parseColor("#99001A2E"));
            g.setCornerRadius(Ui.dp(c, 14));
            g.setStroke(Ui.dp(c, 1.5f), Color.parseColor("#00E5FF"));
            seta.setBackground(g);
            seta.setContentDescription("Menu neon " + lado + " do KORVIL");
            SETAS.put(lado, seta);
            final float[] inicio = new float[2];
            seta.setOnTouchListener((v, e) -> {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    inicio[0] = e.getRawX(); inicio[1] = e.getRawY();
                    return true;
                }
                if (e.getAction() == MotionEvent.ACTION_UP) {
                    float dx = e.getRawX() - inicio[0];
                    float dy = e.getRawY() - inicio[1];
                    boolean arrastou = Math.abs(dx) > Ui.dp(c, 24)
                            || Math.abs(dy) > Ui.dp(c, 24);
                    // v45: toque/arrasto alterna: 1o clique abre o menu
                    // do lado, 2o clique no MESMO lado fecha/sobe.
                    // Arrasto de volta para a borda tambem fecha.
                    boolean arrastoParaFora =
                            ("esquerda".equals(lado) && dx < -Ui.dp(c, 24))
                            || ("direita".equals(lado) && dx > Ui.dp(c, 24))
                            || ("cima".equals(lado) && dy < -Ui.dp(c, 24))
                            || ("baixo".equals(lado) && dy > Ui.dp(c, 24));
                    // v58: setinha esquerda/direita arrastada na
                    // vertical = barra de rolagem vertical da tela;
                    // toque curto continua abrindo/fechando o menu.
                    if (("esquerda".equals(lado) || "direita".equals(lado))
                            && Math.abs(dy) > Ui.dp(c, 28)
                            && Math.abs(dy) > Math.abs(dx)) {
                        KaiAcessibilidadeService.rolarPorSetinha(dy);
                    } else if (arrastoParaFora && lado.equals(ladoAberto)) {
                        fecharTudo(c);
                    } else {
                        alternarMenu(c, lado);
                    }
                    return true;
                }
                return true;
            });
            WindowManager.LayoutParams p = params(vertical ? alt : larg,
                    vertical ? larg : alt,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                    | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN);
            p.x = pos[i][0]; p.y = pos[i][1];
            try { wm.addView(seta, p); JANELAS.add(seta); } catch (Exception ignorado) { }
        }
    }

    /** v45: setinha do lado aberto vira \u2715 bem visivel; as outras
     *  voltam ao desenho normal. */
    private static void atualizarSetas() {
        for (Map.Entry<String, TextView> e : SETAS.entrySet()) {
            boolean aberto = e.getKey().equals(ladoAberto);
            // v171/v172 restaurado: menu esquerdo aberto, a setinha
            // fica a DIREITA do menu apontando p/ fechar (\u25C0).
            if ("esquerda".equals(e.getKey())) {
                e.getValue().setText(aberto ? "\u25C0" : SETA_FECHADA.get(e.getKey()));
            } else {
                e.getValue().setText(aberto ? "\u2715" : SETA_FECHADA.get(e.getKey()));
            }
            e.getValue().setTextColor(Color.parseColor(
                    aberto ? "#FFFFFF" : "#00E5FF"));
        }
        reposicionarSetaEsquerda();
    }

    /** v171/v172: seta esquerda na borda azul quando fechado;
     *  a direita do menu das IAs quando aberto. */
    private static void reposicionarSetaEsquerda() {
        TextView seta = SETAS.get("esquerda");
        if (seta == null) return;
        try {
            WindowManager.LayoutParams p =
                    (WindowManager.LayoutParams) seta.getLayoutParams();
            int novoX = "esquerda".equals(ladoAberto)
                    ? Ui.dp(seta.getContext(), 138) : 0;
            if (p.x != novoX) {
                p.x = novoX;
                WindowManager wm = (WindowManager) seta.getContext()
                        .getSystemService(Context.WINDOW_SERVICE);
                wm.updateViewLayout(seta, p);
            }
        } catch (Exception ignorado) { }
    }

    /** Painel holograma (borda de cima) fechou por qualquer caminho:
     *  limpa o estado para o proximo clique abrir de novo. */
    static synchronized void painelAbertoAgora() {
        ladoAberto = "cima";
        atualizarSetas();
    }

    static synchronized void painelFechado() {
        if ("cima".equals(ladoAberto)) {
            ladoAberto = null;
            atualizarSetas();
        }
    }

    /** Fecha menu/painel de qualquer lado. Nunca deixa nada preso.
     *  V137 (ordem do Criador 25/12): sair/fechar o menu das bordas
     *  laterais azuis NAO fecha o aplicativo e NAO desativa o botao
     *  do KORVIL no topo do menu nativo do celular (tile). So o
     *  menu some; KORVIL e Kai continuam funcionando como estavam. */
    static synchronized void fecharTudo(Context ctx) {
        final Context c = ctx.getApplicationContext();
        if (menuAberto != null || ladoAberto != null
                || HologramaKorvil.painelAberto())
            ultimoFechamento = System.currentTimeMillis();
        fecharMenu(c);
        HologramaKorvil.fecharPainel(c);
        ladoAberto = null;
        atualizarSetas();
    }

    /** V123: cada setinha abre o menu do lado dela; clicar de novo
     *  na mesma setinha some o menu, alternando toda hora, sem
     *  ficar preso. Setinha de outro lado troca para o menu dele. */
    private static void alternarMenu(Context c, String lado) {
        boolean abertoNesteLado = lado.equals(ladoAberto)
                && (menuAberto != null || HologramaKorvil.painelAberto());
        if (abertoNesteLado) {
            fecharTudo(c);
            return;
        }
        // O mesmo toque que fechou pelo toque-fora nao reabre.
        if (System.currentTimeMillis() - ultimoFechamento < 450) return;
        abrirMenu(c, lado);
    }

    private static void fecharMenu(Context c) {
        if (menuAberto != null) {
            final View v = menuAberto;
            menuAberto = null;
            WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
            if (v instanceof JanelaMenu) {
                // v48: desliza de volta p/ a borda antes de remover
                if ("esquerda".equals(ladoAberto)) {
                    ((JanelaMenu) v).animate()
                            .translationX(-v.getWidth()).alpha(0f).setDuration(220)
                            .withEndAction(() -> {
                                try { wm.removeView(v); } catch (Exception ignorado) { }
                            }).start();
                } else ((JanelaMenu) v).animate()
                        .translationY(v.getHeight()).alpha(0f).setDuration(220)
                        .withEndAction(() -> {
                            try { wm.removeView(v); } catch (Exception ignorado) { }
                        }).start();
            } else {
                try { wm.removeView(v); } catch (Exception ignorado) { }
            }
        }
        if (ladoAberto != null && !"cima".equals(ladoAberto)) {
            ladoAberto = null;
            atualizarSetas();
        }
    }

    private interface Acao { void rodar(); }

    /** V67 monitores laterais por voz, sem botão novo. */
    static synchronized void abrirMonitor(Context ctx, String lado) {
        final Context c = ctx.getApplicationContext();
        dentroDoApp = false;
        AGENDA.post(() -> { montar(c); aplicarVisibilidade(c, true); fecharMenu(c); abrirMenu(c, lado); });
    }

    private static void abrirMenu(Context c, String lado) {
        fecharMenu(c);
        HologramaKorvil.fecharPainel(c);
        ladoAberto = lado;
        atualizarSetas();
        // v43: borda de cima / puxar de cima abre o painel holograma
        if ("cima".equals(lado)) { HologramaKorvil.abrirPainel(c); return; }
        // v171/v172 restaurado (ordem dele 30/12): seta esquerda da
        // borda azul em segundo plano abre o menu lateral esquerdo
        // das IAs igual ao index (assets/menu-ias.html, 26 IAs,
        // logos originais, rolagem), setinha a direita p/ fechar.
        if ("esquerda".equals(lado)) { abrirMenuIas(c); return; }
        WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
        Point tela = new Point();
        wm.getDefaultDisplay().getRealSize(tela);
        LinearLayout caixa = new LinearLayout(c);
        caixa.setOrientation(LinearLayout.VERTICAL);
        caixa.setPadding(Ui.dp(c, 14), Ui.dp(c, 12), Ui.dp(c, 14), Ui.dp(c, 12));
        caixa.setBackground(Ui.painel(c));
        // v45: titulo + botao Fechar bem visivel no topo do menu
        LinearLayout topo = new LinearLayout(c);
        topo.setOrientation(LinearLayout.HORIZONTAL);
        topo.setGravity(Gravity.CENTER_VERTICAL);
        TextView titulo = new TextView(c);
        titulo.setText("KORVIL \u00B7 menu " + lado);
        titulo.setTextColor(Color.parseColor("#00E5FF"));
        titulo.setTextSize(17);
        titulo.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        topo.addView(titulo);
        Button fecharTopo = Ui.botao(c, "\u2715 Fechar");
        fecharTopo.setOnClickListener(v -> fecharTudo(c));
        topo.addView(fecharTopo);
        caixa.addView(topo);
        // v64: laterais = lista VERTICAL (rolagem vertical);
        // baixo = lista HORIZONTAL (rolagem horizontal).
        boolean horizontal = "baixo".equals(lado);
        LinearLayout listaMenu = new LinearLayout(c);
        listaMenu.setOrientation(horizontal
                ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        List<Object[]> itens = itensDoMenu(c, lado);
        for (Object[] item : itens) {
            Button b = Ui.botao(c, (String) item[0]);
            b.setOnClickListener(v -> {
                fecharTudo(c);
                ((Acao) item[1]).rodar();
            });
            LinearLayout.LayoutParams lp = horizontal
                    ? new LinearLayout.LayoutParams(Ui.dp(c, 170),
                            LinearLayout.LayoutParams.WRAP_CONTENT)
                    : new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(Ui.dp(c, 4), Ui.dp(c, 4), Ui.dp(c, 4), Ui.dp(c, 4));
            listaMenu.addView(b, lp);
        }
        if (horizontal) {
            HorizontalScrollView rolagemH = new HorizontalScrollView(c);
            rolagemH.setHorizontalScrollBarEnabled(true);
            rolagemH.addView(listaMenu);
            caixa.addView(rolagemH);
        } else {
            caixa.addView(listaMenu);
        }
        Button fechar = Ui.botao(c, "\u2715 Fechar menu");
        fechar.setOnClickListener(v -> fecharTudo(c));
        caixa.addView(fechar);
        ScrollView rolagem = new ScrollView(c);
        rolagem.addView(caixa);
        // v45: menu ancorado no lado dele, NUNCA tela cheia: a faixa
        // da setinha (38dp), a faixa do gesto home embaixo e o resto
        // da tela ficam livres; clicar fora / Voltar / arrastar de
        // volta para a borda / 30s sem toque fecham (JanelaMenu).
        JanelaMenu raiz = new JanelaMenu(c);
        raiz.addView(rolagem, new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
        int faixa = Ui.dp(c, 22);
        boolean horiz = "baixo".equals(lado);
        int largura = horiz ? tela.x - faixa * 2
                : Math.min(tela.x - faixa - Ui.dp(c, 16), Ui.dp(c, 300));
        int altura = horiz ? Ui.dp(c, 190)
                : Math.min(tela.y * 78 / 100, Ui.dp(c, 640));
        int dirX = "esquerda".equals(lado) ? -1 : "direita".equals(lado) ? 1 : 0;
        int dirY = "baixo".equals(lado) ? 1 : 0;
        raiz.configurar(() -> fecharTudo(c), dirX, dirY,
                dirY != 0 ? Ui.dp(c, 120) : 0);
        WindowManager.LayoutParams p = params(largura, altura,
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN);
        p.gravity = Gravity.TOP | Gravity.START;
        if ("esquerda".equals(lado)) {
            p.x = faixa; p.y = (tela.y - altura) / 2;
        } else if ("direita".equals(lado)) {
            p.x = tela.x - faixa - largura; p.y = (tela.y - altura) / 2;
        } else { // baixo: V94 faixa do gesto home livre (56dp)
            p.x = faixa; p.y = tela.y - Ui.dp(c, 56) - altura;
        }
        menuAberto = raiz;
        try { wm.addView(raiz, p); raiz.requestFocus(); } catch (Exception e) {
            menuAberto = null;
            ladoAberto = null;
            atualizarSetas();
            Toast.makeText(c, "Permita exibir sobre outros apps para as bordas neon.",
                    Toast.LENGTH_LONG).show();
        }
    }


    /** Ponte do menu-ias.html: tocar numa IA abre ela dentro do
     *  aplicativo KORVIL (mesmo caminho do botao nativo da IA). */
    public static final class PonteMenuIas {
        private final Context c;
        PonteMenuIas(Context c) { this.c = c; }
        @JavascriptInterface
        public void abrirIa(final String nome) {
            AGENDA.post(() -> {
                fecharTudo(c);
                Intent i = new Intent(c, MainActivity.class);
                i.putExtra("ia", nome);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try { c.startActivity(i); } catch (Exception ignorado) { }
            });
        }
    }

    private static void abrirMenuIas(Context c) {
        WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
        Point tela = new Point();
        wm.getDefaultDisplay().getRealSize(tela);
        WebView web = new WebView(c);
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        web.setVerticalScrollBarEnabled(true);
        web.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        web.addJavascriptInterface(new PonteMenuIas(c), "KorvilMenu");
        web.setWebViewClient(new WebViewClient());
        web.loadUrl("file:///android_asset/menu-ias.html");
        JanelaMenu raiz = new JanelaMenu(c);
        raiz.setBackgroundColor(Color.parseColor("#03060A"));
        raiz.addView(web, new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
        raiz.configurar(() -> fecharTudo(c), -1, 0, 0);
        int largura = Ui.dp(c, 138);
        int altura = tela.y - Ui.dp(c, 56); // faixa do gesto livre
        WindowManager.LayoutParams p = params(largura, altura,
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN);
        p.gravity = Gravity.TOP | Gravity.START;
        p.x = 0; p.y = 0;
        menuAberto = raiz;
        try {
            wm.addView(raiz, p);
            raiz.setTranslationX(-largura);
            raiz.animate().translationX(0).setDuration(220).start();
            atualizarSetas();
        } catch (Exception e) {
            menuAberto = null;
            ladoAberto = null;
            atualizarSetas();
            Toast.makeText(c, "Permita exibir sobre outros apps para as bordas neon.",
                    Toast.LENGTH_LONG).show();
        }
    }

    private static View indexNaTela;
    /** v59: botao da seta esquerda abre o index ORIGINAL direto no
     * fundo da tela do celular, navegavel (lateral das IAs igual ao
     * app), SEM faixa/lista de evolucoes do Kai nessa tela. */
    static void abrirIndexNaTela(Context c) {
        // V73: tocar de novo na esquerda fecha; fundo nativo, nao pagina
        if (indexNaTela != null) { fecharIndexNaTela(c); return; }
        // V74: fecha o menu da borda e vai pra tela inicial NATIVA
        // primeiro; o index entra como FUNDO dessa tela, nao pagina
        // aberta por cima de outro app.
        fecharTudo(c);
        try {
            Intent home = new Intent(Intent.ACTION_MAIN);
            home.addCategory(Intent.CATEGORY_HOME);
            home.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(home);
        } catch (Exception ignored) {}
        AGENDA.postDelayed(() -> montarIndexFundo(c), 450);
    }
    private static void montarIndexFundo(Context c) {
        if (indexNaTela != null) return;
        WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
        // V73: SEM cabecalho/titulo/botoes de pagina: o index original
        // ocupa o fundo inteiro da tela nativa, navegavel direto.
        android.widget.FrameLayout raiz = new android.widget.FrameLayout(c);
        raiz.setBackgroundColor(Color.TRANSPARENT);
        WebView web = new WebView(c);
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true); ws.setDomStorageEnabled(true);
        ws.setMediaPlaybackRequiresUserGesture(false);
        web.setWebViewClient(new WebViewClient() {
            @Override public void onReceivedError(WebView v, int code, String desc, String url) {
                if (url != null && url.contains("korvil-app/app") && !url.equals(MainActivity.INDEX_URL)) v.loadUrl(MainActivity.INDEX_URL);
            }
            @Override public void onPageFinished(WebView v, String url) {
                v.evaluateJavascript("(function(){var s=document.createElement('style');"
                    + "s.textContent='[class*=cristal],[class*=octaedro],[id*=cristal]{display:none!important}';"
                    + "document.head.appendChild(s);"
                    + "document.querySelectorAll('button,a').forEach(function(b){"
                    + "var tx=(b.textContent||'').trim().toLowerCase();"
                    + "if(tx==='salvar'||tx.indexOf('funç')===0||tx==='✏️'||tx==='✏'||tx==='✖'||tx==='✕')"
                    + "b.style.display='none';});})()", null);
            }
        });
        web.loadUrl(MainActivity.INDEX_URL);
        web.setBackgroundColor(Color.TRANSPARENT);
        raiz.addView(web, new android.widget.FrameLayout.LayoutParams(
            android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
            android.widget.FrameLayout.LayoutParams.MATCH_PARENT));
        // so um xizinho flutuante discreto p/ sair (nao e pagina)
        TextView fechar = new TextView(c);
        fechar.setText("\u25C0"); fechar.setTextColor(Color.parseColor("#00E5FF"));
        fechar.setTextSize(15); fechar.setGravity(Gravity.CENTER);
        fechar.setPadding(Ui.dp(c,10), Ui.dp(c,6), Ui.dp(c,10), Ui.dp(c,6));
        android.graphics.drawable.GradientDrawable fundo =
            new android.graphics.drawable.GradientDrawable();
        fundo.setColor(Color.parseColor("#66001A2E"));
        fundo.setCornerRadius(Ui.dp(c,16));
        fechar.setBackground(fundo);
        android.widget.FrameLayout.LayoutParams pf =
            new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT);
        pf.gravity = Gravity.CENTER_VERTICAL | Gravity.START;
        pf.setMargins(0,0,0,0);
        raiz.addView(fechar, pf);
        fechar.setOnClickListener(v -> fecharIndexNaTela(c));
        // V94 CAUSA RAIZ do preso: era overlay TELA CHEIA tocavel
        // (MATCH_PARENT + LAYOUT_NO_LIMITS) cobrindo a faixa do
        // gesto e a home/recents reais por baixo. Agora para
        // 56dp acima do rodape: gesto nativo minimiza e mostra
        // home/recents de verdade, sem nada capturando embaixo.
        Point telaIdx = new Point();
        wm.getDefaultDisplay().getRealSize(telaIdx);
        WindowManager.LayoutParams p = params(
            WindowManager.LayoutParams.MATCH_PARENT,
            telaIdx.y - Ui.dp(c, 56),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
            | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN);
        p.gravity = Gravity.TOP | Gravity.START; p.x = 0; p.y = 0;
        indexNaTela = raiz;
        try { wm.addView(raiz, p); } catch (Exception e) {
            indexNaTela = null;
            aviso(c, "Permita exibir sobre outros apps para abrir o index na tela.");
        }
    }
    static void fecharIndexNaTela(Context c) {
        if (indexNaTela == null) return;
        try { ((WindowManager) c.getSystemService(Context.WINDOW_SERVICE)).removeView(indexNaTela); }
        catch (Exception ignored) {}
        indexNaTela = null;
    }

    private static void aviso(Context c, String texto) {
        Toast.makeText(c, texto, Toast.LENGTH_LONG).show();
    }

    private static boolean acessivel(Context c, int acaoGlobal) {
        KaiAcessibilidadeService s = KaiAcessibilidadeService.instancia;
        if (s == null) {
            aviso(c, "Libera a acessibilidade do K-A.I nas permiss\u00F5es para essa a\u00E7\u00E3o funcionar no app aberto.");
            return false;
        }
        return s.acaoGlobal(acaoGlobal);
    }

    private static void clicarRotulos(Context c, String[] rotulos, String nome) {
        KaiAcessibilidadeService s = KaiAcessibilidadeService.instancia;
        if (s == null) {
            aviso(c, "Libera a acessibilidade do K-A.I para " + nome + ".");
            return;
        }
        if (!s.clicarUmDe(rotulos)) {
            aviso(c, "N\u00E3o achei \"" + nome + "\" nesta tela. Abre a conversa/tela certa e tenta de novo.");
        }
    }

    private static void comandoKai(Context c, String comando) {
        OverlayService servico = OverlayService.instancia;
        if (servico != null) {
            servico.executarComandoPublico(comando);
        } else {
            Intent i = new Intent(c, OverlayService.class);
            i.setAction(OverlayService.ACAO_ASSISTENTE);
            try { c.startForegroundService(i); } catch (Exception e) { c.startService(i); }
            aviso(c, "Chamei o Kai. Repete o pedido falando com ele.");
        }
    }

    private static void abrirAtividade(Context c, Class<?> classe) {
        Intent i = new Intent(c, classe);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(i);
    }

    private static List<Object[]> itensDoMenu(Context c, String lado) {
        List<Object[]> itens = new ArrayList<>();
        switch (lado) {
            case "cima":
                // menu de cima: WhatsApp e acoes automaticas na tela aberta
                itens.add(new Object[]{"Programar mensagem", (Acao) () ->
                        abrirAtividade(c, AgendarActivity.class)});
                itens.add(new Object[]{"Responder por voz", (Acao) () ->
                        comandoKai(c, "responder no whatsapp por voz")});
                itens.add(new Object[]{"C\u00E9rebro: resumir conversa", (Acao) () ->
                        comandoKai(c, "resume a conversa da tela: "
                                + KaiAcessibilidadeService.textoDaTela())});
                itens.add(new Object[]{"Anexar foto/v\u00EDdeo/arquivo", (Acao) () ->
                        clicarRotulos(c, new String[]{"Anexar", "Attach"}, "anexar")});
                itens.add(new Object[]{"Ligar (WhatsApp)", (Acao) () ->
                        clicarRotulos(c, new String[]{"Chamada de voz", "Ligar", "Voice call"}, "ligar")});
                itens.add(new Object[]{"Videochamada", (Acao) () ->
                        clicarRotulos(c, new String[]{"Chamada de v\u00EDdeo", "Videochamada", "Video call"}, "videochamada")});
                itens.add(new Object[]{"Silenciar conversa", (Acao) () ->
                        clicarRotulos(c, new String[]{"Silenciar", "Mute"}, "silenciar")});
                itens.add(new Object[]{"Arquivar conversa", (Acao) () ->
                        clicarRotulos(c, new String[]{"Arquivar", "Archive"}, "arquivar")});
                itens.add(new Object[]{"Fixar conversa", (Acao) () ->
                        clicarRotulos(c, new String[]{"Fixar", "Pin"}, "fixar")});
                itens.add(new Object[]{"Print da tela", (Acao) () ->
                        acessivel(c, AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)});
                break;
            case "esquerda":
                itens.add(new Object[]{"\u25B6 Index KORVIL na tela", (Acao) () -> abrirIndexNaTela(c)});
                itens.add(new Object[]{"Chat do Kai", (Acao) () -> {
                    Intent i = new Intent(c, OverlayService.class);
                    i.setAction(OverlayService.ACAO_ASSISTENTE);
                    try { c.startForegroundService(i); } catch (Exception e) { c.startService(i); }
                }});
                itens.add(new Object[]{"Evolu\u00E7\u00F5es", (Acao) () ->
                        abrirAtividade(c, EvolucoesActivity.class)});
                itens.add(new Object[]{"WhatsApp", (Acao) () -> {
                    Intent i = c.getPackageManager().getLaunchIntentForPackage("com.whatsapp");
                    if (i != null) { i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); c.startActivity(i); }
                    else aviso(c, "WhatsApp n\u00E3o encontrado neste celular.");
                }});
                itens.add(new Object[]{"Navegador", (Acao) () -> {
                    Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://"));
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    try { c.startActivity(i); } catch (Exception e) { aviso(c, "Nenhum navegador encontrado."); }
                }});
                itens.add(new Object[]{"Papel de parede Torre Corvo", (Acao) () ->
                        TorreCorvoWallpaper.pedirAtivar(c)});
                itens.add(new Object[]{"Automa\u00E7\u00F5es (10)", (Acao) () ->
                        abrirAtividade(c, PermissoesActivity.class)});
                itens.add(new Object[]{"Configura\u00E7\u00F5es KORVIL", (Acao) () ->
                        abrirAtividade(c, PermissoesActivity.class)});
                itens.add(new Object[]{"Abrir KORVIL", (Acao) () ->
                        abrirAtividade(c, MainActivity.class)});
                break;
            case "direita":
                itens.add(new Object[]{"Voltar", (Acao) () ->
                        acessivel(c, AccessibilityService.GLOBAL_ACTION_BACK)});
                itens.add(new Object[]{"In\u00EDcio", (Acao) () ->
                        acessivel(c, AccessibilityService.GLOBAL_ACTION_HOME)});
                itens.add(new Object[]{"Recentes", (Acao) () ->
                        acessivel(c, AccessibilityService.GLOBAL_ACTION_RECENTS)});
                itens.add(new Object[]{"Rolar para baixo", (Acao) () -> {
                    KaiAcessibilidadeService s = KaiAcessibilidadeService.instancia;
                    if (s != null) s.rolar(true, t -> { }); else aviso(c, "Libera a acessibilidade do K-A.I.");
                }});
                itens.add(new Object[]{"Rolar para cima", (Acao) () -> {
                    KaiAcessibilidadeService s = KaiAcessibilidadeService.instancia;
                    if (s != null) s.rolar(false, t -> { }); else aviso(c, "Libera a acessibilidade do K-A.I.");
                }});
                itens.add(new Object[]{"Print da tela", (Acao) () ->
                        acessivel(c, AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)});
                // V152: item Lanterna excluido do app.
                itens.add(new Object[]{"Painel r\u00E1pido", (Acao) () ->
                        acessivel(c, AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)});
                itens.add(new Object[]{"Notifica\u00E7\u00F5es", (Acao) () ->
                        acessivel(c, AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)});
                itens.add(new Object[]{"Ler tela e agir (Kai)", (Acao) () ->
                        comandoKai(c, "l\u00EA a tela e me diz o que d\u00E1 para fazer: "
                                + KaiAcessibilidadeService.textoDaTela())});
                break;
            default: // baixo
                itens.add(new Object[]{"Falar com o Kai", (Acao) () ->
                        comandoKai(c, "")});
                itens.add(new Object[]{"Evolu\u00E7\u00F5es", (Acao) () ->
                        abrirAtividade(c, EvolucoesActivity.class)});
                itens.add(new Object[]{"Programar mensagem", (Acao) () ->
                        abrirAtividade(c, AgendarActivity.class)});
                itens.add(new Object[]{"Agenda de hoje", (Acao) () ->
                        aviso(c, Automacoes10.resumoAgenda(c))});
                itens.add(new Object[]{"Bateria", (Acao) () ->
                        aviso(c, Automacoes10.resumoBateria(c))});
                itens.add(new Object[]{"Backup e limpeza", (Acao) () ->
                        aviso(c, Automacoes10.backupELimpeza(c))});
                itens.add(new Object[]{"NFC / QR", (Acao) () ->
                        abrirAtividade(c, NfcActivity.class)});
                itens.add(new Object[]{"Desligar bordas neon", (Acao) () -> {
                    Automacoes.prefs(c).edit().putBoolean("bordas_neon", false).apply();
                    esconder(c);
                    aviso(c, "Bordas neon desligadas. Religa nas Configura\u00E7\u00F5es do K-A.I.");
                }});
                break;
        }
        return itens;
    }
}
