package br.com.korvil.kl.telinha;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

/** V87: botoes Aceitar/Recusar da notificacao do pedido de espelho.
 * Aceitar marca aceito e salva a conexao pra sempre (so hash, sem
 * senha em claro); depois reconecta sozinho, sem ATIVAR de novo. */
public class PedidoEspelhoReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (i == null || i.getAction() == null) return;
        String id = i.getStringExtra("pedido_id");
        if ("br.com.korvil.kl.telinha.ACEITAR_ESPELHO".equals(i.getAction())) {
            boolean ok = id == null || id.isEmpty()
                    ? MeshKai.aceitarPedidoAtual(c)
                    : aceitar(c, id);
            Toast.makeText(c, ok
                    ? "Espelho aceito e salvo pra sempre."
                    : "Pedido nao encontrado.",
                    Toast.LENGTH_LONG).show();
        } else if ("br.com.korvil.kl.telinha.RECUSAR_ESPELHO".equals(i.getAction())) {
            if (id == null || id.isEmpty()) MeshKai.recusarPedidoAtual(c);
            else { MeshKai.ligar(c); MeshKai.recusarPedido(id); }
            Toast.makeText(c, "Pedido de espelho recusado.",
                    Toast.LENGTH_SHORT).show();
        }
    }
    private boolean aceitar(Context c, String id) {
        MeshKai.ligar(c);
        MeshKai.aceitarPedido(c, id);
        return MeshKai.estadoEspelho(c).contains("\"pedido_status\":\"aceito\"");
    }
}
