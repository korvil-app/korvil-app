package br.com.korvil.kl.telinha;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Calendar;

/**
 * V149 ALFA cerebro/memoria ativos no nativo (ordem do Criador):
 * tudo que ele for fazendo no celular passa para o ALFA e ele
 * aprende cada vez mais pelas frequencias (app aberto, IA usada,
 * botao do topo, area nativa, chamada vigiada) — so tipo, nome e
 * hora, NUNCA texto digitado, senha ou conteudo de campo. E pega
 * direto dos repositorios o que as IAs estao fazendo (commits
 * recentes), so no Wi-Fi, nunca dados moveis nem bateria.
 */
final class AlfaAprendizado {
    private AlfaAprendizado() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("alfa_aprendizado",
                Context.MODE_PRIVATE);
    }

    static void registrar(Context c, String tipo, String detalhe) {
        if (c == null || tipo == null) return;
        try {
            SharedPreferences p = prefs(c);
            int hora = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
            String chave = tipo + "|" + (detalhe == null ? "" : detalhe);
            p.edit()
                    .putInt("n|" + chave, p.getInt("n|" + chave, 0) + 1)
                    .putInt("h|" + hora, p.getInt("h|" + hora, 0) + 1)
                    .putInt("total", p.getInt("total", 0) + 1)
                    .putLong("ultimo", System.currentTimeMillis())
                    .apply();
        } catch (Exception ignorado) { }
    }

    static void registrarApp(Context c, String pacote) {
        if (pacote == null || pacote.equals(c.getPackageName())) return;
        registrar(c, "app", pacote);
    }

    static String estado(Context c) {
        SharedPreferences p = prefs(c);
        return "ALFA aprendeu de " + p.getInt("total", 0)
                + " uso(s) neste celular; repositorios conferidos "
                + p.getInt("repos_conferidos", 0) + " vez(es), "
                + p.getInt("trabalhos_repos", 0)
                + " trabalho(s) das IAs vistos. Ultimo: "
                + p.getString("ultimo_trabalho", "ainda nenhum");
    }

    /** Pega dos repositorios o que as IAs fizeram. So Wi-Fi,
     *  no maximo 1x por hora, leve. */
    static void sincronizarRepos(Context c) {
        if (c == null) return;
        final Context app = c.getApplicationContext();
        SharedPreferences p = prefs(app);
        long ultima = p.getLong("ultima_sync_repos", 0L);
        if (System.currentTimeMillis() - ultima < 3600000L) return;
        if (!RedeKorvil.wifiLigado(app)) return;
        new Thread(() -> {
            int trabalhos = 0;
            String ultimo = null;
            for (String repo : new String[]{"korvil-app", "alfa",
                    "kod", "kai", "konversa"}) {
                try {
                    HttpURLConnection con = (HttpURLConnection)
                            new URL("https://api.github.com/repos/"
                                    + "korvil-app/" + repo
                                    + "/commits?per_page=3")
                                    .openConnection();
                    con.setConnectTimeout(6000);
                    con.setReadTimeout(6000);
                    con.setRequestProperty("Accept",
                            "application/vnd.github+json");
                    if (con.getResponseCode() != 200) continue;
                    BufferedReader leitor = new BufferedReader(
                            new InputStreamReader(
                                    con.getInputStream(), "UTF-8"));
                    StringBuilder sb = new StringBuilder();
                    String linha;
                    while ((linha = leitor.readLine()) != null)
                        sb.append(linha);
                    leitor.close();
                    JSONArray arr = new JSONArray(sb.toString());
                    trabalhos += arr.length();
                    if (arr.length() > 0 && ultimo == null) {
                        JSONObject commit = arr.getJSONObject(0)
                                .optJSONObject("commit");
                        if (commit != null)
                            ultimo = repo + ": " + commit
                                    .optString("message", "")
                                    .split("\n")[0];
                    }
                } catch (Exception ignorado) { }
            }
            if (trabalhos > 0) {
                SharedPreferences.Editor e = prefs(app).edit();
                e.putLong("ultima_sync_repos",
                        System.currentTimeMillis());
                e.putInt("repos_conferidos",
                        prefs(app).getInt("repos_conferidos", 0) + 1);
                e.putInt("trabalhos_repos",
                        prefs(app).getInt("trabalhos_repos", 0)
                                + trabalhos);
                if (ultimo != null) e.putString("ultimo_trabalho",
                        ultimo.length() > 120
                                ? ultimo.substring(0, 120) : ultimo);
                e.apply();
                registrar(app, "repos", "trabalhos_das_ias");
            }
        }).start();
    }
}
