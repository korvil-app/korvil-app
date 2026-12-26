package br.com.korvil.kl.telinha;

import android.accessibilityservice.AccessibilityService;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.RectF;
import android.app.AlarmManager;
import android.graphics.drawable.GradientDrawable;
import android.location.LocationManager;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.wifi.WifiManager;
import android.os.BatteryManager;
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
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * v43: personalizacao holograma KORVIL (paineis animados estilo
 * laboratorio futurista, identidade propria preto/roxo/ciano).
 * 1) Barra superior animada sobre a status bar fora do app: hora,
 *    bateria como painel de energia, icones pulsando, neon correndo
 *    e corvo voando. NAO captura toque (FLAG_NOT_TOUCHABLE): puxar de
 *    cima e os toques essenciais continuam do Android/app do meio.
 * 2) Painel holograma ao puxar/tocar a borda de cima: titulos em
 *    posicoes proprias, botoes rapidos reais quando o Android permite
 *    (Wi-Fi/Bluetooth abrem o painel oficial no Android novo,
 *    lanterna/brilho/volume diretos), painel de energia animado,
 *    notificacoes resumidas, Kai/Evolucoes e acoes do WhatsApp.
 *    Fecha tocando fora, arrastando para cima ou no botao fechar.
 * Limites honestos: nao muda a status bar/painel nativos por dentro
 * (sem root); telas de banco/senha/bloqueio podem esconder overlay.
 */
final class HologramaKorvil {
    private static View barra;
    private static int barraTipo, barraLargura, barraAltura; // v58
    private static View painelAberto;
    private static boolean flashLigado;
    // amostras reais da % da bateria p/ grafico animado (barra+painel)
    static final java.util.ArrayDeque<Integer> HIST_BAT =
            new java.util.ArrayDeque<>();
    static long ultimaAmostraBat;
    private static final Handler AGENDA = new Handler(Looper.getMainLooper());

    private HologramaKorvil() {}

    // v53: camada de acessibilidade fica ACIMA da cortina nativa rosa;
    // sem acessibilidade cai p/ overlay comum. Topo no lugar do nativo,
    // nunca sobreposto/misturado com ele.
    static int tipoJanela() {
        return KaiAcessibilidadeService.instancia != null
                ? WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                : WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
    }

    static synchronized void abrirPainelDireto(Context ctx) {
        final Context c = ctx.getApplicationContext();
        AGENDA.post(() -> { if (painelAberto == null && barraLigada(c)) montarPainel(c); }); // V83: sem barrinha, menu nativo fica
    }

    // V137 (ordem do Criador 25/12): animacao da barra superior
    // DESATIVADA por enquanto. A funcao continua existindo (chave
    // nova, padrao desligada: mesmo quem tinha a antiga ligada
    // atualiza sem ela); so volta se ele ativar depois, na
    // configuracao dentro do Kai / por voz.
    static boolean barraLigada(Context c) {
        return NativoPermanente.ligada(c)
                && Automacoes.ajuste(c, "barra_topo_animada_v137", false);
    }

    static void definirBarra(Context ctx, boolean ligado) {
        final Context c = ctx.getApplicationContext();
        Automacoes.prefs(c).edit()
                .putBoolean("barra_topo_animada_v137", ligado).apply();
        if (ligado) mostrarBarra(c); else removerBarra(c);
    }

    private static int[] bateriaCache;
    private static long bateriaCacheEm;
    static synchronized int[] bateria(Context c) {
        // cache de 5s (leve, sem travar; % nao muda a cada frame)
        if (bateriaCache != null
                && System.currentTimeMillis() - bateriaCacheEm < 5000) {
            return bateriaCache;
        }
        Intent i = c.registerReceiver(null,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (i == null) return new int[]{-1, 0};
        int nivel = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int escala = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int pct = escala > 0 ? nivel * 100 / escala : nivel;
        int estado = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
        boolean carregando = estado == BatteryManager.BATTERY_STATUS_CHARGING
                || estado == BatteryManager.BATTERY_STATUS_FULL;
        bateriaCache = new int[]{pct, carregando ? 1 : 0};
        bateriaCacheEm = System.currentTimeMillis();
        return bateriaCache;
    }

    // ---------- 1) barra superior animada ----------
    static synchronized void mostrarBarra(Context ctx) {
        final Context c = ctx.getApplicationContext();
        if (!Automacoes.tileTopoLigado(c)) return; // V150 corvo desligado
        if (BordasNeon.dentroDoApp() || !barraLigada(c) || !Settings.canDrawOverlays(c)) return;
        AGENDA.post(() -> {
            WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
            Point tela = new Point();
            wm.getDefaultDisplay().getRealSize(tela);
            // v58: barra criada ANTES da acessibilidade ficava na
            // camada baixa (TYPE_APPLICATION_OVERLAY), ATRAS da barra
            // nativa: os icones nativos apareciam por cima e nunca
            // saiam, porque mostrarBarra so deixava visivel de novo.
            // Agora, se a camada/largura/altura nao e a certa, a
            // janela e RECRIADA na camada de acessibilidade, acima
            // do nativo, cobrindo o topo inteiro sem duplicar.
            int tipo = tipoJanela();
            int altura = Math.max(alturaStatus(c) + Ui.dp(c, 34),
                    Ui.dp(c, 62)); // cobre status + faixa, sem sobra
            if (barra != null && barraTipo == tipo
                    && barraLargura == tela.x && barraAltura == altura) {
                barra.setVisibility(View.VISIBLE);
                barra.bringToFront();
                return;
            }
            if (barra != null) {
                try { wm.removeView(barra); } catch (Exception ignorado) { }
                barra = null;
            }
            BarraView v = new BarraView(c);
            final float[] toqueY = {0};
            v.setOnTouchListener((view, e) -> {
                // v53: consome o gesto inteiro desde o DOWN na faixa do
                // topo: a cortina nativa nao recebe o arrastar.
                if (e.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                    toqueY[0] = e.getRawY();
                } else if (e.getAction() == android.view.MotionEvent.ACTION_MOVE
                        && e.getRawY() - toqueY[0] > Ui.dp(c, 18)) {
                    abrirPainelDireto(c);
                } else if (e.getAction() == android.view.MotionEvent.ACTION_UP
                        && e.getRawY() - toqueY[0] <= Ui.dp(c, 18)) {
                    abrirPainel(c);
                }
                return true;
            });
            WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                    tela.x, altura, tipo,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                    | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.OPAQUE); // v51 opaca: nada nativo vaza
            p.gravity = Gravity.TOP | Gravity.START;
            p.x = 0; p.y = 0;
            p.alpha = 1f; // v58: 100% opaca, nada nativo vaza
            v.setBackgroundColor(Color.parseColor("#FF050B14"));
            v.setFitsSystemWindows(false);
            try {
                wm.addView(v, p);
                barra = v; barraTipo = tipo;
                barraLargura = tela.x; barraAltura = altura;
            } catch (Exception ignorado) { }
        });
    }

