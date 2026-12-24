package br.com.korvil.kl.telinha;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import java.util.ArrayList;
import java.util.Locale;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

/**
 * A bolha flutuante e o playerzinho, por cima de qualquer app
 * (TYPE_APPLICATION_OVERLAY, com a permissão "exibir sobre outros apps").
 *
 * - Bolinha do Kai boiando: arrasta para qualquer lugar/borda; tocar abre o MESMO
 *   mini chat do Kai do index do fluxo (interno), com as APIs já configuradas
 *   naquele aparelho (mesma origem, mesmo armazenamento do app).
 * - Playerzinho: arrasta para qualquer direção e gruda no canto mais perto ao soltar;
 *   botões tocar/pausar, arquivo do celular, link .mp4, PiP nativo,
 *   minimizar (volta para a bolha, o vídeo continua) e fechar.
 * É a telinha do Kai, por fora, sobre qualquer app.
 */
public class OverlayService extends Service {
    static final String ACAO_BOLHA = "br.com.korvil.kl.telinha.BOLHA";
    static final String ACAO_PLAYER = "br.com.korvil.kl.telinha.PLAYER";
    static final String ACAO_OCULTAR = "br.com.korvil.kl.telinha.OCULTAR";
    static final String ACAO_VOZ = "br.com.korvil.kl.telinha.VOZ";
    static final String ACAO_FALAR = "br.com.korvil.kl.telinha.FALAR";
    static final String ACAO_LIVE = "br.com.korvil.kl.telinha.LIVE";
    static final String ACAO_ASSISTENTE = "br.com.korvil.kl.telinha.ASSISTENTE";
    static final String ACAO_FLASH = "br.com.korvil.kl.telinha.FLASH";
    static final String ACAO_DESLIGAR = "br.com.korvil.kl.telinha.DESLIGAR";
    static final String ACAO_POPUP = "br.com.korvil.kl.telinha.POPUP";
    static final String EXTRA_URI = "uri";
    static final String EXTRA_POSICAO = "posicao";
    static volatile boolean rodando;
    static volatile OverlayService instancia;
    private android.content.BroadcastReceiver receptorSistema;
    private android.hardware.SensorManager sensores;
    private android.hardware.SensorEventListener detectorQueda;
    private long ultimaQueda;
    private String ultimaHoraAutomacao = "";
    private int ultimaHoraResumo = -1;
    private boolean bateriaAvisada;
    private long ultimoCicloEvolucao;

    private WindowManager wm;
    private View janelaAtual;
    private WindowManager.LayoutParams params;
    private MediaPlayer player;
    private TextureView textura;
    private Button btnPlay;
    private String uriAtual;
    private int posicaoPendente;
    private boolean preparado;
    private LinearLayout chatCaixa;
    private WebView chatWeb;
    private SpeechRecognizer reconhecedor;
    private TextToSpeech voz;
    private boolean ouvindoNome = true;
    private boolean conversaLive;
    private boolean aguardandoComando;
    private boolean aguardandoConfirmacaoEvolucao;
    private boolean falando;
    private String falaPendente;
    private boolean vozPronta;
    private boolean escutando;
    private boolean usandoNoAparelho;
    private int falhasSeguidas;
    private final Handler agenda = new Handler(Looper.getMainLooper());
    private final Runnable retomarEscuta = this::escutar;
    private AnelKai anelBolha;
    private AnelKai anelChat;
    private int estadoAnel = AnelKai.PARADO;

    private void definirEstadoAnel(int estado) {
        estadoAnel = estado;
        if (anelBolha != null) anelBolha.definirEstado(estado);
        if (anelChat != null) anelChat.definirEstado(estado);
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        virarForeground();
        rodando = true;
        instancia = this;
        registrarGatilhos();
        agenda.postDelayed(this::verificarPeriodico, 20000);
    }

