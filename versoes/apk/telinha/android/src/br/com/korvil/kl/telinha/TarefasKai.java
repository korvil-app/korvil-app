package br.com.korvil.kl.telinha;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Fila de tarefas do K-A.I + evolução automática (v18): tudo que ele
 * mandar fazer entra na fila persistente (auto-save no aparelho) e,
 * a cada 3 minutos (configurável), o K-A.I avança a próxima tarefa
 * pendente sem ele pedir de novo, avisando ao concluir. Preparada
 * para os complementos que ele ditar: cada tarefa guarda texto,
 * estado e horário. Limite honesto: tarefa que depende das APIs do
 * chat é enviada ao chat e marcada como enviada; o Android pode
 * pausar o ciclo com o aparelho dormindo/bateria restrita.
 */
final class TarefasKai {
    private TarefasKai() {}

    static JSONArray listar(Context c) {
        try {
            String salvo = Automacoes.prefs(c).getString("tarefas_kai", null);
            if (salvo != null) return new JSONArray(salvo);
        } catch (Exception ignorado) { }
        return new JSONArray();
    }

    static void salvar(Context c, JSONArray lista) {
        Automacoes.prefs(c).edit()
                .putString("tarefas_kai", lista.toString()).apply();
    }

    static void adicionar(Context c, String texto) {
        if (texto == null || texto.trim().isEmpty()) return;
        try {
            JSONArray lista = listar(c);
            JSONObject tarefa = new JSONObject();
            tarefa.put("texto", texto.trim());
            tarefa.put("estado", "pendente");
            tarefa.put("criadaEm", System.currentTimeMillis());
            lista.put(tarefa);
            salvar(c, lista);
        } catch (Exception ignorado) { }
    }

    /** Histórico da evolução, auto-salvo, para o resumo de hora em hora. */
    static void registrarLog(Context c, String texto) {
        try {
            String salvo = Automacoes.prefs(c)
                    .getString("evolucao_log", "[]");
            JSONArray log = new JSONArray(salvo);
            JSONObject entrada = new JSONObject();
            entrada.put("texto", texto);
            entrada.put("quando", System.currentTimeMillis());
            log.put(entrada);
            while (log.length() > 500) log.remove(0);
            Automacoes.prefs(c).edit()
                    .putString("evolucao_log", log.toString()).apply();
        } catch (Exception ignorado) { }
    }

    static String ultimaEvolucao(Context c) {
        try {
            JSONArray log = new JSONArray(Automacoes.prefs(c)
                    .getString("evolucao_log", "[]"));
            if (log.length() > 0) {
                JSONObject e = log.optJSONObject(log.length() - 1);
                if (e != null) return e.optString("texto", "");
            }
        } catch (Exception ignorado) { }
        return "";
    }

    static JSONArray logUltimaHora(Context c) {
        JSONArray resultado = new JSONArray();
        try {
            JSONArray log = new JSONArray(Automacoes.prefs(c)
                    .getString("evolucao_log", "[]"));
            long corte = System.currentTimeMillis() - 3600000L;
            for (int i = 0; i < log.length(); i++) {
                JSONObject e = log.optJSONObject(i);
                if (e != null && e.optLong("quando") >= corte) {
                    resultado.put(e);
                }
            }
        } catch (Exception ignorado) { }
        return resultado;
    }

    static String resumoUltimaHora(Context c) {
        JSONArray log = logUltimaHora(c);
        if (log.length() == 0) {
            return "Na última hora nenhum ciclo avançou tarefa, Criador.";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(log.length()).append(" avanço")
                .append(log.length() == 1 ? "" : "s")
                .append(" na última hora, Criador:");
        java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat(
                "HH:mm", java.util.Locale.ROOT);
        for (int i = 0; i < log.length(); i++) {
            JSONObject e = log.optJSONObject(i);
            if (e == null) continue;
            sb.append("\n").append(fmt.format(
                    new java.util.Date(e.optLong("quando"))))
                    .append(" — ").append(e.optString("texto"));
        }
        return sb.toString();
    }

    static String resumo(Context c) {
        JSONArray lista = listar(c);
        int pendentes = 0;
        int feitas = 0;
        StringBuilder proximas = new StringBuilder();
        for (int i = 0; i < lista.length(); i++) {
            JSONObject t = lista.optJSONObject(i);
            if (t == null) continue;
            if ("pendente".equals(t.optString("estado"))) {
                pendentes++;
                if (proximas.length() < 220) {
                    proximas.append(" ").append(t.optString("texto"))
                            .append(";");
                }
            } else {
                feitas++;
            }
        }
        if (lista.length() == 0) {
            return "Nenhuma tarefa na fila, Criador. Fala: Kai, anota "
                    + "tarefa, e o que é para fazer.";
        }
        return "Fila do K-A.I, Criador: " + pendentes + " pendente"
                + (pendentes == 1 ? "" : "s") + " e " + feitas
                + " concluída" + (feitas == 1 ? "" : "s") + "."
                + (pendentes > 0 ? " Próximas:" + proximas : "");
    }

    /** Avança uma tarefa pendente (chamado pelo ciclo de evolução). */
    static void avancar(Context c, OverlayService servico) {
        if (!Automacoes.ajuste(c, "evolucao_3min", true)) return;
        JSONArray lista = listar(c);
        for (int i = 0; i < lista.length(); i++) {
            JSONObject t = lista.optJSONObject(i);
            if (t == null || !"pendente".equals(t.optString("estado"))) {
                continue;
            }
            String texto = t.optString("texto");
            try {
                t.put("estado", "fazendo");
                salvar(c, lista);
                if (servico != null) {
                    servico.executarComandoPublico(texto);
                } else {
                    Automacoes.executar(c, "comando", texto);
                }
                t.put("estado", "concluida/enviada");
                t.put("feitaEm", System.currentTimeMillis());
                salvar(c, lista);
            } catch (Exception ignorado) { }
            registrarLog(c, texto);
            if (Automacoes.ajuste(c, "avisar_tarefa", false)) {
                Automacoes.falar(c, "Tarefa avançada na evolução "
                        + "automática, Criador: " + texto);
            }
            return;
        }
    }
}
