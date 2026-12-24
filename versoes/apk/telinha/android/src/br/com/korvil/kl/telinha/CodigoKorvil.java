package br.com.korvil.kl.telinha;

import android.content.Context;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * Código próprio do KORVIL (diferente da senha do celular): qualquer
 * caractere — números, letras, sinais ou mistura — guardado só como
 * hash com sal, neste aparelho. Nunca a senha do sistema, nunca o
 * código em texto, nunca no repositório. O padrão próprio desenhado
 * (ligar pontinhos) também vira hash da sequência.
 */
final class CodigoKorvil {
    private CodigoKorvil() {}

    static boolean temCodigo(Context c) {
        return Automacoes.prefs(c).contains("codigo_korvil_hash");
    }

    static void definir(Context c, String codigo) {
        byte[] salBytes = new byte[16];
        new SecureRandom().nextBytes(salBytes);
        String sal = paraHex(salBytes);
        Automacoes.prefs(c).edit()
                .putString("codigo_korvil_sal", sal)
                .putString("codigo_korvil_hash", hash(sal, codigo))
                .apply();
    }

    static boolean conferir(Context c, String codigo) {
        String sal = Automacoes.prefs(c).getString("codigo_korvil_sal", "");
        String esperado = Automacoes.prefs(c)
                .getString("codigo_korvil_hash", "");
        return !esperado.isEmpty() && esperado.equals(hash(sal, codigo));
    }

    private static String hash(String sal, String codigo) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] resumo = md.digest((sal + ":" + codigo)
                    .getBytes(StandardCharsets.UTF_8));
            return paraHex(resumo);
        } catch (Exception e) {
            return "";
        }
    }

    private static String paraHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}
