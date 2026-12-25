package br.com.korvil.kl.telinha;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.security.MessageDigest;

/** V78: pedido de espelhamento vindo do PC portatil (sem instalar no PC).
 * Ele digita no PC qualquer senha, o pedido chega aqui, ele digita a
 * MESMA senha neste celular: bateu, conecta e transmite a tela nativa
 * real; errou, recusa. Senha nunca em claro na rede: so hash SHA-256. */
public class PedidoEspelhoActivity extends Activity {
    private static final int REQ_TELA = 7801;
    private String pedidoId = "", hashEsperado = "", nomePc = "PC";
    private EditText campo;
    private TextView status;
    private Button controlinho;

    static String hashSenha(String senha) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(("KORVIL-ESPELHO-V78:" + senha).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) { return ""; }
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent i = getIntent();
        if (i != null) {
            pedidoId = i.getStringExtra("pedido_id") == null ? "" : i.getStringExtra("pedido_id");
            hashEsperado = i.getStringExtra("senha_hash") == null ? "" : i.getStringExtra("senha_hash");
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
                + "Digita aqui a MESMA senha que você digitou no PC:");
        texto.setTextColor(Color.WHITE); texto.setTextSize(18);
        raiz.addView(texto);

        campo = new EditText(this);
        campo.setHint("Mesma senha do PC");
        campo.setTextColor(Color.WHITE);
        campo.setHintTextColor(Ui.PRATA);
        campo.setTextSize(20);
        campo.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        raiz.addView(campo);

        Button conectar = Ui.botao(this, "✅ CONECTAR ESPELHADO");
        conectar.setTextSize(19);
        conectar.setOnClickListener(v -> confirmar());
        raiz.addView(conectar);

        Button recusar = Ui.botao(this, "✕ Recusar");
        recusar.setOnClickListener(v -> {
            MeshKai.recusarPedido(pedidoId);
            Toast.makeText(this, "Espelhamento recusado.", Toast.LENGTH_SHORT).show();
            finish();
        });
        raiz.addView(recusar);

        status = new TextView(this);
        status.setTextColor(Ui.PRATA); status.setTextSize(15);
        raiz.addView(status);
        setContentView(raiz);
    }

    private void confirmar() {
        String senha = campo.getText().toString();
        if (senha.isEmpty()) { status.setText("Digita a senha primeiro."); return; }
        if (!hashSenha(senha).equals(hashEsperado)) {
            status.setText("❌ Senha diferente da do PC. Não conectou. Confere e tenta de novo.");
            return;
        }
        campo.setText("");
        MeshKai.aceitarPedido(this, pedidoId);
        status.setText("✅ Senha certa! Conectando… se o Android pedir, libera a captura de tela (só primeira vez).");
        if (TelaService.aoVivo) { conectado(); return; }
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
            conectado();
        } else {
            status.setText("Captura de tela não liberada: sem isso o PC não vê a tela. Toca em CONECTAR de novo e libera.");
        }
    }

    private void conectado() {
        TelaService.espelhoPc = true;
        status.setText("✅ Espelhando pro PC. Controlinho 📱💻 fica na tela pra parar.");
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
