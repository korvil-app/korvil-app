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
        // V160: registrar por slug funciona (slug entra, slug fica).
        String direto = nome.trim().toLowerCase(java.util.Locale.ROOT);
        switch (direto) {
            case "korvil": case "kalma": case "kafortunado":
            case "ktp": case "sistemak": case "genesis": case "kod":
            case "konector": case "estrutuario": case "kuantus":
            case "sok": case "alfa": case "klone": case "kor":
            case "kbd": case "konversa": case "armagedom":
            case "forja": case "komfome": case "kai":
            case "keditor": case "escrituario": case "apocalipse":
            case "omega": case "kl": case "kara":
                return direto;
            default: break;
        }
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
            case "kor": return "Camera do K-O.R (interface dele, frente/tras, foto/video, reconhecimento facial quando o aparelho oferece)\nComandos de gesto CG (CGM maos, CGMov movimento, CGC corporal, CGF facial) com voz do K-ONVERSA e K-LONE ouvindo";
            case "armagedom": return "Radar de distancia (avisa ao chegar perto, com permissao de localizacao/Bluetooth)";
            case "keditor": return "Papel de parede cor/imagem e cores do painel persistindo (permissao na hora de aplicar)";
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
