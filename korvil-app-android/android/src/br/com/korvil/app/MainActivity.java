package br.com.korvil.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

/**
 * KORVIL — aplicativo nativo único, com todas as IAs dentro.
 * Abre a CENTRAL KORVIL original numa WebView, sem mudar nada da central.
 * Por cima, a bolinha do Kai: tocar nela liga a bolha do sistema (overlay),
 * que boia sobre qualquer app e abre o painelzinho do Kai.
 */
public class MainActivity extends Activity {
    static final String CENTRAL_URL =
            "https://korvil-app.github.io/korvil-app/CENTRAL%20KORVIL/index.html";
    static final String KAI_URL = "https://korvil-app.github.io/kai/";
    static final String EXTRA_URL = "url";
    private static final int REQ_ARQUIVO_WEB = 42;
    private static final int REQ_NOTIFICACAO = 43;

    private WebView web;
    private TextView bolhaLocal;
    private LinearLayout telaCarregando;
    private LinearLayout telaErro;
    private TextView textoErro;
    private String urlAtual = CENTRAL_URL;
    private ValueCallback<Uri[]> retornoArquivoWeb;
    private boolean pediuPermissaoBolha;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);

        FrameLayout raiz = new FrameLayout(this);
        raiz.setBackgroundColor(Ui.PRETO);

        web = new WebView(this);
        web.setBackgroundColor(Ui.PRETO);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView v, String url, Bitmap favicon) {
                urlAtual = url;
                telaErro.setVisibility(View.GONE);
                telaCarregando.setVisibility(View.VISIBLE);
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                telaCarregando.setVisibility(View.GONE);
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest req,
                                        WebResourceError erro) {
                if (req.isForMainFrame()) {
                    telaCarregando.setVisibility(View.GONE);
                    textoErro.setText("Sem internet ou a página não respondeu.\n"
                            + "Confira a conexão e toque em Tentar de novo.");
                    telaErro.setVisibility(View.VISIBLE);
                }
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> retorno,
                                             FileChooserParams params) {
                retornoArquivoWeb = retorno;
                try {
                    startActivityForResult(params.createIntent(), REQ_ARQUIVO_WEB);
                    return true;
                } catch (Exception e) {
                    retornoArquivoWeb = null;
                    return false;
                }
            }
        });
        raiz.addView(web, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Tela de carregamento KORVIL (nada de tela preta sem sinal).
        telaCarregando = new LinearLayout(this);
        telaCarregando.setOrientation(LinearLayout.VERTICAL);
        telaCarregando.setGravity(Gravity.CENTER);
        telaCarregando.setBackgroundColor(Ui.PRETO);
        TextView logo = new TextView(this);
        logo.setText("KORVIL");
        logo.setTextColor(Ui.DOURADO);
        logo.setTextSize(34);
        logo.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        logo.setGravity(Gravity.CENTER);
        telaCarregando.addView(logo);
        ProgressBar girando = new ProgressBar(this);
        LinearLayout.LayoutParams lpGiro = new LinearLayout.LayoutParams(
                Ui.dp(this, 44), Ui.dp(this, 44));
        lpGiro.topMargin = Ui.dp(this, 18);
        lpGiro.gravity = Gravity.CENTER_HORIZONTAL;
        telaCarregando.addView(girando, lpGiro);
        TextView carregando = new TextView(this);
        carregando.setText("carregando…");
        carregando.setTextColor(Ui.CIANO);
        carregando.setTextSize(15);
        carregando.setGravity(Gravity.CENTER);
        carregando.setPadding(0, Ui.dp(this, 12), 0, 0);
        telaCarregando.addView(carregando);
        raiz.addView(telaCarregando, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Tela de erro clara, com botão de tentar de novo.
        telaErro = new LinearLayout(this);
        telaErro.setOrientation(LinearLayout.VERTICAL);
        telaErro.setGravity(Gravity.CENTER);
        telaErro.setBackgroundColor(Ui.PRETO);
        telaErro.setPadding(Ui.dp(this, 28), 0, Ui.dp(this, 28), 0);
        TextView logoErro = new TextView(this);
        logoErro.setText("KORVIL");
        logoErro.setTextColor(Ui.DOURADO);
        logoErro.setTextSize(30);
        logoErro.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        logoErro.setGravity(Gravity.CENTER);
        telaErro.addView(logoErro);
        textoErro = new TextView(this);
        textoErro.setTextColor(Ui.PRATA);
        textoErro.setTextSize(16);
        textoErro.setGravity(Gravity.CENTER);
        textoErro.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 20));
        telaErro.addView(textoErro);
        Button tentar = Ui.botao(this, "Tentar de novo");
        tentar.setOnClickListener(v -> {
            telaErro.setVisibility(View.GONE);
            telaCarregando.setVisibility(View.VISIBLE);
            web.loadUrl(urlAtual);
        });
        LinearLayout.LayoutParams lpTentar = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lpTentar.gravity = Gravity.CENTER_HORIZONTAL;
        telaErro.addView(tentar, lpTentar);
        telaErro.setVisibility(View.GONE);
        raiz.addView(telaErro, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        // Bolinha do Kai dentro do app (aparece até a bolha do sistema ser ligada).
        bolhaLocal = Ui.bolhaKai(this);
        int tam = Ui.dp(this, 58);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(tam, tam);
        lp.gravity = Gravity.BOTTOM | Gravity.END;
        lp.rightMargin = Ui.dp(this, 16);
        lp.bottomMargin = Ui.dp(this, 96);
        raiz.addView(bolhaLocal, lp);
        tornarArrastavel(bolhaLocal, lp, raiz);
        bolhaLocal.setOnClickListener(v -> ligarBolhaDoSistema());

        setContentView(raiz);

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},
                    REQ_NOTIFICACAO);
        }

        String destino = getIntent() != null ? getIntent().getStringExtra(EXTRA_URL) : null;
        if (estado == null) web.loadUrl(destino != null ? destino : CENTRAL_URL);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String destino = intent != null ? intent.getStringExtra(EXTRA_URL) : null;
        if (destino != null && !destino.equals(web.getUrl())) web.loadUrl(destino);
    }

    @Override
    protected void onActivityResult(int req, int resultado, Intent dados) {
        super.onActivityResult(req, resultado, dados);
        if (req == REQ_ARQUIVO_WEB && retornoArquivoWeb != null) {
            Uri[] uris = null;
            if (resultado == RESULT_OK && dados != null && dados.getData() != null) {
                uris = new Uri[]{dados.getData()};
            }
            retornoArquivoWeb.onReceiveValue(uris);
            retornoArquivoWeb = null;
        }
    }

    private void ligarBolhaDoSistema() {
        if (Settings.canDrawOverlays(this)) {
            Intent servico = new Intent(this, OverlayService.class);
            servico.setAction(OverlayService.ACAO_BOLHA);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(servico);
            else startService(servico);
            bolhaLocal.setVisibility(View.GONE);
            Toast.makeText(this,
                    "Kai ligado: arraste a bolinha para qualquer lugar e toque nela "
                            + "para abrir o painelzinho, por cima de qualquer app.",
                    Toast.LENGTH_LONG).show();
        } else {
            new AlertDialog.Builder(this)
                    .setTitle("Bolinha do Kai")
                    .setMessage("Para o Kai boiar por cima do KORVIL e dos outros apps "
                            + "(igual à bolinha que você já viu funcionando), o Android pede "
                            + "a permissão \"exibir sobre outros apps\" para o KORVIL.\n\n"
                            + "Se ele bloquear dizendo \"permissão restrita\": Configurações > "
                            + "Aplicativos > KORVIL > três pontinhos > Permitir configurações "
                            + "restritas. Depois volte aqui e toque na bolinha de novo.")
                    .setPositiveButton("Permitir", (d, w) -> {
                        pediuPermissaoBolha = true;
                        Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:" + getPackageName()));
                        startActivity(i);
                    })
                    .setNegativeButton("Agora não", null)
                    .show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pediuPermissaoBolha && Settings.canDrawOverlays(this)) {
            pediuPermissaoBolha = false;
            ligarBolhaDoSistema();
        }
        // Se a bolha do sistema já está boiando, não duplica a bolinha de dentro.
        bolhaLocal.setVisibility(OverlayService.rodando ? View.GONE : View.VISIBLE);
    }

    /** Arrastar a bolinha de dentro do app; solta grudando na borda mais perto. */
    private void tornarArrastavel(final View v, final FrameLayout.LayoutParams lp,
                                  final FrameLayout raiz) {
        v.setOnTouchListener(new View.OnTouchListener() {
            float dx, dy, x0, y0;
            boolean moveu;
            @Override
            public boolean onTouch(View view, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        dx = e.getRawX() - view.getX();
                        dy = e.getRawY() - view.getY();
                        x0 = e.getRawX(); y0 = e.getRawY(); moveu = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        if (Math.abs(e.getRawX() - x0) + Math.abs(e.getRawY() - y0) > 12) {
                            moveu = true;
                        }
                        if (moveu) {
                            lp.gravity = Gravity.TOP | Gravity.START;
                            lp.leftMargin = clamp((int) (e.getRawX() - dx), 0,
                                    raiz.getWidth() - view.getWidth());
                            lp.topMargin = clamp((int) (e.getRawY() - dy), 0,
                                    raiz.getHeight() - view.getHeight());
                            lp.rightMargin = 0; lp.bottomMargin = 0;
                            view.setLayoutParams(lp);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moveu) view.performClick();
                        else {
                            int meio = raiz.getWidth() / 2;
                            lp.leftMargin = (lp.leftMargin + view.getWidth() / 2 < meio)
                                    ? Ui.dp(MainActivity.this, 10)
                                    : raiz.getWidth() - view.getWidth()
                                            - Ui.dp(MainActivity.this, 10);
                            view.setLayoutParams(lp);
                        }
                        return true;
                    default:
                        return false;
                }
            }
        });
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }
}