    private void virarForeground() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        CanaisKai.arrumar(this);
        PendingIntent abrir = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(this, "kai")
                .setContentTitle("K-A.I do KORVIL")
                .setContentText("K-A.I flutuante ligado. Toque na bolinha para abrir o chat do K-A.I.")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentIntent(abrir)
                .setOngoing(true)
                .build();
        if (Build.VERSION.SDK_INT >= 29) {
            int tipo = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK;
            if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                    == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                tipo |= ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
            }
            try {
                startForeground(1, n, tipo);
            } catch (Exception e) {
                startForeground(1, n,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            }
        } else {
            startForeground(1, n);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String acao = intent != null ? intent.getAction() : ACAO_BOLHA;
        boolean precisaJanela = ACAO_BOLHA.equals(acao) || ACAO_PLAYER.equals(acao)
                || ACAO_POPUP.equals(acao) || acao == null;
        if (precisaJanela && !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Permita \"exibir sobre outros apps\" para a bolha flutuar.",
                    Toast.LENGTH_LONG).show();
            return START_STICKY;
        }
        if (ACAO_POPUP.equals(acao)) {
            mostrarPopup("menu");
            return START_STICKY;
        }
        if (ACAO_DESLIGAR.equals(acao)) {
            fecharTudo();
            return START_STICKY;
        }
        if (ACAO_ASSISTENTE.equals(acao)) {
            // Chamado pelo gesto diagonal / assistente primário:
            // bolinha + chat já aberto, bip e espera o comando.
            aguardandoComando = true; ouvindoNome = false;
            mostrarChatKai();
            definirEstadoAnel(AnelKai.PULSANDO);
            bipar();
            ligarVozDoKai();
            falarTextoKai("Estou te ouvindo, Criador. Pode falar, Criador.");
            return START_STICKY;
        }
        if (ACAO_FLASH.equals(acao)) {
            boolean ligar = intent.getBooleanExtra("ligar", true);
            boolean ok = ComandosKai.flash(this, ligar);
            falarTextoKai(ok ? (ligar ? "Flash ligado, Criador."
                    : "Flash desligado, Criador.")
                    : "Não consegui mexer no flash agora, Criador.");
            return START_STICKY;
        }
        if (ACAO_VOZ.equals(acao)) {
            String falar = intent.getStringExtra("falar");
            if (falar != null) falarTextoKai(falar); else ligarVozDoKai();
        } else if (ACAO_FALAR.equals(acao)) {
            aguardandoComando = true; ouvindoNome = false; ligarVozDoKai();
        } else if (ACAO_LIVE.equals(acao)) {
            conversaLive = !conversaLive;
            aguardandoComando = conversaLive; ouvindoNome = !conversaLive;
            Toast.makeText(this, conversaLive
                    ? "Conversa ao vivo com o Kai ligada. Fala com ele."
                    : "Conversa ao vivo desligada. Chama pelo nome: Kai.",
                    Toast.LENGTH_LONG).show();
            ligarVozDoKai();
        } else if (ACAO_OCULTAR.equals(acao)) {
            // Voltou para dentro do KORVIL: a telinha de fora se esconde.
            if (janelaAtual != null) {
                try { wm.removeView(janelaAtual); } catch (Exception ignorado) { }
                janelaAtual = null;
            }
        } else if (ACAO_PLAYER.equals(acao)) {
            String uri = intent.getStringExtra(EXTRA_URI);
            int pos = intent.getIntExtra(EXTRA_POSICAO, 0);
            mostrarPlayer();
            if (uri != null) tocar(uri, pos);
        } else {
            mostrarBolha();
        }
        return START_STICKY;
    }

    // ---------- janela ----------
    private WindowManager.LayoutParams novosParams(int w, int h, boolean focavel) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                w, h,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                focavel ? WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        : WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.START;
        return p;
    }

    private Point tela() {
        Point pt = new Point();
        wm.getDefaultDisplay().getRealSize(pt);
        return pt;
    }

    private void trocarJanela(View v, WindowManager.LayoutParams p) {
        if (janelaAtual != null) {
            try { wm.removeView(janelaAtual); } catch (Exception ignorado) { }
        }
        janelaAtual = v;
        params = p;
        wm.addView(v, p);
    }

    /** Arrastar para qualquer direção. Ao soltar: gruda no canto (player) ou na borda (bolha). */
    private void tornarArrastavel(final View alvo, final boolean grudarNoCanto,
                                  final Runnable clique) {
        alvo.setOnTouchListener(new View.OnTouchListener() {
            float x0, y0;
            int px0, py0;
            boolean moveu;
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        x0 = e.getRawX(); y0 = e.getRawY();
                        px0 = params.x; py0 = params.y; moveu = false;
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        int dx = (int) (e.getRawX() - x0);
                        int dy = (int) (e.getRawY() - y0);
                        if (Math.abs(dx) + Math.abs(dy) > 14) moveu = true;
                        if (moveu) {
                            Point t = tela();
                            params.x = clamp(px0 + dx, 0, t.x - v.getWidth());
                            params.y = clamp(py0 + dy, 0, t.y - v.getHeight());
                            wm.updateViewLayout(janelaAtual, params);
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (!moveu) {
                            if (clique != null) clique.run();
                        } else {
                            Point t = tela();
                            int margem = Ui.dp(OverlayService.this, 10);
                            boolean esquerda = params.x + v.getWidth() / 2 < t.x / 2;
                            params.x = esquerda ? margem : t.x - v.getWidth() - margem;
                            if (grudarNoCanto) {
                                boolean cima = params.y + v.getHeight() / 2 < t.y / 2;
                                params.y = cima ? margem : t.y - v.getHeight() - margem;
                            }
                            wm.updateViewLayout(janelaAtual, params);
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

    // ---------- bolha ----------
    private void mostrarBolha() {
        if (!Settings.canDrawOverlays(this)) return;
        int tam = Ui.dp(this, 62);
        android.widget.FrameLayout caixa =
                new android.widget.FrameLayout(this);
        View bolha = Ui.bolha(this);
        int dentro = Ui.dp(this, 54);
        android.widget.FrameLayout.LayoutParams lpBolha =
                new android.widget.FrameLayout.LayoutParams(dentro, dentro);
        lpBolha.gravity = Gravity.CENTER;
        caixa.addView(bolha, lpBolha);
        anelBolha = new AnelKai(this);
        anelBolha.definirEstado(estadoAnel);
        caixa.addView(anelBolha,
                new android.widget.FrameLayout.LayoutParams(tam, tam));
        WindowManager.LayoutParams p = novosParams(tam, tam, false);
        Point t = tela();
        p.x = t.x - tam - Ui.dp(this, 12);          // canto inferior direito
        p.y = t.y - tam - Ui.dp(this, 140);
        trocarJanela(caixa, p);
        tornarArrastavel(caixa, false, this::mostrarChatKai);
    }


    // ---------- mini chat do Kai (o mesmo do index do fluxo) ----------
    public class PonteKai {
        @JavascriptInterface
        public void minimizar() {
            new Handler(Looper.getMainLooper()).post(() -> mostrarBolha());
        }
        @JavascriptInterface public void falar() {
            new Handler(Looper.getMainLooper()).post(() -> {
                aguardandoComando = true; ouvindoNome = false; ligarVozDoKai();
            });
        }
        @JavascriptInterface public void conversaLive() {
            Intent i = new Intent(OverlayService.this, OverlayService.class);
            i.setAction(ACAO_LIVE); startService(i);
        }
        @JavascriptInterface public void verTela() {
            new Handler(Looper.getMainLooper()).post(() -> pedirVerTela());
        }
        @JavascriptInterface public void anexar(String tipo) {
            Intent i = new Intent(OverlayService.this, MainActivity.class);
            i.setAction(MainActivity.ACAO_ANEXAR);
            i.putExtra("tipo", tipo);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        }
        @JavascriptInterface public void falarTexto(String texto) {
            new Handler(Looper.getMainLooper()).post(() -> falarTextoKai(texto));
        }
        @JavascriptInterface public void flash(boolean ligar) {
            new Handler(Looper.getMainLooper()).post(() -> {
                boolean ok = ComandosKai.flash(OverlayService.this, ligar);
                if (!ok) falarTextoKai("Não consegui mexer no flash agora, Criador.");
            });
        }
    }

    private void mostrarChatKai() {
        if (!Settings.canDrawOverlays(this)) {
            Intent app = new Intent(this, MainActivity.class);
            app.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(app);
            return;
        }
        Point t = tela();
        int largura = Math.min(Ui.dp(this, 340), t.x - Ui.dp(this, 16));
        int altura = Math.min(Ui.dp(this, 540), t.y - Ui.dp(this, 90));

        if (chatCaixa == null) {
            chatCaixa = new LinearLayout(this);
            chatCaixa.setOrientation(LinearLayout.VERTICAL);
            chatCaixa.setBackground(Ui.painel(this));
            chatCaixa.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));

            LinearLayout topo = new LinearLayout(this);
            topo.setOrientation(LinearLayout.HORIZONTAL);
            anelChat = new AnelKai(this);
            anelChat.definirEstado(estadoAnel);
            topo.addView(anelChat, new LinearLayout.LayoutParams(
                    Ui.dp(this, 30), Ui.dp(this, 30)));
            TextView titulo = new TextView(this);
            titulo.setText("K-A.I  (arraste para mover)");
            titulo.setTextColor(Ui.PRATA);
            titulo.setTextSize(12);
            titulo.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            Button btnVideo = Ui.botao(this, "Vídeo");
            Button btnMin = Ui.botao(this, "—");
            Button btnFechar = Ui.botao(this, "✕");
            topo.addView(titulo);
            topo.addView(btnVideo);
            topo.addView(btnMin);
            topo.addView(btnFechar);
            chatCaixa.addView(topo);
            btnVideo.setOnClickListener(v -> mostrarPlayer());
            btnMin.setOnClickListener(v -> mostrarBolha());
            btnFechar.setOnClickListener(v -> fecharTudo());
            tornarArrastavel(topo, true, null);
            tornarArrastavel(titulo, true, null);

            chatWeb = new WebView(this);
            WebSettings s = chatWeb.getSettings();
            s.setJavaScriptEnabled(true);
            s.setDomStorageEnabled(true); // mesmas APIs/chaves salvas do interno
            s.setMediaPlaybackRequiresUserGesture(false);
            chatWeb.addJavascriptInterface(new PonteKai(), "KorvilTelinha");
            TelaService.webTelinha = chatWeb;
            chatWeb.setWebChromeClient(new WebChromeClient() {
                @Override
                public void onPermissionRequest(PermissionRequest pedido) {
                    pedido.grant(pedido.getResources()); // microfone do Kai
                }
            });
            chatWeb.setWebViewClient(new WebViewClient() {
                @Override
                public void onPageFinished(WebView v, String url) {
                    // Dentro da telinha vai SÓ o mini chat do Kai:
                    // tira todo o resto do index da janela flutuante.
                    v.evaluateJavascript(
                        "(function(){var p=document.getElementById('kaiPanel');"
                        + "if(!p)return;"
                        + "var st=document.createElement('style');"
                        + "st.textContent='html,body{background:#050b14!important;margin:0!important;"
                        + "padding:0!important;height:100%!important}"
                        + "#kaiPanel{position:fixed!important;inset:0!important;width:auto!important;"
                        + "height:auto!important;transform:none!important;opacity:1!important;"
                        + "pointer-events:auto!important}';"
                        + "document.head.appendChild(st);"
                        + "document.body.innerHTML='';document.body.appendChild(p);"
                        + "p.classList.add('open');p.setAttribute('aria-hidden','false');"
                        + "var msgs=document.getElementById('kaiMsgs');"
                        + "if(msgs&&!msgs.children.length){var d=document.createElement('div');"
                        + "d.className='kai-msg kai';"
                        + "d.textContent='Fala, Criador. Sou o Kai. Liga as APIs ali em cima e envia todas as chaves de uma vez aqui no chat pra eu responder de verdade, usando todas juntas.';"
                        + "msgs.appendChild(d);}"
                        + "var x=document.getElementById('kaiClose');"
                        + "if(x&&!x.dataset.telinha){x.dataset.telinha='1';"
                        + "x.addEventListener('click',function(e){e.stopImmediatePropagation();"
                        + "if(window.KorvilTelinha)KorvilTelinha.minimizar();},true);}"
                        + "})()", null);
                    v.evaluateJavascript(Ui.JS_CHAT, null);
                }
            });
            chatCaixa.addView(chatWeb, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
            chatWeb.loadUrl(MainActivity.INTERNO_URL);
        }

        WindowManager.LayoutParams p = novosParams(largura, altura, true);
        p.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
        p.x = t.x - largura - Ui.dp(this, 8);
        p.y = Math.max(Ui.dp(this, 24), t.y - altura - Ui.dp(this, 70));
        trocarJanela(chatCaixa, p);
    }

    // ---------- playerzinho ----------
    private void mostrarPlayer() {
        Point t = tela();
        int largura = Math.min(Ui.dp(this, 340), t.x - Ui.dp(this, 24));

        LinearLayout caixa = new LinearLayout(this);
        caixa.setOrientation(LinearLayout.VERTICAL);
        caixa.setBackground(Ui.painel(this));
        caixa.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 8));

        TextView titulo = new TextView(this);
        titulo.setText("K-A.I do KORVIL  (arraste para mover)");
        titulo.setTextColor(Ui.PRATA);
        titulo.setTextSize(12);
        caixa.addView(titulo);

        textura = new TextureView(this);
        int alturaVideo = largura * 9 / 16;
        caixa.addView(textura, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, alturaVideo));
        textura.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            @Override public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int h) {
                if (player != null) player.setSurface(new Surface(st));
            }
            @Override public void onSurfaceTextureSizeChanged(SurfaceTexture st, int w, int h) { }
            @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture st) { return true; }
            @Override public void onSurfaceTextureUpdated(SurfaceTexture st) { }
        });

        if (uriAtual == null) {
            TextView ajuda = new TextView(this);
            ajuda.setText("Escolha um vídeo do celular ou cole um link .mp4 nos botões abaixo.");
            ajuda.setTextColor(Ui.PRATA);
            ajuda.setTextSize(13);
            ajuda.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));
            caixa.addView(ajuda);
        }

        LinearLayout botoes = new LinearLayout(this);
        botoes.setOrientation(LinearLayout.HORIZONTAL);
        btnPlay = Ui.botao(this, (player != null && player.isPlaying()) ? "⏸" : "▶");
        Button btnArquivo = Ui.botao(this, "Arquivo");
        Button btnLink = Ui.botao(this, "Link");
        Button btnPip = Ui.botao(this, "PiP");
        Button btnBolha = Ui.botao(this, "—");
        Button btnFechar = Ui.botao(this, "✕");
        botoes.addView(btnPlay);
        botoes.addView(btnArquivo);
        botoes.addView(btnLink);
        botoes.addView(btnPip);
        botoes.addView(btnBolha);
        botoes.addView(btnFechar);
        caixa.addView(botoes);

        btnPlay.setOnClickListener(v -> {
            if (player == null) {
                Toast.makeText(this, "Escolha um vídeo em Arquivo ou Link.", Toast.LENGTH_SHORT).show();
            } else if (player.isPlaying()) {
                player.pause();
                btnPlay.setText("▶");
            } else {
                player.start();
                btnPlay.setText("⏸");
            }
        });
        btnArquivo.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class);
            i.setAction(MainActivity.ACAO_ESCOLHER_VIDEO);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        });
        btnLink.setOnClickListener(v -> mostrarColarLink());
        btnPip.setOnClickListener(v -> abrirPipNativo());
        btnBolha.setOnClickListener(v -> mostrarBolha()); // minimiza; o vídeo continua tocando
        btnFechar.setOnClickListener(v -> fecharTudo());

        WindowManager.LayoutParams p = novosParams(largura, WindowManager.LayoutParams.WRAP_CONTENT, false);
        p.x = t.x - largura - Ui.dp(this, 10);       // canto inferior direito, igual ao YouTube
        p.y = t.y - (alturaVideo + Ui.dp(this, 120));
        trocarJanela(caixa, p);
        tornarArrastavel(caixa, true, null);
        tornarArrastavel(titulo, true, null);
        tornarArrastavel(textura, true, null);
    }

    private void mostrarColarLink() {
        Point t = tela();
        int largura = Math.min(Ui.dp(this, 340), t.x - Ui.dp(this, 24));
        LinearLayout caixa = new LinearLayout(this);
        caixa.setOrientation(LinearLayout.VERTICAL);
        caixa.setBackground(Ui.painel(this));
        caixa.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));

        TextView titulo = new TextView(this);
        titulo.setText("Cole o link do vídeo (.mp4)");
        titulo.setTextColor(Ui.PRATA);
        caixa.addView(titulo);

        final EditText campo = new EditText(this);
        campo.setHint("https://…/video.mp4");
        campo.setTextColor(0xFFFFFFFF);
        campo.setHintTextColor(0xFF9A8FC7);
        campo.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        campo.setSingleLine(true);
        caixa.addView(campo);

        LinearLayout botoes = new LinearLayout(this);
        Button abrir = Ui.botao(this, "Abrir no playerzinho");
        Button voltar = Ui.botao(this, "Voltar");
        botoes.addView(abrir);
        botoes.addView(voltar);
        caixa.addView(botoes);

        abrir.setOnClickListener(v -> {
            String url = campo.getText().toString().trim();
            if (url.isEmpty()) {
                Toast.makeText(this, "Cole um link primeiro.", Toast.LENGTH_SHORT).show();
                return;
            }
            esconderTeclado(campo);
            mostrarPlayer();
            tocar(url, 0);
        });
        voltar.setOnClickListener(v -> {
            esconderTeclado(campo);
            mostrarPlayer();
        });

        WindowManager.LayoutParams p = novosParams(largura, WindowManager.LayoutParams.WRAP_CONTENT, true);
        p.x = (t.x - largura) / 2;
        p.y = t.y / 3;
        trocarJanela(caixa, p);
        campo.requestFocus();
        campo.postDelayed(() -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(campo, InputMethodManager.SHOW_IMPLICIT);
        }, 250);
    }

    private void esconderTeclado(View v) {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
    }

    private void tocar(String uri, int posicao) {
        uriAtual = uri;
        posicaoPendente = posicao;
        preparado = false;
        if (player != null) {
            try { player.release(); } catch (Exception ignorado) { }
        }
        player = new MediaPlayer();
        try {
            if (uri.startsWith("content://")) player.setDataSource(this, Uri.parse(uri));
            else player.setDataSource(uri);
            if (textura != null && textura.isAvailable()) {
                player.setSurface(new Surface(textura.getSurfaceTexture()));
            }
            player.setOnPreparedListener(mp -> {
                preparado = true;
                if (posicaoPendente > 0) mp.seekTo(posicaoPendente);
                mp.start();
                if (btnPlay != null) btnPlay.setText("⏸");
            });
            player.setOnCompletionListener(mp -> {
                if (btnPlay != null) btnPlay.setText("▶");
            });
            player.setOnErrorListener((mp, what, extra) -> {
                Toast.makeText(this, "Não consegui tocar esse vídeo/link.", Toast.LENGTH_LONG).show();
                return true;
            });
            player.prepareAsync();
        } catch (Exception e) {
            Toast.makeText(this, "Não consegui abrir esse vídeo/link.", Toast.LENGTH_LONG).show();
        }
    }

    private void abrirPipNativo() {
        if (uriAtual == null) {
            Toast.makeText(this, "Escolha um vídeo primeiro para o PiP nativo.", Toast.LENGTH_SHORT).show();
            return;
        }
        int pos = 0;
        try { if (player != null && preparado) pos = player.getCurrentPosition(); }
        catch (Exception ignorado) { }
        Intent i = new Intent(this, PlayerActivity.class);
        i.putExtra(EXTRA_URI, uriAtual);
        i.putExtra(EXTRA_POSICAO, pos);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
        fecharTudo();
    }

    private void fecharTudo() {
        agenda.removeCallbacks(retomarEscuta);
        escutando = false;
        if (player != null) {
            try { player.release(); } catch (Exception ignorado) { }
            player = null;
        }
        if (janelaAtual != null) {
            try { wm.removeView(janelaAtual); } catch (Exception ignorado) { }
            janelaAtual = null;
        }
        rodando = false;
        stopSelf();
    }

    @Override
    public void onDestroy() {
        rodando = false;
        if (instancia == this) instancia = null;
        agenda.removeCallbacksAndMessages(null);
        if (receptorSistema != null) {
            try { unregisterReceiver(receptorSistema); }
            catch (Exception ignorado) { }
            receptorSistema = null;
        }
        if (sensores != null && detectorQueda != null) {
            sensores.unregisterListener(detectorQueda);
        }
        if (janelaAtual != null) {
            try { wm.removeView(janelaAtual); } catch (Exception ignorado) { }
            janelaAtual = null;
        }
        if (player != null) {
            try { player.release(); } catch (Exception ignorado) { }
            player = null;
        }
        if (reconhecedor != null) {
            try { reconhecedor.destroy(); } catch (Exception ignorado) { }
            reconhecedor = null;
        }
        if (voz != null) {
            try { voz.shutdown(); } catch (Exception ignorado) { }
            voz = null;
        }
        super.onDestroy();
    }

    // ---------- voz do Kai: nome, microfone, conversa live ----------
    private void pedirVerTela() {
        if (TelaService.aoVivo) {
            Intent parar = new Intent(this, TelaService.class);
            parar.setAction(TelaService.ACAO_PARAR); startService(parar);
            if (chatWeb != null) chatWeb.evaluateJavascript(
                    "window.__korvilTelaParou&&window.__korvilTelaParou()", null);
            Toast.makeText(this, "Kai parou de ver tua tela.", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent i = new Intent(this, MainActivity.class);
        i.setAction(MainActivity.ACAO_VER_TELA);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    }

    private void ligarVozDoKai() {
        if (voz == null) {
            voz = new TextToSpeech(this, estado -> {
                if (estado == TextToSpeech.SUCCESS) {
                    vozPronta = true;
                    voz.setLanguage(new Locale("pt", "BR"));
                    voz.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                        @Override public void onStart(String id) { falando = true; }
                        @Override public void onDone(String id) {
                            falando = false;
                            new Handler(Looper.getMainLooper()).post(() -> {
                                definirEstadoAnel(aguardandoComando
                                        || conversaLive
                                        ? AnelKai.PULSANDO : AnelKai.PARADO);
                                escutar();
                            });
                        }
                        @Override public void onError(String id) {
                            falando = false;
                            new Handler(Looper.getMainLooper()).post(() -> escutar());
                        }
                    });
                    if (falaPendente != null) {
                        String texto = falaPendente;
                        falaPendente = null;
                        falarTextoKai(texto);
                        return;
                    }
                }
            });
        }
        escutar();
    }

    private void falarTextoKai(String texto) {
        if (texto == null || texto.trim().isEmpty()) return;
        ligarVozDoKai();
        // Para de ouvir enquanto fala, para não ouvir a própria voz;
        // a escuta volta sozinha quando a fala termina (onDone).
        agenda.removeCallbacks(retomarEscuta);
        escutando = false;
        if (reconhecedor != null) {
            try { reconhecedor.cancel(); } catch (Exception ignorado) { }
        }
        if (voz != null && vozPronta) {
            falando = true;
            voz.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "kai");
        } else {
            falaPendente = texto;
            agenda.postDelayed(retomarEscuta, 4000);
        }
    }

    /**
     * Escuta contínua do nome "Kai" (v18): resultados parciais para
     * pegar o nome curto, reconhecedor no aparelho quando existe com
     * volta automática para o do sistema, e recuperação de cada erro
     * sem travar nem ficar surdo. Limite honesto do Android: com a
     * tela apagada ou outro app usando o microfone, o sistema pode
     * pausar a escuta; ela rearma sozinha ao voltar.
     */
    private void escutar() {
        if (falando || escutando) return;
        if (!Automacoes.ajuste(this, "escuta_kai", true)
                && !aguardandoComando && !conversaLive) return;
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) return;
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return;
        if (reconhecedor == null) {
            usandoNoAparelho = Build.VERSION.SDK_INT >= 31
                    && SpeechRecognizer.isOnDeviceRecognitionAvailable(this);
            reconhecedor = usandoNoAparelho
                    ? SpeechRecognizer.createOnDeviceSpeechRecognizer(this)
                    : SpeechRecognizer.createSpeechRecognizer(this);
            reconhecedor.setRecognitionListener(new RecognitionListener() {
                @Override public void onResults(Bundle r) {
                    escutando = false;
                    falhasSeguidas = 0;
                    ArrayList<String> lista =
                            r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (lista != null && !lista.isEmpty()) ouviu(lista.get(0));
                    else agendarEscuta(350);
                }
                @Override public void onError(int erro) {
                    escutando = false;
                    falhasSeguidas++;
                    if (erro == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        // Microfone barrado agora (outro app/tela apagada):
                        // espera e tenta de novo, sem loop apertado.
                        agendarEscuta(5000);
                        return;
                    }
                    if (erro == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE
                            || erro == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED) {
                        // Sem pt-BR no aparelho: volta para o reconhecedor
                        // do sistema (online) em vez de ficar surdo.
                        destruirReconhecedor();
                        usandoNoAparelho = false;
                        agendarEscuta(600);
                        return;
                    }
                    if (erro == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                            || erro == SpeechRecognizer.ERROR_CLIENT
                            || falhasSeguidas >= 6) {
                        destruirReconhecedor();
                        falhasSeguidas = 0;
                        agendarEscuta(1200);
                        return;
                    }
                    long espera = (erro == SpeechRecognizer.ERROR_NETWORK
                            || erro == SpeechRecognizer.ERROR_NETWORK_TIMEOUT
                            || erro == SpeechRecognizer.ERROR_SERVER)
                            ? 3000 : 400;
                    agendarEscuta(espera);
                }
                @Override public void onReadyForSpeech(Bundle p) { }
                @Override public void onBeginningOfSpeech() {
                    if (aguardandoComando || conversaLive) {
                        definirEstadoAnel(AnelKai.FIXO);
                    }
                }
                @Override public void onRmsChanged(float v) { }
                @Override public void onBufferReceived(byte[] b) { }
                @Override public void onEndOfSpeech() {
                    if (aguardandoComando || conversaLive) {
                        definirEstadoAnel(AnelKai.GIRANDO);
                    }
                }
                @Override public void onPartialResults(Bundle p) {
                    if (aguardandoComando || conversaLive) return;
                    ArrayList<String> lista = p.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION);
                    if (lista == null) return;
                    for (String parcial : lista) {
                        if (parcial != null && chamouKai(
                                ComandosKai.normalizar(parcial))) {
                            escutando = false;
                            try { reconhecedor.cancel(); }
                            catch (Exception ignorado) { }
                            ouviu(parcial);
                            return;
                        }
                    }
                }
                @Override public void onEvent(int t, Bundle p) { }
            });
        }
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR");
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5);
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1200L);
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1400L);
        i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 900L);
        try {
            escutando = true;
            reconhecedor.startListening(i);
        } catch (Exception e) {
            escutando = false;
            destruirReconhecedor();
            agendarEscuta(1500);
        }
    }

    private void agendarEscuta(long esperaMs) {
        agenda.removeCallbacks(retomarEscuta);
        agenda.postDelayed(retomarEscuta, esperaMs);
    }

    private void destruirReconhecedor() {
        if (reconhecedor != null) {
            try { reconhecedor.destroy(); } catch (Exception ignorado) { }
            reconhecedor = null;
        }
        escutando = false;
    }

    /** "Kai" como palavra (aceita o que o reconhecedor costuma ouvir:
     *  kai, caí/cai, k ai) sem disparar no meio de outra palavra. */
    static boolean chamouKai(String baixa) {
        if (baixa == null) return false;
        for (String palavra : baixa.split("[^a-z0-9]+")) {
            if (palavra.equals("kai") || palavra.equals("cai")) return true;
        }
        return baixa.contains("k ai");
    }

    private void bipar() {
        if (Automacoes.ajuste(this, "bip_kai", true)) ComandosKai.bip();
    }

    void executarComandoPublico(String comando) {
        aguardandoComando = false;
        ouvindoNome = true;
        executarComando(comando);
    }

    /** Gatilhos das automações: carregador, tela, Wi-Fi, Bluetooth. */
    private void registrarGatilhos() {
        receptorSistema = new android.content.BroadcastReceiver() {
            @Override
            public void onReceive(android.content.Context c, Intent i) {
                String a = i.getAction();
                if (Intent.ACTION_POWER_CONNECTED.equals(a)) {
                    Automacoes.disparar(c, "carregador conectado", "");
                } else if (Intent.ACTION_POWER_DISCONNECTED.equals(a)) {
                    Automacoes.disparar(c, "carregador desconectado", "");
                } else if (Intent.ACTION_SCREEN_ON.equals(a)) {
                    Automacoes.disparar(c, "tela ligada", "");
                    agendarEscuta(800);
                } else if (Intent.ACTION_SCREEN_OFF.equals(a)) {
                    Automacoes.disparar(c, "tela desligada", "");
                } else if ("android.net.wifi.STATE_CHANGE".equals(a)) {
                    android.net.NetworkInfo info = i.getParcelableExtra(
                            android.net.wifi.WifiManager.EXTRA_NETWORK_INFO);
                    boolean conectado = info != null && info.isConnected();
                    Automacoes.disparar(c, conectado
                            ? "wifi conectado" : "wifi desconectado", "");
                } else if (android.bluetooth.BluetoothDevice
                        .ACTION_ACL_CONNECTED.equals(a)) {
                    Automacoes.disparar(c, "bluetooth conectado", "");
                    if (Automacoes.ajuste(c, "modo_direcao", false)) {
                        Automacoes.executar(c, "nao perturbe ligar", "");
                        falarTextoKai("Modo direção ligado, Criador. "
                                + "Eu respondo e cuido das notificações.");
                    }
                } else if (android.bluetooth.BluetoothDevice
                        .ACTION_ACL_DISCONNECTED.equals(a)) {
                    Automacoes.disparar(c, "bluetooth desconectado", "");
                }
            }
        };
        android.content.IntentFilter filtro =
                new android.content.IntentFilter();
        filtro.addAction(Intent.ACTION_POWER_CONNECTED);
        filtro.addAction(Intent.ACTION_POWER_DISCONNECTED);
        filtro.addAction(Intent.ACTION_SCREEN_ON);
        filtro.addAction(Intent.ACTION_SCREEN_OFF);
        filtro.addAction("android.net.wifi.STATE_CHANGE");
        filtro.addAction(android.bluetooth.BluetoothDevice.ACTION_ACL_CONNECTED);
        filtro.addAction(android.bluetooth.BluetoothDevice.ACTION_ACL_DISCONNECTED);
        try { registerReceiver(receptorSistema, filtro); }
        catch (Exception ignorado) { }
        registrarDetectorQueda();
    }

    /** SOS: queda forte detectada -> avisa, espera cancelamento por
     *  voz/toque e só então manda SMS para o número salvo (se houver). */
    private void registrarDetectorQueda() {
        if (!Automacoes.ajuste(this, "sos_queda", false)) return;
        sensores = (android.hardware.SensorManager)
                getSystemService(SENSOR_SERVICE);
        if (sensores == null) return;
        android.hardware.Sensor acelerometro = sensores.getDefaultSensor(
                android.hardware.Sensor.TYPE_ACCELEROMETER);
        if (acelerometro == null) return;
        detectorQueda = new android.hardware.SensorEventListener() {
            @Override
            public void onSensorChanged(android.hardware.SensorEvent e) {
                double forca = Math.sqrt(e.values[0] * e.values[0]
                        + e.values[1] * e.values[1]
                        + e.values[2] * e.values[2]);
                long agora = System.currentTimeMillis();
                if (forca > 35 && agora - ultimaQueda > 60000) {
                    ultimaQueda = agora;
                    mostrarChatKai();
                    falarTextoKai("Detectei uma queda forte, Criador. "
                            + "Se estiver bem, fala cancelar. Se não "
                            + "responder, aviso teu contato de emergência.");
                    agenda.postDelayed(() -> {
                        String numero = Automacoes.prefs(OverlayService.this)
                                .getString("sos_numero", "");
                        if (numero != null && !numero.trim().isEmpty()
                                && checkSelfPermission(
                                        android.Manifest.permission.SEND_SMS)
                                == android.content.pm.PackageManager
                                        .PERMISSION_GRANTED) {
                            try {
                                android.telephony.SmsManager.getDefault()
                                        .sendTextMessage(numero.trim(), null,
                                                "SOS KORVIL: possível queda "
                                                + "detectada pelo K-A.I. "
                                                + "Verifica o Criador.",
                                                null, null);
                                falarTextoKai("Avisei teu contato de "
                                        + "emergência, Criador.");
                            } catch (Exception ignorado) { }
                        }
                    }, 30000);
                }
            }
            @Override
            public void onAccuracyChanged(android.hardware.Sensor sensor,
                                          int precisao) { }
        };
        sensores.registerListener(detectorQueda, acelerometro,
                android.hardware.SensorManager.SENSOR_DELAY_NORMAL);
    }

    /** A cada minuto: horário das automações/despertador, bateria e
     *  vigia inteligente (bateria, espaço). Sem travar o aparelho. */
    private void verificarPeriodico() {
        try {
            java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat(
                    "HH:mm", new Locale("pt", "BR"));
            String hora = fmt.format(new java.util.Date());
            int horaCheia = Integer.parseInt(hora.substring(0, 2));
            int minuto = Integer.parseInt(hora.substring(3, 5));
            if (minuto == 0 && horaCheia != ultimaHoraResumo) {
                ultimaHoraResumo = horaCheia;
                notificarResumoHora();
            }
            if (!hora.equals(ultimaHoraAutomacao)) {
                ultimaHoraAutomacao = hora;
                Automacoes.disparar(this, "horario", hora);
                if (Automacoes.ajuste(this, "despertador_falante", false)
                        && hora.equals(Automacoes.prefs(this)
                                .getString("despertador_hora", "07:00"))) {
                    mostrarChatKai();
                    bipar();
                    falarTextoKai("Bom dia, Criador. Despertador do K-A.I: "
                            + "são " + hora.replace(":", " e ") + ". "
                            + KaiNotificacoesService.resumoAtual());
                }
            }
            Intent bateria = registerReceiver(null,
                    new android.content.IntentFilter(
                            Intent.ACTION_BATTERY_CHANGED));
            if (bateria != null) {
                int nivel = bateria.getIntExtra(
                        android.os.BatteryManager.EXTRA_LEVEL, -1);
                int escala = bateria.getIntExtra(
                        android.os.BatteryManager.EXTRA_SCALE, 100);
                int pct = escala > 0 ? nivel * 100 / escala : nivel;
                if (pct >= 0 && pct <= 15 && !bateriaAvisada) {
                    bateriaAvisada = true;
                    Automacoes.disparar(this, "bateria baixa",
                            String.valueOf(pct));
                    if (Automacoes.ajuste(this, "vigia_inteligente", true)) {
                        falarTextoKai("Vigia do K-A.I: bateria em " + pct
                                + " por cento, Criador.");
                    }
                } else if (pct > 25) {
                    bateriaAvisada = false;
                }
            }
            if (Automacoes.ajuste(this, "vigia_inteligente", true)) {
                android.os.StatFs disco = new android.os.StatFs(
                        android.os.Environment.getDataDirectory().getPath());
                long livreGb = disco.getAvailableBytes() / (1024L * 1024L * 1024L);
                if (livreGb < 1) {
                    falarTextoKai("Vigia do K-A.I: espaço quase acabando, "
                            + "menos de um giga livre, Criador.");
                }
            }
            // Evolução automática: a cada N minutos (padrão 3),
            // avança a próxima tarefa pendente da fila.
            int intervalo = 3;
            try {
                intervalo = Math.max(1, Integer.parseInt(
                        Automacoes.prefs(this).getString(
                                "evolucao_intervalo_min", "3")));
            } catch (Exception ignorado) { }
            long agora = System.currentTimeMillis();
            if (agora - ultimoCicloEvolucao >= intervalo * 60000L) {
                ultimoCicloEvolucao = agora;
                TarefasKai.avancar(this, this);
            }
        } catch (Exception ignorado) { }
        agenda.postDelayed(this::verificarPeriodico, 60000);
    }

    /** A cada hora exata: notificação com o resumo da evolução da
     *  última hora; tocar abre a lista completa nas configurações.
     *  Nos ciclos de 3 em 3 minutos, nenhuma mensagem. */
    private void notificarResumoHora() {
        try {
            CanaisKai.arrumar(this);
            Intent abrir = new Intent(this, EvolucoesActivity.class);
            abrir.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent pendente = PendingIntent.getActivity(this, 88,
                    abrir, PendingIntent.FLAG_UPDATE_CURRENT
                            | PendingIntent.FLAG_IMMUTABLE);
            String resumo = TarefasKai.resumoUltimaHora(this);
            Notification n = new Notification.Builder(this, "kai")
                    .setContentTitle("Evolução do K-A.I na última hora")
                    .setContentText(resumo.split("\n")[0])
                    .setStyle(new Notification.BigTextStyle()
                            .bigText(resumo))
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentIntent(pendente)
                    .setFullScreenIntent(pendente, true)
                    .setCategory(Notification.CATEGORY_ALARM)
                    .setAutoCancel(true)
                    .build();
            NotificationManager nm = (NotificationManager)
                    getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.notify(88, n);
            // Voz alta na hora exata, como despertador, tela ligada
            // ou desligada; fica ouvindo "quero/abre/sim".
            boolean respeitarDnd = Automacoes.ajuste(this,
                    "evolucao_respeitar_dnd", true);
            android.app.NotificationManager nmDnd =
                    (android.app.NotificationManager)
                            getSystemService(NOTIFICATION_SERVICE);
            boolean dnd = nmDnd != null && nmDnd
                    .getCurrentInterruptionFilter()
                    != android.app.NotificationManager.INTERRUPTION_FILTER_ALL;
            if (Automacoes.ajuste(this, "evolucao_voz_hora", true)
                    && !(respeitarDnd && dnd)) {
                aguardandoConfirmacaoEvolucao = true;
                aguardandoComando = true; ouvindoNome = false;
                bipar();
                falarTextoKai("Criador, evolução concluída. "
                        + "Quer ver o que foi feito?");
            }
        } catch (Exception ignorado) { }
    }

    private void ouviu(String frase) {
        String f = frase == null ? "" : frase.trim();
        String baixa = ComandosKai.normalizar(f);
        if (aguardandoComando || conversaLive) {
            aguardandoComando = conversaLive;
            ouvindoNome = !conversaLive;
            executarComando(f);
            return;
        }
        if (!chamouKai(baixa)) { agendarEscuta(300); return; }
        int pos = Math.max(baixa.indexOf("kai"), baixa.indexOf("cai"));
        String resto = pos < 0 ? "" : f.substring(
                Math.min(f.length(), pos + 3))
                .replaceAll("^[\\s,.:;!-]+", "").trim();
        // Falou "Kai": bolinha em segundo plano já com o chat aberto.
        mostrarChatKai();
        definirEstadoAnel(AnelKai.PULSANDO);
        bipar();
        if (resto.length() > 2) {
            executarComando(resto);
        } else {
            aguardandoComando = true; ouvindoNome = false;
            falarTextoKai("Estou te ouvindo, Criador. Pode falar, Criador.");
        }
    }

    /** Comando falado: nativo quando dá (flash, abrir app); o resto vai
     *  para as APIs configuradas no chat, com resposta falada. */
    private void executarComando(String comando) {
        definirEstadoAnel(AnelKai.GIRANDO);
        String baixa = ComandosKai.normalizar(comando);
        if (aguardandoConfirmacaoEvolucao) {
            aguardandoConfirmacaoEvolucao = false;
            if (baixa.equals("quero") || baixa.equals("abre")
                    || baixa.equals("sim") || baixa.startsWith("quero ")
                    || baixa.startsWith("abre ")) {
                abrirEvolucoes();
                falarTextoKai("Abrindo a evolução, Criador.");
                return;
            }
            if (baixa.equals("nao") || baixa.equals("agora nao")) {
                falarTextoKai("Beleza, Criador. Fica guardada aqui.");
                return;
            }
        }
        if (baixa.equals("desbloquear") || baixa.equals("desbloquear tela")
                || baixa.startsWith("desbloquear ")) {
            // Sequência dele: "Kai" -> espera sem falar -> "desbloquear".
            // Abre o KORVIL por cima do bloqueio; nunca captura, guarda
            // nem digita a senha do celular. Código próprio do KORVIL
            // (hash local) pode vir falado depois da palavra.
            String resto = baixa.length() > 12
                    ? comando.substring(12).trim() : "";
            if (!resto.isEmpty() && CodigoKorvil.temCodigo(this)
                    && !resto.equals("tela")) {
                if (CodigoKorvil.conferir(this, resto)) {
                    abrirEvolucoes();
                    falarTextoKai("Código certo, Criador. KORVIL aberto "
                            + "por cima do bloqueio.");
                } else {
                    falarTextoKai("Código diferente, Criador. Não abri.");
                }
                return;
            }
            abrirEvolucoes();
            falarTextoKai("Abrindo o KORVIL por cima do bloqueio, "
                    + "Criador. Para entrar no celular, usa tua digital, "
                    + "senha normal ou o Estender desbloqueio. Nunca me "
                    + "fala a senha do celular.");
            return;
        }
        if (baixa.contains("evolucoes") || baixa.contains("evolucao")) {
            abrirEvolucoes();
            falarTextoKai(TarefasKai.resumoUltimaHora(this));
            return;
        }
        Boolean flash = ComandosKai.acaoFlash(baixa);
        if (flash != null) {
            mostrarChatKai();
            boolean ok = ComandosKai.flash(this, flash);
            falarTextoKai(ok ? (flash ? "Flash ligado, Criador."
                    : "Flash desligado, Criador.")
                    : "Não consegui mexer no flash agora, Criador.");
            escutar();
            return;
        }
        if (baixa.startsWith("anota tarefa ")
                || baixa.startsWith("adiciona tarefa ")
                || baixa.startsWith("nova tarefa ")) {
            String tarefa = comando.substring(comando.indexOf("tarefa") + 6)
                    .replaceAll("^[\\s,.:;!-]+", "").trim();
            TarefasKai.adicionar(this, tarefa);
            falarTextoKai("Tarefa anotada na fila, Criador. Eu avanço "
                    + "ela na evolução automática, de três em três minutos.");
            return;
        }
        if (baixa.equals("tarefas") || baixa.contains("minhas tarefas")
                || baixa.contains("fila de tarefas")) {
            mostrarChatKai();
            falarTextoKai(TarefasKai.resumo(this));
            return;
        }
        if (baixa.startsWith("responde ") || baixa.startsWith("responder ")) {
            String resposta = comando.substring(comando.indexOf(' ') + 1).trim();
            boolean ok = KaiNotificacoesService.responderUltima(resposta);
            falarTextoKai(ok ? "Respondi, Criador."
                    : "Não achei uma mensagem para responder agora, Criador. "
                      + "Confere se o acesso a notificações está ligado.");
            return;
        }
        if (baixa.contains("traduz") && baixa.contains("tela")) {
            enviarParaChat("Traduz para português tudo que está nesta tela "
                    + "do celular, mantendo os nomes dos botões: "
                    + KaiAcessibilidadeService.textoDaTela());
            return;
        }
        if ((baixa.contains("resume") || baixa.contains("resumo"))
                && baixa.contains("tela")) {
            enviarParaChat("Resume em português, curto e falado, o que "
                    + "está nesta tela do celular: "
                    + KaiAcessibilidadeService.textoDaTela());
            return;
        }
        if (baixa.contains("notifica") || baixa.contains("mensagen")) {
            mostrarChatKai();
            falarTextoKai(KaiNotificacoesService.resumoAtual());
            return;
        }
        if (baixa.contains("permissoes") || baixa.contains("permissao")) {
            Intent permissoes = new Intent(this, PermissoesActivity.class);
            permissoes.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(permissoes);
            falarTextoKai("Abrindo as permissões do Kai, Criador. "
                    + "Libera cada uma uma vez.");
            return;
        }
        if (ComandosKai.executar(this, baixa, comando, this::falarTextoKai)) {
            escutar();
            return;
        }
        if (baixa.contains("que horas") || baixa.equals("horas")) {
            java.text.SimpleDateFormat fmt =
                    new java.text.SimpleDateFormat("HH:mm", new Locale("pt", "BR"));
            falarTextoKai("Agora são " + fmt.format(new java.util.Date())
                    + ", Criador.");
            return;
        }
        if (baixa.startsWith("abre") || baixa.startsWith("abrir")) {
            String aberto = ComandosKai.abrirApp(this, baixa);
            if (aberto != null) {
                falarTextoKai("Abrindo " + aberto + ", Criador.");
                escutar();
                return;
            }
        }
        if (baixa.equals("fecha") || baixa.equals("minimiza")
                || baixa.contains("fecha o chat")) {
            mostrarBolha();
            falarTextoKai("Beleza, Criador. Me chama pelo nome.");
            return;
        }
        enviarParaChat(comando);
    }

    private void abrirEvolucoes() {
        Intent i = new Intent(this, EvolucoesActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    }

    // ---------- pop-up do botão do corvo (modelo Bluetooth) ----------
    // Um toque no tile abre este pop-up direto na tela: chavinha
    // ligar/desligar K-A.I e engrenagem geral no topo, lista do que
    // ele faz com Evoluções primeiro, cada item com sua engrenagem.
    private static final String[][] ITENS_POPUP = {
        {"evolucoes", "Evoluções", "Evoluções de 3 em 3 minutos e resumo de hora em hora.", "evolucao_3min", "1"},
        {"voz", "Chamar K-A.I por voz", "Escuta contínua do nome Kai, bip e resposta.", "escuta_kai", "1"},
        {"despertador", "Despertador falante", "Bipa e fala bom dia, a hora e os avisos.", "despertador_falante", "0"},
        {"mensagens", "Mensagens e avisos", "Ler, avisar e responder quando você mandar.", "ler_mensagens", "0"},
        {"lugar", "Rotinas por lugar", "Chegar/sair de um lugar salvo dispara a rotina.", "rotinas_lugar", "0"},
        {"direcao", "Modo direção", "Bluetooth conectado liga Não Perturbe e ele cuida dos avisos.", "modo_direcao", "0"},
        {"foco", "Modo foco", "App da lista aberto liga Não Perturbe.", "modo_foco", "0"},
        {"sos", "SOS e detector de queda", "Queda forte avisa e, sem resposta, manda SMS ao número salvo.", "sos_queda", "0"},
        {"tradutor", "Tradutor de tela ao vivo", "Fala: Kai, traduz a tela.", "tradutor_tela", "1"},
        {"resumo", "Resumo falado de tela", "Fala: Kai, resume a tela.", "resumo_tela", "1"},
        {"continuidade", "Continuidade computador", "Celular e computador são a mesma coisa, sincronizados pelo repositório.", "continuidade_pc", "1"},
        {"vigia", "Vigia do celular", "Bateria, espaço e travamentos da escuta.", "vigia_inteligente", "1"},
        {"automacoes", "Automações", "Gatilho vira ação: horário, carregador, Wi-Fi, Bluetooth, bateria, tela, app, notificação.", "", "1"},
        {"permissoes", "Permissões e acesso especial", "Cada permissão com estado real e botão para a tela do sistema.", "", "1"},
        {"assistente", "Assistente principal", "Escolher K-A.I no lugar do Muse; gesto diagonal chama o K-A.I.", "", "1"},
        {"atualizacao", "Atualização interna", "Atualiza por cima pelo repositório, sem desinstalar.", "atualizacao_auto", "1"},
    };

    private TextView textoPopup(String texto, int tamanho, int cor) {
        TextView t = new TextView(this);
        t.setText(texto); t.setTextSize(tamanho); t.setTextColor(cor);
        t.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 2));
        return t;
    }

    private void mostrarPopup(String pagina) {
        if (!Settings.canDrawOverlays(this)) {
            Intent permissoes = new Intent(this, PermissoesActivity.class);
            permissoes.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(permissoes);
            return;
        }
        ScrollView rolagem = new ScrollView(this);
        rolagem.setBackground(Ui.painel(this));
        LinearLayout lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        lista.setPadding(Ui.dp(this, 14), Ui.dp(this, 10),
                Ui.dp(this, 14), Ui.dp(this, 14));
        rolagem.addView(lista);

        LinearLayout topo = new LinearLayout(this);
        topo.setOrientation(LinearLayout.HORIZONTAL);
        TextView titulo = textoPopup("KORVIL · K-A.I", 19, 0xFFFFFFFF);
        topo.addView(titulo);
        Switch chave = new Switch(this);
        chave.setChecked(Automacoes.ajuste(this, "escuta_kai", true));
        chave.setOnCheckedChangeListener((v, ligado) -> {
            Automacoes.prefs(this).edit().putBoolean("escuta_kai", ligado).apply();
            if (ligado) { ligarVozDoKai(); bipar(); }
            Toast.makeText(this, ligado ? "K-A.I ligado, Criador."
                    : "K-A.I desligado, Criador.", Toast.LENGTH_SHORT).show();
        });
        topo.addView(chave);
        Button engrenagemGeral = Ui.botao(this, "⚙");
        engrenagemGeral.setOnClickListener(v -> mostrarPopup("geral"));
        topo.addView(engrenagemGeral);
        Button fechar = Ui.botao(this, "✕");
        fechar.setOnClickListener(v -> mostrarBolha());
        topo.addView(fechar);
        lista.addView(topo);

        if (pagina.equals("evolucoes")) {
            lista.addView(textoPopup("Evoluções", 18, Ui.CIANO));
            lista.addView(textoPopup("Última hora:\n"
                    + TarefasKai.resumoUltimaHora(this), 14, Ui.PRATA));
            lista.addView(textoPopup(TarefasKai.resumo(this), 14, Ui.PRATA));
            Button paginaCompleta = Ui.botao(this, "Abrir página das evoluções");
            paginaCompleta.setOnClickListener(v -> abrirEvolucoes());
            lista.addView(paginaCompleta);
            Button voltar = Ui.botao(this, "← Voltar");
            voltar.setOnClickListener(v -> mostrarPopup("menu"));
            lista.addView(voltar);
        } else if (pagina.startsWith("config:")) {
            String id = pagina.substring(7);
            for (String[] item : ITENS_POPUP) {
                if (!item[0].equals(id)) continue;
                lista.addView(textoPopup(item[1], 18, Ui.CIANO));
                lista.addView(textoPopup(item[2], 14, Ui.PRATA));
                if (!item[3].isEmpty()) {
                    Switch interruptor = new Switch(this);
                    interruptor.setText("Ligado");
                    interruptor.setTextColor(0xFFFFFFFF);
                    interruptor.setChecked(Automacoes.ajuste(this, item[3],
                            item[4].equals("1")));
                    interruptor.setOnCheckedChangeListener((v, ligado) ->
                            Automacoes.prefs(this).edit()
                                    .putBoolean(item[3], ligado).apply());
                    lista.addView(interruptor);
                }
                Button completa = Ui.botao(this, "Configuração completa");
                completa.setOnClickListener(v -> abrirConfiguracoes());
                lista.addView(completa);
            }
            Button voltar = Ui.botao(this, "← Voltar");
            voltar.setOnClickListener(v -> mostrarPopup("menu"));
            lista.addView(voltar);
        } else if (pagina.equals("geral")) {
            lista.addView(textoPopup("Configurações gerais", 18, Ui.CIANO));
            for (String[] item : ITENS_POPUP) {
                lista.addView(linhaPopup(item, true));
            }
            lista.addView(textoPopup("Geral: adicionar funções, melhorar, "
                    + "mudar visual e template ficam nas configurações "
                    + "completas, organizadas por área.", 13, Ui.PRATA));
            Button completa = Ui.botao(this,
                    "Adicionar funções / visual / template");
            completa.setOnClickListener(v -> abrirConfiguracoes());
            lista.addView(completa);
            Button voltar = Ui.botao(this, "← Voltar");
            voltar.setOnClickListener(v -> mostrarPopup("menu"));
            lista.addView(voltar);
        } else {
            for (String[] item : ITENS_POPUP) {
                lista.addView(linhaPopup(item, false));
            }
        }

        Point t = tela();
        int largura = Math.min(Ui.dp(this, 360), t.x - Ui.dp(this, 16));
        int altura = Math.min(Ui.dp(this, 600), t.y - Ui.dp(this, 80));
        WindowManager.LayoutParams p = novosParams(largura, altura, true);
        p.x = Math.max(Ui.dp(this, 8), (t.x - largura) / 2);
        p.y = Ui.dp(this, 48);
        trocarJanela(rolagem, p);
    }

    private LinearLayout linhaPopup(String[] item, boolean comInterruptor) {
        LinearLayout linha = new LinearLayout(this);
        linha.setOrientation(LinearLayout.HORIZONTAL);
        Button botaoItem = Ui.botao(this, item[1]);
        botaoItem.setOnClickListener(v -> clicarItemPopup(item));
        linha.addView(botaoItem);
        if (comInterruptor && !item[3].isEmpty()) {
            Switch interruptor = new Switch(this);
            interruptor.setChecked(Automacoes.ajuste(this, item[3],
                    item[4].equals("1")));
            interruptor.setOnCheckedChangeListener((v, ligado) ->
                    Automacoes.prefs(this).edit()
                            .putBoolean(item[3], ligado).apply());
            linha.addView(interruptor);
        }
        Button engrenagem = Ui.botao(this, "⚙");
        engrenagem.setOnClickListener(v -> mostrarPopup("config:" + item[0]));
        linha.addView(engrenagem);
        return linha;
    }

    private void clicarItemPopup(String[] item) {
        switch (item[0]) {
            case "evolucoes":
                mostrarPopup("evolucoes");
                break;
            case "voz":
                aguardandoComando = true; ouvindoNome = false;
                mostrarChatKai(); bipar(); ligarVozDoKai();
                falarTextoKai("Estou te ouvindo, Criador. Pode falar, Criador.");
                break;
            case "permissoes":
            case "assistente":
            case "automacoes":
                abrirConfiguracoes();
                break;
            case "continuidade":
                try {
                    Intent pc = new Intent(Intent.ACTION_VIEW, Uri.parse(
                            "https://korvil-app.github.io/korvil-app/versoes/computador/"));
                    pc.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(pc);
                } catch (Exception ignorado) { }
                break;
            default:
                if (!item[3].isEmpty()) {
                    boolean novo = !Automacoes.ajuste(this, item[3],
                            item[4].equals("1"));
                    Automacoes.prefs(this).edit()
                            .putBoolean(item[3], novo).apply();
                    Toast.makeText(this, item[1] + (novo
                            ? " ligado, Criador." : " desligado, Criador."),
                            Toast.LENGTH_SHORT).show();
                    mostrarPopup("menu");
                }
        }
    }

    private void abrirConfiguracoes() {
        Intent i = new Intent(this, PermissoesActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    }


    private void enviarParaChat(String texto) {
        mostrarChatKai();
        if (chatWeb == null) return;
        String seguro = texto.replace("\\", "\\\\").replace("'", "\\'");
        chatWeb.postDelayed(() -> chatWeb.evaluateJavascript(
                "(function(){var tentativas=0;function vai(){"
                + "var i=document.getElementById('kaiInput');"
                + "var f=document.getElementById('kaiForm');"
                + "if(i&&f){i.value='" + seguro + "';"
                + "f.dispatchEvent(new Event('submit',{cancelable:true}));}"
                + "else if(tentativas++<20)setTimeout(vai,500);}vai();})()", null), 900);
    }
}
