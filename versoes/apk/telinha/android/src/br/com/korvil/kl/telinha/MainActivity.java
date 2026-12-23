package br.com.korvil.kl.telinha;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Abre a K.L ORIGINAL (a mesma que já está instalada pelo navegador) numa WebView,
 * sem mudar nada dentro da loja. Por cima, só a bolha flutuante de vídeo:
 * tocar nela liga a bolha do sistema (overlay), que boia sobre qualquer app
 * e abre o playerzinho flutuante arrastável.
 */
public class MainActivity extends Activity {
    static final String KL_URL = "https://korvil-app.github.io/kloja/";
    static final String ACAO_ESCOLHER_VIDEO = "br.com.korvil.kl.telinha.ESCOLHER_VIDEO";
    private static final int REQ_VIDEO = 41;
    private static final int REQ_ARQUIVO_WEB = 42;
    private static final int REQ_NOTIFICACAO = 43;

    private WebView web;
    private TextView bolhaLocal;
    private ValueCallback<Uri[]> retornoArquivoWeb;
    private boolean pediuPermissaoBolha;

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);

        FrameLayout raiz = new FrameLayout(this);
        raiz.setBackgroundColor(Ui.PRETO);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        web.setWebViewClient(new WebViewClient());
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

        // Bolha dentro do app (aparece até a bolha do sistema ser ligada).
        bolhaLocal = Ui.bolha(this);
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
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, REQ_NOTIFICACAO);
        }

        if (estado == null) web.loadUrl(KL_URL);
        tratarIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        tratarIntent(intent);
    }

    private void tratarIntent(Intent intent) {
        if (intent != null && ACAO_ESCOLHER_VIDEO.equals(intent.getAction())) {
            Intent escolher = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            escolher.addCategory(Intent.CATEGORY_OPENABLE);
            escolher.setType("video/*");
            escolher.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(escolher, REQ_VIDEO);
        }
    }

    @Override
    protected void onActivityResult(int req, int resultado, Intent dados) {
        super.onActivityResult(req, resultado, dados);
        if (req == REQ_VIDEO) {
            if (resultado == RESULT_OK && dados != null && dados.getData() != null) {
                Uri uri = dados.getData();
                try {
                    getContentResolver().takePersistableUriPermission(
                            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Exception ignorado) { }
                Intent servico = new Intent(this, OverlayService.class);
                servico.setAction(OverlayService.ACAO_PLAYER);
                servico.putExtra(OverlayService.EXTRA_URI, uri.toString());
                servico.putExtra(OverlayService.EXTRA_POSICAO, 0);
                iniciarServico(servico);
                moveTaskToBack(true); // volta para onde estava; o playerzinho fica boiando
            }
        } else if (req == REQ_ARQUIVO_WEB && retornoArquivoWeb != null) {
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
            iniciarServico(servico);
            bolhaLocal.setVisibility(View.GONE);
            Toast.makeText(this,
                    "Bolha ligada: arraste para qualquer lugar e toque nela para abrir o playerzinho.",
                    Toast.LENGTH_LONG).show();
        } else {
            new AlertDialog.Builder(this)
                    .setTitle("Bolha flutuante K.L")
                    .setMessage("Para a bolha boiar por cima da K.L e dos outros apps "
                            + "(igual ao ícone flutuante que você viu), o Android pede a permissão "
                            + "\"exibir sobre outros apps\" para o K.L Telinha.\n\n"
                            + "Nada dentro da K.L muda: é só a bolha adicionada por fora.")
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

    private void iniciarServico(Intent i) {
        if (Build.VERSION.SDK_INT >= 26) startForegroundService(i);
        else startService(i);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (pediuPermissaoBolha && Settings.canDrawOverlays(this)) {
            pediuPermissaoBolha = false;
            ligarBolhaDoSistema();
        }
        // Se a bolha do sistema já está boiando, não duplica a bolha de dentro.
        bolhaLocal.setVisibility(OverlayService.rodando ? View.GONE : View.VISIBLE);
    }

    /** Arrastar a bolha de dentro do app para qualquer lugar; solta grudando na borda mais perto. */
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
                        if (Math.abs(e.getRawX() - x0) + Math.abs(e.getRawY() - y0) > 12) moveu = true;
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
                                    : raiz.getWidth() - view.getWidth() - Ui.dp(MainActivity.this, 10);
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
