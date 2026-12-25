package br.com.korvil.kl.telinha;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.net.Inet4Address;
import java.net.NetworkInterface;
import java.util.Collections;

/** V82: ESPELHO REAL do celular no PC, tela do celular APAGADA de verdade.
 * O metodo real sem root e ADB por Wi-Fi + scrcpy no PC com
 * --turn-screen-off: o PC mostra a tela nativa real e mexer no PC faz
 * real no celular, com a tela fisica desligada. MediaProjection (V78-V80)
 * congela com tela desligada, por isso nao servia pra isso.
 * Passo unico dele: ligar Depuracao Wi-Fi uma vez (fica salva/pareada).
 * Desbloquear: pelo PC (Alt+P liga a tela, teclado digita o PIN) ou
 * desbloqueio fisico normal; ai o celular mostra a mesma tela. */
public class EspelhoRealActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setBackgroundColor(Ui.PRETO);
        raiz.setPadding(Ui.dp(this, 22), Ui.dp(this, 30), Ui.dp(this, 22), Ui.dp(this, 22));

        TextView titulo = new TextView(this);
        titulo.setText("📱💻 Espelho REAL — tela apagada");
        titulo.setTextColor(Ui.CIANO); titulo.setTextSize(24);
        raiz.addView(titulo);

        TextView texto = new TextView(this);
        texto.setText("\nVisualizador real do seu celular no PC.\n"
                + "Mexer no PC faz real aqui, com a tela deste celular APAGADA, normal.\n"
                + "Só mostra aqui se desbloquear pelo PC ou no botão físico.\n\n"
                + "USO FÁCIL (igual antes): no PC digita a senha e clica CONECTAR, aqui só clica ATIVAR e já conecta no espelho real. Sem pedir captura de tela.\n\n"
                + "Só na primeiríssima vez, se ainda nunca pareou: liga a Depuração Wi-Fi abaixo e pareia com código no PC (fica salvo pra sempre). Depois nunca mais.\n\n"
                + "IP deste celular no Wi-Fi: " + ipWifi() + "\n\n"
                + "Depois é só: senha no PC → CONECTAR → ATIVAR aqui → espelho real conectado.\n"
                + "Mesmo Wi-Fi nos dois. Sem root, sem instalar no PC.");
        texto.setTextColor(Color.WHITE); texto.setTextSize(17);
        raiz.addView(texto);

        Button abrir = Ui.botao(this, "⚙ ABRIR DEPURAÇÃO WI-FI");
        abrir.setTextSize(20);
        abrir.setOnClickListener(v -> abrirDepuracao());
        raiz.addView(abrir);

        Button fechar = Ui.botao(this, "✕ Fechar");
        fechar.setOnClickListener(v -> finish());
        raiz.addView(fechar);

        ScrollView rol = new ScrollView(this);
        rol.addView(raiz);
        setContentView(rol);
    }

    private void abrirDepuracao() {
        // Tela oficial da depuracao sem fio (Android 11+); se o aparelho
        // nao abrir direto, cai nas Opcoes do desenvolvedor.
        String[] acoes = {
            "android.settings.WIRELESS_DEBUGGING_SETTINGS",
            Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS,
            Settings.ACTION_SETTINGS
        };
        for (String a : acoes) {
            try { startActivity(new Intent(a)); return; } catch (Exception ignored) {}
        }
        Toast.makeText(this, "Configurações > Opções do desenvolvedor > Depuração Wi-Fi", Toast.LENGTH_LONG).show();
    }

    private String ipWifi() {
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback()) continue;
                for (java.net.InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (a instanceof Inet4Address && a.isSiteLocalAddress()) return a.getHostAddress();
                }
            }
        } catch (Exception ignored) {}
        try {
            WifiManager wm = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
            int ip = wm.getConnectionInfo().getIpAddress();
            if (ip != 0) return (ip & 0xff) + "." + ((ip >> 8) & 0xff) + "." + ((ip >> 16) & 0xff) + "." + ((ip >> 24) & 0xff);
        } catch (Exception ignored) {}
        return "(conecta no Wi-Fi pra ver)";
    }
}
