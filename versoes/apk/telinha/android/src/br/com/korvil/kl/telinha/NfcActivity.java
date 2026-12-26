package br.com.korvil.kl.telinha;

import android.app.Activity;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.IntentFilter;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

/** NFC e QR do K-A.I: lê a etiqueta encostada e mostra o código. */
public class NfcActivity extends Activity {
    private TextView saida;
    private NfcAdapter nfc;

    @Override protected void onCreate(Bundle estado) {
        super.onCreate(estado);
        LinearLayout caixa = new LinearLayout(this);
        caixa.setOrientation(LinearLayout.VERTICAL);
        caixa.setPadding(Ui.dp(this, 16), Ui.dp(this, 16),
                Ui.dp(this, 16), Ui.dp(this, 16));
        caixa.setBackgroundColor(Ui.PRETO);
        TextView titulo = new TextView(this);
        titulo.setText("NFC e QR do K-A.I");
        titulo.setTextColor(Ui.CIANO);
        titulo.setTextSize(18);
        caixa.addView(titulo);
        saida = new TextView(this);
        saida.setTextColor(0xFFFFFFFF);
        saida.setTextSize(15);
        caixa.addView(saida);
        setContentView(caixa);
        nfc = NfcAdapter.getDefaultAdapter(this);
        if (nfc == null) {
            saida.setText("Este aparelho não tem NFC. "
                    + "Para QR, abre a câmera do K-O.R.");
        } else if (!nfc.isEnabled()) {
            saida.setText("NFC desligado no aparelho. Liga nas "
                    + "configurações do celular e volta aqui.");
        } else {
            saida.setText("Encosta a etiqueta NFC no celular "
                    + "que eu leio o código dela aqui.");
        }
        mostrarTag(getIntent());
    }

    @Override protected void onResume() {
        super.onResume();
        if (nfc != null && nfc.isEnabled()) {
            try {
                Intent i = new Intent(this, getClass())
                        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
                PendingIntent pi = PendingIntent.getActivity(this, 0, i,
                        PendingIntent.FLAG_MUTABLE);
                nfc.enableForegroundDispatch(this, pi,
                        new IntentFilter[]{new IntentFilter(
                                NfcAdapter.ACTION_TAG_DISCOVERED)},
                        null);
            } catch (Exception ignorado) { }
        }
    }

    @Override protected void onPause() {
        if (nfc != null) {
            try { nfc.disableForegroundDispatch(this); }
            catch (Exception ignorado) { }
        }
        super.onPause();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        mostrarTag(intent);
    }

    private void mostrarTag(Intent intent) {
        if (intent == null) return;
        Tag tag = intent.getParcelableExtra(NfcAdapter.EXTRA_TAG);
        if (tag == null) return;
        StringBuilder hex = new StringBuilder();
        for (byte b : tag.getId()) {
            hex.append(String.format("%02X", b));
        }
        saida.setText("Etiqueta lida.\nCódigo: " + hex
                + "\nTecnologias: "
                + java.util.Arrays.toString(tag.getTechList()));
        AlfaAprendizado.registrar(this, "nfc_lido", hex.toString());
    }
}
