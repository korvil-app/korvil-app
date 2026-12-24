package br.com.korvil.kl.telinha;

import android.content.Intent;
import android.os.Bundle;
import android.service.voice.VoiceInteractionSession;
import android.service.voice.VoiceInteractionSessionService;

/**
 * Sessão do assistente: quando ele arrasta da diagonal/canto para o meio
 * (ou chama o assistente), o Kai aparece com bolinha + chat aberto,
 * bipa, fala "Estou te ouvindo, Criador" e espera o comando.
 */
public class KaiSessaoService extends VoiceInteractionSessionService {
    @Override
    public VoiceInteractionSession onNewSession(Bundle args) {
        return new SessaoKai(this);
    }

    private class SessaoKai extends VoiceInteractionSession {
        SessaoKai(android.content.Context contexto) { super(contexto); }
        @Override
        public void onShow(Bundle args, int showFlags) {
            super.onShow(args, showFlags);
            chamarKai();
            hide();
        }

        @Override
        public void onHandleAssist(Bundle data,
                android.app.assist.AssistStructure estrutura,
                android.app.assist.AssistContent conteudo) {
            chamarKai();
            hide();
        }

        private void chamarKai() {
            Intent servico = new Intent(KaiSessaoService.this, OverlayService.class);
            servico.setAction(OverlayService.ACAO_ASSISTENTE);
            try {
                startForegroundService(servico);
            } catch (Exception e) {
                // Se o Android barrar o serviço em segundo plano, abre o
                // KORVIL rapidinho: ele liga o Kai e volta para trás.
                Intent app = new Intent(KaiSessaoService.this, MainActivity.class);
                app.setAction(MainActivity.ACAO_ASSISTENTE);
                app.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(app);
            }
        }
    }
}
