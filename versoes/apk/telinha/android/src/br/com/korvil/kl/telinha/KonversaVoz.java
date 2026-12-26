package br.com.korvil.kl.telinha;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * K-ONVERSA (V95+V138): voz de TODAS as IAs, Kai inclusive.
 * Ele fala o nome de qualquer IA uma unica vez -> bipe curto ->
 * ela responde na hora; tela desligada liga
 * e pergunta "O que voce quer fazer, Criador?" -> comando ativo,
 * escuta continua sem interromper -> terminou e 3s sem falar ->
 * raciocina/executa. Confirmacao "tem certeza?" so em acao
 * destrutiva/irreversivel/enviar/postar/apagar. Dicas/avisos curtos
 * conforme o assunto. Dicionario de pronuncias/verbos/palavras-chave
 * e combinacoes lido de konversa/dicionario.json + fluxo.json no
 * repositorio (cache local, funciona offline), com fallback
 * embutido igual (KonversaDados). Comando conhecido resolve local
 * na hora, sem esperar API.
 *
 * Limite honesto: tela apagada/wake word dependem de permissao de
 * microfone, servico em primeiro plano/assistente e do aparelho.
 * Se o Android matar o app, nao e 100% ate abrir de novo.
 */
final class KonversaVoz {
    private KonversaVoz() {}

    static final String URL_DICIONARIO =
            "https://korvil-app.github.io/korvil-app/konversa/dicionario.json";
    static final String URL_FLUXO =
            "https://korvil-app.github.io/korvil-app/konversa/fluxo.json";
    static final String PERGUNTA_TELA_DESLIGADA =
            "O que você quer fazer, Criador?";
    static final String PERGUNTA_TELA_LIGADA =
            "Estou te ouvindo, Criador. Pode falar.";
    static final String LIMITES =
            "Limites honestos: com a tela apagada, ouvir \"Kai\" depende "
            + "da permissão de microfone, do serviço em primeiro plano/"
            + "assistente e do aparelho; se o Android matar o app, não "
            + "é 100% até abrir de novo. Acesso permitido é só o que "
            + "você autorizou: permissões e contas conectadas por você. "
            + "Chaves ficam só no cofre do aparelho. Offline, uso a "
            + "memória dos repositórios guardada no aparelho, sem "
            + "internet nem API.";

    private static volatile boolean carregado;
    private static volatile long silencioMs = 1400L;
    private static final Set<String> wakeForte = new HashSet<>();
    private static final Set<String> wakeFraca = new HashSet<>();
    private static final Map<String, List<String>> verbos = new HashMap<>();
    private static final Map<String, List<String>> assuntos = new HashMap<>();
    private static final Map<String, String> dicas = new HashMap<>();
    private static final List<String[]> combinacoes = new ArrayList<>();
    // V138: nome canonico -> pronuncias/transcricoes provaveis.
    // Um detector so, da K-ONVERSA, usado por todas as IAs.
    private static final Map<String, List<String>> nomesIas =
            new java.util.LinkedHashMap<>();
    static final class Chamado {
        final String nome; final String resto; final String ouvido;
        Chamado(String n, String r, String o) { nome=n; resto=r; ouvido=o; }
    }
    private static void nomeIa(String nome, String... formas) {
        List<String> l = nomesIas.get(nome);
        if (l == null) { l = new ArrayList<>(); nomesIas.put(nome, l); }
        for (String f : formas) {
            String n = ComandosKai.normalizar(f);
            if (!n.isEmpty() && !l.contains(n)) l.add(n);
        }
    }
    static {
        nomeIa("KORVIL","korvil","corvil","corville","curvil","corville app","k orvil");
        nomeIa("K-ALMA","k alma","kalma","calma","k a l m a");
        nomeIa("K-AFORTUNADO","k afortunado","kafortunado","cafortunado","afortunado");
        nomeIa("K-TP","k tp","ktp","k t p","catepe","ka te pe");
        nomeIa("SISTEMA K","sistema k","sistema ca","sistema ka");
        nomeIa("GENESIS","genesis","geneses","genese","gemeos");
        nomeIa("K-O.D","k o d","kod","code","codigo k","ka o de");
        nomeIa("K-ONECTOR","k onector","konector","conector","connector","conecta");
        nomeIa("ESTRUTUARIO","estrutuario","estruturario","esqueleto");
        nomeIa("K-UANTUS","k uantus","kuantus","quantus","quantos k");
        nomeIa("S.O.K","s o k","sok","soque","esse o ka");
        nomeIa("ALFA","alfa","alpha","cerebro alfa");
        nomeIa("K-LONE","k lone","klone","clone","ca clone");
        nomeIa("K-O.R","k o r","kor","cor","ka o erre");
        nomeIa("K-B.D","k b d","kbd","cabe de","ka be de","banco de dados");
        nomeIa("K-ONVERSA","k onversa","konversa","conversa","boca e voz");
        nomeIa("ARMAGEDOM","armagedom","armageddon","armagedon","coracao vigia");
        nomeIa("FORJA","forja","nucleo forja");
        nomeIa("K-OMFOME","k omfome","komfome","com fome","estomago");
        nomeIa("K-A.I","k a i","kai","cai","kay","cay","kaii","caio");
        nomeIa("K-EDITOR","k editor","keditor","editor","maos editor");
        nomeIa("ESCRITUARIO","escrituario","escriturario","livro dicionario");
        nomeIa("APOCALIPSE","apocalipse","pernas apocalipse");
        nomeIa("OMEGA","omega","pes omega");
        nomeIa("K.L","k l","kl","caele","ka ele","loja k l");
        nomeIa("K-ARA","k ara","kara","cara armadura","armadura preta");
    }

