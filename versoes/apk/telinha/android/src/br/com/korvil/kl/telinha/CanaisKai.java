package br.com.korvil.kl.telinha;

import android.app.NotificationChannel;
import android.app.NotificationChannelGroup;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

import java.util.List;

/**
 * Canais de notificação do KORVIL (v18): tudo agrupado em "KORVIL",
 * nome dele escrito certo "K-A.I" (falado continua "Kai"). Mesmos IDs
 * de canal de sempre ("kai", "tela") para não resetar as preferências
 * dele; canal antigo da época da loja/K.L que ficou no aparelho
 * (ex.: o "K." que ele viu) é renomeado no lugar, sem apagar.
 */
final class CanaisKai {
    private CanaisKai() {}

    static void arrumar(Context contexto) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager)
                contexto.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        try {
            nm.createNotificationChannelGroup(
                    new NotificationChannelGroup("korvil", "KORVIL"));
        } catch (Exception ignorado) { }

        criar(nm, "kai", "K-A.I",
                "K-A.I ligado, ouvindo o nome dele e com a bolinha flutuante.");
        criar(nm, "kai_resumo", "K-A.I respostas resumidas",
                "Respostas do Kai resumidas, sem voz.");
        criar(nm, "tela", "K-A.I vendo a tela",
                "Aviso enquanto o K-A.I está vendo tua tela ao vivo.");

        // Renomeia qualquer canal antigo com nome da época da loja/K.L
        // que tenha ficado salvo no aparelho, mantendo id e importância.
        try {
            List<NotificationChannel> canais = nm.getNotificationChannels();
            if (canais != null) {
                for (NotificationChannel canal : canais) {
                    String nome = canal.getName() == null ? ""
                            : canal.getName().toString().trim();
                    String baixa = nome.toLowerCase(java.util.Locale.ROOT);
                    boolean antigo = nome.equals("K.") || nome.equals("K")
                            || baixa.contains("loja")
                            || baixa.contains("k.l")
                            || baixa.contains("telinha");
                    if (antigo) {
                        NotificationChannel renomeado = new NotificationChannel(
                                canal.getId(), "K-A.I do KORVIL",
                                canal.getImportance());
                        renomeado.setDescription(
                                "Notificações do K-A.I, assistente do KORVIL.");
                        try { renomeado.setGroup("korvil"); }
                        catch (Exception ignorado) { }
                        nm.createNotificationChannel(renomeado);
                    }
                }
            }
        } catch (Exception ignorado) { }
    }

    private static void criar(NotificationManager nm, String id,
                              String nome, String descricao) {
        NotificationChannel canal = new NotificationChannel(
                id, nome, NotificationManager.IMPORTANCE_LOW);
        canal.setDescription(descricao);
        try { canal.setGroup("korvil"); } catch (Exception ignorado) { }
        nm.createNotificationChannel(canal);
    }
}
