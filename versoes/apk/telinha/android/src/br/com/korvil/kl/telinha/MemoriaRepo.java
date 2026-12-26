package br.com.korvil.kl.telinha;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Memoria interna dos repositorios (V95): cache local, no aparelho,
 * dos arquivos publicos do repo (traducoes/, bateria/, poderes/,
 * conexoes/, konversa/, memoria/). Quando online, sincroniza a
 * partir de memoria/indice-memoria.json; offline, responde so do
 * cache + fallback embutido, sempre citando o arquivo-fonte.
 * Se nao achar na memoria: pergunta/confirma, NUNCA inventa.
 * Online, complementa com as APIs ja configuradas no chat (chave
 * so no cofre) e abre o navegador quando ele pedir coisa externa.
 *
 * Limite honesto: acesso permitido e so o que ele autorizou
 * (permissoes e contas conectadas por ele); aqui so entram arquivos
 * publicos do repositorio. Offline nao acessa internet nem API.
 */
final class MemoriaRepo {
    private MemoriaRepo() {}

    static final String BASE = "https://korvil-app.github.io/korvil-app/";
    static final String URL_INDICE = BASE + "memoria/indice-memoria.json";
    private static final int MAX_ARQUIVOS = 300;
    private static final int MAX_BYTES_ARQUIVO = 524288;
    private static final long MAX_BYTES_TOTAL = 12L * 1024 * 1024;

    static final class Achado {
        String trecho;
        String fonte;
        int pontos;
    }

    // Textos do cache ja lidos (busca rapida, sem reler disco).
    private static volatile java.util.Map<String, String> textosCache;

    private static File pasta(Context c) {
        File p = new File(c.getFilesDir(), "memoria-repo");
        //noinspection ResultOfMethodCallIgnored
        p.mkdirs();
        return p;
    }

    private static File arquivoLocal(Context c, String caminho) {
        // caminho seguro: so letras/numeros/._-/ e sem ".."
        String limpo = caminho.replaceAll("[^A-Za-z0-9._/-]", "_");
        if (limpo.contains("..")) limpo = limpo.replace("..", "_");
        File f = new File(pasta(c), limpo);
        File pai = f.getParentFile();
        if (pai != null) {
            //noinspection ResultOfMethodCallIgnored
            pai.mkdirs();
        }
        return f;
    }

    static boolean online(Context c) {
        // V148: online p/ segundo plano = Wi-Fi. Nunca dados moveis.
        return RedeKorvil.wifiLigado(c);
    }

    // ---------- sincronizacao (online baixa, offline usa cache) ----------
    static void iniciar(Context c) {
        if (c == null) return;
        final Context app = c.getApplicationContext();
        new Thread(() -> sincronizar(app, false)).start();
    }

    /** Sincroniza se online e (forcado, sem cache ou cache velho). */
    static synchronized String sincronizar(Context c, boolean forcado) {
        SharedPreferences p = c.getSharedPreferences(
                "memoria_repo", Context.MODE_PRIVATE);
        long ultima = p.getLong("ultima_sync", 0L);
        int guardados = contarGuardados(c);
        if (!online(c)) {
            return "Offline agora, Criador: uso a memória guardada no "
                    + "aparelho (" + guardados + " arquivo(s) do "
                    + "repositório em cache). Sem internet nem API "
                    + "neste momento.";
        }
        if (!forcado && guardados > 0
                && System.currentTimeMillis() - ultima < 6 * 3600000L) {
            return estado(c);
        }
        List<String> caminhos = caminhosDoIndice(c);
        int baixados = 0;
        long total = 0L;
        for (String caminho : caminhos) {
            if (baixados >= MAX_ARQUIVOS || total > MAX_BYTES_TOTAL) break;
            File local = arquivoLocal(c, caminho);
            boolean fresco = local.exists()
                    && System.currentTimeMillis() - local.lastModified()
                            < 6 * 3600000L;
            if (fresco && !forcado) {
                total += local.length();
                continue;
            }
            String texto = baixarTexto(BASE + caminho);
            if (texto == null || texto.isEmpty()) continue;
            try {
                FileOutputStream out = new FileOutputStream(local);
                out.write(texto.getBytes("UTF-8"));
                out.close();
                baixados++;
                total += texto.length();
            } catch (Exception ignorado) { }
        }
        textosCache = null;
        p.edit().putLong("ultima_sync", System.currentTimeMillis())
                .putInt("arquivos", contarGuardados(c)).apply();
        return "Memória sincronizada, Criador: " + contarGuardados(c)
                + " arquivo(s) público(s) do repositório guardados no "
                + "aparelho para usar offline (traduções, bateria, "
                + "poderes, conexões, K-ONVERSA e memória). "
                + "Baixados agora: " + baixados + ".";
    }

