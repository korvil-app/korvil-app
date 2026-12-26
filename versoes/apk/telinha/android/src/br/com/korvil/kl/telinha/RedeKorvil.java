package br.com.korvil.kl.telinha;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** HTTP simples da V95 (sem dependencias). So HTTPS. */
final class RedeKorvil {
    private RedeKorvil() {}

    /** V148 (ordem do Criador): Wi-Fi sempre primeiro; segundo
     *  plano, tela apagada e evolucao NUNCA gastam dados moveis. */
    static boolean wifiLigado(android.content.Context c) {
        try {
            android.net.ConnectivityManager cm =
                    (android.net.ConnectivityManager) c.getSystemService(
                            android.content.Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            android.net.NetworkCapabilities nc =
                    cm.getNetworkCapabilities(cm.getActiveNetwork());
            return nc != null && nc.hasTransport(
                    android.net.NetworkCapabilities.TRANSPORT_WIFI)
                    && nc.hasCapability(android.net.NetworkCapabilities
                            .NET_CAPABILITY_INTERNET);
        } catch (Exception e) { return false; }
    }

    static class Resposta {
        int codigo;
        String corpo = "";
    }

    static Resposta pedir(String metodo, String url, String corpoJson,
                          Map<String, String> cabecalhos) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setRequestMethod(metodo);
        c.setRequestProperty("User-Agent", "KORVIL-V95-Android");
        c.setRequestProperty("Accept", "application/json");
        if (cabecalhos != null) {
            for (Map.Entry<String, String> e : cabecalhos.entrySet()) {
                c.setRequestProperty(e.getKey(), e.getValue());
            }
        }
        if (corpoJson != null) {
            byte[] b = corpoJson.getBytes(StandardCharsets.UTF_8);
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            c.setFixedLengthStreamingMode(b.length);
            OutputStream out = c.getOutputStream();
            out.write(b);
            out.close();
        }
        Resposta r = new Resposta();
        r.codigo = c.getResponseCode();
        InputStream in = r.codigo >= 200 && r.codigo < 300
                ? c.getInputStream() : c.getErrorStream();
        if (in != null) {
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] tmp = new byte[8192];
            int n;
            while ((n = in.read(tmp)) > 0) buf.write(tmp, 0, n);
            in.close();
            r.corpo = new String(buf.toByteArray(), StandardCharsets.UTF_8);
        }
        c.disconnect();
        return r;
    }

    static Resposta get(String url, Map<String, String> cabecalhos) throws Exception {
        return pedir("GET", url, null, cabecalhos);
    }
}
