package br.com.korvil.kl.telinha;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

/**
 * Evolucao horizontal: todas as 26 IAs avancam juntas, cada uma na
 * funcao dela, guardando nivel local (offline) sem duplicar trabalho.
 * [nome, funcao, cor oficial]
 */
final class EvolucaoHorizontal {
    private EvolucaoHorizontal() { }

    static final String[][] IAS = {
        {"KORVIL", "Todas juntas", "#7FE7FF"},
        {"K-ALMA", "Saúde e bem-estar", "#FFFFFF"},
        {"K-AFORTUNADO", "Empreendedorismo e finanças", "#808080"},
        {"K-TP", "Fitness e performance total", "#000000"},
        {"SISTEMA K", "Serviços, sistema e tecnologia", "#00FFFF"},
        {"GENESIS", "Criação e prompts", "#FFD970"},
        {"K-O.D", "Linguagem K", "#F472B6"},
        {"K-ONECTOR", "Conexões", "#FF2E9A"},
        {"ESTRUTUARIO", "Esqueleto e armazenamento", "#ECE5D3"},
        {"K-UANTUS", "Fluxo e parte financeira", "#FF6B6B"},
        {"S.O.K", "Sistema operacional KORVIL", "#22C8F2"},
        {"ALFA", "Cabeça, cérebro, memória", "#C4B5FD"},
        {"K-LONE", "Clone e ouvidos", "#F2C29B"},
        {"K-O.R", "Olhos, câmera e scanner", "#22C8F2"},
        {"K-B.D", "Banco de dados e lógicas", "#F2C29B"},
        {"K-ONVERSA", "Boca, voz, som e áudio", "#10C98D"},
        {"ARMAGEDOM", "Coração vigia, alarmes e avisos", "#FCA5A5"},
        {"FORJA", "Núcleo gerador e ferramentas", "#FB923C"},
        {"K-OMFOME", "Comida e nutrição", "#F9A8D4"},
        {"K-A.I", "Arquiteto, usa todas", "#22C8F2"},
        {"K-EDITOR", "Mãos, edição visual e escrita", "#93C5FD"},
        {"ESCRITUARIO", "Livro A-Z, histórico e calendário", "#FDE68A"},
        {"APOCALIPSE", "Movimentar e acelerar", "#F87171"},
        {"OMEGA", "Finalizar, caminhar e viajar", "#A5B4FC"},
        {"K.L", "Loja e vendas", "#C084FC"},
        {"K-ARA", "Corpo com armadura", "#22C8F2"},
    };

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("evolucao_horizontal",
                Context.MODE_PRIVATE);
    }

    static JSONObject estado(Context c) {
        try {
            return new JSONObject(prefs(c).getString("estado", "{}"));
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    static void avancarTodas(Context c, boolean online, int apisOk,
            String motivo) {
        try {
            JSONObject estado = estado(c);
            for (String[] ia : IAS) {
                JSONObject item = estado.optJSONObject(ia[0]);
                if (item == null) item = new JSONObject();
                item.put("nivel", item.optInt("nivel", 0) + 1);
                item.put("funcao", ia[1]);
                item.put("online", online);
                item.put("apis", apisOk);
                item.put("motivo", motivo == null ? "" : motivo);
                item.put("quando", System.currentTimeMillis());
                estado.put(ia[0], item);
            }
            prefs(c).edit().putString("estado", estado.toString())
                    .apply();
        } catch (Exception ignorado) { }
    }
}
