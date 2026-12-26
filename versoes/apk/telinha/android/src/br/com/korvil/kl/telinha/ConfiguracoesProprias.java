package br.com.korvil.kl.telinha;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * V160: configuracoes proprias do KORVIL (que o Android nao tem).
 * Ele escreve/escolhe qualquer configuracao (nome, valor, IA dona);
 * vale no botao/painel da IA, salva local e entra na fila de
 * sincronizacao sem conflito (clientId unico, mescla por id).
 * Registra por slug da IA, nunca por nome solto.
 */
final class ConfiguracoesProprias {
    private ConfiguracoesProprias() { }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("configuracoes_proprias",
                Context.MODE_PRIVATE);
    }

    static boolean registrar(Context c, String ia, String nome,
            String valor) {
        if (nome == null || nome.trim().isEmpty()) return false;
        String slug = CriacoesNativas.slug(ia);
        try {
            JSONArray lista = new JSONArray(
                    prefs(c).getString(slug, "[]"));
            String clientId = "cfg-" + slug + "-"
                    + System.currentTimeMillis();
            JSONObject cfg = new JSONObject()
                    .put("clientId", clientId)
                    .put("nome", nome.trim())
                    .put("valor", valor == null ? "" : valor)
                    .put("quando", System.currentTimeMillis());
            lista.put(cfg);
            prefs(c).edit().putString(slug, lista.toString()).apply();
            FilaSync.enfileirar(c, "configuracao", clientId,
                    cfg.toString());
            CriacoesNativas.registrar(c, slug,
                    "Configuração própria: " + nome.trim()
                            + " = " + (valor == null ? "" : valor));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static String listar(Context c, String ia) {
        String slug = CriacoesNativas.slug(ia);
        try {
            JSONArray lista = new JSONArray(
                    prefs(c).getString(slug, "[]"));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < lista.length(); i++) {
                JSONObject o = lista.optJSONObject(i);
                if (o == null) continue;
                if (sb.length() > 0) sb.append("\n");
                sb.append(o.optString("nome")).append(" = ")
                        .append(o.optString("valor"));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
