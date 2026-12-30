package br.com.korvil.kl.telinha;

import android.app.Notification;
import android.content.Intent;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.ArrayList;
import java.util.List;

/**
 * "Responder e controlar notificações" (Acesso especial de apps):
 * com isto declarado, o KORVIL aparece naquela lista das configurações
 * para ele clicar e deixar ativo uma vez. Ligado, o Kai consegue ler
 * as notificações atuais quando ele pede por voz ("Kai, notificações")
 * e responder/dispensar pelas ações da própria notificação.
 * Nada sai do aparelho por este serviço.
 */
public class KaiNotificacoesService extends NotificationListenerService {
    static volatile KaiNotificacoesService instancia;
    // V160: ultima chamada (ex.: videochamada WhatsApp) para a
    // bordinha na camera do K-O.R. Tocar abre o aplicativo da
    // chamada (bolha/PiP sao do Android/WhatsApp, nao fingimos
    // atender dentro da camera).
    static volatile String chamadaTitulo;
    static volatile String chamadaPacote;
    static volatile long chamadaQuando;
    static volatile android.app.PendingIntent chamadaIntent;

    static int quantidadeAtivas() {
        try {
            KaiNotificacoesService s = instancia;
            if (s == null) return 0;
            android.service.notification.StatusBarNotification[] ativas =
                    s.getActiveNotifications();
            return ativas == null ? 0 : ativas.length;
        } catch (Exception e) { return 0; }
    }

    @Override
    public void onListenerConnected() {
        instancia = this;
    }

    @Override
    public void onNotificationPosted(StatusBarNotification n) {
        if (n == null || getPackageName().equals(n.getPackageName())) return;
        String texto = "";
        try {
            Bundle extras = n.getNotification().extras;
            CharSequence titulo = extras == null ? null
                    : extras.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence corpo = extras == null ? null
                    : extras.getCharSequence(Notification.EXTRA_TEXT);
            texto = ((titulo == null ? "" : titulo) + " "
                    + (corpo == null ? "" : corpo)).trim();
        } catch (Exception ignorado) { }
        String baixa = texto.toLowerCase(java.util.Locale.ROOT);
        if (Notification.CATEGORY_CALL.equals(
                n.getNotification().category)
                || baixa.contains("chamada")
                || baixa.contains("ligando")
                || baixa.contains("videochamada")) {
            chamadaTitulo = texto.isEmpty() ? "Chamada" : texto;
            chamadaPacote = n.getPackageName();
            chamadaQuando = System.currentTimeMillis();
            chamadaIntent = n.getNotification().contentIntent;
        }
        Automacoes.disparar(this, "notificacao recebida", texto);
        if (Automacoes.ajuste(this, "ler_mensagens", false)
                && !texto.isEmpty()) {
            Automacoes.falar(this, "Mensagem nova, Criador: " + texto);
        }
    }

    /** Responde a última notificação que aceita resposta direta. */
    static boolean responderUltima(String resposta) {
        KaiNotificacoesService s = instancia;
        if (s == null || resposta == null || resposta.trim().isEmpty()) {
            return false;
        }
        try {
            StatusBarNotification[] todas = s.getActiveNotifications();
            if (todas == null) return false;
            for (int i = todas.length - 1; i >= 0; i--) {
                Notification notificacao = todas[i].getNotification();
                if (notificacao == null || notificacao.actions == null) continue;
                for (Notification.Action acao : notificacao.actions) {
                    if (acao.getRemoteInputs() == null
                            || acao.getRemoteInputs().length == 0) continue;
                    Intent intent = new Intent();
                    Bundle resultados = new Bundle();
                    for (android.app.RemoteInput entrada
                            : acao.getRemoteInputs()) {
                        resultados.putCharSequence(entrada.getResultKey(),
                                resposta.trim());
                    }
                    android.app.RemoteInput.addResultsToIntent(
                            acao.getRemoteInputs(), intent, resultados);
                    acao.actionIntent.send(s, 0, intent);
                    return true;
                }
            }
        } catch (Exception ignorado) { }
        return false;
    }

    @Override
    public void onListenerDisconnected() {
        if (instancia == this) instancia = null;
    }

    /** Resumo falado das notificações atuais (título + texto). */
    static String resumoAtual() {
        KaiNotificacoesService s = instancia;
        if (s == null) {
            return "O acesso a notificações ainda não está ligado, Criador. "
                    + "Abre as permissões do Kai e libera \"Responder e "
                    + "controlar notificações\" uma vez.";
        }
        try {
            StatusBarNotification[] todas = s.getActiveNotifications();
            List<String> partes = new ArrayList<>();
            if (todas != null) {
                for (StatusBarNotification n : todas) {
                    if (n == null || n.getNotification() == null) continue;
                    if (n.getPackageName() != null
                            && n.getPackageName().equals(s.getPackageName())) continue;
                    Bundle extras = n.getNotification().extras;
                    CharSequence titulo = extras == null ? null
                            : extras.getCharSequence(Notification.EXTRA_TITLE);
                    CharSequence texto = extras == null ? null
                            : extras.getCharSequence(Notification.EXTRA_TEXT);
                    String item = ((titulo == null ? "" : titulo.toString())
                            + (texto == null ? "" : ": " + texto)).trim();
                    if (!item.isEmpty()) partes.add(item);
                    if (partes.size() >= 5) break;
                }
            }
            if (partes.isEmpty()) {
                return "Nenhuma notificação agora, Criador.";
            }
            return "Você tem " + partes.size() + " notificaç"
                    + (partes.size() == 1 ? "ão" : "ões") + ", Criador: "
                    + String.join(". ", partes) + ".";
        } catch (Exception e) {
            return "Não consegui ler as notificações agora, Criador.";
        }
    }
}