    static String estado(Context c) {
        SharedPreferences p = c.getSharedPreferences(
                "memoria_repo", Context.MODE_PRIVATE);
        long ultima = p.getLong("ultima_sync", 0L);
        String quando = ultima == 0L ? "ainda não sincronizou nesta "
                + "instalação (uso o embutido)"
                : "última sincronização em "
                        + new java.text.SimpleDateFormat("dd/MM HH:mm",
                                new java.util.Locale("pt", "BR"))
                                .format(new java.util.Date(ultima));
        return "Memória dos repositórios no aparelho: "
                + contarGuardados(c) + " arquivo(s) em cache, "
                + quando + ". " + (online(c)
                        ? "Online: complemento com as APIs do chat "
                                + "(chave só no cofre) quando precisar."
                        : "Offline: respondo só da memória guardada, "
                                + "sem internet nem API; o que eu não "
                                + "achar, eu pergunto em vez de inventar.");
    }

    private static int contarGuardados(Context c) {
        return contar(pasta(c));
    }

    private static int contar(File f) {
        if (f == null || !f.exists()) return 0;
        if (f.isFile()) return 1;
        File[] filhos = f.listFiles();
        int n = 0;
        if (filhos != null) for (File filho : filhos) n += contar(filho);
        return n;
    }

    /**
     * Lista de arquivos do indice publicado
     * (memoria/indice-memoria.json). Aceita formatos: lista de
     * textos, lista de objetos {caminho|path|arquivo|url}, ou
     * objeto com "arquivos"/"pastas". Sem indice (404/offline),
     * usa o fallback embutido com os arquivos publicos conhecidos.
     * So caminhos relativos do proprio repo, .json/.md/.txt.
     */
    static List<String> caminhosDoIndice(Context c) {
        String texto = baixarTexto(URL_INDICE);
        if (texto != null) {
            List<String> lista = extrairCaminhos(texto);
            if (!lista.isEmpty()) {
                try {
                    File local = arquivoLocal(c, "memoria/indice-memoria.json");
                    FileOutputStream out = new FileOutputStream(local);
                    out.write(texto.getBytes("UTF-8"));
                    out.close();
                } catch (Exception ignorado) { }
                return lista;
            }
        }
        // Cache do indice, se ja baixou um dia.
        try {
            File local = arquivoLocal(c, "memoria/indice-memoria.json");
            if (local.exists()) {
                String cache = KonversaVoz.lerTudo(
                        new FileInputStream(local), MAX_BYTES_ARQUIVO);
                List<String> lista = extrairCaminhos(cache);
                if (!lista.isEmpty()) return lista;
            }
        } catch (Exception ignorado) { }
        return extrairCaminhos(KonversaDados.INDICE_MEMORIA_EMBUTIDO);
    }

    static List<String> extrairCaminhos(String json) {
        Set<String> achados = new java.util.LinkedHashSet<>();
        try {
            Object raiz = json.trim().startsWith("[")
                    ? new JSONArray(json) : new JSONObject(json);
            coletar(raiz, achados);
        } catch (Exception ignorado) { }
        List<String> lista = new ArrayList<>(achados);
        if (lista.size() > MAX_ARQUIVOS) {
            return lista.subList(0, MAX_ARQUIVOS);
        }
        return lista;
    }

