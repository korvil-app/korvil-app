package br.com.korvil.kl.telinha;

/** Central de conexoes V95: reconhece comando de mandar/ler/postar. */
final class ConexoesKorvil {
    private ConexoesKorvil() { }

    static boolean ehComandoConexao(String comando) {
        if (comando == null) return false;
        String f = ComandosKai.normalizar(comando);
        boolean destino = f.contains("whatsapp") || f.contains("gmail")
                || f.contains("instagram") || f.contains("facebook")
                || f.contains("telegram") || f.contains("email")
                || f.contains("e-mail");
        boolean acao = f.contains("manda") || f.contains("envia")
                || f.contains("posta") || f.contains("le ")
                || f.contains("ler") || f.contains("responde");
        return destino && acao;
    }
}