    static {
        // Pronuncias do dicionario ja valem antes de ler arquivo.
        wakeForte.addAll(java.util.Arrays.asList(
                "kai", "kay", "cay", "kaii"));
        wakeFraca.add("cai");
    }

    static long silencioMs() { return silencioMs; }

    // ---------- carga: cache local -> embutido; online atualiza ----------
    static void iniciar(final Context c) {
        if (c == null) return;
        carregar(c);
        final Context app = c.getApplicationContext();
        new Thread(() -> {
            SharedPreferences p = app.getSharedPreferences(
                    "konversa_voz", Context.MODE_PRIVATE);
            long ultima = p.getLong("ultima_busca", 0L);
            boolean temCache = arquivoCache(app, "dicionario.json").exists()
                    && arquivoCache(app, "fluxo.json").exists();
            if (temCache && System.currentTimeMillis() - ultima < 6 * 3600000L) {
                return;
            }
            // V148: dicionario/fluxo so baixa no Wi-Fi (nunca dados).
            if (!RedeKorvil.wifiLigado(app)) return;
            boolean baixou = baixar(app, URL_DICIONARIO, "dicionario.json");
            baixou = baixar(app, URL_FLUXO, "fluxo.json") || baixou;
            p.edit().putLong("ultima_busca", System.currentTimeMillis())
                    .apply();
            if (baixou) {
                carregado = false;
                carregar(app);
            }
        }).start();
    }

    private static File arquivoCache(Context c, String nome) {
        File pasta = new File(c.getFilesDir(), "konversa-voz");
        //noinspection ResultOfMethodCallIgnored
        pasta.mkdirs();
        return new File(pasta, nome);
    }

