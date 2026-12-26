package br.com.korvil.kl.telinha;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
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
 * Regra do dono (molde/mascara): o instalado e so a casca. Conteudo e
 * funcoes vivem no repositorio (index unico) e atualizam direto no
 * molde ja instalado, SEM baixar APK de novo e sem reinstalar.
 * APK novo SO quando funcao nativa nova exigir (manifesto
 * "exige_apk_novo": true e "nativo_versionCode" maior que o instalado),
 * e ai com confirmacao clara. Assinatura universal movel KORVIL,
 * clonavel para todas as contas dele, nenhuma fixa.
 */
final class Atualizador {
    private static final String VERSAO_URL =
            "https://raw.githubusercontent.com/korvil-app/korvil-app/main/versoes/apk/telinha/versao.json";
    private static final String BASE_URL =
            "https://raw.githubusercontent.com/korvil-app/korvil-app/main/versoes/apk/telinha/";

    private Atualizador() {}

    static void verificar(Activity a) { conferir(a, true); }

    static void verificarAutomatico(Context c) { conferir(c, false); }

    private static void conferir(Context c, boolean manual) {
        // V148: automatico so no Wi-Fi; manual ele pediu, ai confere.
        if (!manual && !RedeKorvil.wifiLigado(c)) return;
        new Thread(() -> {
            try {
                JSONObject v = new JSONObject(baixarTexto(VERSAO_URL + "?t=" + System.currentTimeMillis()));
                int atual = c.getPackageManager()
                        .getPackageInfo(c.getPackageName(), 0).versionCode;
                boolean exigeApk = v.optBoolean("exige_apk_novo", false);
                int nativo = v.optInt("nativo_versionCode", 0);
                // Conteudo novo NAO baixa APK: entra pelo index/repo no molde.
                if (!exigeApk || nativo <= atual) {
                    if (manual) aviso(c, "Ja esta atualizado: o conteudo novo entra "
                            + "direto pelo repositorio no aplicativo instalado, "
                            + "sem baixar APK de novo.");
                    return;
                }
                String nome = v.optString("versionName", "");
                String apkB64 = v.optString("apk_b64", "");
                if (apkB64.isEmpty()) return;
                // V109: atualiza direto no app instalado, sem dialogo
                // travando: baixa o molde e o Android pede so a
                // confirmacao de instalar por cima (sem desinstalar).
                aviso(c, "Atualizando o KORVIL para a versao " + nome
                        + " direto no aplicativo instalado…");
                baixarEInstalar(c, apkB64);
            } catch (Exception ignorado) {
                // Sem internet: segue normal, conteudo do repo entra quando voltar.
            }
        }).start();
    }

    private static void aviso(Context c, String texto) {
        new Handler(Looper.getMainLooper()).post(() ->
                Toast.makeText(c, texto, Toast.LENGTH_LONG).show());
    }

    private static void baixarEInstalar(Context c, String apkB64) {
        aviso(c, "Baixando o molde novo do KORVIL…");
        new Thread(() -> {
            try {
                String b64 = baixarTexto(BASE_URL + apkB64 + "?t=" + System.currentTimeMillis()).trim();
                byte[] bytes = Base64.decode(b64, Base64.DEFAULT);
                File f = new File(c.getCacheDir(), "korvil-atualizacao.apk");
                try (FileOutputStream out = new FileOutputStream(f)) {
                    out.write(bytes);
                }
                new Handler(Looper.getMainLooper()).post(() -> instalar(c));
            } catch (Exception e) {
                aviso(c, "Nao consegui baixar o molde novo. Tenta de novo com internet.");
            }
        }).start();
    }

    private static void instalar(Context c) {
        if (Build.VERSION.SDK_INT >= 26
                && !c.getPackageManager().canRequestPackageInstalls()) {
            aviso(c, "Permite instalar atualizacoes do KORVIL e volta aqui.");
            Intent s = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:" + c.getPackageName()));
            s.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(s);
            return;
        }
        Uri uri = Uri.parse("content://" + c.getPackageName()
                + ".arquivos/korvil-atualizacao.apk");
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(uri, "application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_ACTIVITY_NEW_TASK);
        c.startActivity(i);
    }

    private static String baixarTexto(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setUseCaches(false);
        c.setRequestProperty("Cache-Control", "no-cache");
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
