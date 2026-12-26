package br.com.korvil.kl.telinha;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.security.spec.KeySpec;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Cofre de chaves do aparelho: o JSON das APIs fica cifrado com
 * AES-GCM cuja chave mora no AndroidKeyStore (nunca sai do aparelho,
 * nunca vai para repositorio/log). Backup exportado sai cifrado com
 * a senha dele (PBKDF2 + AES-GCM).
 */
final class CofreChaves {
    private CofreChaves() { }
    private static final String ALIAS = "korvil-cofre-chaves";

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("cofre_chaves",
                Context.MODE_PRIVATE);
    }

    private static SecretKey chaveAparelho() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias(ALIAS)) {
            return ((KeyStore.SecretKeyEntry) ks.getEntry(ALIAS, null))
                    .getSecretKey();
        }
        KeyGenerator gerador = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        gerador.init(new KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT
                        | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(
                        KeyProperties.ENCRYPTION_PADDING_NONE)
                .build());
        return gerador.generateKey();
    }

    private static String cifrar(SecretKey chave, String texto)
            throws Exception {
        Cipher cifra = Cipher.getInstance("AES/GCM/NoPadding");
        cifra.init(Cipher.ENCRYPT_MODE, chave);
        byte[] iv = cifra.getIV();
        byte[] dados = cifra.doFinal(
                texto.getBytes(StandardCharsets.UTF_8));
        byte[] tudo = new byte[iv.length + dados.length];
        System.arraycopy(iv, 0, tudo, 0, iv.length);
        System.arraycopy(dados, 0, tudo, iv.length, dados.length);
        return iv.length + ":"
                + Base64.encodeToString(tudo, Base64.NO_WRAP);
    }

    private static String decifrar(SecretKey chave, String guardado)
            throws Exception {
        int sep = guardado.indexOf(':');
        int ivLen = Integer.parseInt(guardado.substring(0, sep));
        byte[] tudo = Base64.decode(guardado.substring(sep + 1),
                Base64.DEFAULT);
        Cipher cifra = Cipher.getInstance("AES/GCM/NoPadding");
        cifra.init(Cipher.DECRYPT_MODE, chave,
                new GCMParameterSpec(128, tudo, 0, ivLen));
        return new String(cifra.doFinal(tudo, ivLen,
                tudo.length - ivLen), StandardCharsets.UTF_8);
    }

    static void salvar(Context c, String json) {
        try {
            if (json == null) json = "{}";
            prefs(c).edit().putString("dados",
                    cifrar(chaveAparelho(), json)).apply();
        } catch (Exception ignorado) { }
    }

    static String ler(Context c) {
        try {
            String guardado = prefs(c).getString("dados", "");
            if (guardado == null || guardado.isEmpty()) return "{}";
            return decifrar(chaveAparelho(), guardado);
        } catch (Exception e) {
            return "{}";
        }
    }

    private static SecretKey chaveSenha(String senha, byte[] sal)
            throws Exception {
        KeySpec spec = new PBEKeySpec(senha.toCharArray(), sal,
                120000, 256);
        byte[] bytes = SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).getEncoded();
        return new SecretKeySpec(bytes, "AES");
    }

    static String exportarBackup(Context c, String senha) {
        try {
            if (senha == null || senha.isEmpty()) return "";
            byte[] sal = new byte[16];
            new SecureRandom().nextBytes(sal);
            return "KORVIL-COFRE-1:"
                    + Base64.encodeToString(sal, Base64.NO_WRAP) + ":"
                    + cifrar(chaveSenha(senha, sal), ler(c));
        } catch (Exception e) {
            return "";
        }
    }

    static boolean importarBackup(Context c, String texto,
            String senha) {
        try {
            if (texto == null || senha == null) return false;
            String[] partes = texto.trim().split(":", 3);
            if (partes.length != 3
                    || !"KORVIL-COFRE-1".equals(partes[0])) {
                return false;
            }
            byte[] sal = Base64.decode(partes[1], Base64.DEFAULT);
            String json = decifrar(chaveSenha(senha, sal), partes[2]);
            salvar(c, json);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
