package br.com.korvil.kl.telinha;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** V82: conectar facil como antes + espelho REAL.
 * Senha digitada no PC, pedido chega aqui ja com a senha certa (so hash):
 * SO clicar ATIVAR e ja conecta no espelho real (visualizador nativo,
 * celular normal/apagado, mexendo pelo PC). NAO pede ligar espelho/captura
 * de tela no celular. Conexao/pareamento salvos pra sempre. */
public class PedidoEspelhoActivity extends Activity {
    private String pedidoId = "", nomePc = "PC";
    private boolean conhecido;
    private TextView status;
    private Button depuracao;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent i = getIntent();
        if (i != null) {
            pedidoId = i.getStringExtra("pedido_id") == null ? "" : i.getStringExtra("pedido_id");
            conhecido = i.getBooleanExtra("conhecido", false);
            nomePc = i.getStringExtra("nome_pc") == null ? "PC" : i.getStringExtra("nome_pc");
        }
        LinearLayout raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.setBackgroundColor(Ui.PRETO);
        raiz.setPadding(Ui.dp(this, 22), Ui.dp(this, 34), Ui.dp(this, 22), Ui.dp(this, 22));
        TextView titulo = new TextView(this);
        titulo.setText("📱💻 Pedido de espelhamento do PC");
        titulo.setTextColor(Ui.CIANO); titulo.setTextSize(24);
        raiz.addView(titulo);
        TextView texto = new TextView(this);
        texto.setText("\n" + nomePc + " quer espelhar este celular.\n\n"
                + (conhecido
                    ? "✅ Conexão já salva: a senha já está igual.\nSó clica ATIVAR e já conecta."
                    : "A senha já veio certa do PC.\nSó clica ATIVAR — sem digitar nada aqui.\nA conexão fica salva pra sempre."));
        texto.setTextColor(Color.WHITE); texto.setTextSize(18);
        raiz.addView(texto);
        Button conectar = Ui.botao(this, "✅ ATIVAR ESPELHADO");
        conectar.setTextSize(24);
        conectar.setOnClickListener(v -> confirmar());
        raiz.addView(conectar);
        Button recusar = Ui.botao(this, "✕ Recusar");
        recusar.setOnClickListener(v -> {
            MeshKai.recusarPedido(pedidoId);
            Toast.makeText(this, "Espelhamento recusado.", Toast.LENGTH_SHORT).show();
            finish();
        });
        raiz.addView(recusar);
        // So aparece se a Depuracao Wi-Fi (pareamento real, 1 vez) ainda
        // nunca foi ligada: sem ela o Android nao deixa espelho real com
        // tela apagada. Depois de ligada/pareada, nunca mais aparece.
        depuracao = Ui.botao(this, "Ligar Depuração Wi-Fi (só 1ª vez)");
        depuracao.setTextSize(17);
        depuracao.setOnClickListener(v -> {
            try { startActivity(new Intent("android.settings.WIFI_ADB_SETTINGS")); }
            catch (Exception e) {
                try { startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)); }
                catch (Exception e2) { Toast.makeText(this, "Configurações > Opções do desenvolvedor > Depuração Wi-Fi", Toast.LENGTH_LONG).show(); }
            }
        });
        depuracao.setVisibility(MeshKai.adbWifiLigado(this)
                ? android.view.View.GONE : android.view.View.VISIBLE);
        raiz.addView(depuracao);
        status = new TextView(this);
        status.setTextColor(Ui.PRATA); status.setTextSize(15);
        raiz.addView(status);
        setContentView(raiz);
    }

    @Override protected void onResume() {
        super.onResume();
        if (depuracao != null)
            depuracao.setVisibility(MeshKai.adbWifiLigado(this)
                    ? android.view.View.GONE : android.view.View.VISIBLE);
        MeshKai.descobrirAdb(this);
    }

    private void confirmar() {
        // Um toque so: aceita e ja conecta no real. Sem captura de tela,
        // sem acessibilidade, sem digitar senha aqui.
        MeshKai.aceitarPedido(this, pedidoId);
        status.setText("✅ Ativado! Conectando o espelho REAL… o celular fica normal/apagado e o PC mostra e mexe de verdade.");
        Toast.makeText(this, "Espelho real conectando…", Toast.LENGTH_SHORT).show();
        moveTaskToBack(true);
    }
}
