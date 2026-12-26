package br.com.korvil.kl.telinha;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Tradutor do chat (V95): usa servico publico de traducao quando ha
 * internet; sem internet devolve erro honesto (nada inventado).
 */
final class TradutorKorvil {
    private TradutorKorvil() { }

    interface Retorno {
        void ok(String texto);
        void erro(String mensagem);
    }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("tradutor_korvil",
                Context.MODE_PRIVATE);
    }

    static Locale localeDe(String idioma) {
        if (idioma == null || idioma.isEmpty()) {
            return new Locale("pt", "BR");
        }
        String[] partes = idioma.replace('_', '-').split("-");
        if (partes.length > 1) return new Locale(partes[0], partes[1]);
        return new Locale(partes[0]);
    }

    static void traduzir(Context c, String texto, String de,
            String para, Retorno retorno) {
        if (texto == null || texto.trim().isEmpty()) {
            retorno.erro("nada para traduzir");
            return;
        }
        String origem = (de == null || de.isEmpty()
                || "auto".equalsIgnoreCase(de)) ? "auto" : de;
        String destino = (para == null || para.isEmpty()) ? "en" : para;
        new Thread(() -> {
            try {
                String url = "https://translate.googleapis.com"
                        + "/translate_a/single?client=gtx&sl="
                        + URLEncoder.encode(origem, "UTF-8")
                        + "&tl=" + URLEncoder.encode(destino, "UTF-8")
                        + "&dt=t&q="
                        + URLEncoder.encode(texto, "UTF-8");
                HttpURLConnection h = (HttpURLConnection)
                        new URL(url).openConnection();
                h.setConnectTimeout(12000);
                h.setReadTimeout(15000);
                h.setRequestProperty("User-Agent", "KORVIL-Kai");
                StringBuilder corpo = new StringBuilder();
                try (BufferedReader leitor = new BufferedReader(
                        new InputStreamReader(h.getInputStream(),
                                StandardCharsets.UTF_8))) {
                    String linha;
                    while ((linha = leitor.readLine()) != null) {
                        corpo.append(linha);
                    }
                }
                JSONArray raiz = new JSONArray(corpo.toString());
                JSONArray partes = raiz.getJSONArray(0);
                StringBuilder traduzido = new StringBuilder();
                for (int i = 0; i < partes.length(); i++) {
                    JSONArray parte = partes.optJSONArray(i);
                    if (parte != null) {
                        traduzido.append(parte.optString(0));
                    }
                }
                if (traduzido.length() == 0) {
                    retorno.erro("tradução vazia");
                } else {
                    retorno.ok(traduzido.toString());
                }
            } catch (Exception e) {
                retorno.erro("sem tradução agora (internet/serviço): "
                        + e.getMessage());
            }
        }).start();
    }
}