    private static void coletar(Object no, Set<String> achados) {
        if (no instanceof JSONObject) {
            JSONObject o = (JSONObject) no;
            String[] chaves = {"caminho", "path", "arquivo", "url",
                    "href", "nome"};
            for (String chave : chaves) {
                String v = o.optString(chave, "");
                String caminho = normalizarCaminho(v);
                if (caminho != null) achados.add(caminho);
            }
            Iterator<String> it = o.keys();
            while (it.hasNext()) coletar(o.opt(it.next()), achados);
        } else if (no instanceof JSONArray) {
            JSONArray a = (JSONArray) no;
            for (int i = 0; i < a.length(); i++) coletar(a.opt(i), achados);
        } else if (no instanceof String) {
            String caminho = normalizarCaminho((String) no);
            if (caminho != null) achados.add(caminho);
        }
    }

    private static String normalizarCaminho(String v) {
        if (v == null) return null;
        String s = v.trim();
        if (s.startsWith(BASE)) s = s.substring(BASE.length());
        else if (s.startsWith("http://") || s.startsWith("https://")) {
            return null; // so o proprio repositorio publico
        }
        while (s.startsWith("/")) s = s.substring(1);
        if (!s.contains("/")) return null;
        String baixa = s.toLowerCase(java.util.Locale.US);
        if (!(baixa.endsWith(".json") || baixa.endsWith(".md")
                || baixa.endsWith(".txt"))) return null;
        if (s.contains("..") || s.contains(" ") || s.length() > 200) {
            return null;
        }
        String pasta = baixa.substring(0, baixa.indexOf('/'));
        String[] permitidas = {"traducoes", "bateria", "poderes",
                "conexoes", "konversa", "memoria", "ponte-armazenamento"};
        for (String p : permitidas) if (p.equals(pasta)) return s;
        return null;
    }

