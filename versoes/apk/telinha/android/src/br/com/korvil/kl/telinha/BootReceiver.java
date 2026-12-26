package br.com.korvil.kl.telinha;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * Rearma o Kai sozinho: ao ligar o celular e logo depois de atualizar
 * por cima, a escuta do nome "Kai" volta sem ele precisar abrir o app.
 * Se o Android barrar o microfone em segundo plano nesse momento, o
 * serviço fica de pé com a notificação e a escuta rearma ao abrir o
 * KORVIL ou tocar no botão do menu superior (limite do Android).
 */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context contexto, Intent intent) {
        // V148: botao do topo desligado desativa todo o app; boot
        // nao religa por cima da escolha dele.
        if (!Automacoes.tileTopoLigado(contexto)) return;
        Intent servico = new Intent(contexto, OverlayService.class);
        servico.setAction(OverlayService.ACAO_VOZ);
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                contexto.startForegroundService(servico);
            } else {
                contexto.startService(servico);
            }
        } catch (Exception ignorado) {
            // Sem travar a inicialização do celular.
        }
    }
}
