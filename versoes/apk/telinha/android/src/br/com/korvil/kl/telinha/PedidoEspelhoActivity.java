package br.com.korvil.kl.telinha;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** V79: pedido de espelhamento vindo do PC portatil (sem instalar no PC).
 * A senha ja foi digitada no PC e veio igual (so hash). Aqui e SO clicar
 * ATIVAR, sem digitar senha de novo. A conexao fica salva pra sempre
 * neste celular (hash), entao nas proximas vezes e so ATIVAR de novo. */
public class PedidoEspelhoActivity extends Activity {
    private static final int REQ_TELA = 7801;
    private String pedidoId = "", nomePc = "PC";
    private boolean conhecido;
    private TextView status;
    private Button controlinho;
    private Button liberarMexer;
    private boolean capturaOk;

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
        texto.setText("\n" + nomePc + " quer espelhar a tela deste celular.\n\n"
                + (conhecido
                    ? "✅ Conexão já salva: a senha já está igual.\nSó clica ATIVAR."
                    : "A senha já veio igual do PC.\nSó clica ATIVAR — sem digitar nada aqui.\nA conexão fica salva pra sempre."));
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

        // V80: sem acessibilidade ligada, o PC ve a tela mas NAO mexe
        // (gesto nao executa). Era o defeito: nada avisava. Botao grande
        // guia liberar uma vez; depois fica salvo pra sempre.
        liberarMexer = Ui.botao(this, "🖐 LIBERAR MEXER PELO PC (1 vez)");
        liberarMexer.setTextSize(19);
        liberarMexer.setOnClickListener(v -> {
            status.setText("Na tela que abrir: Acessibilidade > KORVIL/Kai > ativar. Depois volta aqui.");
            try { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
            catch (Exception e) { Toast.makeText(this, "Abre Configurações > Acessibilidade > KORVIL", Toast.LENGTH_LONG).show(); }
        });
        liberarMexer.setVisibility(KaiAcessibilidadeService.instancia == null
                ? android.view.View.VISIBLE : android.view.View.GONE);
        raiz.addView(liberarMexer);

        status = new TextView(this);
        status.setTextColor(Ui.PRATA); status.setTextSize(15);
        raiz.addView(status);
        setContentView(raiz);
    }

    @Override protected void onResume() {
        super.onResume();
        if (liberarMexer != null)
            liberarMexer.setVisibility(KaiAcessibilidadeService.instancia == null
                    ? android.view.View.VISIBLE : android.view.View.GONE);
        // voltou de liberar a acessibilidade com captura ja ok: conecta e some
        if (capturaOk && KaiAcessibilidadeService.instancia != null) conectado();
    }

    private void confirmar() {
        // V79: um toque so. Senha ja igual (hash veio do PC), sem digitar aqui.
        MeshKai.aceitarPedido(this, pedidoId);
        status.setText("✅ Ativado! Conexão salva pra sempre. Conectando… se o Android pedir, libera a captura de tela (só primeira vez).");
        if (TelaService.aoVivo) { capturaOk = true; depoisDaCaptura(); return; }
        MediaProjectionManager mpm = (MediaProjectionManager) getSystemService(MEDIA_PROJECTION_SERVICE);
        startActivityForResult(mpm.createScreenCaptureIntent(), REQ_TELA);
    }

    @Override protected void onActivityResult(int req, int resultado, Intent dados) {
        super.onActivityResult(req, resultado, dados);
        if (req != REQ_TELA) return;
        if (resultado == RESULT_OK && dados != null) {
            Intent servico = new Intent(this, TelaService.class);
            servico.setAction(TelaService.ACAO_INICIAR);
            servico.putExtra("codigo", resultado);
            servico.putExtra("dados", dados);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(servico);
            else startService(servico);
            capturaOk = true;
            depoisDaCaptura();
        } else {
            MeshKai.recusarPedido(pedidoId);
            status.setText("Captura de tela não liberada: sem isso o PC não vê a tela. Toca em ATIVAR de novo e libera.");
        }
    }

    private void depoisDaCaptura() {
        TelaService.espelhoPc = true;
        TelaService.manterAcordadoEscuro(this);
        if (KaiAcessibilidadeService.instancia == null) {
            // nao some da frente: sem isso o PC nao mexe. Guia liberar 1 vez.
            liberarMexer.setVisibility(android.view.View.VISIBLE);
            status.setText("⚠ Falta 1 coisa pra MEXER pelo PC: toca em LIBERAR MEXER PELO PC e ativa o KORVIL/Kai na Acessibilidade (só primeira vez, fica salvo). A tela já está espelhando.");
            return;
        }
        conectado();
    }

    private void conectado() {
        if (!capturaOk) return;
        TelaService.espelhoPc = true;
        status.setText("✅ Espelhando pro PC e mexendo pelo PC. Tela do celular escura/quase apagada, sem precisar deixar ligada clara. Controlinho 📱💻 pra parar.");
        TelaService.manterAcordadoEscuro(this);
        mostrarControlinho();
        moveTaskToBack(true); // volta pra tela nativa real; ela e que vai pro PC
    }

    /** Controlinho sempre visivel, pequeno, sem atrapalhar: parar espelho. */
    private void mostrarControlinho() {
        try {
            if (controlinho != null) return;
            if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) return;
            controlinho = Ui.botao(this, "📱💻 ✕");
            controlinho.setTextSize(13);
            controlinho.setOnClickListener(v -> pararEspelho());
            WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
            int tipo = Build.VERSION.SDK_INT >= 26
                    ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_PHONE;
            WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT, tipo,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                    PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.END;
            lp.x = Ui.dp(this, 6); lp.y = Ui.dp(this, 90);
            wm.addView(controlinho, lp);
        } catch (Exception ignorado) { }
    }

    private void pararEspelho() {
        TelaService.espelhoPc = false;
        TelaService.restaurarBrilho(this);
        TelaService.soltarAcordado();
        MeshKai.pararEspelho();
        Intent parar = new Intent(this, TelaService.class);
        parar.setAction(TelaService.ACAO_PARAR);
        startService(parar);
        try {
            if (controlinho != null)
                ((WindowManager) getSystemService(WINDOW_SERVICE)).removeView(controlinho);
        } catch (Exception ignorado) { }
        controlinho = null;
        Toast.makeText(this, "Espelhamento parado.", Toast.LENGTH_SHORT).show();
        finish();
    }
}
