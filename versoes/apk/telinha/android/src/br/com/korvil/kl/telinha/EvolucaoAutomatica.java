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
    private static final long INTERVALO_OFFLINE = 180000L; // 3 min
    private static final long INTERVALO_ONLINE = 60000L;   // 1 min (acelerado)
    private static final long INTERVALO_APIS = 180000L;    // V124 3 min: tempo real nas tarefas do widget

    private EvolucaoAutomatica() {}

    static synchronized void ligar(Context c) {
        Context app = c.getApplicationContext();
        registrarRede(app);
        if (rodando) return;
        rodando = true;
        estavaOnline = online(app);
        new Thread(() -> {
            // primeiro avanco logo ao ligar (sem esperar 3 min)
            try { ciclo(app, "inicio"); } catch (Exception ignorado) { }
            while (true) {
                try { Thread.sleep(60000); } catch (InterruptedException e) {
                    return;
                }
                try {
                    boolean agoraOnline = online(app);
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
                        if (online(app) && !estavaOnline) {
                            estavaOnline = true;
                            try { ciclo(app, "wifi/internet reconhecido"); }
                            catch (Exception ignorado) { }
                        }
                    }, "korvil-rede-reconhecida").start();
                }
                @Override public void onLost(Network rede) {
                    estavaOnline = online(app);
                }
            });
            redeRegistrada = true;
        } catch (Exception ignorado) { }
    }

    static boolean online(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager)
                    c.getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkCapabilities nc = cm.getNetworkCapabilities(
                    cm.getActiveNetwork());
            return nc != null && nc.hasCapability(
                    NetworkCapabilities.NET_CAPABILITY_INTERNET);
        } catch (Exception e) {
            return false;
        }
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

    private static synchronized void ciclo(Context c, String motivo) {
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
            // V127: GitHub e permissao de envio, nao API de conversa
            if (!api[0].contains("github")) apis.add(api);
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
        // direto no GitHub com a permissao salva uma vez no cofre).
        // Offline as tarefas ficam salvas localmente girando; ao
        // conectar qualquer rede/Wi-Fi, envia direto e de la
        // atualiza arquivos/aplicativos, online+offline combinando.
        long ultimoEnvio = Automacoes.prefs(c)
                .getLong("evolucao_ultimo_envio_repo", 0);
        if (System.currentTimeMillis() - ultimoEnvio >= 180000L) {
            fila.put("tarefa:" + System.currentTimeMillis()
                    + ":" + motivo);
        }
        int pendentes = fila.length();
        // V126: informacao treinada offline volta p/ o repositorio
        // se houver token GitHub no cofre; sem token fica na fila
        // local (nunca inventa envio, nunca expoe chave).
        boolean filaEnviada = pendentes == 0
                || enviarFilaAoRepo(c, fila);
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

    /** V127: permissao GitHub uma vez so (token no cofre).
     *  Cada IA envia as coisas dela para o repositorio dela;
     *  o arquivo raiz connector.kod de cada repo conecta todas
     *  as IAs, arquivos e coisas entre si. Sem token, a fila
     *  fica local e NAO e apagada. */
    private static boolean enviarFilaAoRepo(Context c, JSONArray fila) {
        String token = "";
        for (String[] api : apisAtivas(c)) {
            if (api[0].contains("github")) token = api[1];
        }
        if (token.isEmpty()) {
            TarefasKai.registrarLog(c,
                "GitHub: falta salvar a permissao uma vez so no cofre; fila guardada no aparelho");
            return false;
        }
        boolean principal = putArquivoRepo(token,
                "korvil-app/korvil-app", "versoes/evolucao-fila.json",
                fila.toString(), "evolucao offline sincronizada");
        int enviados = 0;
        for (String repo : REPOS_IAS) {
            try {
                String conteudo = new JSONObject()
                        .put("ia", repo)
                        .put("connector", "connector.kod")
                        .put("quando", System.currentTimeMillis())
                        .put("fila", fila).toString();
                if (putArquivoRepo(token, "korvil-app/" + repo,
                        "evolucao-fila.json", conteudo,
                        repo + ": evolucao enviada pelo Connector KOD")) {
                    enviados++;
                }
            } catch (Exception ignorado) { }
        }
        TarefasKai.registrarLog(c, principal
                ? "GitHub: fila enviada ao repositorio principal + "
                        + enviados + "/" + REPOS_IAS.length
                        + " repositorios das IAs (Connector KOD)"
                : "GitHub: envio recusado; fila guardada no aparelho");
        return principal;
    }

    private static boolean putArquivoRepo(String token, String repo,
            String caminho, String conteudo, String mensagem) {
        try {
            String api = "https://api.github.com/repos/" + repo
                    + "/contents/" + caminho;
            String sha = "";
            HttpURLConnection leitura = (HttpURLConnection)
                    new URL(api + "?ref=main").openConnection();
            leitura.setConnectTimeout(10000);
            leitura.setReadTimeout(15000);
            leitura.setRequestProperty("Authorization",
                    "Bearer " + token);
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
                sha = new JSONObject(sb.toString())
                        .optString("sha", "");
            }
            JSONObject corpo = new JSONObject()
                    .put("message", mensagem)
                    .put("branch", "main")
                    .put("content", android.util.Base64.encodeToString(
                            conteudo.getBytes(StandardCharsets.UTF_8),
                            android.util.Base64.NO_WRAP));
            if (!sha.isEmpty()) corpo.put("sha", sha);
            HttpURLConnection conexao = (HttpURLConnection)
                    new URL(api).openConnection();
            conexao.setRequestMethod("PUT");
            conexao.setConnectTimeout(10000);
            conexao.setReadTimeout(15000);
            conexao.setDoOutput(true);
            conexao.setRequestProperty("Authorization",
                    "Bearer " + token);
            conexao.setRequestProperty("Accept",
                    "application/vnd.github+json");
            conexao.setRequestProperty("Content-Type",
                    "application/json");
            try (OutputStream saida = conexao.getOutputStream()) {
                saida.write(corpo.toString()
                        .getBytes(StandardCharsets.UTF_8));
            }
            int codigo = conexao.getResponseCode();
            return codigo >= 200 && codigo < 300;
        } catch (Exception e) {
            return false;
        }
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
