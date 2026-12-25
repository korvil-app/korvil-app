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

    private static long ultimoChamadoEm;
    private class SessaoKai extends VoiceInteractionSession {
        SessaoKai(android.content.Context contexto) { super(contexto); }
        @Override
        public void onShow(Bundle args, int showFlags) {
            super.onShow(args, showFlags);
            chamarKai();
        }

        @Override
        public void onHandleAssist(Bundle data,
                android.app.assist.AssistStructure estrutura,
                android.app.assist.AssistContent conteudo) {
            chamarKai();
        }

        private void chamarKai() {
            long agora = System.currentTimeMillis();
            if (agora - ultimoChamadoEm < 1500) { finish(); return; }
            ultimoChamadoEm = agora;
            // V120: puxar da diagonal abre o APLICATIVO tambem (index
            // normal do KORVIL, na frente) com o chat do Kai aberto
            // dentro dele. Nao volta para tras e nao duplica a
            // telinha flutuante por cima do aplicativo.
            try {
                Intent app = new Intent(KaiSessaoService.this, MainActivity.class);
                app.setAction(MainActivity.ACAO_ASSISTENTE);
                app.putExtra("abrir_aplicativo", true);
                app.putExtra("abrir_chat_kai", true);
                app.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(app);
            } catch (Exception e) {
                // Se o Android barrar abrir o aplicativo, cai na
                // telinha do Kai em segundo plano, como antes.
                Intent servico = new Intent(KaiSessaoService.this, OverlayService.class);
                servico.setAction(OverlayService.ACAO_ASSISTENTE);
                try { startForegroundService(servico); }
                catch (Exception ignorado) { }
            }
            finish();
        }
    }
}
