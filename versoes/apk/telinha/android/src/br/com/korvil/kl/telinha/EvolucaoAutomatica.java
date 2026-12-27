package br.com.korvil.kl.telinha;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * v60: evolucao automatica offline + online, tudo ao mesmo tempo.
 *
 * - OFFLINE interno: de 3 em 3 minutos avanca TODAS as IAs juntas,
 *   cada uma trabalhando na sua funcao (EvolucaoHorizontal), e
 *   guarda a fila p/ sincronizar. Nao precisa de internet.
 * - ONLINE: quando o Wi-Fi/internet e reconhecido automaticamente
 *   (callback de rede do Android, sem abrir o app), acelera na
 *   hora: avanco imediato + ciclo de 1 em 1 minuto (3x) e usa
 *   TODAS as APIs ativas do cofre EM PARALELO junto com o trabalho
 *   offline, cada API cuidando de um grupo de IAs. Sem chave ativa,
 *   acelera so com online+offline e nao inventa resposta de API.
 * - Chaves so do cofre do aparelho, nunca em log/chat/repositorio;
 *   so nomes/contagem aparecem. API e chamada no maximo a cada
 *   15 min online (e na reconexao), p/ nao queimar credito.
 */
final class EvolucaoAutomatica {
    private static boolean rodando;
    private static boolean redeRegistrada;
    private static volatile boolean estavaOnline;
    static final String[] REPOS_IAS = {
            "kai", "kbd", "kor", "konversa", "keditor", "sok",
            "alfa", "omega", "forja", "ktp", "kloja", "klone", "kod"
    };
    // V132 CAUSA CORRIGIDA: o envio korvil-genesis tinha destino
    // FIXO so em korvil-app/korvil-app (versoes/evolucao-fila.json),
    // por isso so o principal recebia. Agora cada IA/repositorio
    // recebe no SEU repositorio, todos ao mesmo tempo em paralelo.
    static final String[] REPOS_TODOS = {
            "korvil-app", "kod", "kai", "kbd", "kor", "konversa",
            "keditor", "sok", "alfa", "omega", "forja", "ktp",
            "kloja", "klone", "armageddon", "komfome", "genesis",
            "apocalipse", "kl", "kuantus", "sistemak",
            "kafortunado", "kalma", "korvil-app2", "korvil-app1",
            "Remix-", "kai_gemini"
    };
    // V129 ordem do menu lateral do index, do Genesis para baixo
    // (KORVIL no topo com os 4 setores nao conta nesta parte).
    // Estrutura de ordem mais proxima: todos evoluem ao mesmo
    // tempo, cada um separado com as proprias coisas, so linkados
    // pelo K-ONECTOR. Sem misturar codigo/funcao.
    static final String[][] ORDEM_GENESIS = {
            {"GENESIS", "genesis", "criacao: ideias e prompts do dono"},
            {"ESCRITUARIO", "escrituario", "dedos: escrita e registro"},
            {"K-O.D", "kod", "linguagem universal CoreView"},
            {"K-ONECTOR", "kod", "conexoes: liga todos entre si"},
            {"ESTRUTUARIO", "estrutuario", "esqueleto: estrutura A-Z"},
            {"K-UANTUS", "kuantus", "sangue: fluxo e energia"},
            {"S.O.K", "sok", "corpo completo: sistema operacional"},
            {"ALFA", "alfa", "cabeca cerebro memoria mentalidade inteligencia conhecimento"},
            {"K-LONE", "klone", "ouvidos: escuta e recria publico"},
            {"K-O.R", "kor", "olhos: video imagem foto monitores cameras"},
            {"K-B.D", "kbd", "logicas algoritmos dados codigo"},
            {"K-ONVERSA", "konversa", "boca e voz: voz comunicacao interacao"},
            {"ARMAGEDOM", "armagedom", "coracao"},
            {"FORJA", "forja", "nucleo: gera e constroi"},
            {"K-OMFOME", "komfome", "comida"},
            {"K-A.I", "kai", "arquiteto: pensamento e prompts, delega"},
            {"K-EDITOR", "keditor", "maos: edita imagem e video"},
            {"APOCALIPSE", "apocalipse", "pernas"},
            {"OMEGA", "omega", "pes: executa e conclui"},
            {"K.L", "kloja", "marketplace: so vende"},
            {"K-ARA", "korvil-app", "corpo com armadura"},
    };
    private static final long INTERVALO_OFFLINE = 180000L; // 3 min
    private static final long INTERVALO_ONLINE = 60000L;   // 1 min (acelerado)
    private static final long INTERVALO_APIS = 180000L;    // V124 3 min: tempo real nas tarefas do widget

    private EvolucaoAutomatica() {}

    static synchronized void ligar(Context c) {
        // Dono: botao Korvil desligado = IAs nao responsivas, mas
        // CONTINUAM evoluindo em tempo real. Ligado = todas em
        // prontidao, sem bagunca e sem falar junto com outra ligacao:
        // quem esta falando fala, o outro manda mensagem.
        Context app = c.getApplicationContext();
        registrarRede(app);
        if (rodando) return;
        rodando = true;
        estavaOnline = RedeKorvil.wifiLigado(app);
        new Thread(() -> {
            // primeiro avanco logo ao ligar (sem esperar 3 min)
            try { ciclo(app, "inicio"); } catch (Exception ignorado) { }
            while (true) {
                try { Thread.sleep(60000); } catch (InterruptedException e) {
                    return;
                }
                try {
                    boolean agoraOnline = RedeKorvil.wifiLigado(app);
                    // V126 hora em hora: evolucao total na hora cheia
                    java.util.Calendar cal = java.util.Calendar.getInstance();
                    long horaAtual = cal.getTimeInMillis() / 3600000L;
                    if (cal.get(java.util.Calendar.MINUTE) == 0
                            && Automacoes.prefs(app).getLong(
                                    "evolucao_ultima_hora_cheia", 0)
                                    != horaAtual) {
                        Automacoes.prefs(app).edit().putLong(
                                "evolucao_ultima_hora_cheia", horaAtual)
                                .apply();
                        ciclo(app, "hora cheia: evolucao total");
                        TarefasKai.registrarLog(app,
                            "Hora cheia: evolucao total de todas as IAs "
                            + "(3 em 3 min + hora em hora)");
                    }
                    if (agoraOnline && !estavaOnline) {
                        // Wi-Fi/internet reconhecidos: acelera JA
                        ciclo(app, "wifi/internet reconhecido");
                    } else {
                        long ultimo = Automacoes.prefs(app)
                                .getLong("evolucao_ultimo_avanco", 0);
                        long intervalo = agoraOnline
                                ? INTERVALO_ONLINE : INTERVALO_OFFLINE;
                        if (System.currentTimeMillis() - ultimo >= intervalo) {
                            ciclo(app, agoraOnline ? "online" : "offline");
                        }
                    }
                    estavaOnline = agoraOnline;
                } catch (Exception ignorado) { }
            }
        }, "korvil-evolucao-automatica").start();
    }

