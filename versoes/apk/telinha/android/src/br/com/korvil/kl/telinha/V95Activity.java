package br.com.korvil.kl.telinha;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * V95: tradutor, central de conexoes, ponte de armazenamento,
 * K-ONVERTOR, lixeira e guardiao de bateria numa tela so.
 * Enviar/postar so com confirmacao dele aqui (nada sozinho).
 */
public class V95Activity extends Activity {
    @Override protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        LinearLayout caixa = new LinearLayout(this);
        caixa.setOrientation(LinearLayout.VERTICAL);
        caixa.setPadding(Ui.dp(this, 16), Ui.dp(this, 16),
                Ui.dp(this, 16), Ui.dp(this, 16));
        caixa.setBackgroundColor(Ui.PRETO);
        TextView titulo = new TextView(this);
        titulo.setText("V95 — tradutor, conexões e ferramentas");
        titulo.setTextColor(Ui.CIANO);
        titulo.setTextSize(18);
        caixa.addView(titulo);
        String comando = getIntent() != null
                ? getIntent().getStringExtra("comando_conexao") : null;
        if (comando != null && !comando.isEmpty()) {
            TextView pronto = new TextView(this);
            pronto.setTextColor(0xFFFFE9A8);
            pronto.setText("Comando pronto, confirma antes de "
                    + "enviar/postar:\n" + comando);
            caixa.addView(pronto);
        }
        EditText texto = campo("Texto para traduzir");
        EditText idioma = campo("Idioma destino (en, es, fr…)");
        caixa.addView(texto);
        caixa.addView(idioma);
        TextView saida = new TextView(this);
        saida.setTextColor(0xFFFFFFFF);
        Button traduzir = Ui.botao(this, "Traduzir");
        traduzir.setOnClickListener(v -> TradutorKorvil.traduzir(
                this, texto.getText().toString(), "auto",
                idioma.getText().toString().trim(),
                new TradutorKorvil.Retorno() {
                    @Override public void ok(String t) {
                        runOnUiThread(() -> saida.setText(t));
                    }
                    @Override public void erro(String m) {
                        runOnUiThread(() -> saida.setText(
                                "Não traduziu: " + m));
                    }
                }));
        caixa.addView(traduzir);
        caixa.addView(saida);
        caixa.addView(botaoAcao("Abrir WhatsApp (confirmar lá)",
                "https://wa.me/"));
        caixa.addView(botaoAcao("Abrir Gmail",
                "https://mail.google.com/"));
        caixa.addView(botaoAcao("Abrir Instagram",
                "https://www.instagram.com/"));
        Button bateria = Ui.botao(this, "Guardião de bateria: estado");
        bateria.setOnClickListener(v -> {
            android.content.IntentFilter filtro =
                    new android.content.IntentFilter(
                            Intent.ACTION_BATTERY_CHANGED);
            Intent nivel = registerReceiver(null, filtro);
            int pct = -1;
            if (nivel != null) {
                int atual = nivel.getIntExtra(
                        android.os.BatteryManager.EXTRA_LEVEL, -1);
                int escala = nivel.getIntExtra(
                        android.os.BatteryManager.EXTRA_SCALE, -1);
                if (atual >= 0 && escala > 0) {
                    pct = atual * 100 / escala;
                }
            }
            Toast.makeText(this, pct >= 0
                    ? "Bateria em " + pct + "%, Criador."
                    : "Não li a bateria agora.",
                    Toast.LENGTH_LONG).show();
        });
        caixa.addView(bateria);
        TextView nota = new TextView(this);
        nota.setTextColor(0xFFC0C8D4);
        nota.setText("Ponte de armazenamento, K-ONVERTOR e lixeira "
                + "ficam nas configurações do K-A.I e no painel; "
                + "aqui nada é enviado ou postado sem você confirmar.");
        caixa.addView(nota);
        ScrollView rolagem = new ScrollView(this);
        rolagem.addView(caixa);
        setContentView(rolagem);
    }

    private EditText campo(String dica) {
        EditText e = new EditText(this);
        e.setHint(dica);
        e.setTextColor(0xFFFFFFFF);
        e.setHintTextColor(0xFF8A94A6);
        return e;
    }

    private Button botaoAcao(String rotulo, String url) {
        Button b = Ui.botao(this, rotulo);
        b.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse(url)));
            } catch (Exception e) {
                Toast.makeText(this, "Não abriu agora.",
                        Toast.LENGTH_LONG).show();
            }
        });
        return b;
    }
}
