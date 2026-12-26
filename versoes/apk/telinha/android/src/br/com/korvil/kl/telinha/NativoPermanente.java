package br.com.korvil.kl.telinha;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.PixelFormat;
import android.os.Build;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;

/**
 * Funcao nativa permanente do KORVIL: interruptor proprio, faixa de
 * evolucao discreta fora do aplicativo e restauracao ao ligar a
 * tela/desbloquear. Nada aparece com o aplicativo aberto.
 */
final class NativoPermanente {
    private NativoPermanente() { }
    private static TextView faixa;
    private static boolean telaRegistrada;

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("nativo_permanente",
                Context.MODE_PRIVATE);
    }

    static boolean ligada(Context c) {
        return prefs(c).getBoolean("ligada", true);
    }

    static void definir(Context c, boolean ligado) {
        prefs(c).edit().putBoolean("ligada", ligado).apply();
        if (!ligado) removerFaixa(c);
    }

    static String textoEvolucao(Context c) {
        try {
            org.json.JSONObject estado = EvolucaoHorizontal.estado(c);
            int total = 0;
            java.util.Iterator<String> chaves = estado.keys();
            while (chaves.hasNext()) {
                org.json.JSONObject item =
                        estado.optJSONObject(chaves.next());
                if (item != null) total += item.optInt("nivel", 0);
            }
            return "evolução " + total;
        } catch (Exception e) {
            return "evolução ativa";
        }
    }

    static synchronized void mostrarFaixa(Context ctx) {
        final Context c = ctx.getApplicationContext();
        if (!ligada(c) || faixa != null
                || !Settings.canDrawOverlays(c)) {
            return;
        }
        try {
            WindowManager wm = (WindowManager)
                    c.getSystemService(Context.WINDOW_SERVICE);
            TextView t = new TextView(c);
            t.setText("KORVIL · " + textoEvolucao(c));
            t.setTextColor(0xFF7FE7FF);
            t.setTextSize(10);
            t.setBackgroundColor(0xCC050B14);
            t.setPadding(Ui.dp(c, 8), Ui.dp(c, 2),
                    Ui.dp(c, 8), Ui.dp(c, 2));
            WindowManager.LayoutParams p =
                    new WindowManager.LayoutParams(
                            WindowManager.LayoutParams.WRAP_CONTENT,
                            WindowManager.LayoutParams.WRAP_CONTENT,
                            Build.VERSION.SDK_INT >= 26
                                    ? WindowManager.LayoutParams
                                            .TYPE_APPLICATION_OVERLAY
                                    : WindowManager.LayoutParams.TYPE_PHONE,
                            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                                    | WindowManager.LayoutParams
                                            .FLAG_NOT_TOUCHABLE,
                            PixelFormat.TRANSLUCENT);
            p.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            wm.addView(t, p);
            faixa = t;
        } catch (Exception ignorado) { }
    }

    static synchronized void esconderFaixa(Context ctx) {
        removerFaixa(ctx);
    }

    static synchronized void removerFaixa(Context ctx) {
        if (faixa == null) return;
        try {
            WindowManager wm = (WindowManager) ctx
                    .getApplicationContext()
                    .getSystemService(Context.WINDOW_SERVICE);
            wm.removeView(faixa);
        } catch (Exception ignorado) { }
        faixa = null;
    }

    static synchronized void registrarTela(Context ctx) {
        if (telaRegistrada) return;
        telaRegistrada = true;
        final Context c = ctx.getApplicationContext();
        try {
            IntentFilter filtro = new IntentFilter();
            filtro.addAction(Intent.ACTION_SCREEN_ON);
            filtro.addAction(Intent.ACTION_USER_PRESENT);
            c.registerReceiver(new BroadcastReceiver() {
                @Override public void onReceive(Context contexto,
                        Intent intent) {
                    restaurar(c);
                }
            }, filtro);
        } catch (Exception ignorado) { }
    }

    static void restaurar(Context c) {
        if (!ligada(c)) return;
        if (!BordasNeon.dentroDoApp()) mostrarFaixa(c);
    }
}
