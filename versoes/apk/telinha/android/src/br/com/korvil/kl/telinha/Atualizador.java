package br.com.korvil.kl.telinha;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.Base64;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * Atualização automática do KORVIL: ao abrir, confere a versão nova no
 * repositório; se tiver, baixa sozinho e pede só a confirmação de instalar
 * por cima (o Android exige esse toque; sem desinstalar, sem perder nada).
 */
final class Atualizador {
    private static final String VERSAO_URL =
            "https://raw.githubusercontent.com/korvil-app/korvil-app/main/versoes/apk/telinha/versao.json";
    private static final String BASE_URL =
            "https://raw.githubusercontent.com/korvil-app/korvil-app/main/versoes/apk/telinha/";

    private Atualizador() {}

    static void verificar(Activity a) {
        new Thread(() -> {
            try {
                JSONObject v = new JSONObject(baixarTexto(VERSAO_URL));
                int nova = v.getInt("versionCode");
                int atual = a.getPackageManager()
                        .getPackageInfo(a.getPackageName(), 0).versionCode;
                if (nova <= atual) return;
                String nome = v.optString("versionName", "");
                String apk = v.getString("apk");
                a.runOnUiThread(() -> new AlertDialog.Builder(a)
                        .setTitle("Atualização do KORVIL")
                        .setMessage("Tem versão nova (" + nome + "). Baixo e atualizo por cima, "
                                + "sem desinstalar e sem perder tua configuração?")
                        .setPositiveButton("Atualizar agora", (d, w) -> baixarEInstalar(a, apk))
                        .setNegativeButton("Depois", null)
                        .show());
            } catch (Exception ignorado) {
                // Sem internet ou sem versão nova: segue normal, sem travar o app.
            }
        }).start();
    }

    private static void baixarEInstalar(Activity a, String apkB64) {
        Toast.makeText(a, "Baixando a atualização do KORVIL…", Toast.LENGTH_LONG).show();
        new Thread(() -> {
            try {
                String b64 = baixarTexto(BASE_URL + apkB64).trim();
                byte[] bytes = Base64.decode(b64, Base64.DEFAULT);
                File f = new File(a.getCacheDir(), "korvil-atualizacao.apk");
                try (FileOutputStream out = new FileOutputStream(f)) {
                    out.write(bytes);
                }
                a.runOnUiThread(() -> instalar(a));
            } catch (Exception e) {
                a.runOnUiThread(() -> Toast.makeText(a,
                        "Não consegui baixar a atualização. Tenta de novo com internet.",
                        Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    private static void instalar(Activity a) {
        if (Build.VERSION.SDK_INT >= 26
                && !a.getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(a, "Permite instalar atualizações do KORVIL e volta aqui.",
                    Toast.LENGTH_LONG).show();
            a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + a.getPackageName())));
            return;
        }
        Uri uri = Uri.parse("content://" + a.getPackageName()
                + ".arquivos/korvil-atualizacao.apk");
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(uri, "application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_ACTIVITY_NEW_TASK);
        a.startActivity(i);
    }

    private static String baixarTexto(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(20000);
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(
                c.getInputStream(), StandardCharsets.UTF_8))) {
            char[] buf = new char[8192];
            int n;
            while ((n = r.read(buf)) > 0) sb.append(buf, 0, n);
        }
        return sb.toString();
    }
}
