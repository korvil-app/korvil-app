package br.com.korvil.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.os.Build;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/**
 * A bolinha do Kai e o painelzinho dele, por cima de qualquer app
 * (TYPE_APPLICATION_OVERLAY, com a permissão "exibir sobre outros apps").
 *
 * - Bolinha redonda boiando: arrasta para qualquer lugar; tocar abre o painelzinho.
 * - Painelzinho: "Kai" abre a página original do Kai dentro do app,
 *   "KORVIL" volta à Central dentro do app, "—" minimiza de volta para a
 *   bolinha e "✕" fecha a bolinha. Arrastável, gruda no canto mais perto.
 * Nada da Central nem das IAs é alterado: é uma camada adicionada por fora.
 */
public class OverlayService extends Service {
    static final String ACAO_BOLHA = "br.com.korvil.app.BOLHA";
    static volatile boolean rodando;

    private WindowManager wm;
    private View janelaAtual;
    private WindowManager.LayoutParams params;

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        virarForeground();
        rodando = true;
    }

    private void virarForeground() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel(
                    "kai", "Kai flutuante", NotificationManager.IMPORTANCE_LOW));
        }
        PendingIntent abrir = PendingIntent.getActivity(this, 0,
                new Intent(this, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n = new Notification.Builder(this, "kai")
                .setContentTitle("KORVIL")
                .setContentText("Bolinha do Kai ligada. Toque para abrir o KORVIL.")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentIntent(abrir)
                .setOngoing(true)
                .build();
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(1, n);
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this,
                    "Permita \"exibir sobre outros apps\" para a bolinha do Kai flutuar.",
                    Toast.LENGTH_LONG).show();
            stopSelf();
            return START_NOT_STICKY;
        }
        mostrarBolha();
        return START_NOT_STICKY;
    }

    // ---------- janela ----------
    private WindowManager.LayoutParams novosParams(int w, int h) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(
                w, h,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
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

    /** Arrastar para qualquer direção. Ao soltar: gruda no canto (painel) ou na borda (bolinha). */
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

    // ---------- bolinha do Kai ----------
    private void mostrarBolha() {
        TextView bolha = Ui.bolhaKai(this);
        int tam = Ui.dp(this, 58);
        WindowManager.LayoutParams p = novosParams(tam, tam);
        Point t = tela();
        p.x = t.x - tam - Ui.dp(this, 12);          // canto inferior direito
        p.y = t.y - tam - Ui.dp(this, 140);
        trocarJanela(bolha, p);
        tornarArrastavel(bolha, false, this::mostrarPainel);
    }

    // ---------- painelzinho do Kai ----------
    private void mostrarPainel() {
        Point t = tela();
        int largura = Math.min(Ui.dp(this, 300), t.x - Ui.dp(this, 24));

        LinearLayout caixa = new LinearLayout(this);
        caixa.setOrientation(LinearLayout.VERTICAL);
        caixa.setBackground(Ui.painel(this));
        caixa.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 12));

        TextView titulo = new TextView(this);
        titulo.setText("Kai · KORVIL  (arraste para mover)");
        titulo.setTextColor(Ui.PRATA);
        titulo.setTextSize(13);
        caixa.addView(titulo);

        LinearLayout linha1 = new LinearLayout(this);
        linha1.setOrientation(LinearLayout.HORIZONTAL);
        linha1.setPadding(0, Ui.dp(this, 10), 0, 0);
        Button btnKai = Ui.botao(this, "Kai");
        Button btnKorvil = Ui.botao(this, "KORVIL");
        LinearLayout.LayoutParams metade = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        metade.rightMargin = Ui.dp(this, 6);
        linha1.addView(btnKai, metade);
        LinearLayout.LayoutParams metade2 = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        linha1.addView(btnKorvil, metade2);
        caixa.addView(linha1);

        LinearLayout linha2 = new LinearLayout(this);
        linha2.setOrientation(LinearLayout.HORIZONTAL);
        linha2.setPadding(0, Ui.dp(this, 8), 0, 0);
        Button btnBolha = Ui.botao(this, "—");
        Button btnFechar = Ui.botao(this, "✕");
        LinearLayout.LayoutParams metade3 = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        metade3.rightMargin = Ui.dp(this, 6);
        linha2.addView(btnBolha, metade3);
        LinearLayout.LayoutParams metade4 = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        linha2.addView(btnFechar, metade4);
        caixa.addView(linha2);

        btnKai.setOnClickListener(v -> abrirNoApp(MainActivity.KAI_URL));
        btnKorvil.setOnClickListener(v -> abrirNoApp(MainActivity.CENTRAL_URL));
        btnBolha.setOnClickListener(v -> mostrarBolha());
        btnFechar.setOnClickListener(v -> fecharTudo());

        WindowManager.LayoutParams p = novosParams(
                largura, WindowManager.LayoutParams.WRAP_CONTENT);
        p.x = t.x - largura - Ui.dp(this, 10);       // canto inferior direito
        p.y = t.y - Ui.dp(this, 240);
        trocarJanela(caixa, p);
        tornarArrastavel(caixa, true, null);
        tornarArrastavel(titulo, true, null);
    }

    /** Abre a página dentro do app KORVIL e volta o painelzinho para a bolinha. */
    private void abrirNoApp(String url) {
        Intent i = new Intent(this, MainActivity.class);
        i.putExtra(MainActivity.EXTRA_URL, url);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                | Intent.FLAG_ACTIVITY_CLEAR_TOP
                | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
        mostrarBolha();
    }

    private void fecharTudo() {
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
        if (janelaAtual != null) {
            try { wm.removeView(janelaAtual); } catch (Exception ignorado) { }
            janelaAtual = null;
        }
        super.onDestroy();
    }
}
