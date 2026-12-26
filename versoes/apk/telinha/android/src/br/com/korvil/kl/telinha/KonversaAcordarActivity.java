package br.com.korvil.kl.telinha;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * K-ONVERSA acorda a tela quando chamam o Kai com a tela desligada:
 * mostra quem chamou e fecha sozinha quando o comando e entendido.
 */
public class KonversaAcordarActivity extends Activity {
    private static KonversaAcordarActivity aberta;

    static void fecharSeAberta() {
        if (aberta != null) {
            try { aberta.finish(); } catch (Exception ignorado) { }
            aberta = null;
        }
    }

    @Override protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        aberta = this;
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                            | WindowManager.LayoutParams
                                    .FLAG_TURN_SCREEN_ON);
        }
        LinearLayout caixa = new LinearLayout(this);
        caixa.setOrientation(LinearLayout.VERTICAL);
        caixa.setGravity(Gravity.CENTER);
        caixa.setBackgroundColor(Ui.PRETO);
        caixa.setPadding(Ui.dp(this, 24), Ui.dp(this, 24),
                Ui.dp(this, 24), Ui.dp(this, 24));
        TextView titulo = new TextView(this);
        titulo.setText("K-ONVERSA");
        titulo.setTextColor(0xFF10C98D);
        titulo.setTextSize(22);
        titulo.setGravity(Gravity.CENTER);
        caixa.addView(titulo);
        TextView texto = new TextView(this);
        texto.setText("Estou ouvindo, Criador. Pode falar.");
        texto.setTextColor(0xFFFFFFFF);
        texto.setTextSize(16);
        texto.setGravity(Gravity.CENTER);
        caixa.addView(texto);
        setContentView(caixa);
    }

    @Override protected void onDestroy() {
        if (aberta == this) aberta = null;
        super.onDestroy();
    }
}