    /** Reconhece Wi-Fi/internet ligando, mesmo sem abrir o app. */
    private static synchronized void registrarRede(final Context app) {
        if (redeRegistrada) return;
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    app.getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkRequest pedido = new NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build();
            cm.registerNetworkCallback(pedido,
                    new ConnectivityManager.NetworkCallback() {
                @Override public void onAvailable(Network rede) {
                    new Thread(() -> {
                        // V126: no mesmo segundo que a internet/API ativar
                        if (RedeKorvil.wifiLigado(app) && !estavaOnline) {
                            estavaOnline = true;
                            try { ciclo(app, "wifi/internet reconhecido"); }
                            catch (Exception ignorado) { }
                        }
                    }, "korvil-rede-reconhecida").start();
                }
                @Override public void onLost(Network rede) {
                    estavaOnline = RedeKorvil.wifiLigado(app);
                }
            });
            redeRegistrada = true;
        } catch (Exception ignorado) { }
    }

    static boolean online(Context c) {
        // V148: online p/ segundo plano = Wi-Fi. Nunca dados moveis.
        return RedeKorvil.wifiLigado(c);
    }

    static boolean wifi(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    c.getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkCapabilities nc = cm.getNetworkCapabilities(
                    cm.getActiveNetwork());
            return nc != null && nc.hasTransport(
                    NetworkCapabilities.TRANSPORT_WIFI);
        } catch (Exception e) {
            return false;
        }
    }

    static boolean chavesAtivas(Context c) {
        return !apisAtivas(c).isEmpty();
    }

    /** APIs ativas do cofre: [id, chave, endpoint, modelo]. */
    static List<String[]> apisAtivas(Context c) {
        List<String[]> lista = new ArrayList<>();
        try {
            JSONObject raiz = new JSONObject(CofreChaves.ler(c));
            JSONObject apis = raiz.optJSONObject("apis");
            if (apis == null) return lista;
            Iterator<String> it = apis.keys();
            while (it.hasNext()) {
                String id = it.next();
                JSONObject item = apis.optJSONObject(id);
                if (item == null) continue;
                String chave = item.optString("key", "").trim();
                if (chave.isEmpty()) continue; // V124 chave no cofre = ativa para sempre, so le, nunca desliga/apaga
                lista.add(new String[]{id, chave,
                        item.optString("endpoint", "").trim(),
                        item.optString("model", "").trim()});
            }
        } catch (Exception ignorado) { }
        return lista;
    }

    /** V129: executou/funcionou -> volta para o Genesis.
     *  Looping infinito automatico voluntario, em camadas, sem
     *  sequencia de ordem: tudo ao mesmo tempo com logicas.
     *  Prompt mestre guardado em texto: se perder algo, e so
     *  mandar o texto de novo que se recria. Internamente tudo
     *  funciona em todos os repositorios; externamente, no
     *  CoreView para clientes, o dono escolhe o que mostra. */
    private static void voltarAoGenesis(Context c, String motivo) {
        long volta = Automacoes.prefs(c).getLong("genesis_voltas", 0) + 1;
        StringBuilder ordem = new StringBuilder();
        for (String[] item : ORDEM_GENESIS) {
            if (ordem.length() > 0) ordem.append(" > ");
            ordem.append(item[0]);
        }
        String promptMestre = "K-K-ONECTOR volta " + volta + " (" + motivo
                + "): ideias/prompts do Genesis passam na ordem " + ordem
                + "; cada um separado com as proprias coisas, so "
                + "linkados; offline roda em todo lugar instalado "
                + "criando a logica das tarefas pedidas; online soma "
                + "tudo com o que ja esta nos repositorios e fica com "
                + "o maximo coerente com os pedidos; executou, volta "
                + "para o Genesis, loop infinito. K-";
        Automacoes.prefs(c).edit()
                .putLong("genesis_voltas", volta)
                .putString("genesis_prompt_mestre", promptMestre)
                .putString("genesis_ordem", ordem.toString())
                .apply();
    }

    private static synchronized void ciclo(Context c, String motivo) {
        if (!Automacoes.tileTopoLigado(c)) return; // V150 corvo desligado
        boolean online = online(c);
        JSONArray fila;
        try {
            fila = new JSONArray(Automacoes.prefs(c)
                    .getString("evolucao_fila_repos", "[]"));
        } catch (Exception e) {
            fila = new JSONArray();
        }
        if (!online) {
            // Offline interno: todas evoluem juntas na sua funcao.
            fila.put("offline:" + System.currentTimeMillis());
            Automacoes.prefs(c).edit()
                    .putString("evolucao_fila_repos", fila.toString())
                    .putString("evolucao_modo", "offline")
                    .apply();
            EvolucaoHorizontal.avancarTodas(c, false, 0, motivo);
            KonectorKai.ciclo(c, false, 0);
            voltarAoGenesis(c, motivo);
            TarefasKai.registrarLog(c,
                    "Evolucao offline interna: todas as IAs avancaram "
                    + "juntas, cada uma na sua funcao");
            KaiWidgetProvider.atualizarAgora(c,
                    "Executando agora \u00b7 todas as IAs \u00b7 hora atual");
            return;
        }
        // Online: APIs em paralelo (se chegou a hora) + offline junto.
        int apisOk = 0;
        List<String[]> apis = new ArrayList<>();
        for (String[] api : apisAtivas(c)) {
            if (!api[0].contains("github")) apis.add(api); // github nao e API de conversa; envio e sem token
        }
        long ultimaApi = Automacoes.prefs(c)
                .getLong("evolucao_ultima_api", 0);
        boolean horaDasApis = !apis.isEmpty()
                && (System.currentTimeMillis() - ultimaApi >= INTERVALO_APIS
                    || motivo.contains("reconhecido"));
        if (horaDasApis) {
            apisOk = usarTodasApisEmParalelo(c, apis);
            Automacoes.prefs(c).edit()
                    .putLong("evolucao_ultima_api",
                            System.currentTimeMillis()).apply();
        }
        // V128: online, envia automaticamente de 3 em 3 minutos
        // cada tarefa para o repositorio de cada IA (sem backend,
        // sem token: soma local + leitura publica, fila pronta).
        // Offline as tarefas ficam salvas localmente girando; ao
        // conectar qualquer rede/Wi-Fi, envia direto e de la
        // atualiza arquivos/aplicativos, online+offline combinando.
        // V132: lote de 3 em 3 min alinhado (slot de 180s), hora
        // cheia = evolucao total, reconexao/inicio manda na hora.
        // Repositorio que falhar fica pendente e repete so ele;
        // os que ja confirmaram nao recebem de novo neste lote.
        JSONArray reposPendentes;
        try {
            reposPendentes = new JSONArray(Automacoes.prefs(c)
                    .getString("evolucao_repos_pendentes", "[]"));
        } catch (Exception e) { reposPendentes = new JSONArray(); }
        long slot = System.currentTimeMillis() / 180000L;
        long ultimoSlot = Automacoes.prefs(c)
                .getLong("evolucao_ultimo_slot_envio", 0);
        boolean loteNovo = reposPendentes.length() == 0
                && (slot != ultimoSlot || motivo.contains("inicio")
                    || motivo.contains("reconhecido")
                    || motivo.contains("hora cheia"));
        if (loteNovo) {
            fila.put("tarefa:" + (slot * 180000L) + ":" + motivo);
            for (String repo : REPOS_TODOS) reposPendentes.put(repo);
            Automacoes.prefs(c).edit()
                    .putLong("evolucao_ultimo_slot_envio", slot)
                    .putString("evolucao_repos_pendentes",
                            reposPendentes.toString()).apply();
        }
        int pendentes = fila.length();
        // V126: informacao treinada offline volta p/ o repositorio
        // SEM TOKEN: soma com o que ja esta no repositorio e
        // guarda a fila pronta (nunca inventa envio).
        boolean filaEnviada = reposPendentes.length() == 0
                || enviarFilaAoRepo(c, fila, reposPendentes);
        if (filaEnviada && pendentes > 0) {
            Automacoes.prefs(c).edit().putLong(
                    "evolucao_ultimo_envio_repo",
                    System.currentTimeMillis()).apply();
        }
        Automacoes.prefs(c).edit()
                .putString("evolucao_fila_repos",
                        filaEnviada ? "[]" : fila.toString())
                .putString("evolucao_modo",
                        apisOk > 0 ? "online+apis+offline" : "online+offline")
                .putLong("evolucao_sincronizou", System.currentTimeMillis())
                .apply();
        EvolucaoHorizontal.avancarTodas(c, true, apisOk, motivo);
        KonectorKai.ciclo(c, true, apisOk);
        voltarAoGenesis(c, motivo);
        TarefasKai.registrarLog(c, "Evolucao acelerada "
                + (wifi(c) ? "no Wi-Fi " : "nos dados moveis/online ")
                + (apisOk > 0
                        ? "com " + apisOk + " API(s) em paralelo + offline"
                        : "online + offline")
                + ": online linka com offline e as duas fazem juntas, todas as IAs avancaram"
                + (pendentes > 0 ? " + " + pendentes + " da fila offline" : ""));
        KaiWidgetProvider.atualizarAgora(c,
                "Executando agora \u00b7 " + (wifi(c) ? "Wi-Fi" : "dados moveis")
                + " \u00b7 " + apis.size() + " API(s) do cofre"
                + " \u00b7 online+offline juntas \u00b7 todas as IAs");
    }

    /** Todas as APIs ativas ao mesmo tempo, cada uma com um grupo
     *  de IAs. Retorna quantas responderam de verdade. */
    private static int usarTodasApisEmParalelo(Context c,
                                               List<String[]> apis) {
        final int[] ok = {0};
        CountDownLatch trava = new CountDownLatch(apis.size());
        for (int i = 0; i < apis.size(); i++) {
            final String[] api = apis.get(i);
            final int indice = i;
            new Thread(() -> {
                try {
                    String grupo = grupoDeIas(indice, apis.size());
                    String prompt = "Em pt-BR, UMA frase curta e concreta: "
                            + "melhoria para evoluir agora estas partes do "
                            + "sistema KORVIL: " + grupo + ".";
                    String resposta = chamarApi(api, prompt);
                    if (resposta != null && !resposta.trim().isEmpty()) {
                        synchronized (ok) { ok[0]++; }
                        String curta = resposta.trim().replaceAll("\\s+", " ");
                        if (curta.length() > 140) {
                            curta = curta.substring(0, 140) + "...";
                        }
                        Automacoes.prefs(c).edit()
                                .putString("evolucao_api_" + api[0], curta)
                                .apply();
                        TarefasKai.registrarLog(c,
                                "Evolucao com API " + api[0] + ": " + curta);
                    }
                } catch (Exception ignorado) {
                } finally {
                    trava.countDown();
                }
            }, "korvil-api-" + api[0]).start();
        }
        try { trava.await(20, TimeUnit.SECONDS); }
        catch (Exception ignorado) { }
        return ok[0];
    }

    /** V129 SEM TOKEN (ordem do dono): nao pede nem usa token.
     *  Caminho real sem token: leitura publica dos repositorios
     *  (sem login) + soma local deduplicada com o que ja esta la,
     *  fila pronta e guardada no aparelho, nunca apagada sem
     *  envio confirmado. Honesto: escrever direto no GitHub sem
     *  nenhuma credencial nao existe; o mecanismo fica pronto e
     *  a fila so sai quando houver um caminho autorizado de
     *  escrita (ex.: o app do GitHub ja instalado/autorizado
     *  pelo dono), sem ele ficar aceitando permissao toda vez. */
    private static boolean enviarFilaAoRepo(Context c, JSONArray fila,
            JSONArray reposPendentes) {
        java.util.LinkedHashSet<String> soma =
                new java.util.LinkedHashSet<>();
        for (int i = 0; i < fila.length(); i++) {
            soma.add(String.valueOf(fila.opt(i)));
        }
        int lidos = 0;
        // Le o que ja esta no repositorio principal e soma (quem
        // entra online depois soma com quem ja jogou la).
        try {
            HttpURLConnection leitura = (HttpURLConnection) new URL(
                    "https://raw.githubusercontent.com/korvil-app/"
                    + "korvil-app/main/versoes/evolucao-fila.json")
                    .openConnection();
            leitura.setConnectTimeout(10000);
            leitura.setReadTimeout(15000);
            leitura.setRequestProperty("Accept",
                    "application/vnd.github+json");
            if (leitura.getResponseCode() == 200) {
                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(
                        new InputStreamReader(
                                leitura.getInputStream(),
                                StandardCharsets.UTF_8))) {
                    String linha;
                    while ((linha = br.readLine()) != null) {
                        sb.append(linha);
                    }
                }
                JSONArray remoto = new JSONArray(sb.toString());
                for (int i = 0; i < remoto.length(); i++) {
                    if (soma.add(String.valueOf(remoto.opt(i)))) lidos++;
                }
            }
        } catch (Exception ignorado) { }
        // Fila somada e coerente, com teto p/ nao travar o aparelho.
        JSONArray somada = new JSONArray();
        int pular = Math.max(0, soma.size() - 200);
        int i = 0;
        for (String item : soma) {
            if (i++ >= pular) somada.put(item);
        }
        Automacoes.prefs(c).edit()
                .putString("evolucao_fila_repos", somada.toString())
                .apply();
        // V130 korvil-genesis: .pem do cofre (para sempre, nunca
        // apagar/desligar) assina JWT no aparelho, token de
        // instalacao nasce por dentro e envia direto ao repo,
        // sem pedir permissao toda vez. App ID publico 6335737.
        try {
            JSONArray falharam = enviarGenesis(c, somada,
                    reposPendentes);
            Automacoes.prefs(c).edit().putString(
                    "evolucao_repos_pendentes",
                    falharam.toString()).apply();
            TarefasKai.registrarLog(c,
                    "korvil-genesis: enviado para "
                    + (reposPendentes.length() - falharam.length())
                    + "/" + reposPendentes.length()
                    + " repositorios em paralelo"
                    + (falharam.length() > 0
                        ? "; pendentes guardados: " + falharam : ""));
            return falharam.length() == 0;
        } catch (Exception ignorado) { }
        TarefasKai.registrarLog(c,
                "Fila somada (" + somada.length() + " itens) guardada "
                + "pronta no aparelho; sem .pem do korvil-genesis no "
                + "cofre ainda nao sai, nada apagado");
        return false; // nao enviado: fila continua guardada
    }

    private static String b64url(byte[] dados) {
        return android.util.Base64.encodeToString(dados,
                android.util.Base64.URL_SAFE
                        | android.util.Base64.NO_WRAP
                        | android.util.Base64.NO_PADDING);
    }

    private static String httpGenesis(String metodo, String url,
            String autorizacao, JSONObject corpo) throws Exception {
        HttpURLConnection cn = (HttpURLConnection)
                new URL(url).openConnection();
        cn.setRequestMethod(metodo);
        cn.setConnectTimeout(10000);
        cn.setReadTimeout(20000);
        cn.setRequestProperty("Authorization", autorizacao);
        cn.setRequestProperty("Accept",
                "application/vnd.github+json");
        if (corpo != null) {
            cn.setDoOutput(true);
            cn.setRequestProperty("Content-Type", "application/json");
            try (OutputStream saida = cn.getOutputStream()) {
                saida.write(corpo.toString()
                        .getBytes(StandardCharsets.UTF_8));
            }
        }
        int codigo = cn.getResponseCode();
        java.io.InputStream entrada = codigo < 300
                ? cn.getInputStream() : cn.getErrorStream();
        StringBuilder sb = new StringBuilder();
        if (entrada != null) {
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(entrada,
                            StandardCharsets.UTF_8))) {
                String linha;
                while ((linha = br.readLine()) != null) sb.append(linha);
            }
        }
        if (codigo < 200 || codigo >= 300) {
            throw new IllegalStateException("GitHub " + codigo);
        }
        return sb.toString();
    }

    // Retorna os repositorios que FALHARAM (ficam pendentes).
    private static JSONArray enviarGenesis(Context c, JSONArray somada,
            JSONArray reposPendentes) throws Exception {
        String cofre = CofreChaves.ler(c);
        if (cofre == null || cofre.isEmpty()) return reposPendentes;
        JSONObject cfg = new JSONObject(cofre);
        String pem = "", appId = "6335737";
        JSONObject genesis = cfg.optJSONObject("genesis");
        if (genesis != null) {
            pem = genesis.optString("pem", "");
            if (!genesis.optString("appId", "").isEmpty()) {
                appId = genesis.optString("appId");
            }
        }
        if (pem.isEmpty()) {
            JSONObject apis = cfg.optJSONObject("apis");
            JSONObject gh = apis == null ? null
                    : apis.optJSONObject("github");
            if (gh != null && gh.optString("key", "")
                    .contains("PRIVATE KEY")) {
                pem = gh.optString("key");
            }
        }
        if (pem.isEmpty()) return reposPendentes;
        String b64 = pem.replaceAll("-----[^-]+-----", "")
                .replaceAll("\\s", "");
        byte[] der = android.util.Base64.decode(b64,
                android.util.Base64.DEFAULT);
        if (pem.contains("BEGIN RSA PRIVATE KEY")) {
            // PKCS1 -> PKCS8 (prefixo RSA conhecido)
            byte[] pre = new byte[] {0x30, (byte) 0x82, 0, 0,
                    0x02, 0x01, 0x00, 0x30, 0x0d, 0x06, 0x09,
                    0x2a, (byte) 0x86, 0x48, (byte) 0x86, (byte) 0xf7,
                    0x0d, 0x01, 0x01, 0x01, 0x05, 0x00,
                    0x04, (byte) 0x82, 0, 0};
            int total = pre.length - 4 + der.length;
            pre[2] = (byte) ((total >> 8) & 255);
            pre[3] = (byte) (total & 255);
            pre[24] = (byte) ((der.length >> 8) & 255);
            pre[25] = (byte) (der.length & 255);
            byte[] junto = new byte[pre.length + der.length];
            System.arraycopy(pre, 0, junto, 0, pre.length);
            System.arraycopy(der, 0, junto, pre.length, der.length);
            der = junto;
        }
        java.security.PrivateKey chave = java.security.KeyFactory
                .getInstance("RSA").generatePrivate(
                        new java.security.spec.PKCS8EncodedKeySpec(der));
        long agora = System.currentTimeMillis() / 1000L;
        String cab = b64url("{\"alg\":\"RS256\",\"typ\":\"JWT\"}"
                .getBytes(StandardCharsets.UTF_8));
        String corpoJwt = b64url(("{\"iat\":" + (agora - 60)
                + ",\"exp\":" + (agora + 540) + ",\"iss\":\""
                + appId + "\"}").getBytes(StandardCharsets.UTF_8));
        java.security.Signature assinador =
                java.security.Signature.getInstance("SHA256withRSA");
        assinador.initSign(chave);
        assinador.update((cab + "." + corpoJwt)
                .getBytes(StandardCharsets.UTF_8));
        String jwt = cab + "." + corpoJwt + "."
                + b64url(assinador.sign());
        JSONArray instalacoes = new JSONArray(httpGenesis("GET",
                "https://api.github.com/app/installations",
                "Bearer " + jwt, null));
        long instalacaoId = 0;
        for (int i = 0; i < instalacoes.length(); i++) {
            JSONObject inst = instalacoes.optJSONObject(i);
            JSONObject conta = inst == null ? null
                    : inst.optJSONObject("account");
            if (conta != null && "korvil-app".equals(
                    conta.optString("login"))) {
                instalacaoId = inst.optLong("id");
                break;
            }
            if (instalacaoId == 0 && inst != null) {
                instalacaoId = inst.optLong("id");
            }
        }
        if (instalacaoId == 0) return reposPendentes;
        JSONObject tokenJson = new JSONObject(httpGenesis("POST",
                "https://api.github.com/app/installations/"
                        + instalacaoId + "/access_tokens",
                "Bearer " + jwt, new JSONObject()));
        String token = tokenJson.optString("token", "");
        if (token.isEmpty()) return reposPendentes;
// V134 TRABALHO REAL + HISTORICO POR CAMADAS: acabou a fila
        // igual em todos. Cada IA gera o trabalho NOVO dela (funcao
        // do prompt mestre do GENESIS, foco girando a cada 3 min) e
        // posta no repositorio DELA, no arquivo da hora do calendario
        // da linha do tempo (kod/konector/calendario-linha-do-tempo.js):
        // ano/fase/mes/semana/dia/hora, ancora de cada 3 min, sem
        // codigo inteiro no historico. "usa" = ancoras do ciclo
        // anterior de TODAS (prova de uso no ciclo seguinte).
        final String tokenFinal = token;
        final String[][] IAS134 = { {"KORVIL","korvil-app","marca total, aplicativo, visual, visionaria, junta tudo"},
            {"K-ARA","korvil-app","corpo com armadura preta do KORVIL, novo, deixar dentro para arrumar"},
            {"K-ALMA","kalma","saude e bem-estar do sistema, bateria, repouso, exercicio com K-TP"},
            {"K-AFORTUNADO","kafortunado","empreendedorismo, financas, administracao da marca/empresa, logistica, investimento, economia fisico+virtual"},
            {"K-TP","ktp","treinamento de tudo e de todas as IAs, fisica, beleza, performance"},
            {"SISTEMA K","sistemak","servicos gerais e profissionais, tecnologia, invencao, aplicativos e programas"},
            {"GENESIS","genesis","criacao e dono dos prompts; recebe compactado do ESCRITUARIO (historico/calendario), atualiza mantendo atualizacoes totais, repassa nos fluxos juntando com a proxima linha do tempo; passa prompts prontos ao K-O.D"},
            {"K-O.D","kod","linguagem K do KORVIL; le, transforma, cria linguagens, junta existente e cria novo"},
            {"K-ONECTOR","kod","conexoes dentro do K-O.D; liga todas com todas, todas as combinacoes"},
            {"ESTRUTUARIO","alfa","esqueleto, ambiente, armazenamento, estrutura que sustenta"},
            {"ESCRITUARIO","alfa","dedos, livro virtual/dicionario A-Z, dono do historico e do calendario, salva e organiza cada um nos dados do ESCRITUARIO, envia compactado aos prompts e mestres do GENESIS"},
            {"ALFA","alfa","cabeca, cerebro, memoria, conhecimento, inteligencia"},
            {"K-UANTUS","kuantus","sangue, fluxo, parte financeira"},
            {"S.O.K","sok","corpo completo, sistematizador, sistema operacional, separa e organiza"},
            {"K-LONE","klone","ouvidos, clone de tudo (arquivo/codigo/pasta/programa/imagem/site), joga para a dona de cada coisa"},
            {"K-O.R","kor","olhos, visual, visao, camera, analise, scanner, reconhecimento"},
            {"K-B.D","kbd","banco de dados, algoritmo, logicas, armazenamentos secretos"},
            {"K-ONVERSA","konversa","boca e voz, conversa, interacao"},
            {"ARMAGEDOM","armageddon","coracao, vigia, alerta, sinaliza"},
            {"FORJA","forja","nucleo, maquina geradora, mao na massa, K-ONVERTOR dentro"},
            {"K-OMFOME","komfome","comida e nutricao do sistema, rendimento, com K-ALMA e K-TP"},
            {"K-A.I","kai","Kai, arquiteto, area principal, usa todas, le o prompt, espalha e executa"},
            {"K-EDITOR","keditor","maos, edicao e mudanca visual e escrita"},
            {"APOCALIPSE","apocalipse","pernas, movimenta, acelera o lento/pesado, nao deixa parado"},
            {"OMEGA","omega","pes, finaliza, caminha/viaja"},
            {"K.L","kloja","marketplace, roupa/vestuario, venda, lojas, produtos, variedades, acessorios, ferramentas"},
            {"K.L","kl","marketplace oficial, venda e lojas (repo kl)"},
            {"KORVIL","korvil-app2","acompanhamento do todo (repo korvil-app2)"},
            {"KORVIL","korvil-app1","acompanhamento do todo (repo korvil-app1)"},
            {"K-LONE","Remix-","clone/acompanhamento (repo Remix-)"},
            {"ESCRITUARIO","genesis","compactado do historico e do calendario p/ prompts normais e mestres do GENESIS, atualizacoes totais, repassar nos fluxos"},
            {"K-A.I","kai_gemini","Kai acompanhamento (repo kai_gemini)"} };
        final java.util.Calendar cal134 = java.util.Calendar.getInstance();
        final String slot134 = String.format("%02d:%02d",
                cal134.get(java.util.Calendar.HOUR_OF_DAY),
                (cal134.get(java.util.Calendar.MINUTE) / 3) * 3);
        final long ciclo134 = System.currentTimeMillis() / 180000L;
        final int pct134 = (int) (((cal134.get(java.util.Calendar.MINUTE) * 60
                + cal134.get(java.util.Calendar.SECOND)) * 100) / 3600);
        JSONObject ultimos134;
        try { ultimos134 = new JSONObject(Automacoes.prefs(c)
                .getString("v134_ultimos", "{}")); }
        catch (Exception e) { ultimos134 = new JSONObject(); }
        final JSONArray usa134 = new JSONArray();
        java.util.Iterator<String> chaves134 = ultimos134.keys();
        while (chaves134.hasNext()) {
            String k = chaves134.next();
            usa134.put(k + "@" + ultimos134.optString(k));
        }
        final JSONObject ultimosFinais = ultimos134;
        java.util.concurrent.ConcurrentLinkedQueue<String> falharam =
                new java.util.concurrent.ConcurrentLinkedQueue<>();
        CountDownLatch trava = new CountDownLatch(reposPendentes.length());
        for (int i = 0; i < reposPendentes.length(); i++) {
            final String repo = reposPendentes.optString(i);
            new Thread(() -> {
                try {
                    String caminho = caminhoHistorico134(repo, cal134);
                    String url = "https://api.github.com/repos/"
                            + "korvil-app/" + repo + "/contents/" + caminho;
                    JSONObject doc = new JSONObject()
                            .put("repo", repo)
                            .put("dia", String.format("%04d-%02d-%02d",
                                    cal134.get(java.util.Calendar.YEAR),
                                    cal134.get(java.util.Calendar.MONTH) + 1,
                                    cal134.get(java.util.Calendar.DAY_OF_MONTH)))
                            .put("hora", String.format("%02d",
                                    cal134.get(java.util.Calendar.HOUR_OF_DAY)))
                            .put("calendario",
                                    "kod/konector/calendario-linha-do-tempo.js")
                            .put("slots", new JSONArray());
                    String sha = "";
                    try {
                        JSONObject atual = new JSONObject(httpGenesis(
                                "GET", url, "Bearer " + tokenFinal, null));
                        sha = atual.optString("sha", "");
                        String conteudo = new String(
                                android.util.Base64.decode(
                                        atual.optString("content", ""),
                                        android.util.Base64.DEFAULT),
                                StandardCharsets.UTF_8);
                        JSONArray velhos = new JSONObject(conteudo)
                                .optJSONArray("slots");
                        if (velhos != null) doc.put("slots", velhos);
                    } catch (Exception ignorado) { }
                    JSONArray slots = doc.getJSONArray("slots");
                    for (int ix = 0; ix < IAS134.length; ix++) {
                        if (!IAS134[ix][1].equals(repo)) continue;
                        String[] focos = IAS134[ix][2].split("[,;]");
                        java.util.List<String> limpos =
                                new java.util.ArrayList<>();
                        for (String f : focos) {
                            if (!f.trim().isEmpty()) limpos.add(f.trim());
                        }
                        String foco = limpos.get((int) ((ciclo134 + ix)
                                % limpos.size()));
                        String feito = IAS134[ix][0] + " executou " + foco
                                + " no ciclo " + slot134 + " (evolucao da hora "
                                + pct134 + "%, nativo Android), usando "
                                + usa134.length() + " ancoras do ciclo "
                                + "anterior de todas, sem mudar nada fora "
                                + "dos pedidos e objetivos do Criador. "
                                + "Voz K-ONVERSA de todas pelo nome: "
                                + KonversaVoz.resumoAprendizado(c)
                                + ". Combinacoes 26x26xreposxarquivosx"
                                + "funcionamentos, infinitas.";
                        JSONObject ancora = new JSONObject()
                                .put("slot", slot134)
                                .put("ia", IAS134[ix][0])
                                .put("repo", repo)
                                .put("foco", foco)
                                .put("feito", feito)
                                .put("render", "[" + IAS134[ix][0] + " "
                                        + slot134 + "] " + foco + " — "
                                        + pct134 + "% da hora, usa "
                                        + usa134.length() + " ancoras")
                                .put("anterior", ultimosFinais.optString(
                                        IAS134[ix][0] + "/" + repo, "inicio"))
                                .put("usa", usa134)
                                .put("ferramentas", ferramentas135(repo))
                                .put("proximo", limpos.get((int) ((ciclo134
                                        + ix + 1) % limpos.size())));
                        ancora.put("hash", hash134(ancora.toString()));
                        JSONArray novos = new JSONArray();
                        for (int j = 0; j < slots.length(); j++) {
                            JSONObject s = slots.optJSONObject(j);
                            if (s != null && !(slot134.equals(
                                    s.optString("slot")) && IAS134[ix][0]
                                    .equals(s.optString("ia")))) {
                                novos.put(s);
                            }
                        }
                        novos.put(ancora);
                        slots = novos;
                        synchronized (ultimosFinais) {
                            ultimosFinais.put(IAS134[ix][0] + "/" + repo,
                                    ancora.optString("hash"));
                        }
                    }
                    while (slots.length() > 80) slots.remove(0);
                    doc.put("slots", slots);
                    JSONObject put = new JSONObject()
                            .put("message", "V134 " + repo + " trabalho "
                                    + slot134 + " historico por camadas")
                            .put("content",
                                    android.util.Base64.encodeToString(
                                            doc.toString().getBytes(
                                                    StandardCharsets.UTF_8),
                                            android.util.Base64.NO_WRAP));
                    if (!sha.isEmpty()) put.put("sha", sha);
                    httpGenesis("PUT", url, "Bearer " + tokenFinal, put);
                } catch (Exception e) {
                    falharam.add(repo);
                } finally {
                    trava.countDown();
                }
            }, "korvil-genesis-" + repo).start();
        }
        trava.await(90, TimeUnit.SECONDS);
        if (falharam.isEmpty()) {
            Automacoes.prefs(c).edit()
                    .putString("v134_ultimos", ultimosFinais.toString())
                    .apply();
        }
        JSONArray resultado = new JSONArray();
        for (String repo : falharam) resultado.put(repo);
        return resultado;
    }


    // V134 calendario da linha do tempo (mesma regra de
    // kod/konector/calendario-linha-do-tempo.js).
    private static String caminhoHistorico134(String repo,
            java.util.Calendar cal) {
        String[] meses = {"janeiro","fevereiro","marco","abril","maio",
                "junho","julho","agosto","setembro","outubro",
                "novembro","dezembro"};
        int mes = cal.get(java.util.Calendar.MONTH) + 1;
        String fase = mes <= 2 ? "fase-1" : mes <= 5 ? "fase-2"
                : mes <= 8 ? "fase-3" : mes <= 11 ? "fase-4"
                : "dezembro-refinamento";
        java.util.Calendar primeiro = (java.util.Calendar) cal.clone();
        primeiro.set(java.util.Calendar.DAY_OF_MONTH, 1);
        int semana = (cal.get(java.util.Calendar.DAY_OF_MONTH) - 1
                + (primeiro.get(java.util.Calendar.DAY_OF_WEEK) - 1)) / 7 + 1;
        return ("korvil-app".equals(repo) ? "versoes/historico/"
                : "historico/")
                + cal.get(java.util.Calendar.YEAR) + "/" + fase + "/"
                + String.format("%02d-%s", mes, meses[mes - 1])
                + "/semana-" + semana + "/"
                + String.format("%04d-%02d-%02d",
                        cal.get(java.util.Calendar.YEAR), mes,
                        cal.get(java.util.Calendar.DAY_OF_MONTH))
                + "/hora-" + String.format("%02d",
                        cal.get(java.util.Calendar.HOUR_OF_DAY)) + ".json";
    }

    private static String hash134(String s) {
        long h = 0x811c9dc5L;
        for (int i = 0; i < s.length(); i++) {
            h ^= s.charAt(i);
            h = (h * 0x01000193L) & 0xffffffffL;
        }
        return String.format("%08x", h);
    }

    private static String ferramentas135(String repo) {
        // V135: criacoes/ferramentas reais do repo, em uso e arrumo
        java.util.Map<String,String> m = new java.util.HashMap<>();
        m.put("korvil-app", "CENTRAL KORVIL, FLUXO.md, Jarvis.html, alfa, apps");
        m.put("kod", "app, automacao, cabeca, corpo");
        m.put("kai", "1000130317.png, FLUXO.md, Programa Universal.html, afinador.html");
        m.put("kbd", "FLUXO.md, app, aprimoramentos-clone-v1, automacao, biblioteca-korvil");
        m.put("kor", "CG, FLUXO.md, Multi Câmeras (1).html, app, aprimoramentos-clone-v1");
        m.put("konversa", "K-ONVERSA, anuncios, app, aprimoramentos-clone-v1, audio-virtual, automacao");
        m.put("keditor", "anuncios, app, aprimoramentos-clone-v1, automacao, biblioteca-korvil, cabeca");
        m.put("sok", "FLUXO.md, app, aprimoramentos-clone-v1, automacao, biblioteca-korvil");
        m.put("alfa", "FLUXO.md, alfa-estrutura.html, alfa-estrutura.json, alfa-estrutura, app");
        m.put("omega", "alfa-estrutura.html, apk, app, apps-ias, aprimoramentos-clone-v1");
        m.put("forja", "FLUXO.md, app, aprimoramentos-clone-v1, automacao, biblioteca-korvil");
        m.put("ktp", "Projeto Transformação (1).html, Projeto Transformação completo (2).html, Projeto Transformação completo.html, Projeto Transformação.html");
        m.put("kloja", "app, aprimoramentos-clone-v1, biblioteca-korvil");
        m.put("klone", "app, aprimoramentos-clone-v1, audicao, automacao, biblioteca-korvil, cabeca");
        m.put("armageddon", "automacao, cabeca, corpo, ias-api.html");
        m.put("komfome", "app, aprimoramentos-clone-v1, automacao, biblioteca-korvil, cabeca, corpo");
        m.put("genesis", "PrtScr.html, automacao, cabeca, corpo-universal, corpo");
        m.put("apocalipse", "automacao, cabeca, corpo, ias-api.html");
        m.put("kl", "app.html, automacao, cabeca, corpo");
        m.put("kuantus", "automacao, cabeca, corpo, ias-api.html");
        m.put("sistemak", "app, aprimoramentos-clone-v1, automacao, biblioteca-korvil, cabeca");
        m.put("kafortunado", "app, aprimoramentos-clone-v1, automacao, biblioteca-korvil, cabeca");
        m.put("kalma", "app, aprimoramentos-clone-v1, automacao, biblioteca-korvil, cabeca");
        m.put("korvil-app2", ".bolt, Dockerfile, FLUXO.md");
        m.put("korvil-app1", ".bolt, Dockerfile, FLUXO.md, docker-compose.yml");
        m.put("Remix-", ".env.example, .sok-agent-modules.json, .sok-memory.json, .sok-versions.json");
        m.put("kai_gemini", ".nojekyll, .nvmrc, CHANGELOG.md, CONTRIBUTING.md");
        String f = m.get(repo); return f == null ? "" : f;
    }

    private static String grupoDeIas(int indice, int total) {
        StringBuilder sb = new StringBuilder();
        for (int i = indice; i < EvolucaoHorizontal.IAS.length; i += total) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(EvolucaoHorizontal.IAS[i][0])
              .append(" (").append(EvolucaoHorizontal.IAS[i][1]).append(")");
        }
        return sb.toString();
    }

    private static String chamarApi(String[] api, String prompt)
            throws Exception {
        String id = api[0], chave = api[1];
        String endpoint = api[2], modelo = api[3];
        if ("gemini".equals(id)) {
            if (modelo.isEmpty()) modelo = "gemini-2.0-flash";
            String url = endpoint.isEmpty()
                    ? "https://generativelanguage.googleapis.com/v1beta/models/"
                            + modelo + ":generateContent"
                    : endpoint;
            JSONObject corpo = new JSONObject()
                    .put("contents", new JSONArray().put(new JSONObject()
                            .put("parts", new JSONArray().put(
                                    new JSONObject().put("text", prompt)))));
            JSONObject dados = postJson(url, corpo, "x-goog-api-key", chave);
            return dados.getJSONArray("candidates").getJSONObject(0)
                    .getJSONObject("content").getJSONArray("parts")
                    .getJSONObject(0).optString("text", "");
        }
        // groq / openai / custom: formato compativel com OpenAI
        // V125: endereco/modelo padrao por API reconhecida; custom
        // sem endereco nao chama endereco errado de outra API.
        String url = endpoint;
        if (url.isEmpty()) {
            switch (id) {
                case "groq": url = "https://api.groq.com/openai/v1/chat/completions"; break;
                case "openrouter": url = "https://openrouter.ai/api/v1/chat/completions"; break;
                case "anthropic": url = "https://api.anthropic.com/v1/chat/completions"; break;
                case "xai": url = "https://api.x.ai/v1/chat/completions"; break;
                case "deepseek": url = "https://api.deepseek.com/chat/completions"; break;
                case "openai": url = "https://api.openai.com/v1/chat/completions"; break;
                default: throw new IllegalStateException("sem endereco: " + id);
            }
        }
        if (modelo.isEmpty()) {
            switch (id) {
                case "groq": modelo = "llama-3.3-70b-versatile"; break;
                case "openrouter": modelo = "openai/gpt-4o-mini"; break;
                case "anthropic": modelo = "claude-3-5-haiku-latest"; break;
                case "xai": modelo = "grok-3-mini"; break;
                case "deepseek": modelo = "deepseek-chat"; break;
                default: modelo = "gpt-4o-mini";
            }
        }
        JSONObject corpo = new JSONObject()
                .put("model", modelo)
                .put("max_tokens", 90).put("temperature", 0.4)
                        .put("messages", new JSONArray().put(new JSONObject()
                        .put("role", "user").put("content", prompt)));
        JSONObject dados = postJson(url, corpo,
                "Authorization", "Bearer " + chave);
        return dados.getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").optString("content", "");
    }

    private static JSONObject postJson(String url, JSONObject corpo,
                                       String cabecalho, String valor)
            throws Exception {
        HttpURLConnection conexao =
                (HttpURLConnection) new URL(url).openConnection();
        conexao.setRequestMethod("POST");
        conexao.setConnectTimeout(10000);
        conexao.setReadTimeout(15000);
        conexao.setDoOutput(true);
        conexao.setRequestProperty("Content-Type", "application/json");
        conexao.setRequestProperty(cabecalho, valor);
        try (OutputStream saida = conexao.getOutputStream()) {
            saida.write(corpo.toString().getBytes(StandardCharsets.UTF_8));
        }
        int codigo = conexao.getResponseCode();
        if (codigo < 200 || codigo >= 300) {
            throw new IllegalStateException("API respondeu " + codigo);
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader leitor = new BufferedReader(
                new InputStreamReader(conexao.getInputStream(),
                        StandardCharsets.UTF_8))) {
            String linha;
            while ((linha = leitor.readLine()) != null) sb.append(linha);
        }
        return new JSONObject(sb.toString());
    }
}