    private static String baixarTexto(String url) {
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL(url).openConnection();
            h.setConnectTimeout(6000);
            h.setReadTimeout(10000);
            h.setRequestProperty("User-Agent", "KORVIL-Kai");
            if (h.getResponseCode() != 200) return null;
            return KonversaVoz.lerTudo(h.getInputStream(),
                    MAX_BYTES_ARQUIVO);
        } catch (Exception e) {
            return null;
        } finally {
            if (h != null) h.disconnect();
        }
    }

    // ---------- busca local na memoria (antes de responder) ----------
    private static final Set<String> PARADAS = new HashSet<>(
            java.util.Arrays.asList("o", "a", "os", "as", "um", "uma",
                    "de", "do", "da", "dos", "das", "em", "no", "na",
                    "nos", "nas", "e", "ou", "que", "qual", "quais",
                    "quem", "como", "quando", "onde", "por", "para",
                    "pra", "me", "te", "se", "ao", "aos", "com", "sem",
                    "sobre", "fala", "diz", "sabe", "voce", "kai",
                    "criador", "significa", "funciona", "serve"));

    /**
     * Busca no cache local + embutido. So retorna trecho real de um
     * arquivo, com a fonte; sem trecho bom o bastante, retorna null
     * (quem chama pergunta/confirma em vez de inventar).
     */
    static Achado buscar(Context c, String pergunta) {
        List<String> termos = new ArrayList<>();
        for (String t : KonversaVoz.tokens(
                ComandosKai.normalizar(pergunta))) {
            if (t.length() >= 3 && !PARADAS.contains(t)
                    && !termos.contains(t)) termos.add(t);
        }
        if (termos.isEmpty()) return null;
        Achado melhor = null;
        // Embutido primeiro (sempre disponivel, mesmo sem sync).
        melhor = avaliar(melhor, KonversaDados.DICIONARIO_EMBUTIDO,
                "konversa/dicionario.json", termos);
        melhor = avaliar(melhor, KonversaDados.FLUXO_EMBUTIDO,
                "konversa/fluxo.json", termos);
        java.util.Map<String, String> textos = textosCache;
        if (textos == null) {
            textos = new java.util.HashMap<>();
            List<File> arquivos = new ArrayList<>();
            listar(pasta(c), arquivos);
            for (File f : arquivos) {
                if (f.length() > MAX_BYTES_ARQUIVO) continue;
                try {
                    String fonte = f.getAbsolutePath().substring(
                            pasta(c).getAbsolutePath().length() + 1);
                    textos.put(fonte, KonversaVoz.lerTudo(
                            new FileInputStream(f), MAX_BYTES_ARQUIVO));
                } catch (Exception ignorado) { }
            }
            textosCache = textos;
        }
        for (java.util.Map.Entry<String, String> e : textos.entrySet()) {
            melhor = avaliar(melhor, e.getValue(), e.getKey(), termos);
        }
        if (melhor == null) return null;
        int minimo = termos.size() >= 3 ? 2 : 1;
        if (melhor.pontos < minimo) return null;
        return melhor;
    }

    private static void listar(File f, List<File> saida) {
        if (f == null || !f.exists() || saida.size() > MAX_ARQUIVOS) return;
        if (f.isFile()) { saida.add(f); return; }
        File[] filhos = f.listFiles();
        if (filhos != null) for (File filho : filhos) listar(filho, saida);
    }

    private static Achado avaliar(Achado melhor, String texto, String fonte,
                                  List<String> termos) {
        if (texto == null || texto.isEmpty()) return melhor;
        // Segmentos legiveis: linhas e pedacos de JSON.
        String[] segmentos = texto.split("[\\n\\r]+|(?<=[,{}])");
        for (String segmento : segmentos) {
            String limpo = segmento.replaceAll("[\"{}\\[\\]]", " ")
                    .replaceAll("\\s+", " ").trim();
            if (limpo.length() < 12) continue;
            String baixa = ComandosKai.normalizar(limpo);
            int pontos = 0;
            for (String termo : termos) {
                if (KonversaVoz.contemChave(baixa, termo)) pontos++;
            }
            if (pontos == 0) continue;
            // Trecho curto e fiel ao arquivo; nao resume inventando.
            String trecho = limpo.length() > 300
                    ? limpo.substring(0, 300).trim() + "…" : limpo;
            if (melhor == null || pontos > melhor.pontos
                    || pontos == melhor.pontos
                            && trecho.length() < melhor.trecho.length()) {
                Achado a = new Achado();
                a.trecho = trecho;
                a.fonte = fonte;
                a.pontos = pontos;
                melhor = a;
            }
        }
        return melhor;
    }

    /** Resposta falada a partir da memoria, com fonte, ou null. */
    static String responderDaMemoria(Context c, String pergunta) {
        Achado a = buscar(c, pergunta);
        if (a == null) return null;
        return "Pela memória dos repositórios guardada no aparelho, "
                + "Criador: " + a.trecho + " (fonte: " + a.fonte + ").";
    }

    /** Nao achou: pergunta/confirma, nunca inventa. */
    static String naoAchei(Context c, String pergunta) {
        if (online(c)) {
            return "Não achei isso na memória dos repositórios, "
                    + "Criador, e não vou inventar. Quer que eu "
                    + "pesquise na internet ou pergunte para as APIs "
                    + "do chat? Fala: pesquisa na internet "
                    + pergunta + ".";
        }
        return "Não achei isso na memória guardada no aparelho, "
                + "Criador, e estou offline: sem internet nem API "
                + "agora. Não vou inventar. Quando voltar a conexão, "
                + "fala: sincroniza a memória, ou repete de outro "
                + "jeito que eu procuro de novo.";
    }

    /** Abre o navegador para coisa externa, quando ele pedir. */
    static boolean abrirNavegador(Context c, String busca) {
        try {
            String alvo = busca == null ? "" : busca.trim();
            Uri uri;
            if (alvo.matches("(?i)^(https?://)?[a-z0-9.-]+\\.[a-z]{2,}(/.*)?$")) {
                uri = Uri.parse(alvo.startsWith("http")
                        ? alvo : "https://" + alvo);
            } else {
                uri = Uri.parse("https://www.google.com/search?q="
                        + Uri.encode(alvo));
            }
            Intent i = new Intent(Intent.ACTION_VIEW, uri);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