    static synchronized void esconderBarra(Context ctx) {
        final Context c = ctx.getApplicationContext();
        AGENDA.post(() -> {
            fecharPainel(c);
            if (barra != null) barra.setVisibility(View.GONE);
        });
    }

    static synchronized void removerBarra(Context ctx) {
        final Context c = ctx.getApplicationContext();
        AGENDA.post(() -> {
            fecharPainel(c);
            if (barra != null) {
                WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
                try { wm.removeView(barra); } catch (Exception ignorado) { }
                barra = null; barraTipo = 0;
            }
        });
    }

    private static int alturaStatus(Context c) {
        int id = c.getResources().getIdentifier("status_bar_height", "dimen", "android");
        int h = id > 0 ? c.getResources().getDimensionPixelSize(id) : 0;
        return h > 0 ? h : Ui.dp(c, 20); // v46: so a faixa do status, nao cobre o app
    }

    /** Estado REAL do celular agora: so aparece icone do que esta
     *  ligado de verdade (Wi-Fi, dados/sinal, Bluetooth, alarme,
     *  notificacoes, silencioso/vibrar, aviao, localizacao). */
    static final class Estado {
        boolean wifi, wifiConectado, dados, bluetooth, alarme,
                aviao, localizacao;
        int sinalDbm = Integer.MIN_VALUE, notificacoes = -1, toque = -1;
    }

