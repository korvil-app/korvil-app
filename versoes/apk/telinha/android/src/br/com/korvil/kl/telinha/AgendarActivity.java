package br.com.korvil.kl.telinha;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Programar mensagem do WhatsApp (avisa na hora, ele confirma). */
public class AgendarActivity extends Activity {
    @Override protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        LinearLayout caixa = new LinearLayout(this);
        caixa.setOrientation(LinearLayout.VERTICAL);
        caixa.setPadding(Ui.dp(this, 16), Ui.dp(this, 16),
                Ui.dp(this, 16), Ui.dp(this, 16));
        caixa.setBackgroundColor(Ui.PRETO);
        TextView titulo = new TextView(this);
        titulo.setText("Programar mensagem do WhatsApp");
        titulo.setTextColor(Ui.CIANO);
        titulo.setTextSize(18);
        caixa.addView(titulo);
        EditText telefone = campo("Telefone com DDD (só números)");
        EditText texto = campo("Mensagem");
        EditText minutos = campo("Daqui a quantos minutos?");
        caixa.addView(telefone);
        caixa.addView(texto);
        caixa.addView(minutos);
        Button agendar = Ui.botao(this, "Programar");
        agendar.setOnClickListener(v -> {
            long min = 60;
            try {
                min = Math.max(1, Long.parseLong(
                        minutos.getText().toString().trim()));
            } catch (Exception ignorado) { }
            boolean ok = WhatsAgendado.agendar(this,
                    telefone.getText().toString(),
                    texto.getText().toString(),
                    System.currentTimeMillis() + min * 60000L);
            Toast.makeText(this, ok
                    ? "Programado. Na hora eu aviso e abro o WhatsApp "
                            + "com a mensagem pronta para você confirmar."
                    : "Não consegui programar agora.",
                    Toast.LENGTH_LONG).show();
            if (ok) finish();
        });
        caixa.addView(agendar);
        TextView lista = new TextView(this);
        lista.setTextColor(0xFFC0C8D4);
        String atuais = WhatsAgendado.listar(this);
        lista.setText(atuais.isEmpty() ? "Nenhuma programada."
                : "Programadas:\n" + atuais);
        caixa.addView(lista);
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
}
