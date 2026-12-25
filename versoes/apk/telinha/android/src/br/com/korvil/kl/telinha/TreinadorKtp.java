package br.com.korvil.kl.telinha;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.Set;

/**
 * v62: TREINADOR K-TP INTERNO do cerebro do Alfa.
 *
 * Quem treina o cerebro e o K-TP. O treinador roda DENTRO do
 * aparelho, offline, a cada ciclo de evolucao (3 min; online
 * acelera junto com as APIs), com tres frentes:
 *  1) LOGICAS: pega os pares do K-B.D (konector) e gera regras
 *     de logica em Kod (se/entao) por dono de funcao.
 *  2) IMAGENS: assinatura visual (aHash 8x8 do olho do K-O.R,
 *     so a assinatura, nunca a foto) entra no treino.
 *  3) COMBINACOES: combina ferramentas de IAs diferentes
 *     (ex.: voz K-ONVERSA + visao K-O.R) em fluxos novos.
 * RECONHECER EXISTENTES: tudo e conferido por assinatura/hash
 * antes de guardar — o que ja existe NAO duplica: e reconhecido
 * e reforcado (contagem de reforcos sobe). So o novo entra.
 * O resultado treinado fica no cerebro do Alfa (memoria +
 * mentalidade), persistido local com auto-save.
 * Honesto: pesos .safetensors treinam fora (GPU); aqui o
 * treinador interno prepara/reforca pares, logicas, imagens e
 * combinacoes que alimentam esse treino e o uso offline.
 */
final class TreinadorKtp {
    private TreinadorKtp() {}