    private static Estado estadoCache;
    private static long estadoCacheEm;
    static synchronized Estado estadoReal(Context c) {
        // cache de 2s: animacao nao fica chamando o sistema toda hora
        if (estadoCache != null
                && System.currentTimeMillis() - estadoCacheEm < 2000) {
            return estadoCache;
        }
        Estado e = new Estado();
        try {
            WifiManager wm = (WifiManager) c.getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            e.wifi = wm != null && wm.isWifiEnabled();
        } catch (Exception ignorado) { }
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    c.getSystemService(Context.CONNECTIVITY_SERVICE);
            Network rede = cm != null ? cm.getActiveNetwork() : null;
            NetworkCapabilities nc = rede != null
                    ? cm.getNetworkCapabilities(rede) : null;
            if (nc != null) {
                e.wifiConectado = nc.hasTransport(
                        NetworkCapabilities.TRANSPORT_WIFI);
                e.dados = nc.hasTransport(
                        NetworkCapabilities.TRANSPORT_CELLULAR);
                if (android.os.Build.VERSION.SDK_INT >= 29) {
                    e.sinalDbm = nc.getSignalStrength();
                }
            }
        } catch (Exception ignorado) { }
        try {
            BluetoothManager bm = (BluetoothManager)
                    c.getSystemService(Context.BLUETOOTH_SERVICE);
            BluetoothAdapter ad = bm != null ? bm.getAdapter() : null;
            e.bluetooth = ad != null && ad.isEnabled();
        } catch (Exception ignorado) { }
        try {
            AlarmManager am = (AlarmManager)
                    c.getSystemService(Context.ALARM_SERVICE);
            e.alarme = am != null && am.getNextAlarmClock() != null;
        } catch (Exception ignorado) { }
        try {
            e.aviao = Settings.Global.getInt(c.getContentResolver(),
                    Settings.Global.AIRPLANE_MODE_ON, 0) == 1;
        } catch (Exception ignorado) { }
        try {
            LocationManager lm = (LocationManager)
                    c.getSystemService(Context.LOCATION_SERVICE);
            e.localizacao = lm != null && (lm.isProviderEnabled(
                    LocationManager.GPS_PROVIDER)
                    || lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER));
        } catch (Exception ignorado) { }
        try {
            AudioManager audio = (AudioManager)
                    c.getSystemService(Context.AUDIO_SERVICE);
            if (audio != null) e.toque = audio.getRingerMode();
        } catch (Exception ignorado) { }
        e.notificacoes = KaiNotificacoesService.quantidadeAtivas();
        estadoCache = e;
        estadoCacheEm = System.currentTimeMillis();
        return e;
    }

    /** Barra desenhada por codigo, animada em tempo real. */
    static final class BarraView extends View {
        private final Paint tinta = new Paint(Paint.ANTI_ALIAS_FLAG);
        private long inicio = System.currentTimeMillis();
        // grafico animado da bateria: amostras reais da % ao longo
        // do tempo (uma a cada ~2s, ultimas 40), desenhadas ao vivo.
        BarraView(Context c) { super(c); }
        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (getVisibility() == VISIBLE) AGENDA.postDelayed(ticRun, 160);
        }
        @Override protected void onVisibilityChanged(View v, int vis) {
            super.onVisibilityChanged(v, vis);
            if (vis == VISIBLE) { AGENDA.removeCallbacks(ticRun); tic(); }
        }
        private final Runnable ticRun = this::tic;
        private void tic() {
            if (getVisibility() == VISIBLE) invalidate();
            if (isAttachedToWindow()) if (getVisibility() == VISIBLE) AGENDA.postDelayed(ticRun, 160);
        }
        @Override protected void onDraw(Canvas cv) {
            Context c = getContext();
            float w = getWidth(), h = getHeight();
            float t = (System.currentTimeMillis() - inicio) / 1000f;
            // fundo holograma translucido
            tinta.setStyle(Paint.Style.FILL);
            tinta.setColor(Color.parseColor("#FF050B14")); // v51 100% opaco
            cv.drawRect(0, 0, w, h, tinta);
            // neon correndo na base
            float fase = (t * 0.35f) % 1f;
            for (int i = 0; i < 3; i++) {
                float x = ((fase + i / 3f) % 1f) * w;
                tinta.setColor(i == 1 ? Ui.ROXO : Ui.CIANO);
                tinta.setAlpha(220);
                cv.drawRect(x, h - Ui.dp(c, 2), x + w * 0.22f, h, tinta);
            }
            tinta.setAlpha(255);
            // hora a esquerda (posicao propria)
            tinta.setColor(Color.WHITE);
            tinta.setShadowLayer(Ui.dp(c, 6), 0, 0, Ui.CIANO);
            tinta.setTextSize(Ui.dp(c, 14));
            tinta.setFakeBoldText(true);
            String hora = new SimpleDateFormat("HH:mm", Locale.ROOT).format(new Date());
            cv.drawText(hora, Ui.dp(c, 12), h * 0.68f, tinta);
            tinta.setFakeBoldText(false);
            tinta.setColor(Ui.CIANO);
            tinta.setTextSize(Ui.dp(c, 10));
            tinta.setTextSize(Ui.dp(c, 15));
            tinta.setFakeBoldText(true);
            cv.drawText("K\u26A1", Ui.dp(c, 12) + tinta.measureText(hora) + Ui.dp(c, 20),
                    h * 0.70f, tinta);
            tinta.setFakeBoldText(false);
            tinta.clearShadowLayer();
            // icones REAIS animados, so do que esta ligado de verdade,
            // neon forte com brilho (glow), nunca apagado.
            Estado est = estadoReal(c);
            float pulso = 0.82f + 0.18f * (float) Math.sin(t * 5);
            float ix = w / 2 - Ui.dp(c, 86);
            float iy = h * 0.52f;
            float passo = Ui.dp(c, 24);
            tinta.setShadowLayer(Ui.dp(c, 6), 0, 0, Ui.CIANO);
            if (est.aviao) {
                tinta.setColor(Color.parseColor("#FFD740"));
                tinta.setTextSize(Ui.dp(c, 14) * pulso);
                cv.drawText("\u2708", ix, h * 0.7f, tinta); ix += passo;
            }
            if (est.wifi) {
                // arcos do Wi-Fi acendendo em sequencia
                tinta.setStyle(Paint.Style.STROKE);
                tinta.setStrokeWidth(Ui.dp(c, 2));
                for (int a = 0; a < 3; a++) {
                    float r = Ui.dp(c, 4 + a * 4);
                    boolean aceso = est.wifiConectado
                            && ((int) (t * 3) % 3) >= a;
                    tinta.setColor(aceso ? Ui.CIANO
                            : Color.parseColor("#B388FF"));
                    cv.drawArc(new RectF(ix - r, iy - r, ix + r, iy + r),
                            225, 90, false, tinta);
                }
                tinta.setStyle(Paint.Style.FILL);
                tinta.setColor(Ui.CIANO);
                cv.drawCircle(ix, iy + Ui.dp(c, 5), Ui.dp(c, 1.8f), tinta);
                ix += passo;
            }
            if (est.dados) {
                // barrinhas de sinal/dados moveis subindo animadas
                int barras = est.sinalDbm == Integer.MIN_VALUE ? 3
                        : est.sinalDbm > -75 ? 4 : est.sinalDbm > -90 ? 3
                        : est.sinalDbm > -105 ? 2 : 1;
                for (int b = 0; b < 4; b++) {
                    float bh2 = Ui.dp(c, 4 + b * 3)
                            * (0.85f + 0.15f * (float) Math.sin(t * 6 + b));
                    tinta.setColor(b < barras ? Color.parseColor("#69F0AE")
                            : Color.parseColor("#335577"));
                    cv.drawRect(ix + b * Ui.dp(c, 4), iy + Ui.dp(c, 8) - bh2,
                            ix + b * Ui.dp(c, 4) + Ui.dp(c, 3),
                            iy + Ui.dp(c, 8), tinta);
                }
                ix += passo + Ui.dp(c, 4);
            }
            if (est.bluetooth) {
                tinta.setColor(Color.parseColor("#40C4FF"));
                tinta.setTextSize(Ui.dp(c, 15) * pulso);
                tinta.setFakeBoldText(true);
                cv.drawText("\u16D2", ix, h * 0.72f, tinta);
                tinta.setFakeBoldText(false);
                ix += passo;
            }
            if (est.alarme) {
                tinta.setColor(Color.parseColor("#FFD740"));
                tinta.setTextSize(Ui.dp(c, 13) * pulso);
                cv.drawText("\u23F0", ix, h * 0.72f, tinta);
                ix += passo;
            }
            if (est.notificacoes > 0) {
                tinta.setColor(Color.parseColor("#FFD740")); // sininho amarelo unico
                tinta.setTextSize(Ui.dp(c, 13) * pulso);
                cv.drawText("\uD83D\uDD14", ix, h * 0.72f, tinta);
                tinta.setColor(Color.parseColor("#FF5252"));
                cv.drawCircle(ix + Ui.dp(c, 13), iy - Ui.dp(c, 4),
                        Ui.dp(c, 7), tinta);
                tinta.setColor(Color.WHITE);
                tinta.setTextSize(Ui.dp(c, 9));
                tinta.setFakeBoldText(true);
                String n = est.notificacoes > 9 ? "9+" : "" + est.notificacoes;
                cv.drawText(n, ix + Ui.dp(c, 13)
                        - tinta.measureText(n) / 2, iy - Ui.dp(c, 1), tinta);
                tinta.setFakeBoldText(false);
                ix += passo + Ui.dp(c, 6);
            }
            if (est.toque == AudioManager.RINGER_MODE_SILENT
                    || est.toque == AudioManager.RINGER_MODE_VIBRATE) {
                tinta.setColor(Color.parseColor("#B388FF"));
                tinta.setTextSize(Ui.dp(c, 13) * pulso);
                cv.drawText(est.toque == AudioManager.RINGER_MODE_SILENT
                        ? "\uD83D\uDD07" : "\uD83D\uDCF3", ix, h * 0.72f, tinta);
                ix += passo;
            }
            if (est.localizacao) {
                tinta.setColor(Color.parseColor("#69F0AE"));
                tinta.setTextSize(Ui.dp(c, 13) * pulso);
                cv.drawText("\uD83D\uDCCD", ix, h * 0.72f, tinta);
                ix += passo;
            }
            tinta.clearShadowLayer();
            tinta.setAlpha(255);
            // corvo voando de um lado ao outro
            float cx = ((t * 0.06f) % 1.2f - 0.1f) * w;
            float cy = h * 0.42f + (float) Math.sin(t * 6) * Ui.dp(c, 2);
            float asa = (float) Math.sin(t * 14) * Ui.dp(c, 5);
            tinta.setColor(Color.parseColor("#0A1428"));
            tinta.setStyle(Paint.Style.FILL);
            Path corpo = new Path();
            corpo.moveTo(cx - Ui.dp(c, 11), cy - asa);
            corpo.lineTo(cx, cy);
            corpo.lineTo(cx + Ui.dp(c, 11), cy - asa);
            corpo.lineTo(cx + Ui.dp(c, 4), cy + Ui.dp(c, 4));
            corpo.lineTo(cx - Ui.dp(c, 4), cy + Ui.dp(c, 4));
            corpo.close();
            cv.drawPath(corpo, tinta);
            tinta.setStyle(Paint.Style.STROKE);
            tinta.setStrokeWidth(Ui.dp(c, 1));
            tinta.setColor(Ui.CIANO);
            cv.drawPath(corpo, tinta);
            tinta.setStyle(Paint.Style.FILL);
            tinta.setColor(Ui.CIANO);
            cv.drawCircle(cx + Ui.dp(c, 3), cy - Ui.dp(c, 1), Ui.dp(c, 1.4f), tinta);
            // v54 sem duplicar: bateria SO raio + porcentagem
            int[] bat = bateria(c);
            int cor = bat[0] <= 20 ? Color.parseColor("#FF5252")
                    : bat[1] == 1 ? Color.parseColor("#69F0AE") : Ui.CIANO;
            tinta.setStyle(Paint.Style.FILL);
            tinta.setColor(Color.WHITE);
            tinta.setShadowLayer(Ui.dp(c, 6), 0, 0, cor);
            tinta.setTextSize(Ui.dp(c, 14));
            tinta.setFakeBoldText(true);
            String pct = "\u26A1" + (bat[0] < 0 ? "--%" : bat[0] + "%");
            cv.drawText(pct, w - Ui.dp(c, 12) - tinta.measureText(pct),
                    h * 0.7f, tinta);
            tinta.clearShadowLayer();
            tinta.setFakeBoldText(false);
            // v51: evolucao em tempo real DENTRO da mesma barra unica
            // (sem faixa separada um em cima do outro) + setinha do
            // painel desenhada na barra (sem janela/seta separada).
            float base = h - Ui.dp(c, 4);
            tinta.setColor(Ui.CIANO);
            tinta.setTextSize(Ui.dp(c, 10));
            tinta.setFakeBoldText(true);
            cv.drawText(painelAberto() ? "\u25B2" : "\u25BC",
                    w / 2 - Ui.dp(c, 5), base, tinta);
            tinta.setFakeBoldText(false);
            tinta.setColor(Color.parseColor("#B9F6FF"));
            tinta.setTextSize(Ui.dp(c, 9.5f));
            String ev = NativoPermanente.textoEvolucao(c);
            float largEv = w - Ui.dp(c, 90);
            while (ev.length() > 8 && tinta.measureText(ev) > largEv) {
                ev = ev.substring(0, ev.length() - 1);
            }
            cv.drawText(ev, Ui.dp(c, 12), base, tinta);
        }
    }

    /** Painel de energia grande animado (octaedro de energia + arco). */
    static final class EnergiaView extends View {
        private final Paint tinta = new Paint(Paint.ANTI_ALIAS_FLAG);
        private long inicio = System.currentTimeMillis();
        EnergiaView(Context c) { super(c); }
        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (getVisibility() == VISIBLE) AGENDA.postDelayed(ticRun, 130);
        }
        @Override protected void onVisibilityChanged(View v, int vis) {
            super.onVisibilityChanged(v, vis);
            if (vis == VISIBLE) { AGENDA.removeCallbacks(ticRun); tic(); }
        }
        private final Runnable ticRun = this::tic;
        private void tic() {
            if (getVisibility() == VISIBLE) invalidate();
            if (isAttachedToWindow()) if (getVisibility() == VISIBLE) AGENDA.postDelayed(ticRun, 130);
        }
        @Override protected void onDraw(Canvas cv) {
            Context c = getContext();
            float w = getWidth(), h = getHeight();
            float t = (System.currentTimeMillis() - inicio) / 1000f;
            int[] bat = bateria(c);
            // v54: bateria so raio + porcentagem, nada duplicado
            tinta.setStyle(Paint.Style.FILL);
            tinta.setColor(Ui.CIANO);
            tinta.setTextSize(Ui.dp(c, 12));
            String tit = "ENERGIA KORVIL";
            cv.drawText(tit, (w - tinta.measureText(tit)) / 2, h * 0.30f, tinta);
            int cor = bat[0] <= 20 ? Color.parseColor("#FF5252")
                    : bat[1] == 1 ? Color.parseColor("#69F0AE") : Ui.CIANO;
            tinta.setColor(Color.WHITE);
            tinta.setShadowLayer(Ui.dp(c, 10), 0, 0, cor);
            tinta.setFakeBoldText(true);
            tinta.setTextSize(Ui.dp(c, 40) * (0.97f + 0.03f * (float) Math.sin(t * 4)));
            String pct = "\u26A1" + (bat[0] < 0 ? "--%" : bat[0] + "%");
            cv.drawText(pct, (w - tinta.measureText(pct)) / 2, h * 0.68f, tinta);
            tinta.clearShadowLayer();
            tinta.setFakeBoldText(false);
        }
    }

    /** Octaedro 3D simples projetado, girando (widgets e energia). */
    static void desenharOctaedro(Canvas cv, float cx, float cy, float r,
                                 float angulo, float frac) {
        Paint tinta = new Paint(Paint.ANTI_ALIAS_FLAG);
        // vertices: topo, baixo, 4 do meio girando
        float[][] v = new float[6][2];
        v[0] = new float[]{cx, cy - r};
        v[1] = new float[]{cx, cy + r};
        for (int i = 0; i < 4; i++) {
            double a = angulo + i * Math.PI / 2;
            v[2 + i] = new float[]{cx + (float) Math.cos(a) * r,
                    cy + (float) Math.sin(a) * r * 0.34f};
        }
        int[][] arestas = {{0,2},{0,3},{0,4},{0,5},{1,2},{1,3},{1,4},{1,5},
                {2,3},{3,4},{4,5},{5,2}};
        // faces translucidas
        int[][] faces = {{0,2,3},{0,3,4},{0,4,5},{0,5,2},
                {1,3,2},{1,4,3},{1,5,4},{1,2,5}};
        tinta.setStyle(Paint.Style.FILL);
        for (int i = 0; i < faces.length; i++) {
            Path p = new Path();
            p.moveTo(v[faces[i][0]][0], v[faces[i][0]][1]);
            p.lineTo(v[faces[i][1]][0], v[faces[i][1]][1]);
            p.lineTo(v[faces[i][2]][0], v[faces[i][2]][1]);
            p.close();
            tinta.setColor(i % 2 == 0 ? Ui.CIANO : Ui.ROXO);
            tinta.setAlpha(46 + (int) (70 * frac));
            cv.drawPath(p, tinta);
        }
        tinta.setStyle(Paint.Style.STROKE);
        tinta.setStrokeWidth(Math.max(1.5f, r * 0.035f));
        tinta.setColor(Ui.CIANO);
        tinta.setAlpha(235);
        for (int[] e : arestas) {
            cv.drawLine(v[e[0]][0], v[e[0]][1], v[e[1]][0], v[e[1]][1], tinta);
        }
        tinta.setStyle(Paint.Style.FILL);
        tinta.setColor(Color.WHITE);
        cv.drawCircle(cx, cy, Math.max(2f, r * 0.07f), tinta);
    }

    /** v53: fileira de octaedros turquesa/ciano girando (simbolos). */
    static final class OctaedroMini extends View {
        private long inicio = System.currentTimeMillis();
        OctaedroMini(Context c) { super(c); }
        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow(); if (getVisibility() == VISIBLE) AGENDA.postDelayed(ticRun, 140);
        }
        @Override protected void onVisibilityChanged(View v, int vis) {
            super.onVisibilityChanged(v, vis);
            if (vis == VISIBLE) { AGENDA.removeCallbacks(ticRun); tic(); }
        }
        private final Runnable ticRun = this::tic;
        private void tic() {
            if (getVisibility() == VISIBLE) invalidate();
            if (isAttachedToWindow()) if (getVisibility() == VISIBLE) AGENDA.postDelayed(ticRun, 140);
        }
        @Override protected void onDraw(Canvas cv) {
            float t = (System.currentTimeMillis() - inicio) / 1000f;
            int n = 5;
            for (int i = 0; i < n; i++) {
                float cx = getWidth() * (i + 0.5f) / n;
                desenharOctaedro(cv, cx, getHeight() / 2f,
                        getHeight() * 0.42f, t * 1.6f + i, 0.8f);
            }
        }
    }

    // ---------- 2) painel holograma (puxar de cima) ----------
    static boolean painelAberto() { return painelAberto != null; }

    /** v45: alterna. Ja aberto = fecha/sobe (2o clique na setinha de
     *  cima ou no botao); fechado = abre. Antes reabria por cima e
     *  cobria a setinha, travando o usuario no painel. */
    static synchronized void abrirPainel(Context ctx) {
        final Context c = ctx.getApplicationContext();
        AGENDA.post(() -> {
            if (!NativoPermanente.ligada(c)) {
                Toast.makeText(c, "Funcao nativa KORVIL desligada. Liga em "
                        + "Configuracoes do K-A.I > Funcao nativa KORVIL.",
                        Toast.LENGTH_LONG).show();
                return;
            }
            if (painelAberto != null) fecharPainel(c);
            else montarPainel(c);
        });
    }

    static synchronized void fecharPainel(Context ctx) {
        final Context c = ctx.getApplicationContext();
        if (painelAberto != null) {
            final View v = painelAberto;
            painelAberto = null;
            WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
            // v48: painel sobe deslizando (animacao real) antes de remover
            v.animate().translationY(-Math.max(v.getHeight(), 1)).alpha(0f)
                    .setDuration(240)
                    .withEndAction(() -> {
                        try { wm.removeView(v); } catch (Exception ignorado) { }
                    }).start();
        }
        BordasNeon.painelFechado();
    }

    private static TextView titulo(Context c, String texto, int cor, float tam) {
        TextView t = new TextView(c);
        t.setText(texto);
        t.setTextColor(cor);
        t.setTextSize(tam);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        t.setPadding(0, Ui.dp(c, 10), 0, Ui.dp(c, 4));
        return t;
    }

    /** Caixinha neon do painel: fundo holograma + borda forte da
     *  cor da secao, cantos arredondados (novo design v44). */
    private static LinearLayout caixinha(Context c, int corBorda) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Ui.dp(c, 12), Ui.dp(c, 6), Ui.dp(c, 12), Ui.dp(c, 10));
        GradientDrawable g = new GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                new int[]{Color.parseColor("#003B4D"),
                        Color.parseColor("#001A33")});
        g.setCornerRadius(Ui.dp(c, 14));
        g.setStroke(Ui.dp(c, 2), Color.parseColor("#00E5FF")); // v53 turquesa/ciano
        box.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, Ui.dp(c, 6), 0, Ui.dp(c, 6));
        box.setLayoutParams(lp);
        OctaedroMini mini = new OctaedroMini(c); // v53 simbolo animado
        mini.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(c, 34)));
        box.addView(mini);
        return box;
    }

    /** Chip do estado real: aceso neon se ligado, apagado se nao. */
    private static TextView chip(Context c, String texto, boolean ligado,
                                 int cor) {
        TextView t = new TextView(c);
        t.setText((ligado ? "\u25CF " : "\u25CB ") + texto);
        t.setTextColor(ligado ? Color.WHITE : Color.parseColor("#7A8AA0"));
        t.setTextSize(11); t.setSingleLine(true);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        t.setPadding(Ui.dp(c, 10), Ui.dp(c, 5), Ui.dp(c, 10), Ui.dp(c, 5));
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(Ui.dp(c, 999));
        g.setColor(ligado ? Color.parseColor("#0A2A3F")
                : Color.parseColor("#0A0F1A"));
        g.setStroke(Ui.dp(c, ligado ? 2 : 1),
                ligado ? cor : Color.parseColor("#334155"));
        t.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Ui.dp(c, 3), Ui.dp(c, 3), Ui.dp(c, 3), Ui.dp(c, 3));
        t.setLayoutParams(lp);
        return t;
    }

    private static void montarPainel(Context c) {
        fecharPainel(c);
        WindowManager wm = (WindowManager) c.getSystemService(Context.WINDOW_SERVICE);
        Point tela = new Point();
        wm.getDefaultDisplay().getRealSize(tela);

        // v45: raiz segura (Voltar/fora/arrastar p/ cima/30s fecham)
        JanelaMenu raiz = new JanelaMenu(c);
        raiz.setBackgroundColor(Color.parseColor("#FF050B14")); // v51 opaco
        raiz.configurar(() -> fecharPainel(c), 0, -1, Ui.dp(c, 140));
        raiz.setOnClickListener(v -> fecharPainel(c));

        LinearLayout caixa = new LinearLayout(c);
        caixa.setOrientation(LinearLayout.VERTICAL);
        caixa.setPadding(Ui.dp(c, 16), Ui.dp(c, 12), Ui.dp(c, 16), Ui.dp(c, 12));
        caixa.setBackground(Ui.painel(c));
        caixa.setOnClickListener(v -> { }); // nao fecha tocando dentro
        // arrastar para cima a partir do topo fecha (JanelaMenu)

        // titulo em posicao propria: KORVIL esquerda, hora direita
        LinearLayout topo = new LinearLayout(c);
        topo.setOrientation(LinearLayout.HORIZONTAL);
        TextView nome = titulo(c, "\u2B22 KORVIL", Ui.CIANO, 17);
        nome.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        topo.addView(nome);
        TextView hora = titulo(c, new SimpleDateFormat("HH:mm", Locale.ROOT)
                .format(new Date()), Color.WHITE, 17);
        topo.addView(hora);
        Button fecharTopo = Ui.botao(c, "\u2715");
        fecharTopo.setOnClickListener(v -> fecharPainel(c));
        topo.addView(fecharTopo);
        caixa.addView(topo);

        // v52: interruptor visivel da funcao nativa dentro do painel
        Switch chaveNativa = new Switch(c);
        chaveNativa.setText("Fun\u00E7\u00E3o nativa KORVIL"); chaveNativa.setSingleLine(false);
        chaveNativa.setTextColor(Color.WHITE);
        chaveNativa.setTextSize(15);
        chaveNativa.setChecked(NativoPermanente.ligada(c));
        chaveNativa.setOnCheckedChangeListener((v, ligado) -> {
            NativoPermanente.definir(c, ligado);
            Toast.makeText(c, ligado
                    ? "Funcao nativa KORVIL LIGADA"
                    : "Funcao nativa KORVIL DESLIGADA: nativo de volta",
                    Toast.LENGTH_SHORT).show();
        });
        caixa.addView(chaveNativa);
        if (KaiAcessibilidadeService.instancia == null) {
            Button liberarAcess = Ui.botao(c,
                    "Falta acessibilidade: liberar agora");
            liberarAcess.setOnClickListener(v -> {
                fecharPainel(c);
                abrirConfig(c, Settings.ACTION_ACCESSIBILITY_SETTINGS);
            });
            caixa.addView(liberarAcess);
        }

        EnergiaView energia = new EnergiaView(c);
        energia.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(c, 150)));
        caixa.addView(energia);

        // estado real agora, em chips neon (so acende o que esta ligado)
        Estado est = estadoReal(c);
        LinearLayout chips1 = new LinearLayout(c);
        chips1.setOrientation(LinearLayout.HORIZONTAL);
        chips1.addView(chip(c, "Wi-Fi", est.wifi, Ui.CIANO));
        chips1.addView(chip(c, "Dados", est.dados,
                Color.parseColor("#69F0AE")));
        chips1.addView(chip(c, "Bluetooth", est.bluetooth,
                Color.parseColor("#40C4FF")));
        chips1.addView(chip(c, "Alarme", est.alarme,
                Color.parseColor("#FFD740")));
        caixa.addView(chips1);
        LinearLayout chips2 = new LinearLayout(c);
        chips2.setOrientation(LinearLayout.HORIZONTAL);
        chips2.addView(chip(c, "Notif."
                + (est.notificacoes > 0 ? " " + est.notificacoes : ""),
                est.notificacoes > 0, Ui.CIANO));
        chips2.addView(chip(c, "Local", est.localizacao,
                Color.parseColor("#69F0AE")));
        chips2.addView(chip(c, "Avi\u00E3o", est.aviao,
                Color.parseColor("#FFD740")));
        caixa.addView(chips2);

        LinearLayout boxControles = caixinha(c, Ui.CIANO);
        boxControles.addView(titulo(c, "\u2B22 CONTROLES", Ui.CIANO, 13));
        GridLayout grade = new GridLayout(c);
        grade.setColumnCount(3);
        boxControles.addView(grade);
        caixa.addView(boxControles);
        adicionarBotaoEstado(c, grade, "Wi-Fi", est.wifi, () -> {
            fecharPainel(c);
            try {
                Intent i = new Intent(Settings.Panel.ACTION_WIFI);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(i);
            } catch (Exception e) { abrirConfig(c, Settings.ACTION_WIFI_SETTINGS); }
        });
        adicionarBotaoEstado(c, grade, "Bluetooth", est.bluetooth, () -> {
            fecharPainel(c);
            BluetoothManager bm = (BluetoothManager) c.getSystemService(Context.BLUETOOTH_SERVICE);
            BluetoothAdapter ad = bm != null ? bm.getAdapter() : null;
            if (ad != null && !ad.isEnabled()) {
                try {
                    Intent i = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    c.startActivity(i);
                    return;
                } catch (Exception ignorado) { }
            }
            abrirConfig(c, Settings.ACTION_BLUETOOTH_SETTINGS);
        });
        adicionarBotao(c, grade, "Lanterna", () -> {
            flashLigado = !flashLigado;
            if (!ComandosKai.flash(c, flashLigado)) {
                Toast.makeText(c, "N\u00E3o consegui mexer na lanterna agora.",
                        Toast.LENGTH_SHORT).show();
            }
        });
        adicionarBotao(c, grade, "Kai", () -> {
            fecharPainel(c);
            Intent i = new Intent(c, OverlayService.class);
            i.setAction(OverlayService.ACAO_ASSISTENTE);
            try { c.startForegroundService(i); } catch (Exception e) { c.startService(i); }
        });
        adicionarBotao(c, grade, "Evolu\u00E7\u00F5es", () -> {
            fecharPainel(c);
            abrirAtividade(c, EvolucoesActivity.class);
        });
        adicionarBotao(c, grade, "Ajustes", () -> {
            fecharPainel(c);
            abrirAtividade(c, PermissoesActivity.class);
        });

        // brilho e volume reais (quando permitido), em caixinha
        LinearLayout boxTela = caixinha(c, Ui.CIANO);
        caixa.addView(boxTela);
        boxTela.addView(titulo(c, "\u2B22 BRILHO", Ui.CIANO, 12));
        SeekBar brilho = new SeekBar(c);
        brilho.setMax(255);
        try {
            brilho.setProgress(Settings.System.getInt(c.getContentResolver(),
                    Settings.System.SCREEN_BRIGHTNESS, 128));
        } catch (Exception ignorado) { brilho.setProgress(128); }
        brilho.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean usuario) {
                if (!usuario) return;
                if (Settings.System.canWrite(c)) {
                    try {
                        Settings.System.putInt(c.getContentResolver(),
                                Settings.System.SCREEN_BRIGHTNESS_MODE,
                                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                        Settings.System.putInt(c.getContentResolver(),
                                Settings.System.SCREEN_BRIGHTNESS, Math.max(10, p));
                    } catch (Exception ignorado) { }
                }
            }
            @Override public void onStartTrackingTouch(SeekBar s) {
                if (!Settings.System.canWrite(c)) {
                    Toast.makeText(c, "Libera \"modificar configura\u00E7\u00F5es do sistema\" "
                            + "para o brilho funcionar direto.", Toast.LENGTH_LONG).show();
                    try {
                        Intent i = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                                android.net.Uri.parse("package:" + c.getPackageName()));
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        c.startActivity(i);
                    } catch (Exception ignorado) { }
                }
            }
            @Override public void onStopTrackingTouch(SeekBar s) { }
        });
        boxTela.addView(brilho);

        boxTela.addView(titulo(c, "\u2B22 VOLUME", Ui.CIANO, 12));
        AudioManager audio = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        SeekBar volume = new SeekBar(c);
        if (audio != null) {
            volume.setMax(audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));
            volume.setProgress(audio.getStreamVolume(AudioManager.STREAM_MUSIC));
            volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar s, int p, boolean usuario) {
                    if (usuario) audio.setStreamVolume(AudioManager.STREAM_MUSIC, p, 0);
                }
                @Override public void onStartTrackingTouch(SeekBar s) { }
                @Override public void onStopTrackingTouch(SeekBar s) { }
            });
        }
        boxTela.addView(volume);

        LinearLayout boxNotif = caixinha(c, Ui.CIANO);
        caixa.addView(boxNotif);
        boxNotif.addView(titulo(c, "\u2B22 NOTIFICA\u00C7\u00D5ES", Ui.CIANO, 13));
        TextView notif = new TextView(c);
        notif.setText(KaiNotificacoesService.resumoAtual());
        notif.setTextColor(Color.WHITE);
        notif.setTextSize(13);
        boxNotif.addView(notif);

        LinearLayout boxWhats = caixinha(c, Ui.CIANO);
        caixa.addView(boxWhats);
        boxWhats.addView(titulo(c, "\u2B22 WHATSAPP / TELA", Ui.CIANO, 13));
        GridLayout grade2 = new GridLayout(c);
        grade2.setColumnCount(3);
        boxWhats.addView(grade2);
        adicionarBotao(c, grade2, "Agendar", () -> {
            fecharPainel(c);
            abrirAtividade(c, AgendarActivity.class);
        });
        adicionarBotao(c, grade2, "Voz", () -> {
            fecharPainel(c);
            comandoKai(c, "responder no whatsapp por voz");
        });
        adicionarBotao(c, grade2, "Resumir", () -> {
            fecharPainel(c);
            comandoKai(c, "resume a conversa da tela: "
                    + KaiAcessibilidadeService.textoDaTela());
        });
        adicionarBotao(c, grade2, "Print", () -> {
            fecharPainel(c);
            acessivel(c, AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT);
        });
        adicionarBotao(c, grade2, "Fechar \u25B2", () -> fecharPainel(c));

        ScrollView rolagem = new ScrollView(c);
        rolagem.addView(caixa);
        android.widget.FrameLayout.LayoutParams lp =
                new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT);
        lp.setMargins(0, 0, 0, 0); // v51 sem margem: cobre o nativo
        raiz.addView(rolagem, lp);

        // v45: NUNCA tela cheia. Faixa de cima (setinha) e faixa de
        // baixo (gesto home + setinha) ficam livres e clicaveis;
        // tocar fora / Voltar / arrastar p/ cima / 30s fecham.
        // v51: painel substitui o nativo desde o topo (y=0), opaco;
        // so a faixa do gesto home embaixo fica livre p/ sair.
        int faixaTopo = 0;
        int faixaBaixo = Ui.dp(c, 56); // V94 gesto livre
        int alturaPainel = tela.y - faixaBaixo;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                tela.x, alturaPainel, tipoJanela(),
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.OPAQUE);
        p.gravity = Gravity.TOP | Gravity.START;
        p.x = 0;
        p.y = faixaTopo;
        painelAberto = raiz;
        try { wm.addView(raiz, p); raiz.requestFocus(); BordasNeon.painelAbertoAgora(); } catch (Exception e) {
            Toast.makeText(c, "Permita exibir sobre outros apps para o painel holograma.",
                    Toast.LENGTH_LONG).show();
            painelAberto = null;
            BordasNeon.painelFechado();
        }
    }

    private interface Acao { void rodar(); }

    /** Botao que mostra o estado real: ligado = neon forte aceso. */
    private static void adicionarBotaoEstado(Context c, GridLayout grade,
                                             String nome, boolean ligado,
                                             Acao acao) {
        Button b = Ui.botao(c, (ligado ? "\u25CF " : "\u25CB ") + nome);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(Ui.dp(c, 12));
        g.setColor(ligado ? Color.parseColor("#063A4D")
                : Color.parseColor("#14082E"));
        g.setStroke(Ui.dp(c, ligado ? 2.5f : 1),
                ligado ? Ui.CIANO : Ui.ROXO);
        b.setBackground(g);
        b.setTextColor(ligado ? Color.WHITE
                : Color.parseColor("#B9C6D8"));
        b.setOnClickListener(v -> acao.rodar());
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = 0;
        lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        lp.setMargins(Ui.dp(c, 4), Ui.dp(c, 4), Ui.dp(c, 4), Ui.dp(c, 4));
        grade.addView(b, lp);
    }

    private static void adicionarBotao(Context c, GridLayout grade,
                                       String nome, Acao acao) {
        Button b = Ui.botao(c, nome);
        b.setOnClickListener(v -> acao.rodar());
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
        lp.width = 0;
        lp.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        lp.setMargins(Ui.dp(c, 4), Ui.dp(c, 4), Ui.dp(c, 4), Ui.dp(c, 4));
        grade.addView(b, lp);
    }

    private static void abrirConfig(Context c, String acao) {
        try {
            Intent i = new Intent(acao);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
        } catch (Exception ignorado) { }
    }

    private static void abrirAtividade(Context c, Class<?> classe) {
        Intent i = new Intent(c, classe);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(i);
    }

    private static void acessivel(Context c, int acaoGlobal) {
        KaiAcessibilidadeService s = KaiAcessibilidadeService.instancia;
        if (s == null) {
            Toast.makeText(c, "Libera a acessibilidade do K-A.I nas permiss\u00F5es.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        s.acaoGlobal(acaoGlobal);
    }

    private static void comandoKai(Context c, String comando) {
        OverlayService servico = OverlayService.instancia;
        if (servico != null) {
            servico.executarComandoPublico(comando);
        } else {
            Intent i = new Intent(c, OverlayService.class);
            i.setAction(OverlayService.ACAO_ASSISTENTE);
            try { c.startForegroundService(i); } catch (Exception e) { c.startService(i); }
        }
    }

    static boolean wifiLigado(Context c) {
        try {
            WifiManager wm = (WifiManager) c.getApplicationContext()
                    .getSystemService(Context.WIFI_SERVICE);
            return wm != null && wm.isWifiEnabled();
        } catch (Exception e) { return false; }
    }
}
