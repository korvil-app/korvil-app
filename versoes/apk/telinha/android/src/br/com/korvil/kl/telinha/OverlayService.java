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
 *   mini chat do Kai do index unico canonico, com as APIs já configuradas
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
    static final String ACAO_DESLIGAR = "br.com.korvil.kl.telinha.DESLIGAR";
    static final String ACAO_POPUP = "br.com.korvil.kl.telinha.POPUP";
    static final String ACAO_BOTAO_VOZ = "br.com.korvil.kl.telinha.BOTAO_VOZ";
    static final String ACAO_NATIVO = "br.com.korvil.kl.telinha.NATIVO";
    static final String ACAO_TRADUTOR_OUVIR = "br.com.korvil.kl.telinha.TRADUTOR_OUVIR";
    static final String ACAO_IA_WIDGET = "br.com.korvil.kl.telinha.IA_WIDGET";
    static final String ACAO_IA_CONTEXTO = "br.com.korvil.kl.telinha.IA_CONTEXTO";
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
    private boolean mutouPartidaReconhecedor = false;
    private TextToSpeech voz;
    private boolean ouvindoNome = true;
    private boolean conversaLive;
    private boolean aguardandoComando;
    private boolean aguardandoConfirmacaoEvolucao;
    private boolean aguardandoCodigoKorvil;
    // K-ONVERSA V95: coleta do comando sem interromper + 3s de
    // silencio antes de executar; confirmacao so no destrutivo.
    private boolean coletandoComando;
    private boolean coletandoConfirmacao;
    private final StringBuilder comandoAcumulado = new StringBuilder();
    private String segmentoAtualComando = "";
    private long ultimaFalaComando;
    private final Runnable executarAposSilencio =
            this::executarColetaAposSilencio;
    private boolean aguardandoConfirmacaoKonversa;
    private String comandoPendenteConfirmacao;
    private boolean confirmacaoKonversaDada;
    private long ultimoWakeKai;
    private String iaChamadaAtual = "K-A.I"; // V138: quem responde
    private android.widget.ImageView bolhaImagem;
    private TextView bolhaRotulo;
    private android.os.PowerManager.WakeLock escutaWakeLock;
    private String dicaPendenteKonversa;
    private long dicaPendenteQuando;
    // Janela em que a resposta do comando pode sair em voz (depois
    // de chamar "Kai"), mesmo ja voltando a ouvir so o nome.
    private long janelaRespostaKonversaAte;
    private boolean querVerEvolucao;
    private android.os.PowerManager.WakeLock semStandBy;
    private boolean falando;
    private String falaPendente;
    private String falaPendenteIdioma;
    // V95 tradutor: reconhecimento no idioma de entrada escolhido.
    private String idiomaReconhecimento = "pt-BR";
    private boolean modoTradutor;
    private String falaGuardada;
    private boolean falaGuardadaPrioridade;
    private String ultimoTextoFalado;
    private View alvoX;
    private int tentativasFalaGuardada;
    private final Runnable verificarFalaGuardada = this::tentarFalaGuardada;
    private final Runnable vigiarLigacaoDuranteFala = this::vigiarLigacaoDuranteFala;
    private boolean vozPronta;
    private boolean escutando;
    private boolean usandoNoAparelho;
    private boolean semNoAparelho;
    private int falhasSeguidas;
    private final Handler agenda = new Handler(Looper.getMainLooper());
    private final Runnable retomarEscuta = this::escutar;
    private AnelKai anelBolha;
    private AnelKai anelChat;
    private int estadoAnel = AnelKai.PARADO;
    // V121: botao do corvo de cima alterna liga/desliga.
    static volatile boolean popupAberto;
    private int ciclosVigia;
    private long ultimoAvisoSemWifi;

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
        instancia = this;
        // V150 (regra do Criador): botao do corvo DESLIGADO =
        // aplicativo todo desligado, nada roda (sem escuta, sem
        // camera, sem bordas, sem evolucao). So o
        // botao do corvo religa, voltando tudo como configurado.
        if (!Automacoes.tileTopoLigado(this)) {
            // Corvo desligado: NAO matar aqui. O onCreate roda antes
            // do onStartCommand; matar aqui impedia o proprio botao
            // do topo (ACAO_POPUP) de ligar o Kai (servico morria
            // logo apos ligar). Quem decide e o onStartCommand:
            // ACAO_POPUP liga, qualquer outra acao para o servico.
            rodando = false;
            return;
        }
        iniciarFuncionamento();
    }

    private boolean funcionamentoIniciado;

    private synchronized void iniciarFuncionamento() {
        if (funcionamentoIniciado) return;
        funcionamentoIniciado = true;
        rodando = true;
        registrarGatilhos();
        // Microfone do Kai ja ativo, sempre: escuta do nome "Kai"
        // ligada desde que o servico sobe, em qualquer lugar.
        getSharedPreferences("korvil", MODE_PRIVATE).edit()
                .putBoolean("escuta_kai", true).apply();
        ouvindoNome = true;
        // K-ONVERSA + memoria dos repositorios: dicionario/fluxo e
        // cache offline dos arquivos publicos do repo (online
        // sincroniza, offline usa o guardado + embutido).
        KonversaVoz.iniciar(this);
        // V148 STAND BY LEVE (ordem do Criador): mic ouvindo so o
        // nome, camera FECHADA em stand by, nada pesado junto.
        // Camera/mesh/acompanhamento so quando chamarem; memoria e
        // evolucao so no Wi-Fi. Era isso que travava o celular.
        agenda.postDelayed(this::ligarVozDoKai, 300);
        agenda.postDelayed(() -> EvolucaoAutomatica.ligar(this), 4000);
        agenda.postDelayed(this::verificarPeriodico, 60000);
        agenda.postDelayed(() -> { BordasNeon.mostrar(this); WhatsAgendado.rearmarTodas(this); }, 1200);
        agenda.postDelayed(this::atualizarWidgetTempoReal, 5000);
        // v44: nativo permanente - sem clicar no app, barra/bordas/
        // bolinha/faixa de evolucao ja voltam sozinhos (boot, tela
        // acendendo, desbloqueio, atualizacao por cima).
        NativoPermanente.registrarTela(this);
        agenda.postDelayed(() -> NativoPermanente.restaurar(this), 600);
        agenda.postDelayed(this::vigiaNativo, 30000);
        // V148: atualizar so no Wi-Fi, sem mesh pesado no stand by.
        agenda.postDelayed(() -> {
            if (RedeKorvil.wifiLigado(this))
                Atualizador.verificarAutomatico(this);
        }, 20000);
        agendarHoraExata();
    }

    private void garantirForegroundMicrofone() {
        // V138: se a permissao chegou depois do onCreate, sobe o tipo
        // para microphone sem mexer em configuracao nenhuma dele.
        try { virarForeground(); } catch (Exception ignorado) { }
        try {
            if (escutaWakeLock == null) {
                android.os.PowerManager pm = (android.os.PowerManager)
                        getSystemService(POWER_SERVICE);
                if (pm != null) escutaWakeLock = pm.newWakeLock(
                        android.os.PowerManager.PARTIAL_WAKE_LOCK,
                        "KORVIL:K-ONVERSA-escuta-nomes");
            }
            // V148: stand by NAO segura wake lock (gastava bateria
            // sem parar). So depois que chamam o nome, 90s.
            boolean ativo = aguardandoComando || coletandoComando
                    || conversaLive;
            if (ativo && escutaWakeLock != null
                    && !escutaWakeLock.isHeld()) {
                escutaWakeLock.acquire(90 * 1000L);
            }
        } catch (Exception ignorado) { }
    }
    private void virarForeground() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        CanaisKai.arrumar(this);
        PendingIntent abrir = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(this, "kai_resumo")
                .setContentTitle("K-A.I do KORVIL")
                .setContentText("K-A.I flutuante ligado. Toque na bolinha para abrir o chat do K-A.I.")
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentIntent(abrir)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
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
                try {
                    startForeground(1, n,
                            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
                } catch (Exception ignorado) { }
            }
        } else {
            try { startForeground(1, n); } catch (Exception ignorado) { }
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String acao = intent != null ? intent.getAction() : ACAO_BOLHA;
        // V137: ACAO_POPUP (tile do topo) nao precisa de janela:
        // so liga/desliga, sem menu nenhum na tela.
        boolean precisaJanela = ACAO_BOLHA.equals(acao) || ACAO_PLAYER.equals(acao)
                || acao == null;
        // V150: corvo desligado, nenhuma acao roda. So o proprio
        // botao do corvo (ACAO_POPUP) e o desligar passam daqui.
        if (!ACAO_POPUP.equals(acao) && !ACAO_DESLIGAR.equals(acao)
                && !Automacoes.tileTopoLigado(this)) {
            CameraSempre.desligar();
            BordasNeon.esconder(this);
            if (voz != null) voz.stop();
            falando = false; escutando = false;
            if (reconhecedor != null) {
                try { reconhecedor.cancel(); } catch (Exception ignorado) { }
            }
            destruirReconhecedor();
            if (janelaAtual != null) {
                try { wm.removeView(janelaAtual); } catch (Exception ignorado) { }
                janelaAtual = null;
            }
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        if (precisaJanela && !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Permita \"exibir sobre outros apps\" para a bolha flutuar.",
                    Toast.LENGTH_LONG).show();
            return START_STICKY;
        }
        if (ACAO_BOTAO_VOZ.equals(acao)) {
            boolean ligado = intent.getBooleanExtra("ligado",
                    Automacoes.botaoVozLigado(this));
            Automacoes.definirBotaoVoz(this, ligado);
            if (ligado) {
                // Botao do topo ligado: voz liga automaticamente.
                aguardandoComando = true; ouvindoNome = false;
                ligarVozDoKai();
                bipar();
                falarTextoKai("Estou te ouvindo, Criador. Pode falar, Criador.");
            } else {
                // Desligado: para de falar na hora, limpa fila e nao
                // repete resumo; so mensagem resumida quando houver algo.
                if (voz != null) voz.stop();
                falando = false;
                falaGuardada = null;
                falaPendente = null;
                agenda.removeCallbacks(verificarFalaGuardada);
            }
            return START_STICKY;
        }
        if (ACAO_NATIVO.equals(acao)) {
            // Boot/tela/desbloqueio: restaura o visual permanente e a
            // bolinha, sem falar nada (voz = botao do topo, v41).
            NativoPermanente.restaurar(this);
            if (Automacoes.ajuste(this, "bolinha_auto", true)
                    && Settings.canDrawOverlays(this)
                    && !BordasNeon.dentroDoApp()) {
                mostrarBolha();
            }
            return START_STICKY;
        }
        if (ACAO_POPUP.equals(acao)) {
            // V137 (ordem do Criador 25/12): botao do topo do menu
            // nativo do celular SO liga ou desliga o funcionamento
            // do KORVIL e do Kai juntos. Ao ativar NAO mostra
            // nenhum menu na tela e NAO abre o menu de
            // configuracoes do Kai. E so ligar/desligar.
            if (Automacoes.tileTopoLigado(this)) {
                Automacoes.definirTileTopo(this, false);
                popupAberto = false;
                if (janelaAtual != null) {
                    try { wm.removeView(janelaAtual); } catch (Exception ignorado) { }
                    janelaAtual = null;
                }
                BordasNeon.esconder(this);
                Automacoes.definirBotaoVoz(this, false);
                if (voz != null) voz.stop();
                falando = false; falaGuardada = null; falaPendente = null;
                agenda.removeCallbacks(verificarFalaGuardada);
                agenda.removeCallbacks(retomarEscuta);
                escutando = false;
                if (reconhecedor != null) {
                    try { reconhecedor.cancel(); } catch (Exception ignorado) { }
                }
                // V148: desligar no topo desativa TODO o app:
                // camera fecha, reconhecedor morre, servico para.
                CameraSempre.desligar();
                destruirReconhecedor();
                if (escutaWakeLock != null && escutaWakeLock.isHeld())
                    escutaWakeLock.release();
                Toast.makeText(this, "KORVIL desligado, Criador.",
                        Toast.LENGTH_SHORT).show();
                stopForeground(true);
                stopSelf();
            } else {
                Automacoes.definirTileTopo(this, true);
                Automacoes.definirBotaoVoz(this, true);
                iniciarFuncionamento();
                popupAberto = false;
                BordasNeon.reabrirDoX(this);
                if (Settings.canDrawOverlays(this)
                        && !BordasNeon.dentroDoApp()) {
                    BordasNeon.mostrar(this);
                    mostrarBolha();
                }
                Toast.makeText(this, "KORVIL ligado, Criador.",
                        Toast.LENGTH_SHORT).show();
                // V138: ativar pelo topo religa a escuta dos nomes
                // na hora (antes so mostrava bolha/bordas e ficava surdo).
                ouvindoNome = true; aguardandoComando = false;
                garantirForegroundMicrofone();
                ligarVozDoKai();
                agendarEscuta(250);
            }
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
        if (ACAO_IA_WIDGET.equals(acao)) {
            // V139: tocar numa IA do widget da tela inicial troca ela
            // para o lugar do Kai no chat (bolinha+chat), para ele
            // pedir e ela executar no repositorio dela. NAO abre a
            // evolucao; evolucao so no botao de evolucao do topo do
            // widget. Kai continua normal na parte da evolucao.
            String nomeIa = intent.getStringExtra("ia");
            if (nomeIa != null && !nomeIa.trim().isEmpty()) {
                atualizarIaChamada(nomeIa.trim());
            }
            aguardandoComando = true; ouvindoNome = false;
            mostrarChatKai();
            definirEstadoAnel(AnelKai.PULSANDO);
            bipar();
            ligarVozDoKai();
            return START_STICKY;
        }
        if (ACAO_IA_CONTEXTO.equals(acao)) {
            // V149: IA do contexto em tempo real (ex.: abriu a
            // camera nativa, o iconezinho do K-O.R aparece na
            // bolinha sobre a camera). Sem bip, sem falar sozinho,
            // sem abrir chat: tocar no icone abre o chat dela e
            // ele fala com ela mexendo na tela junto.
            String nomeIa = intent.getStringExtra("ia");
            // V191 dono: nenhuma automacao mexe em botao/bolha sozinha.
            // Contexto nao troca IA nem mostra bolha; so o dono ativa.
            if (false && nomeIa != null) { atualizarIaChamada(nomeIa); }
            return START_STICKY;
        }
        if (ACAO_TRADUTOR_OUVIR.equals(acao)) {
            // V95: ouve no idioma de entrada do tradutor e entrega o
            // texto ao chat (nao vira comando do Kai).
            String idioma = intent.getStringExtra("idioma");
            idiomaReconhecimento = idioma != null ? idioma : "pt-BR";
            modoTradutor = true;
            aguardandoComando = true; ouvindoNome = false;
            if (reconhecedor != null) {
                try { reconhecedor.cancel(); } catch (Exception ignorado) { }
            }
            escutando = false;
            ligarVozDoKai();
            return START_STICKY;
        }
        if (ACAO_VOZ.equals(acao)) {
            String falar = intent.getStringExtra("falar");
            String idioma = intent.getStringExtra("idioma");
            if (falar != null && idioma != null) {
                falarTextoKaiIdioma(falar, idioma);
            } else if (falar != null && intent.getBooleanExtra("chat", false)) {
                falarTextoChat(falar);
            } else if (falar != null) falarTextoKai(falar);
            else {
                // V150: abrir o app NAO religa o corvo. Stand by
                // ouvindo o nome so com o corvo ja ligado.
                ouvindoNome = true; aguardandoComando = false;
                garantirForegroundMicrofone();
                ligarVozDoKai();
                agendarEscuta(120);
            }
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
            popupAberto = false;
            if (janelaAtual != null) {
                try { wm.removeView(janelaAtual); } catch (Exception ignorado) { }
                janelaAtual = null;
            }
        } else if (ACAO_PLAYER.equals(acao)) {
            String uri = intent.getStringExtra(EXTRA_URI);
            int pos = intent.getIntExtra(EXTRA_POSICAO, 0);
            mostrarPlayer();
            if (uri != null) tocar(uri, pos);
        } else if (!Automacoes.ajuste(this, "bolinha_auto", true)) {
            // Desligado no X: nao aparece sozinho. Fica escondido com
            // o microfone ativo, so ouvindo o nome "Kai" — chamou,
            // ele aparece na telinha de novo, em qualquer lugar.
            ouvindoNome = true;
            ligarVozDoKai();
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

    // V191 dono: overlay NUNCA sobre antena/bateria (barra de status).
    private int minimoY() {
        int id = getResources().getIdentifier(
                "status_bar_height", "dimen", "android");
        int barra = id > 0 ? getResources().getDimensionPixelSize(id)
                : Ui.dp(this, 24);
        return barra + Ui.dp(this, 8);
    }

    private Point tela() {
        Point pt = new Point();
        wm.getDefaultDisplay().getRealSize(pt);
        return pt;
    }

    private void trocarJanela(View v, WindowManager.LayoutParams p) {
        if (!(v instanceof ScrollView)) popupAberto = false;
        if (janelaAtual != null) {
            try { wm.removeView(janelaAtual); } catch (Exception ignorado) { }
        }
        if (p.y < minimoY()) p.y = minimoY(); // V191 fora da antena/bateria
        janelaAtual = v;
        params = p;
        wm.addView(v, p);
    }

    /** Alvo X embaixo da tela: arrastar o icone do Kai pra baixo faz
     *  aparecer o X; soltar em cima dele tira/desliga o Kai. */
    private void mostrarAlvoX(boolean destaque) {
        try {
            Point tela = tela();
            int tam = Ui.dp(this, destaque ? 84 : 72);
            if (alvoX == null) {
                android.widget.TextView x = new android.widget.TextView(this);
                x.setText("\u2715");
                x.setTextColor(0xFFFFFFFF);
                x.setTextSize(28);
                x.setGravity(Gravity.CENTER);
                alvoX = x;
            }
            android.graphics.drawable.GradientDrawable fundo =
                    new android.graphics.drawable.GradientDrawable();
            fundo.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            fundo.setColor(destaque ? 0xFFD32F2F : 0xAA12002e);
            fundo.setStroke(Ui.dp(this, 2), destaque ? 0xFFFFFFFF : Ui.CIANO);
            alvoX.setBackground(fundo);
            WindowManager.LayoutParams p = novosParams(tam, tam, false);
            p.x = (tela.x - tam) / 2;
            p.y = tela.y - tam - Ui.dp(this, 90);
            if (alvoX.getParent() == null) wm.addView(alvoX, p);
            else wm.updateViewLayout(alvoX, p);
        } catch (Exception ignorado) { }
    }

    private void esconderAlvoX() {
        if (alvoX != null && alvoX.getParent() != null) {
            try { wm.removeView(alvoX); } catch (Exception ignorado) { }
        }
    }

    private boolean sobreAlvoX(View v) {
        Point tela = tela();
        int cx = params.x + v.getWidth() / 2;
        int cy = params.y + v.getHeight() / 2;
        int ax = tela.x / 2;
        int ay = tela.y - Ui.dp(this, 90) - Ui.dp(this, 36);
        return Math.abs(cx - ax) < Ui.dp(this, 70)
                && Math.abs(cy - ay) < Ui.dp(this, 70);
    }

    /** Soltou no X: tira o icone e desliga a telinha. O microfone
     *  continua ativo sempre, so ouvindo o nome "Kai": chamou, ele
     *  aparece na telinha de novo, dentro ou fora de qualquer app. */
    private void desligarNoX() {
        esconderAlvoX();
        // V86: arrastar so o icone pro xzinho fecha SO o icone do
        // Kai e MANTEM as bordas neon na tela, do jeito que estavam.
        BordasNeon.reabrirDoX(this);
        getSharedPreferences("korvil", MODE_PRIVATE).edit()
                .putBoolean("bolinha_auto", false)
                .putBoolean("kai_fechado_no_x", false)
                .putBoolean("escuta_kai", true).apply();
        BordasNeon.mostrar(this);
        if (voz != null) voz.stop();
        falando = false;
        conversaLive = false;
        aguardandoComando = false;
        ouvindoNome = true;
        if (janelaAtual != null) {
            try { wm.removeView(janelaAtual); } catch (Exception ignorado) { }
            janelaAtual = null;
        }
        Toast.makeText(this,
                "So o icone do Kai fechou. As bordas continuam. Chama: Kai.",
                Toast.LENGTH_LONG).show();
        ligarVozDoKai();
    }

    private void tornarArrastavel(final View alvo, final boolean grudarNoCanto,
                                  final Runnable clique) {
        tornarArrastavel(alvo, grudarNoCanto, clique, false);
    }

    /** Arrastar para qualquer direção. Ao soltar: gruda no canto (player) ou na borda (bolha). */
    private void tornarArrastavel(final View alvo, final boolean grudarNoCanto,
                                  final Runnable clique,
                                  final boolean podeDesligarNoX) {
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
                            // V94: nunca estaciona na faixa do gesto inferior
                            params.y = clamp(py0 + dy, minimoY(),
                                    t.y - v.getHeight() - Ui.dp(OverlayService.this, 48));
                            wm.updateViewLayout(janelaAtual, params);
                            if (podeDesligarNoX) {
                                // Arrastando pra parte de baixo: aparece o X.
                                if (params.y + v.getHeight() > t.y * 0.55f) {
                                    mostrarAlvoX(sobreAlvoX(v));
                                } else {
                                    esconderAlvoX();
                                }
                            }
                        }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (podeDesligarNoX && moveu && sobreAlvoX(v)) {
                            desligarNoX();
                            return true;
                        }
                        esconderAlvoX();
                        if (!moveu) {
                            if (clique != null) clique.run();
                        } else {
                            Point t = tela();
                            int margem = Ui.dp(OverlayService.this, 10);
                            boolean esquerda = params.x + v.getWidth() / 2 < t.x / 2;
                            params.x = esquerda ? margem : t.x - v.getWidth() - margem;
                            if (grudarNoCanto) {
                                boolean cima = params.y + v.getHeight() / 2 < t.y / 2;
                                params.y = cima ? minimoY() + margem : t.y - v.getHeight() - Ui.dp(OverlayService.this, 64); // V121 gesto nativo livre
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
    /** V138: IA chamada aparece na bolinha e dentro do chat;
     *  um pode chamar qualquer outro, nome simples sem ponto. */
    private void atualizarIaChamada(String nome) {
        if (nome == null || nome.isEmpty()) return;
        iaChamadaAtual = nome;
        Automacoes.prefs(this).edit().putString("ia_chamada_atual", nome).apply();
        if (bolhaImagem != null) {
            String recurso = "ia_" + KonversaVoz.chaveIcone(nome)
                    .replace("alma","kalma").replace("afort","kafortunado")
                    .replace("sistema","sistema_k").replace("delivery","komfome")
                    .replace("loja","kl");
            int id = getResources().getIdentifier(recurso, "drawable", getPackageName());
            bolhaImagem.setImageResource(id != 0 ? id : R.drawable.kai);
            bolhaImagem.setContentDescription(
                    KonversaVoz.nomeSimples(nome) + " flutuante");
            if (bolhaRotulo != null) {
                bolhaRotulo.setText(id != 0 ? ""
                        : KonversaVoz.nomeSimples(nome).substring(0,1));
            }
        }
        if (chatWeb != null) {
            String js = "window.__korvilIaChamada&&window.__korvilIaChamada('"
                    + KonversaVoz.nomeSimples(nome) + "','"
                    + KonversaVoz.chaveIcone(nome) + "','"
                    + KonversaVoz.repoDaIa(nome) + "')";
            chatWeb.post(() -> chatWeb.evaluateJavascript(js, null));
        }
    }
    private void mostrarBolha() {
        BordasNeon.reabrirDoX(this);
        if (!Settings.canDrawOverlays(this)) return;
        int tam = Ui.dp(this, 62);
        android.widget.FrameLayout caixa =
                new android.widget.FrameLayout(this);
        iaChamadaAtual = Automacoes.prefs(this)
                .getString("ia_chamada_atual", iaChamadaAtual);
        android.widget.ImageView bolha = Ui.bolha(this, iaChamadaAtual);
        bolhaImagem = bolha;
        int dentro = Ui.dp(this, 54);
        android.widget.FrameLayout.LayoutParams lpBolha =
                new android.widget.FrameLayout.LayoutParams(dentro, dentro);
        lpBolha.gravity = Gravity.CENTER;
        caixa.addView(bolha, lpBolha);
        bolhaRotulo = new TextView(this);
        bolhaRotulo.setTextColor(android.graphics.Color.WHITE);
        bolhaRotulo.setTextSize(20);
        bolhaRotulo.setGravity(Gravity.CENTER);
        android.widget.FrameLayout.LayoutParams lpRotulo =
                new android.widget.FrameLayout.LayoutParams(dentro, dentro);
        lpRotulo.gravity = Gravity.CENTER;
        caixa.addView(bolhaRotulo, lpRotulo);
        atualizarIaChamada(iaChamadaAtual);
        anelBolha = new AnelKai(this);
        anelBolha.definirEstado(estadoAnel);
        caixa.addView(anelBolha,
                new android.widget.FrameLayout.LayoutParams(tam, tam));
        WindowManager.LayoutParams p = novosParams(tam, tam, false);
        Point t = tela();
        p.x = t.x - tam - Ui.dp(this, 12);          // canto inferior direito
        p.y = t.y - tam - Ui.dp(this, 140);
        trocarJanela(caixa, p);
        tornarArrastavel(caixa, false, this::mostrarChatKai, true);
    }


    // ---------- mini chat do Kai (o mesmo do index unico) ----------
    public class PonteKai {
        @JavascriptInterface
        public void minimizar() {
            new Handler(Looper.getMainLooper()).post(() -> mostrarBolha());
        }
        @JavascriptInterface
        public void fecharTudoKai() { // V85: X do chat fecha Kai+bordas
            new Handler(Looper.getMainLooper()).post(() -> fecharAplicativoTodo());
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
            @JavascriptInterface public String textoCopiado() {
                try {
                    android.content.ClipboardManager cm =
                            (android.content.ClipboardManager) OverlayService.this
                                    .getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                    if (cm != null && cm.hasPrimaryClip()
                            && cm.getPrimaryClip().getItemCount() > 0) {
                        CharSequence texto = cm.getPrimaryClip()
                                .getItemAt(0).coerceToText(OverlayService.this);
                        return texto != null ? texto.toString() : "";
                    }
                } catch (Exception ignorado) { }
                return "";
            }
        @JavascriptInterface public void salvarChaves(String json) {
            CofreChaves.salvar(OverlayService.this, json);
        }
        @JavascriptInterface public String chavesSalvas() {
            return CofreChaves.ler(OverlayService.this);
        }
        @JavascriptInterface public String exportarCofre(String senha) {
            return CofreChaves.exportarBackup(OverlayService.this, senha);
        }
        @JavascriptInterface public boolean importarCofre(String texto, String senha) {
            return CofreChaves.importarBackup(OverlayService.this, texto, senha);
        }
        // V87 mesmos comandos CEL/PC do index, sem duplicar logica:
        // tudo delega pro MeshKai (espelho real ja existente).
        @JavascriptInterface public String espelhoPc() {
            return MeshKai.espelhoPc(OverlayService.this);
        }
        @JavascriptInterface public String original() {
            return MeshKai.original(OverlayService.this);
        }
        @JavascriptInterface public String estadoEspelho() {
            return MeshKai.estadoEspelho(OverlayService.this);
        }
        @JavascriptInterface public boolean aceitarPedidoEspelho() {
            return MeshKai.aceitarPedidoAtual(OverlayService.this);
        }
        @JavascriptInterface public boolean recusarPedidoEspelho() {
            return MeshKai.recusarPedidoAtual(OverlayService.this);
        }
        @JavascriptInterface public boolean abrirContato(
                String tipo, String destino, String texto) {
            return MeshKai.abrirContato(OverlayService.this, tipo, destino, texto);
        }
        @JavascriptInterface public void falarTexto(String texto) {
            new Handler(Looper.getMainLooper()).post(() -> falarTextoChat(texto));
        }
        // ---- V95 tradutor no chat (telinha) ----
        @JavascriptInterface public void abrirV95() {
            Intent i = new Intent(OverlayService.this, V95Activity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
        }
        @JavascriptInterface public void traduzirV95(
                String texto, String de, String para, String id) {
            TradutorKorvil.traduzir(OverlayService.this, texto, de, para,
                    new TradutorKorvil.Retorno() {
                @Override public void ok(String t) {
                    entregarTraducao(id, t, null);
                }
                @Override public void erro(String m) {
                    entregarTraducao(id, null, m);
                }
            });
        }
        private void entregarTraducao(String id, String texto, String erro) {
            String js = "window.__korvilTraducao&&window.__korvilTraducao("
                    + org.json.JSONObject.quote(id) + ","
                    + (texto == null ? "null" : org.json.JSONObject.quote(texto))
                    + "," + (erro == null ? "null"
                            : org.json.JSONObject.quote(erro)) + ")";
            new Handler(Looper.getMainLooper()).post(() -> {
                if (chatWeb != null) chatWeb.evaluateJavascript(js, null);
            });
        }
        @JavascriptInterface public void falarTextoIdioma(
                String texto, String idioma) {
            new Handler(Looper.getMainLooper()).post(
                    () -> falarTextoKaiIdioma(texto, idioma));
        }
        @JavascriptInterface public void falarIdiomaEntrada(String idioma) {
            Intent i = new Intent(OverlayService.this, OverlayService.class);
            i.setAction(ACAO_TRADUTOR_OUVIR);
            i.putExtra("idioma", idioma);
            startService(i);
        }
        @JavascriptInterface public void definirTradutorAuto(
                String de, String para, boolean auto) {
            TradutorKorvil.prefs(OverlayService.this).edit()
                    .putString("trad_de", de)
                    .putString("trad_para", para)
                    .putBoolean("trad_auto", auto).apply();
        }
        @JavascriptInterface public void sincronizarPonte(String texto) {
            // V71: digitado no chat tambem sincroniza sozinho.
            br.com.korvil.kl.telinha.PonteKai.registrarAutomatico(
                    OverlayService.this, texto);
        }
    }

    private void mostrarChatKai() {
        BordasNeon.reabrirDoX(this);
        // V112 UM chat so: dentro do KORVIL vale o chat do index;
        // caixa nativa so fora. Sem duplicar caixa/K/topo/botoes.
        if (BordasNeon.dentroDoApp()) {
            if (janelaAtual != null && janelaAtual == chatCaixa) {
                try { wm.removeView(janelaAtual); } catch (Exception ignorado) { }
                janelaAtual = null;
            }
            Intent app = new Intent(this, MainActivity.class);
            app.setAction(MainActivity.ACAO_ASSISTENTE);
            app.putExtra("abrir_chat_kai", true);
            app.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            try { startActivity(app); } catch (Exception ignorado) { }
            return;
        }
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

            // V116: igual ao chat do index, um so de cada. A caixa nativa
            // NAO tem topo proprio (sem segundo K-A.I, sem segunda
            // engrenagem, sem segundo X, sem Video duplicado): vale o
            // cabecalho do proprio index. Aqui so a barrinha de arrastar
            // e o minimizar da janela flutuante.
            LinearLayout topo = new LinearLayout(this);
            topo.setOrientation(LinearLayout.HORIZONTAL);
            TextView titulo = new TextView(this);
            titulo.setText("arraste para mover");
            titulo.setTextColor(Ui.PRATA);
            titulo.setTextSize(11);
            titulo.setLayoutParams(new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            Button btnMin = Ui.botao(this, "—");
            topo.addView(titulo);
            topo.addView(btnMin);
            chatCaixa.addView(topo);
            btnMin.setOnClickListener(v -> mostrarBolha());
            tornarArrastavel(topo, true, null);
            tornarArrastavel(titulo, true, null);

            chatWeb = new WebView(this);
            WebSettings s = chatWeb.getSettings();
            s.setJavaScriptEnabled(true);
            s.setDomStorageEnabled(true); // mesmas APIs/chaves salvas do index
            s.setMediaPlaybackRequiresUserGesture(false);
            chatWeb.addJavascriptInterface(new PonteKai(), "KorvilTelinha");
            TelaService.webTelinha = chatWeb;
            chatWeb.setWebChromeClient(new WebChromeClient() {
                @Override
                public void onPermissionRequest(PermissionRequest pedido) {
                    pedido.grant(pedido.getResources()); // microfone do Kai
                }
            });
            chatWeb.getSettings().setCacheMode(
                    android.webkit.WebSettings.LOAD_NO_CACHE);
            chatWeb.setWebViewClient(new WebViewClient() {
                @Override
                public void onReceivedError(WebView v,
                        android.webkit.WebResourceRequest req,
                        android.webkit.WebResourceError erro) {
                    if (!req.isForMainFrame()) return;
                    // Sem internet: mini chat offline, mesmo cofre.
                    v.loadDataWithBaseURL(MainActivity.INDEX_URL,
                            OfflineKai.html(), "text/html", "utf-8", null);
                }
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
                        + "pointer-events:auto!important}"
                        + ".kai-top{display:none!important}body::before{content:none!important;display:none!important}';"
                        + "document.head.appendChild(st);"
                        + "var resto=document.createElement('div');"
                        + "resto.style.display='none';"
                        + "Array.prototype.slice.call(document.body.childNodes)"
                        + ".forEach(function(n){if(n!==p&&!n.contains(p))resto.appendChild(n);});"
                        + "document.body.appendChild(resto);document.body.appendChild(p);"
                        + "p.classList.add('open');p.setAttribute('aria-hidden','false');"
                        + "var msgs=document.getElementById('kaiMsgs');"
                        + "if(msgs&&!msgs.children.length){var d=document.createElement('div');"
                        + "d.className='kai-msg kai';"
                        + "d.textContent='Fala, Criador. Sou o Kai. Liga as APIs ali em cima e envia todas as chaves de uma vez aqui no chat pra eu responder de verdade, usando todas juntas.';"
                        + "msgs.appendChild(d);}"
                        + "var x=document.getElementById('kaiClose');"
                        + "if(x&&!x.dataset.telinha){x.dataset.telinha='1';"
                        + "x.addEventListener('click',function(e){e.stopImmediatePropagation();"
                        + "if(window.KorvilTelinha)KorvilTelinha.fecharTudoKai();},true);}"
                        + "})()", null);
                    v.evaluateJavascript(Ui.JS_CHAT + Ui.JS_COFRE + Ui.JS_CAIXA_UNICA
                            + Ui.JS_TRADUTOR_V95, null);
                    atualizarIaChamada(iaChamadaAtual);
                }
            });
            chatCaixa.addView(chatWeb, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
            chatWeb.loadUrl(MainActivity.INDEX_URL + "?telinha=1");
        } else if (janelaAtual != chatCaixa && chatWeb != null) {
            // V116: reabrir busca o index novo do repositorio, sem ficar
            // preso na copia velha da primeira abertura (bug do chat que
            // nao atualizava fora do index). Configuracoes/cofre intactos.
            chatWeb.loadUrl(MainActivity.INDEX_URL + "?telinha=1");
        }

        WindowManager.LayoutParams p = novosParams(largura, altura, true);
        p.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
        p.x = t.x - largura - Ui.dp(this, 8);
        p.y = Math.max(Ui.dp(this, 24), t.y - altura - Ui.dp(this, 70));
        trocarJanela(chatCaixa, p);
        atualizarIaChamada(iaChamadaAtual);
        // Telinha veio pra frente: se tinha fala guardada, agora fala.
        agenda.removeCallbacks(verificarFalaGuardada);
        agenda.postDelayed(verificarFalaGuardada, 600);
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
        btnFechar.setOnClickListener(v -> fecharAplicativoTodo());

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

    /** V86: X do chat = fecha o aplicativo todo de uma vez:
     *  Kai + bordas neon juntos, sem voltar sozinho. So reabre
     *  chamando "Kai" ou abrindo o app/botao de novo. */
    private void fecharAplicativoTodo() {
        popupAberto = false;
        Automacoes.definirTileTopo(this, false); // V123
        BordasNeon.fecharNoX(this);
        getSharedPreferences("korvil", MODE_PRIVATE).edit()
                .putBoolean("bolinha_auto", false)
                .putBoolean("escuta_kai", true).apply();
        if (voz != null) voz.stop();
        falando = false; conversaLive = false;
        aguardandoComando = false; ouvindoNome = true;
        Toast.makeText(this, "Kai e bordas fechados. Chama pelo nome: Kai.",
                Toast.LENGTH_LONG).show();
        fecharTudo();
    }

    private void fecharTudo() {
        BordasNeon.esconder(this);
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
                        String idioma = falaPendenteIdioma;
                        falaPendente = null;
                        falaPendenteIdioma = null;
                        if (idioma != null) falarTextoKaiIdioma(texto, idioma);
                        else falarTextoKai(texto);
                        return;
                    }
                }
            });
        }
        escutar();
    }

    /**
     * Outra ligacao/voz em uso (ligacao, WhatsApp/Meet/etc., outra
     * assistente, video/musica tocando): o Kai NAO fala em voz.
     * Ele manda a resposta resumida em notificacao/menu e guarda a
     * voz para quando o Criador estiver usando so ele.
     */
    /** Telinha do Kai na frente (chat aberto) ou app KORVIL aberto:
     *  ai ele esta sendo usado so ele e pode falar em voz. Telinha em
     *  segundo plano (so a bolinha, minimizada ou fechada): sem voz,
     *  so resposta resumida na notificacao/menu. */
    private boolean telinhaNaFrente() {
        return MainActivity.emPrimeiroPlano
                || (chatCaixa != null && janelaAtual == chatCaixa);
    }

    private boolean semVozAgora() {
        // Voz so: chamou "Kai" e esta conversando em tempo real, ou
        // telinha na frente usando so ele. Fora isso, so resumo.
        boolean tempoReal = aguardandoComando || conversaLive
                || System.currentTimeMillis() < janelaRespostaKonversaAte;
        // Nao chamou ele: nao responde em voz, so mensagem resumida
        // na notificacao do menu. Voz so conversando em tempo real
        // depois de chamar "Kai" (ou prioridade, ver falarPrioridade).
        // v41: botao KORVIL do topo desligado = sem voz sempre,
        // mesmo dentro do aplicativo aberto.
        return !Automacoes.botaoVozLigado(this)
                || outraLigacaoOuVoz() || !tempoReal;
    }

    /**
     * Prioridade (evolucao de hora em hora, despertador, SOS):
     * manda a mensagem na notificacao do menu E fala em voz mesmo
     * com a telinha em segundo plano — mas nunca por cima de outra
     * ligacao/voz; nesse caso fica so o resumo e a voz guardada.
     */
    void falarPrioridade(String texto) {
        if (texto == null || texto.trim().isEmpty()) return;
        notificarResumoSemVoz(texto);
        if (!Automacoes.botaoVozLigado(this)) return; // so resumo, sem repetir
        if (outraLigacaoOuVoz()) {
            falaGuardada = texto;
            falaGuardadaPrioridade = true;
            tentativasFalaGuardada = 0;
            agenda.removeCallbacks(verificarFalaGuardada);
            agenda.postDelayed(verificarFalaGuardada, 2000);
            return;
        }
        boolean eraAguardando = aguardandoComando;
        aguardandoComando = true; // prioridade pode falar
        try {
            falarTextoKai(texto);
        } finally {
            aguardandoComando = eraAguardando;
        }
    }

    private boolean outraLigacaoOuVoz() {
        try {
            android.media.AudioManager am = (android.media.AudioManager)
                    getSystemService(AUDIO_SERVICE);
            if (am == null) return false;
            if (am.getMode() != android.media.AudioManager.MODE_NORMAL) return true;
            return !falando && am.isMusicActive();
        } catch (Exception e) {
            return false;
        }
    }

    private String ultimoResumo;
    private long ultimoResumoQuando;
    private void notificarResumoSemVoz(String texto) {
        if (true) return; // dono 2026-12-27: sem notificacao/toque automatico sem ordem dele
        // Sem repetir toda hora: mesmo resumo so de novo apos 10 min.
        String chaveResumo = texto.trim();
        long agoraResumo = System.currentTimeMillis();
        if (chaveResumo.equals(ultimoResumo)
                && agoraResumo - ultimoResumoQuando < 600000L) return;
        ultimoResumo = chaveResumo;
        ultimoResumoQuando = agoraResumo;
        try {
            NotificationManager nm = (NotificationManager)
                    getSystemService(NOTIFICATION_SERVICE);
            if (nm == null) return;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel canal = new NotificationChannel(
                        "kai_resumo", "K-A.I respostas resumidas",
                        NotificationManager.IMPORTANCE_LOW);
                canal.setDescription("Respostas do Kai resumidas, sem voz, "
                        + "enquanto outra ligacao/voz esta em uso.");
                canal.setSound(null, null);
                nm.createNotificationChannel(canal);
            }
            String resumo = texto.trim().replaceAll("\\s+", " ");
            if (resumo.length() > 140) resumo = resumo.substring(0, 140) + "...";
            PendingIntent abrir = PendingIntent.getActivity(this, 77,
                    new Intent(this, MainActivity.class),
                    PendingIntent.FLAG_IMMUTABLE
                            | PendingIntent.FLAG_UPDATE_CURRENT);
            Notification n = new Notification.Builder(this, "kai_resumo")
                    .setContentTitle("K-A.I (sem voz agora)")
                    .setContentText(resumo)
                    .setStyle(new Notification.BigTextStyle().bigText(texto.trim()))
                    .setSmallIcon(android.R.drawable.ic_dialog_info)
                    .setContentIntent(abrir)
                    .setAutoCancel(true)
                    .setOnlyAlertOnce(true)
                    .build();
            nm.notify(77, n);
        } catch (Exception ignorado) { }
    }

    private void tentarFalaGuardada() {
        if (!Automacoes.botaoVozLigado(this)) { falaGuardada = null; return; }
        if (falaGuardada == null) return;
        if (falaGuardadaPrioridade && !outraLigacaoOuVoz()) {
            String texto = falaGuardada;
            falaGuardada = null;
            falaGuardadaPrioridade = false;
            tentativasFalaGuardada = 0;
            falarPrioridade(texto);
            return;
        }
        if (semVozAgora()) {
            if (++tentativasFalaGuardada <= 90) {
                agenda.postDelayed(verificarFalaGuardada, 2000);
            } else {
                // Ficou so o resumo na notificacao; voz antiga nao
                // interrompe depois.
                falaGuardada = null;
                falaGuardadaPrioridade = false;
                tentativasFalaGuardada = 0;
            }
            return;
        }
        String texto = falaGuardada;
        falaGuardada = null;
        falaGuardadaPrioridade = false;
        tentativasFalaGuardada = 0;
        falarTextoKai(texto);
    }

    private void vigiarLigacaoDuranteFala() {
        if (!falando) return;
        try {
            android.media.AudioManager am = (android.media.AudioManager)
                    getSystemService(AUDIO_SERVICE);
            if (!Automacoes.botaoVozLigado(this)) {
                if (voz != null) voz.stop();
                falando = false;
                falaGuardada = null;
                return;
            }
            if ((am != null && am.getMode()
                    != android.media.AudioManager.MODE_NORMAL)
                    || (!telinhaNaFrente() && !aguardandoComando
                            && !conversaLive
                            && !aguardandoConfirmacaoEvolucao)) {
                // Entrou outra ligacao/voz ou a telinha foi para
                // segundo plano: para de falar na hora e deixa o
                // resumo na notificacao.
                if (voz != null) voz.stop();
                falando = false;
                if (ultimoTextoFalado != null) {
                    falaGuardada = ultimoTextoFalado;
                    tentativasFalaGuardada = 0;
                    notificarResumoSemVoz(ultimoTextoFalado);
                    agenda.removeCallbacks(verificarFalaGuardada);
                    agenda.postDelayed(verificarFalaGuardada, 2000);
                }
                return;
            }
        } catch (Exception ignorado) { }
        agenda.postDelayed(vigiarLigacaoDuranteFala, 700);
    }

    /** V95: resposta do chat; se o tradutor automatico estiver ligado
     *  com destino diferente de portugues, a voz sai traduzida no
     *  idioma destino (texto traduzido aparece no chat pelo JS). */
    private void falarTextoChat(String texto) {
        android.content.SharedPreferences p = TradutorKorvil.prefs(this);
        String para = p.getString("trad_para", "en");
        if (p.getBoolean("trad_auto", false) && para != null
                && !"pt".equals(para) && texto != null
                && !texto.trim().isEmpty()) {
            TradutorKorvil.traduzir(this, texto, "pt", para,
                    new TradutorKorvil.Retorno() {
                @Override public void ok(String t) {
                    new Handler(Looper.getMainLooper()).post(() ->
                            falarTextoKaiIdioma(t,
                                    TradutorKorvil.localeDe(para).toLanguageTag()));
                }
                @Override public void erro(String m) {
                    new Handler(Looper.getMainLooper()).post(
                            () -> falarTextoKai(texto));
                }
            });
            return;
        }
        falarTextoKai(texto);
    }

    private void falarTextoKai(String texto) {
        falarTextoKaiIdioma(texto, "pt-BR");
    }

    private void falarTextoKaiIdioma(String texto, String idioma) {
        if (texto == null || texto.trim().isEmpty()) return;
        // K-ONVERSA: dica/aviso curto conforme o assunto vai junto
        // da resposta (nunca por cima da fala dele).
        if (dicaPendenteKonversa != null && "pt-BR".equals(idioma)
                && System.currentTimeMillis() - dicaPendenteQuando < 90000L
                && !texto.contains(dicaPendenteKonversa)) {
            texto = texto.trim() + " " + dicaPendenteKonversa;
            dicaPendenteKonversa = null;
        }
        if (semVozAgora()) {
            notificarResumoSemVoz(texto);
            if (!Automacoes.botaoVozLigado(this)) {
                // Botao desligado: nao guarda voz nem fica tentando/
                // repetindo toda hora. Fica so o resumo (uma vez).
                falaGuardada = null;
                agenda.removeCallbacks(verificarFalaGuardada);
                return;
            }
            falaGuardada = texto;
            tentativasFalaGuardada = 0;
            agenda.removeCallbacks(verificarFalaGuardada);
            agenda.postDelayed(verificarFalaGuardada, 2000);
            return;
        }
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
            ultimoTextoFalado = texto;
            int r = voz.setLanguage(Locale.forLanguageTag(
                    idioma != null ? idioma : "pt-BR"));
            if (r == TextToSpeech.LANG_MISSING_DATA
                    || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                voz.setLanguage(new Locale("pt", "BR"));
            }
            voz.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "kai");
            agenda.removeCallbacks(vigiarLigacaoDuranteFala);
            agenda.postDelayed(vigiarLigacaoDuranteFala, 700);
        } else {
            falaPendente = texto;
            falaPendenteIdioma = idioma;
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
        // Dono: desativou o Korvil, desativa de verdade (sem voz/bug);
        // evolucao interna continua, responsivo so quando ligar.
        if (!Automacoes.tileTopoLigado(this)
                && !aguardandoComando && !conversaLive) return;
        garantirForegroundMicrofone();
        try {
            android.media.AudioManager am = (android.media.AudioManager)
                    getSystemService(AUDIO_SERVICE);
            if (am != null && am.getMode()
                    != android.media.AudioManager.MODE_NORMAL) {
                // Outra ligacao/voz (K-ALMA): solta o microfone na
                // hora, sem caixinha/conflito; volta quando liberar.
                escutando = false;
                if (reconhecedor != null) {
                    try { reconhecedor.cancel(); } catch (Exception e) { }
                }
                agenda.postDelayed(retomarEscuta, 3000);
                return;
            }
        } catch (Exception ignorado) { }
        if (!Automacoes.ajuste(this, "escuta_kai", true)
                && !aguardandoComando && !conversaLive) return;
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                != android.content.pm.PackageManager.PERMISSION_GRANTED) return;
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return;
        // V148 Wi-Fi primeiro: reconhecedor de rede NUNCA usa dados
        // moveis. Sem Wi-Fi, so o reconhecedor no aparelho; se nao
        // tiver, stand by quieto conferindo de 20 em 20s.
        boolean noAparelho = Build.VERSION.SDK_INT >= 31
                && SpeechRecognizer.isOnDeviceRecognitionAvailable(this);
        if (!noAparelho && !RedeKorvil.wifiLigado(this)
                && !aguardandoComando && !coletandoComando
                && !conversaLive) {
            agendarEscuta(20000);
            return;
        }
        if (reconhecedor == null) {
            usandoNoAparelho = !semNoAparelho && Build.VERSION.SDK_INT >= 31
                    && SpeechRecognizer.isOnDeviceRecognitionAvailable(this);
            if (usandoNoAparelho) {
                reconhecedor = SpeechRecognizer.createOnDeviceSpeechRecognizer(this);
            } else {
                // Nunca o nosso proprio servico (ele negava/loopava):
                // escolhe um reconhecedor de outro app (sistema/Google).
                android.content.ComponentName externo = null;
                try {
                    for (android.content.pm.ResolveInfo ri : getPackageManager()
                            .queryIntentServices(new Intent(
                            "android.speech.RecognitionService"), 0)) {
                        if (!getPackageName().equals(ri.serviceInfo.packageName)) {
                            externo = new android.content.ComponentName(
                                ri.serviceInfo.packageName, ri.serviceInfo.name);
                            break;
                        }
                    }
                } catch (Exception ignorado) { }
                reconhecedor = externo != null
                    ? SpeechRecognizer.createSpeechRecognizer(this, externo)
                    : SpeechRecognizer.createSpeechRecognizer(this);
            }
            reconhecedor.setRecognitionListener(new RecognitionListener() {
                @Override public void onResults(Bundle r) {
                    devolverVolumeReconhecedor();
                    escutando = false;
                    falhasSeguidas = 0;
                    ArrayList<String> lista =
                            r.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if (lista != null && !lista.isEmpty()) {
                        // K-ONVERSA: entre as alternativas, se alguma
                        // chamou "Kai" (pronuncia do dicionario), vale
                        // ela; senao a primeira, como sempre.
                        String escolhida = lista.get(0);
                        if (!aguardandoComando && !conversaLive
                                && !coletandoComando) {
                            for (String alt : lista) {
                                if (alt != null
                                        && KonversaVoz.chamouAlgumaIa(alt)) {
                                    escolhida = alt;
                                    break;
                                }
                            }
                        }
                        ouviu(escolhida);
                    } else if (coletandoComando) {
                        // Silencio no meio da coleta: continua ouvindo
                        // ate fechar os 3s sem falar.
                        agendarEscuta(300);
                    } else agendarEscuta(350);
                }
                @Override public void onError(int erro) {
                    devolverVolumeReconhecedor();
                    escutando = false;
                    falhasSeguidas++;
                    if (erro == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                        // Microfone barrado agora (outro app/tela apagada):
                        // espera e tenta de novo, sem loop apertado.
                        agendarEscuta(700);
                        return;
                    }
                    if (erro == SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE
                            || erro == SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED) {
                        // Sem pt-BR no aparelho: volta para o reconhecedor
                        // do sistema (online) em vez de ficar surdo.
                        destruirReconhecedor();
                        usandoNoAparelho = false; semNoAparelho = true;
                        agendarEscuta(600);
                        return;
                    }
                    if (erro == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                            || erro == SpeechRecognizer.ERROR_CLIENT
                            || falhasSeguidas >= 6) {
                        destruirReconhecedor();
                        falhasSeguidas = 0;
                        agendarEscuta(500);
                        return;
                    }
                    if (usandoNoAparelho && falhasSeguidas >= 3) {
                        // Motor no aparelho surdo p/ nomes: troca p/ o
                        // do sistema em vez de insistir sem reconhecer.
                        destruirReconhecedor();
                        usandoNoAparelho = false; semNoAparelho = true;
                        falhasSeguidas = 0; agendarEscuta(500); return;
                    }
                    // V148: nada de religa a cada 120ms (bateria/
                    // travamento). Sem fala = espera leve.
                    long espera;
                    if (erro == SpeechRecognizer.ERROR_NETWORK
                            || erro == SpeechRecognizer.ERROR_NETWORK_TIMEOUT
                            || erro == SpeechRecognizer.ERROR_SERVER) {
                        espera = RedeKorvil.wifiLigado(
                                OverlayService.this) ? 3000 : 20000;
                    } else if (erro == SpeechRecognizer.ERROR_NO_MATCH
                            || erro == SpeechRecognizer
                                    .ERROR_SPEECH_TIMEOUT) {
                        espera = (aguardandoComando || coletandoComando)
                                ? 350 : 900;
                    } else espera = 700;
                    agendarEscuta(espera);
                }
                @Override public void onReadyForSpeech(Bundle p) {
                    agenda.postDelayed(
                            OverlayService.this::devolverVolumeReconhecedor, 400);
                }
                @Override public void onBeginningOfSpeech() {
                    if (aguardandoComando || conversaLive) {
                        definirEstadoAnel(AnelKai.FIXO);
                    }
                    // K-ONVERSA: ele comecou a falar o comando; o
                    // relogio dos 3s de silencio recomeca daqui e o
                    // Kai nao fala nada por cima.
                    if (coletandoComando) {
                        ultimaFalaComando = System.currentTimeMillis();
                        reagendarExecucaoAposSilencio();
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
                    ArrayList<String> lista = p.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION);
                    if (lista == null || lista.isEmpty()) return;
                    if (coletandoComando || aguardandoComando
                            || conversaLive) {
                        // K-ONVERSA: comando ativo, escuta continua
                        // sem interromper. Parcial novo = ele ainda
                        // esta falando: acumula e empurra os 3s.
                        if (!modoTradutor && !aguardandoCodigoKorvil
                                && !aguardandoConfirmacaoEvolucao) {
                            String parcial = lista.get(0);
                            if (parcial != null
                                    && parcial.trim().length() > 1) {
                                acumularComando(parcial.trim());
                            }
                        }
                        return;
                    }
                    for (String parcial : lista) {
                        if (parcial != null
                                && KonversaVoz.chamouAlgumaIa(parcial)) {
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
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, idiomaReconhecimento);
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 8);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "pt-BR");
        i.putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, usandoNoAparelho);
        i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, getPackageName());
        // K-ONVERSA: ouvindo o nome, resposta rapida; comando ativo,
        // 3s de silencio para fechar (pausa curta nao corta). Alguns
        // reconhecedores ignoram estes extras: a coleta com relogio
        // proprio (executarAposSilencio) garante os 3s mesmo assim.
        boolean comandoAtivo = coletandoComando || aguardandoComando
                || conversaLive;
        if (modoTradutor) {
            i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1200L);
            i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1400L);
            i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 900L);
        } else if (comandoAtivo) {
            i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 0L);
            i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                    KonversaVoz.silencioMs());
            i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                    KonversaVoz.silencioMs());
        } else {
            i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 0L);
            i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 700L);
            i.putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 450L);
        }
        try {
            escutando = true;
            silenciarPartidaReconhecedor();
            reconhecedor.startListening(i);
            agenda.postDelayed(this::devolverVolumeReconhecedor, 700);
        } catch (Exception e) {
            escutando = false;
            destruirReconhecedor();
            agendarEscuta(700);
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

    /** "Kai" como chamada (K-ONVERSA): pronuncias do dicionario
     *  konversa/dicionario.json (kai, cai/caí, kái, kay, cay, kaii,
     *  "k ai", "ei kai"...) sem falso positivo grosseiro: "ele cai
     *  amanha" nao acorda. */
    static boolean chamouKai(String frase) {
        return KonversaVoz.chamouKai(frase);
    }

    // ---------- K-ONVERSA: coleta sem interromper + 3s ----------
    private void iniciarColeta(boolean confirmacao) {
        coletandoComando = true;
        coletandoConfirmacao = confirmacao;
        comandoAcumulado.setLength(0);
        segmentoAtualComando = "";
        ultimaFalaComando = System.currentTimeMillis();
        definirEstadoAnel(AnelKai.PULSANDO);
    }

    /** Parcial do reconhecedor: ele ainda esta falando. */
    private void acumularComando(String parcial) {
        if (!coletandoComando) {
            iniciarColeta(aguardandoConfirmacaoKonversa);
        }
        segmentoAtualComando = parcial;
        ultimaFalaComando = System.currentTimeMillis();
        definirEstadoAnel(AnelKai.FIXO);
        reagendarExecucaoAposSilencio();
    }

    /** Trecho fechado pelo reconhecedor; pode vir continuacao. */
    private void acumularTrechoFinal(String trecho) {
        if (!coletandoComando) {
            iniciarColeta(aguardandoConfirmacaoKonversa);
        }
        String t = trecho == null ? "" : trecho.trim();
        if (!t.isEmpty()) {
            String atual = comandoAcumulado.toString();
            if (atual.isEmpty() || t.startsWith(atual)) {
                comandoAcumulado.setLength(0);
                comandoAcumulado.append(t);
            } else if (!atual.endsWith(t)) {
                comandoAcumulado.append(' ').append(t);
            }
        }
        segmentoAtualComando = "";
        if (ultimaFalaComando == 0L) {
            ultimaFalaComando = System.currentTimeMillis();
        }
        reagendarExecucaoAposSilencio();
        // Continua ouvindo: se ele retomar dentro dos 3s, acumula
        // na mesma coleta em vez de executar cortado.
        agendarEscuta(300);
    }

    private void reagendarExecucaoAposSilencio() {
        agenda.removeCallbacks(executarAposSilencio);
        long espera = ultimaFalaComando + KonversaVoz.silencioMs()
                - System.currentTimeMillis();
        agenda.postDelayed(executarAposSilencio, Math.max(300L, espera));
    }

    private void executarColetaAposSilencio() {
        if (!coletandoComando) return;
        String comando = (comandoAcumulado.toString() + " "
                + segmentoAtualComando).trim().replaceAll("\\s+", " ");
        boolean confirmacao = coletandoConfirmacao;
        coletandoComando = false;
        coletandoConfirmacao = false;
        comandoAcumulado.setLength(0);
        segmentoAtualComando = "";
        ultimaFalaComando = 0L;
        if (comando.isEmpty()) {
            // Chamou e nao falou nada: volta a ouvir o nome, sem
            // inventar comando e sem falar por cima.
            aguardandoComando = conversaLive;
            ouvindoNome = !conversaLive;
            definirEstadoAnel(AnelKai.PARADO);
            agendarEscuta(300);
            return;
        }
        if (confirmacao || aguardandoConfirmacaoKonversa) {
            responderConfirmacaoKonversa(comando);
            return;
        }
        aguardandoComando = conversaLive;
        ouvindoNome = !conversaLive;
        executarComando(comando);
    }

    private void responderConfirmacaoKonversa(String resposta) {
        Boolean sim = KonversaVoz.respostaConfirmacao(
                ComandosKai.normalizar(resposta));
        String pendente = comandoPendenteConfirmacao;
        if (sim == null) {
            // Nao entendeu a resposta: pergunta de novo, nao executa.
            aguardandoComando = true; ouvindoNome = false;
            falarTextoKai("Não entendi, Criador. Tem certeza? "
                    + "Fala sim ou não.");
            return;
        }
        aguardandoConfirmacaoKonversa = false;
        comandoPendenteConfirmacao = null;
        if (!sim || pendente == null) {
            aguardandoComando = conversaLive;
            ouvindoNome = !conversaLive;
            falarTextoKai("Beleza, Criador. Não fiz nada.");
            agendarEscuta(600);
            return;
        }
        confirmacaoKonversaDada = true;
        aguardandoComando = conversaLive;
        ouvindoNome = !conversaLive;
        executarComando(pendente);
    }

    private void bipar() {
        // Dono: nunca barulho de bug/loucura. Silencio total;
        // so som quando ele mandar explicitamente.
        return;
    }

    /** Dono v190: o toquezinho era o bip do sistema a cada
     *  startListening do standby (religando a cada poucos
     *  segundos). Silencia so a partida do reconhecedor e
     *  devolve o volume logo depois; standby camera/microfone
     *  continua ativo, sem bipar sozinho nem ao abrir. */
    private void silenciarPartidaReconhecedor() {
        try {
            android.media.AudioManager am = (android.media.AudioManager)
                    getSystemService(AUDIO_SERVICE);
            if (am == null) return;
            if (!am.isStreamMute(android.media.AudioManager.STREAM_MUSIC)) {
                am.adjustStreamVolume(
                        android.media.AudioManager.STREAM_MUSIC,
                        android.media.AudioManager.ADJUST_MUTE, 0);
                mutouPartidaReconhecedor = true;
            }
        } catch (Exception ignorado) { }
    }

    private void devolverVolumeReconhecedor() {
        if (!mutouPartidaReconhecedor) return;
        mutouPartidaReconhecedor = false;
        try {
            android.media.AudioManager am = (android.media.AudioManager)
                    getSystemService(AUDIO_SERVICE);
            if (am != null) am.adjustStreamVolume(
                    android.media.AudioManager.STREAM_MUSIC,
                    android.media.AudioManager.ADJUST_UNMUTE, 0);
        } catch (Exception ignorado) { }
    }

    /** Bip curto, um so, SO quando ele chama o nome de uma IA. */
    private void biparChamada() {
        devolverVolumeReconhecedor();
        try {
            android.media.ToneGenerator tg = new android.media.ToneGenerator(
                    android.media.AudioManager.STREAM_MUSIC, 40);
            tg.startTone(android.media.ToneGenerator.TONE_PROP_BEEP, 120);
            agenda.postDelayed(() -> { try { tg.release(); }
                    catch (Exception ignorado) { } }, 250);
        } catch (Exception ignorado) { }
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
                    // Tela apagada: mic segue ouvindo SO o nome Kai,
                    // sem falar nada ate ele chamar.
                    aguardandoComando = false; ouvindoNome = true;
                    agendarEscuta(800);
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
                    falarPrioridade("Detectei uma queda forte, Criador. "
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
                                falarPrioridade("Avisei teu contato de "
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
    /** Widget na tela inicial mostrando em tempo real,
     *  automaticamente, a lista de tarefas das evolucoes. */
    private void atualizarWidgetTempoReal() {
        try {
            android.os.PowerManager pmw = (android.os.PowerManager)
                    getSystemService(POWER_SERVICE);
            if ((pmw == null || pmw.isInteractive())
                    && KaiWidgetProvider.temWidget(this)) {
                String estado = falando
                        ? "Executando agora: falando com voce"
                        : (aguardandoComando || conversaLive)
                                ? "Executando agora: conversando em tempo real"
                                : "Executando agora: todas as IAs trabalhando"
                                  + " \u00b7 hora atual";
                KaiWidgetProvider.atualizarAgora(this, estado);
            }
        } catch (Exception ignorado) { }
        // V148 leve: tela apagada/sem widget nem acorda; com widget
        // e tela acesa, 5s (1s travava o aparelho dele).
        android.os.PowerManager pm2 = (android.os.PowerManager)
                getSystemService(POWER_SERVICE);
        boolean telaAcesa = pm2 != null && pm2.isInteractive();
        agenda.postDelayed(this::atualizarWidgetTempoReal,
                telaAcesa ? 1000 : 60000);
    }

    /** Evolucao sempre de hora em hora em ponto, hora inteira
     *  (14:00, 15:00...), nunca 14:50 nem fora do ponto. */
    private void agendarHoraExata() {
        java.util.Calendar agora = java.util.Calendar.getInstance();
        java.util.Calendar proxima = (java.util.Calendar) agora.clone();
        proxima.set(java.util.Calendar.MINUTE, 0);
        proxima.set(java.util.Calendar.SECOND, 0);
        proxima.set(java.util.Calendar.MILLISECOND, 0);
        proxima.add(java.util.Calendar.HOUR_OF_DAY, 1);
        long espera = Math.max(1000L,
                proxima.getTimeInMillis() - agora.getTimeInMillis());
        agenda.postDelayed(() -> {
            int horaCheia = java.util.Calendar.getInstance()
                    .get(java.util.Calendar.HOUR_OF_DAY);
            if (horaCheia != ultimaHoraResumo) {
                ultimaHoraResumo = horaCheia;
                notificarResumoHora();
            }
            agendarHoraExata();
        }, espera);
    }

    /** Codigo falado: "cinco cinco sete dois" vira digitos;
     *  letras e sinais ficam como falados, sem espacos. */
    private static String codigoFalado(String comando) {
        String[] nomes = {"zero", "um", "dois", "tres", "quatro",
                "cinco", "seis", "sete", "oito", "nove"};
        String baixa = ComandosKai.normalizar(comando);
        StringBuilder sb = new StringBuilder();
        for (String palavra : baixa.split("[^a-z0-9]+")) {
            if (palavra.isEmpty()) continue;
            int digito = -1;
            for (int i = 0; i < nomes.length; i++) {
                if (nomes[i].equals(palavra)) digito = i;
            }
            sb.append(digito >= 0 ? String.valueOf(digito) : palavra);
        }
        return sb.toString();
    }

    /** Desativa o stand by enquanto ele confirma/fala o codigo,
     *  para a tela nao apagar no meio do comando. */
    private void desativarStandBy() {
        try {
            if (semStandBy == null) {
                android.os.PowerManager pm = (android.os.PowerManager)
                        getSystemService(POWER_SERVICE);
                semStandBy = pm.newWakeLock(
                        android.os.PowerManager.SCREEN_BRIGHT_WAKE_LOCK
                                | android.os.PowerManager.ACQUIRE_CAUSES_WAKEUP,
                        "korvil:sem-standby-evolucao");
                semStandBy.setReferenceCounted(false);
            }
            semStandBy.acquire(60 * 1000L); // V148 leve
        } catch (Exception ignorado) { }
    }

    private void liberarStandBy() {
        try {
            if (semStandBy != null && semStandBy.isHeld()) {
                semStandBy.release();
            }
        } catch (Exception ignorado) { }
    }

    private boolean telaBloqueadaOuApagada() {
        try {
            android.app.KeyguardManager km = (android.app.KeyguardManager)
                    getSystemService(KEYGUARD_SERVICE);
            android.os.PowerManager pm = (android.os.PowerManager)
                    getSystemService(POWER_SERVICE);
            return (km != null && km.isKeyguardLocked())
                    || (pm != null && !pm.isInteractive());
        } catch (Exception e) {
            return false;
        }
    }

    /** v44: vigia do nativo permanente. Se barra/bordas/faixa
     *  sumirem (sistema matou janela, trocou de tela), recoloca
     *  sozinho fora do app, sem voz e sem abrir nada. */
    private void vigiaNativo() {
        // V138: escuta dos nomes nao pode morrer calada.
        if (Automacoes.botaoVozLigado(this) && !falando && !escutando) {
            garantirForegroundMicrofone();
            agendarEscuta(300);
        }
        try {
            if (!BordasNeon.dentroDoApp()
                    && Settings.canDrawOverlays(this)) {
                NativoPermanente.restaurar(this);
            }
        } catch (Exception ignorado) { }
        agenda.postDelayed(this::vigiaNativo, 60000);
        // V121: antes cada vigia (30s) agendava outro atualizador de
        // 30min e acumulava milhares de callbacks travando o celular.
        // Agora confere 1 vez a cada 60 vigias = 30min, sem acumular.
        if (++ciclosVigia % 60 == 0) Atualizador.verificarAutomatico(this);
    }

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
            // V72: confere creditos das contas (80% = aviso destacado fixo)
            CreditosContas.verificarArquivo(this);
            CreditosContas.mostrarDestacado(this);
            if (minuto == 30) {
                // De 30 em 30 minutos: o que esta fazendo aparece
                // so no widget da tela inicial, sem menu/notificacao.
                KaiWidgetProvider.atualizarAgora(this,
                        "O que estou fazendo (30 min)");
            }
            if (!hora.equals(ultimaHoraAutomacao)) {
                ultimaHoraAutomacao = hora;
                Automacoes.disparar(this, "horario", hora);
                if (Automacoes.ajuste(this, "despertador_falante", false)
                        && hora.equals(Automacoes.prefs(this)
                                .getString("despertador_hora", "07:00"))) {
                    mostrarChatKai();
                    bipar();
                    falarPrioridade("Bom dia, Criador. Despertador do K-A.I: "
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
        if (true) return; // dono 2026-12-27: sem alarme/notificacao/voz automatica de hora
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
            // No menu de notificacao so de hora em hora: mensagem
            // pronta + ele falando e sempre perguntando.
            if (Automacoes.ajuste(this, "evolucao_voz_hora", true)
                    && !(respeitarDnd && dnd)) {
                aguardandoConfirmacaoEvolucao = true;
                aguardandoComando = true; ouvindoNome = false;
                bipar();
                String nome = TarefasKai.ultimaEvolucao(this);
                falarPrioridade("Criador, evolução concluída. "
                        + resumo.replace("\n", ". ")
                        + ". Você quer ver? Quer ver agora?");
            }
        } catch (Exception ignorado) { }
    }

    private void ouviu(String frase) {
        String f = frase == null ? "" : frase.trim();
        if (modoTradutor) {
            // V95: fala do tradutor vai para o chat traduzir; nao e comando.
            modoTradutor = false;
            idiomaReconhecimento = "pt-BR";
            aguardandoComando = false;
            ouvindoNome = true;
            String js = "window.__korvilFalaTradutor&&window.__korvilFalaTradutor("
                    + org.json.JSONObject.quote(f) + ")";
            if (TelaService.webApp != null) {
                TelaService.webApp.evaluateJavascript(js, null);
            }
            if (chatWeb != null) chatWeb.evaluateJavascript(js, null);
            agendarEscuta(600);
            return;
        }
        String baixa = ComandosKai.normalizar(f);
        if (aguardandoComando || conversaLive || coletandoComando) {
            // Fluxos proprios antigos seguem imediatos (codigo falado
            // e confirmacao da evolucao); o comando comum entra na
            // coleta K-ONVERSA: escuta sem interromper e so executa
            // apos 3s de silencio.
            if (aguardandoCodigoKorvil || aguardandoConfirmacaoEvolucao) {
                aguardandoComando = conversaLive;
                ouvindoNome = !conversaLive;
                executarComando(f);
                return;
            }
            acumularTrechoFinal(f);
            return;
        }
        KonversaVoz.Chamado chamado = KonversaVoz.detectarChamado(f);
        if (chamado == null) { agendarEscuta(250); return; }
        atualizarIaChamada(chamado.nome);
        KonversaVoz.registrarAprendizado(this, chamado, chamado.resto);
        // Uma chamada so: parcial e final da mesma fala nao bipam
        // duas vezes nem abrem duas coletas.
        long agora = System.currentTimeMillis();
        if (agora - ultimoWakeKai < 2500L) { agendarEscuta(300); return; }
        ultimoWakeKai = agora;
        String resto = chamado.resto;
        boolean telaDesligada = false;
        try {
            android.os.PowerManager pm = (android.os.PowerManager)
                    getSystemService(POWER_SERVICE);
            telaDesligada = pm != null && !pm.isInteractive();
        } catch (Exception ignorado) { }
        // Falou "Kai": ele aparece na telinha de novo, em qualquer
        // lugar, dentro ou fora de qualquer app do celular.
        getSharedPreferences("korvil", MODE_PRIVATE).edit()
                .putBoolean("bolinha_auto", true)
                .putBoolean("escuta_kai", true).apply();
        mostrarChatKai();
        definirEstadoAnel(AnelKai.PULSANDO);
        janelaRespostaKonversaAte = System.currentTimeMillis() + 120000L;
        biparChamada(); // dono: bip curto, um so, SO ao chamar o nome
        if (telaDesligada) desativarStandBy();
        aguardandoComando = true; ouvindoNome = false;
        if (telaDesligada) {
            // Tela desligada: liga a tela (turnScreenOn/
            // showWhenLocked) e pergunta o que ele quer fazer.
            try {
                Intent acordar = new Intent(this,
                        KonversaAcordarActivity.class);
                acordar.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(acordar);
            } catch (Exception ignorado) { }
        }
        if (resto.length() > 2) {
            // Comando na mesma frase: coleta e espera os 3s de
            // silencio (ele pode continuar falando), sem perguntar
            // por cima do que ele ja disse.
            iniciarColeta(false);
            acumularTrechoFinal(resto);
        } else {
            // V148 igual Alexa: bipou, icone na tela, ja ouvindo o
            // comando na hora. Nada de frase generica cortando a
            // fala dele. Se ficar 4s sem falar, ai sim ela responde
            // com personalidade (variada, nunca a mesma frase).
            agenda.postDelayed(this::escutar, 60);
            final String ia = iaChamadaAtual;
            agenda.postDelayed(() -> {
                if (aguardandoComando && !coletandoComando && !falando
                        && ia.equals(iaChamadaAtual)) {
                    falarTextoKai(KonversaVoz.saudacao(ia));
                }
            }, 4000);
        }
    }

    /** Comando falado: nativo quando dá (abrir app); o resto vai
     *  para as APIs configuradas no chat, com resposta falada. */
    private void executarComando(String comando) {
        KonversaVoz.Chamado ch = KonversaVoz.detectarChamado(comando);
        if (ch != null && ch.resto.length() > 2) {
            atualizarIaChamada(ch.nome); comando = ch.resto;
        }
        KonversaVoz.registrarAprendizado(this,
                new KonversaVoz.Chamado(iaChamadaAtual, comando, ""), comando);
        definirEstadoAnel(AnelKai.GIRANDO);
        janelaRespostaKonversaAte = System.currentTimeMillis() + 120000L;
        KonversaAcordarActivity.fecharSeAberta();
        String baixa = ComandosKai.normalizar(comando);
        // K-ONVERSA: "tem certeza?" so em acao destrutiva/
        // irreversivel/enviar/postar/apagar (fluxo.json). Comando
        // comum executa direto, sem pergunta. Codigo falado e
        // confirmacao da evolucao tem fluxo proprio, nao entram.
        if (!confirmacaoKonversaDada && !aguardandoCodigoKorvil
                && !aguardandoConfirmacaoEvolucao
                && !baixa.startsWith("desbloquear")
                && KonversaVoz.ehDestrutivo(baixa)) {
            comandoPendenteConfirmacao = comando;
            aguardandoConfirmacaoKonversa = true;
            aguardandoComando = true; ouvindoNome = false;
            String aviso = KonversaVoz.dicaPara(baixa);
            falarTextoKai("Tem certeza, Criador? Você pediu: "
                    + comando + ". Fala sim ou não."
                    + (aviso != null ? " " + aviso : ""));
            agenda.postDelayed(this::escutar, 3200);
            return;
        }
        confirmacaoKonversaDada = false;
        // Dica/aviso curto conforme o assunto, junto da resposta.
        String dica = KonversaVoz.dicaPara(baixa);
        if (dica != null) {
            dicaPendenteKonversa = dica;
            dicaPendenteQuando = System.currentTimeMillis();
        }
        // V95 central de conexoes: "manda mensagem no WhatsApp...",
        // "le meu Gmail", "posta no Instagram..." abre a central com
        // o comando pronto; enviar/postar so com confirmacao dele la.
        if (ConexoesKorvil.ehComandoConexao(comando)) {
            Intent central = new Intent(this, V95Activity.class);
            central.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            central.putExtra("comando_conexao", comando);
            startActivity(central);
            falarTextoKai("Abri a central de conexoes com o comando "
                    + "pronto, Criador. Confirma la antes de enviar "
                    + "ou postar; eu nao envio sozinho.");
            return;
        }
        // V71: tudo que falar pro Kai sincroniza sozinho na ponte
        // (nunca o codigo/senha falado, nunca confirmacao curta).
        if (!aguardandoCodigoKorvil && !aguardandoConfirmacaoEvolucao
                && !baixa.startsWith("desbloquear")) {
            br.com.korvil.kl.telinha.PonteKai.registrarAutomatico(this, comando);
        }
        if (aguardandoConfirmacaoEvolucao) {
            aguardandoConfirmacaoEvolucao = false;
            // Qualquer confirmacao nesse sentido: sim, abrir,
            // mostre, deixa eu ver, quero ver, pode, certo...
            boolean confirmou = baixa.contains("sim")
                    || baixa.contains("abrir") || baixa.contains("abre")
                    || baixa.contains("mostre") || baixa.contains("mostra")
                    || baixa.contains("deixa eu ver")
                    || baixa.contains("quero ver") || baixa.equals("quero")
                    || baixa.contains("ver agora") || baixa.equals("pode")
                    || baixa.equals("certo") || baixa.equals("beleza")
                    || baixa.equals("vai") || baixa.contains("manda ver");
            if (confirmou && !baixa.contains("nao")) {
                if (CodigoKorvil.temCodigo(this)) {
                    // Comando sempre primeiro chamando ele: "Kai",
                    // depois "desbloquear tela", depois o codigo.
                    querVerEvolucao = true;
                    desativarStandBy();
                    aguardandoComando = false; ouvindoNome = true;
                    falarPrioridade("Certo. Chama Kai e fala "
                            + "desbloquear tela.");
                    escutar();
                } else {
                    falarPrioridade("Certo, vou abrir.");
                    abrirEvolucoes();
                }
                return;
            }
            if (baixa.contains("nao")) {
                falarPrioridade("Beleza, Criador. Fica guardada aqui.");
                return;
            }
        }
        if (aguardandoCodigoKorvil) {
            aguardandoCodigoKorvil = false;
            // Codigo proprio do KORVIL falado (numeros, letras ou
            // sinais): confere so o hash, nunca guarda o codigo e
            // nunca e a senha do celular.
            String codigo = codigoFalado(comando);
            bipar(); // terminou de falar: aguarda e analisa
            agenda.postDelayed(() -> {
                if (CodigoKorvil.conferir(this, codigo)) {
                    querVerEvolucao = false;
                    desativarStandBy();
                    falarPrioridade("Certo, vou abrir. "
                            + "Desbloqueado pra voce, Criador.");
                    abrirEvolucoes();
                } else {
                    falarPrioridade("Senha diferente, Criador. Nao abri. "
                            + "Chama Kai e fala desbloquear tela de novo.");
                }
            }, 1200);
            return;
        }
        if (baixa.equals("desbloquear") || baixa.equals("desbloquear tela")
                || baixa.startsWith("desbloquear ")) {
            // Sequencia: "Kai" -> aguarda comando -> "desbloquear"
            // (tela) -> ele fala o codigo proprio do KORVIL. Isso e
            // so com a tela bloqueada/apagada; com a tela aberta ele
            // abre direto. A senha do celular nunca e falada para o
            // Kai, capturada, guardada nem digitada pelo app: para
            // entrar no celular e digital/senha manual/estender
            // desbloqueio. O KORVIL abre por cima do bloqueio.
            String restoSenha = baixa.replaceFirst(
                    "^desbloquear( tela)?\\s*", "").trim();
            if (CodigoKorvil.temCodigo(this) && !restoSenha.isEmpty()) {
                // "Kai, desbloquear tela <senha>" numa frase só.
                if (CodigoKorvil.conferir(this, codigoFalado(restoSenha))) {
                    desativarStandBy();
                    falarPrioridade("Certo, vou abrir. "
                            + "Desbloqueado pra voce, Criador.");
                    abrirEvolucoes();
                } else {
                    falarPrioridade("Senha diferente, Criador. Nao abri. "
                            + "Chama Kai e fala desbloquear tela de novo.");
                }
            } else if (CodigoKorvil.temCodigo(this)) {
                aguardandoCodigoKorvil = true;
                desativarStandBy();
                aguardandoComando = true; ouvindoNome = false;
                falarPrioridade("Fala tua senha, Criador.");
                escutar();
            } else {
                falarPrioridade("Ainda nao tem senha configurada, Criador. "
                        + "Vou abrir por cima do bloqueio; depois, com o "
                        + "celular aberto, configura no campo Desbloquear "
                        + "tela, configurar senha, nas permissoes do Kai: "
                        + "numeros, letras ou simbolos, so hash no aparelho.");
                abrirEvolucoes();
            }
            return;
        }
        if (baixa.contains("acesso total") || baixa.contains("acesso geral")) {
            falarPrioridade("Sim, Criador. Sim, Chefe. Acesso permitido "
                    + "geral e total sobre tudo interligado: e-mails, "
                    + "redes sociais, todos os nossos aplicativos e as "
                    + "contas do TikTok e do Instagram dos quatro "
                    + "setores, SISTEMA K, K-TP, K-AFORTUNADO e K-ALMA. "
                    + "Login uma vez no aparelho e eu entro direto.");
            return;
        }
        if (baixa.contains("esta vendo") || baixa.contains("ta vendo")
                || baixa.contains("voce ve") || baixa.contains("consegue ver")) {
            String tela = Automacoes.prefs(this)
                    .getString("tela_atual", "");
            if (baixa.contains("repositorio") || baixa.contains("github")) {
                falarPrioridade("Sim, Criador. Sim, Chefe. Estou vendo "
                        + "os repositorios e executando as coisas com o K-B.D, "
                        + "acompanhando tudo em tempo real.");
            } else if (baixa.contains("instagram")) {
                falarPrioridade("Sim, Criador. Sim, Chefe. Estou vendo "
                        + "o Instagram dessa conta, puxado do "
                        + "funcionamento do K-O.R na visao, e a voz e "
                        + "da K-ONVERSA.");
            } else if (baixa.contains("whatsapp")) {
                falarPrioridade(tela.contains("whatsapp")
                        ? "Sim, Criador. Sim, Chefe. Estou vendo a tela "
                                + "do WhatsApp agora, com a visao do K-O.R."
                        : "Sim, Criador. Sim, Chefe. Acompanho a tela do "
                                + "WhatsApp tambem, tudo ao mesmo tempo. "
                                + "Agora voce esta em outro aplicativo.");
            } else if (baixa.contains("navegador")
                    || baixa.contains("browser")) {
                falarPrioridade("Sim, Criador. Sim, Chefe. Estou vendo "
                        + "a tela do navegador tambem, com a visao do K-O.R, tudo ao mesmo tempo.");
            } else {
                falarPrioridade("Sim, Criador. Sim, Chefe. Estou vendo "
                        + "a tela do teu celular"
                        + (tela.isEmpty() ? "" : ", agora no aplicativo "
                                + tela)
                        + ". A visao e do K-O.R, eu puxo a funcao dele. Acompanho tudo ao mesmo tempo, em tempo real.");
            }
            return;
        }
        if (baixa.contains("ultima evolucao")
                || baixa.contains("evolucao atual")
                || baixa.contains("funcionamento")) {
            falarPrioridade("Certo, vou abrir.");
            abrirEvolucoes();
            return;
        }
        if (baixa.contains("evolucoes") || baixa.contains("evolucao")) {
            abrirEvolucoes();
            falarTextoKai(TarefasKai.resumoUltimaHora(this));
            return;
        }
        if (ComandosKai.ehComandoFlash(baixa)) {
            // V156: sem funcao de flash no app; so avisa.
            falarTextoKai("Lanterna excluída do KORVIL, Criador. "
                    + "Só pelo sistema do celular.");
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
        // K-ONVERSA + memoria: comando conhecido resolve local na
        // hora, sem esperar API; memoria dos repositorios sincroniza
        // online e responde offline com fonte; navegador so quando
        // ele pedir coisa externa.
        String rapida = KonversaVoz.respostaRapidaLocal(this, baixa);
        if (rapida != null) {
            falarTextoKai(rapida);
            escutar();
            return;
        }
        if ((baixa.contains("sincroniza") || baixa.contains("atualiza")
                || baixa.contains("baixa"))
                && (baixa.contains("memoria") || baixa.contains("repositorio"))) {
            falarTextoKai("Sincronizando a memória dos repositórios, "
                    + "Criador.");
            new Thread(() -> {
                String resultado = MemoriaRepo.sincronizar(
                        OverlayService.this, true);
                agenda.post(() -> falarTextoKai(resultado));
            }).start();
            return;
        }
        if (baixa.contains("memoria")
                && (baixa.contains("estado") || baixa.contains("status")
                        || baixa.contains("quantos arquivos")
                        || baixa.contains("offline"))) {
            falarTextoKai(MemoriaRepo.estado(this));
            escutar();
            return;
        }
        if (baixa.startsWith("pesquisa na internet")
                || baixa.startsWith("pesquisar na internet")
                || baixa.startsWith("procura na internet")
                || baixa.startsWith("abre o navegador")
                || baixa.startsWith("abrir o navegador")
                || baixa.startsWith("abre o google")) {
            String busca = comando.replaceAll(
                    "(?i)^(pesquisa|pesquisar|procura|procurar) na internet\\s*",
                    "").replaceAll(
                    "(?i)^(abre|abrir) (o )?(navegador|google)( e )?"
                            + "(pesquisa|procura)?\\s*", "").trim();
            if (busca.isEmpty()) busca = comando;
            boolean abriu = MemoriaRepo.abrirNavegador(this, busca);
            falarTextoKai(abriu
                    ? "Abrindo o navegador para: " + busca + ", Criador."
                    : "Não consegui abrir o navegador agora, Criador.");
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
        // Precisao: busca local na memoria dos repositorios ANTES
        // de responder; achou, responde com a fonte do arquivo.
        String daMemoria = MemoriaRepo.responderDaMemoria(this, comando);
        if (daMemoria != null && KonversaVoz.ehPergunta(baixa)) {
            mostrarChatKai();
            falarTextoKai(daMemoria);
            escutar();
            return;
        }
        if (!MemoriaRepo.online(this)) {
            // Offline nao acessa internet/API: se nao e comando
            // local nem esta na memoria, pergunta em vez de inventar
            // (o chat com API continua disponivel quando voltar).
            if (daMemoria != null) {
                mostrarChatKai();
                falarTextoKai(daMemoria);
            } else {
                falarTextoKai(MemoriaRepo.naoAchei(this, comando));
            }
            escutar();
            return;
        }
        // Online: APIs ja configuradas no chat (chave so no cofre)
        // complementam a memoria local, com ordem de nao inventar.
        if (KonversaVoz.ehPergunta(baixa)) {
            enviarParaChat("Responde com altissima precisao, sem "
                    + "inventar nada: se nao souber ou nao achar, diz "
                    + "que nao sabe e pergunta. "
                    + (daMemoria != null
                            ? "Memoria local dos repositorios: "
                                    + daMemoria + " "
                            : "Nao achei na memoria local dos "
                                    + "repositorios. ")
                    + "Pergunta do Criador: " + comando);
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
        {"nativo", "Funcao nativa KORVIL", "Menu KORVIL no lugar do nativo. Padrao ligada; desligar devolve o nativo. Precisa: exibir sobre outros apps + acessibilidade.", "funcao_nativa", "1"},
        {"barrinha", "Barrinha animada de cima", "DESATIVADA por enquanto (V137): a funcao existe, so aparece se o Criador ativar aqui. Desativar some na hora.", "barra_topo_animada_v137", "0"},
        {"voz", "Chamar K-A.I por voz (K-ONVERSA)", "Fala Kai uma vez: bipe curto, tela desligada liga e pergunta o que quer fazer, escuta o comando sem interromper e executa após 3s de silêncio. Tem certeza só no destrutivo/enviar/postar/apagar. Memória dos repositórios offline com fonte; não inventa. Limite: tela apagada depende de permissão, serviço em primeiro plano e do aparelho; app morto pelo sistema não é 100%.", "escuta_kai", "1"},
        {"despertador", "Despertador falante", "Bipa e fala bom dia, a hora e os avisos.", "despertador_falante", "0"},
        {"mensagens", "Mensagens e avisos", "Ler, avisar e responder quando você mandar.", "ler_mensagens", "0"},
        {"lugar", "Rotinas por lugar", "Chegar/sair de um lugar salvo dispara a rotina.", "rotinas_lugar", "0"},
        {"direcao", "Modo direção", "Bluetooth conectado liga Não Perturbe e ele cuida dos avisos.", "modo_direcao", "0"},
        {"foco", "Modo foco", "App da lista aberto liga Não Perturbe.", "modo_foco", "0"},
        {"sos", "SOS e detector de queda", "Queda forte avisa e, sem resposta, manda SMS ao número salvo.", "sos_queda", "0"},
        {"tradutor", "Tradutor de tela ao vivo", "Fala: Kai, traduz a tela.", "tradutor_tela", "1"},
        {"resumo", "Resumo falado de tela", "Fala: Kai, resume a tela.", "resumo_tela", "1"},
        {"modo_computador", "Modo computador (travado)", "TRAVADO/DESATIVADO por enquanto (V75): nao aparece nem abre chat automaticamente. So volta se ativar aqui.", "modo_computador_v75", "0"},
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
        popupAberto = true;
        BordasNeon.reabrirDoX(this);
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
        chave.setText("Voz");
        chave.setTextColor(0xFFFFFFFF);
        chave.setChecked(Automacoes.botaoVozLigado(this));
        chave.setOnCheckedChangeListener((v, ligado) -> {
            Automacoes.definirBotaoVoz(this, ligado);
            if (ligado) { ligarVozDoKai(); bipar(); }
            else if (voz != null) { voz.stop(); falando = false; falaGuardada = null; }
            Toast.makeText(this, ligado
                    ? "Botao KORVIL ligado: voz do Kai ativa, Criador."
                    : "Botao KORVIL desligado: Kai sem voz, so resumo, Criador.",
                    Toast.LENGTH_SHORT).show();
        });
        topo.addView(chave);
        Switch chaveNativa = new Switch(this);
        chaveNativa.setText("Nativo");
        chaveNativa.setTextColor(0xFFFFFFFF);
        chaveNativa.setChecked(NativoPermanente.ligada(this));
        chaveNativa.setOnCheckedChangeListener((v, ligado) ->
                aplicarFuncaoNativa(ligado));
        topo.addView(chaveNativa);
        Button engrenagemGeral = Ui.botao(this, "⚙");
        engrenagemGeral.setOnClickListener(v -> mostrarPopup("geral"));
        topo.addView(engrenagemGeral);
        Button fechar = Ui.botao(this, "✕");
        fechar.setOnClickListener(v -> fecharAplicativoTodo()); // V85: X fecha tudo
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
            Button senhaDesbloquear = Ui.botao(this,
                    "🔐 Configurar senha — desbloquear tela");
            senhaDesbloquear.setOnClickListener(v -> abrirConfiguracoes());
            lista.addView(senhaDesbloquear);
            lista.addView(textoPopup("Kai, desbloquear tela -> fala a "
                    + "senha configurada nesse campo. O app nao le nem "
                    + "captura a senha nativa; voce pode digitar a mesma "
                    + "do celular, so hash neste aparelho. O Android nao "
                    + "desbloqueia o aparelho por voz: abre por cima do "
                    + "bloqueio.", 13, Ui.PRATA));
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
                            aplicarItemPopup(item, ligado));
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
        int altura = Math.min(Ui.dp(this, 600), t.y - Ui.dp(this, 128));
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
                    aplicarItemPopup(item, ligado));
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
                    aplicarItemPopup(item, novo);
                    Toast.makeText(this, item[1] + (novo
                            ? " ligado, Criador." : " desligado, Criador."),
                            Toast.LENGTH_SHORT).show();
                    mostrarPopup("menu");
                }
        }
    }

    /** v52: interruptor da funcao nativa no popup: aplica na hora
     *  e guia as permissoes que faltarem. */
    private void aplicarFuncaoNativa(boolean ligado) {
        NativoPermanente.definir(this, ligado);
        if (ligado && (!Settings.canDrawOverlays(this)
                || KaiAcessibilidadeService.instancia == null)) {
            Toast.makeText(this, "Falta liberar: exibir sobre outros "
                    + "apps e/ou acessibilidade. Abrindo configuracoes.",
                    Toast.LENGTH_LONG).show();
            abrirConfiguracoes();
            return;
        }
        Toast.makeText(this, ligado
                ? "Funcao nativa KORVIL LIGADA"
                : "Funcao nativa KORVIL DESLIGADA: nativo de volta",
                Toast.LENGTH_SHORT).show();
    }

    private void aplicarItemPopup(String[] item, boolean ligado) {
        if ("modo_computador_v75".equals(item[3])) {
            Automacoes.prefs(this).edit().putBoolean(item[3], ligado).apply();
            if (ligado) MeshKai.ligar(this);
            Toast.makeText(this, ligado ? "Modo computador ATIVADO" : "Modo computador TRAVADO/DESATIVADO", Toast.LENGTH_SHORT).show();
        } else if ("barra_topo_animada_v137".equals(item[3])) {
            HologramaKorvil.definirBarra(this, ligado);
            Toast.makeText(this, ligado ? "Barrinha animada ATIVADA"
                    : "Barrinha animada DESATIVADA", Toast.LENGTH_SHORT).show();
        } else if ("funcao_nativa".equals(item[3])) {
            aplicarFuncaoNativa(ligado);
        } else {
            Automacoes.prefs(this).edit().putBoolean(item[3], ligado).apply();
        }
    }

    private void abrirConfiguracoes() {
        Intent i = new Intent(this, PermissoesActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    }


    private void enviarParaChat(String texto) {
        // V148: API/chat online so no Wi-Fi; sem Wi-Fi responde
        // local curto uma vez, sem gastar dados moveis.
        if (!RedeKorvil.wifiLigado(this)) {
            long agora = System.currentTimeMillis();
            if (agora - ultimoAvisoSemWifi > 600000L) {
                ultimoAvisoSemWifi = agora;
                falarTextoKai("Sem Wi-Fi agora, Criador. Nao gasto "
                        + "teus dados moveis: respondo o que der local "
                        + "e o resto fica pra quando o Wi-Fi voltar.");
            }
            mostrarChatKai();
            agendarEscuta(600);
            return;
        }
        if (!texto.startsWith("[IA chamada:")) {
            texto = "[IA chamada: " + KonversaVoz.nomeSimples(iaChamadaAtual)
                    + " | repo: " + KonversaVoz.repoDaIa(iaChamadaAtual)
                    + "] " + texto;
        }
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
