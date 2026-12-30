package br.com.korvil.kl.telinha;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;
import android.util.Base64;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import android.webkit.WebView;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;

/** Kai vendo a tela ao vivo (com permissão do Sistema, botão do olho no chat). */
public class TelaService extends Service {
    static final String ACAO_INICIAR = "br.com.korvil.kl.telinha.TELA_INICIAR";
    static final String ACAO_PARAR = "br.com.korvil.kl.telinha.TELA_PARAR";
    static volatile boolean aoVivo;
    static volatile String ultimoFrame; // V77 espelho pro PC
    static volatile String ultimoFramePng; // V78 PC portatil sem Pillow (tkinter le PNG)
    static volatile boolean espelhoPc;
    static WebView webApp;
    /** V79: celular escuro/quase apagado enquanto espelha no PC.
     * Limite honesto do Android: com a tela REALMENTE desligada/bloqueada a
     * captura (MediaProjection) congela e gesto de acessibilidade nao executa.
     * O mais perto real: brilho no minimo + tela nao apagar sozinha durante o
     * espelho; tudo que mexer no PC ja acontece no celular. Restaura ao parar. */
    static void escurecerCelular(Context c) {
        try {
            if (!Settings.System.canWrite(c)) return;
            SharedPreferences pr = c.getSharedPreferences("espelho_v79", Context.MODE_PRIVATE);
            if (!pr.getBoolean("escurecido", false)) {
                pr.edit().putBoolean("escurecido", true)
                    .putInt("brilho", Settings.System.getInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128))
                    .putInt("modo", Settings.System.getInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, 0))
                    .putInt("timeout", Settings.System.getInt(c.getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, 60000))
                    .apply();
            }
            Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
            Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 1);
            Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, 3600000);
        } catch (Exception ignorado) { }
    }
    static void restaurarBrilho(Context c) {
        try {
            SharedPreferences pr = c.getSharedPreferences("espelho_v79", Context.MODE_PRIVATE);
            if (!pr.getBoolean("escurecido", false) || !Settings.System.canWrite(c)) return;
            Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, pr.getInt("brilho", 128));
            Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, pr.getInt("modo", 0));
            Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_OFF_TIMEOUT, pr.getInt("timeout", 60000));
            pr.edit().putBoolean("escurecido", false).apply();
        } catch (Exception ignorado) { }
    }
    static WebView webTelinha;
    private static android.os.PowerManager.WakeLock travaTela;
    private static android.net.wifi.WifiManager.WifiLock travaWifi;
    /** V80: tela com aparencia apagada (brilho minimo) SEM apagar de verdade.
     * Sem isto, se "modificar configuracoes" nao estava liberado, a tela
     * apagava no timeout normal -> captura congelava e gesto nao executava
     * (era o "nao ta funcionando" mexendo pelo PC). WakeLock DIM mantem a
     * tela tecnicamente acesa no escuro, sem precisar deixar tela ligada
     * clara; WifiLock impede o Wi-Fi dormir junto. Solta ao parar. */
    static synchronized void manterAcordadoEscuro(Context c) {
        try {
            if (travaTela == null) {
                android.os.PowerManager pm = (android.os.PowerManager)
                        c.getSystemService(Context.POWER_SERVICE);
                travaTela = pm.newWakeLock(
                        android.os.PowerManager.SCREEN_DIM_WAKE_LOCK
                                | android.os.PowerManager.ON_AFTER_RELEASE,
                        "korvil:espelho-escuro");
                travaTela.setReferenceCounted(false);
            }
            if (!travaTela.isHeld()) travaTela.acquire(4 * 3600000L);
        } catch (Exception ignorado) { }
        try {
            if (travaWifi == null) {
                android.net.wifi.WifiManager wm = (android.net.wifi.WifiManager)
                        c.getApplicationContext().getSystemService(Context.WIFI_SERVICE);
                travaWifi = wm.createWifiLock(
                        android.net.wifi.WifiManager.WIFI_MODE_FULL_LOW_LATENCY,
                        "korvil:espelho-wifi");
                travaWifi.setReferenceCounted(false);
            }
            if (!travaWifi.isHeld()) travaWifi.acquire();
        } catch (Exception ignorado) { }
        escurecerCelular(c);
    }
    static synchronized void soltarAcordado() {
        try { if (travaTela != null && travaTela.isHeld()) travaTela.release(); }
        catch (Exception ignorado) { }
        try { if (travaWifi != null && travaWifi.isHeld()) travaWifi.release(); }
        catch (Exception ignorado) { }
    }

    private MediaProjection projecao;
    private VirtualDisplay display;
    private ImageReader leitor;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable ciclo;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACAO_PARAR.equals(intent.getAction())) {
            parar(); stopSelf(); return START_NOT_STICKY;
        }
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        CanaisKai.arrumar(this);
        Notification n = new Notification.Builder(this, "tela")
                .setContentTitle("K-A.I do KORVIL").setContentText("K-A.I está vendo tua tela ao vivo.")
                .setSmallIcon(android.R.drawable.ic_menu_view).setOngoing(true).build();
        try {
            if (Build.VERSION.SDK_INT >= 29)
                startForeground(2, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
            else startForeground(2, n);
        } catch (Exception ignorado) { }
        if (intent == null) { stopSelf(); return START_NOT_STICKY; }
        int codigo = intent.getIntExtra("codigo", 0);
        Intent dados = intent.getParcelableExtra("dados");
        MediaProjectionManager mpm =
                (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        projecao = mpm.getMediaProjection(codigo, dados);
        projecao.registerCallback(new MediaProjection.Callback() {
            @Override public void onStop() { parar(); }
        }, handler);

        DisplayMetrics dm = new DisplayMetrics();
        ((WindowManager) getSystemService(WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(dm);
        int largura = 720; // V79 maior pra ver bem no PC, mesma proporcao da tela real, sem cortar
        int altura = Math.max(1, largura * dm.heightPixels / dm.widthPixels);
        leitor = ImageReader.newInstance(largura, altura, PixelFormat.RGBA_8888, 2);
        display = projecao.createVirtualDisplay("korvil-tela", largura, altura, dm.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, leitor.getSurface(), null, handler);
        aoVivo = true;
        if (espelhoPc) manterAcordadoEscuro(this);
        ciclo = new Runnable() {
            @Override public void run() {
                capturar(largura, altura);
                if (aoVivo) handler.postDelayed(this, espelhoPc ? 800 : 3000);
            }
        };
        handler.postDelayed(ciclo, 600);
        return START_NOT_STICKY;
    }

    private void capturar(int largura, int altura) {
        try {
            Image img = leitor.acquireLatestImage();
            if (img == null) return;
            Image.Plane plano = img.getPlanes()[0];
            ByteBuffer buf = plano.getBuffer();
            int pixel = plano.getPixelStride();
            int linha = plano.getRowStride();
            Bitmap bmp = Bitmap.createBitmap(linha / pixel, altura, Bitmap.Config.ARGB_8888);
            bmp.copyPixelsFromBuffer(buf);
            img.close();
            Bitmap corte = Bitmap.createBitmap(bmp, 0, 0, largura, altura);
            ByteArrayOutputStream saida = new ByteArrayOutputStream();
            corte.compress(Bitmap.CompressFormat.JPEG, 70, saida);
            String b64 = Base64.encodeToString(saida.toByteArray(), Base64.NO_WRAP);
            ultimoFrame = b64;
            if (espelhoPc) {
                ByteArrayOutputStream sp = new ByteArrayOutputStream();
                corte.compress(Bitmap.CompressFormat.PNG, 100, sp);
                ultimoFramePng = Base64.encodeToString(sp.toByteArray(), Base64.NO_WRAP);
            }
            String js = "window.__korvilFrame&&window.__korvilFrame('data:image/jpeg;base64,"
                    + b64 + "')";
            if (webApp != null) webApp.evaluateJavascript(js, null);
            if (webTelinha != null) webTelinha.evaluateJavascript(js, null);
        } catch (Exception ignorado) { }
    }

    private void parar() {
        aoVivo = false;
        ultimoFramePng = null;
        if (espelhoPc) { espelhoPc = false; restaurarBrilho(this); soltarAcordado(); }
        if (ciclo != null) handler.removeCallbacks(ciclo);
        try { if (display != null) display.release(); } catch (Exception e) { }
        try { if (leitor != null) leitor.close(); } catch (Exception e) { }
        try { if (projecao != null) projecao.stop(); } catch (Exception e) { }
        display = null; leitor = null; projecao = null;
    }

    @Override public void onDestroy() { parar(); super.onDestroy(); }
}
