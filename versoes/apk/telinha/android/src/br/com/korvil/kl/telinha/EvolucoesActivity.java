package br.com.korvil.kl.telinha;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Página da evolução do K-A.I: abre por cima da tela de bloqueio
 * (showWhenLocked + turnScreenOn + full-screen intent) para ele ver
 * a lista sem desbloquear o celular. Entrar no aparelho continua
 * sendo digital/senha normal ou Estender desbloqueio — nenhum
 * bypass, nenhuma senha capturada/digitada pelo app. O código
 * próprio do KORVIL (hash local) e o padrão próprio desenhado
 * liberam só esta página do KORVIL.
 */
public class EvolucoesActivity extends Activity {
    private final StringBuilder padrao = new StringBuilder();

    @Override
    protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                            | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        montar();
    }

    private void montar() {
        ScrollView rolagem = new ScrollView(this);
        rolagem.setBackgroundColor(Ui.PRETO);
        LinearLayout lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        lista.setPadding(Ui.dp(this, 20), Ui.dp(this, 24),
                Ui.dp(this, 20), Ui.dp(this, 24));
        rolagem.addView(lista);

        TextView titulo = new TextView(this);
        titulo.setText("Evoluções do K-A.I");
        titulo.setTextColor(0xFFFFFFFF);
        titulo.setTextSize(24);
        lista.addView(titulo);

        TextView versao = new TextView(this);
        versao.setText("Versão 2.8-korvil (v19) · evolução de 3 em 3 "
                + "minutos, resumo a cada hora exata.");
        versao.setTextColor(Ui.CIANO);
        versao.setTextSize(14);
        lista.addView(versao);

        TextView hora = new TextView(this);
        hora.setText("\nÚltima hora:\n"
                + TarefasKai.resumoUltimaHora(this));
        hora.setTextColor(Ui.PRATA);
        hora.setTextSize(15);
        lista.addView(hora);

        TextView fila = new TextView(this);
        fila.setText("\n" + TarefasKai.resumo(this));
        fila.setTextColor(Ui.PRATA);
        fila.setTextSize(15);
        lista.addView(fila);

        if (CodigoKorvil.temCodigo(this)) {
            TextView codigoTitulo = new TextView(this);
            codigoTitulo.setText("\nCódigo próprio do KORVIL");
            codigoTitulo.setTextColor(0xFFFFFFFF);
            codigoTitulo.setTextSize(17);
            lista.addView(codigoTitulo);
            EditText campo = new EditText(this);
            campo.setHint("Teu código do KORVIL (não é a senha do celular)");
            campo.setTextColor(0xFFFFFFFF);
            campo.setHintTextColor(0xFF9A8FC7);
            campo.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                    | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
            lista.addView(campo);
            Button conferir = Ui.botao(this, "Conferir código");
            conferir.setOnClickListener(v -> Toast.makeText(this,
                    CodigoKorvil.conferir(this,
                            campo.getText().toString())
                            ? "Código certo, Criador. KORVIL liberado."
                            : "Código diferente, Criador.",
                    Toast.LENGTH_LONG).show());
            lista.addView(conferir);

            TextView padraoTitulo = new TextView(this);
            padraoTitulo.setText("\nPadrão próprio do KORVIL "
                    + "(toca nos pontinhos na tua ordem)");
            padraoTitulo.setTextColor(0xFFFFFFFF);
            padraoTitulo.setTextSize(17);
            lista.addView(padraoTitulo);
            for (int linha = 0; linha < 3; linha++) {
                LinearLayout fileira = new LinearLayout(this);
                fileira.setOrientation(LinearLayout.HORIZONTAL);
                for (int coluna = 0; coluna < 3; coluna++) {
                    final int numero = linha * 3 + coluna + 1;
                    Button ponto = Ui.botao(this, "●");
                    ponto.setOnClickListener(v -> {
                        padrao.append(numero);
                        Toast.makeText(this, "Pontinhos: " + padrao.length(),
                                Toast.LENGTH_SHORT).show();
                    });
                    fileira.addView(ponto);
                }
                lista.addView(fileira);
            }
            Button conferirPadrao = Ui.botao(this, "Conferir padrão");
            conferirPadrao.setOnClickListener(v -> {
                boolean ok = CodigoKorvil.conferir(this,
                        "padrao:" + padrao);
                Toast.makeText(this, ok
                        ? "Padrão certo, Criador. KORVIL liberado."
                        : "Padrão diferente, Criador.",
                        Toast.LENGTH_LONG).show();
                padrao.setLength(0);
            });
            lista.addView(conferirPadrao);
        }

        Button desbloquear = Ui.botao(this,
                "Entrar no celular (digital/senha normal)");
        desbloquear.setOnClickListener(v -> {
            KeyguardManager km = (KeyguardManager)
                    getSystemService(KEYGUARD_SERVICE);
            if (km != null && Build.VERSION.SDK_INT >= 26) {
                km.requestDismissKeyguard(this, null);
            }
        });
        lista.addView(desbloquear);

        Button estender = Ui.botao(this, "Estender desbloqueio do Android");
        estender.setOnClickListener(v -> {
            try {
                startActivity(new Intent(
                        "android.settings.TRUST_AGENT_SETTINGS"));
            } catch (Exception e) {
                try {
                    startActivity(new Intent(
                            android.provider.Settings.ACTION_SECURITY_SETTINGS));
                } catch (Exception ignorado) { }
            }
        });
        lista.addView(estender);

        Button fechar = Ui.botao(this, "Fechar");
        fechar.setOnClickListener(v -> finish());
        lista.addView(fechar);

        setContentView(rolagem);
    }
}
