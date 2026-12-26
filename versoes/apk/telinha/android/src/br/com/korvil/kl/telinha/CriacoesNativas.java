package br.com.korvil.kl.telinha;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * V159: registro das criacoes de cada IA dentro do botao nativo dela.
 * Funcao nova criada no repositorio/painel aparece listada dentro da
 * IA correspondente, offline, sem aplicativo novo. Padroes reais:
 * K-O.R reconhecimento facial, ARMAGEDOM radar de distancia,
 * K-EDITOR papel de parede/cor, K-ONECTOR Wi-Fi/Bluetooth,
 * K-A.I botoes de todas no menu de cima.
 */
final class CriacoesNativas {
    private CriacoesNativas() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("criacoes_nativas", Context.MODE_PRIVATE);
    }

    static String slug(String nome) {
        if (nome == null) return "kai";
        switch (nome.trim().toUpperCase(java.util.Locale.ROOT)) {
            case "KORVIL": return "korvil";
            case "K-ALMA": return "kalma";
            case "K-AFORTUNADO": return "kafortunado";
            case "K-TP": return "ktp";
            case "SISTEMA K": return "sistemak";
            case "GENESIS": return "genesis";
            case "K-O.D": return "kod";
            case "K-ONECTOR": return "konector";
            case "ESTRUTUARIO": return "estrutuario";
            case "K-UANTUS": return "kuantus";
            case "S.O.K": return "sok";
            case "ALFA": return "alfa";
            case "K-LONE": return "klone";
            case "K-O.R": return "kor";
            case "K-B.D": return "kbd";
            case "K-ONVERSA": return "konversa";
            case "ARMAGEDOM": return "armagedom";
            case "FORJA": return "forja";
            case "K-OMFOME": return "komfome";
            case "K-A.I": return "kai";
            case "K-EDITOR": return "keditor";
            case "ESCRITUARIO": return "escrituario";
            case "APOCALIPSE": return "apocalipse";
            case "OMEGA": return "omega";
            case "K.L": return "kl";
            case "K-ARA": return "kara";
            default: return "kai";
        }
    }

    private static String padrao(String slug) {
        switch (slug) {
            case "kor": return "Reconhecimento facial (camera do K-O.R, deteccao real do aparelho quando houver)";
            case "armagedom": return "Radar de distancia (avisa ao chegar perto, com permissao de localizacao/Bluetooth)";
            case "keditor": return "Papel de parede e cor do celular (permissao na hora de aplicar)";
            case "konector": return "Wi-Fi e Bluetooth em tela propria do K-ONECTOR (estado real, permissao na hora)";
            case "kai": return "Botoes de todas as IAs no menu de cima";
            default: return "";
        }
    }

    static String listar(Context c, String nomeIa) {
        String s = slug(nomeIa);
        String guardadas = prefs(c).getString(s, "");
        String base = padrao(s);
        if (guardadas == null || guardadas.isEmpty()) return base;
        return base.isEmpty() ? guardadas : base + "\n" + guardadas;
    }

    static int contar(Context c, String nomeIa) {
        String tudo = listar(c, nomeIa);
        if (tudo.isEmpty()) return 0;
        return tudo.split("\n").length;
    }

    /** Registra criacao nova dentro da IA; nunca duplica a mesma. */
    static boolean registrar(Context c, String nomeIa, String criacao) {
        if (criacao == null || criacao.trim().isEmpty()) return false;
        String s = slug(nomeIa);
        String limpa = criacao.trim().replace("\n", " ");
        String atual = prefs(c).getString(s, "");
        if (atual != null && atual.contains(limpa)) return false;
        if (padrao(s).contains(limpa)) return false;
        String novo = (atual == null || atual.isEmpty()) ? limpa : atual + "\n" + limpa;
        prefs(c).edit().putString(s, novo).apply();
        return true;
    }
}