    private static boolean baixar(Context c, String url, String nome) {
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL(url).openConnection();
            h.setConnectTimeout(6000);
            h.setReadTimeout(8000);
            h.setRequestProperty("User-Agent", "KORVIL-Kai");
            if (h.getResponseCode() != 200) return false;
            String texto = lerTudo(h.getInputStream(), 262144);
            new JSONObject(texto); // so aceita JSON valido
            File destino = arquivoCache(c, nome);
            File tmp = new File(destino.getParentFile(), nome + ".tmp");
            FileOutputStream out = new FileOutputStream(tmp);
            out.write(texto.getBytes("UTF-8"));
            out.close();
            //noinspection ResultOfMethodCallIgnored
            destino.delete();
            return tmp.renameTo(destino);
        } catch (Exception e) {
            return false;
        } finally {
            if (h != null) h.disconnect();
        }
    }

    static String lerTudo(InputStream in, int maximo) throws Exception {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) > 0) {
            o.write(b, 0, n);
            if (o.size() > maximo) throw new Exception("grande demais");
        }
        return o.toString("UTF-8");
    }

    private static String lerCacheOuEmbutido(Context c, String nome,
                                             String embutido) {
        try {
            File f = arquivoCache(c, nome);
            if (f.exists() && f.length() > 2 && f.length() < 262144) {
                String t = lerTudo(new FileInputStream(f), 262144);
                new JSONObject(t);
                return t;
            }
        } catch (Exception ignorado) { }
        return embutido;
    }

    private static synchronized void carregar(Context c) {
        if (carregado) return;
        // Padroes embutidos (mesmos do dicionario publicado), para
        // funcionar mesmo antes de qualquer leitura de arquivo.
        wakeForte.addAll(java.util.Arrays.asList(
                "kai", "kay", "cay", "kaii"));
        wakeFraca.add("cai");
        try {
            JSONObject dic = new JSONObject(lerCacheOuEmbutido(c,
                    "dicionario.json", KonversaDados.DICIONARIO_EMBUTIDO));
            JSONObject wake = dic.optJSONObject("wake_word");
            if (wake != null) {
                JSONArray pron = wake.optJSONArray("pronuncias");
                if (pron != null) {
                    for (int i = 0; i < pron.length(); i++) {
                        String p = ComandosKai.normalizar(pron.optString(i));
                        for (String tok : p.split("[^a-z0-9]+")) {
                            if (tok.isEmpty() || tok.equals("ei")
                                    || tok.equals("oi") || tok.equals("o")
                                    || tok.equals("ai") && p.contains(" ")) {
                                continue;
                            }
                            if (tok.equals("cai")) wakeFraca.add(tok);
                            else if (tok.length() >= 3) wakeForte.add(tok);
                        }
                    }
                }
            }
            JSONObject nomesDic = dic.optJSONObject("nomes_ias_pronuncia");
            if (nomesDic != null) {
                Iterator<String> itN = nomesDic.keys();
                while (itN.hasNext()) {
                    String nome = itN.next();
                    JSONArray formas = nomesDic.optJSONArray(nome);
                    if (formas == null) continue;
                    for (int i = 0; i < formas.length(); i++) {
                        nomeIa(nome, formas.optString(i));
                    }
                }
            }
            lerMapaListas(dic.optJSONObject("verbos_chave"), verbos);
            lerMapaListas(dic.optJSONObject("assuntos_chave"), assuntos);
            JSONObject d = dic.optJSONObject("dicas_por_assunto");
            if (d != null) {
                Iterator<String> it = d.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    dicas.put(ComandosKai.normalizar(k), d.optString(k));
                }
            }
            JSONArray comb = dic.optJSONArray("combinacoes_exemplo");
            if (comb != null) {
                for (int i = 0; i < comb.length(); i++) {
                    JSONObject o = comb.optJSONObject(i);
                    if (o == null) continue;
                    JSONArray chaves = o.optJSONArray("chaves");
                    if (chaves == null) continue;
                    String[] linha = new String[chaves.length() + 1];
                    for (int j = 0; j < chaves.length(); j++) {
                        linha[j] = ComandosKai.normalizar(
                                chaves.optString(j));
                    }
                    linha[chaves.length()] = o.optString("comando");
                    combinacoes.add(linha);
                }
            }
            JSONObject fluxo = new JSONObject(lerCacheOuEmbutido(c,
                    "fluxo.json", KonversaDados.FLUXO_EMBUTIDO));
            // V148: rapido sem cortar pausa curta. O fluxo antigo
            // mandava 3s e parecia travado; teto leve de 1,4s.
            double seg = fluxo.optDouble("silencio_fim_de_fala_segundos", 1.4);
            if (seg >= 1.0 && seg <= 10.0)
                silencioMs = Math.min(1400L, (long) (seg * 1000.0));
        } catch (Exception ignorado) {
            // Fica nos padroes embutidos acima; nunca quebra a voz.
        }
        carregado = true;
    }

    private static void lerMapaListas(JSONObject origem,
                                      Map<String, List<String>> destino) {
        if (origem == null) return;
        Iterator<String> it = origem.keys();
        while (it.hasNext()) {
            String original = it.next();
            String chave = ComandosKai.normalizar(original);
            JSONArray lista = origem.optJSONArray(original);
            if (lista == null) continue;
            List<String> valores = new ArrayList<>();
            for (int i = 0; i < lista.length(); i++) {
                valores.add(ComandosKai.normalizar(lista.optString(i)));
            }
            destino.put(chave, valores);
        }
    }

    // ---------- wake word "Kai" (sem falso positivo grosseiro) ----------
    /**
     * "Kai" como chamada: pronuncia forte (kai/kay/cay/kaii, "k ai")
     * no comeco da frase ou apos vocativo (ei/oi/ola/hey/alo);
     * pronuncia fraca ("cai", de cai/cai com acento) so sozinha, no
     * comeco ou apos vocativo — "ele cai amanha" nao acorda o Kai.
     */
    static boolean chamouKai(String fraseOriginal) {
        if (fraseOriginal == null) return false;
        String baixa = ComandosKai.normalizar(fraseOriginal);
        List<String> tok = tokens(baixa);
        for (int i = 0; i < tok.size() && i <= 3; i++) {
            String t = tok.get(i);
            boolean vocativoAntes = i > 0 && ehVocativo(tok.get(i - 1));
            if (wakeForte.contains(t)
                    && (i == 0 || vocativoAntes || i <= 1)) return true;
            if (wakeFraca.contains(t)
                    && (tok.size() == 1 || i == 0 || vocativoAntes)) {
                return true;
            }
            if (t.equals("k") && i + 1 < tok.size()
                    && (tok.get(i + 1).equals("ai")
                            || tok.get(i + 1).equals("a")
                                    && i + 2 < tok.size()
                                    && tok.get(i + 2).equals("i"))) {
                return true;
            }
            if (!ehVocativo(t) && !t.equals("o") && !t.equals("a")) break;
        }
        return false;
    }

    /** V138: qualquer IA pelo nome, no inicio/vocativo ou chamada
     *  clara no meio. Palavras comuns (calma, clone, editor, cara)
     *  so acordam no inicio/vocativo, para nao atrapalhar conversa. */
    static Chamado detectarChamado(String fraseOriginal) {
        if (fraseOriginal == null) return null;
        List<String> tok = tokens(ComandosKai.normalizar(fraseOriginal));
        if (tok.isEmpty()) return null;
        Chamado melhor = null; int melhorPos = 99; int melhorTam = 0;
        for (Map.Entry<String, List<String>> e : nomesIas.entrySet()) {
            for (String forma : e.getValue()) {
                List<String> ft = tokens(forma);
                if (ft.isEmpty() || ft.size() > tok.size()) continue;
                for (int i = 0; i + ft.size() <= tok.size(); i++) {
                    boolean igual = true;
                    for (int j = 0; j < ft.size(); j++) {
                        if (!tok.get(i+j).equals(ft.get(j))) { igual=false; break; }
                    }
                    if (!igual) continue;
                    boolean inicio = i == 0 || (i <= 2 && ehVocativo(tok.get(i-1)));
                    boolean formaFraca = forma.equals("calma") || forma.equals("clone")
                            || forma.equals("editor") || forma.equals("conversa")
                            || forma.equals("cai") || forma.equals("cor");
                    boolean nomeForte = !formaFraca && (forma.length() >= 5 || ft.size() > 1
                            || forma.equals("kai") || forma.equals("alfa")
                            || forma.equals("forja") || forma.equals("omega")
                            || forma.equals("sok") || forma.equals("kor")
                            || forma.equals("kod"));
                    if (!inicio && !(nomeForte && i <= 4)) continue;
                    if (i < melhorPos || (i == melhorPos && ft.size() > melhorTam)) {
                        StringBuilder resto = new StringBuilder();
                        for (int j = i + ft.size(); j < tok.size(); j++) {
                            if (resto.length() > 0) resto.append(' ');
                            resto.append(tok.get(j));
                        }
                        melhor = new Chamado(e.getKey(), resto.toString(), forma);
                        melhorPos = i; melhorTam = ft.size();
                    }
                }
            }
        }
        return melhor;
    }
    static boolean chamouAlgumaIa(String f) { return detectarChamado(f) != null; }

    /** V148: resposta com personalidade de cada IA, variada pelo
     *  horario/frequencia, nunca a frase generica repetida. So e
     *  falada se ele chamar e ficar em silencio; com comando na
     *  mesma frase, quem responde e o comando, sem enrolacao. */
    static String saudacao(String nome) {
        String n = nomeSimples(nome);
        long h = System.currentTimeMillis() / 60000L;
        String[] kai = {"Fala comigo, Criador. To aqui.",
            "Aqui, Criador. Manda.",
            "Ouvindo, Criador. O que a gente faz agora?",
            "Presente, Criador. Pode falar do teu jeito."};
        String[] geral = {n + " aqui, Criador. Manda.",
            "Sou eu, Criador: " + n + ". Pode falar.",
            n + " ouvindo, Criador. O que voce quer?",
            "Aqui e " + n + ", Criador. Fala comigo."};
        String[] lista = "K-A.I".equals(nome) ? kai : geral;
        return lista[(int) (h % lista.length)];
    }
    // Nome simples falado/mostrado: sem acento, sem ponto, sem traco.
    static String nomeSimples(String nome) {
        if (nome == null) return "Kai";
        switch (nome) {
            case "KORVIL": return "Korvil"; case "K-ALMA": return "Kalma";
            case "K-AFORTUNADO": return "Kafortunado"; case "K-TP": return "Ktp";
            case "SISTEMA K": return "Sistema K"; case "GENESIS": return "Genesis";
            case "K-O.D": return "Kod"; case "K-ONECTOR": return "Konector";
            case "ESTRUTUARIO": return "Estrutuario"; case "K-UANTUS": return "Kuantus";
            case "S.O.K": return "Sok"; case "ALFA": return "Alfa";
            case "K-LONE": return "Klone"; case "K-O.R": return "Kor";
            case "K-B.D": return "Kbd"; case "K-ONVERSA": return "Konversa";
            case "ARMAGEDOM": return "Armagedom"; case "FORJA": return "Forja";
            case "K-OMFOME": return "Komfome"; case "K-A.I": return "Kai";
            case "K-EDITOR": return "Keditor"; case "ESCRITUARIO": return "Escrituario";
            case "APOCALIPSE": return "Apocalipse"; case "OMEGA": return "Omega";
            case "K.L": return "Kl"; case "K-ARA": return "Kara";
            default: return nome.replace(".","").replace("-","");
        }
    }
    static String repoDaIa(String nome) {
        if (nome == null) return "kai";
        switch (nome) {
            case "KORVIL": case "K-ARA": return "korvil-app";
            case "K-ALMA": return "kalma"; case "K-AFORTUNADO": return "kafortunado";
            case "K-TP": return "ktp"; case "SISTEMA K": return "sistemak";
            case "GENESIS": return "genesis"; case "K-O.D": case "K-ONECTOR": return "kod";
            case "ESTRUTUARIO": case "ESCRITUARIO": case "ALFA": return "alfa";
            case "K-UANTUS": return "kuantus"; case "S.O.K": return "sok";
            case "K-LONE": return "klone"; case "K-O.R": return "kor";
            case "K-B.D": return "kbd"; case "K-ONVERSA": return "konversa";
            case "ARMAGEDOM": return "armageddon"; case "FORJA": return "forja";
            case "K-OMFOME": return "komfome"; case "K-A.I": return "kai";
            case "K-EDITOR": return "keditor"; case "APOCALIPSE": return "apocalipse";
            case "OMEGA": return "omega"; case "K.L": return "kloja";
            default: return "kai";
        }
    }
    static String chaveIcone(String nome) {
        if (nome == null) return "kai";
        switch (nome) {
            case "KORVIL": return "korvil"; case "K-ALMA": return "alma";
            case "K-AFORTUNADO": return "afort"; case "K-TP": return "ktp";
            case "SISTEMA K": return "sistema"; case "GENESIS": return "genesis";
            case "K-O.D": return "kod"; case "K-ONECTOR": return "konector";
            case "ESTRUTUARIO": return "estrutuario"; case "K-UANTUS": return "kuantus";
            case "S.O.K": return "sok"; case "ALFA": return "alfa";
            case "K-LONE": return "klone"; case "K-O.R": return "kor";
            case "K-B.D": return "kbd"; case "K-ONVERSA": return "konversa";
            case "ARMAGEDOM": return "armagedom"; case "FORJA": return "forja";
            case "K-OMFOME": return "delivery"; case "K-A.I": return "kai";
            case "K-EDITOR": return "keditor"; case "ESCRITUARIO": return "escrituario";
            case "APOCALIPSE": return "apocalipse"; case "OMEGA": return "omega";
            case "K.L": return "loja"; case "K-ARA": return "kara";
            default: return "kai";
        }
    }
    /** Frequencia/preferencia/conceito: aprende sem guardar senha;
     *  K-TP treina, ALFA guarda, K-B.D logica, K-O.D codifica. */
    static void registrarAprendizado(Context c, Chamado ch, String comando) {
        if (c == null || ch == null) return;
        try {
            SharedPreferences p = c.getSharedPreferences(
                    "konversa_voz_aprendizado", Context.MODE_PRIVATE);
            SharedPreferences.Editor ed = p.edit();
            String chave = "ia_" + ComandosKai.normalizar(ch.nome)
                    .replaceAll("[^a-z0-9]+","_");
            ed.putInt(chave, p.getInt(chave, 0) + 1);
            ed.putString("ultima_ia", ch.nome);
            ed.putLong("ultima_chamada", System.currentTimeMillis());
            String baixa = ComandosKai.normalizar(comando == null ? "" : comando);
            String assunto = assuntoDe(baixa);
            if (assunto != null) {
                String a = "assunto_" + ComandosKai.normalizar(assunto)
                        .replaceAll("[^a-z0-9]+","_");
                ed.putInt(a, p.getInt(a, 0) + 1);
            }
            for (String t : tokens(baixa)) {
                if (t.length() >= 4) {
                    String k = "palavra_" + t;
                    ed.putInt(k, Math.min(9999, p.getInt(k, 0) + 1));
                }
            }
            ed.apply();
        } catch (Exception ignorado) { }
    }
    static String resumoAprendizado(Context c) {
        try {
            SharedPreferences p = c.getSharedPreferences(
                    "konversa_voz_aprendizado", Context.MODE_PRIVATE);
            return "ultima IA chamada " + p.getString("ultima_ia","nenhuma")
                    + "; frequencias/preferencias da K-ONVERSA guardadas "
                    + "para K-TP treinar o cerebro do ALFA, K-B.D fazer "
                    + "as logicas e K-O.D codificar as linguagens";
        } catch (Exception e) { return "aprendizado de voz da K-ONVERSA"; }
    }

    private static boolean ehVocativo(String t) {
        return t.equals("ei") || t.equals("oi") || t.equals("ola")
                || t.equals("hey") || t.equals("alo") || t.equals("o")
                || t.equals("ai");
    }

    static List<String> tokens(String baixa) {
        List<String> lista = new ArrayList<>();
        if (baixa == null) return lista;
        for (String t : baixa.split("[^a-z0-9]+")) {
            if (!t.isEmpty()) lista.add(t);
        }
        return lista;
    }

    /** Comando que veio na mesma frase depois do "Kai", ou "". */
    static String restoAposKai(String fraseOriginal) {
        if (fraseOriginal == null) return "";
        List<String> tok = tokens(ComandosKai.normalizar(fraseOriginal));
        int fimWake = -1;
        for (int i = 0; i < tok.size() && i <= 3; i++) {
            String t = tok.get(i);
            if (wakeForte.contains(t) || wakeFraca.contains(t)) {
                fimWake = i;
                break;
            }
            if (t.equals("k") && i + 1 < tok.size()
                    && tok.get(i + 1).equals("ai")) {
                fimWake = i + 1;
                break;
            }
            if (!ehVocativo(t) && !t.equals("o") && !t.equals("a")) break;
        }
        if (fimWake < 0 || fimWake + 1 >= tok.size()) return "";
        // Recorta o original pelo mesmo numero de palavras.
        String[] palavras = fraseOriginal.trim().split("\\s+");
        int pular = fimWake + 1;
        if (pular >= palavras.length) return "";
        StringBuilder resto = new StringBuilder();
        for (int i = pular; i < palavras.length; i++) {
            if (resto.length() > 0) resto.append(' ');
            resto.append(palavras[i]);
        }
        return resto.toString().replaceAll("^[\\s,.:;!-]+", "").trim();
    }

    // ---------- assunto: verbo + palavra-chave combinados ----------
    /** Assunto detectado combinando verbos e palavras-chave, ou null. */
    static String assuntoDe(String baixa) {
        if (baixa == null) return null;
        // Combinacoes do dicionario primeiro (chaves juntas = comando).
        String melhor = null;
        int melhorPontos = 0;
        for (String[] comb : combinacoes) {
            int pontos = 0;
            for (int i = 0; i < comb.length - 1; i++) {
                if (!comb[i].isEmpty() && contemChave(baixa, comb[i])) {
                    pontos++;
                }
            }
            if (pontos >= 2 && pontos > melhorPontos) {
                melhorPontos = pontos;
                melhor = comb[comb.length - 1];
            }
        }
        if (melhor != null) return melhor;
        for (Map.Entry<String, List<String>> e : assuntos.entrySet()) {
            for (String palavra : e.getValue()) {
                if (contemChave(baixa, palavra)) return e.getKey();
            }
        }
        return null;
    }

    static boolean contemChave(String baixa, String chave) {
        if (chave == null || chave.isEmpty()) return false;
        if (chave.contains(" ")) return baixa.contains(chave);
        for (String t : tokens(baixa)) {
            if (t.equals(chave) || t.startsWith(chave)
                    && chave.length() >= 4) return true;
        }
        return false;
    }

    private static boolean temVerbo(String baixa, String... formas) {
        for (String f : formas) if (contemChave(baixa, f)) return true;
        return false;
    }

    /** Dica/aviso curto conforme o assunto, ou null. */
    static String dicaPara(String baixa) {
        if (baixa == null) return null;
        if (temVerbo(baixa, "apagar", "apaga", "excluir", "deletar")) {
            return "Aviso: nada é apagado sem a tua confirmação; "
                    + "o original vai para a lixeira KORVIL quando der.";
        }
        if (temVerbo(baixa, "postar", "posta", "publicar", "publica")) {
            return "Dica: confere o texto e a rede antes de postar, "
                    + "porque depois de postado nem sempre dá para desfazer.";
        }
        if (temVerbo(baixa, "mandar", "manda", "enviar", "envia")
                && (baixa.contains("mensagem") || baixa.contains("whatsapp")
                        || baixa.contains("email") || baixa.contains("gmail"))) {
            return "Dica: confirma destinatário e texto antes de enviar.";
        }
        if (baixa.contains("bateria") || baixa.contains("carregador")
                || baixa.contains("solar")) {
            return "Dica: eu aviso se a bateria ficar abaixo de 20% "
                    + "ou se a fonte desconectar.";
        }
        if (baixa.contains("link") || baixa.contains("golpe")
                || baixa.contains("suspeito") || baixa.contains("virus")) {
            return "Aviso: link suspeito não se abre sem conferir a "
                    + "origem; eu não bloqueio nada sozinho.";
        }
        if (baixa.contains("senha") || baixa.contains("chave")
                || baixa.contains("token")) {
            return "Aviso: senha e chave nunca vão para chat, código "
                    + "nem repositório; só no cofre do aparelho.";
        }
        String assunto = assuntoDe(baixa);
        if (assunto != null) {
            String dica = dicas.get(ComandosKai.normalizar(assunto));
            if (dica != null && !dica.isEmpty()) return dica + ".";
        }
        return null;
    }

    // ---------- confirmacao so no destrutivo/irreversivel ----------
    static boolean ehDestrutivo(String baixa) {
        if (baixa == null || baixa.isEmpty()) return false;
        // Idiomas e usos reversiveis nao pedem confirmacao.
        if (baixa.contains("manda ver") || baixa.contains("manda brasa")
                || baixa.contains("apaga o flash")
                || baixa.contains("apaga a lanterna")
                || baixa.contains("apaga a luz")
                || baixa.contains("desliga o flash")) return false;
        if (temVerbo(baixa, "apagar", "apaga", "excluir", "exclui",
                "deletar", "deleta", "formatar", "formata", "resetar",
                "desinstalar", "desinstala")) return true;
        if (temVerbo(baixa, "postar", "posta", "publicar", "publica")
                && !baixa.contains("como postar")
                && !baixa.contains("como publicar")) return true;
        if (temVerbo(baixa, "pagar", "paga", "comprar", "compra",
                "transferir", "transfere", "pix")
                && (baixa.contains("reais") || baixa.contains("real")
                        || baixa.contains("pix") || baixa.contains("conta")
                        || baixa.contains("comprar") || baixa.contains("compra"))) {
            return true;
        }
        if ((baixa.contains("desliga") || baixa.contains("reinicia")
                || baixa.contains("desligar") || baixa.contains("reiniciar"))
                && (baixa.contains("celular") || baixa.contains("aparelho")
                        || baixa.contains("computador"))) return true;
        if (baixa.startsWith("responde ") || baixa.startsWith("responder ")) {
            return true;
        }
        if (temVerbo(baixa, "mandar", "manda", "enviar", "envia", "dispara")
                && (baixa.contains("mensagem") || baixa.contains("whatsapp")
                        || baixa.contains("telegram")
                        || baixa.contains("instagram")
                        || baixa.contains("email") || baixa.contains("gmail")
                        || baixa.contains("sms") || baixa.contains("recado")
                        || baixa.contains("foto") || baixa.contains("video")
                        || baixa.contains("arquivo"))) return true;
        return baixa.contains("cancelar assinatura")
                || baixa.contains("cancelar conta")
                || baixa.contains("apagar conta")
                || baixa.contains("excluir conta");
    }

    /** true = sim, false = nao, null = nao entendi (perguntar de novo). */
    static Boolean respostaConfirmacao(String baixa) {
        if (baixa == null) return null;
        List<String> tok = tokens(baixa);
        for (String t : tok) {
            if (t.equals("nao") || t.equals("cancela") || t.equals("cancelar")
                    || t.equals("para") || t.equals("esquece")
                    || t.equals("negativo") || t.equals("nunca")) {
                return Boolean.FALSE;
            }
        }
        for (String t : tok) {
            if (t.equals("sim") || t.equals("pode") || t.equals("confirma")
                    || t.equals("confirmo") || t.equals("manda")
                    || t.equals("envia") || t.equals("posta")
                    || t.equals("apaga") || t.equals("quero")
                    || t.equals("vai") || t.equals("certeza")
                    || t.equals("faz") || t.equals("beleza")
                    || t.equals("certo") || t.equals("ok")) {
                return Boolean.TRUE;
            }
        }
        return null;
    }

    // ---------- respostas locais rapidas (sem esperar API) ----------
    /**
     * Comando/pergunta conhecida resolvida no aparelho, na hora.
     * Retorna null quando nao e daqui (segue o fluxo normal).
     * Nunca inventa: so fato do aparelho ou do dicionario/memoria.
     */
    static String respostaRapidaLocal(Context c, String baixa) {
        if (baixa == null || baixa.isEmpty()) return null;
        if (baixa.equals("oi") || baixa.equals("ola") || baixa.equals("opa")
                || baixa.startsWith("bom dia") || baixa.startsWith("boa tarde")
                || baixa.startsWith("boa noite")) {
            return "Oi, Criador. Estou aqui, ouvindo. "
                    + "Fala o comando que eu executo.";
        }
        if (baixa.contains("obrigado") || baixa.contains("obrigada")
                || baixa.contains("valeu")) {
            return "De nada, Criador. É só chamar: Kai.";
        }
        if (baixa.contains("quem e voce") || baixa.contains("seu nome")
                || baixa.contains("teu nome") || baixa.equals("quem e o kai")) {
            return "Sou o Kai, o K-A.I do KORVIL, Criador. "
                    + "Minha voz e pronúncia são da K-ONVERSA.";
        }
        if (baixa.contains("que horas") || baixa.equals("horas")
                || baixa.contains("hora agora")) {
            java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat(
                    "HH:mm", new java.util.Locale("pt", "BR"));
            return "Agora são " + fmt.format(new java.util.Date())
                    + ", Criador.";
        }
        if (baixa.contains("que dia e hoje") || baixa.contains("data de hoje")
                || baixa.equals("que dia e") || baixa.contains("dia da semana")) {
            java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat(
                    "EEEE, d 'de' MMMM 'de' yyyy",
                    new java.util.Locale("pt", "BR"));
            return "Hoje é " + fmt.format(new java.util.Date()) + ", Criador.";
        }
        if (baixa.contains("bateria")
                && (baixa.contains("quanto") || baixa.contains("por cento")
                        || baixa.contains("nivel") || baixa.contains("carga")
                        || baixa.equals("bateria"))) {
            try {
                android.content.Intent bateria = c.registerReceiver(null,
                        new android.content.IntentFilter(
                                android.content.Intent.ACTION_BATTERY_CHANGED));
                if (bateria != null) {
                    int nivel = bateria.getIntExtra(
                            android.os.BatteryManager.EXTRA_LEVEL, -1);
                    int escala = bateria.getIntExtra(
                            android.os.BatteryManager.EXTRA_SCALE, 100);
                    int ligado = bateria.getIntExtra(
                            android.os.BatteryManager.EXTRA_PLUGGED, 0);
                    int pct = escala > 0 ? nivel * 100 / escala : nivel;
                    if (pct >= 0) {
                        return "Bateria em " + pct + " por cento, Criador"
                                + (ligado != 0 ? ", carregando agora." : ".");
                    }
                }
            } catch (Exception ignorado) { }
            return "Não consegui ler a bateria agora, Criador. "
                    + "Não vou inventar o número.";
        }
        if (baixa.equals("ajuda") || baixa.contains("o que voce faz")
                || baixa.contains("o que voce sabe fazer")
                || baixa.contains("quais comandos")) {
            return "Fala \"Kai\" uma vez, eu bipo e escuto o comando "
                    + "inteiro sem interromper; 3 segundos de silêncio e "
                    + "eu executo. Exemplos: abre o WhatsApp, liga o "
                    + "flash, que horas são, bateria, manda mensagem "
                    + "(confirmo antes), traduz a tela, resume a tela, "
                    + "sincroniza a memória, pesquisa na internet. "
                    + "O que eu não souber, eu pergunto; não invento.";
        }
        if (baixa.contains("limites") || baixa.contains("limite honesto")
                || baixa.contains("voce promete")
                || baixa.contains("funciona com a tela apagada")) {
            return LIMITES;
        }
        return null;
    }

    /** Pergunta de conhecimento (vai p/ memoria local antes da API). */
    static boolean ehPergunta(String baixa) {
        if (baixa == null) return false;
        String[] comecos = {"o que e", "o que sao", "quem e", "quem foi",
                "como funciona", "como faz", "como fazer", "qual e",
                "quais sao", "quando foi", "quando e", "onde fica",
                "onde esta", "por que", "porque", "explica", "explique",
                "me fala sobre", "fala sobre", "o que significa",
                "significado de", "para que serve", "pra que serve",
                "voce sabe", "sabe me dizer", "me diz", "conta sobre"};
        for (String p : comecos) if (baixa.startsWith(p)) return true;
        return baixa.contains(" o que e ") || baixa.contains(" como funciona");
    }
}