    private static String hash(String texto) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256")
                    .digest(texto.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8; i++) sb.append(String.format("%02x", d[i]));
            return sb.toString();
        } catch (Exception e) {
            return Integer.toHexString(texto.hashCode());
        }
    }

    private static JSONArray lista(Context c, String chave) {
        try {
            return new JSONArray(Automacoes.prefs(c).getString(chave, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    /** Reconhece existente por hash: reforca em vez de duplicar.
     *  Retorna true se era novo. */
    private static boolean registrar(JSONArray banco, String tipo,
                                     String conteudo, long agora)
            throws Exception {
        String h = hash(tipo + "|" + conteudo);
        for (int i = 0; i < banco.length(); i++) {
            JSONObject item = banco.optJSONObject(i);
            if (item != null && h.equals(item.optString("hash"))) {
                item.put("reforcos", item.optInt("reforcos", 0) + 1);
                item.put("ultimo", agora);
                return false; // ja existia: reconhecido, sem duplicar
            }
        }
        banco.put(new JSONObject().put("hash", h).put("tipo", tipo)
                .put("conteudo", conteudo).put("reforcos", 0)
                .put("criado", agora).put("ultimo", agora));
        return true;
    }

    /** Imagem parecida com uma ja conhecida? (distancia aHash) */
    private static boolean imagemExistente(JSONArray banco, long assinatura) {
        for (int i = 0; i < banco.length(); i++) {
            JSONObject item = banco.optJSONObject(i);
            if (item == null || !"imagem".equals(item.optString("tipo"))) {
                continue;
            }
            long conhecida = item.optLong("assinatura", 0);
            if (Long.bitCount(conhecida ^ assinatura) <= 6) {
                try {
                    item.put("reforcos", item.optInt("reforcos", 0) + 1);
                    item.put("ultimo", System.currentTimeMillis());
                } catch (Exception ignorado) { }
                return true;
            }
        }
        return false;
    }

    static synchronized void ciclo(Context c, boolean online, int apisOk) {
        try {
            long agora = System.currentTimeMillis();
            JSONArray banco = lista(c, "treinador_ktp_banco");
            int novos = 0, reconhecidos = 0;

            // 1) LOGICAS a partir dos pares do K-B.D
            JSONArray pares = lista(c, "konector_pares_kbd");
            Set<String> donosVistos = new HashSet<>();
            for (int i = 0; i < pares.length(); i++) {
                JSONObject par = pares.optJSONObject(i);
                if (par == null) continue;
                String dono = par.optString("dono");
                if (dono.isEmpty() || !donosVistos.add(dono)) continue;
                String logica = "kod se pedido de " + dono
                        + " entao kai puxa ferramenta do " + dono
                        + " e responde: " + par.optString("resposta");
                if (registrar(banco, "logica", logica, agora)) novos++;
                else reconhecidos++;
            }

            // 2) IMAGENS: assinatura do olho do K-O.R (sem foto)
            long assinatura = CameraSempre.assinaturaImagem;
            if (assinatura != 0
                    && System.currentTimeMillis() - CameraSempre.ultimoFrame
                            < 120000) {
                if (imagemExistente(banco, assinatura)) {
                    reconhecidos++;
                } else {
                    banco.put(new JSONObject()
                            .put("hash", hash("imagem|" + assinatura))
                            .put("tipo", "imagem")
                            .put("assinatura", assinatura)
                            .put("conteudo", "assinatura visual do K-O.R")
                            .put("reforcos", 0).put("criado", agora)
                            .put("ultimo", agora));
                    novos++;
                }
            }

            // 3) COMBINACOES de ferramentas de IAs diferentes,
            //    rodando as duplas a cada ciclo (sem repetir)
            String[][] f = KonectorKai.FERRAMENTAS;
            int base = (int) ((agora / 180000L) % f.length);
            for (int k = 0; k < 6; k++) {
                String[] a = f[(base + k * 3) % f.length];
                String[] b = f[(base + k * 3 + 7) % f.length];
                if (a[1].equals(b[1])) continue;
                String combo = "kod combinar " + a[0] + " do " + a[1]
                        + " + " + b[0] + " do " + b[1]
                        + " -> kai executa junto, um dono por funcao";
                if (registrar(banco, "combinacao", combo, agora)) novos++;
                else reconhecidos++;
            }

            // 4) VOZ K-ONVERSA: frequencia/preferencia/conceito
            // vira treino do cerebro ALFA (logica K-B.D, linguagem K-O.D)
            String vozResumo = KonversaVoz.resumoAprendizado(c);
            if (registrar(banco, "voz-konversa",
                    "kod voz todas as IAs pelo nome; " + vozResumo, agora)) novos++;
            else reconhecidos++;

            // teto do banco: mantem os mais reforcados/recentes
            while (banco.length() > 600) banco.remove(0);

            int treinos = Automacoes.prefs(c)
                    .getInt("treinador_ktp_ciclos", 0) + 1;
            Automacoes.prefs(c).edit()
                    .putString("treinador_ktp_banco", banco.toString())
                    .putInt("treinador_ktp_ciclos", treinos)
                    .putInt("treinador_ktp_novos_ultimo", novos)
                    .putInt("treinador_ktp_reconhecidos_ultimo",
                            reconhecidos)
                    .putLong("treinador_ktp_ultimo", agora)
                    .apply();
            TarefasKai.registrarLog(c, "Treinador K-TP interno: "
                    + novos + " novo(s), " + reconhecidos
                    + " reconhecido(s) sem duplicar (logicas, imagens "
                    + "e combinacoes) no cerebro do Alfa");
        } catch (Exception ignorado) { }
    }

    static String resumo(Context c) {
        JSONArray banco = lista(c, "treinador_ktp_banco");
        int logicas = 0, imagens = 0, combos = 0, reforcos = 0;
        for (int i = 0; i < banco.length(); i++) {
            JSONObject item = banco.optJSONObject(i);
            if (item == null) continue;
            String tipo = item.optString("tipo");
            if ("logica".equals(tipo)) logicas++;
            else if ("imagem".equals(tipo)) imagens++;
            else if ("combinacao".equals(tipo)) combos++;
            reforcos += item.optInt("reforcos", 0);
        }
        return "Treinador K-TP interno rodando no cerebro do Alfa, "
                + "Criador: " + logicas + " logica(s), " + imagens
                + " imagem(ns) reconhecida(s), " + combos
                + " combinacao(oes), " + reforcos
                + " reforco(s) do que ja existia, sem duplicar nada.";
    }
}
