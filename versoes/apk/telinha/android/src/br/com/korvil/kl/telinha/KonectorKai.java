package br.com.korvil.kl.telinha;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * v61: KONEKTOR — o Kai puxa as ferramentas de TODAS as IAs,
 * cada funcao com UM dono, sem duplicar e sem mexer nos index.
 *
 * Voz/comunicacao/pronuncia = K-ONVERSA. Visao/cameras/olho =
 * K-O.R. Edicao imagem/video = K-EDITOR. Cerebro/memoria/
 * mentalidade = ALFA (guarda). Quem treina o cerebro = K-TP.
 * Logicas/algoritmos/dados = K-B.D. Linguagem propria = K-O.D.
 * Pensamento/prompts = K-A.I (zero voz propria: fala pela voz
 * do K-ONVERSA). S.O.K. orquestra, FORJA constroi, OMEGA
 * executa e conclui, K-LONE clona, K.L vende, K-OMFOME comida,
 * SISTEMA K documentos, K-AFORTUNADO financas, K-ALMA saude.
 *
 * A cada ciclo de evolucao (3 min offline; online acelera e as
 * APIs buscam o que o offline nao alcanca, junto com o offline)
 * o konector roda o fluxo real no aparelho:
 *   K-O.D escreve -> K-B.D monta logica/dados (pares) ->
 *   K-TP treina/testa -> ALFA guarda no cerebro (memoria +
 *   mentalidade) -> Kai usa puxando a ferramenta do dono certo.
 * Tudo persistido local (auto-save), sem chave em log/repo.
 * Honesto: treino de pesos .safetensors roda fora do aparelho
 * (GPU); aqui ficam pares/logica/memoria que alimentam o treino.
 */
final class KonectorKai {
    private KonectorKai() {}

    // ferramenta -> dono unico (lista do konector)
    static final String[][] FERRAMENTAS = {
        {"voz", "K-ONVERSA"}, {"fala", "K-ONVERSA"},
        {"pronuncia", "K-ONVERSA"}, {"mensagem", "K-ONVERSA"},
        {"visao", "K-O.R"}, {"camera", "K-O.R"}, {"olho", "K-O.R"},
        {"imagem", "K-O.R"}, {"tela", "K-O.R"},
        {"edicao", "K-EDITOR"}, {"video", "K-EDITOR"},
        {"foto editar", "K-EDITOR"},
        {"cerebro", "ALFA"}, {"memoria", "ALFA"},
        {"mentalidade", "ALFA"}, {"origem", "ALFA"},
        {"treino cerebro", "K-TP"}, {"treinamento", "K-TP"},
        {"treino", "K-TP"}, {"transformacao", "K-TP"},
        {"logica", "K-B.D"}, {"algoritmo", "K-B.D"},
        {"codigo", "K-B.D"}, {"dados", "K-B.D"},
        {"linguagem", "K-O.D"}, {"kod", "K-O.D"},
        {"prompt", "K-A.I"}, {"ideia", "K-A.I"},
        {"pensamento", "K-A.I"},
        {"orquestra", "S.O.K."}, {"sistema operacional", "S.O.K."},
        {"construir", "FORJA"}, {"gerar", "FORJA"},
        {"executar", "OMEGA"}, {"concluir", "OMEGA"},
        {"clonar", "K-LONE"}, {"loja", "K.L"}, {"vender", "K.L"},
        {"comida", "K-OMFOME"}, {"documento", "SISTEMA K"},
        {"financas", "K-AFORTUNADO"}, {"saude", "K-ALMA"},
    };

    /** Quem e o dono da ferramenta pedida (null se nao casar). */
    static String donoDe(String fraseNormalizada) {
        if (fraseNormalizada == null) return null;
        String melhor = null;
        int maior = 0;
        for (String[] f : FERRAMENTAS) {
            if (fraseNormalizada.contains(f[0]) && f[0].length() > maior) {
                maior = f[0].length();
                melhor = f[1];
            }
        }
        return melhor;
    }

    /** Resposta falada quando perguntam das ferramentas/cerebro. */
    static String responderSeForDoKonector(Context c, String frase) {
        if (frase == null) return null;
        if (frase.contains("treinador")) return TreinadorKtp.resumo(c);
        boolean pergunta = frase.contains("ferramenta")
                || frase.contains("conector") || frase.contains("konector")
                || frase.contains("cerebro") || frase.contains("quem cuida")
                || frase.contains("quem faz") || frase.contains("quem treina");
        if (!pergunta) return null;
        String dono = donoDe(frase);
        if (frase.contains("quem treina") || frase.contains("treina o cerebro")) {
            return "Quem treina o cerebro do Alfa e o K-TP, Criador. "
                    + "O K-B.D monta as logicas em Kod, o K-TP treina "
                    + "e o Alfa guarda memoria e mentalidade.";
        }
        if (dono != null && !frase.contains("ferramenta")) {
            return "Isso e do " + dono + ", Criador. Eu puxo a "
                    + "ferramenta dele e uso, sem duplicar funcao.";
        }
        return "Eu puxo as ferramentas de todas, Criador: voz do "
                + "K-ONVERSA, visao do K-O.R, edicao do K-EDITOR, "
                + "cerebro memoria e mentalidade do Alfa, treino do "
                + "K-TP, logicas do K-B.D, linguagem Kod do K-O.D, "
                + "tudo ligado pelo konector, evoluindo de 3 em 3 "
                + "minutos offline e acelerando online com as APIs.";
    }

    private static JSONArray lista(Context c, String chave) {
        try {
            return new JSONArray(Automacoes.prefs(c).getString(chave, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private static JSONArray cap(JSONArray a, int max) {
        JSONArray novo = new JSONArray();
        for (int i = Math.max(0, a.length() - max); i < a.length(); i++) {
            novo.put(a.opt(i));
        }
        return novo;
    }

    /**
     * Ciclo real do konector, chamado a cada avanco de evolucao.
     * Offline evolui interno; online as APIs ja buscaram fora e
     * o resultado entra aqui junto (nunca substitui o offline).
     */
    static synchronized void ciclo(Context c, boolean online, int apisOk) {
        try {
            long agora = System.currentTimeMillis();
            String modo = online
                    ? (apisOk > 0 ? "online+APIs+offline" : "online+offline")
                    : "offline interno";

            // 1) K-O.D escreve o comando do ciclo na linguagem propria
            String comandoKod = "kod evolucao ciclo " + modo
                    + " -> kbd logica -> ktp treina -> alfa guarda";

            // 2) K-B.D monta logica/dados: par pergunta/resposta real
            //    a partir do estado atual de cada IA
            JSONArray pares = lista(c, "konector_pares_kbd");
            JSONObject estado = EvolucaoHorizontal.estado(c);
            for (String[] ia : EvolucaoHorizontal.IAS) {
                JSONObject item = estado.optJSONObject(ia[0]);
                int nivel = item == null ? 1 : item.optInt("nivel", 1);
                JSONObject par = new JSONObject()
                        .put("pergunta", "o que o " + ia[0] + " evolui?")
                        .put("resposta", ia[3] + " (nivel " + nivel + ")")
                        .put("dono", ia[0]).put("quando", agora);
                pares.put(par);
            }
            // V126 motor local de scripts/logicas (offline, sem
            // internet e sem gastar API): dedup real dos pares
            // K-B.D por pergunta+dono, contagem de treino K-TP.
            java.util.LinkedHashMap<String, JSONObject> unicos =
                    new java.util.LinkedHashMap<>();
            for (int i = 0; i < pares.length(); i++) {
                JSONObject par = pares.optJSONObject(i);
                if (par != null) unicos.put(
                    par.optString("dono") + "|" + par.optString("pergunta"),
                    par);
            }
            pares = new JSONArray();
            for (JSONObject par : unicos.values()) pares.put(par);
            pares = cap(pares, 300);

            // 3) K-TP treina/testa: conta pares por dono e registra
            //    o treino do cerebro (pesos rodam fora, GPU)
            int treinos = Automacoes.prefs(c).getInt("konector_treinos_ktp", 0) + 1;

            // 4) ALFA guarda: memoria (o que aconteceu) + mentalidade
            //    (regras do dono, nunca apagadas)
            JSONArray memoria = lista(c, "alfa_memoria");
            memoria.put(new JSONObject()
                    .put("quando", agora).put("modo", modo)
                    .put("kod", comandoKod)
                    .put("pares", pares.length())
                    .put("treino_ktp", treinos));
            memoria = cap(memoria, 200);

            // 5) Konector: lista de ligacoes ferramenta->dono ativa
            JSONArray ligacoes = new JSONArray();
            for (String[] f : FERRAMENTAS) {
                ligacoes.put(f[0] + " -> " + f[1]);
            }

            Automacoes.prefs(c).edit()
                    .putString("konector_pares_kbd", pares.toString())
                    .putInt("konector_treinos_ktp", treinos)
                    .putString("alfa_memoria", memoria.toString())
                    .putString("alfa_mentalidade",
                            "um dono por funcao; sem duplicar; "
                            + "offline evolui sempre; online+APIs "
                            + "acelera junto; Kai puxa a ferramenta "
                            + "do dono certo; nao mexer nos index")
                    .putString("konector_ligacoes", ligacoes.toString())
                    .putString("konector_ultimo_kod", comandoKod)
                    .putLong("konector_ultimo_ciclo", agora)
                    .apply();
            TreinadorKtp.ciclo(c, online, apisOk);
        } catch (Exception ignorado) { }
    }
}
